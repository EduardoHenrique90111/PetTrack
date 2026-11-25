package br.com.faro.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

/** Tela inicial: "Perdi meu pet", "Encontrei um animal" e "Meus avisos". */
public class MainActivity extends Activity {

    private EditText campoContato;
    private EditText campoServidor;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        setContentView(R.layout.activity_main);
        campoContato = findViewById(R.id.campoContato);
        campoServidor = findViewById(R.id.campoServidor);
        campoContato.setText(Preferencias.contato(this));
        campoServidor.setText(Preferencias.servidor(this));

        findViewById(R.id.botaoPerdi).setOnClickListener(v -> abrirRelato("PERDIDO"));
        findViewById(R.id.botaoEncontrei).setOnClickListener(v -> abrirRelato("ENCONTRADO"));
        findViewById(R.id.botaoAvisos).setOnClickListener(v -> {
            if (salvar()) startActivity(new Intent(this, AvisosActivity.class));
        });

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        Avisos.criarCanal(this);
        if (!Preferencias.contato(this).isEmpty()) VerificadorAvisosJob.agendar(this);
    }

    private void abrirRelato(String tipo) {
        if (!salvar()) return;
        startActivity(new Intent(this, RelatoActivity.class).putExtra(RelatoActivity.EXTRA_TIPO, tipo));
    }

    /** Salva contato e servidor; o contato é obrigatório para receber avisos. */
    private boolean salvar() {
        String contato = campoContato.getText().toString().trim();
        if (contato.isEmpty()) {
            campoContato.setError(getString(R.string.seu_contato));
            Toast.makeText(this, R.string.seu_contato, Toast.LENGTH_SHORT).show();
            return false;
        }
        Preferencias.salvarContato(this, contato);
        Preferencias.salvarServidor(this, campoServidor.getText().toString());
        VerificadorAvisosJob.agendar(this);
        return true;
    }
}
