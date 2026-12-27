package co.registro.movimientos;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** Proveedor local de solo lectura para copias preparadas expresamente para compartir. */
public final class RespaldoFileProvider extends ContentProvider {
    private static final String CARPETA = "archivos_para_compartir";

    private static String autoridad(Context contexto) {
        return contexto.getPackageName() + ".archivos";
    }

    static File preparar(Context contexto, String nombre) throws IOException {
        if (!nombreValido(nombre)) throw new IOException("Nombre de exportación no válido");
        File raiz = new File(contexto.getCacheDir(), CARPETA);
        File[] anteriores = raiz.listFiles();
        if (anteriores != null) {
            long vencido = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7);
            for (File entrada : anteriores) if (entrada.lastModified() < vencido) {
                File[] archivos = entrada.listFiles();
                if (archivos != null) for (File archivo : archivos) archivo.delete();
                entrada.delete();
            }
        }
        File sesion = new File(raiz, UUID.randomUUID().toString());
        if (!sesion.mkdirs()) throw new IOException("No se pudo preparar el archivo");
        return new File(sesion, nombre);
    }

    static Uri uri(Context contexto, File preparado) {
        return new Uri.Builder().scheme("content").authority(autoridad(contexto))
            .appendPath(preparado.getParentFile().getName()).appendPath(preparado.getName()).build();
    }

    private static boolean nombreValido(String nombre) {
        return nombre.matches("MiDinero-Recibo\\.(jpg|png|webp)")
            || nombre.matches("MiDinero-[A-Za-z0-9_-]+\\.(pdf|sqlite|csv)");
    }

    private File archivo(Uri uri) throws FileNotFoundException {
        Context contexto = getContext();
        List<String> ruta = uri.getPathSegments();
        if (contexto == null || !autoridad(contexto).equals(uri.getAuthority()) || ruta.size() != 2
                || !ruta.get(0).matches("[0-9a-f-]{36}") || !nombreValido(ruta.get(1))) {
            throw new FileNotFoundException("Archivo no disponible");
        }
        File raiz = new File(contexto.getCacheDir(), CARPETA);
        File destino = new File(new File(raiz, ruta.get(0)), ruta.get(1));
        try {
            File canonico = destino.getCanonicalFile();
            File esperado = new File(new File(raiz.getCanonicalFile(), ruta.get(0)), ruta.get(1));
            if (canonico.equals(esperado) && canonico.isFile()) return canonico;
        } catch (IOException error) {
            throw new FileNotFoundException("No se pudo abrir la exportación");
        }
        throw new FileNotFoundException("Archivo no disponible");
    }

    @Override public boolean onCreate() { return true; }

    @Override public String getType(Uri uri) {
        try {
            String nombre = archivo(uri).getName();
            if (nombre.endsWith(".pdf")) return "application/pdf";
            if (nombre.endsWith(".jpg")) return "image/jpeg";
            if (nombre.endsWith(".png")) return "image/png";
            if (nombre.endsWith(".webp")) return "image/webp";
            return nombre.endsWith(".csv") ? "text/csv" : "application/octet-stream";
        } catch (FileNotFoundException error) {
            return null;
        }
    }

    @Override public Cursor query(Uri uri, String[] columnas, String seleccion, String[] argumentos, String orden) {
        String[] campos = columnas == null ? new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE} : columnas;
        MatrixCursor datos = new MatrixCursor(campos);
        try {
            File exportado = archivo(uri);
            Object[] fila = new Object[campos.length];
            for (int i = 0; i < campos.length; i++) {
                if (OpenableColumns.DISPLAY_NAME.equals(campos[i])) fila[i] = exportado.getName();
                if (OpenableColumns.SIZE.equals(campos[i])) fila[i] = exportado.length();
            }
            datos.addRow(fila);
        } catch (FileNotFoundException ignorado) {
            // Un archivo temporal que expiró no tiene resultados.
        }
        return datos;
    }

    @Override public ParcelFileDescriptor openFile(Uri uri, String modo) throws FileNotFoundException {
        if (!"r".equals(modo)) throw new FileNotFoundException("Sólo se permite leer");
        return ParcelFileDescriptor.open(archivo(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public Uri insert(Uri uri, ContentValues valores) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri uri, ContentValues valores, String seleccion, String[] argumentos) {
        throw new UnsupportedOperationException();
    }
    @Override public int delete(Uri uri, String seleccion, String[] argumentos) {
        throw new UnsupportedOperationException();
    }
}
