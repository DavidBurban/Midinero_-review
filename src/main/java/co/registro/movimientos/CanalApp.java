package co.registro.movimientos;

import android.content.Context;

final class CanalApp {
    private CanalApp() {}
    static boolean esReview(Context contexto) {
        String paquete = contexto.getPackageName();
        return "co.registro.movimientos.prueba".equals(paquete)
            || esPruebas(contexto);
    }
    static boolean esPruebas(Context contexto) {
        return "co.registro.movimientos.prueba.independiente".equals(contexto.getPackageName());
    }
}
