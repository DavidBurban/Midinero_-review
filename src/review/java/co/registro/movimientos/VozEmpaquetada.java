package co.registro.movimientos;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.function.BooleanSupplier;
import org.json.JSONObject;
import org.vosk.Model;
import org.vosk.Recognizer;

final class VozEmpaquetada {
    private static final int FRECUENCIA = 16_000;

    private VozEmpaquetada() {}

    static String escuchar(Context contexto, BooleanSupplier detener, Runnable listo) throws Exception {
        File modelo = preparar(contexto);
        if (detener.getAsBoolean()) return "";
        int minimo = AudioRecord.getMinBufferSize(FRECUENCIA, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (minimo <= 0) throw new IOException("El micrófono no admite el formato.");
        try (Model voz = new Model(modelo.getAbsolutePath());
             Recognizer texto = new Recognizer(voz, FRECUENCIA)) {
            if (contexto.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
                throw new IOException("El permiso de micrófono no está disponible.");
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

    // Recibe audio lineal PCM mono de 16 kHz, sin encabezado, usando el modelo local descargado.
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
        File modelo = ModeloVozLocal.directorio(app);
        if (ModeloVozLocal.disponible(app)) return modelo;
        throw new IOException("Descarga el modelo de español para usar el dictado offline.");
    }
}
