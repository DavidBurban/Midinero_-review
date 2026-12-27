package co.registro.movimientos;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

final class Respaldo {
    private static final String NOMBRE_DB = "mi-dinero.sqlite";
    private static final int VERSION_MINIMA = 4;

    static final class Vista implements java.io.Closeable {
        private final File archivo;
        final int version;
        final long movimientos;
        final long cuentas;
        final long confirmados;
        final long pendientes;
        final String desde;
        final String hasta;

        Vista(File archivo, int version, long movimientos, long cuentas, long confirmados, String desde, String hasta) {
            this.archivo = archivo;
            this.version = version;
            this.movimientos = movimientos;
            this.cuentas = cuentas;
            this.confirmados = confirmados;
            this.pendientes = movimientos - confirmados;
            this.desde = desde;
            this.hasta = hasta;
        }

        @Override public void close() {
            borrarSiExiste(archivo);
        }
    }

    private Respaldo() {}

    static void exportarSqlite(Context contexto, Uri destino) throws IOException {
        exportarSqlite(contexto, destino, null);
    }

    static void exportarSqlite(Context contexto, Uri destino, char[] clave) throws IOException {
        File copia = File.createTempFile("mi-dinero-export-", ".sqlite", contexto.getCacheDir());
        try {
            prepararSqlite(contexto, copia);
            try (InputStream entrada = new FileInputStream(copia);
                 OutputStream salida = contexto.getContentResolver().openOutputStream(destino, "wt")) {
                if (salida == null) throw new IOException("No se pudo abrir el destino seleccionado.");
                if (clave == null) copiarFlujo(entrada, salida);
                else CifradoRespaldo.escribir(entrada, salida, clave);
            }
        } finally {
            borrarSiExiste(copia);
        }
    }

    static void prepararSqlite(Context contexto, File copia) throws IOException {
        synchronized (Registro.class) {
            File actual = contexto.getDatabasePath(NOMBRE_DB);
            if (CanalApp.esPruebas(contexto)) {
                long base = actual.length();
                long wal = new File(actual.getPath() + "-wal").length();
                EspacioMiDinero.exigir(copia.getParentFile(), Math.addExact(base, wal), 1, "preparar la copia de seguridad");
            }
            Registro.prepararCheckpoint(contexto);
            Registro.cerrarBase();
            if (CanalApp.esPruebas(contexto))
                EspacioMiDinero.exigir(copia.getParentFile(), Files.size(actual.toPath()), 1, "preparar la copia de seguridad");
            Files.copy(actual.toPath(), copia.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        validarArchivoSqlite(contexto, copia);
    }

    static void exportarPdf(Context contexto, Uri destino, java.time.YearMonth mes, String moneda) throws IOException {
        try (OutputStream salida = contexto.getContentResolver().openOutputStream(destino, "wt")) {
            if (salida == null) throw new IOException("No se pudo abrir el destino seleccionado.");
            ResumenPdf.escribir(contexto, mes, moneda, salida);
        }
    }

    static Vista previsualizar(Context contexto, Uri origen) throws IOException {
        return previsualizar(contexto, origen, null);
    }

    static Vista previsualizar(Context contexto, Uri origen, char[] clave) throws IOException {
        File dbDestino = contexto.getDatabasePath(NOMBRE_DB);
        File carpeta = dbDestino.getParentFile();
        if (carpeta == null) throw new IOException("No se encontró la carpeta de base de datos.");
        Files.createDirectories(carpeta.toPath());
        boolean prueba = CanalApp.esPruebas(contexto);
        if (prueba) {
            long declarado = EspacioMiDinero.tamanoSeleccionado(contexto, origen);
            try {
                EspacioMiDinero.exigir(carpeta, EspacioMiDinero.tamanoRestaurar(declarado), 1, "preparar la restauración");
            } catch (IOException error) {
                if (declarado <= 0) throw new IOException(error.getMessage()
                    + " El proveedor no informa el tamaño; si puedes, elige una copia local del archivo.", error);
                throw error;
            }
        }
        File temporal = File.createTempFile("mi-dinero-restaurar-", ".sqlite", carpeta);
        boolean listo = false;
        try {
            try (InputStream entrada = contexto.getContentResolver().openInputStream(origen);
                 FileOutputStream salida = new FileOutputStream(temporal)) {
                if (entrada == null) throw new IOException("No se pudo leer el archivo seleccionado.");
                OutputStream limitado = prueba ? EspacioMiDinero.limitarRestauracion(salida, carpeta) : salida;
                if (clave == null) copiarFlujo(entrada, limitado);
                else CifradoRespaldo.leer(entrada, limitado, clave);
                limitado.flush();
                salida.getFD().sync();
            }
            Vista vista = validarArchivoSqlite(contexto, temporal);
            listo = true;
            return vista;
        } finally {
            if (!listo) borrarSiExiste(temporal);
        }
    }

    static CompararRespaldo.Resultado comparar(Context contexto,Vista vista) {
        // La primera schema con ambas lecturas compatibles incluye todas las clasificaciones.
        if (vista.version < 20) return null;
        return CompararRespaldo.comparar(contexto,vista.archivo);
    }

    static void restaurarSqlite(Context contexto, Vista vista) throws IOException {
        restaurarSqlite(contexto, vista, null, null);
    }

    static void restaurarSqlite(Context contexto, Vista vista, Uri resguardo, char[] claveResguardo)
            throws IOException {
        // Se restaura el mismo archivo privado que pasó la vista previa, no otra lectura del URI.
        if ((resguardo == null) != (claveResguardo == null))
            throw new IOException("Falta la copia de seguridad de esta instalación.");
        if (CanalApp.esPruebas(contexto) && resguardo == null)
            throw new IOException("Primero guarda una copia cifrada de Pruebas.");
        if (CanalApp.esPruebas(contexto)) {
            // La base temporal ya existe. Reservar su posible crecimiento y la copia de retorno
            // antes de migración/reemplazo; la cuota del destino SAF escogido no se puede verificar.
            long temporal = Math.multiplyExact(Files.size(vista.archivo.toPath()), 2L);
            java.nio.file.Path destinoActual = contexto.getDatabasePath(NOMBRE_DB).toPath();
            long actual = Files.isRegularFile(destinoActual) ? Math.multiplyExact(Files.size(destinoActual), 2L) : 0L;
            EspacioMiDinero.exigir(vista.archivo.getParentFile(), Math.addExact(temporal, actual), 1, "restaurar y verificar la copia de retorno");
        }
        migrarCopia(contexto, vista);
        File dbDestino = contexto.getDatabasePath(NOMBRE_DB);
        synchronized (Registro.class) {
            if (resguardo != null) {
                // No se permiten cambios entre la copia de retorno y el reemplazo.
                exportarSqlite(contexto, resguardo, claveResguardo);
                try (Vista confirmada = previsualizar(contexto, resguardo, claveResguardo)) {
                    if (confirmada.version != BaseLocal.version(contexto))
                        throw new IOException("No se pudo comprobar la copia de retorno. No se cambiaron tus datos.");
                }
            }
            Registro.prepararCheckpoint(contexto);
            Registro.cerrarBase();
            for (String sufijo : new String[]{"-wal", "-shm", "-journal"}) {
                Files.deleteIfExists(new File(dbDestino.getPath() + sufijo).toPath());
            }
            Files.move(vista.archivo.toPath(), dbDestino.toPath(),
                StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        }
        Registro.notificarCambios(contexto);
    }

    // Applies precisely the same migration and validation as restoration, but only to
    // the temporary file. This entry point never exports, swaps or reopens the live DB.
    static Vista ensayar(Context contexto, Uri fuente, char[] clave) throws IOException {
        try (Vista previa = previsualizar(contexto, fuente, clave)) {
            if (CanalApp.esPruebas(contexto))
                EspacioMiDinero.exigir(previa.archivo.getParentFile(),
                    Math.multiplyExact(Files.size(previa.archivo.toPath()), 2L), 1, "ensayar el respaldo");
            migrarCopia(contexto, previa);
            Vista resultado = validarArchivoSqlite(contexto, previa.archivo);
            if (resultado.version != BaseLocal.version(contexto)
                    || resultado.movimientos != previa.movimientos || resultado.cuentas != previa.cuentas
                    || resultado.confirmados != previa.confirmados)
                throw new IOException("El ensayo no conservó las cuentas o los estados.");
            // Vista contains summary fields only after this scope; the temp file is deleted.
            return resultado;
        }
    }

    private static void migrarCopia(Context contexto, Vista vista) throws IOException {
        try (SQLiteDatabase copia = SQLiteDatabase.openDatabase(vista.archivo.getPath(), null,
                SQLiteDatabase.OPEN_READWRITE)) {
            copia.setForeignKeyConstraintsEnabled(true);
            copia.beginTransaction();
            try {
                BaseLocal.aplicar(contexto, copia, vista.version, BaseLocal.version(contexto));
                copia.setVersion(BaseLocal.version(contexto));
                copia.execSQL("INSERT OR IGNORE INTO preferencias(clave,valor) VALUES ('historial_07_importado','true')");
                copia.setTransactionSuccessful();
            } finally {
                copia.endTransaction();
            }
        }
        validarArchivoSqlite(contexto, vista.archivo);
    }

    private static List<String> esquema(SQLiteDatabase db) {
        List<String> definiciones = new java.util.ArrayList<>();
        try (Cursor c = db.rawQuery(
                "SELECT type,name,sql FROM sqlite_master WHERE sql IS NOT NULL "
                + "AND name NOT LIKE 'sqlite_%' AND name<>'android_metadata' ORDER BY type,name", null)) {
            while (c.moveToNext()) {
                definiciones.add(c.getString(0) + ":" + c.getString(1) + ":"
                    + c.getString(2).replaceAll("\\s+", " ").trim());
            }
        }
        return definiciones;
    }

    private static Vista validarArchivoSqlite(Context contexto, File archivo) throws IOException {
        if (!archivo.exists() || archivo.length() < 4096) {
            throw new IOException("El archivo seleccionado no es una base de datos SQLite válida.");
        }
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(
                archivo.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY)) {
            if (pragmaLong(db, "PRAGMA application_id") != BaseLocal.APPLICATION_ID) {
                throw new IOException("El archivo no corresponde a un respaldo de Mi Dinero.");
            }
            int version = (int) pragmaLong(db, "PRAGMA user_version");
            if (version < VERSION_MINIMA || version > BaseLocal.version(contexto)) {
                throw new IOException("Versión de esquema incompatible (" + version + ").");
            }
            try (SQLiteDatabase referencia = SQLiteDatabase.create(null)) {
                BaseLocal.aplicar(contexto, referencia, 0, version);
                if (!esquema(db).equals(esquema(referencia))) {
                    throw new IOException("Las tablas, índices o reglas de integridad del respaldo son incompatibles.");
                }
            }
            try (Cursor c = db.rawQuery("PRAGMA integrity_check", null)) {
                if (!c.moveToFirst() || !"ok".equalsIgnoreCase(c.getString(0)) || c.moveToNext()) {
                    throw new IOException("La verificación de integridad de SQLite falló.");
                }
            }
            try (Cursor c = db.rawQuery("PRAGMA foreign_key_check", null)) {
                if (c.moveToFirst()) {
                    throw new IOException("El respaldo contiene referencias rotas entre tablas.");
                }
            }
            long cuentas = pragmaLong(db, "SELECT count(*) FROM cuentas");
            try (Cursor c = db.rawQuery("SELECT count(*),min(fecha),max(fecha),"
                    + "COALESCE(sum(CASE WHEN estado='completo' THEN 1 ELSE 0 END),0) "
                    + "FROM movimientos WHERE eliminado_ms IS NULL", null)) {
                if (!c.moveToFirst()) throw new IOException("No se pudo leer el resumen del respaldo.");
                return new Vista(archivo, version, c.getLong(0), cuentas, c.getLong(3),
                    c.getString(1), c.getString(2));
            }
        } catch (RuntimeException error) {
            throw new IOException("Archivo SQLite dañado o ilegible.", error);
        }
    }

    static void exportarCsv(Context contexto, Uri destino) throws IOException {
        exportarCsv(contexto, destino, Registro.lista(contexto));
    }

    static void exportarCsv(Context contexto, Uri destino, JSONArray lista) throws IOException {
        try (OutputStream salida = contexto.getContentResolver().openOutputStream(destino, "wt")) {
            if (salida == null) throw new IOException("No se pudo abrir el destino CSV.");
            escribirCsv(salida, lista);
        }
    }

    static void escribirCsv(OutputStream salida, JSONArray lista) throws IOException {
        salida.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
        try (BufferedWriter escritor = new BufferedWriter(
                new OutputStreamWriter(salida, StandardCharsets.UTF_8))) {
            escritor.write("id,fecha,tipo,estado,monto_cop,cuenta_origen,cuenta_destino,categoria,motivo,"
                + "gmf_estado,gmf_impuesto_cop,canal,moneda,monto,medio,referencia,comercio,etiquetas\n");
            for (int i = 0; i < lista.length(); i++) {
                JSONObject item = lista.optJSONObject(i);
                String moneda = item.optString("moneda", CatalogoLocal.COP);
                String monto = item.optString("monto");
                String gmfCop = item.isNull("gmfCent")
                    ? ""
                    : java.math.BigDecimal.valueOf(item.optLong("gmfCent"), 2).toPlainString();
                escritor.write(csv(item.optString("id")) + ","
                    + csv(item.optString("fechaCivil")) + ","
                    + csv(item.isNull("saldoConciliado") ? item.optString("tipo") : "ajuste") + ","
                    + csv(item.optString("estado")) + ","
                    + csv(CatalogoLocal.COP.equals(moneda) ? monto : "") + ","
                    + csv(item.optString("cuentaOrigen")) + ","
                    + csv(item.optString("cuentaDestino")) + ","
                    + csv(item.optString("categoria")) + ","
                    + csv(item.optString("motivo")) + ","
                    + csv(item.optString("gmfEstado")) + ","
                    + csv(gmfCop) + ","
                    + csv(item.optString("origen")) + ","
                    + csv(moneda) + "," + csv(monto) + "," + csv(item.optString("medio")) + ","
                    + csv(item.optString("referencia")) + "," + csv(item.optString("comercio")) + ","
                    + csv(item.optString("etiquetas")) + "\n");
            }
        }
    }

    private static String csv(String valor) {
        if (valor == null) return "";
        String limpio = valor.trim();
        if ((!limpio.isEmpty() && "=+-@".indexOf(limpio.charAt(0)) >= 0)
                || valor.startsWith("\t") || valor.startsWith("\r") || valor.startsWith("\n")) {
            valor = "'" + valor;
        }
        String escapado = valor.replace("\"", "\"\"");
        if (escapado.contains(",") || escapado.contains("\"") || escapado.contains("\n") || escapado.contains("\r")) {
            return "\"" + escapado + "\"";
        }
        return escapado;
    }

    private static long pragmaLong(SQLiteDatabase db, String sql) {
        try (Cursor c = db.rawQuery(sql, null)) {
            return c.moveToFirst() ? c.getLong(0) : 0L;
        }
    }

    private static void copiarFlujo(InputStream entrada, OutputStream salida) throws IOException {
        byte[] buffer = new byte[8192];
        int leidos;
        while ((leidos = entrada.read(buffer)) != -1) {
            salida.write(buffer, 0, leidos);
        }
        salida.flush();
    }

    private static void borrarSiExiste(File archivo) {
        if (archivo.exists()) {
            //noinspection ResultOfMethodCallIgnored
            archivo.delete();
        }
    }
}

