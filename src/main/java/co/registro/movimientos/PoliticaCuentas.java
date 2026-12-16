package co.registro.movimientos;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import co.registro.movimientos.fiscal.NaturalezaCuenta;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

final class PoliticaCuentas {
    private static final String INICIO = "0001-01-01";

    // Una clasificación vigente en la fecha de la operación, también para datos históricos.
    static final String NATURALEZA_EN_FECHA = "(SELECT n.naturaleza FROM naturalezas_cuenta n "
        + "WHERE n.cuenta_id=m.cuenta_origen_id AND n.desde<=m.fecha ORDER BY n.desde DESC LIMIT 1)";

    static final String TITULAR_DEBITO = "COALESCE((SELECT titular_clave FROM titularidad_movimiento_gmf "
        + "WHERE movimiento_id=m.id),(SELECT titular_clave FROM titularidad_cuenta "
        + "WHERE cuenta_id=m.cuenta_origen_id AND desde<=m.fecha ORDER BY desde DESC LIMIT 1),'')";

    static final class Titular {
        final String clave;
        final String nombre;

        Titular(String clave, String nombre) {
            this.clave = clave;
            this.nombre = nombre;
        }

        boolean externa() { return !clave.isEmpty(); }
        String etiqueta() { return externa() ? (nombre.isEmpty() ? "Titular: sin nombre" : "Titular: " + nombre) : "Propia"; }
    }

    static Titular titular(Context contexto, String id) {
        SQLiteDatabase db = Registro.db(contexto);
        try (Cursor c = db.rawQuery("SELECT nombre_titular FROM cuentas WHERE id=?", new String[]{id})) {
            String nombre = c.moveToFirst() ? c.getString(0) : "";
            return new Titular(titularEnFecha(db, id, LocalDate.now(Registro.BOGOTA).toString()), nombre);
        }
    }

    static String titularEnFecha(SQLiteDatabase db, String id, String dia) {
        if (id == null || id.isEmpty()) return "";
        try (Cursor c = db.rawQuery("SELECT titular_clave FROM titularidad_cuenta WHERE cuenta_id=? "
                + "AND desde<=? ORDER BY desde DESC LIMIT 1", new String[]{id, dia})) {
            return c.moveToFirst() ? c.getString(0) : "";
        }
    }

    static String claveTitular(String cuenta, boolean externa, String nombre) {
        if (!externa) return "";
        String clave = Movimiento.normalizarAlias(nombre);
        return clave.isEmpty() ? "cuenta:" + cuenta : "persona:" + clave;
    }

    static void asignarTitular(Context contexto, String id, boolean externa, String nombre) {
        SQLiteDatabase db = Registro.db(contexto);
        db.beginTransaction();
        try {
            asignarTitular(db, id, externa, nombre, LocalDate.now(Registro.BOGOTA).toString());
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        Registro.notificarCambios(contexto);
    }

    static void asignarTitular(SQLiteDatabase db, String id, boolean externa, String nombre, String desde) {
        String etiqueta = externa ? nombre.trim().replaceAll("\\s+", " ") : "";
        if (etiqueta.length() > 80) throw new IllegalArgumentException("Usa hasta 80 caracteres para el titular.");
        String previa = titularEnFecha(db, id, desde);
        String clave = claveTitular(id, externa, etiqueta);
        ContentValues cuenta = new ContentValues();
        cuenta.put("nombre_titular", etiqueta);
        if (db.update("cuentas", cuenta, "id=?", new String[]{id}) != 1)
            throw new IllegalArgumentException("La cuenta no está disponible.");
        if (previa.equals(clave)) return;
        ContentValues datos = new ContentValues();
        datos.put("cuenta_id", id);
        datos.put("desde", desde);
        datos.put("titular_clave", clave);
        db.replaceOrThrow("titularidad_cuenta", null, datos);
        cerrarMarca(db, id, desde);
    }

    private PoliticaCuentas() {}

    static boolean esMayorDeEdad(Context contexto) {
        return esMayorDeEdad(Registro.db(contexto));
    }

    private static boolean esMayorDeEdad(SQLiteDatabase db) {
        try (Cursor c = db.rawQuery("SELECT valor FROM preferencias WHERE clave='esMayorDeEdad'", null)) {
            return !c.moveToFirst() || !"false".equals(c.getString(0));
        }
    }

    static void guardarEdad(Context contexto, boolean esMayorDeEdad) {
        ContentValues datos = new ContentValues();
        datos.put("clave", "esMayorDeEdad");
        datos.put("valor", Boolean.toString(esMayorDeEdad));
        Registro.db(contexto).replaceOrThrow("preferencias", null, datos);
        Registro.notificarCambios(contexto);
    }

    static void validarNaturaleza(SQLiteDatabase db, EntidadFinanciera entidad, NaturalezaCuenta naturaleza) {
        if (!entidad.permitidas(esMayorDeEdad(db)).contains(naturaleza))
            throw new IllegalArgumentException("Elige una naturaleza permitida para la entidad y el perfil de edad.");
    }

    static NaturalezaCuenta naturaleza(Context contexto, String id, LocalDate fecha) {
        return naturaleza(Registro.db(contexto), id, fecha.toString());
    }

    static NaturalezaCuenta naturaleza(SQLiteDatabase db, String id, String dia) {
        if (id == null || id.isEmpty() || CatalogoLocal.esCredito(db, id)) return null;
        try (Cursor c = db.rawQuery("SELECT naturaleza FROM naturalezas_cuenta "
                + "WHERE cuenta_id=? AND desde<=? ORDER BY desde DESC LIMIT 1", new String[]{id, dia})) {
            return c.moveToFirst() ? NaturalezaCuenta.valueOf(c.getString(0)) : null;
        }
    }

    static void naturalezaInicial(SQLiteDatabase db, String id, NaturalezaCuenta naturaleza) {
        guardarNaturaleza(db, id, INICIO, naturaleza);
    }

    private static void guardarNaturaleza(SQLiteDatabase db, String id, String desde, NaturalezaCuenta naturaleza) {
        ContentValues datos = new ContentValues();
        datos.put("cuenta_id", id);
        datos.put("desde", desde);
        datos.put("naturaleza", naturaleza.name());
        db.replaceOrThrow("naturalezas_cuenta", null, datos);
    }

    static void cambiarNaturaleza(Context contexto, String id, NaturalezaCuenta nueva) {
        SQLiteDatabase db = Registro.db(contexto);
        String hoy = LocalDate.now(Registro.BOGOTA).toString();
        db.beginTransaction();
        try {
            if (!clasificable(db, id)) throw new IllegalArgumentException("Selecciona una cuenta bancaria en COP.");
            validarNaturaleza(db, CatalogoLocal.entidadCuenta(contexto, id), nueva);
            NaturalezaCuenta anterior = naturaleza(db, id, hoy);
            if (anterior == NaturalezaCuenta.DEPOSITO_BAJO_MONTO && nueva != anterior && !esMayorDeEdad(db))
                throw new IllegalArgumentException("Cambiar un depósito de bajo monto requiere un perfil mayor de edad.");
            if (anterior != nueva) {
                guardarNaturaleza(db, id, hoy, nueva);
                if (nueva == NaturalezaCuenta.DEPOSITO_BAJO_MONTO) cerrarMarca(db, id, hoy);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        Registro.notificarCambios(contexto);
    }

    static boolean clasificable(SQLiteDatabase db, String id) {
        try (Cursor c = db.rawQuery("SELECT 1 FROM cuentas c JOIN tipos_cuenta t ON t.id=c.tipo_id "
                + "LEFT JOIN monedas_cuentas mc ON mc.cuenta_id=c.id "
                + "WHERE c.id=? AND t.banco_id<>'efectivo' AND NOT (" + CatalogoLocal.TIPO_CREDITO_SQL
                + ") AND COALESCE(mc.moneda,'COP')='COP'", new String[]{id})) {
            return c.moveToFirst();
        }
    }

    static Set<String> marcasOrdinarias(Context contexto, LocalDate fecha) {
        return marcasOrdinarias(Registro.db(contexto), fecha.toString(), "");
    }

    static Set<String> marcasDelTitular(Context contexto, LocalDate fecha, String cuenta) {
        SQLiteDatabase db = Registro.db(contexto);
        String dia = fecha.toString();
        return marcasOrdinarias(db, dia, titularEnFecha(db, cuenta, dia));
    }

    static Set<String> marcasOrdinarias(SQLiteDatabase db, String dia, String titular) {
        String sql = "SELECT g.cuenta_id FROM gmf_cuentas_350 g JOIN cuentas c ON c.id=g.cuenta_id "
            + "JOIN tipos_cuenta t ON t.id=c.tipo_id WHERE NOT (" + CatalogoLocal.TIPO_CREDITO_SQL
            + ") AND g.desde<=? AND (g.hasta IS NULL OR g.hasta>?) "
            + "AND COALESCE((SELECT titular_clave FROM titularidad_cuenta WHERE cuenta_id=g.cuenta_id "
            + "AND desde<=? ORDER BY desde DESC LIMIT 1),'')=? "
            + "AND (SELECT n.naturaleza FROM naturalezas_cuenta n WHERE n.cuenta_id=g.cuenta_id "
            + "AND n.desde<=? ORDER BY n.desde DESC LIMIT 1) IN ('DEPOSITO_ORDINARIO','CUENTA_AHORROS','CUENTA_CORRIENTE')";
        Set<String> ids = new LinkedHashSet<>();
        try (Cursor c = db.rawQuery(sql, new String[]{dia, dia, dia, titular, dia})) {
            while (c.moveToNext()) ids.add(c.getString(0));
        }
        return ids;
    }

    static boolean admiteMarca350(NaturalezaCuenta naturaleza) {
        return naturaleza != null && naturaleza.admiteMarca350();
    }

    static void cambiarMarca(Context contexto, String elegida) {
        SQLiteDatabase db = Registro.db(contexto);
        String dia = LocalDate.now(Registro.BOGOTA).toString();
        db.beginTransaction();
        try {
            if (elegida != null && (!clasificable(db, elegida) || !CuentasLocales.esActiva(db, elegida)
                    || !admiteMarca350(naturaleza(db, elegida, dia)))) {
                throw new IllegalArgumentException("Selecciona una cuenta activa en COP que admita la marca de 350 UVT.");
            }
            String titular = titularEnFecha(db, elegida, dia);
            try (Cursor c = db.rawQuery("SELECT g.cuenta_id FROM gmf_cuentas_350 g WHERE g.hasta IS NULL "
                    + "AND COALESCE((SELECT titular_clave FROM titularidad_cuenta t WHERE t.cuenta_id=g.cuenta_id "
                    + "AND t.desde<=? ORDER BY t.desde DESC LIMIT 1),'')=?", new String[]{dia, titular})) {
                Set<String> abiertas = new LinkedHashSet<>();
                while (c.moveToNext()) abiertas.add(c.getString(0));
                for (String id : abiertas) {
                    if (!id.equals(elegida)) cerrarMarca(db, id, dia);
                }
                if (elegida != null && !abiertas.contains(elegida)) {
                    ContentValues datos = new ContentValues();
                    datos.put("cuenta_id", elegida);
                    datos.put("desde", dia);
                    db.replaceOrThrow("gmf_cuentas_350", null, datos);
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        Registro.notificarCambios(contexto);
    }

    static void quitarMarca(Context contexto, String cuenta) {
        cerrarMarca(Registro.db(contexto), cuenta, LocalDate.now(Registro.BOGOTA).toString());
        Registro.notificarCambios(contexto);
    }

    private static void cerrarMarca(SQLiteDatabase db, String id, String dia) {
        ContentValues datos = new ContentValues();
        datos.put("hasta", dia);
        db.update("gmf_cuentas_350", datos, "cuenta_id=? AND hasta IS NULL AND desde<=?", new String[]{id, dia});
    }

    static final class Uvt {
        final long pesos;
        final String id;
        final String fuente;

        Uvt(long pesos, String id, String fuente) {
            this.pesos = pesos;
            this.id = id;
            this.fuente = fuente;
        }
    }

    static Uvt uvt(Context contexto, LocalDate fecha) {
        return uvt(Registro.db(contexto), fecha);
    }

    static Uvt uvt(SQLiteDatabase db, LocalDate fecha) {
        try (Cursor c = db.rawQuery("SELECT valor_pesos FROM uvt_configurada WHERE anio=?",
                new String[]{String.valueOf(fecha.getYear())})) {
            if (c.moveToFirst()) return new Uvt(c.getLong(0), null, "Valor configurado");
        }
        try (Cursor c = db.rawQuery("SELECT valor_pesos,resolucion,anio_resolucion FROM uvt_dian_local WHERE anio=?",
                new String[]{String.valueOf(fecha.getYear())})) {
            if (c.moveToFirst()) return new Uvt(c.getLong(0), null,
                "Resolución DIAN " + c.getInt(1) + " de " + c.getInt(2));
        }
        String dia = fecha.toString();
        try (Cursor c = db.rawQuery("SELECT id,valor_cent,fuente FROM uvt WHERE desde<=? AND hasta>? AND verificada=1",
                new String[]{dia, dia})) {
            if (c.moveToFirst()) return new Uvt(c.getLong(1) / 100, c.getString(0), c.getString(2));
        }
        return new Uvt(NaturalezaCuenta.VALOR_UVT_PREDETERMINADO, null, "Valor de referencia de 2026");
    }

    static void guardarUvt(Context contexto, int anio, Long pesos) {
        SQLiteDatabase db = Registro.db(contexto);
        if (pesos == null) {
            db.delete("uvt_configurada", "anio=?", new String[]{String.valueOf(anio)});
        } else {
            if (pesos <= 0 || pesos > 1_000_000) throw new IllegalArgumentException("Escribe un valor positivo en pesos enteros.");
            ContentValues datos = new ContentValues();
            datos.put("anio", anio);
            datos.put("valor_pesos", pesos);
            db.replaceOrThrow("uvt_configurada", null, datos);
        }
        Registro.notificarCambios(contexto);
    }
}
