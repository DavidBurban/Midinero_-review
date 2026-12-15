package co.registro.movimientos;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import co.registro.movimientos.fiscal.NaturalezaCuenta;
import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;

final class CatalogoLocal {
    static final String COP = "COP";

    private CatalogoLocal() {}

    static ArrayList<Registro.Opcion> entidades(Context contexto) {
        return Registro.opciones(contexto, "SELECT id,nombre FROM bancos WHERE activo=1 ORDER BY nombre COLLATE NOCASE");
    }

    static ArrayList<Registro.Opcion> tipos(Context contexto, String entidad) {
        return Registro.opciones(contexto,
            "SELECT id,nombre FROM tipos_cuenta WHERE banco_id=? AND activo=1 ORDER BY nombre COLLATE NOCASE", entidad);
    }

    private static final String DATOS_ENTIDAD = "b.id,COALESCE(e.nombre,b.nombre),"
        + "COALESCE(e.perfil,'PERSONALIZADA'),COALESCE(e.color,'#235F54'),COALESCE(e.icono,'◇'),"
        + "COALESCE(e.restringir_menor,0)";

    static ArrayList<EntidadFinanciera> entidadesFinancieras(Context contexto) {
        ArrayList<EntidadFinanciera> opciones = new ArrayList<>();
        try (Cursor c = Registro.db(contexto).rawQuery("SELECT " + DATOS_ENTIDAD
                + " FROM bancos b LEFT JOIN entidades_financieras e ON e.banco_id=b.id "
                + "WHERE b.activo=1 ORDER BY e.banco_id IS NULL,COALESCE(e.nombre,b.nombre) COLLATE NOCASE", null)) {
            while (c.moveToNext()) opciones.add(entidad(c));
        }
        return opciones;
    }

    static EntidadFinanciera identificarEntidad(Context contexto, String nombre) {
        return identificarEntidad(Registro.db(contexto), nombre);
    }

    private static EntidadFinanciera identificarEntidad(SQLiteDatabase db, String nombre) {
        String clave = NombresBancarios.clave(nombre);
        if (clave.isEmpty()) return null;
        EntidadFinanciera encontrada = null;
        int mejor = -1;
        String sql = "SELECT " + DATOS_ENTIDAD + ",b.nombre,b.activo,e.banco_id IS NOT NULL FROM bancos b "
            + "LEFT JOIN entidades_financieras e ON e.banco_id=b.id ORDER BY b.id";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                String visible = c.getString(1);
                String registrado = c.getString(6);
                if (!clave.equals(NombresBancarios.clave(visible)) && !clave.equals(NombresBancarios.clave(registrado)))
                    continue;
                boolean exacta = clave.equals(Movimiento.normalizarAlias(visible))
                    || clave.equals(Movimiento.normalizarAlias(registrado));
                int calidad = 4 * c.getInt(8) + 2 * (exacta ? 1 : 0) + c.getInt(7);
                if (calidad > mejor) {
                    encontrada = entidad(c);
                    mejor = calidad;
                }
            }
        }
        return encontrada;
    }

    static EntidadFinanciera entidadCuenta(Context contexto, String id) {
        return entidadPorRelacion(Registro.db(contexto), id, true);
    }

    private static EntidadFinanciera entidadPorRelacion(SQLiteDatabase db, String id, boolean esCuenta) {
        String sql = "SELECT " + DATOS_ENTIDAD + " FROM bancos b "
            + "LEFT JOIN entidades_financieras e ON e.banco_id=b.id JOIN tipos_cuenta t ON t.banco_id=b.id "
            + (esCuenta ? "JOIN cuentas c ON c.tipo_id=t.id WHERE c.id=?" : "WHERE t.id=?");
        try (Cursor c = db.rawQuery(sql, new String[]{id})) {
            if (c.moveToFirst()) return entidad(c);
        }
        throw new IllegalArgumentException("La entidad de la cuenta no está disponible.");
    }

    private static EntidadFinanciera entidad(Cursor c) {
        String nombre = c.getString(1);
        EntidadFinanciera.Perfil perfil = EntidadFinanciera.Perfil.valueOf(c.getString(2));
        boolean restringirMenor = c.getInt(5) == 1;
        if (perfil == EntidadFinanciera.Perfil.PERSONALIZADA) {
            String alias = Movimiento.normalizarAlias(nombre);
            switch (alias) {
                case "nequi": case "daviplata": case "davi plata": case "bancolombia a la mano":
                case "rappipay": case "rappi pay":
                    perfil = EntidadFinanciera.Perfil.AHORROS;
                    restringirMenor = true;
                    break;
                case "dale": case "movii":
                    perfil = EntidadFinanciera.Perfil.ORDINARIO;
                    restringirMenor = true;
                    break;
                case "powwi": case "coink": case "pagos gde":
                    perfil = EntidadFinanciera.Perfil.BAJO;
                    restringirMenor = true;
                    break;
                default: break;
            }
        }
        return new EntidadFinanciera(c.getString(0), nombre, perfil, c.getString(3), c.getString(4), restringirMenor);
    }

    static EntidadFinanciera entidadTipo(SQLiteDatabase db, String tipo) {
        return entidadPorRelacion(db, tipo, false);
    }

    static EntidadFinanciera personalizada() {
        return new EntidadFinanciera(null, "Otra entidad personalizada…", EntidadFinanciera.Perfil.PERSONALIZADA,
            "#235F54", "◇", false);
    }

    static String bancoDeDirectorio(String clave) {
        switch (clave) {
            case "1/7": return "bancolombia";
            case "4/127": return "bold";
            case "4/130": return "nequi";
            case "4/132": return "plata_sa";
            default: return "sfc_" + clave.replace('/', '_');
        }
    }

    static int totalDirectorio(Context contexto) {
        try (Cursor c = Registro.db(contexto).rawQuery("SELECT count(*) FROM directorio_sfc", null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    static ArrayList<Registro.Opcion> buscarDirectorio(Context contexto, String consulta) {
        String filtro = "%" + consulta.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return Registro.opciones(contexto, "SELECT tipo || '/' || codigo,nombre FROM directorio_sfc "
            + "WHERE nombre LIKE ? ESCAPE '\\' ORDER BY nombre COLLATE NOCASE LIMIT 60", filtro);
    }

    static ArrayList<String> monedas(Context contexto) {
        ArrayList<String> monedas = new ArrayList<>();
        monedas.add(COP);
        try (Cursor c = Registro.db(contexto).rawQuery(
                "SELECT moneda FROM monedas_cuentas UNION SELECT moneda FROM monedas_movimientos ORDER BY moneda", null)) {
            while (c.moveToNext()) if (!COP.equals(c.getString(0))) monedas.add(c.getString(0));
        }
        return monedas;
    }

    static String normalizarMoneda(String texto) {
        String moneda = texto.trim().toUpperCase(Locale.ROOT);
        if (!moneda.matches("[A-Z][A-Z0-9]{2,7}")) {
            throw new IllegalArgumentException("Usa un código de 3 a 8 caracteres, por ejemplo COP, USD o PUNTOS.");
        }
        return moneda;
    }

    static String monedaCuenta(SQLiteDatabase db, String id) {
        if (id == null) return COP;
        try (Cursor c = db.rawQuery("SELECT moneda FROM monedas_cuentas WHERE cuenta_id=?", new String[]{id})) {
            return c.moveToFirst() ? c.getString(0) : COP;
        }
    }

    static String monedaMovimiento(String origenId, String monedaOrigen, String destinoId, String monedaDestino) {
        if (origenId != null && destinoId != null && !monedaOrigen.equals(monedaDestino)) {
            throw new IllegalArgumentException("Elige cuentas de la misma moneda para este movimiento.");
        }
        return origenId == null ? monedaDestino : monedaOrigen;
    }

    static void guardarMonedaMovimiento(SQLiteDatabase db, String id, String moneda) {
        if (COP.equals(moneda)) {
            db.delete("monedas_movimientos", "movimiento_id=?", new String[]{id});
            return;
        }
        ContentValues valores = new ContentValues();
        valores.put("movimiento_id", id);
        valores.put("moneda", moneda);
        db.replaceOrThrow("monedas_movimientos", null, valores);
    }

    static void crearCuenta(Context contexto, String tipoId, String entidadNueva, String tipoNuevo,
                             String alias, String codigo, NaturalezaCuenta naturalezaCuenta, String bancoSeleccionado) {
        String nombre = nombreValido(alias, "Escribe el nombre de la cuenta.");
        String moneda = normalizarMoneda(codigo);
        SQLiteDatabase db = Registro.db(contexto);
        db.beginTransaction();
        try {
            String tipo = tipoId;
            if (tipo == null && bancoSeleccionado != null && naturalezaCuenta != null)
                tipo = buscarOCrear(db, "tipos_cuenta", nombreProducto(naturalezaCuenta), bancoSeleccionado);
            if (tipo == null) {
                String entidad = nombreValido(entidadNueva, "Escribe el nombre de la entidad.");
                String producto = nombreValido(tipoNuevo, "Escribe el tipo de producto.");
                EntidadFinanciera conocida = identificarEntidad(db, entidad);
                if (conocida != null) {
                    try (Cursor c = db.rawQuery("SELECT activo FROM bancos WHERE id=?", new String[]{conocida.id})) {
                        if (!c.moveToFirst() || c.getInt(0) != 1)
                            throw new IllegalArgumentException(conocida.nombre + " no está disponible para cuentas nuevas.");
                    }
                    if (COP.equals(moneda) && conocida.perfil != EntidadFinanciera.Perfil.EFECTIVO)
                        PoliticaCuentas.validarNaturaleza(db, conocida, naturalezaCuenta);
                }
                if (conocida != null && COP.equals(moneda)
                        && conocida.perfil != EntidadFinanciera.Perfil.PERSONALIZADA
                        && conocida.perfil != EntidadFinanciera.Perfil.EFECTIVO) {
                    producto = nombreProducto(naturalezaCuenta);
                }
                String banco = conocida == null ? buscarOCrear(db, "bancos", entidad, null) : conocida.id;
                tipo = buscarOCrear(db, "tipos_cuenta", producto, banco);
            }
            EntidadFinanciera entidad = entidadTipo(db, tipo);
            if (COP.equals(moneda) && entidad.perfil != EntidadFinanciera.Perfil.EFECTIVO) {
                PoliticaCuentas.validarNaturaleza(db, entidad, naturalezaCuenta);
                if (entidad.perfil != EntidadFinanciera.Perfil.PERSONALIZADA)
                    tipo = buscarOCrear(db, "tipos_cuenta", nombreProducto(naturalezaCuenta), entidad.id);
            }
            String cuentaId = "cta_" + UUID.randomUUID();
            ContentValues cuenta = new ContentValues();
            cuenta.put("id", cuentaId);
            cuenta.put("tipo_id", tipo);
            cuenta.put("nombre", nombre);
            db.insertOrThrow("cuentas", null, cuenta);
            if (!COP.equals(moneda)) {
                ContentValues vinculo = new ContentValues();
                vinculo.put("cuenta_id", cuentaId);
                vinculo.put("moneda", moneda);
                db.insertOrThrow("monedas_cuentas", null, vinculo);
            }
            if (PoliticaCuentas.clasificable(db, cuentaId) && naturalezaCuenta != null)
                PoliticaCuentas.naturalezaInicial(db, cuentaId, naturalezaCuenta);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        Registro.notificarCambios();
    }

    private static String nombreProducto(NaturalezaCuenta naturaleza) {
        if (naturaleza == NaturalezaCuenta.CUENTA_AHORROS) return "Ahorros";
        if (naturaleza == NaturalezaCuenta.CUENTA_CORRIENTE) return "Corriente";
        return naturaleza.toString();
    }

    private static String nombreValido(String valor, String mensaje) {
        String limpio = valor.trim();
        if (limpio.isEmpty() || limpio.length() > 80) throw new IllegalArgumentException(mensaje);
        return limpio;
    }

    private static String buscarOCrear(SQLiteDatabase db, String tabla, String nombre, String banco) {
        String criterio = "nombre=? COLLATE NOCASE";
        String[] argumentos = banco == null ? new String[]{nombre} : new String[]{nombre, banco};
        if (banco != null) criterio += " AND banco_id=?";
        try (Cursor cursor = db.query(tabla, new String[]{"id"}, criterio, argumentos, null, null, null)) {
            if (cursor.moveToFirst()) return cursor.getString(0);
        }
        String id = "local_" + UUID.randomUUID();
        ContentValues datos = new ContentValues();
        datos.put("id", id);
        datos.put("nombre", nombre);
        if (banco != null) datos.put("banco_id", banco);
        db.insertOrThrow(tabla, null, datos);
        return id;
    }

}
