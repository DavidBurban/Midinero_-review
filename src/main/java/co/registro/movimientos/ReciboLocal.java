package co.registro.movimientos;

import android.content.Context;
import android.net.Uri;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

final class ReciboLocal {
    static final int LIMITE = 8 * 1024 * 1024;
    private ReciboLocal() { }

    private static AtomicFile archivo(Context contexto, String id) {
        if (id == null || id.isEmpty() || id.length() > 1024) throw new IllegalArgumentException();
        String nombre = UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8)).toString();
        return new AtomicFile(new File(new File(contexto.getNoBackupFilesDir(), "recibos-locales"), nombre));
    }

    static synchronized boolean existe(Context contexto, String id) {
        return archivo(contexto, id).getBaseFile().isFile();
    }

    static synchronized void eliminar(Context contexto, String id) {
        archivo(contexto, id).delete();
    }

    static synchronized void guardar(Context contexto, String id, Uri seleccionado) throws IOException {
        if (!"content".equals(seleccionado.getScheme())) throw new IOException("Elige el archivo con el selector de Android.");
        AtomicFile destino = archivo(contexto, id);
        try (InputStream origen = contexto.getContentResolver().openInputStream(seleccionado)) {
            if (origen == null) throw new IOException("No se pudo abrir el archivo.");
            byte[] inicio = prefijo(origen);
            extension(inicio);
            FileOutputStream salida = destino.startWrite();
            try {
                salida.write(inicio);
                copiar(origen, salida, inicio.length);
                destino.finishWrite(salida);
            } catch (IOException | RuntimeException error) {
                destino.failWrite(salida);
                throw error;
            }
        }
    }

    static synchronized File paraCompartir(Context contexto, String id) throws IOException {
        try (FileInputStream origen = archivo(contexto, id).openRead()) {
            byte[] inicio = prefijo(origen);
            File temporal = RespaldoFileProvider.preparar(contexto, "MiDinero-Recibo." + extension(inicio));
            try (FileOutputStream salida = new FileOutputStream(temporal)) {
                salida.write(inicio);
                copiar(origen, salida, inicio.length);
                return temporal;
            } catch (IOException | RuntimeException error) {
                temporal.delete();
                throw error;
            }
        }
    }

    private static byte[] prefijo(InputStream origen) throws IOException {
        byte[] bytes = new byte[16];
        int leidos = 0;
        for (int n; leidos < bytes.length && (n = origen.read(bytes, leidos, bytes.length - leidos)) > 0;)
            leidos += n;
        return java.util.Arrays.copyOf(bytes, leidos);
    }

    static String extension(byte[] b) throws IOException {
        if (empieza(b, 0, 0x25, 0x50, 0x44, 0x46, 0x2d)) return "pdf";
        if (empieza(b, 0, 0xff, 0xd8, 0xff)) return "jpg";
        if (empieza(b, 0, 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)) return "png";
        if (empieza(b, 0, 0x52, 0x49, 0x46, 0x46) && empieza(b, 8, 0x57, 0x45, 0x42, 0x50)) return "webp";
        throw new IOException("Adjunta un PDF o una imagen JPG, PNG o WebP de hasta 8 MB.");
    }

    private static boolean empieza(byte[] b, int inicio, int... valores) {
        if (b.length < inicio + valores.length) return false;
        for (int i = 0; i < valores.length; i++) if ((b[inicio + i] & 0xff) != valores[i]) return false;
        return true;
    }

    static void copiar(InputStream origen, java.io.OutputStream salida, int total) throws IOException {
        byte[] bloque = new byte[8192];
        for (int n; (n = origen.read(bloque)) != -1;) {
            if ((total += n) > LIMITE) throw new IOException("El recibo supera el límite de 8 MB.");
            salida.write(bloque, 0, n);
        }
    }
}
