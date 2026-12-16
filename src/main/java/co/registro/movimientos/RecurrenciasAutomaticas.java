package co.registro.movimientos;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import android.util.Log;
import java.time.LocalDate;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class RecurrenciasAutomaticas extends JobService {
    private static final int TRABAJO = 823;
    private static final ExecutorService HILO = Executors.newSingleThreadExecutor();
    private static final AtomicBoolean EN_COLA = new AtomicBoolean();
    private JobParameters activo;
    private Future<?> tarea;

    static void revisar(Context contexto) {
        Context app = contexto.getApplicationContext();
        if (!app.getPackageName().endsWith(".prueba") || !EN_COLA.compareAndSet(false, true)) return;
        HILO.execute(() -> {
            EN_COLA.set(false);
            evaluar(app);
            programar(app);
        });
    }

    private static boolean evaluar(Context contexto) {
        try {
            Registro.procesarRecurrencias(contexto, LocalDate.now(Registro.BOGOTA));
            return true;
        } catch (RuntimeException error) {
            Log.w("MiDinero", "No se pudieron generar los movimientos recurrentes", error);
            return false;
        }
    }

    private static void programar(Context contexto) {
        JobScheduler planificador = contexto.getSystemService(JobScheduler.class);
        if (planificador == null) return;
        try {
            boolean hayReglas = Registro.recurrencias(contexto).stream().anyMatch(r -> r.activa && !r.terminada());
            if (!hayReglas) {
                planificador.cancel(TRABAJO);
            } else if (planificador.getPendingJob(TRABAJO) == null) {
                JobInfo trabajo = new JobInfo.Builder(TRABAJO,
                    new ComponentName(contexto, RecurrenciasAutomaticas.class))
                    .setPeriodic(TimeUnit.HOURS.toMillis(12)).setPersisted(true).build();
                planificador.schedule(trabajo);
            }
        } catch (RuntimeException error) {
            Log.w("MiDinero", "No se pudo programar la revisión de recurrencias", error);
        }
    }

    @Override public boolean onStartJob(JobParameters parametros) {
        activo = parametros;
        tarea = HILO.submit(() -> {
            boolean bien = evaluar(this);
            new Handler(getMainLooper()).post(() -> {
                if (activo != parametros) return;
                activo = null;
                tarea = null;
                jobFinished(parametros, !bien);
            });
        });
        return true;
    }

    @Override public boolean onStopJob(JobParameters parametros) {
        if (activo != parametros) return false;
        activo = null;
        if (tarea != null) tarea.cancel(true);
        tarea = null;
        return true;
    }
}
