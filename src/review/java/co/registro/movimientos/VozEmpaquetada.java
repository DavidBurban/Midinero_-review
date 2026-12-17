package co.registro.movimientos;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.BooleanSupplier;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.json.JSONObject;
import org.vosk.Model;
import org.vosk.Recognizer;

final class VozEmpaquetada {
    private static final String MODELO = "vosk-model-small-es-0.42";
    private static final int FRECUENCIA = 16_000;

    private VozEmpaquetada() {}

    static String escuchar(Context contexto, BooleanSupplier detener, Runnable listo) throws Exception {
        File modelo = preparar(contexto);
        if (detener.getAsBoolean()) return "";
        int minimo = AudioRecord.getMinBufferSize(FRECUENCIA, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (minimo <= 0) throw new IOException("El micrófono no admite el formato.");
        try (Model voz = new Model(modelo.getAbsolutePath());
             Recognizer texto = new Recognizer(voz, FRECUENCIA)) {
            AudioRecord audio = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, FRECUENCIA,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(minimo, 6400));
            try {
                if (audio.getState() != AudioRecord.STATE_INITIALIZED) throw new IOException("No se pudo abrir el micrófono.");
                if (detener.getAsBoolean()) return "";
                audio.startRecording();
                listo.run();
                short[] datos = new short[1600];
                for (int tiempo = 0; tiempo < 15 * FRECUENCIA && !detener.getAsBoolean();) {
                    int leidos = audio.read(datos, 0, datos.length);
                    if (leidos <= 0) throw new IOException("No se pudo leer el micrófono.");
                    tiempo += leidos;
                    if (texto.acceptWaveForm(datos, leidos)) {
                        String frase = frase(texto.getResult());
                        if (!frase.isEmpty()) return frase;
                    }
                }
                return detener.getAsBoolean() ? "" : frase(texto.getFinalResult());
            } finally {
                if (audio.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) audio.stop();
                audio.release();
            }
        }
    }

    // Recibe audio lineal PCM mono de 16 kHz, sin encabezado, para verificar el modelo incluido.
    static String transcribir(Context contexto, InputStream audio) throws Exception {
        try (Model modelo = new Model(preparar(contexto).getAbsolutePath());
             Recognizer voz = new Recognizer(modelo, FRECUENCIA)) {
            byte[] datos = new byte[4096];
            for (int n; (n = audio.read(datos)) != -1;) {
                if (voz.acceptWaveForm(datos, n)) {
                    String frase = frase(voz.getResult());
                    if (!frase.isEmpty()) return frase;
                }
            }
            return frase(voz.getFinalResult());
        }
    }

    private static String frase(String json) throws Exception {
        return new JSONObject(json).optString("text").trim();
    }

    private static synchronized File preparar(Context app) throws IOException {
        File carpeta = app.getNoBackupFilesDir();
        File modelo = new File(carpeta, MODELO);
        if (new File(modelo, "am/final.mdl").isFile()) return modelo;
        Path temporal = Files.createTempDirectory(carpeta.toPath(), "voz-");
        try (ZipInputStream entrada = new ZipInputStream(app.getAssets().open("voz/" + MODELO + ".zip"))) {
            for (ZipEntry archivo; (archivo = entrada.getNextEntry()) != null;) {
                Path destino = temporal.resolve(archivo.getName()).normalize();
                if (!destino.startsWith(temporal.resolve(MODELO))) throw new IOException("Modelo inválido.");
                if (archivo.isDirectory()) Files.createDirectories(destino);
                else {
                    Files.createDirectories(destino.getParent());
                    Files.copy(entrada, destino);
                }
            }
            Files.move(temporal.resolve(MODELO), modelo.toPath(), StandardCopyOption.ATOMIC_MOVE);
            return modelo;
        } finally {
            try (java.util.stream.Stream<Path> rutas = Files.walk(temporal)) {
                for (Path ruta : (Iterable<Path>) rutas.sorted(java.util.Comparator.reverseOrder())::iterator)
                    Files.deleteIfExists(ruta);
            }
        }
    }
}
