package co.registro.movimientos;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

final class DatosPublicos {
    static final String TRM = "trm";
    static final String IPC = "ipc";
    static final String SFC = "directorio_sfc";
    private static final String DATOS = "https://www.datos.gov.co/resource/";
    private static final String TRM_URL = DATOS + "32sa-8pi3.json?$order=vigenciadesde%20DESC&$limit=5";
    private static final String SFC_URL = DATOS + "sr9n-792w.json?$select=tipo_entidad%2Ccod_entidad%2Crazon_social&$limit=1000";
    private static final String DANE = "https://www.dane.gov.co";
    private static final String IPC_PAGINA = DANE
        + "/index.php/estadisticas-por-tema/precios-y-costos/indice-de-precios-al-consumidor-ipc";
    private static final Pattern IPC_ANEXO = Pattern.compile(
        "href=[\"'](/files/operaciones/IPC/[a-z]{3}20[0-9]{2}/anex-IPC-Variacion-[a-z]{3}20[0-9]{2}\\.xlsx)[\"']");

    private DatosPublicos() {}

    static Dato consultar(String id, Actualizaciones.ConsultaReview consulta, LocalDate hoy) throws Exception {
        switch (id) {
            case TRM: return trm(consulta, hoy);
            case IPC: return ipc(consulta, hoy);
            case SFC: return directorio(consulta, hoy);
            default: throw new IOException("Indicador desconocido.");
        }
    }

    static final class Dato {
        final String id;
        final String valor;
        final String fuente;
        final LocalDate desde;
        final LocalDate hasta;
        final long consultado;

        Dato(String id, String valor, String fuente, LocalDate desde, LocalDate hasta, long consultado) {
            this.id = id;
            this.valor = valor;
            this.fuente = fuente;
            this.desde = desde;
            this.hasta = hasta;
            this.consultado = consultado;
        }

        boolean vencido(LocalDate hoy) {
            if (SFC.equals(id)) return hoy.isAfter(desde.plusDays(7));
            if (IPC.equals(id)) return YearMonth.from(hoy).isAfter(YearMonth.from(hasta).plusMonths(1))
                && hoy.getDayOfMonth() > 10 || YearMonth.from(hoy).isAfter(YearMonth.from(hasta).plusMonths(2));
            return hoy.isBefore(desde) || hoy.isAfter(hasta);
        }
    }

    static Dato trm(Actualizaciones.ConsultaReview consulta, LocalDate hoy) throws Exception {
        String json = Actualizaciones.leerHttps(TRM_URL, "application/json", 64 * 1024, consulta, null);
        return leerTrm(json, hoy, System.currentTimeMillis());
    }

    static Dato leerTrm(String json, LocalDate hoy, long consultado) throws Exception {
        JSONArray filas = new JSONArray(json);
        for (int i = 0; i < filas.length(); i++) {
            JSONObject fila = filas.getJSONObject(i);
            LocalDate desde = LocalDate.parse(fila.getString("vigenciadesde").substring(0, 10));
            LocalDate hasta = LocalDate.parse(fila.getString("vigenciahasta").substring(0, 10));
            if (!hoy.isBefore(desde) && !hoy.isAfter(hasta) && "COP".equals(fila.getString("unidad"))) {
                BigDecimal tasa = new BigDecimal(fila.getString("valor"));
                if (tasa.signum() > 0 && tasa.compareTo(BigDecimal.valueOf(100_000)) < 0)
                    return new Dato(TRM, tasa.toPlainString(), TRM_URL, desde, hasta, consultado);
            }
        }
        throw new IOException("Sin TRM oficial vigente.");
    }

    static Dato ipc(Actualizaciones.ConsultaReview consulta, LocalDate hoy) throws Exception {
        String pagina = Actualizaciones.leerHttps(IPC_PAGINA, "text/html", 256 * 1024, consulta, null);
        Matcher enlace = IPC_ANEXO.matcher(pagina);
        if (!enlace.find()) throw new IOException("No se encontró el anexo nacional del DANE.");
        String fuente = DANE + enlace.group(1);
        byte[] archivo = Actualizaciones.leerHttpsBinario(fuente, 1024 * 1024, consulta);
        return IpcDane.leer(archivo, fuente, hoy, System.currentTimeMillis());
    }

    static Dato directorio(Actualizaciones.ConsultaReview consulta, LocalDate hoy) throws Exception {
        String json = Actualizaciones.leerHttps(SFC_URL, "application/json", 512 * 1024, consulta, null);
        JSONArray filas = new JSONArray(json);
        if (filas.length() < 200 || filas.length() >= 1000) throw new IOException("Directorio oficial incompleto.");
        HashSet<String> claves = new HashSet<>();
        JSONArray depurado = new JSONArray();
        for (int i = 0; i < filas.length(); i++) {
            JSONObject fila = filas.getJSONObject(i);
            String clave = fila.getString("tipo_entidad") + "/" + fila.getString("cod_entidad");
            String nombre = fila.getString("razon_social").trim();
            if (!clave.matches("[0-9]{1,6}/[0-9]{1,8}") || nombre.length() < 2 || nombre.length() > 240 || !claves.add(clave))
                throw new IOException("Directorio oficial inconsistente.");
            depurado.put(new JSONArray().put(clave).put(nombre));
        }
        return new Dato(SFC, depurado.toString(), SFC_URL, hoy, hoy.plusDays(7), System.currentTimeMillis());
    }

    static void guardar(Context contexto, Dato dato) {
        ContentValues registro = new ContentValues();
        registro.put("id", dato.id);
        registro.put("valor", dato.valor);
        registro.put("fuente", dato.fuente);
        registro.put("desde", dato.desde.toString());
        registro.put("hasta", dato.hasta.toString());
        registro.put("consultado_ms", dato.consultado);
        android.database.sqlite.SQLiteDatabase db = Registro.db(contexto);
        try (Cursor previo = db.rawQuery("SELECT desde FROM datos_publicos WHERE id=?", new String[]{dato.id})) {
            if (previo.moveToFirst() && LocalDate.parse(previo.getString(0)).isAfter(dato.desde)) return;
        }
        db.replaceOrThrow("datos_publicos", null, registro);
    }

    static Dato leer(Context contexto, String id) {
        try (Cursor fila = Registro.db(contexto).rawQuery(
                "SELECT valor,fuente,desde,hasta,consultado_ms FROM datos_publicos WHERE id=?", new String[]{id})) {
            if (!fila.moveToFirst()) return null;
            return new Dato(id, fila.getString(0), fila.getString(1), LocalDate.parse(fila.getString(2)),
                LocalDate.parse(fila.getString(3)), fila.getLong(4));
        }
    }

    static ArrayList<Registro.Opcion> entidades(Context contexto) {
        Dato dato = leer(contexto, SFC);
        if (dato == null) return null;
        try {
            JSONArray filas = new JSONArray(dato.valor);
            ArrayList<Registro.Opcion> lista = new ArrayList<>();
            for (int i = 0; i < filas.length(); i++) {
                JSONArray fila = filas.getJSONArray(i);
                lista.add(new Registro.Opcion(fila.getString(0), fila.getString(1)));
            }
            lista.sort(java.util.Comparator.comparing(opcion -> opcion.nombre, String.CASE_INSENSITIVE_ORDER));
            return lista;
        } catch (org.json.JSONException desconocido) {
            return null;
        }
    }
}
