package co.registro.movimientos;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognitionSupport;
import android.speech.RecognitionSupportCallback;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class DictadoLocal {
    static final String IDIOMA = "es-CO";
    private static final long TIEMPO_LIMITE_MS = 20_000L;

    interface Eventos {
        void listo();
        void texto(String frase);
        void error(String mensaje);
        void finalizado();
    }

    private final Handler principal = new Handler(Looper.getMainLooper());
    private SpeechRecognizer motor;
    private Eventos eventos;
    private Runnable limite;

    static boolean disponible(Context contexto) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false;
        try {
            return SpeechRecognizer.isOnDeviceRecognitionAvailable(contexto);
        } catch (RuntimeException ausente) {
            return false;
        }
    }

    boolean activo() {
        return motor != null;
    }

    void iniciar(Context contexto, Eventos oyente) {
        cancelar();
        if (!disponible(contexto)) {
            oyente.finalizado();
            oyente.error("Este dispositivo no tiene dictado sin conexión. Puedes escribir el movimiento.");
            return;
        }
        try {
            SpeechRecognizer sesion = SpeechRecognizer.createOnDeviceSpeechRecognizer(contexto);
            motor = sesion;
            eventos = oyente;
            limite = () -> fallar(sesion, "El dictado tardó demasiado. Puedes volver a intentarlo o escribir.");
            principal.postDelayed(limite, TIEMPO_LIMITE_MS);
            sesion.setRecognitionListener(escuchar(sesion));
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                comprobarIdioma(contexto, sesion);
            } else {
                escuchar(sesion, IDIOMA);
            }
        } catch (RuntimeException fallo) {
            if (activo()) cancelar();
            else oyente.finalizado();
            oyente.error("No se pudo iniciar el dictado sin conexión. Puedes escribir el movimiento.");
        }
    }

    private void comprobarIdioma(Context contexto, SpeechRecognizer sesion) {
        sesion.checkRecognitionSupport(solicitud(IDIOMA), contexto.getMainExecutor(), new RecognitionSupportCallback() {
            @Override public void onSupportResult(RecognitionSupport soportados) {
                if (motor != sesion) return;
                String idioma = elegirIdioma(soportados.getInstalledOnDeviceLanguages());
                if (idioma == null) fallar(sesion, "Instala español para reconocimiento sin conexión en los ajustes de Android.");
                else escuchar(sesion, idioma);
            }

            @Override public void onError(int codigo) {
                fallar(sesion, "El teléfono no pudo comprobar el dictado en español sin conexión. Puedes escribir el movimiento.");
            }
        });
    }

    private void escuchar(SpeechRecognizer sesion, String idioma) {
        try {
            sesion.startListening(solicitud(idioma));
        } catch (RuntimeException fallo) {
            fallar(sesion, "No se pudo abrir el micrófono para dictado sin conexión.");
        }
    }

    private static Intent solicitud(String idioma) {
        return new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, idioma)
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
    }

    static String elegirIdioma(List<String> instalados) {
        String alternativa = null;
        for (String etiqueta : instalados) {
            if (etiqueta == null) continue;
            Locale locale = Locale.forLanguageTag(etiqueta.replace('_', '-'));
            if (!"es".equals(locale.getLanguage())) continue;
            if ("CO".equals(locale.getCountry())) return locale.toLanguageTag();
            if (alternativa == null || "419".equals(locale.getCountry())) alternativa = locale.toLanguageTag();
        }
        return alternativa;
    }

    private RecognitionListener escuchar(SpeechRecognizer sesion) {
        return new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle parametros) {
                if (motor == sesion) eventos.listo();
            }

            @Override public void onResults(Bundle resultados) {
                if (motor != sesion) return;
                ArrayList<String> frases = resultados == null ? null
                    : resultados.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                String frase = frases == null || frases.isEmpty() || frases.get(0) == null ? "" : frases.get(0).trim();
                if (frase.isEmpty()) {
                    fallar(sesion, "No entendí la frase. Puedes dictarla otra vez o escribirla.");
                    return;
                }
                Eventos destino = eventos;
                cancelar();
                destino.texto(frase);
            }

            @Override public void onError(int codigo) {
                switch (codigo) {
                    case SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED:
                    case SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE:
                        fallar(sesion, "Instala español para reconocimiento sin conexión en los ajustes de Android.");
                        break;
                    case SpeechRecognizer.ERROR_NO_MATCH:
                    case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                        fallar(sesion, "No se reconoció una frase. Puedes dictarla otra vez o escribirla.");
                        break;
                    case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                        fallar(sesion, "El micrófono no está disponible. Revisa el permiso en Android o escribe la frase.");
                        break;
                    default:
                        fallar(sesion, "No se pudo completar el dictado sin conexión. Puedes escribir la frase.");
                }
            }

            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rms) {}
            @Override public void onBufferReceived(byte[] audio) {}
            @Override public void onEndOfSpeech() {}
            @Override public void onPartialResults(Bundle resultados) {}
            @Override public void onEvent(int evento, Bundle datos) {}
        };
    }

    private void fallar(SpeechRecognizer sesion, String mensaje) {
        if (motor != sesion) return;
        Eventos destino = eventos;
        cancelar();
        destino.error(mensaje);
    }

    void cancelar() {
        SpeechRecognizer sesion = motor;
        Eventos destino = eventos;
        if (sesion == null) return;
        motor = null;
        eventos = null;
        principal.removeCallbacks(limite);
        limite = null;
        try {
            sesion.destroy();
        } catch (RuntimeException fallo) {
            android.util.Log.w("MiDinero", "No se pudo cerrar el servicio de dictado", fallo);
        } finally {
            destino.finalizado();
        }
    }
}
