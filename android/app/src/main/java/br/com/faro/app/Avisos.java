package br.com.faro.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

public final class Avisos {
    static final String CANAL = "avisos_match";

    private Avisos() {}

    public static void criarCanal(Context c) {
        NotificationChannel canal = new NotificationChannel(CANAL, c.getString(R.string.canal_avisos),
                NotificationManager.IMPORTANCE_HIGH);
        canal.setDescription("Quando aparece um animal parecido com o seu pet");
        c.getSystemService(NotificationManager.class).createNotificationChannel(canal);
    }

    public static void mostrar(Context c, long id, String mensagem, long matchId) {
        mostrar(c, id, "PetTrack: animal parecido", mensagem, matchId);
    }

    public static void mostrar(Context c, long id, String titulo, String mensagem, long matchId) {
        Intent abrir = matchId > 0
                ? new Intent(c, MatchesActivity.class).putExtra(MatchesActivity.EXTRA_MATCH_ID, matchId)
                : new Intent(c, AvisosActivity.class);
        PendingIntent pi = PendingIntent.getActivity(c, (int) id, abrir,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(c, CANAL)
                .setSmallIcon(R.drawable.ic_pata)
                .setContentTitle(titulo)
                .setContentText(mensagem)
                .setStyle(new Notification.BigTextStyle().bigText(mensagem))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();
        c.getSystemService(NotificationManager.class).notify((int) id, n);
    }
}
