package co.registro.movimientos;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;

/** Gestiona únicamente el icono de inicio de Review. */
final class IconoLanzador {
    static final String CLASICO = "clasico";
    // Nombre interno heredado: conserva la selección guardada y el alias al actualizar.
    static final String CIRUELA = "ciruela";
    private static final String PREFS = "icono_lanzador_review";
    private static final String CLAVE = "seleccion";

    private IconoLanzador() {}

    static String seleccionado(Context context) {
        String valor = preferencias(context).getString(CLAVE, CLASICO);
        return CIRUELA.equals(valor) ? CIRUELA : CLASICO;
    }

    /**
     * Enciende primero la nueva entrada y luego apaga la anterior: nunca deja
     * el paquete sin una actividad de inicio habilitada. La preferencia se guarda
     * al final; si el proceso muere a mitad, reparar() restaura la opción guardada.
     */
    static boolean aplicar(Context context, String opcion) {
        String nueva = CIRUELA.equals(opcion) ? CIRUELA : CLASICO;
        String vieja = seleccionado(context);
        PackageManager pm = context.getPackageManager();
        ComponentName componenteNuevo = componente(context, nueva);
        ComponentName componenteViejo = componente(context, vieja);
        try {
            pm.setComponentEnabledSetting(componenteNuevo, PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP);
            if (!nueva.equals(vieja)) {
                pm.setComponentEnabledSetting(componenteViejo, PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP);
            }
            if (!preferencias(context).edit().putString(CLAVE, nueva).commit()) {
                // Restaura el estado coherente si no se pudo persistir la selección.
                if (!nueva.equals(vieja)) {
                    pm.setComponentEnabledSetting(componenteViejo, PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                        PackageManager.DONT_KILL_APP);
                    pm.setComponentEnabledSetting(componenteNuevo, PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP);
                }
                return false;
            }
            return true;
        } catch (RuntimeException error) {
            // La entrada clásica es el rescate conocido y evita perder el acceso al inicio.
            try {
                pm.setComponentEnabledSetting(componente(context, CLASICO), PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP);
                pm.setComponentEnabledSetting(componente(context, CIRUELA), PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP);
                preferencias(context).edit().putString(CLAVE, CLASICO).commit();
            } catch (RuntimeException ignorado) {
                // No ocultar la excepción del sistema a quien llama: se informa fallo.
            }
            return false;
        }
    }

    /** Normaliza las dos entradas después de instalar/actualizar o reabrir la app. */
    static void reparar(Context context) {
        String opcion = seleccionado(context);
        PackageManager pm = context.getPackageManager();
        try {
            pm.setComponentEnabledSetting(componente(context, opcion), PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP);
            pm.setComponentEnabledSetting(componente(context, CIRUELA.equals(opcion) ? CLASICO : CIRUELA),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        } catch (RuntimeException error) {
            try {
                pm.setComponentEnabledSetting(componente(context, CLASICO), PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP);
                pm.setComponentEnabledSetting(componente(context, CIRUELA), PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP);
                preferencias(context).edit().putString(CLAVE, CLASICO).commit();
            } catch (RuntimeException ignorado) {
                // Inicio continúa; el sistema conserva el último estado aplicado.
            }
        }
    }

    private static ComponentName componente(Context context, String opcion) {
        // El package de instalación de Review lleva el sufijo .prueba, mientras
        // que los nombres de clase del manifiesto siguen el namespace Java.
        return new ComponentName(context.getPackageName(), Inicio.class.getPackage().getName()
            + (CIRUELA.equals(opcion) ? ".InicioCiruela" : ".InicioClasico"));
    }

    private static SharedPreferences preferencias(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
