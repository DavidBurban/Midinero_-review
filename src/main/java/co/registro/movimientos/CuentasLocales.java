package co.registro.movimientos;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

final class CuentasLocales {
    private static final String NOMBRE = "b.nombre || ' · ' || t.nombre || "
        + "CASE WHEN c.nombre='Principal' THEN '' ELSE ' · ' || c.nombre END";
    private static final String MONEDA = "COALESCE(mc.moneda,'COP')";
    private static final String CATALOGO = " FROM cuentas c JOIN tipos_cuenta t ON c.tipo_id=t.id "
        + "JOIN bancos b ON t.banco_id=b.id LEFT JOIN monedas_cuentas mc ON mc.cuenta_id=c.id "
        + "LEFT JOIN preferencias_cuenta pc ON pc.cuenta_id=c.id ";
    private static final String ACTIVA = "c.activa=1 AND t.activo=1 AND b.activo=1";
    private static final String ORDEN = "CASE WHEN b.id='efectivo' THEN 1 ELSE COALESCE(pc.secundaria,0) END,"
        + "pc.prioridad IS NULL,pc.prioridad,b.nombre,t.nombre,c.nombre,c.id";

    private CuentasLocales() {}

    static ArrayList<Registro.Opcion> opciones(Context contexto) {
        return Registro.opciones(contexto, "SELECT c.id," + NOMBRE + " || "
            + "CASE WHEN mc.moneda IS NULL THEN '' ELSE ' · ' || mc.moneda END,"
            + MONEDA + ",b.id='efectivo'" + CATALOGO
            + "LEFT JOIN cuentas_favoritas f ON f.cuenta_id=c.id WHERE " + ACTIVA + " ORDER BY f.posicion IS NULL,f.posicion," + ORDEN);
    }

    static ArrayList<Registro.Opcion> cuentaHistorica(Context contexto, String id) {
        return Registro.opciones(contexto, "SELECT c.id," + NOMBRE + " || ' · Archivada',"
            + MONEDA + ",b.id='efectivo'" + CATALOGO + " WHERE c.id=? AND NOT (" + ACTIVA + ")", id);
    }

    static Set<String> favoritas(Context contexto) {
        Set<String> ids = new LinkedHashSet<>();
        try (Cursor c = Registro.db(contexto).rawQuery(
                "SELECT cuenta_id FROM cuentas_favoritas ORDER BY posicion", null)) {
            while (c.moveToNext()) ids.add(c.getString(0));
        }
        return ids;
    }

    static void fijar(Context contexto, String cuenta, boolean fijar) {
        SQLiteDatabase db = Registro.db(contexto);
        db.beginTransaction();
        try {
            if (fijar) {
                if (!esActiva(db, cuenta)) throw new IllegalArgumentException("Activa la cuenta antes de fijarla.");
                db.execSQL("INSERT OR IGNORE INTO cuentas_favoritas(posicion,cuenta_id) "
                    + "SELECT p,? FROM (SELECT 1 p UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5) "
                    + "WHERE p NOT IN (SELECT posicion FROM cuentas_favoritas) ORDER BY p LIMIT 1",
                    new Object[]{cuenta});
                try (Cursor c = db.rawQuery("SELECT 1 FROM cuentas_favoritas WHERE cuenta_id=?", new String[]{cuenta})) {
                    if (!c.moveToFirst()) throw new IllegalArgumentException("Ya tienes cinco cuentas fijadas.");
                }
            } else {
                db.delete("cuentas_favoritas", "cuenta_id=?", new String[]{cuenta});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        Registro.notificarCambios(contexto);
    }

    static boolean esActiva(SQLiteDatabase db, String id) {
        try (Cursor c = db.rawQuery("SELECT 1" + CATALOGO + " WHERE c.id=? AND " + ACTIVA, new String[]{id})) {
            return c.moveToFirst();
        }
    }

    static void cambiarActiva(Context contexto, String id, boolean activa) {
        SQLiteDatabase db = Registro.db(contexto);
        db.beginTransaction();
        try {
            ContentValues cambio = new ContentValues();
            cambio.put("activa", activa ? 1 : 0);
            db.update("cuentas", cambio, "id=?", new String[]{id});
            if (!activa) db.delete("cuentas_favoritas", "cuenta_id=?", new String[]{id});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        Registro.notificarCambios(contexto);
    }

    static String sugerida(Context contexto, String tipo, boolean origen) {
        String columna = origen ? "cuenta_origen_id" : "cuenta_destino_id";
        SQLiteDatabase db = Registro.db(contexto);
        String sql = "SELECT c.id" + CATALOGO + "JOIN movimientos m ON m." + columna + "=c.id "
            + "WHERE " + ACTIVA + " AND m.tipo=? AND m.estado='completo' AND m.eliminado_ms IS NULL "
            + "AND m.transferencia_id IS NULL AND COALESCE(m.canal_legacy,'')<>'Conciliación'";
        try (Cursor c = db.rawQuery(sql + " ORDER BY m.registrado_ms DESC,m.id LIMIT 1", new String[]{tipo})) {
            if (c.moveToFirst()) return c.getString(0);
        }
        try (Cursor c = db.rawQuery("SELECT c.id" + CATALOGO
                + "JOIN cuentas_favoritas f ON f.cuenta_id=c.id WHERE " + ACTIVA
                + " ORDER BY f.posicion LIMIT 1", null)) {
            return c.moveToFirst() ? c.getString(0) : null;
        }
    }

    static void guardarLimite(SQLiteDatabase db, String cuenta, Long limite) {
        db.execSQL("INSERT OR IGNORE INTO preferencias_cuenta(cuenta_id) VALUES (?)", new Object[]{cuenta});
        ContentValues valores = new ContentValues();
        valores.put("limite_cent", limite);
        db.update("preferencias_cuenta", valores, "cuenta_id=?", new String[]{cuenta});
    }

    static final class Saldo {
        final String id;
        final String nombre;
        final String moneda;
        final boolean activa;
        final long total;
        final long reservado;
        final String inicio;
        final long montoInicial;
        final boolean efectivo;
        final boolean credito;
        final boolean secundaria;
        final Long limite;

        Saldo(Cursor c) {
            id = c.getString(0);
            nombre = c.getString(1);
            moneda = c.getString(2);
            activa = c.getInt(3) != 0;
            total = c.getLong(4);
            reservado = c.getLong(5);
            inicio = c.getString(6);
            montoInicial = c.getLong(7);
            efectivo = c.getInt(8) != 0;
            secundaria = efectivo || c.getInt(9) != 0;
            limite = c.isNull(10) ? null : c.getLong(10);
            credito = c.getInt(11) != 0;
        }

        long creditoUsado() { return total == Long.MIN_VALUE ? Long.MAX_VALUE : Math.max(0L, -total); }
        long creditoDisponible() { return limite == null ? 0L : Math.max(0L, limite - creditoUsado()); }
    }

    static ArrayList<Saldo> saldos(Context contexto, LocalDate corte) {
        return saldos(Registro.db(contexto), corte);
    }

    static ArrayList<Saldo> saldos(SQLiteDatabase db, LocalDate corte) {
        String sql = "SELECT c.id," + NOMBRE + "," + MONEDA + ",c.activa,"
            + "COALESCE(i.monto_cent,0)+COALESCE((SELECT SUM(a.monto_cent) FROM apuntes_de_cuenta a "
            + "WHERE a.cuenta_id=c.id AND a.fecha<=? AND (i.fecha IS NULL OR a.fecha>=i.fecha)),0),"
            + "COALESCE((SELECT SUM(monto_cent) FROM bolsillos_cuenta WHERE cuenta_id=c.id),0),"
             + "i.fecha,COALESCE(i.monto_cent,0),b.id='efectivo',COALESCE(pc.secundaria,0),pc.limite_cent,("
            + CatalogoLocal.TIPO_CREDITO_SQL + ")" + CATALOGO
            + "LEFT JOIN cuentas_saldo_inicial i ON i.cuenta_id=c.id AND i.fecha<=? "
            + "LEFT JOIN cuentas_favoritas f ON f.cuenta_id=c.id ORDER BY c.activa DESC," + ORDEN;
        ArrayList<Saldo> saldos = new ArrayList<>();
        String dia = corte.toString();
        try (Cursor c = db.rawQuery(sql, new String[]{dia, dia})) {
            while (c.moveToNext()) saldos.add(new Saldo(c));
        }
        return saldos;
    }

    static void saldoInicial(Context contexto, String cuenta, LocalDate fecha, Long monto) {
        SQLiteDatabase db = Registro.db(contexto);
        db.beginTransaction();
        try {
            if (monto == null) {
                db.delete("cuentas_saldo_inicial", "cuenta_id=?", new String[]{cuenta});
            } else {
                ContentValues valores = new ContentValues();
                valores.put("fecha", fecha.toString());
                valores.put("monto_cent", monto);
                if (db.update("cuentas_saldo_inicial", valores, "cuenta_id=?", new String[]{cuenta}) == 0) {
                    valores.put("cuenta_id", cuenta);
                    db.insertOrThrow("cuentas_saldo_inicial", null, valores);
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        Registro.notificarCambios(contexto);
    }

    static void configurar(Context contexto, String cuenta, boolean secundaria, Long limite) {
        SQLiteDatabase db = Registro.db(contexto);
        db.beginTransaction();
        try {
            ContentValues datos = new ContentValues();
            datos.put("secundaria", secundaria ? 1 : 0);
            datos.put("limite_cent", limite);
            if (db.update("preferencias_cuenta", datos, "cuenta_id=?", new String[]{cuenta}) == 0) {
                datos.put("cuenta_id", cuenta);
                db.insertOrThrow("preferencias_cuenta", null, datos);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        Registro.notificarCambios(contexto);
    }

    static void reordenar(Context contexto, String cuenta, int direccion) {
        SQLiteDatabase db = Registro.db(contexto);
        db.beginTransaction();
        try {
            LocalDate hoy = LocalDate.now(Registro.BOGOTA);
            ArrayList<Saldo> grupo = saldos(contexto, hoy);
            Saldo actual = buscarSaldo(grupo, cuenta);
            if (actual == null || !actual.activa) return;
            grupo.removeIf(c -> !c.activa || c.secundaria != actual.secundaria);
            int origen = grupo.indexOf(actual);
            int destino = origen + direccion;
            if (destino < 0 || destino >= grupo.size()) return;
            java.util.Collections.swap(grupo, origen, destino);
            for (int i = 0; i < grupo.size(); i++) {
                String id = grupo.get(i).id;
                ContentValues datos = new ContentValues();
                datos.put("prioridad", i);
                if (db.update("preferencias_cuenta", datos, "cuenta_id=?", new String[]{id}) == 0) {
                    datos.put("cuenta_id", id);
                    db.insertOrThrow("preferencias_cuenta", null, datos);
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        Registro.notificarCambios(contexto);
    }

    static Saldo buscarSaldo(ArrayList<Saldo> lista, String id) {
        for (Saldo saldo : lista) if (id.equals(saldo.id)) return saldo;
        return null;
    }

    static final class Dia {
        final LocalDate fecha;
        final long entradas;
        final long salidas;
        final long saldo;

        Dia(LocalDate fecha, long entradas, long salidas, long saldo) {
            this.fecha = fecha;
            this.entradas = entradas;
            this.salidas = salidas;
            this.saldo = saldo;
        }
    }

    static ArrayList<Dia> historia(Context contexto, Saldo cuenta, java.time.YearMonth mes, LocalDate hoy) {
        LocalDate primero = mes.atDay(1);
        LocalDate ultimo = mes.atEndOfMonth().isAfter(hoy) ? hoy : mes.atEndOfMonth();
        ArrayList<Dia> dias = new ArrayList<>();
        if (ultimo.isBefore(primero)) return dias;
        Saldo anterior = buscarSaldo(saldos(contexto, primero.minusDays(1)), cuenta.id);
        long acumulado = anterior == null ? 0 : anterior.total;
        LocalDate apertura = cuenta.inicio == null ? null : LocalDate.parse(cuenta.inicio);
        String sql = "SELECT fecha,SUM(CASE WHEN monto_cent>0 THEN monto_cent ELSE 0 END),"
            + "SUM(CASE WHEN monto_cent<0 THEN -monto_cent ELSE 0 END) "
            + "FROM apuntes_de_cuenta WHERE cuenta_id=? AND fecha>=? AND fecha<=? GROUP BY fecha ORDER BY fecha";
        try (Cursor c = Registro.db(contexto).rawQuery(sql,
                new String[]{cuenta.id, primero.toString(), ultimo.toString()})) {
            boolean tiene = c.moveToFirst();
            for (LocalDate dia = primero; !dia.isAfter(ultimo); dia = dia.plusDays(1)) {
                long entra = 0;
                long sale = 0;
                if (dia.equals(apertura)) acumulado = cuenta.montoInicial;
                if (tiene && dia.toString().equals(c.getString(0))) {
                    entra = c.getLong(1);
                    sale = c.getLong(2);
                    tiene = c.moveToNext();
                }
                acumulado += entra - sale;
                dias.add(new Dia(dia, entra, sale, acumulado));
            }
        }
        return dias;
    }

    static final class Bolsillo {
        final String id;
        final String nombre;
        final long monto;

        Bolsillo(String id, String nombre, long monto) {
            this.id = id;
            this.nombre = nombre;
            this.monto = monto;
        }
    }

    static ArrayList<Bolsillo> bolsillos(Context contexto, String cuenta) {
        ArrayList<Bolsillo> lista = new ArrayList<>();
        try (Cursor c = Registro.db(contexto).rawQuery(
                "SELECT id,nombre,monto_cent FROM bolsillos_cuenta WHERE cuenta_id=? ORDER BY nombre", new String[]{cuenta})) {
            while (c.moveToNext()) lista.add(new Bolsillo(c.getString(0), c.getString(1), c.getLong(2)));
        }
        return lista;
    }

    static void guardarBolsillo(Context contexto, String cuenta, Bolsillo anterior, String nombre, long monto) {
        String limpio = nombre.trim();
        if (limpio.isEmpty() || limpio.length() > 60)
            throw new IllegalArgumentException("Escribe un nombre de hasta 60 caracteres.");
        SQLiteDatabase db = Registro.db(contexto);
        db.beginTransaction();
        try {
            Saldo saldo = null;
            for (Saldo c : saldos(contexto, LocalDate.now(Registro.BOGOTA))) {
                if (cuenta.equals(c.id)) saldo = c;
            }
            if (saldo == null) throw new IllegalArgumentException("La cuenta no está disponible.");
            long previo = anterior == null ? 0 : anterior.monto;
            if (monto > previo && (monto - previo > saldo.total - saldo.reservado || !saldo.activa))
                throw new IllegalArgumentException("Para aumentar este bolsillo necesitas saldo disponible en una cuenta activa.");
            ContentValues valores = new ContentValues();
            valores.put("nombre", limpio);
            valores.put("monto_cent", monto);
            if (anterior == null) {
                valores.put("id", UUID.randomUUID().toString());
                valores.put("cuenta_id", cuenta);
                db.insertOrThrow("bolsillos_cuenta", null, valores);
            } else {
                db.updateWithOnConflict("bolsillos_cuenta", valores, "id=? AND cuenta_id=?",
                    new String[]{anterior.id, cuenta}, SQLiteDatabase.CONFLICT_ABORT);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        Registro.notificarCambios(contexto);
    }
}
