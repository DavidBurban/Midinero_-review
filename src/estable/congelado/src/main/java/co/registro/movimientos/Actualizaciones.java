package co.registro.movimientos;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONObject;

public final class Actualizaciones extends JobService {
    private static final int TRABAJO = 901;
    private static final String CANAL = "actualizaciones";
    private final Map<JobParameters, Thread> activos = new HashMap<>();

    static SharedPreferences datos(Context contexto) {
        return contexto.getSharedPreferences("actualizaciones", Context.MODE_PRIVATE);
    }

    static String canal(Context contexto) {
        return contexto.getPackageName().endsWith(".prueba") ? "review" : "estable";
    }

    static URI https(String valor) {
        URI uri = URI.create(valor);
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                || uri.getUserInfo() != null || uri.getFragment() != null) {
            throw new IllegalArgumentException("Usa una dirección HTTPS válida.");
        }
        return uri;
    }

    static boolean programar(Context contexto) {
        JobScheduler gestor = contexto.getSystemService(JobScheduler.class);
        if (datos(contexto).getString("fuente", "").isEmpty()) {
            gestor.cancel(TRABAJO);
            return false;
        }
        if (gestor.getPendingJob(TRABAJO) != null) return true;
        JobInfo job = new JobInfo.Builder(TRABAJO, new ComponentName(contexto, Actualizaciones.class))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true)
            .setPeriodic(TimeUnit.DAYS.toMillis(1)).build();
        return gestor.schedule(job) == JobScheduler.RESULT_SUCCESS;
    }

    static final class Version {
        final long codigo;
        final String nombre;
        final URI pagina;

        Version(long codigo, String nombre, URI pagina) {
            this.codigo = codigo;
            this.nombre = nombre;
            this.pagina = pagina;
        }
    }

    static Version leer(String json, String canal, String paquete, long instalada) throws Exception {
        JSONObject datos = new JSONObject(json);
        if (datos.getInt("formato") != 1 || !canal.equals(datos.getString("canal"))
                || !paquete.equals(datos.getString("paquete"))) {
            throw new IOException("La fuente corresponde a otra edición.");
        }
        long codigo = datos.getLong("codigo");
        if (codigo <= 0 || codigo > Integer.MAX_VALUE) throw new IOException("Código de versión incorrecto.");
        if (codigo <= instalada) return null;
        String nombre = datos.getString("version").trim();
        if (nombre.isEmpty() || nombre.length() > 40) throw new IOException("Versión no válida.");
        return new Version(codigo, nombre, https(datos.getString("pagina")));
    }

    static Version consultar(Context contexto, String fuente) throws Exception {
        HttpsURLConnection conexion = (HttpsURLConnection) https(fuente).toURL().openConnection();
        conexion.setConnectTimeout(10000);
        conexion.setReadTimeout(10000);
        conexion.setInstanceFollowRedirects(false);
        conexion.setRequestProperty("Accept", "application/json");
        try {
            if (conexion.getResponseCode() != 200) throw new IOException("La fuente no está disponible.");
            try (InputStream entrada = conexion.getInputStream();
                 ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[4096];
                for (int n; (n = entrada.read(buffer)) != -1;) {
                    if (Thread.currentThread().isInterrupted() || bytes.size() + n > 65536) {
                        throw new IOException("La consulta no se pudo completar.");
                    }
                    bytes.write(buffer, 0, n);
                }
                long instalada = contexto.getPackageManager().getPackageInfo(contexto.getPackageName(), 0)
                    .getLongVersionCode();
                return leer(new String(bytes.toByteArray(), StandardCharsets.UTF_8),
                    canal(contexto), contexto.getPackageName(), instalada);
            }
        } finally {
            conexion.disconnect();
        }
    }

    static Intent abrir(Version version) {
        return new Intent(Intent.ACTION_VIEW, Uri.parse(version.pagina.toString()));
    }

    @Override public boolean onStartJob(JobParameters parametros) {
        SharedPreferences opciones = datos(this);
        String fuente = opciones.getString("fuente", "");
        if (fuente.isEmpty()) return false;
        Thread hilo = new Thread(() -> {
            try {
                Version version = consultar(this, fuente);
                if (version != null && !Thread.currentThread().isInterrupted()
                        && fuente.equals(opciones.getString("fuente", ""))
                        && version.codigo > opciones.getLong("avisada", 0)) {
                    if (publicar(version)) opciones.edit().putLong("avisada", version.codigo).apply();
                }
            } catch (Exception error) {
                android.util.Log.w("MiDinero", "No se pudo consultar la nueva versión", error);
            } finally {
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (activos.remove(parametros) != null) jobFinished(parametros, false);
                });
            }
        }, "MiDinero-actualizaciones");
        activos.put(parametros, hilo);
        hilo.start();
        return true;
    }

    @Override public boolean onStopJob(JobParameters parametros) {
        Thread hilo = activos.remove(parametros);
        if (hilo != null) hilo.interrupt();
        return false;
    }

    private boolean publicar(Version version) {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        NotificationManager gestor = getSystemService(NotificationManager.class);
        if (!gestor.areNotificationsEnabled()) return false;
        gestor.createNotificationChannel(new NotificationChannel(
            CANAL, "Actualizaciones", NotificationManager.IMPORTANCE_DEFAULT));
        if (gestor.getNotificationChannel(CANAL).getImportance() == NotificationManager.IMPORTANCE_NONE) return false;
        PendingIntent enlace = PendingIntent.getActivity(this, (int) version.codigo, abrir(version),
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        gestor.notify(TRABAJO, new Notification.Builder(this, CANAL)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Nueva versión de " + getApplicationInfo().loadLabel(getPackageManager()))
            .setContentText("Versión " + version.nombre + " disponible")
            .setContentIntent(enlace).setAutoCancel(true).build());
        return true;
    }
}
