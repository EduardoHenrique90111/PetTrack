package br.com.faro.app;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class VerificadorAvisosJob extends JobService {
    private static final int ID_JOB = 4242;
    private final ExecutorService fundo = Executors.newSingleThreadExecutor();

    public static void agendar(Context c) {
        JobInfo job = new JobInfo.Builder(ID_JOB, new ComponentName(c, VerificadorAvisosJob.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(15 * 60 * 1000L)
                .setPersisted(true)
                .build();
        c.getSystemService(JobScheduler.class).schedule(job);
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        fundo.execute(() -> {
            boolean repetir = false;
            try {
                verificar(this);
            } catch (Exception e) {
                repetir = true;
            }
            jobFinished(params, repetir);
        });
        return true;
    }

    static void verificar(Context c) throws Exception {
        if (!Preferencias.conectado(c)) return;
        JSONArray avisos = new JSONArray(new ApiCliente(c).get("/api/notificacoes"));
        long ultimo = Preferencias.ultimoAvisoVisto(c), maior = ultimo;
        // Na primeira verificação depois de entrar, só anota onde parou: antes o celular mostrava
        // de uma vez todos os avisos antigos da conta.
        boolean primeira = ultimo <= 0;
        for (int i = 0; i < avisos.length(); i++) {
            JSONObject a = avisos.getJSONObject(i);
            long id = a.getLong("id");
            if (id <= ultimo) break;
            if (!primeira && !a.optBoolean("lida")) {
                long matchId = a.isNull("matchId") ? -1 : a.optLong("matchId", -1);
                String titulo = !a.isNull("conversaId") ? "PetTrack: nova mensagem"
                        : matchId > 0 ? "PetTrack: animal parecido" : "PetTrack: aviso";
                Avisos.mostrar(c, id, titulo, a.getString("mensagem"), a.isNull("conversaId") ? matchId : -1);
            }
            maior = Math.max(maior, id);
        }
        Preferencias.salvarUltimoAvisoVisto(c, maior);
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }
}
