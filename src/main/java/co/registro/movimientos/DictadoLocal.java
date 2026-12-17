package co.registro.movimientos;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import java.util.ArrayList;

final class DictadoLocal {
    static final String IDIOMA = "es-CO";

    interface Eventos {
        void listo();
        void texto(String frase);
        void error(String mensaje);
        void finalizado();
    }

    private final Handler principal = new Handler(Looper.getMainLooper());
    private volatile Eventos eventos;
    private SpeechRecognizer motor;
    private Runnable limite;

    static boolean disponible(Context contexto) {
        return contexto.getPackageName().endsWith(".prueba");
    }

    boolean activo() {
        return eventos != null;
    }

    void iniciar(Context contexto, Eventos oyente) {
        cancelar();
        eventos = oyente;
        Context app = contexto.getApplicationContext();
        boolean sistema = app.getSharedPreferences("dictado", Context.MODE_PRIVATE).getBoolean("sistema", false);
        if (sistema && Actualizaciones.conectada(app) && Actualizaciones.redDisponible(app)) {
            iniciarSistema(app, oyente);
        } else escucharLocal(app, oyente);
    }

    private void iniciarSistema(Context app, Eventos oyente) {
        try {
            boolean enDispositivo = Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(app);
            if (!enDispositivo && !SpeechRecognizer.isRecognitionAvailable(app)) {
                escucharLocal(app, oyente);
                return;
            }
            SpeechRecognizer sesion = enDispositivo ? SpeechRecognizer.createOnDeviceSpeechRecognizer(app)
                : SpeechRecognizer.createSpeechRecognizer(app);
            motor = sesion;
            sesion.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle parametros) {
                    if (eventos == oyente && motor == sesion) oyente.listo();
                }

                @Override public void onResults(Bundle resultados) {
                    if (eventos != oyente || motor != sesion) return;
                    ArrayList<String> frases = resultados.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (frases == null || frases.isEmpty() || frases.get(0).trim().isEmpty()) escucharLocal(app, oyente);
                    else completar(oyente, frases.get(0));
                }

                @Override public void onError(int error) {
                    if (eventos == oyente && motor == sesion) escucharLocal(app, oyente);
                }

                @Override public void onBeginningOfSpeech() {}
                @Override public void onRmsChanged(float rms) {}
                @Override public void onBufferReceived(byte[] audio) {}
                @Override public void onEndOfSpeech() {}
                @Override public void onPartialResults(Bundle resultados) {}
                @Override public void onEvent(int evento, Bundle datos) {}
            });
            Intent solicitud = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, IDIOMA)
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, enDispositivo);
            limite = () -> {
                if (eventos == oyente && motor == sesion) escucharLocal(app, oyente);
            };
            principal.postDelayed(limite, 15_000);
            sesion.startListening(solicitud);
        } catch (RuntimeException | LinkageError error) {
            escucharLocal(app, oyente);
        }
    }

    private void escucharLocal(Context app, Eventos oyente) {
        if (eventos != oyente) return;
        cerrarSistema();
        if (!ModeloVozLocal.disponible(app)) {
            principal.post(() -> {
                if (eventos != oyente) return;
                oyente.error("Descarga el modelo de español en Ajustes para usar el dictado sin conexión.");
                cancelar();
            });
            return;
        }
        new Thread(() -> {
            String frase = "";
            try {
                frase = VozEmpaquetada.escuchar(app, () -> eventos != oyente, () -> principal.post(() -> {
                    if (eventos == oyente) oyente.listo();
                }));
            } catch (Exception | LinkageError ignorado) {
                // El contenido y los errores del proveedor no se escriben en diagnósticos.
            }
            String reconocida = frase;
            principal.post(() -> completar(oyente, reconocida));
        }, "MiDinero-voz").start();
    }

    private void completar(Eventos oyente, String frase) {
        if (eventos != oyente) return;
        cancelar();
        if (frase.isEmpty()) oyente.error("No pude reconocer la frase. Puedes volver a intentar o escribirla.");
        else oyente.texto(frase);
    }

    private void cerrarSistema() {
        if (limite != null) principal.removeCallbacks(limite);
        limite = null;
        SpeechRecognizer sesion = motor;
        motor = null;
        if (sesion != null) sesion.destroy();
    }

    void cancelar() {
        Eventos activos = eventos;
        eventos = null;
        cerrarSistema();
        if (activos != null) activos.finalizado();
    }
}
