package co.registro.movimientos;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/** Control reutilizable de descarga explícita para el asistente inicial y Ajustes de Review. */
final class DescargaVozReview {
    private DescargaVozReview() { }

    static View crear(Activity actividad, EstiloCristal estilo, Runnable alCompletar) {
        LinearLayout panel = new LinearLayout(actividad);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(actividad, 14), dp(actividad, 8), dp(actividad, 14), dp(actividad, 10));
        panel.setBackground(estilo.tarjetaLectura());

        TextView estado = new TextView(actividad);
        estado.setTextSize(14);
        estado.setTextColor(estilo.tinta);
        panel.addView(estado);

        ProgressBar progreso = new ProgressBar(actividad, null, android.R.attr.progressBarStyleHorizontal);
        progreso.setMax(100);
        progreso.setVisibility(View.GONE);
        LinearLayout.LayoutParams progresoParams = new LinearLayout.LayoutParams(-1, dp(actividad, 8));
        progresoParams.topMargin = dp(actividad, 8);
        progresoParams.bottomMargin = dp(actividad, 4);
        panel.addView(progreso, progresoParams);

        Button boton = new Button(actividad);
        boton.setText("Descargar modelo de español (~39 MB)");
        boton.setTextColor(estilo.sobrePrimario);
        boton.setBackground(estilo.boton(18, true));
        LinearLayout.LayoutParams botonParams = new LinearLayout.LayoutParams(-1, -2);
        botonParams.topMargin = dp(actividad, 6);
        panel.addView(boton, botonParams);

        boolean[] descargando = {false};
        Runnable listo = () -> {
            estado.setText("Modelo de español descargado y guardado en este teléfono. El dictado funciona localmente.");
            progreso.setVisibility(View.GONE);
            boton.setText("Modelo listo");
            boton.setEnabled(false);
        };
        if (ModeloVozLocal.disponible(actividad)) {
            listo.run();
            return panel;
        }
        estado.setText("Una descarga única por HTTPS prepara el dictado offline. El audio y tus movimientos no se envían.");
        Runnable iniciarDescarga = () -> {
            if (descargando[0]) return;
            descargando[0] = true;
            boton.setEnabled(false);
            boton.setText("Descargando…");
            progreso.setVisibility(View.VISIBLE);
            progreso.setIndeterminate(true);
            estado.setText("Conectando para descargar el modelo de español…");
            Handler principal = new Handler(Looper.getMainLooper());
            new Thread(() -> {
                IOExceptionHolder fallo = new IOExceptionHolder();
                try {
                    ModeloVozLocal.descargar(actividad.getApplicationContext(), (recibido, total) ->
                        principal.post(() -> {
                            if (total <= 0) progreso.setIndeterminate(true);
                            else {
                                progreso.setIndeterminate(false);
                                progreso.setProgress((int) Math.min(100, recibido * 100 / total));
                                estado.setText("Descargando modelo offline · " + (recibido / (1024 * 1024))
                                    + " de " + (total / (1024 * 1024)) + " MB");
                            }
                        }));
                } catch (Exception error) {
                    fallo.error = true;
                }
                principal.post(() -> {
                    descargando[0] = false;
                    if (!actividad.isFinishing() && ModeloVozLocal.disponible(actividad)) {
                        listo.run();
                        if (alCompletar != null) alCompletar.run();
                    }
                    else {
                        progreso.setVisibility(View.GONE);
                        boton.setEnabled(true);
                        boton.setText("Reintentar descarga");
                        estado.setText(fallo.error
                            ? "No se pudo verificar o descargar el modelo. Revisa la conexión e inténtalo de nuevo."
                            : "El modelo quedó descargado en este teléfono.");
                    }
                });
            }, "MiDinero-modelo-voz").start();
        };
        boton.setOnClickListener(v -> {
            if (descargando[0]) return;
            new android.app.AlertDialog.Builder(actividad)
                .setTitle("¿Autorizar una descarga del modelo?")
                .setMessage("Se conectará solo a alphacephei.com para recibir el modelo de español (~39 MB). "
                    + "El servidor puede ver tu IP. No se envían audio ni movimientos. Esta descarga puntual no cambia el modo de conexión.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Autorizar esta descarga", (d, w) -> iniciarDescarga.run()).show();
        });
        return panel;
    }

    private static int dp(Activity actividad, int valor) {
        return Math.round(valor * actividad.getResources().getDisplayMetrics().density);
    }

    private static final class IOExceptionHolder {
        boolean error;
    }
}
