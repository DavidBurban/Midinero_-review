package co.registro.movimientos;

import android.app.job.JobScheduler;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONObject;

final class Actualizaciones {
    private static final String ESTABLE = "co.registro.movimientos";

    private Actualizaciones() {}

    static SharedPreferences datos(Context contexto) {
        return contexto.getSharedPreferences("actualizaciones", Context.MODE_PRIVATE);
    }

    static void cancelarTrabajoAnterior(Context contexto) {
        JobScheduler gestor = contexto.getSystemService(JobScheduler.class);
        if (gestor != null) gestor.cancel(901);
    }

    static String canal(Context contexto) {
        return contexto.getPackageName().endsWith(".prueba") && !datos(contexto).getBoolean("solo_estables", false)
            ? "review" : "estable";
    }

    static String fuente(Context contexto) {
        if ("estable".equals(canal(contexto)) && !ESTABLE.equals(contexto.getPackageName()))
            return contexto.getString(R.string.fuente_estable).trim();
        return datos(contexto).getString("fuente", contexto.getString(R.string.fuente_actualizaciones)).trim();
    }

    static synchronized void comprobarAlAbrir(Context contexto, Consumer<Version> disponible) {
        Context app = contexto.getApplicationContext();
        if (app.checkSelfPermission(android.Manifest.permission.INTERNET) != PackageManager.PERMISSION_GRANTED) return;
        SharedPreferences opciones = datos(app);
        if (!opciones.getBoolean("consultar_auto", false)) return;
        String origen = fuente(app);
        String canal = canal(app);
        if (origen.isEmpty()) return;
        ConnectivityManager red = app.getSystemService(ConnectivityManager.class);
        Network activa = red == null ? null : red.getActiveNetwork();
        NetworkCapabilities capacidades = activa == null ? null : red.getNetworkCapabilities(activa);
        if (capacidades == null || !capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) return;
        long ahora = System.currentTimeMillis();
        if (!venceConsulta(ahora, opciones.getLong("ultima_apertura", 0L))) return;
        opciones.edit().putLong("ultima_apertura", ahora).apply();
        new Thread(() -> {
            try {
                Version version = consultar(app, origen, canal);
                if (version != null && opciones.getBoolean("consultar_auto", false) && origen.equals(fuente(app))
                        && canal.equals(canal(app)) && opciones.getLong("saltar_" + canal, 0) != version.codigo) {
                    disponible.accept(version);
                }
            } catch (Exception ignorado) {
                // Una falla de conexión o de la fuente no interrumpe el inicio ni el uso local.
            }
        }, "MiDinero-actualizacion-al-abrir").start();
    }

    static boolean venceConsulta(long ahora, long anterior) {
        return anterior <= 0L || ahora < anterior || ahora - anterior >= TimeUnit.HOURS.toMillis(6);
    }

    static URI https(String valor) {
        URI uri = URI.create(valor);
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                || uri.getUserInfo() != null || uri.getFragment() != null) {
            throw new IllegalArgumentException("Usa una dirección HTTPS válida.");
        }
        return uri;
    }

    static final class Version {
        final long codigo;
        final String nombre;
        final URI pagina;
        final String canal;
        final String paquete;

        Version(long codigo, String nombre, URI pagina, String canal, String paquete) {
            this.codigo = codigo;
            this.nombre = nombre;
            this.pagina = pagina;
            this.canal = canal;
            this.paquete = paquete;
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
        return new Version(codigo, nombre, https(datos.getString("pagina")), canal, paquete);
    }

    private static Version consultar(Context contexto, String fuente, String canal) throws Exception {
        String paquete = "estable".equals(canal) ? ESTABLE : contexto.getPackageName();
        long instalada = 0L;
        try {
            instalada = contexto.getPackageManager().getPackageInfo(paquete, 0).getLongVersionCode();
        } catch (PackageManager.NameNotFoundException ignorado) {
            // Estable puede ofrecerse como instalación independiente desde Review.
        }
        HttpsURLConnection conexion = (HttpsURLConnection) https(fuente).toURL().openConnection();
        conexion.setConnectTimeout(10000);
        conexion.setReadTimeout(10000);
        conexion.setInstanceFollowRedirects(false);
        conexion.setRequestProperty("Accept", "application/json");
        try {
            if (conexion.getResponseCode() != 200) return null;
            try (InputStream entrada = conexion.getInputStream();
                 ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[4096];
                for (int n; (n = entrada.read(buffer)) != -1;) {
                    if (Thread.currentThread().isInterrupted() || bytes.size() + n > 65536) return null;
                    bytes.write(buffer, 0, n);
                }
                return leer(new String(bytes.toByteArray(), StandardCharsets.UTF_8), canal, paquete, instalada);
            }
        } finally {
            conexion.disconnect();
        }
    }

    static Intent abrir(Version version) {
        return new Intent(Intent.ACTION_VIEW, Uri.parse(version.pagina.toString()));
    }
}
