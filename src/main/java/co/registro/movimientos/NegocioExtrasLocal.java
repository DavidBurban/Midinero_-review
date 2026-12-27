package co.registro.movimientos;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.json.JSONException;
import org.json.JSONObject;

/** Herramientas de consulta y datos auxiliares. No escribe movimientos ni saldos. */
final class NegocioExtrasLocal {
    static final String[] ETAPAS = {"Estimada", "Ganada", "Recibida"};
    static final String[] MARCAS = {"Sin clasificar", "Aporte del dueño", "Retiro del dueño", "Venta"};
    // https://www.banrep.gov.co/es/print/pdf/node/56394#page=13
    static final int[] DENOMINACIONES_COP = {100000,50000,20000,10000,5000,2000,1000,500,200,100,50,20,10,5};
    private static final String COMISION = "negocio_comision_v1:";
    private static final String PROPIETARIO = "negocio_propietario_v1:";
    private NegocioExtrasLocal() { }

    static long centavos(String valor) {
        String entrada = valor.trim();
        if (!entrada.matches("\\d{1,12}([.,]\\d{1,2})?")) throw new IllegalArgumentException("Escribe un monto positivo sin separador de miles.");
        return new BigDecimal(entrada.replace(',', '.')).movePointRight(2).longValueExact();
    }

    static long arqueo(int[] cantidades) {
        if (cantidades.length != DENOMINACIONES_COP.length) throw new IllegalArgumentException();
        long total = 0;
        for (int i = 0; i < cantidades.length; i++) {
            if (cantidades[i] < 0 || cantidades[i] > 999999) throw new IllegalArgumentException("Revisa las cantidades del arqueo.");
            total += (long) cantidades[i] * DENOMINACIONES_COP[i] * 100L;
        }
        return total;
    }

    static BigDecimal hora(long netoCent, int minutos) {
        if (minutos < 1 || minutos > 1440) throw new IllegalArgumentException("Escribe entre 1 y 1.440 minutos.");
        return BigDecimal.valueOf(netoCent, 2).multiply(BigDecimal.valueOf(60))
            .divide(BigDecimal.valueOf(minutos), 2, RoundingMode.HALF_UP);
    }

    static boolean contabilizado(JSONObject item, String tipo) {
        return item != null && "completo".equals(item.optString("estado"))
            && tipo.equals(item.optString("tipo")) && item.optString("transferenciaId").isEmpty();
    }

    static boolean admiteMarca(JSONObject item, int marca) {
        return marca == 0 || (marca == 1 || marca == 3) && contabilizado(item, "ingreso")
            || marca == 2 && contabilizado(item, "gasto")
            || (marca == 1 || marca == 2) && contabilizado(item, "transferencia");
    }

    static boolean admiteTurno(JSONObject item, String moneda) {
        return item != null && moneda.equals(item.optString("moneda"))
            && (contabilizado(item, "ingreso") || contabilizado(item, "gasto"));
    }

    static boolean admiteEstimacion(JSONObject item) {
        return item != null && "completo".equals(item.optString("estado"))
            && "COP".equals(item.optString("moneda")) && !item.isNull("gmfCent")
            && item.optLong("gmfCent", -1) >= 0 && !item.optString("cuentaOrigenId").isEmpty()
            && !"ingreso".equals(item.optString("tipo"));
    }

    static boolean admiteCargo(JSONObject estimacion, JSONObject cargo) {
        return admiteEstimacion(estimacion) && contabilizado(cargo, "gasto")
            && "COP".equals(cargo.optString("moneda"))
            && !estimacion.optString("id").equals(cargo.optString("id"))
            && estimacion.optString("cuentaOrigenId").equals(cargo.optString("cuentaOrigenId"));
    }

    static long movimientoCent(JSONObject item) {
        return new BigDecimal(item.optString("monto")).movePointRight(2).longValueExact();
    }

    static final class Comision {
        final String id, nombre, moneda, vinculo, mes;
        final long montoCent;
        final int etapa;

        Comision(String id, String nombre, String moneda, long montoCent, int etapa, String vinculo, String mes) {
            this.id = id; this.nombre = nombre; this.moneda = moneda; this.montoCent = montoCent;
            this.etapa = etapa; this.vinculo = vinculo; this.mes = mes;
        }
    }

    static List<Comision> comisiones(Context contexto, YearMonth mes, String moneda) {
        List<Comision> lista = new ArrayList<>();
        try (Cursor c = Registro.db(contexto).rawQuery("SELECT clave,valor FROM preferencias WHERE clave GLOB ? ORDER BY rowid DESC",
                new String[]{COMISION + "*"})) {
            while (c.moveToNext()) {
                try {
                    JSONObject val = new JSONObject(c.getString(1));
                    int etapa = val.getInt("etapa");
                    if (etapa < 0 || etapa >= ETAPAS.length || !mes.toString().equals(val.optString("mes"))
                            || !moneda.equals(val.optString("moneda"))) continue;
                    long monto = val.getLong("monto");
                    if (monto < 1 || monto > 99_999_999_999_999L) continue;
                    lista.add(new Comision(c.getString(0).substring(COMISION.length()), val.getString("nombre"),
                        moneda, monto, etapa, val.optString("vinculo"), mes.toString()));
                } catch (JSONException ignorado) { }
            }
        }
        return lista;
    }

    static synchronized void guardarComision(Context contexto, String id, String nombre,
            String moneda, long montoCent, int etapa, String vinculo, YearMonth mes) {
        if (!CanalApp.esPruebas(contexto) || nombre.trim().isEmpty() || nombre.length() > 80
                || montoCent <= 0 || montoCent > 99_999_999_999_999L || etapa < 0 || etapa >= ETAPAS.length)
            throw new IllegalArgumentException("Revisa el nombre, monto y estado.");
        if (!vinculo.isEmpty()) {
            JSONObject existente = Registro.detalle(contexto, vinculo);
            if (etapa != 2 || !contabilizado(existente, "ingreso") || !moneda.equals(existente.optString("moneda")))
                throw new IllegalArgumentException("El vínculo debe ser un ingreso confirmado en la misma moneda.");
        }
        try {
            guardar(contexto, COMISION + (id == null ? UUID.randomUUID().toString() : id),
                new JSONObject().put("nombre", nombre.trim()).put("moneda", moneda).put("monto", montoCent)
                    .put("etapa", etapa).put("vinculo", vinculo).put("mes", mes.toString()).toString());
        } catch (JSONException error) { throw new IllegalStateException(error); }
    }

    static void quitarComision(Context contexto, String id) {
        if (CanalApp.esPruebas(contexto)) borrar(contexto, COMISION + id);
    }

    static java.util.Map<String, Integer> marcas(Context contexto) {
        java.util.Map<String, Integer> marcas = new java.util.HashMap<>();
        try (Cursor c = Registro.db(contexto).rawQuery("SELECT clave,valor FROM preferencias WHERE clave GLOB ?",
                new String[]{PROPIETARIO + "*"})) {
            while (c.moveToNext()) marcas.put(c.getString(0).substring(PROPIETARIO.length()), c.getInt(1));
        }
        return marcas;
    }

    static synchronized void marcarPropietario(Context contexto, String id, int marca) {
        if (!CanalApp.esPruebas(contexto) || id.isEmpty() || marca < 0 || marca >= MARCAS.length
                || !admiteMarca(Registro.detalle(contexto, id), marca)) throw new IllegalArgumentException("El movimiento no admite esta marca.");
        if (marca == 0) borrar(contexto, PROPIETARIO + id);
        else guardar(contexto, PROPIETARIO + id, Integer.toString(marca));
    }

    private static void guardar(Context contexto, String clave, String valor) {
        ContentValues datos = new ContentValues();
        datos.put("clave", clave); datos.put("valor", valor);
        Registro.db(contexto).replaceOrThrow("preferencias", null, datos);
    }

    private static void borrar(Context contexto, String clave) {
        Registro.db(contexto).delete("preferencias", "clave=?", new String[]{clave});
    }
}
