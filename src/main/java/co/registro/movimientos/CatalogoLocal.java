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
    static final String PRODUCTO_CREDITO = "Tarjeta de crédito";
    static final String TIPO_CREDITO_SQL = "LOWER(t.nombre) IN "
        + "('tarjeta de crédito','tarjeta de credito','tarjeta crédito','tarjeta credito')";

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

    static boolean tieneCuentaActiva(Context contexto, String nombre) {
        SQLiteDatabase db = Registro.db(contexto);
        String sql = "SELECT 1 FROM cuentas c JOIN tipos_cuenta t ON t.id=c.tipo_id "
            + "WHERE c.activa=1 AND t.banco_id<>'efectivo'";
        String[] argumentos = null;
        if (nombre != null) {
            EntidadFinanciera entidad = identificarEntidad(db, nombre);
            if (entidad == null || entidad.perfil == EntidadFinanciera.Perfil.EFECTIVO) return false;
            sql += " AND t.banco_id=?";
            argumentos = new String[]{entidad.id};
        }
        try (Cursor c = db.rawQuery(sql + " LIMIT 1", argumentos)) {
            return c.moveToFirst();
        }
    }

    static EntidadFinanciera identificarEntidad(Context contexto, String nombre) {
        return identificarEntidad(Registro.db(contexto), nombre);
    }

    private static EntidadFinanciera identificarEntidad(SQLiteDatabase db, String nombre) {
        String clave = NormalizadorEntidades.clave(nombre);
        if (clave.isEmpty()) return null;
        EntidadFinanciera encontrada = null;
        int mejor = -1;
        String sql = "SELECT " + DATOS_ENTIDAD + ",b.nombre,b.activo,e.banco_id IS NOT NULL FROM bancos b "
            + "LEFT JOIN entidades_financieras e ON e.banco_id=b.id ORDER BY b.id";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                String visible = c.getString(1);
                String registrado = c.getString(6);
                if (!clave.equals(NormalizadorEntidades.clave(visible)) && !clave.equals(NormalizadorEntidades.clave(registrado)))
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

    static Directorio directorio(Context contexto) {
        return new Directorio(Registro.opciones(contexto, "SELECT tipo || '/' || codigo,nombre FROM directorio_sfc "
            + "ORDER BY nombre COLLATE NOCASE,tipo,codigo"));
    }

    static final class Directorio {
        private final ArrayList<Registro.Opcion> entidades;
        private final ArrayList<String> nombresBuscables;

        Directorio(ArrayList<Registro.Opcion> entidades) {
            this.entidades = entidades;
            nombresBuscables = new ArrayList<>(entidades.size());
            for (Registro.Opcion entidad : entidades)
                nombresBuscables.add(Movimiento.normalizarAlias(entidad.nombre));
        }

        int total() { return entidades.size(); }

        ArrayList<Registro.Opcion> buscar(String consulta) {
            String normalizada = Movimiento.normalizarAlias(consulta);
            if (normalizada.isEmpty()) return new ArrayList<>(entidades);
            String[] palabras = normalizada.split(" ");
            ArrayList<Registro.Opcion> resultados = new ArrayList<>();
            for (int i = 0; i < entidades.size(); i++) {
                String nombre = nombresBuscables.get(i);
                boolean coincide = true;
                for (String palabra : palabras) {
                    if (!nombre.contains(palabra)) {
                        coincide = false;
                        break;
                    }
                }
                if (coincide) resultados.add(entidades.get(i));
            }
            return resultados;
        }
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
        guardarCuenta(contexto, null, tipoId, entidadNueva, tipoNuevo, alias, codigo, naturalezaCuenta,
            bancoSeleccionado, false, null, false);
    }

    static boolean esCredito(Context contexto, String cuentaId) {
        return esCredito(Registro.db(contexto), cuentaId);
    }

    static boolean esCredito(SQLiteDatabase db, String cuentaId) {
        if (cuentaId == null) return false;
        try (Cursor c = db.rawQuery("SELECT 1 FROM cuentas c JOIN tipos_cuenta t ON t.id=c.tipo_id "
                + "WHERE c.id=? AND " + TIPO_CREDITO_SQL, new String[]{cuentaId})) {
            return c.moveToFirst();
        }
    }

    static String aliasCuenta(Context contexto, String id) {
        try (Cursor c = Registro.db(contexto).rawQuery("SELECT nombre FROM cuentas WHERE id=?", new String[]{id})) {
            return c.moveToFirst() ? c.getString(0) : "";
        }
    }

    static boolean permiteCambiarProducto(Context contexto, String cuenta) {
        return permiteCambiarProducto(Registro.db(contexto), cuenta);
    }

    private static boolean permiteCambiarProducto(SQLiteDatabase db, String cuenta) {
        try (Cursor c = db.rawQuery("SELECT 1 WHERE EXISTS "
                + "(SELECT 1 FROM movimientos WHERE cuenta_origen_id=? OR cuenta_destino_id=?) "
                + "OR EXISTS (SELECT 1 FROM cuentas_saldo_inicial WHERE cuenta_id=?) "
                + "OR EXISTS (SELECT 1 FROM bolsillos_cuenta WHERE cuenta_id=?) "
                + "OR EXISTS (SELECT 1 FROM gmf_cuentas_350 WHERE cuenta_id=?)",
                new String[]{cuenta, cuenta, cuenta, cuenta, cuenta})) {
            return !c.moveToFirst();
        }
    }

    static void guardarCuenta(Context contexto, String cuentaAnterior, String tipoId, String entidadNueva,
                              String tipoNuevo, String alias, String codigo, NaturalezaCuenta naturalezaCuenta,
                              String bancoSeleccionado, boolean credito, Long cupo, boolean marcar350) {
        guardarCuenta(contexto, cuentaAnterior, tipoId, entidadNueva, tipoNuevo, alias, codigo,
            naturalezaCuenta, bancoSeleccionado, credito, cupo, marcar350, false, "");
    }

    static void guardarCuenta(Context contexto, String cuentaAnterior, String tipoId, String entidadNueva,
                              String tipoNuevo, String alias, String codigo, NaturalezaCuenta naturalezaCuenta,
                              String bancoSeleccionado, boolean credito, Long cupo, boolean marcar350,
                              boolean otroTitular, String nombreTitular) {
        String nombre = nombreValido(alias, "Escribe el nombre de la cuenta.");
        String moneda = normalizarMoneda(codigo);
        SQLiteDatabase db = Registro.db(contexto);
        db.beginTransaction();
        try {
            if (cuentaAnterior != null && !permiteCambiarProducto(db, cuentaAnterior))
                throw new IllegalArgumentException("La cuenta ya tiene historial. Puedes cambiar su naturaleza desde el detalle.");
            boolean antesCredito = esCredito(db, cuentaAnterior);
            String tipo = tipoId;
            String banco = bancoSeleccionado;
            if (tipo != null) banco = entidadTipo(db, tipo).id;
            if (banco == null) {
                String escrito = nombreValido(entidadNueva, "Escribe el nombre de la entidad.");
                EntidadFinanciera conocida = identificarEntidad(db, escrito);
                banco = conocida == null ? buscarOCrear(db, "bancos", escrito, null) : conocida.id;
            }
            EntidadFinanciera entidad = entidadPorId(db, banco);
            boolean esCredito = credito || esProductoCredito(tipoNuevo) || (tipo != null && esTipoCredito(db, tipo));
            if (esCredito) {
                if (!PoliticaCuentas.esMayorDeEdad(contexto) || entidad.perfil == EntidadFinanciera.Perfil.EFECTIVO)
                    throw new IllegalArgumentException("Elige una entidad financiera y un perfil mayor de edad.");
                tipo = tipoCredito(db, banco);
            } else if (entidad.perfil == EntidadFinanciera.Perfil.EFECTIVO) {
                tipo = buscarOCrear(db, "tipos_cuenta", "Billetera física", banco);
            } else if (COP.equals(moneda)) {
                PoliticaCuentas.validarNaturaleza(db, entidad, naturalezaCuenta);
                if (entidad.perfil != EntidadFinanciera.Perfil.PERSONALIZADA) {
                    tipo = buscarOCrear(db, "tipos_cuenta", nombreProducto(naturalezaCuenta), banco);
                }
            }
            if (tipo == null) {
                String producto = nombreValido(tipoNuevo, "Escribe el tipo de producto.");
                tipo = buscarOCrear(db, "tipos_cuenta", producto, banco);
            }

            String cuentaId = cuentaAnterior == null ? "cta_" + UUID.randomUUID() : cuentaAnterior;
            ContentValues cuenta = new ContentValues();
            cuenta.put("tipo_id", tipo);
            cuenta.put("nombre", nombre);
            if (cuentaAnterior == null) {
                cuenta.put("id", cuentaId);
                db.insertOrThrow("cuentas", null, cuenta);
            } else {
                if (db.update("cuentas", cuenta, "id=?", new String[]{cuentaId}) != 1)
                    throw new IllegalArgumentException("La cuenta ya no está disponible.");
                db.delete("naturalezas_cuenta", "cuenta_id=?", new String[]{cuentaId});
            }
            if (COP.equals(moneda)) {
                db.delete("monedas_cuentas", "cuenta_id=?", new String[]{cuentaId});
            } else {
                ContentValues vinculo = new ContentValues();
                vinculo.put("cuenta_id", cuentaId);
                vinculo.put("moneda", moneda);
                db.replaceOrThrow("monedas_cuentas", null, vinculo);
            }
            if (!esCredito && PoliticaCuentas.clasificable(db, cuentaId) && naturalezaCuenta != null)
                PoliticaCuentas.naturalezaInicial(db, cuentaId, naturalezaCuenta);
            if (esCredito || antesCredito) CuentasLocales.guardarLimite(db, cuentaId, esCredito ? cupo : null);
            PoliticaCuentas.asignarTitular(db, cuentaId, otroTitular, nombreTitular,
                cuentaAnterior == null ? "0001-01-01" : java.time.LocalDate.now(Registro.BOGOTA).toString());
            if (marcar350) PoliticaCuentas.cambiarMarca(contexto, cuentaId);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        Registro.notificarCambios(contexto);
    }

    private static boolean esProductoCredito(String nombre) {
        return nombre != null && NormalizadorEntidades.Producto.detectar(Movimiento.normalizarAlias(nombre))
            == NormalizadorEntidades.Producto.CREDITO;
    }

    private static String tipoCredito(SQLiteDatabase db, String banco) {
        try (Cursor c = db.rawQuery("SELECT t.id FROM tipos_cuenta t WHERE t.banco_id=? AND t.activo=1 AND "
                + TIPO_CREDITO_SQL + " ORDER BY (t.nombre=?) DESC,t.id", new String[]{banco, PRODUCTO_CREDITO})) {
            if (c.moveToFirst()) return c.getString(0);
        }
        return buscarOCrear(db, "tipos_cuenta", PRODUCTO_CREDITO, banco);
    }

    private static boolean esTipoCredito(SQLiteDatabase db, String id) {
        try (Cursor c = db.rawQuery("SELECT 1 FROM tipos_cuenta t WHERE t.id=? AND " + TIPO_CREDITO_SQL,
                new String[]{id})) {
            return c.moveToFirst();
        }
    }

    private static EntidadFinanciera entidadPorId(SQLiteDatabase db, String id) {
        try (Cursor c = db.rawQuery("SELECT " + DATOS_ENTIDAD + " FROM bancos b "
                + "LEFT JOIN entidades_financieras e ON e.banco_id=b.id WHERE b.id=? AND b.activo=1",
                new String[]{id})) {
            if (c.moveToFirst()) return entidad(c);
        }
        throw new IllegalArgumentException("La entidad no está disponible para esta cuenta.");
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
