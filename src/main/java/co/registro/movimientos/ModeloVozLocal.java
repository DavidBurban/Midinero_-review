package co.registro.movimientos;

import android.content.Context;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Descarga explícita y verificada del modelo español; su uso de voz posterior es local. */
final class ModeloVozLocal {
    static final String NOMBRE = "vosk-model-small-es-0.42";
    static final String URL_DESCARGA = "https://alphacephei.com/vosk/models/vosk-model-small-es-0.42.zip";
    static final String SHA256 = "09b239888f633ef2f0b4e09736e3d9936acfd810bc65d53fad45261762c6511f";
    static final long TAMANO_DESCARGA = 39_817_833L;
    private static final long MAX_ARCHIVO = 80L * 1024 * 1024;
    private static final long MAX_EXTRAIDO = 200L * 1024 * 1024;
    private static final int MAX_ENTRADAS = 20_000;

    interface Progreso {
        void actualizar(long recibido, long total);
    }

    private ModeloVozLocal() { }

    static File directorio(Context contexto) {
        return new File(contexto.getNoBackupFilesDir(), NOMBRE);
    }

    static boolean disponible(Context contexto) {
        File carpeta = directorio(contexto);
        return new File(carpeta, "am/final.mdl").isFile()
            && new File(carpeta, "graph/Gr.fst").isFile()
            && new File(carpeta, "conf/mfcc.conf").isFile();
    }

    static void descargar(Context contexto, Progreso progreso) throws IOException {
        if (disponible(contexto)) return;
        File base = contexto.getNoBackupFilesDir();
        if (!base.isDirectory() && !base.mkdirs()) throw new IOException("No hay espacio privado disponible.");
        File archivoTemporal = File.createTempFile("modelo-voz-", ".zip", base);
        Path extraccion = null;
        try {
            descargarArchivo(archivoTemporal, progreso);
            extraccion = Files.createTempDirectory(base.toPath(), "modelo-voz-");
            Path carpetaEsperada = extraccion.resolve(NOMBRE).normalize();
            extraer(archivoTemporal, extraccion, carpetaEsperada);
            if (!new File(carpetaEsperada.toFile(), "am/final.mdl").isFile()
                    || !new File(carpetaEsperada.toFile(), "graph/Gr.fst").isFile()
                    || !new File(carpetaEsperada.toFile(), "conf/mfcc.conf").isFile()) {
                throw new IOException("El archivo descargado no contiene un modelo completo.");
            }
            File destino = directorio(contexto);
            borrar(destino.toPath());
            try {
                Files.move(carpetaEsperada, destino.toPath(), StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException noAtomico) {
                Files.move(carpetaEsperada, destino.toPath());
            }
        } finally {
            Files.deleteIfExists(archivoTemporal.toPath());
            if (extraccion != null) borrar(extraccion);
        }
    }

    private static void descargarArchivo(File destino, Progreso progreso) throws IOException {
        HttpURLConnection conexion = null;
        try {
            conexion = (HttpURLConnection) new URL(URL_DESCARGA).openConnection();
            conexion.setConnectTimeout(25_000);
            conexion.setReadTimeout(25_000);
            // Solo se permite el destino que se mostró antes de dar permiso.
            conexion.setInstanceFollowRedirects(false);
            conexion.setRequestProperty("Accept", "application/zip");
            conexion.connect();
            if (!"https".equalsIgnoreCase(conexion.getURL().getProtocol())
                    || !"alphacephei.com".equalsIgnoreCase(conexion.getURL().getHost())) {
                throw new IOException("El origen de la descarga no es el previsto.");
            }
            int codigo = conexion.getResponseCode();
            if (codigo != HttpURLConnection.HTTP_OK) throw new IOException("No se pudo obtener el modelo.");
            long total = conexion.getContentLengthLong();
            if (total <= 0 || total > MAX_ARCHIVO || total != TAMANO_DESCARGA) {
                throw new IOException("El tamaño publicado del modelo no coincide.");
            }
            MessageDigest sha = sha256();
            long recibido = 0;
            try (InputStream entrada = new BufferedInputStream(conexion.getInputStream());
                 BufferedOutputStream salida = new BufferedOutputStream(new FileOutputStream(destino))) {
                byte[] bloque = new byte[32 * 1024];
                for (int n; (n = entrada.read(bloque)) != -1;) {
                    recibido += n;
                    if (recibido > MAX_ARCHIVO) throw new IOException("La descarga supera el límite esperado.");
                    salida.write(bloque, 0, n);
                    sha.update(bloque, 0, n);
                    if (progreso != null) progreso.actualizar(recibido, total);
                }
            }
            if (recibido != total || !hex(sha.digest()).equals(SHA256)) {
                throw new IOException("La verificación de integridad del modelo falló.");
            }
        } finally {
            if (conexion != null) conexion.disconnect();
        }
    }

    private static void extraer(File archivo, Path destino, Path carpetaEsperada) throws IOException {
        long totalExtraido = 0;
        int entradas = 0;
        try (ZipInputStream zip = new ZipInputStream(new BufferedInputStream(Files.newInputStream(archivo.toPath())))) {
            byte[] bloque = new byte[32 * 1024];
            for (ZipEntry entrada; (entrada = zip.getNextEntry()) != null;) {
                if (++entradas > MAX_ENTRADAS) throw new IOException("El modelo contiene demasiados archivos.");
                String nombre = entrada.getName();
                if (nombre == null || nombre.isEmpty() || nombre.startsWith("/") || nombre.contains("\\"))
                    throw new IOException("La ruta de un archivo del modelo no es válida.");
                Path salida = destino.resolve(nombre).normalize();
                if (!salida.startsWith(carpetaEsperada) || salida.equals(carpetaEsperada.getParent()))
                    throw new IOException("La ruta de un archivo del modelo no es válida.");
                if (entrada.isDirectory()) {
                    Files.createDirectories(salida);
                } else {
                    Files.createDirectories(salida.getParent());
                    try (BufferedOutputStream archivoSalida = new BufferedOutputStream(Files.newOutputStream(salida))) {
                        for (int n; (n = zip.read(bloque)) != -1;) {
                            totalExtraido += n;
                            if (totalExtraido > MAX_EXTRAIDO) throw new IOException("El modelo extraído supera el límite esperado.");
                            archivoSalida.write(bloque, 0, n);
                        }
                    }
                }
                zip.closeEntry();
            }
        }
    }

    private static MessageDigest sha256() throws IOException {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (java.security.NoSuchAlgorithmException imposible) {
            throw new IOException("No está disponible la verificación de integridad.", imposible);
        }
    }

    private static String hex(byte[] datos) {
        StringBuilder valor = new StringBuilder(datos.length * 2);
        for (byte b : datos) valor.append(String.format(Locale.ROOT, "%02x", b & 0xff));
        return valor.toString();
    }

    private static void borrar(Path ruta) throws IOException {
        if (!Files.exists(ruta)) return;
        try (java.util.stream.Stream<Path> rutas = Files.walk(ruta)) {
            for (Path actual : (Iterable<Path>) rutas.sorted(java.util.Comparator.reverseOrder())::iterator)
                Files.deleteIfExists(actual);
        }
    }
}
