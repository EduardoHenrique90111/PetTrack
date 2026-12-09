package br.com.faro.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private final ExecutorService fundo = Executors.newSingleThreadExecutor();
    private EditText campoEmail;
    private EditText campoCodigo;
    private EditText campoServidor;
    private Button botaoEntrar;
    private TextView textoConta;
    private boolean esperandoCodigo;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        setContentView(R.layout.activity_main);
        campoEmail = findViewById(R.id.campoContato);
        campoCodigo = findViewById(R.id.campoCodigo);
        campoServidor = findViewById(R.id.campoServidor);
        botaoEntrar = findViewById(R.id.botaoEntrar);
        textoConta = findViewById(R.id.textoConta);
        campoEmail.setText(Preferencias.contato(this));
        campoServidor.setText(Preferencias.servidor(this));

        findViewById(R.id.botaoPerdi).setOnClickListener(v -> abrirRelato("PERDIDO"));
        findViewById(R.id.botaoEncontrei).setOnClickListener(v -> abrirRelato("ENCONTRADO"));
        findViewById(R.id.botaoAvisos).setOnClickListener(v -> {
            if (exigirConta()) startActivity(new Intent(this, AvisosActivity.class));
        });
        botaoEntrar.setOnClickListener(v -> entrarOuSair());
        atualizarConta();

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        Avisos.criarCanal(this);
        if (Preferencias.conectado(this)) VerificadorAvisosJob.agendar(this);
    }

    private void abrirRelato(String tipo) {
        if (!exigirConta()) return;
        startActivity(new Intent(this, RelatoActivity.class).putExtra(RelatoActivity.EXTRA_TIPO, tipo));
    }

    private boolean exigirConta() {
        Preferencias.salvarServidor(this, campoServidor.getText().toString());
        if (Preferencias.conectado(this)) return true;
        Toast.makeText(this, R.string.entre_primeiro, Toast.LENGTH_LONG).show();
        campoEmail.requestFocus();
        return false;
    }

    private void entrarOuSair() {
        Preferencias.salvarServidor(this, campoServidor.getText().toString());
        if (Preferencias.conectado(this)) {
            ApiCliente api = new ApiCliente(this);
            fundo.execute(() -> {
                try {
                    api.postJson("/api/auth/sair", new JSONObject());
                } catch (Exception ignorado) {
                }
            });
            Preferencias.salvarToken(this, "");
            esperandoCodigo = false;
            atualizarConta();
            return;
        }
        String email = campoEmail.getText().toString().trim();
        if (!email.contains("@")) {
            campoEmail.setError(getString(R.string.seu_email));
            return;
        }
        botaoEntrar.setEnabled(false);
        ApiCliente api = new ApiCliente(this);
        if (!esperandoCodigo) {
            fundo.execute(() -> {
                try {
                    api.postJson("/api/auth/codigo", new JSONObject().put("email", email));
                    runOnUiThread(() -> {
                        esperandoCodigo = true;
                        Toast.makeText(this, getString(R.string.codigo_enviado, email), Toast.LENGTH_LONG).show();
                        atualizarConta();
                        campoCodigo.requestFocus();
                    });
                } catch (Exception e) {
                    falhou(e);
                }
            });
            return;
        }
        String codigo = campoCodigo.getText().toString().trim();
        fundo.execute(() -> {
            try {
                JSONObject r = new JSONObject(api.postJson("/api/auth/verificar",
                        new JSONObject().put("email", email).put("codigo", codigo)));
                Preferencias.salvarToken(this, r.getString("token"));
                Preferencias.salvarUltimoAvisoVisto(this, 0);
                Preferencias.salvarContato(this, r.getJSONObject("usuario").getString("email"));
                runOnUiThread(() -> {
                    esperandoCodigo = false;
                    campoCodigo.setText("");
                    atualizarConta();
                    VerificadorAvisosJob.agendar(this);
                });
            } catch (Exception e) {
                falhou(e);
            }
        });
    }

    private void falhou(Exception e) {
        runOnUiThread(() -> {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            botaoEntrar.setEnabled(true);
        });
    }

    private void atualizarConta() {
        boolean conectado = Preferencias.conectado(this);
        botaoEntrar.setEnabled(true);
        campoEmail.setEnabled(!conectado);
        campoCodigo.setVisibility(esperandoCodigo && !conectado ? View.VISIBLE : View.GONE);
        botaoEntrar.setText(conectado ? R.string.sair : esperandoCodigo ? R.string.confirmar_codigo : R.string.enviar_codigo);
        textoConta.setText(conectado
                ? getString(R.string.conectado_como, Preferencias.contato(this))
                : getString(R.string.login_explicacao));
    }
}
