package co.registro.movimientos;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Guarda solo ajustes de lectura y encabezados, nunca filas ni cuentas. */
final class PlantillaCsv {
    private static final int VERSION = 1;
    final int[] columnas;
    final boolean mesPrimero;
    final boolean positivosComoGasto;
    final boolean negativosComoGasto;
    final String moneda;
    final boolean fechaConfirmada;
    final char decimales;

    PlantillaCsv(int[] columnas, boolean mesPrimero, boolean positivosComoGasto,
                boolean negativosComoGasto, String moneda) {
        this(columnas, mesPrimero, positivosComoGasto, negativosComoGasto, moneda, false, (char) 0);
    }

    PlantillaCsv(int[] columnas, boolean mesPrimero, boolean positivosComoGasto,
                boolean negativosComoGasto, String moneda, boolean fechaConfirmada, char decimales) {
        this.columnas = columnas.clone();
        this.mesPrimero = mesPrimero;
        this.positivosComoGasto = positivosComoGasto;
        this.negativosComoGasto = negativosComoGasto;
        this.moneda = moneda;
        this.fechaConfirmada = fechaConfirmada;
        this.decimales = decimales;
    }

    String guardar(List<String> encabezados) throws JSONException {
        List<String> nombres = nombres(encabezados);
        JSONArray asignaciones = new JSONArray();
        for (int columna : columnas) {
            if (columna < 0) {
                asignaciones.put(JSONObject.NULL);
            } else {
                String nombre = nombres.get(columna);
                if (nombre.isEmpty() || nombre.length() > 160 || nombres.indexOf(nombre) != nombres.lastIndexOf(nombre))
                    throw new IllegalArgumentException("La plantilla necesita encabezados únicos en las columnas elegidas.");
                asignaciones.put(nombre);
            }
        }
        return new JSONObject().put("version", VERSION).put("columnas", asignaciones)
            .put("mesPrimero", mesPrimero).put("positivosComoGasto", positivosComoGasto)
            .put("negativosComoGasto", negativosComoGasto).put("moneda", moneda)
            .put("fechaConfirmada", fechaConfirmada).put("decimales", decimales == ',' ? "coma" : decimales == '.' ? "punto" : "").toString();
    }

    static PlantillaCsv cargar(String serializada, List<String> encabezados) throws JSONException {
        JSONObject json = new JSONObject(serializada);
        JSONArray asignaciones = json.getJSONArray("columnas");
        String moneda = json.getString("moneda").toUpperCase(Locale.ROOT);
        if (json.getInt("version") != VERSION || asignaciones.length() != ImportacionCsv.CAMPOS.length
                || !moneda.matches("[A-Z][A-Z0-9]{2,7}")) throw new JSONException("Plantilla incompatible");
        List<String> nombres = nombres(encabezados);
        int[] columnas = new int[asignaciones.length()];
        for (int i = 0; i < columnas.length; i++) {
            columnas[i] = -1;
            if (asignaciones.isNull(i)) continue;
            String nombre = asignaciones.getString(i);
            int columna = nombres.indexOf(nombre);
            if (columna < 0 || nombre.isEmpty() || columna != nombres.lastIndexOf(nombre))
                throw new IllegalArgumentException("Los encabezados cambiaron o son ambiguos. Asigna las columnas de nuevo.");
            columnas[i] = columna;
        }
        if (columnas[0] < 0 || columnas[1] < 0 || columnas[0] == columnas[1])
            throw new JSONException("Plantilla sin fecha o monto");
        return new PlantillaCsv(columnas, json.getBoolean("mesPrimero"), json.getBoolean("positivosComoGasto"),
            json.getBoolean("negativosComoGasto"), moneda, json.optBoolean("fechaConfirmada", false),
            "coma".equals(json.optString("decimales")) ? ',' : "punto".equals(json.optString("decimales")) ? '.' : (char) 0);
    }

    private static List<String> nombres(List<String> encabezados) {
        List<String> nombres = new ArrayList<>();
        for (String encabezado : encabezados) nombres.add(Movimiento.normalizarAlias(encabezado));
        return nombres;
    }
}
