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
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

final class Respaldo {
    private static final String NOMBRE_DB = "mi-dinero.sqlite";
    private static final long APP_ID_ESPERADO = 1296904248L; // 0x4D4D3038
    private static final int VERSION_ESPERADA = 4;
    private static final List<String> TABLAS_REQUERIDAS = Arrays.asList(
        "bancos", "tipos_cuenta", "cuentas", "categorias", "uvt", "reglas_gmf",
        "movimientos", "snapshots_gmf", "cierres_anuales", "preferencias", "claves_aviso_android"
    );

    private Respaldo() {}

    static void exportarSqlite(Context contexto, Uri destino) throws IOException {
        File copia = File.createTempFile("mi-dinero-export-", ".sqlite", contexto.getCacheDir());
        try {
            List<String> esquema;
            synchronized (Registro.class) {
                esquema = esquema(Registro.db(contexto));
                Registro.prepararCheckpoint(contexto);
                Registro.cerrarBase();
                File actual = contexto.getDatabasePath(NOMBRE_DB);
                Files.copy(actual.toPath(), copia.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            validarArchivoSqlite(copia, esquema);
            try (InputStream entrada = new FileInputStream(copia);
                 OutputStream salida = contexto.getContentResolver().openOutputStream(destino, "wt")) {
                if (salida == null) throw new IOException("No se pudo abrir el destino seleccionado.");
                copiarFlujo(entrada, salida);
            }
        } finally {
            borrarSiExiste(copia);
        }
    }

    static void restaurarSqlite(Context contexto, Uri origen) throws IOException {
        File dbDestino = contexto.getDatabasePath(NOMBRE_DB);
        File carpeta = dbDestino.getParentFile();
        if (carpeta == null) throw new IOException("No se encontró la carpeta de base de datos.");
        Files.createDirectories(carpeta.toPath());
        File temporal = File.createTempFile("mi-dinero-restaurar-", ".sqlite", carpeta);
        try {
            try (InputStream entrada = contexto.getContentResolver().openInputStream(origen);
                 FileOutputStream salida = new FileOutputStream(temporal)) {
                if (entrada == null) throw new IOException("No se pudo leer el archivo seleccionado.");
                copiarFlujo(entrada, salida);
                salida.getFD().sync();
            }
            List<String> esquema;
            synchronized (Registro.class) {
                esquema = esquema(Registro.db(contexto));
            }
            validarArchivoSqlite(temporal, esquema);
            // Una restauración confirmada reemplaza los datos locales. Evitar que
            // se vuelvan a importar las preferencias históricas de este teléfono.
            try (SQLiteDatabase copia = SQLiteDatabase.openDatabase(temporal.getPath(), null,
                    SQLiteDatabase.OPEN_READWRITE)) {
                copia.execSQL("INSERT OR IGNORE INTO preferencias(clave,valor) VALUES ('historial_07_importado','true')");
            }
            synchronized (Registro.class) {
                Registro.prepararCheckpoint(contexto);
                Registro.cerrarBase();
                for (String sufijo : new String[]{"-wal", "-shm", "-journal"}) {
                    Files.deleteIfExists(new File(dbDestino.getPath() + sufijo).toPath());
                }
                Files.move(temporal.toPath(), dbDestino.toPath(),
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            }
            Registro.notificarCambios();
        } finally {
            borrarSiExiste(temporal);
        }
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

    private static void validarArchivoSqlite(File archivo, List<String> esquemaEsperado) throws IOException {
        if (!archivo.exists() || archivo.length() < 4096) {
            throw new IOException("El archivo seleccionado no es una base de datos SQLite válida.");
        }
        SQLiteDatabase db = null;
        try {
            db = SQLiteDatabase.openDatabase(
                archivo.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY);

            long appId = pragmaLong(db, "PRAGMA application_id");
            if (appId != APP_ID_ESPERADO) {
                throw new IOException("El archivo no corresponde a un respaldo de Mi Dinero.");
            }

            int version = (int) pragmaLong(db, "PRAGMA user_version");
            if (version != VERSION_ESPERADA) {
                throw new IOException("Versión de esquema incompatible (" + version + ").");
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

            Set<String> tablas = new HashSet<>();
            try (Cursor c = db.rawQuery(
                    "SELECT name FROM sqlite_master WHERE type='table'", null)) {
                while (c.moveToNext()) tablas.add(c.getString(0));
            }
            if (!tablas.containsAll(TABLAS_REQUERIDAS) || !esquema(db).equals(esquemaEsperado)) {
                throw new IOException("Las tablas, índices o reglas de integridad del respaldo son incompatibles.");
            }
        } catch (RuntimeException error) {
            throw new IOException("Archivo SQLite dañado o ilegible: " + error.getMessage(), error);
        } finally {
            if (db != null) db.close();
        }
    }

    static void exportarCsv(Context contexto, Uri destino) throws IOException {
        JSONArray lista = Registro.lista(contexto);
        try (OutputStream salida = contexto.getContentResolver().openOutputStream(destino, "wt")) {
            if (salida == null) throw new IOException("No se pudo abrir el destino CSV.");
            salida.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
            try (BufferedWriter escritor = new BufferedWriter(
                    new OutputStreamWriter(salida, StandardCharsets.UTF_8))) {
                escritor.write("id,fecha,tipo,estado,monto_cop,cuenta_origen,cuenta_destino,categoria,motivo,gmf_estado,gmf_impuesto_cop,canal\n");
                for (int i = 0; i < lista.length(); i++) {
                    JSONObject item = lista.optJSONObject(i);
                    String gmfCop = item.isNull("gmfCent")
                        ? ""
                        : java.math.BigDecimal.valueOf(item.optLong("gmfCent"), 2).toPlainString();
                    escritor.write(csv(item.optString("id")) + ","
                        + csv(item.optString("fechaCivil")) + ","
                        + csv(item.optString("tipo")) + ","
                        + csv(item.optString("estado")) + ","
                        + csv(item.optString("monto")) + ","
                        + csv(item.optString("cuentaOrigen")) + ","
                        + csv(item.optString("cuentaDestino")) + ","
                        + csv(item.optString("categoria")) + ","
                        + csv(item.optString("motivo")) + ","
                        + csv(item.optString("gmfEstado")) + ","
                        + csv(gmfCop) + ","
                        + csv(item.optString("origen")) + "\n");
                }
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

