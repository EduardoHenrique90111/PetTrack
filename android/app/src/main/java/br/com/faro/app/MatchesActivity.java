package br.com.faro.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MatchesActivity extends Activity {
    public static final String EXTRA_CADASTRO = "cadastro";
    public static final String EXTRA_MATCH_ID = "matchId";

    private static final java.util.Map<String, String> STATUS = new java.util.HashMap<>();
    static {
        STATUS.put("SUGERIDO", "aguardando o tutor");
        STATUS.put("NOTIFICADO", "tutor avisado");
        STATUS.put("TALVEZ", "tutor vai conferir");
        STATUS.put("CONFIRMADO", "confirmado pelo tutor");
        STATUS.put("DESCARTADO", "descartado");
    }

    private final ExecutorService fundo = Executors.newFixedThreadPool(3);
    private LinearLayout lista;
    private TextView resumo;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        setContentView(R.layout.activity_lista);
        lista = findViewById(R.id.lista);
        resumo = findViewById(R.id.resumo);
        ((TextView) findViewById(R.id.titulo)).setText("Animais parecidos");

        String cadastro = getIntent().getStringExtra(EXTRA_CADASTRO);
        long matchId = getIntent().getLongExtra(EXTRA_MATCH_ID, -1);
        try {
            if (cadastro != null) {
                JSONObject c = new JSONObject(cadastro);
                JSONObject r = c.getJSONObject("relato");
                JSONArray ms = c.getJSONArray("matches");
                resumo.setText(String.format(Locale.forLanguageTag("pt-BR"),
                        "Registro %d salvo. Cores: %s, padrão %s.\n%s", r.getLong("id"),
                        juntar(r.getJSONArray("cores")), r.optString("padrao"),
                        ms.length() == 0 ? "Nenhum animal parecido por enquanto. Avisaremos quando surgir."
                                : ms.length() + " animal(is) parecido(s) por perto:"));
                for (int i = 0; i < ms.length(); i++) adicionar(ms.getJSONObject(i));
            } else if (matchId > 0) {
                carregarMatch(matchId);
            }
        } catch (JSONException e) {
            resumo.setText("Resposta inesperada do servidor.");
        }
    }

    private void carregarMatch(long id) {
        fundo.execute(() -> {
            try {
                JSONObject m = new JSONObject(new ApiCliente(this).get("/api/matches/" + id));
                runOnUiThread(() -> adicionar(m));
            } catch (Exception e) {
                runOnUiThread(() -> resumo.setText("Não foi possível carregar: " + e.getMessage()));
            }
        });
    }

    private void adicionar(JSONObject m) {
        View item = LayoutInflater.from(this).inflate(R.layout.item_match, lista, false);
        preencher(item, m);
        lista.addView(item);
    }

    private void preencher(View item, JSONObject m) {
        try {
            JSONObject perdido = m.getJSONObject("perdido"), encontrado = m.getJSONObject("encontrado");
            long id = m.getLong("id");
            String nivel = m.optString("nivelTexto", "parecido");
            ((TextView) item.findViewById(R.id.textoScore)).setText(String.format(Locale.forLanguageTag("pt-BR"),
                    "%s · cerca de %.1f km", Character.toUpperCase(nivel.charAt(0)) + nivel.substring(1),
                    m.getDouble("distanciaKm")));
            String nomePet = perdido.isNull("nomePet") || perdido.optString("nomePet").isEmpty() ? "Pet" : perdido.optString("nomePet");
            String status = m.optString("status");
            ((TextView) item.findViewById(R.id.textoDetalhe)).setText(String.format(Locale.forLanguageTag("pt-BR"),
                    "%s · %s · %s\nCompare as fotos: só o tutor confirma se é o mesmo animal.",
                    nomePet, juntar(encontrado.getJSONArray("cores")), STATUS.getOrDefault(status, status)));
            // Só o tutor responde, e só enquanto não decidiu (antes, quem encontrou via os botões e recebia erro).
            boolean podeResponder = m.optBoolean("souTutor") && !"CONFIRMADO".equals(status) && !"DESCARTADO".equals(status);
            int visivel = podeResponder ? View.VISIBLE : View.GONE;
            item.findViewById(R.id.botaoEMeu).setVisibility(visivel);
            item.findViewById(R.id.botaoTalvez).setVisibility(visivel);
            item.findViewById(R.id.botaoNaoE).setVisibility(visivel);
            carregarFoto(item.findViewById(R.id.fotoPerdido), perdido.getString("fotoUrl"));
            carregarFoto(item.findViewById(R.id.fotoEncontrado), encontrado.getString("fotoUrl"));
            item.findViewById(R.id.botaoEMeu).setOnClickListener(v -> responder(item, id, "E_MEU"));
            item.findViewById(R.id.botaoTalvez).setOnClickListener(v -> responder(item, id, "TALVEZ"));
            item.findViewById(R.id.botaoNaoE).setOnClickListener(v -> responder(item, id, "NAO_E"));
            item.findViewById(R.id.botaoMapa).setOnClickListener(v -> abrirMapa(perdido, encontrado));
        } catch (JSONException e) {
            item.setVisibility(View.GONE);
        }
    }

    private void carregarFoto(ImageView alvo, String caminho) {
        fundo.execute(() -> {
            try {
                Bitmap b = new ApiCliente(this).baixarImagem(caminho);
                runOnUiThread(() -> alvo.setImageBitmap(b));
            } catch (Exception ignorado) {
            }
        });
    }

    private void responder(View item, long id, String resposta) {
        fundo.execute(() -> {
            try {
                JSONObject corpo = new JSONObject().put("resposta", resposta);
                JSONObject m = new JSONObject(new ApiCliente(this).postJson("/api/matches/" + id + "/resposta", corpo));
                runOnUiThread(() -> {
                    preencher(item, m);
                    if ("NAO_E".equals(resposta)) item.setVisibility(View.GONE);
                    Toast.makeText(this, "Resposta enviada", Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Erro: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    private void abrirMapa(JSONObject perdido, JSONObject encontrado) {
        try {
            String url = String.format(Locale.US,
                    "https://www.google.com/maps/dir/?api=1&origin=%f,%f&destination=%f,%f&travelmode=walking",
                    perdido.getDouble("latitude"), perdido.getDouble("longitude"),
                    encontrado.getDouble("latitude"), encontrado.getDouble("longitude"));
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this, "Nenhum app de mapa encontrado", Toast.LENGTH_SHORT).show();
        }
    }

    private static String juntar(JSONArray a) throws JSONException {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < a.length(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(a.getString(i));
        }
        return sb.length() == 0 ? "não identificadas" : sb.toString();
    }

    @Override
    protected void onDestroy() {
        fundo.shutdown();
        super.onDestroy();
    }
}
