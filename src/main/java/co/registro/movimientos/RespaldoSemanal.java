package co.registro.movimientos;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.util.Log;
import java.io.IOException;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public final class RespaldoSemanal extends JobService {
    private static final int SEMANAL = 821;
    private static final int AHORA = 822;
    private static final long INTERVALO = TimeUnit.DAYS.toMillis(7);

    static SharedPreferences datos(Context contexto) {
        return contexto.getSharedPreferences("respaldo_semanal", Context.MODE_PRIVATE);
    }

    static boolean programar(Context contexto, boolean ahora) {
        JobScheduler gestor = contexto.getSystemService(JobScheduler.class);
        if (contexto.getPackageName().endsWith(".prueba")) {
            gestor.cancel(SEMANAL);
            gestor.cancel(AHORA);
            return false;
        }
        if (!datos(contexto).contains("carpeta")) return false;
        ComponentName servicio = new ComponentName(contexto, RespaldoSemanal.class);
        JobInfo existente = gestor.getPendingJob(SEMANAL);
        if (existente == null && gestor.schedule(new JobInfo.Builder(SEMANAL, servicio)
                .setPersisted(true).setPeriodic(INTERVALO).build()) != JobScheduler.RESULT_SUCCESS) {
            return false;
        }
        return !ahora || gestor.getPendingJob(AHORA) != null
            || gestor.schedule(new JobInfo.Builder(AHORA, servicio)
                .setMinimumLatency(0).setOverrideDeadline(TimeUnit.MINUTES.toMillis(1)).build())
                == JobScheduler.RESULT_SUCCESS;
    }

    static void desactivar(Context contexto) {
        datos(contexto).edit().remove("carpeta").apply();
        JobScheduler gestor = contexto.getSystemService(JobScheduler.class);
        gestor.cancel(SEMANAL);
        gestor.cancel(AHORA);
    }

    @Override public boolean onStartJob(JobParameters parametros) {
        if (getPackageName().endsWith(".prueba")) return false;
        // Un servicio puede recibir los trabajos semanal e inmediato superpuestos.
        new Thread(() -> {
            try {
                ejecutar(parametros.getJobId() == AHORA);
                finalizar(parametros, false);
            } catch (IOException | RuntimeException error) {
                Log.w("MiDinero", "No se pudo guardar el respaldo semanal", error);
                datos(this).edit().putBoolean("error", true).apply();
                finalizar(parametros, false);
            }
        }, "MiDinero-respaldo").start();
        return true;
    }

    private void finalizar(JobParameters parametros, boolean reintentar) {
        new android.os.Handler(getMainLooper()).post(() -> {
            synchronized (detenidos) {
                if (!detenidos.remove(parametros)) jobFinished(parametros, reintentar);
            }
        });
    }

    private final java.util.Set<JobParameters> detenidos = new java.util.HashSet<>();

    @Override public boolean onStopJob(JobParameters parametros) {
        synchronized (detenidos) {
            detenidos.add(parametros);
        }
        // El documento incompleto se limpia si falla. El siguiente ciclo puede reintentar.
        return false;
    }

    private synchronized void ejecutar(boolean ahora) throws IOException {
        SharedPreferences estado = datos(this);
        String ruta = estado.getString("carpeta", "");
        if (ruta.isEmpty()) return;
        long momento = System.currentTimeMillis();
        long anterior = estado.getLong("ultimo", 0);
        if (!ahora && anterior > 0 && momento >= anterior && momento - anterior < TimeUnit.HOURS.toMillis(24)) return;

        estado.edit().putLong("ultimo_intento", momento).apply();
        Uri arbol = Uri.parse(ruta);
        Uri carpeta = DocumentsContract.buildDocumentUriUsingTree(arbol, DocumentsContract.getTreeDocumentId(arbol));
        String identificador = UUID.randomUUID().toString().substring(0, 8);
        String fecha = DateTimeFormatter.ofPattern("uuuu-MM-dd_HHmmss")
            .withZone(Registro.BOGOTA).format(Instant.ofEpochMilli(momento));
        Uri temporal = DocumentsContract.createDocument(getContentResolver(), carpeta,
            "application/octet-stream", "MiDinero-" + fecha + "-" + identificador + ".incompleto");
        if (temporal == null) throw new IOException("La carpeta no permite crear archivos");
        boolean completo = false;
        try {
            Respaldo.exportarSqlite(this, temporal);
            if (!ruta.equals(estado.getString("carpeta", ""))) return;
            Uri definitivo = DocumentsContract.renameDocument(getContentResolver(), temporal,
                "MiDinero-" + fecha + "-" + identificador + ".sqlite");
            if (definitivo == null) throw new IOException("La carpeta no permite finalizar la copia");
            completo = true;
            if (ruta.equals(estado.getString("carpeta", ""))) {
                estado.edit().putLong("ultimo", momento).putBoolean("error", false).apply();
            }
        } finally {
            if (!completo) {
                try {
                    DocumentsContract.deleteDocument(getContentResolver(), temporal);
                } catch (IOException | RuntimeException error) {
                    Log.w("MiDinero", "Quedó un archivo incompleto", error);
                }
            }
        }
    }
}
