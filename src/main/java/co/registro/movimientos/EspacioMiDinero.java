package co.registro.movimientos;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

final class EspacioMiDinero {
    static final long MIB = 1024L * 1024L;
    static final long MAX_RESTAURAR = 260L * MIB;
    static final long RESERVA = 12L * MIB;

    private EspacioMiDinero() { }

    static long requerido(long bytes, int copias) {
        if (bytes < 0 || copias < 1) throw new IllegalArgumentException();
        return Math.addExact(RESERVA, Math.multiplyExact(bytes, copias));
    }

    static boolean alcanza(long disponible, long bytes, int copias) {
        return disponible >= requerido(bytes, copias);
    }

    static void exigir(File carpeta, long bytes, int copias, String accion) throws IOException {
        long necesario = requerido(bytes, copias), libre = carpeta.getUsableSpace();
        if (libre < necesario) throw new IOException("Espacio insuficiente para " + accion + ": libera al menos "
            + ((necesario - libre + MIB - 1) / MIB) + " MiB en el teléfono y vuelve a intentar. "
            + "No borres Mi Dinero ni sus datos.");
    }

    static long tamanoSeleccionado(Context contexto, Uri uri) {
        try (Cursor c = contexto.getContentResolver().query(uri,
                new String[]{OpenableColumns.SIZE}, null, null, null)) {
            return c != null && c.moveToFirst() && !c.isNull(0) && c.getLong(0) >= 0 ? c.getLong(0) : -1L;
        } catch (RuntimeException noDisponible) { return -1L; }
    }

    static long tamanoRestaurar(long declarado) throws IOException {
        if (declarado > MAX_RESTAURAR) throw new IOException("El archivo supera el límite admitido de 260 MiB.");
        return declarado > 0 ? declarado : MAX_RESTAURAR;
    }

    static OutputStream limitarRestauracion(OutputStream salida, File carpeta) {
        return new FilterOutputStream(salida) {
            long escrito;
            long proximaRevision;
            private void antes(int n) throws IOException {
                if (n < 0 || n > MAX_RESTAURAR - escrito)
                    throw new IOException("El respaldo supera el límite admitido de 260 MiB.");
                if (escrito + n >= proximaRevision) {
                    exigir(carpeta, n, 1, "preparar la restauración");
                    proximaRevision = escrito + n + MIB;
                }
                escrito += n;
            }
            @Override public void write(int b) throws IOException { antes(1); out.write(b); }
            @Override public void write(byte[] b, int pos, int n) throws IOException { antes(n); out.write(b, pos, n); }
        };
    }

    static long estimarCsv(ImportacionCsv.Vista vista) {
        long requerido = 0;
        for (ImportacionCsv.Fila fila : vista.movimientos) {
            long caracteres = fila.motivo.length() + fila.categoria.length() + fila.id.length();
            for (String etiqueta : fila.etiquetas) caracteres += etiqueta.length();
            requerido += 2048L + 6L * caracteres;
        }
        return requerido;
    }
}
