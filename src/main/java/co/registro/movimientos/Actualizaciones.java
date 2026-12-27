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
import java.time.LocalDate;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONObject;

final class Actualizaciones {
    private static final String ESTABLE = "co.registro.movimientos";

    private static final String CONEXION = "modo_conexion";
    private static ConsultaReview consultaEnCurso;
    private static long revisionConexion;

    private Actualizaciones() {}

    static boolean decidida(Context contexto) {
        return datos(contexto).contains(CONEXION);
    }

    static boolean conectada(Context contexto) {
        return datos(contexto).getBoolean(CONEXION, false);
    }

    static synchronized void elegirConexion(Context contexto, boolean activar) {
        SharedPreferences opciones = datos(contexto);
        if (activar != conectada(contexto)) revisionConexion++;
        SharedPreferences.Editor cambio = opciones.edit().putBoolean(CONEXION, activar);
        if (activar && !conectada(contexto)) cambio.remove("ultima_apertura").remove("ultima_uvt");
        cambio.apply();
        if (!activar && consultaEnCurso != null) {
            consultaEnCurso.cancelar();
            consultaEnCurso = null;
        }
    }

    static boolean redDisponible(Context contexto) {
        if (contexto.checkSelfPermission(android.Manifest.permission.INTERNET) != PackageManager.PERMISSION_GRANTED)
            return false;
        ConnectivityManager red = contexto.getSystemService(ConnectivityManager.class);
        Network activa = red == null ? null : red.getActiveNetwork();
        NetworkCapabilities capacidades = activa == null ? null : red.getNetworkCapabilities(activa);
        return capacidades != null && capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    static final class ConsultaReview {
        private HttpsURLConnection conexion;
        private boolean cancelada;

        synchronized void iniciar(HttpsURLConnection nueva) throws IOException {
            if (cancelada) throw new IOException("Consulta cancelada.");
            conexion = nueva;
        }

        synchronized void terminar(HttpsURLConnection anterior) {
            if (conexion == anterior) conexion = null;
        }

        void cancelar() {
            HttpsURLConnection anterior;
            synchronized (this) {
                cancelada = true;
                anterior = conexion;
                conexion = null;
            }
            if (anterior != null) new Thread(anterior::disconnect, "MiDinero-cancelar-consulta").start();
        }
    }

    static final class ResultadoReview {
        Version version;
        boolean errorVersion;
        boolean errorUvt;
        long revision;
        UvtDian.Valor uvt;
        boolean cambioUvt;
        boolean errorDatos;
        java.util.List<String> datosActualizados = new java.util.ArrayList<>();
    }

    static synchronized boolean vigente(Context contexto, ResultadoReview resultado) {
        return conectada(contexto) && resultado.revision == revisionConexion;
    }

    static synchronized boolean comprobarReview(Context contexto, boolean manual, Consumer<ResultadoReview> informar) {
        Context app = contexto.getApplicationContext();
        boolean independiente = CanalApp.esPruebas(app);
        if (!permitirConsultaReview(CanalApp.esReview(app), independiente, conectada(app), manual)
                || consultaEnCurso != null || !redDisponible(app)) return false;
        SharedPreferences opciones = datos(app);
        long ahora = System.currentTimeMillis();
        long ultimaUvt = opciones.getLong("ultima_uvt", 0);
        boolean consultarVersion = permitirCanalVersion(independiente, conectada(app))
            && (manual || venceConsulta(ahora, opciones.getLong("ultima_apertura", 0)));
        boolean consultarUvt = manual || ultimaUvt <= 0 || ahora < ultimaUvt || ahora - ultimaUvt >= TimeUnit.DAYS.toMillis(1);
        boolean consultarIndicadores = manual || venceDatos(ahora, opciones.getLong("ultima_indicadores", 0));
        if (!consultarVersion && !consultarUvt && !consultarIndicadores) return false;
        SharedPreferences.Editor intento = opciones.edit();
        if (consultarVersion) intento.putLong("ultima_apertura", ahora);
        if (consultarUvt) intento.putLong("ultima_uvt", ahora);
        if (consultarIndicadores) intento.putLong("ultima_indicadores", ahora);
        intento.apply();
        ConsultaReview consulta = new ConsultaReview();
        consultaEnCurso = consulta;
        String canal = canal(app);
        String fuente = fuente(app);
        long revision = revisionConexion;
        new Thread(() -> {
            ResultadoReview resultado = new ResultadoReview();
            resultado.revision = revision;
            try {
                if (consultarVersion) {
                    try {
                        resultado.version = consultar(app, fuente, canal, consulta);
                    } catch (Exception error) {
                        resultado.errorVersion = true;
                    }
                }
                if (consultarUvt) {
                    try {
                        resultado.uvt = UvtDian.consultar(consulta);
                    } catch (Exception error) {
                        resultado.errorUvt = true;
                    }
                }
                if (consultarIndicadores && !consulta.cancelada) {
                    LocalDate hoy = LocalDate.now(Registro.BOGOTA);
                    for (String id : new String[]{DatosPublicos.TRM, DatosPublicos.IPC, DatosPublicos.SFC}) {
                        try {
                            DatosPublicos.Dato dato = DatosPublicos.consultar(id, consulta, hoy);
                            if (dato != null) {
                                synchronized (Actualizaciones.class) {
                                    if (consultaEnCurso != consulta || !conectada(app)) return;
                                    DatosPublicos.guardar(app, dato);
                                }
                                resultado.datosActualizados.add(id);
                            }
                        } catch (Exception error) {
                            resultado.errorDatos = true;
                        }
                    }
                }
                synchronized (Actualizaciones.class) {
                    if (consultaEnCurso != consulta || !conectada(app)) return;
                    if (resultado.version != null && (!canal.equals(canal(app)) || !fuente.equals(fuente(app))
                            || opciones.getLong("saltar_" + canal, 0) == resultado.version.codigo)) resultado.version = null;
                    if (resultado.uvt != null) {
                        try {
                            resultado.cambioUvt = UvtDian.guardar(app, resultado.uvt, LocalDate.now(Registro.BOGOTA));
                        } catch (RuntimeException error) {
                            resultado.errorUvt = true;
                        }
                    }
                }
            } finally {
                synchronized (Actualizaciones.class) {
                    if (consultaEnCurso == consulta) consultaEnCurso = null;
                }
            }
            informar.accept(resultado);
        }, "MiDinero-consultas-conexion").start();
        return true;
    }

    static boolean permitirConsultaReview(boolean review, boolean independiente, boolean conectada, boolean manual) {
        return review && conectada && (!independiente || manual);
    }

    static boolean permitirCanalVersion(boolean independiente, boolean conectada) {
        return conectada && !independiente;
    }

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
        if (!ESTABLE.equals(app.getPackageName()) || !redDisponible(app)) return;
        SharedPreferences opciones = datos(app);
        if (!opciones.getBoolean("consultar_auto", false)) return;
        String origen = fuente(app);
        String canal = canal(app);
        if (origen.isEmpty()) return;
        long ahora = System.currentTimeMillis();
        if (!venceConsulta(ahora, opciones.getLong("ultima_apertura", 0L))) return;
        opciones.edit().putLong("ultima_apertura", ahora).apply();
        new Thread(() -> {
            try {
                Version version = consultar(app, origen, canal, null);
                if (version != null && opciones.getBoolean("consultar_auto", false) && origen.equals(fuente(app))
                        && canal.equals(canal(app)) && opciones.getLong("saltar_" + canal, 0) != version.codigo) {
                    disponible.accept(version);
                }
            } catch (Exception ignorado) {
                // Una falla de conexión o de la fuente no interrumpe el inicio ni el uso local.
            }
        }, "MiDinero-actualizacion-al-abrir").start();
    }

    static boolean venceDatos(long ahora, long anterior) {
        return anterior <= 0L || ahora < anterior || ahora - anterior >= TimeUnit.DAYS.toMillis(1);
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

    private static Version consultar(Context contexto, String fuente, String canal, ConsultaReview consulta) throws Exception {
        String paquete = "estable".equals(canal) ? ESTABLE : contexto.getPackageName();
        long instalada = 0L;
        try {
            instalada = contexto.getPackageManager().getPackageInfo(paquete, 0).getLongVersionCode();
        } catch (PackageManager.NameNotFoundException ignorado) {
            // Estable puede ofrecerse como instalación independiente desde Review.
        }
        String json = leerHttps(fuente, "application/json", 65536, consulta, null);
        return leer(json, canal, paquete, instalada);
    }

    static String leerHttps(String fuente, String tipo, int limite, ConsultaReview consulta,
            Predicate<String> completo) throws IOException {
        HttpsURLConnection conexion = (HttpsURLConnection) https(fuente).toURL().openConnection();
        conexion.setConnectTimeout(10000);
        conexion.setReadTimeout(10000);
        conexion.setInstanceFollowRedirects(false);
        conexion.setRequestProperty("Accept", tipo);
        try {
            if (consulta != null) consulta.iniciar(conexion);
            if (conexion.getResponseCode() != 200) throw new IOException("Fuente HTTPS no disponible.");
            try (InputStream entrada = conexion.getInputStream();
                 ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192];
                int revisarEn = 16384;
                for (int n; (n = entrada.read(buffer)) != -1;) {
                    if (bytes.size() + n > limite) throw new IOException("Fuente HTTPS demasiado extensa.");
                    bytes.write(buffer, 0, n);
                    if (completo != null && bytes.size() >= revisarEn) {
                        String parcial = new String(bytes.toByteArray(), StandardCharsets.UTF_8);
                        if (completo.test(parcial)) return parcial;
                        revisarEn = bytes.size() + 16384;
                    }
                }
                return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally {
            if (consulta != null) consulta.terminar(conexion);
            conexion.disconnect();
        }
    }

    static byte[] leerHttpsBinario(String fuente, int limite, ConsultaReview consulta) throws IOException {
        HttpsURLConnection conexion = (HttpsURLConnection) https(fuente).toURL().openConnection();
        conexion.setConnectTimeout(15000);
        conexion.setReadTimeout(20000);
        conexion.setInstanceFollowRedirects(false);
        conexion.setRequestProperty("Accept", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        try {
            if (consulta != null) consulta.iniciar(conexion);
            if (conexion.getResponseCode() != 200) throw new IOException("Fuente HTTPS no disponible.");
            try (InputStream entrada = conexion.getInputStream();
                 ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
                byte[] bloque = new byte[8192];
                for (int n; (n = entrada.read(bloque)) != -1;) {
                    if (salida.size() + n > limite) throw new IOException("Archivo público demasiado grande.");
                    salida.write(bloque, 0, n);
                }
                return salida.toByteArray();
            }
        } finally {
            if (consulta != null) consulta.terminar(conexion);
            conexion.disconnect();
        }
    }

    static Intent abrir(Version version) {
        return new Intent(Intent.ACTION_VIEW, Uri.parse(version.pagina.toString()));
    }
}
