package co.registro.movimientos;

import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;

final class ConsentimientoAvisos {
    private ConsentimientoAvisos() {}

    private static SharedPreferences datos(Context contexto) {
        return contexto.getSharedPreferences("lectura_avisos", Context.MODE_PRIVATE);
    }

    static boolean concedido(Context contexto) {
        SharedPreferences preferencias = datos(contexto);
        boolean aceptado = preferencias.getBoolean("aceptado", false);
        return !CanalApp.esPruebas(contexto) ? aceptado
            : PrivacidadReview.consentimientoVigente(aceptado, preferencias.getInt("revision_privacidad", 0));
    }

    static synchronized void guardar(Context contexto, boolean concede) {
        datos(contexto).edit().putBoolean("aceptado", concede)
            .putInt("revision_privacidad", concede ? PrivacidadReview.REVISION_AVISOS : 0).apply();
    }

    static boolean permitidoPorAndroid(Context contexto) {
        NotificationManager gestor = contexto.getSystemService(NotificationManager.class);
        return gestor != null && gestor.isNotificationListenerAccessGranted(new ComponentName(contexto, Avisos.class));
    }

    static boolean puedeLeer(Context contexto) {
        return concedido(contexto) && permitidoPorAndroid(contexto);
    }
}
