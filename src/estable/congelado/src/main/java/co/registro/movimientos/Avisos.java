package co.registro.movimientos;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Telephony;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public final class Avisos extends NotificationListenerService {
    @Override public void onNotificationPosted(StatusBarNotification aviso) {
        if ((aviso.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        String paquete = aviso.getPackageName();
        String banco = Movimiento.bancoDePaquete(paquete);
        String origen;
        if (!banco.isEmpty()) {
            origen = banco;
        } else if (paquete.equals("com.google.android.gm")) {
            origen = "Gmail";
        } else if (paquete.equals(Telephony.Sms.getDefaultSmsPackage(this))
                || paquete.equals("com.google.android.apps.messaging")
                || paquete.equals("com.samsung.android.messaging")
                || paquete.equals("com.android.messaging")) {
            origen = "SMS";
        } else {
            return;
        }
        Bundle extras = aviso.getNotification().extras;
        CharSequence cuerpo = extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
        if (cuerpo == null) cuerpo = extras.getCharSequence(Notification.EXTRA_TEXT);
        if (cuerpo == null) return;
        CharSequence titulo = extras.getCharSequence(Notification.EXTRA_TITLE, "");
        Movimiento movimiento = Movimiento.leer(titulo + "\n" + cuerpo, banco);
        if (movimiento == null) return;
        String clave = aviso.getKey() + "/" + aviso.getPostTime();
        String id = Registro.guardar(this, movimiento, origen, clave, aviso.getPostTime());
        if (id != null) recordar(id, movimiento.ingreso);
    }

    private void recordar(String id, boolean ingreso) {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager gestor = getSystemService(NotificationManager.class);
        gestor.createNotificationChannel(new NotificationChannel(
            "motivos", "Motivos pendientes", NotificationManager.IMPORTANCE_DEFAULT));
        Intent abrir = new Intent(this, Inicio.class).putExtra("movimiento", id);
        PendingIntent accion = PendingIntent.getActivity(this, id.hashCode(), abrir, PendingIntent.FLAG_IMMUTABLE);
        gestor.notify(id, 1, new Notification.Builder(this, "motivos")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(ingreso ? "¿De dónde salió este ingreso?" : "¿En qué gastaste?")
            .setContentIntent(accion).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE)
            .build());
    }
}
