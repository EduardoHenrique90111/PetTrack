package br.com.faro.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.Instant;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Lista os avisos do contato salvo; tocar num aviso abre a comparação do match. */
public class AvisosActivity extends Activity {

    private final ExecutorService fundo = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        setContentView(R.layout.activity_lista);
        ((TextView) findViewById(R.id.titulo)).setText(R.string.meus_avisos);
        TextView resumo = findViewById(R.id.resumo);
        LinearLayout lista = findViewById(R.id.lista);
        String contato = Preferencias.contato(this);
        resumo.setText("Carregando avisos de " + contato + "...");

        fundo.execute(() -> {
            try {
                JSONArray avisos = new JSONArray(new ApiCliente(this).get("/api/notificacoes?contato=" + ApiCliente.codificar(contato)));
                runOnUiThread(() -> {
                    resumo.setText(avisos.length() == 0 ? "Nenhum aviso ainda." : avisos.length() + " aviso(s)");
                    for (int i = 0; i < avisos.length(); i++) {
                        JSONObject a = avisos.optJSONObject(i);
                        lista.addView(cartao(a));
                        if (i == 0) Preferencias.salvarUltimoAvisoVisto(this, a.optLong("id"));
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> resumo.setText("Não foi possível carregar: " + e.getMessage()));
            }
        });
    }

    private View cartao(JSONObject a) {
        TextView t = new TextView(this);
        long quando = Instant.parse(a.optString("enviadaEm")).toEpochMilli();
        t.setText(a.optString("mensagem") + "\n" + DateUtils.getRelativeTimeSpanString(quando));
        t.setBackgroundResource(R.drawable.fundo_cartao);
        int p = Math.round(16 * getResources().getDisplayMetrics().density);
        t.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = p / 2 + p / 4;
        t.setLayoutParams(lp);
        long matchId = a.optLong("matchId", -1);
        if (matchId > 0) {
            t.setOnClickListener(v -> startActivity(new Intent(this, MatchesActivity.class)
                    .putExtra(MatchesActivity.EXTRA_MATCH_ID, matchId)));
        }
        return t;
    }

    @Override
    protected void onDestroy() {
        fundo.shutdown();
        super.onDestroy();
    }
}
