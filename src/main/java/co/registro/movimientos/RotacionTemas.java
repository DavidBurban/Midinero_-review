package co.registro.movimientos;

import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Set;

final class RotacionTemas {
    private RotacionTemas() {}

    static ExperienciaVisual actual(SharedPreferences preferencias, long ahora) {
        ExperienciaVisual fija = ExperienciaVisual.guardada(preferencias.getString("tema", null),
            preferencias.getBoolean("modo_azul", false));
        long intervalo = preferencias.getLong("rotacion_ms", 0);
        if (intervalo <= 0) return fija;
        Set<String> seleccionados = preferencias.getStringSet("rotacion_temas", java.util.Collections.emptySet());
        ArrayList<ExperienciaVisual> temas = new ArrayList<>();
        for (ExperienciaVisual tema : ExperienciaVisual.values()) {
            if (seleccionados.contains(tema.name())) temas.add(tema);
        }
        if (temas.size() < 2) return fija;
        int inicio = Math.max(temas.indexOf(fija), 0);
        long origen = preferencias.getLong("rotacion_desde", ahora);
        long vueltas = Math.max(0, ahora - origen) / intervalo;
        return temas.get((int) ((inicio + vueltas) % temas.size()));
    }
}
