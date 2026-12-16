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
        return datos(contexto).getBoolean("aceptado", false);
    }

    static synchronized void guardar(Context contexto, boolean concede) {
        datos(contexto).edit().putBoolean("aceptado", concede).apply();
    }

    static boolean permitidoPorAndroid(Context contexto) {
        NotificationManager gestor = contexto.getSystemService(NotificationManager.class);
        return gestor != null && gestor.isNotificationListenerAccessGranted(new ComponentName(contexto, Avisos.class));
    }

    static boolean puedeLeer(Context contexto) {
        return concedido(contexto) && permitidoPorAndroid(contexto);
    }
}
