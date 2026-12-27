package co.registro.movimientos;

import android.content.Context;
import android.database.Cursor;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.json.JSONException;
import org.json.JSONObject;

/** Vista local: el registro de captura no es la hora real de un gasto. */
final class VistasLocales {
    static final String CUALQUIERA = "*";
    private static final String ARCHIVO = "vistas_locales_v1";
    private static final String HORA = "hora_real_v1:";
    private static final String PRESET = "filtro_v1:";
    private VistasLocales() { }

    static boolean gasto(JSONObject item) {
        return item != null && "completo".equals(item.optString("estado"))
            && "gasto".equals(item.optString("tipo")) && item.optString("transferenciaId").isEmpty();
    }

    static long centavos(JSONObject item) {
        return new java.math.BigDecimal(item.optString("monto")).movePointRight(2).longValueExact();
    }

    static Long umbral(List<Long> historico) {
        if (historico.size() < 5) return null;
        ArrayList<Long> valores = new ArrayList<>(historico);
        Collections.sort(valores);
        int mitad = valores.size() / 2;
        long mediana = valores.size() % 2 == 0
            ? (valores.get(mitad - 1) + valores.get(mitad) + 1) / 2 : valores.get(mitad);
        return Math.multiplyExact(mediana, 2L);
    }

    static boolean inusual(long monto, Long umbral) {
        return umbral != null && monto > umbral;
    }

    static LocalDateTime leerHora(String anotada, LocalDate fecha) {
        if (anotada == null || anotada.isEmpty()) return null;
        try {
            LocalDateTime instante = LocalDateTime.parse(anotada);
            return fecha.equals(instante.toLocalDate()) ? instante : null;
        } catch (java.time.format.DateTimeParseException error) { return null; }
    }

    static LocalTime hora24(String texto) {
        if (texto == null || !texto.matches("(?:[01][0-9]|2[0-3]):[0-5][0-9]"))
            throw new IllegalArgumentException("Escribe una hora como 08:35 o 21:10.");
        return LocalTime.parse(texto);
    }

    static int franja(LocalDateTime fechaHora) { return fechaHora == null ? 4 : fechaHora.getHour() / 6; }

    static long antiguedad(LocalDate ultima, LocalDate hoy) {
        return ultima == null ? -1 : ChronoUnit.DAYS.between(ultima, hoy);
    }

    static Map<String, LocalDate> actividad(Context contexto, LocalDate hasta) {
        Map<String, LocalDate> fechas = new HashMap<>();
        try (Cursor c = Registro.db(contexto).rawQuery(
                "SELECT cuenta_id,MAX(fecha) FROM apuntes_de_cuenta WHERE fecha<=? GROUP BY cuenta_id",
                new String[]{hasta.toString()})) {
            while (c.moveToNext()) fechas.put(c.getString(0), LocalDate.parse(c.getString(1)));
        }
        return fechas;
    }

    private static android.content.SharedPreferences datos(Context contexto) {
        return contexto.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE);
    }

    static LocalDateTime hora(Context contexto, JSONObject item) {
        return leerHora(datos(contexto).getString(HORA + item.optString("id"), null),
            LocalDate.parse(item.optString("fechaCivil")));
    }

    static boolean guardarHora(Context contexto, JSONObject item, LocalTime hora) {
        if (!CanalApp.esPruebas(contexto) || !gasto(item) || item.optString("id").isEmpty()) return false;
        android.content.SharedPreferences.Editor editor = datos(contexto).edit();
        String clave = HORA + item.optString("id");
        return (hora == null ? editor.remove(clave)
            : editor.putString(clave, LocalDate.parse(item.optString("fechaCivil")).atTime(hora).toString())).commit();
    }

    static final class Filtro {
        final String id, nombre, moneda, categoria;
        final YearMonth mes;
        final int meses;
        final boolean movil;

        Filtro(String id, String nombre, String moneda, String categoria, YearMonth mes, int meses, boolean movil) {
            this.id = id; this.nombre = nombre; this.moneda = moneda; this.categoria = categoria;
            this.mes = mes; this.meses = meses; this.movil = movil;
        }

        YearMonth fin(YearMonth actual) { return movil ? actual : mes; }
        YearMonth inicio(YearMonth actual) { return fin(actual).minusMonths(meses - 1); }

        boolean incluye(JSONObject item) {
            return item != null && "completo".equals(item.optString("estado")) && moneda.equals(item.optString("moneda"))
                && (CUALQUIERA.equals(categoria) || categoria.equals(item.optString("categoriaId")));
        }
    }

    static ArrayList<Filtro> filtros(Context contexto) {
        ArrayList<Filtro> filtros = new ArrayList<>();
        for (Map.Entry<String, ?> entrada : datos(contexto).getAll().entrySet()) {
            if (!entrada.getKey().startsWith(PRESET) || !(entrada.getValue() instanceof String)) continue;
            try {
                JSONObject j = new JSONObject((String) entrada.getValue());
                int meses = j.getInt("meses");
                if (meses != 1 && meses != 3) continue;
                filtros.add(new Filtro(entrada.getKey().substring(PRESET.length()), j.getString("nombre"),
                    j.getString("moneda"), j.getString("categoria"), YearMonth.parse(j.getString("mes")),
                    meses, j.getBoolean("movil")));
            } catch (JSONException | java.time.format.DateTimeParseException ignorar) { }
        }
        filtros.sort(java.util.Comparator.comparing(f -> f.nombre, String.CASE_INSENSITIVE_ORDER));
        return filtros;
    }

    static boolean guardarFiltro(Context contexto, Filtro filtro) {
        if (!CanalApp.esPruebas(contexto) || filtro.nombre.trim().isEmpty() || filtro.nombre.length() > 60
                || filtro.meses != 1 && filtro.meses != 3 || filtros(contexto).size() >= 30)
            throw new IllegalArgumentException("Usa un nombre de hasta 60 caracteres y un máximo de 30 filtros.");
        try {
            String valor = new JSONObject().put("nombre", filtro.nombre.trim()).put("moneda", filtro.moneda)
                .put("categoria", filtro.categoria).put("mes", filtro.mes.toString())
                .put("meses", filtro.meses).put("movil", filtro.movil).toString();
            return datos(contexto).edit().putString(PRESET + UUID.randomUUID().toString(), valor).commit();
        } catch (JSONException error) { throw new IllegalStateException(error); }
    }

    static boolean quitarFiltro(Context contexto, Filtro filtro) {
        return CanalApp.esPruebas(contexto) && datos(contexto).edit().remove(PRESET + filtro.id).commit();
    }

    static int dia(LocalDate fecha) { return fecha.getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue(); }
}
