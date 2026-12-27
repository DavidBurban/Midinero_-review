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
    private final java.util.concurrent.ExecutorService trabajo =
        java.util.concurrent.Executors.newSingleThreadExecutor();

    @Override public void onDestroy() {
        trabajo.shutdown();
        super.onDestroy();
    }

    @Override public void onNotificationPosted(StatusBarNotification aviso) {
        boolean review = CanalApp.esReview(this);
        if (review && !ConsentimientoAvisos.puedeLeer(this)) return;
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
        trabajo.execute(() -> {
            try {
                if (review) {
                    synchronized (ConsentimientoAvisos.class) {
                        if (ConsentimientoAvisos.puedeLeer(this)) procesar(aviso, banco, origen, true);
                    }
                } else {
                    procesar(aviso, banco, origen, false);
                }
            } catch (RuntimeException error) {
                // No conservar mensajes ni excepciones que pudieran incluir información de un aviso.
                android.util.Log.w("MiDinero", "No se pudo registrar el aviso");
            }
        });
    }

    private void procesar(StatusBarNotification aviso, String banco, String origen, boolean soloCuentasActivas) {
        if (soloCuentasActivas && !CatalogoLocal.tieneCuentaActiva(this, banco.isEmpty() ? null : banco)) return;
        Bundle extras = aviso.getNotification().extras;
        if (extras == null) return;
        CharSequence cuerpo = extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
        if (cuerpo == null) cuerpo = extras.getCharSequence(Notification.EXTRA_TEXT);
        if (cuerpo == null) return;
        CharSequence titulo = extras.getCharSequence(Notification.EXTRA_TITLE, "");
        String texto = titulo + "\n" + cuerpo;
        if (texto.length() > 12000) return;
        Movimiento movimiento = Movimiento.leer(texto, banco);
        if (movimiento == null) return;
        if (soloCuentasActivas && banco.isEmpty()
                && !CatalogoLocal.tieneCuentaActiva(this, movimiento.bancoReportante)) return;
        String clave = aviso.getKey() + "/" + aviso.getPostTime();
        String id = Registro.guardar(this, movimiento, origen, clave, aviso.getPostTime(), texto);
        if (id != null) recordar(id, movimiento.ingreso, !Registro.duplicados(this, id).isEmpty());
    }

    private void recordar(String id, boolean ingreso, boolean duplicado) {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager gestor = getSystemService(NotificationManager.class);
        gestor.createNotificationChannel(new NotificationChannel(
            "motivos", "Motivos pendientes", NotificationManager.IMPORTANCE_DEFAULT));
        Intent abrir = new Intent(this, Inicio.class).putExtra("movimiento", id);
        PendingIntent accion = PendingIntent.getActivity(this, id.hashCode(), abrir, PendingIntent.FLAG_IMMUTABLE);
        gestor.notify(id, 1, new Notification.Builder(this, "motivos")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(duplicado ? "Posible aviso duplicado" : ingreso ? "¿De dónde salió este ingreso?" : "¿En qué gastaste?")
            .setContentIntent(accion).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE)
            .build());
    }
}
