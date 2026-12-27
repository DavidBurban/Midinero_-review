package co.registro.movimientos;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.NotificationManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import java.util.List;
import co.registro.movimientos.fiscal.NaturalezaCuenta;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONObject;

public final class Inicio extends Activity {
    private static final Locale COLOMBIA = Locale.forLanguageTag("es-CO");
    private EstiloCristal cristal;
    private static final String[] TIPOS = {"Todos", "Ingresos", "Gastos", "Pendientes"};
    private static final int REQ_EXPORTAR_SQLITE = 101;
    private static final int REQ_RESTAURAR_SQLITE = 102;
    private static final int REQ_EXPORTAR_CIFRADO = 112;
    private static final int REQ_RESTAURAR_CIFRADO = 113;
    private static final int REQ_COPIA_ANTES_RESTAURAR = 119;
    private static final int REQ_ENSAYAR_RESPALDO = 151;
    private static final int REQ_INTERCAMBIO_EXPORTAR=152, REQ_INTERCAMBIO_IMPORTAR=153;
    private Respaldo.Vista respaldoPendiente;
    private Uri origenRespaldoPendiente;
    private static final int REQ_EXPORTAR_CSV = 103;
    private static final int REQ_CARPETA_RESPALDO = 104;
    private static final int REQ_EXPORTAR_CSV_CUENTA = 105;
    private static final int REQ_COMPROBANTE_ASISTENTE = 106;
    private static final int REQ_EXPORTAR_PDF = 107;
    private static final int REQ_GUARDAR_QR_APOYO = 108;
    private static final int REQ_IMPORTAR_CSV = 109;
    private static final int REQ_MICROFONO = 110;
    private static final int REQ_LECTURA_AVISOS = 111;
    private static final String NOMBRE_QR_APOYO = "IMG_0553.png";
    private static final String ARCHIVO_QR_APOYO = "donaciones/" + NOMBRE_QR_APOYO;
    private static final int[] COLORES_AZULES = {0xff2563eb, 0xff0284c7, 0xff5865dc, 0xff1680a4, 0xff546fbb};
    private static final int[] COLORES_ROJOS = {0xffae3158, 0xffd35669, 0xff9d5485, 0xffd57c57, 0xff78466e};
    private static final int[] COLORES_GASTO = {0xff98c58b, 0xffe7b28c, 0xffb7ace0, 0xff9cc9d2, 0xffd2bf75};

    private static final String ACCION_RAPIDA = "co.registro.movimientos.REGISTRO_RAPIDO";
    private enum Pagina { INICIO, AJUSTES, APP, MOVIMIENTO, COMPROMISOS, COMPROMISO, REPORTES, PROYECCION_CAJA, HERRAMIENTAS, REGISTRO, CUENTAS, CUENTA, HISTORIAL_CUENTA, ALCANCIAS, ASISTENTE, DIRECTORIO, APOYO, QR_APOYO, ETIQUETAS, RECURRENCIAS, PRESUPUESTOS, COLECCIONES, COLECCION }

    private final ArrayList<String[]> historialAsistente = new ArrayList<>();
    private final DictadoLocal dictado = new DictadoLocal();
    private View controlDictado;
    private EditText entradaPortada;
    private String borradorAsistente = "";
    private Actualizaciones.Version actualizacionPendiente;
    private boolean leyendoComprobante;
    private LinearLayout contenido;
    private ScrollView pantalla;
    private View portada;
    private View lienzoVisible;
    private AlertDialog selectorExperiencia;
    private ConfiguracionReview configuracionReview;
    private Bundle configuracionRestaurada;
    private boolean desbloqueado;
    private android.os.CancellationSignal autenticar;
    private LinearLayout cubiertaPrivacidad;
    private AlertDialog selectorConexion;
    private ListView listaDirectorio;
    private String consultaDirectorio = "";
    private int posicionDirectorio;
    private final java.util.Map<String, Long> cifrasPortada = new java.util.HashMap<>();
    private ScrollView lectura;
    private Borrador registroEnPantalla;
    private EditText montoEnPantalla;
    private Pagina paginaActual = Pagina.INICIO;
    private String idDetalle = "";
    private String volverACuenta = "";
    private String volverAHistorial = "";
    private String llavePaginaHistorial = "";
    private final ArrayList<Bundle> cursoresHistorial = new ArrayList<>();
    private String volverALista = "";
    private String mesPdf = "";
    private String monedaPdf = "";
    private String cuentaCsv = "";
    private String mesCsv = "";
    private int posicionInicio;
    private int posicionAjustes;
    private String filtroBanco = "";
    private String monedaSeleccionada = CatalogoLocal.COP;
    private int filtroTipo;
    private int filtroEdadPendiente;
    private boolean pendientesAntiguosPrimero = true;
    private String reciboMovimientoId;
    private static final int REQ_ADJUNTAR_RECIBO = 143;
    private int filtroContexto;
    private static final java.util.List<String> CONTEXTOS = Arrays.asList("Todas las etiquetas", "Trabajo", "Personal", "Sin etiqueta");
    private YearMonth mesSeleccionado = YearMonth.now(Registro.BOGOTA);
    private PeriodoPresupuesto periodoPresupuesto = PeriodoPresupuesto.MENSUAL;
    private LocalDate fechaPresupuesto;
    private int periodoActividad = 2;
    private LocalDate desdeActividad;
    private LocalDate hastaActividad;
    private String consultaActividad = "";
    private LinearLayout resultadosActividad;
    private Button botonPeriodoActividad;
    private JSONArray datosActividad;
    private final android.os.Handler temporizadorActividad = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable busquedaDiferida = this::representarActividad;
    private final Runnable cambios = this::actualizarMovimientos;

    @Override protected void onCreate(Bundle estado) {
        ExperienciaVisual modo = esReview() ? RotacionTemas.actual(experiencia(), System.currentTimeMillis())
            : ExperienciaVisual.guardada(experiencia().getString("tema", null), experiencia().getBoolean("modo_azul", false));
        if (!esReview() && modo == ExperienciaVisual.MARFIL) modo = ExperienciaVisual.CLASICA;
        setTheme(temaAndroid(modo));
        super.onCreate(estado);
        modoTecladoInicial = getWindow().getAttributes().softInputMode;
        if (esReview()) IconoLanzador.reparar(this);
        cristal = new EstiloCristal(this, modo);
        RespaldoSemanal.programar(this, false);
        Actualizaciones.cancelarTrabajoAnterior(this);
        if (estado != null) {
            configuracionRestaurada = estado.getBundle("configuracionReview");
            borradorAsistente = estado.getString("borradorAsistente", "");
            consultaActividad = estado.getString("consultaActividad", "");
            consultaDirectorio = estado.getString("consultaDirectorio", "");
            posicionDirectorio = estado.getInt("posicionDirectorio");
            periodoPresupuesto = PeriodoPresupuesto.valueOf(estado.getString("periodoPresupuesto", PeriodoPresupuesto.MENSUAL.name()));
            if (estado.containsKey("fechaPresupuesto")) fechaPresupuesto = LocalDate.parse(estado.getString("fechaPresupuesto"));
            periodoActividad = estado.getInt("periodoActividad", 2);
            if (periodoActividad == 4) {
                desdeActividad = LocalDate.parse(estado.getString("desdeActividad"));
                hastaActividad = LocalDate.parse(estado.getString("hastaActividad"));
            }
            filtroBanco = estado.getString("filtroBanco", "");
            volverACuenta = estado.getString("volverACuenta", "");
            volverAHistorial = estado.getString("volverAHistorial", "");
            llavePaginaHistorial = estado.getString("llavePaginaHistorial", "");
            ArrayList<Bundle> cursorGuardado = estado.getParcelableArrayList("cursoresHistorial");
            if (cursorGuardado != null) cursoresHistorial.addAll(cursorGuardado);
            volverALista = estado.getString("volverALista", "");
            cuentaCsv = estado.getString("cuentaCsv", "");
            mesPdf = estado.getString("mesPdf", "");
            monedaPdf = estado.getString("monedaPdf", "");
            mesCsv = estado.getString("mesCsv", "");
            monedaSeleccionada = estado.getString("moneda", CatalogoLocal.COP);
            filtroTipo = estado.getInt("filtroTipo");
            filtroEdadPendiente = estado.getInt("filtroEdadPendiente");
            pendientesAntiguosPrimero = estado.getBoolean("pendientesAntiguosPrimero", true);
            reciboMovimientoId = estado.getString("reciboMovimientoId");
            filtroContexto = Math.max(0, Math.min(3, estado.getInt("filtroContexto", 0)));
            String mesGuardado = estado.getString("mesSeleccionado");
            if (mesGuardado != null) mesSeleccionado = YearMonth.parse(mesGuardado);
        }
        crearPortada();
        presentarLienzo(portada);
        if (estado != null) {
            posicionInicio = estado.getInt("posicionInicio");
            posicionAjustes = estado.getInt("posicionAjustes");
            Pagina guardada = Pagina.valueOf(estado.getString("pagina", Pagina.INICIO.name()));
            if (guardada == Pagina.REGISTRO) {
                Borrador borrador = new Borrador();
                borrador.tipo = estado.getInt("registroTipo");
                borrador.fecha = LocalDate.parse(estado.getString("registroFecha"));
                borrador.seguir = estado.getBoolean("registroSeguir");
                borrador.recuperarRapido = estado.getBoolean("registroRecuperarRapido");
                borrador.origenId = estado.getString("registroOrigen");
                borrador.destinoId = estado.getString("registroDestino");
                borrador.categoriaIdInicial = estado.getString("registroCategoria", "");
                borrador.cuentaFija = estado.getString("cuentaFija");
                borrador.medio = estado.getString("registroMedio", "");
                registroRapido(borrador, estado.getString("registroMonto", ""));
            } else {
                restaurarPagina(guardada, estado.getString("idDetalle", ""));
            }
            if (lectura != null) {
                ScrollView restaurada = lectura;
                restaurada.post(() -> restaurada.scrollTo(0, estado.getInt("posicionLectura")));
            } else {
                pantalla.post(() -> pantalla.scrollTo(0, posicionInicio));
            }
        }
        aplicarPrivacidad();
        registrarAtajos();
        atenderEntrada();
        if (configuracionRestaurada != null && esReview()) {
            getWindow().getDecorView().post(() -> abrirConfiguracionReview(configuracionRestaurada.getBoolean("primera")));
        } else if (estado == null || esReview() && (!Registro.etapaInicio(this).isEmpty() || !Actualizaciones.decidida(this))) {
            selectorAlAbrir(getIntent());
        }
    }

    private int modoTecladoInicial;

    private void crearPortada() {
        pantalla = new ScrollView(this);
        pantalla.setFillViewport(true);
        contenido = new LinearLayout(this);
        contenido.setOrientation(LinearLayout.VERTICAL);
        int margen = margenPortada();
        contenido.setPadding(margen, dp(8), margen, dp(20));
        pantalla.addView(contenido);
        portada = cristal.lienzo(pantalla, navegacionPortada(Pagina.INICIO), esReview());
        if (esReview() && !cristal.moderna) {
            // En Clásico el editor no está fijo: pertenece al contenido desplazable.
            pantalla.addOnLayoutChangeListener((v, l, t, r, b, antesL, antesT, antesR, antesB) -> {
                int alto = b - t;
                if (alto <= 0 || alto >= antesB - antesT || paginaActual != Pagina.INICIO) return;
                EditText editor = entradaPortada;
                if (editor == null || !editor.hasFocus() || !editor.isAttachedToWindow()) return;
                editor.requestRectangleOnScreen(new android.graphics.Rect(
                    0, 0, editor.getWidth(), editor.getHeight()), true);
            });
        }
    }

    private void presentarLienzo(View vista) {
        if (vista != lienzoVisible) dictado.cancelar();
        lienzoVisible = vista;
        if (esReview()) {
            boolean conEditor = paginaActual == Pagina.INICIO || paginaActual == Pagina.ASISTENTE;
            int mascara = android.view.WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST;
            int modo = conEditor ? (modoTecladoInicial & ~mascara)
                | android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE : modoTecladoInicial;
            if (getWindow().getAttributes().softInputMode != modo) getWindow().setSoftInputMode(modo);
        }
        if (requiereDesbloqueo()) {
            cubrirFinanzas();
        } else {
            setContentView(vista);
            vista.requestApplyInsets();
            if (borradoPendiente != null) mostrarAvisoBorrado();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        Registro.observar(cambios);
        cristal.halos(lienzoVisible, true);
        WidgetsFinanzas.actualizar(this);
        RecurrenciasAutomaticas.revisar(this);
        if (esReview()) {
            if (configuracionReview != null && configuracionReview.visible()) configuracionReview.actualizarPermiso();
            else if (paginaActual == Pagina.INICIO || paginaActual == Pagina.AJUSTES) {
                ExperienciaVisual rotada = RotacionTemas.actual(experiencia(), System.currentTimeMillis());
                if (rotada != cristal.experiencia) cambiarExperiencia(rotada);
            }
            revisarConexion(false);
        } else Actualizaciones.comprobarAlAbrir(this, version -> runOnUiThread(() -> {
            actualizacionPendiente = version;
            mostrarActualizacionPendiente();
        }));
        mostrar();
    }

    @Override protected void onStop() {
        borradoPendiente = null;
        quitarAvisoBorrado();
        if (BloqueoLocal.activo(this)) {
            desbloqueado = false;
            for (AlertDialog dialogo : new ArrayList<>(dialogosPrivados)) if (dialogo.isShowing()) dialogo.dismiss();
            cubrirFinanzas();
        }
        super.onStop();
    }

    @Override protected void onPause() {
        conservarEditorRapido();
        dictado.cancelar();
        Registro.dejarDeObservar(cambios);
        cristal.halos(lienzoVisible, false);
        super.onPause();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        atenderEntrada();
        selectorAlAbrir(intent);
    }

    @Override protected void onDestroy() {
        cerrarRespaldoPendiente();
        dictado.cancelar();
        if (autenticar != null) autenticar.cancel();
        temporizadorActividad.removeCallbacks(busquedaDiferida);
        super.onDestroy();
    }

    private void atenderEntrada() {
        if (requiereDesbloqueo()) return;
        Intent intent = getIntent();
        String accion = intent.getAction();
        if (Intent.ACTION_SEND.equals(accion)) {
            try {
                CharSequence compartido = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
                String texto = compartido == null ? "" : compartido.subSequence(0, Math.min(compartido.length(), 12000)).toString();
                String mime = intent.getType();
                if ("text/plain".equals(mime) && !texto.isEmpty()) {
                    procesarEntradaAsistente(texto, false, true);
                } else {
                    Uri archivo = intent.getParcelableExtra(Intent.EXTRA_STREAM);
                    if (archivo == null && intent.getClipData() != null && intent.getClipData().getItemCount() > 0) {
                        archivo = intent.getClipData().getItemAt(0).getUri();
                    }
                    if (archivo != null) opcionesComprobante(archivo, mime, texto);
                    else avisoModal("Comprobante no disponible", "Comparte un aviso, una imagen o un PDF.");
                }
            } catch (RuntimeException error) {
                avisoModal("Comprobante no disponible", "Vuelve a compartir el texto o archivo.");
            } finally {
                intent.setAction(null);
                intent.removeExtra(Intent.EXTRA_TEXT);
                intent.removeExtra(Intent.EXTRA_STREAM);
                intent.setClipData(null);
            }
        } else if (WidgetsFinanzas.ACCION.equals(accion)) {
            String destino = intent.getStringExtra("widget");
            intent.setAction(null);
            intent.removeExtra("widget");
            mesSeleccionado = YearMonth.now(Registro.BOGOTA);
            if (WidgetsFinanzas.REPORTES.equals(destino)) mostrarReportes(mesSeleccionado);
            else {
                volverInicio();
                if (WidgetsFinanzas.PRESUPUESTOS.equals(destino)) {
                    periodoPresupuesto = PeriodoPresupuesto.MENSUAL;
                    fechaPresupuesto = LocalDate.now(Registro.BOGOTA);
                    verPresupuestos();
                }
            }
        } else if (ACCION_RAPIDA.equals(accion)) {
            int tipo = intent.getIntExtra("tipo", 0);
            intent.setAction(null);
            intent.removeExtra("tipo");
            Borrador borrador = new Borrador();
            borrador.tipo = tipo >= 0 && tipo < TIPOS_REGISTRO.length ? tipo : 0;
            pasoMonto(borrador);
        } else {
            abrirMotivo();
        }
    }

    private void registrarAtajos() {
        android.content.pm.ShortcutManager gestor = getSystemService(android.content.pm.ShortcutManager.class);
        if (gestor == null || gestor.getDynamicShortcuts().size() == 3) return;
        ArrayList<android.content.pm.ShortcutInfo> atajos = new ArrayList<>();
        String[] titulos = {"Nuevo gasto", "Nuevo ingreso", "Transferencia"};
        for (int i = 0; i < titulos.length; i++) {
            Intent abrir = new Intent(this, Inicio.class).setAction(ACCION_RAPIDA).putExtra("tipo", i);
            atajos.add(new android.content.pm.ShortcutInfo.Builder(this, TIPOS_REGISTRO[i])
                .setShortLabel(titulos[i]).setIntent(abrir)
                .setIcon(android.graphics.drawable.Icon.createWithResource(this, R.mipmap.ic_launcher)).build());
        }
        try {
            gestor.setDynamicShortcuts(atajos);
        } catch (IllegalStateException error) {
            android.util.Log.w("MiDinero", "Atajos no disponibles para este usuario de Android", error);
        }
    }

    private android.content.SharedPreferences privacidad() {
        return getSharedPreferences("privacidad_visual", MODE_PRIVATE);
    }

    private void aplicarPrivacidad() {
        int bandera = android.view.WindowManager.LayoutParams.FLAG_SECURE;
        if (BloqueoLocal.activo(this) || privacidad().getBoolean("bloquear_capturas", false)) getWindow().addFlags(bandera);
        else getWindow().clearFlags(bandera);
    }

    private final java.util.Set<AlertDialog> dialogosPrivados =
        java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    private final class DialogoPrivado extends AlertDialog.Builder {
        DialogoPrivado() {
            super(Inicio.this);
        }

        @Override public AlertDialog create() {
            AlertDialog dialogo = super.create();
            dialogosPrivados.add(dialogo);
            cristal.dialogo(dialogo.getWindow());
            if (cristal.moderna) dialogo.setOnShowListener(d -> {
                if (dialogo.getWindow() != null) AnimacionesIos.expandir(dialogo.getWindow().getDecorView());
            });
            if ((BloqueoLocal.activo(Inicio.this) || privacidad().getBoolean("bloquear_capturas", false))
                    && dialogo.getWindow() != null) {
                dialogo.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
            }
            return dialogo;
        }
    }

    private boolean requiereDesbloqueo() {
        return BloqueoLocal.activo(this) && !desbloqueado;
    }

    private void cubrirFinanzas() {
        if (cubiertaPrivacidad != null && cubiertaPrivacidad.isAttachedToWindow()) return;
        cubiertaPrivacidad = campos();
        cubiertaPrivacidad.setGravity(Gravity.CENTER);
        cubiertaPrivacidad.setPadding(dp(32), dp(32), dp(32), dp(32));
        cubiertaPrivacidad.setBackgroundColor(cristal.papel);
        texto(cubiertaPrivacidad, "Mi Dinero está bloqueado", 24, cristal.tinta, true);
        accionPagina(cubiertaPrivacidad, "Desbloquear", true, () -> solicitarBloqueo(() -> {
            desbloqueado = true;
            cubiertaPrivacidad = null;
            presentarLienzo(lienzoVisible);
            atenderEntrada();
            selectorAlAbrir(getIntent());
        }));
        setContentView(cubiertaPrivacidad);
    }

    private void solicitarBloqueo(Runnable siAutoriza) {
        if (autenticar != null) return;
        if (!BloqueoLocal.disponible(this)) {
            avisoModal("Bloqueo del dispositivo", "Configura primero el PIN, patrón o contraseña en Ajustes de Android.");
            return;
        }
        try {
            autenticar = BloqueoLocal.solicitar(this, verificado -> {
                autenticar = null;
                if (verificado && !isDestroyed() && !isFinishing()) siAutoriza.run();
            });
        } catch (RuntimeException noDisponible) {
            avisoModal("Bloqueo del dispositivo", "Android no pudo abrir la pantalla de autenticación.");
        }
    }

    private void ajustarBloqueo() {
        boolean anterior = BloqueoLocal.activo(this);
        new DialogoPrivado().setTitle("Bloqueo biométrico o con código")
            .setMessage("Usa el bloqueo de Android al volver a Mi Dinero. Los widgets ocultan datos mientras esta protección está activada.")
            .setNegativeButton("Cancelar", null).setPositiveButton(anterior ? "Desactivar" : "Activar", (d, w) ->
                solicitarBloqueo(() -> {
                    privacidad().edit().putBoolean("bloqueo_dispositivo", !anterior).apply();
                    desbloqueado = !anterior;
                    aplicarPrivacidad();
                    WidgetsFinanzas.actualizar(this);
                    ajustes();
                })).show();
    }

    private void ajustarPrivacidad() {
        android.content.SharedPreferences datos = privacidad();
        String[] opciones = {"Ocultar montos al consultar", "Bloquear capturas y vista en recientes"};
        String[] claves = {"ocultar_montos", "bloquear_capturas"};
        boolean[] marcadas = {datos.getBoolean(claves[0], false), datos.getBoolean(claves[1], false)};
        new DialogoPrivado().setTitle("Privacidad visual")
            .setMultiChoiceItems(opciones, marcadas, (d, indice, elegido) -> marcadas[indice] = elegido)
            .setNegativeButton("Cancelar", null).setPositiveButton("Guardar", (d, w) -> {
                if (datos.getBoolean(claves[0], false) != marcadas[0]) historialAsistente.clear();
                datos.edit().putBoolean(claves[0], marcadas[0]).putBoolean(claves[1], marcadas[1]).apply();
                aplicarPrivacidad();
                WidgetsFinanzas.actualizar(this);
                mostrar();
            }).show();
    }

    private void abrirMotivo() {
        String id = getIntent().getStringExtra("movimiento");
        if (id == null) return;
        getIntent().removeExtra("movimiento");
        JSONObject item = Registro.detalle(this, id);
        if (item != null) detalleMovimiento(item);
    }

    @Override public void onBackPressed() {
        if (requiereDesbloqueo() || paginaActual == Pagina.INICIO) super.onBackPressed();
        else volver();
    }

    private void volver() {
        if (paginaActual == Pagina.MOVIMIENTO && !volverAHistorial.isEmpty()) {
            String historial = volverAHistorial;
            volverAHistorial = "";
            restaurarPagina(Pagina.HISTORIAL_CUENTA, historial);
            return;
        }
        if ((paginaActual == Pagina.REGISTRO || paginaActual == Pagina.MOVIMIENTO) && !volverACuenta.isEmpty()) {
            String cuenta = volverACuenta;
            volverACuenta = "";
            detalleCuenta(cuenta);
            return;
        }
        if (paginaActual == Pagina.MOVIMIENTO && !volverALista.isEmpty()) {
            String lista = volverALista;
            volverALista = "";
            mostrarColeccion(lista);
            return;
        }
        switch (paginaActual) {
            case COLECCION:
                mostrarColecciones();
                break;
            case QR_APOYO:
                apoyarProyecto();
                break;
            case APP:
            case DIRECTORIO:
            case APOYO:
                ajustes();
                break;
            case HISTORIAL_CUENTA:
                detalleCuenta(idDetalle.split("\\|", 2)[0]);
                break;
            case CUENTA:
                mostrarCuentas();
                break;
            case PROYECCION_CAJA:
                mostrarReportes(mesDeProyeccion(idDetalle));
                break;
            case COMPROMISO:
                mostrarCompromisos();
                break;
            case COMPROMISOS:
            case PRESUPUESTOS:
            case COLECCIONES:
            case ETIQUETAS:
            case RECURRENCIAS:
                herramientas();
                break;
            default:
                volverInicio();
                break;
        }
    }

    private void volverInicio() {
        volverALista = "";
        paginaActual = Pagina.INICIO;
        idDetalle = "";
        lectura = null;
        listaDirectorio = null;
        registroEnPantalla = null;
        montoEnPantalla = null;
        presentarLienzo(portada);
        pantalla.post(() -> pantalla.scrollTo(0, posicionInicio));
    }

    private void restaurarPagina(Pagina pagina, String id) {
        switch (pagina) {
            case PROYECCION_CAJA:
                mostrarProyeccionCaja(mesDeProyeccion(id));
                break;
            case COLECCIONES:
                mostrarColecciones();
                break;
            case COLECCION:
                mostrarColeccion(id);
                break;
            case PRESUPUESTOS:
                verPresupuestos();
                break;
            case RECURRENCIAS:
                mostrarRecurrencias();
                break;
            case ETIQUETAS:
                mostrarEtiquetas();
                break;
            case QR_APOYO:
                mostrarQrApoyo();
                break;
            case APOYO:
                apoyarProyecto();
                break;
            case DIRECTORIO:
                directorioEntidades();
                break;
            case ALCANCIAS:
                mostrarAlcancias();
                break;
            case ASISTENTE:
                chatAsistente();
                break;
            case HISTORIAL_CUENTA:
                String[] filtro = id.split("\\|", 2);
                if (filtro.length == 2) historialCuenta(filtro[0], YearMonth.parse(filtro[1]));
                break;
            case CUENTAS:
                mostrarCuentas();
                break;
            case CUENTA:
                detalleCuenta(id);
                break;
            case AJUSTES:
                ajustes();
                break;
            case APP:
                detalles();
                break;
            case REPORTES:
                mostrarReportes(YearMonth.parse(id));
                break;
            case HERRAMIENTAS:
                herramientas();
                break;
            case MOVIMIENTO:
                JSONObject item = Registro.detalle(this, id);
                if (item != null) detalleMovimiento(item);
                break;
            case COMPROMISO:
                for (Compromiso c : Registro.compromisos(this)) {
                    if (c.id.equals(id)) {
                        detalleCompromiso(c);
                        return;
                    }
                }
                mostrarCompromisos();
                break;
            case COMPROMISOS:
                mostrarCompromisos();
                break;
            default:
                break;
        }
    }

    @Override protected void onSaveInstanceState(Bundle estado) {
        super.onSaveInstanceState(estado);
        if (configuracionReview != null && configuracionReview.visible())
            estado.putBundle("configuracionReview", configuracionReview.estado());
        estado.putString("consultaActividad", consultaActividad);
        estado.putString("consultaDirectorio", consultaDirectorio);
        estado.putInt("posicionDirectorio", listaDirectorio == null ? posicionDirectorio
            : listaDirectorio.getFirstVisiblePosition());
        estado.putString("periodoPresupuesto", periodoPresupuesto.name());
        if (fechaPresupuesto != null) estado.putString("fechaPresupuesto", fechaPresupuesto.toString());
        estado.putInt("periodoActividad", periodoActividad);
        if (periodoActividad == 4) {
            estado.putString("desdeActividad", desdeActividad.toString());
            estado.putString("hastaActividad", hastaActividad.toString());
        }
        estado.putString("filtroBanco", filtroBanco);
        estado.putString("volverACuenta", volverACuenta);
        estado.putString("volverAHistorial", volverAHistorial);
        estado.putString("llavePaginaHistorial", llavePaginaHistorial);
        estado.putParcelableArrayList("cursoresHistorial", new ArrayList<>(cursoresHistorial));
        estado.putString("volverALista", volverALista);
        estado.putString("cuentaCsv", cuentaCsv);
        estado.putString("mesPdf", mesPdf);
        estado.putString("monedaPdf", monedaPdf);
        estado.putString("mesCsv", mesCsv);
        estado.putString("moneda", monedaSeleccionada);
        estado.putInt("filtroTipo", filtroTipo);
        estado.putInt("filtroEdadPendiente", filtroEdadPendiente);
        estado.putBoolean("pendientesAntiguosPrimero", pendientesAntiguosPrimero);
        estado.putString("reciboMovimientoId", reciboMovimientoId);
        estado.putInt("filtroContexto", filtroContexto);
        estado.putString("mesSeleccionado", mesSeleccionado.toString());
        estado.putString("pagina", paginaActual.name());
        estado.putString("borradorAsistente", borradorAsistente);
        estado.putString("idDetalle", idDetalle);
        estado.putInt("posicionInicio", paginaActual == Pagina.INICIO ? pantalla.getScrollY() : posicionInicio);
        estado.putInt("posicionAjustes", posicionAjustes);
        if (lectura != null) estado.putInt("posicionLectura", lectura.getScrollY());
        if (paginaActual == Pagina.REGISTRO) {
            estado.putInt("registroTipo", registroEnPantalla.tipo);
            estado.putString("registroFecha", registroEnPantalla.fecha.toString());
            estado.putBoolean("registroSeguir", registroEnPantalla.seguir);
            estado.putBoolean("registroRecuperarRapido", registroEnPantalla.recuperarRapido);
            estado.putString("registroOrigen", registroEnPantalla.origenId);
            estado.putString("registroDestino", registroEnPantalla.destinoId);
            estado.putString("registroCategoria", registroEnPantalla.categoriaIdInicial);
            estado.putString("cuentaFija", registroEnPantalla.cuentaFija);
            estado.putString("registroMedio", registroEnPantalla.medio);
            estado.putString("registroMonto", montoEnPantalla.getText().toString());
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_LECTURA_AVISOS) {
            if (paginaActual == Pagina.AJUSTES) ajustes();
            if (esReview() && !Actualizaciones.decidida(this) && Registro.etapaInicio(this).isEmpty()) continuarInicio();
            return;
        }
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            if (requestCode == REQ_COPIA_ANTES_RESTAURAR) cerrarRespaldoPendiente();
            if (requestCode == REQ_INTERCAMBIO_EXPORTAR) intercambioExportacionPendiente=null;
            return;
        }
        if (requestCode == REQ_COMPROBANTE_ASISTENTE) {
            opcionesComprobante(data.getData(), null, "");
            return;
        }
        Uri uri = data.getData();
        if(requestCode==REQ_INTERCAMBIO_EXPORTAR || requestCode==REQ_INTERCAMBIO_IMPORTAR){
            procesarIntercambio(uri,requestCode==REQ_INTERCAMBIO_EXPORTAR);return;
        }
        if (requestCode == REQ_ADJUNTAR_RECIBO) {
            String id = reciboMovimientoId;
            reciboMovimientoId = null;
            if (id != null && esReview()) guardarRecibo(id, uri);
        } else if (requestCode == REQ_IMPORTAR_CSV) {
            leerImportacionCsv(uri);
        } else if (requestCode == REQ_GUARDAR_QR_APOYO) {
            exportarQrApoyo(uri);
        } else if (requestCode == REQ_CARPETA_RESPALDO) {
            try {
                int permisos = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                if ((permisos & Intent.FLAG_GRANT_WRITE_URI_PERMISSION) == 0) {
                    avisoModal("Carpeta de solo lectura", "Elige una carpeta donde se puedan guardar archivos.");
                    return;
                }
                if ((permisos & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0) {
                    getContentResolver().takePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                } else {
                    getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                }
                RespaldoSemanal.datos(this).edit().putString("carpeta", uri.toString())
                    .remove("ultimo").remove("ultimo_intento").remove("error").apply();
                if (paginaActual == Pagina.AJUSTES) ajustes();
                programarCopiaAhora();
            } catch (SecurityException error) {
                avisoModal("No se pudo guardar la carpeta", "Elige otra carpeta del teléfono.");
            }
        } else if (requestCode == REQ_EXPORTAR_PDF && !mesPdf.isEmpty()) {
            YearMonth mes = YearMonth.parse(mesPdf);
            String moneda = monedaPdf;
            mesPdf = "";
            monedaPdf = "";
            new Thread(() -> {
                try {
                    Respaldo.exportarPdf(getApplicationContext(), uri, mes, moneda);
                    avisoExportacion("Resumen PDF guardado");
                } catch (IOException | RuntimeException error) {
                    avisoExportacion("No se pudo guardar el PDF");
                }
            }, "MiDinero-guardar-pdf").start();
        } else if (requestCode == REQ_EXPORTAR_SQLITE) {
            try {
                Respaldo.exportarSqlite(this, uri);
                avisoModal("Respaldo SQLite guardado",
                    "La copia de seguridad se exportó y verificó correctamente.");
            } catch (IOException | android.database.sqlite.SQLiteException | IllegalStateException | SecurityException error) {
                avisoModal("No se pudo exportar", error.getMessage());
            }
        } else if (requestCode == REQ_EXPORTAR_CSV || requestCode == REQ_EXPORTAR_CSV_CUENTA) {
            try {
                if (requestCode == REQ_EXPORTAR_CSV_CUENTA && !cuentaCsv.isEmpty() && !mesCsv.isEmpty()) {
                    Respaldo.exportarCsv(this, uri, Registro.listaCuenta(this, cuentaCsv, YearMonth.parse(mesCsv)));
                } else if (requestCode == REQ_EXPORTAR_CSV) {
                    Respaldo.exportarCsv(this, uri);
                } else {
                    throw new IOException("Vuelve a elegir la cuenta y el mes.");
                }
                avisoModal("CSV exportado",
                    "Los movimientos se exportaron listos para abrir en hojas de cálculo.");
            } catch (IOException | android.database.sqlite.SQLiteException | IllegalStateException | SecurityException error) {
                avisoModal("No se pudo exportar CSV", error.getMessage());
            }
        } else if (requestCode == REQ_RESTAURAR_SQLITE) {
            if (esCsvSeleccionado(uri))
                avisoModal("Este archivo es CSV", "Selecciona el respaldo .sqlite, no una hoja de movimientos.");
            else previsualizarRespaldo(uri, null);
        } else if (requestCode == REQ_COPIA_ANTES_RESTAURAR) {
            if (respaldoPendiente == null) {
                avisoModal("Vuelve a abrir la copia", "La vista previa se cerró. Tus datos siguen igual.");
            } else if (uri.equals(origenRespaldoPendiente)) {
                cerrarRespaldoPendiente();
                avisoModal("Elige otro archivo", "La copia de retorno no puede ser el mismo archivo que vas a abrir.");
            } else claveRespaldo(uri, true, true);
        } else if (requestCode == REQ_ENSAYAR_RESPALDO) {
            claveRespaldo(uri, false, false, true);
        } else if (requestCode == REQ_EXPORTAR_CIFRADO || requestCode == REQ_RESTAURAR_CIFRADO) {
            claveRespaldo(uri, requestCode == REQ_EXPORTAR_CIFRADO, false);
        }
    }

    private boolean esCsvSeleccionado(Uri uri) {
        try (android.database.Cursor c = getContentResolver().query(uri,
                new String[]{android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst() && !c.isNull(0))
                return c.getString(0).toLowerCase(java.util.Locale.ROOT).endsWith(".csv");
        } catch (RuntimeException error) { /* Siempre se verifica también el contenido. */ }
        String ruta = uri.getLastPathSegment();
        return ruta != null && ruta.toLowerCase(java.util.Locale.ROOT).endsWith(".csv");
    }

    private void previsualizarRespaldo(Uri uri, char[] clave) {
        new Thread(() -> {
            try {
                Respaldo.Vista vista = Respaldo.previsualizar(getApplicationContext(), uri, clave);
                CompararRespaldo.Resultado comparacion;
                try {
                    comparacion = CanalApp.esPruebas(this) ? Respaldo.comparar(getApplicationContext(),vista) : null;
                } catch (RuntimeException e) {
                    vista.close();
                    throw new IOException("No se pudo comparar el respaldo sin modificar datos. No se restauró nada.",e);
                }
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) vista.close();
                    else confirmarRespaldo(vista, uri, comparacion);
                });
            } catch (IOException | RuntimeException error) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) avisoModal("Respaldo rechazado", error.getMessage());
                });
            } finally {
                if (clave != null) Arrays.fill(clave, '\0');
            }
        }, "MiDinero-inspeccionar-respaldo").start();
    }

    private void cerrarRespaldoPendiente() {
        if (respaldoPendiente != null) respaldoPendiente.close();
        respaldoPendiente = null;
        origenRespaldoPendiente = null;
    }

    private void confirmarRespaldo(Respaldo.Vista vista, Uri uri, CompararRespaldo.Resultado comparacion) {
        boolean pruebas = CanalApp.esPruebas(this);
        LinearLayout ficha = campos();
        texto(ficha, vista.movimientos + " movimientos activos · " + vista.cuentas + " cuentas",
            17, cristal.tinta, true);
        texto(ficha, vista.confirmados + " confirmados · " + vista.pendientes + " pendientes",
            16, cristal.tinta, true);
        texto(ficha, vista.desde == null ? "Sin movimientos" : "Fechas · " + vista.desde + " a " + vista.hasta,
            15, cristal.gris, false);

        if (pruebas) {
            texto(ficha, CalidadReview.edicion(this), 14, cristal.gris, false);
            texto(ficha, CalidadReview.compatibilidad(vista.version, 25), 14, cristal.gris, false);
        }
        if (comparacion != null) presentarComparacionRespaldo(ficha,comparacion);
        else if (pruebas) texto(ficha,"La copia antigua no permite la comparación detallada en esta pantalla.",
            14,cristal.gris,false);
        texto(ficha, "Conserva las cuentas, titularidades y estados de la copia. "
            + "Los permisos y la configuración del teléfono se revisan aparte.",
            14, cristal.gris, false);
        texto(ficha, "Esto reemplaza todos los datos de " + (pruebas ? "Mi Dinero Pruebas" : "esta instalación")
            + ". No mezcla movimientos ni afecta otra aplicación instalada.", 15, cristal.rojo, true);
        if (pruebas) texto(ficha, "Primero se guardará y verificará una copia cifrada de tus datos actuales.",
            15, cristal.gris, false);
        boolean[] aceptado = {false};
        AlertDialog dialogo = new DialogoPrivado().setTitle("Vista previa del respaldo completo").setView(envolver(ficha))
            .setNegativeButton("Cancelar", null).setPositiveButton(pruebas ? "Guardar copia y reemplazar" : "Reemplazar datos", (d, w) -> {
                aceptado[0] = true;
                if (!pruebas) {
                    aplicarRespaldo(vista, null, null);
                    return;
                }
                cerrarRespaldoPendiente();
                respaldoPendiente = vista;
                origenRespaldoPendiente = uri;
                try {
                    startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).setType("application/octet-stream")
                        .putExtra(Intent.EXTRA_TITLE, "MiDinero-Pruebas-antes-de-restaurar-"
                            + LocalDate.now(Registro.BOGOTA) + ".mdc"), REQ_COPIA_ANTES_RESTAURAR);
                } catch (android.content.ActivityNotFoundException error) {
                    cerrarRespaldoPendiente();
                    avisoModal("No se pudo abrir el selector", "Tus datos siguen igual.");
                }
            }).create();
        dialogo.setOnDismissListener(d -> { if (!aceptado[0]) vista.close(); });
        dialogo.show();
    }

    private void presentarComparacionRespaldo(LinearLayout ficha,CompararRespaldo.Resultado r) {
        LinearLayout actual = grupoAjustes(ficha,"Comparación · solo lectura");
        texto(actual,"En esta instalación · " + r.actuales + " movimientos, " + r.cuentasActuales + " cuentas",
            15,cristal.tinta,true);
        texto(actual,r.confirmados + " confirmados · " + (r.actuales-r.confirmados) + " pendientes",
            14,cristal.gris,false);
        texto(actual,r.soloActuales + " movimientos solo aquí y " + r.soloCopia + " solo en la copia (por identificador).",
            14,cristal.gris,false);
        if (r.soloActuales>0) texto(actual,"Los movimientos que existen solo aquí no quedarán en la instalación restaurada.",
            14,cristal.rojo,true);
        for (CompararRespaldo.MovimientoLocal m:r.muestra)
            texto(actual,m.fecha + " · " + (m.motivo.isEmpty() ? "Movimiento" : m.motivo) + " · " + saldoVisible(m.monto,m.moneda)
                + " · " + ("completo".equals(m.estado) ? "Confirmado" : "Pendiente"), 14,cristal.gris,false);
        if (r.soloActuales>r.muestra.size()) texto(actual,"Se muestran " + r.muestra.size() + " de " + r.soloActuales
            + " movimientos exclusivos.",14,cristal.gris,false);
        texto(actual,"Cuentas que cambiarían · " + r.cambios.size() + " · Sin cambios · " + r.cuentasSinCambios,
            15,cristal.tinta,true);
        for (CompararRespaldo.Cambio c:r.cambios) {
            texto(actual,(c.actual!=null ? c.actual : c.copia).saldo.nombre,15,cristal.tinta,true);
            texto(actual,"Aquí · " + cuentaComparada(c.actual),14,cristal.gris,false);
            texto(actual,"Copia · " + cuentaComparada(c.copia),14,cristal.gris,false);
        }
    }

    private String cuentaComparada(CompararRespaldo.Cuenta cuenta) {
        if (cuenta==null) return "No existe";
        return cuenta.saldo.nombre + " · " + saldoVisible(cuenta.saldo.total,cuenta.saldo.moneda)
            + " · " + cuenta.titular.etiqueta() + (cuenta.saldo.activa ? "" : " · Archivada");
    }

    private void aplicarRespaldo(Respaldo.Vista vista, Uri vuelta, char[] clave) {
        if (!CanalApp.esPruebas(this)) {
            aplicarRespaldoAutorizado(vista, vuelta, clave);
            return;
        }
        if (vuelta == null || clave == null || clave.length == 0 || autenticar != null
                || !BloqueoLocal.disponible(this) || isFinishing() || isDestroyed()) {
            vista.close();
            if (clave != null) Arrays.fill(clave, (char) 0);
            if (!isFinishing() && !isDestroyed()) avisoModal("Restauración no aplicada",
                "Conserva la copia de retorno y configura el bloqueo de Android antes de volver a intentar.");
            return;
        }
        try {
            autenticar = BloqueoLocal.solicitar(this, autorizado -> {
                autenticar = null;
                if (autorizado && !isFinishing() && !isDestroyed()) {
                    aplicarRespaldoAutorizado(vista, vuelta, clave);
                } else {
                    vista.close();
                    Arrays.fill(clave, (char) 0);
                }
            });
        } catch (RuntimeException error) {
            vista.close();
            Arrays.fill(clave, (char) 0);
            avisoModal("Restauración no aplicada", "Android no pudo verificar el bloqueo del dispositivo.");
        }
    }

    private void aplicarRespaldoAutorizado(Respaldo.Vista vista, Uri vuelta, char[] clave) {
        new Thread(() -> {
            try (Respaldo.Vista copia = vista) {
                Respaldo.restaurarSqlite(getApplicationContext(), copia, vuelta, clave);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        mostrar();
                        avisoModal("Respaldo completo restaurado", "Se conservaron los estados y las cuentas de la copia."
                            + (vuelta == null ? "" : " Guarda el archivo anterior por si necesitas volver."));
                    }
                });
            } catch (IOException | RuntimeException error) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed())
                        avisoModal("No se pudo restaurar", error.getMessage());
                });
            } finally {
                if (clave != null) Arrays.fill(clave, '\0');
            }
        }, "MiDinero-restaurar").start();
    }

    private void verPresupuestos() {
        boolean review = esReview();
        LocalDate hoy = LocalDate.now(Registro.BOGOTA);
        LocalDate referencia = review && fechaPresupuesto != null ? fechaPresupuesto
            : mesSeleccionado.equals(YearMonth.from(hoy)) ? hoy : mesSeleccionado.atDay(1);
        PeriodoPresupuesto periodo = review ? periodoPresupuesto : PeriodoPresupuesto.MENSUAL;
        LocalDate desde = periodo.inicio(referencia);
        LinearLayout ficha = campos();
        ArrayList<Registro.Presupuesto> presupuestos = Registro.presupuestos(this, periodo, desde);
        boolean pantallaCompleta = cristal.moderna && review;
        AlertDialog ventana = pantallaCompleta ? null : new DialogoPrivado().setTitle("Presupuestos").setView(envolver(ficha))
            .setNegativeButton("Cerrar", null)
            .setPositiveButton("Añadir límite", (d, w) -> editarPresupuesto(periodo, desde, null)).create();

        if (CanalApp.esPruebas(this)) accionPagina(ficha, "Herramientas de presupuesto", false, this::herramientasPresupuesto);
        if (review) {
            accionPagina(ficha, "Periodo · " + periodo.titulo, false, () -> {
                PeriodoPresupuesto[] opciones = PeriodoPresupuesto.values();
                String[] nombres = Arrays.stream(opciones).map(p -> p.titulo).toArray(String[]::new);
                new DialogoPrivado().setTitle("Periodo del presupuesto").setSingleChoiceItems(nombres,
                    periodo.ordinal(), (selector, posicion) -> {
                        selector.dismiss();
                        if (ventana != null) ventana.dismiss();
                        periodoPresupuesto = opciones[posicion];
                        fechaPresupuesto = referencia;
                        verPresupuestos();
                    }).setNegativeButton("Cerrar", null).show();
            });
            LinearLayout fechas = fila(ficha);
            navegarPresupuesto(fechas, false, periodo.inicio(desde.minusDays(1)), ventana);
            TextView etiqueta = texto(columna(fechas), etiquetaPeriodoPresupuesto(periodo, desde), 16, cristal.tinta, true);
            etiqueta.setGravity(Gravity.CENTER);
            navegarPresupuesto(fechas, true, periodo.siguiente(desde), ventana);
        } else {
            texto(ficha, etiquetaPeriodoPresupuesto(periodo, desde), 20, cristal.tinta, true);
        }

        if (pantallaCompleta) accionPagina(ficha, "Añadir límite", true, () -> editarPresupuesto(periodo, desde, null));
        if (presupuestos.isEmpty()) texto(ficha, "Añade un límite para una categoría de gastos de este periodo.",
            15, cristal.gris, false);
        if (CanalApp.esPruebas(this)) accionPagina(ficha, "Planificación de gastos", false, () ->
            new PlanificacionReviewUi(this, DialogoPrivado::new, this::saldoVisible,
                () -> privacidad().getBoolean("ocultar_montos", false), cristal.tinta,
                cristal.verde, cristal.papel, periodo, desde).abrir());
        boolean discreto = privacidad().getBoolean("ocultar_montos", false);
        for (Registro.Presupuesto p : presupuestos) {
            LinearLayout tarjeta = panel(ficha);
            int porcentaje = (int) Math.min(Integer.MAX_VALUE, Math.floor(p.gastado * 100d / p.limite));
            int color = porcentaje >= 100 ? cristal.rojo : porcentaje >= 80 ? cristal.ambar : cristal.verde;
            texto(tarjeta, p.categoria, 17, cristal.tinta, true);
            texto(tarjeta, dinero(BigDecimal.valueOf(p.gastado, 2)) + " de "
                + dinero(BigDecimal.valueOf(p.limite, 2)), 14, color, true);
            if (!discreto) {
                barraPresupuesto(tarjeta, porcentaje, color);
                texto(tarjeta, porcentaje + "% utilizado", 13, color, false);
                if (CanalApp.esPruebas(this)) texto(tarjeta,
                    PlanificacionReviewUi.resumenRitmo(p.gastado, p.limite, desde, periodo.siguiente(desde), hoy),
                    13, cristal.gris, false);
                if (p.arrastre > 0) texto(tarjeta,
                    dinero(BigDecimal.valueOf(p.arrastre, 2)) + " del periodo anterior", 13, cristal.gris, false);
                if (CanalApp.esPruebas(this) && p.arrastra && p.topeArrastre != null) texto(tarjeta,
                    "Tope de arrastre · " + saldoVisible(p.topeArrastre, CatalogoLocal.COP), 13, cristal.gris, false);
            }
            if (review && periodo == PeriodoPresupuesto.MENSUAL) texto(tarjeta,
                p.periodico ? "Límite recurrente" : "Solo este mes", 13, cristal.gris, false);
            tarjeta.addView(accion("Editar límite", false, () -> {
                if (ventana != null) ventana.dismiss();
                editarPresupuesto(periodo, desde, p);
            }));
        }
        if (pantallaCompleta) mostrarPagina(Pagina.PRESUPUESTOS, "", "Presupuestos", ficha);
        else ventana.show();
    }

    private void herramientasPresupuesto() {
        LinearLayout ficha = campos();
        accionPagina(ficha, "Tope de gasto de 30 días", false, () -> topeGastoMovil(30));
        accionPagina(ficha, "Tope de gasto de 90 días", false, () -> topeGastoMovil(90));
        accionPagina(ficha, "Racha sin gastos opcionales", false, this::verRachaGasto);
        accionPagina(ficha, "Convertir un coste anual a mensual", false, this::costeMensualEstimado);
        new DialogoPrivado().setTitle("Herramientas de presupuesto").setView(envolver(ficha))
            .setPositiveButton("Cerrar", null).show();
    }

    private void topeGastoMovil(int dias) {
        LocalDate hoy = LocalDate.now(Registro.BOGOTA);
        long gasto = PlanesPresupuestoLocales.gastoMovil(this, hoy, dias);
        Long tope = PlanesPresupuestoLocales.leerTopeMovil(this, dias);
        LinearLayout ficha = campos();
        texto(ficha, PlanPresupuesto.inicioMovil(hoy, dias) + " a " + hoy + " · COP", 14, cristal.gris, false);
        texto(ficha, "Gastos confirmados · " + saldoVisible(gasto, CatalogoLocal.COP), 17, cristal.tinta, true);
        if (tope != null && !privacidad().getBoolean("ocultar_montos", false)) {
            long diferencia = tope - gasto;
            texto(ficha, (diferencia >= 0 ? "Disponible · " : "Sobre el tope · ")
                + saldoVisible(Math.abs(diferencia), CatalogoLocal.COP), 15,
                diferencia >= 0 ? cristal.verde : cristal.rojo, true);
        }
        texto(ficha, "No incluye movimientos pendientes, ajustes de conciliación ni otras monedas. "
            + "El tope solo se usa como referencia; no bloquea gastos.", 14, cristal.gris, false);
        EditText valor = campo(ficha, "Nuevo tope COP (vacío para quitar)", "", true);
        AlertDialog ventana = new DialogoPrivado().setTitle("Tope móvil · " + dias + " días")
            .setView(envolver(ficha)).setNegativeButton("Cerrar", null).setPositiveButton("Guardar tope", null).show();
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String entrada = valor.getText().toString().trim();
            Long nuevo = entrada.isEmpty() ? null : leerMonto(entrada, true);
            if (!entrada.isEmpty() && nuevo == null) {
                valor.setError("Escribe un monto válido en pesos");
                return;
            }
            PlanesPresupuestoLocales.guardarTopeMovil(this, dias, nuevo);
            ventana.dismiss();
            topeGastoMovil(dias);
        });
    }

    private void verRachaGasto() {
        int dias = PlanesPresupuestoLocales.racha(this, LocalDate.now(Registro.BOGOTA));
        String resultado = dias < 0 ? "Todavía no hay historial suficiente con gastos clasificados."
            : dias == 1 ? "1 día seguido sin gastos opcionales registrados."
            : dias + " días seguidos sin gastos opcionales registrados.";
        avisoModal("Racha sin gastos opcionales", resultado
            + "\n\nCuenta días completos hasta ayer, desde el historial de hasta 365 días. Los gastos esenciales "
            + "no interrumpen la racha; los gastos sin clasificar la interrumpen porque no se conoce su tipo. "
            + "Un día sin registro no confirma que no hayas gastado.");
    }

    private void costeMensualEstimado() {
        LinearLayout ficha = campos();
        EditText anual = campo(ficha, "Coste anual COP", "", true);
        TextView resumen = texto(ficha, "Estimación para comparar gastos. No programa ni registra pagos.", 15, cristal.gris, false);
        AlertDialog ventana = new DialogoPrivado().setTitle("Equivalente mensual").setView(envolver(ficha))
            .setNegativeButton("Cerrar", null).setPositiveButton("Calcular", null).show();
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Long costo = leerMonto(anual.getText().toString(), true);
            if (costo == null) { anual.setError("Escribe el coste anual"); return; }
            resumen.setText("Aproximadamente " + saldoVisible(PlanPresupuesto.equivalenteMensual(costo), CatalogoLocal.COP)
                + " al mes. No se registró ningún pago.");
        });
    }

    private String etiquetaPeriodoPresupuesto(PeriodoPresupuesto periodo, LocalDate desde) {
        if (periodo == PeriodoPresupuesto.MENSUAL) return desde.format(DateTimeFormatter.ofPattern("MMMM uuuu", COLOMBIA));
        if (periodo == PeriodoPresupuesto.ANUAL) return String.valueOf(desde.getYear());
        LocalDate fin = periodo.siguiente(desde).minusDays(1);
        DateTimeFormatter fecha = DateTimeFormatter.ofPattern("d MMM uuuu", COLOMBIA);
        return desde.format(fecha) + " – " + fin.format(fecha);
    }

    private void navegarPresupuesto(LinearLayout fila, boolean siguiente, LocalDate fecha, AlertDialog ventana) {
        Button boton = botonMes(siguiente);
        boton.setContentDescription(siguiente ? "Periodo siguiente" : "Periodo anterior");
        boton.setOnClickListener(v -> {
            if (ventana != null) ventana.dismiss();
            fechaPresupuesto = fecha;
            verPresupuestos();
        });
        fila.addView(boton);
    }

    private LinearLayout panel(LinearLayout padre) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(9), dp(14), dp(9));
        panel.setBackground(cristal.vidrio(22));
        LinearLayout.LayoutParams margen = new LinearLayout.LayoutParams(-1, -2);
        margen.topMargin = dp(8);
        padre.addView(panel, margen);
        return panel;
    }

    private void barraPresupuesto(LinearLayout padre, int porcentaje, int color) {
        android.widget.ProgressBar barra = new android.widget.ProgressBar(
            this, null, android.R.attr.progressBarStyleHorizontal);
        barra.setMax(100);
        barra.setProgress(Math.min(100, porcentaje));
        barra.setProgressTintList(ColorStateList.valueOf(color));
        barra.setProgressBackgroundTintList(ColorStateList.valueOf(cristal.moderna ? (cristal.verde & 0x00ffffff) | 0x32000000 : (cristal.oscuro ? 0x42ffffff : 0x25005242)));
        barra.setContentDescription("Presupuesto utilizado: " + porcentaje + " por ciento");
        padre.addView(barra, new LinearLayout.LayoutParams(-1, dp(12)));
    }

    private void editarPresupuesto(PeriodoPresupuesto periodo, LocalDate desde, Registro.Presupuesto anterior) {
        ArrayList<Registro.Opcion> categorias = Registro.categorias(this, "gasto", anterior == null ? "" : anterior.categoriaId);
        if (categorias.isEmpty() && anterior == null) {
            avisoModal("Añade una categoría", "Necesitas una categoría para fijarle un límite.");
            return;
        }
        YearMonth mes = YearMonth.from(desde);
        LinearLayout ficha = campos();
        Spinner categoria = anterior == null ? selectorCategoria(ficha, "Categoría", categorias, 0) : null;
        if (anterior != null) texto(ficha, anterior.categoria, 17, cristal.tinta, true);
        EditText monto = campo(ficha, "Límite en pesos", anterior == null ? "" : valorEditable(anterior.base), true);
        boolean permiteSerie = esReview();
        boolean fijo = periodo != PeriodoPresupuesto.MENSUAL || anterior != null && anterior.periodico;
        CheckBox repetir = new CheckBox(this);
        repetir.setText("Repetir cada mes");
        CheckBox arrastrar = new CheckBox(this);
        arrastrar.setText("Llevar lo que sobre al periodo siguiente");
        arrastrar.setChecked(anterior != null && anterior.arrastra);
        EditText topeArrastre;
        if (permiteSerie) {
            if (!fijo) ficha.addView(repetir);
            ficha.addView(arrastrar);
            if (CanalApp.esPruebas(this) && periodo == PeriodoPresupuesto.MENSUAL) {
                topeArrastre = campo(ficha, "Tope del arrastre COP (opcional)",
                    anterior == null || anterior.topeArrastre == null ? "" : decimalMonto(anterior.topeArrastre), true);
            } else topeArrastre = null;
            Runnable actualizarArrastre = () -> {
                boolean serie = fijo || repetir.isChecked();
                arrastrar.setVisibility(serie ? View.VISIBLE : View.GONE);
                if (topeArrastre != null)
                    topeArrastre.setVisibility(serie && arrastrar.isChecked() ? View.VISIBLE : View.GONE);
            };
            repetir.setOnCheckedChangeListener((boton, marcado) -> actualizarArrastre.run());
            arrastrar.setOnCheckedChangeListener((boton, marcado) -> actualizarArrastre.run());
            actualizarArrastre.run();
        } else topeArrastre = null;

        AlertDialog.Builder formulario = new DialogoPrivado().setTitle("Límite · " + etiquetaPeriodoPresupuesto(periodo, desde))
            .setView(envolver(ficha)).setNegativeButton("Cancelar", (d, w) -> verPresupuestos())
            .setPositiveButton("Guardar", null);
        if (anterior != null) formulario.setNeutralButton(anterior.periodico ? "Finalizar" : "Quitar límite", (d, w) ->
            new DialogoPrivado().setTitle(anterior.periodico ? "¿Finalizar desde este periodo?" : "¿Quitar el límite de " + anterior.categoria + "?")
                .setNegativeButton("Cancelar", (x, y) -> verPresupuestos())
                .setPositiveButton(anterior.periodico ? "Finalizar" : "Quitar", (x, y) -> {
                    if (anterior.periodico) Registro.guardarPresupuestoPeriodico(this, periodo, desde, anterior.categoriaId, 0L, false, false);
                    else Registro.quitarPresupuesto(this, anterior.categoriaId, mes);
                    alertasPresupuesto().edit().remove(clavePresupuesto(periodo, desde, anterior.categoriaId)).apply();
                    verPresupuestos();
                }).show());
        AlertDialog ventana = formulario.show();
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Long limite = leerMonto(monto.getText().toString(), false);
            if (limite == null || limite > 99_999_999_999_999L) {
                monto.setError("Escribe un límite positivo en pesos");
                return;
            }
            String id = anterior == null ? ((Registro.Opcion) categoria.getSelectedItem()).id : anterior.categoriaId;
            Registro.Presupuesto previo = buscarPresupuesto(periodo, desde, id);
            if (permiteSerie && (fijo || repetir.isChecked())) {
                Long tope = null;
                if (topeArrastre != null && arrastrar.isChecked() && topeArrastre.length() != 0) {
                    tope = leerMonto(topeArrastre.getText().toString(), true);
                    if (tope == null) {
                        topeArrastre.setError("Escribe un tope válido o deja vacío para no limitarlo");
                        return;
                    }
                }
                Registro.guardarPresupuestoPeriodico(this, periodo, desde, id, limite, arrastrar.isChecked(),
                    periodo == PeriodoPresupuesto.MENSUAL, tope);
            } else Registro.guardarPresupuesto(this, id, mes, limite);
            Registro.Presupuesto actualizado = buscarPresupuesto(periodo, desde, id);
            if (previo != null && actualizado != null && actualizado.limite > previo.limite)
                alertasPresupuesto().edit().remove(clavePresupuesto(periodo, desde, id)).apply();
            ventana.dismiss();
            verPresupuestos();
        });
    }

    private Registro.Presupuesto buscarPresupuesto(PeriodoPresupuesto periodo, LocalDate desde, String id) {
        for (Registro.Presupuesto p : Registro.presupuestos(this, periodo, desde)) {
            if (id.equals(p.categoriaId)) return p;
        }
        return null;
    }

    private android.content.SharedPreferences alertasPresupuesto() {
        return getSharedPreferences("alertas_presupuesto", MODE_PRIVATE);
    }

    private String clavePresupuesto(PeriodoPresupuesto periodo, LocalDate fecha, String categoria) {
        return periodo == PeriodoPresupuesto.MENSUAL ? YearMonth.from(fecha) + "/" + categoria
            : periodo.name() + "/" + periodo.inicio(fecha) + "/" + categoria;
    }

    static int alertaNueva(long gastado, long limite, int previas) {
        if (limite <= 0) return 0;
        if (gastado >= limite) return (previas & 2) == 0 ? 2 : 0;
        long umbral = limite - limite / 5;
        return gastado >= umbral && (previas & 1) == 0 ? 1 : 0;
    }

    private void avisoPresupuesto(LocalDate fecha, String categoria) {
        if (categoria == null) return;
        LocalDate hoy = LocalDate.now(Registro.BOGOTA);
        android.content.SharedPreferences alertas = alertasPresupuesto();
        PeriodoPresupuesto[] periodos = esReview() ? PeriodoPresupuesto.values()
            : new PeriodoPresupuesto[]{PeriodoPresupuesto.MENSUAL};
        for (PeriodoPresupuesto periodo : periodos) {
            LocalDate desde = periodo.inicio(fecha);
            if (!desde.equals(periodo.inicio(hoy))) continue;
            Registro.Presupuesto p = buscarPresupuesto(periodo, desde, categoria);
            if (p == null) continue;
            String clave = clavePresupuesto(periodo, desde, categoria);
            int previas = alertas.getInt(clave, 0);
            int nueva = alertaNueva(p.gastado, p.limite, previas);
            if (nueva == 0) continue;
            alertas.edit().putInt(clave, previas | (nueva == 2 ? 3 : 1)).apply();
            String nombre = esReview() ? p.categoria + " · " + periodo.titulo : p.categoria;
            Toast.makeText(this, (nueva == 2 ? "Alcanzaste el límite de " : "Llevas al menos el 80 % de ")
                + nombre, Toast.LENGTH_LONG).show();
        }
    }

    private void verAlias() {
        LinearLayout ficha = campos();
        ArrayList<Registro.Alias> lista = Registro.alias(this);
        AlertDialog ventana = new DialogoPrivado().setTitle("Reglas de avisos").setView(envolver(ficha))
            .setNegativeButton("Cerrar", null)
            .setPositiveButton("Nueva regla", (d, w) -> editarAlias(null)).create();
        if (lista.isEmpty()) texto(ficha, "Usa palabras como RAPPI o ÉXITO para sugerir una categoría o una cuenta.",
            15, cristal.gris, false);
        for (Registro.Alias alias : lista) ficha.addView(accion(alias.palabra, false, () -> {
            ventana.dismiss();
            editarAlias(alias);
        }));
        ventana.show();
    }

    private void editarAlias(Registro.Alias anterior) {
        LinearLayout ficha = campos();
        EditText palabra = campo(ficha, "Texto, por ejemplo RAPPI", anterior == null ? "" : anterior.palabra, false);
        palabra.setSingleLine();
        ArrayList<Registro.Opcion> categorias = Registro.categorias(this);
        categorias.add(0, new Registro.Opcion(null, "Sin sugerencia de categoría"));
        ArrayList<Registro.Opcion> cuentas = Registro.cuentas(this);
        cuentas.add(0, new Registro.Opcion(null, "Sin sugerencia de cuenta"));
        Spinner categoria = selectorCategoria(ficha, "Categoría", categorias,
            indiceOpcion(categorias, anterior == null ? null : anterior.categoria));
        Spinner cuenta = selector(ficha, "Cuenta", cuentas, indiceOpcion(cuentas, anterior == null ? null : anterior.cuenta));
        if (esReview()) {
            EditText ejemplo = campo(ficha, "Aviso ficticio, sin datos reales", "Nequi: pagaste $25.000 en MERCADO DEMO", false);
            TextView salida = texto(ficha, "La simulación no activa la regla ni guarda movimientos.", 14, cristal.gris, false);
            accionPagina(ficha, "Simular antes de guardar", false, () -> {
                try {
                    Registro.ResultadoSimulacionAlias r = Registro.simularAlias(this,
                        new Registro.Alias(anterior == null ? null : anterior.id, palabra.getText().toString(),
                            ((Registro.Opcion) categoria.getSelectedItem()).id, ((Registro.Opcion) cuenta.getSelectedItem()).id),
                        ejemplo.getText().toString());
                    String resultado = r.regla == null ? "No coincide con una regla aplicable." :
                        ("borrador".equals(r.estado) ? "Se aplicaría este borrador." : "Gana otra regla: " + r.regla.palabra + ".")
                        + "\nCategoría: " + nombreOpcion(categorias, r.regla.categoria)
                        + " · Cuenta: " + nombreOpcion(cuentas, r.regla.cuenta) + ".";
                    salida.setText(resultado + " No se guardó nada.");
                } catch (IllegalArgumentException error) { salida.setText(error.getMessage()); }
            });
        }
        AlertDialog.Builder formulario = new DialogoPrivado().setTitle("Sugerir datos desde el aviso")
            .setView(envolver(ficha)).setNegativeButton("Cancelar", (d, w) -> verAlias()).setPositiveButton("Guardar", null);
        if (anterior != null) formulario.setNeutralButton("Quitar regla", (d, w) ->
            new DialogoPrivado().setTitle("¿Quitar la regla «" + anterior.palabra + "»?")
                .setNegativeButton("Cancelar", (x, y) -> verAlias())
                .setPositiveButton("Quitar", (x, y) -> {
                    Registro.quitarAlias(this, anterior.id);
                    verAlias();
                }).show());
        AlertDialog ventana = formulario.show();
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                Registro.guardarAlias(this, new Registro.Alias(anterior == null ? null : anterior.id,
                    palabra.getText().toString(), ((Registro.Opcion) categoria.getSelectedItem()).id,
                    ((Registro.Opcion) cuenta.getSelectedItem()).id));
                ventana.dismiss();
                verAlias();
            } catch (android.database.sqlite.SQLiteConstraintException error) {
                palabra.setError("Ya hay una regla con esa palabra");
            } catch (IllegalArgumentException error) {
                palabra.setError(error.getMessage());
            }
        });
    }

    private static String nombreOpcion(ArrayList<Registro.Opcion> opciones, String id) {
        if (id != null) for (Registro.Opcion opcion : opciones) if (id.equals(opcion.id)) return opcion.nombre;
        return "Ninguna";
    }

    private void explicarSugerencia(LinearLayout ficha, Registro.SugerenciaAsistente sugerencia, boolean categoriaElegida) {
        if (!esReview()) return;
        String cuenta = sugerencia.origen == null && sugerencia.destino == null
            ? "Cuenta: no hubo coincidencia única." : "Cuenta: coincidencia única con la mención y tus cuentas activas.";
        String categoria = !categoriaElegida || sugerencia.fuenteCategoria == null
            ? "Categoría: queda por elegir." : "Categoría: " + sugerencia.fuenteCategoria;
        texto(ficha, "Sugerencia inicial, editable. Monto: importe reconocido localmente de la frase. "
            + cuenta + " " + categoria, 13, cristal.gris, false);
    }

    private void revisarAvisos() {
        LinearLayout ficha = campos();
        JSONArray lista = Registro.listaMes(this, mesSeleccionado);
        AlertDialog ventana = new DialogoPrivado().setTitle("Avisos pendientes · " + mesSeleccionado)
            .setView(envolver(ficha)).setNegativeButton("Cerrar", null).create();
        for (int i = 0; i < lista.length(); i++) {
            JSONObject d = lista.optJSONObject(i);
            String canal = d.optString("origen");
            if ("completo".equals(d.optString("estado")) || canal.isEmpty() || "Manual".equals(canal)) continue;
            LinearLayout tarjeta = panel(ficha);
            texto(tarjeta, etiquetaAviso(d), 16, cristal.tinta, true);
            String id = d.optString("id");
            boolean hayDuplicados = !Registro.duplicados(this, id).isEmpty();
            tarjeta.addView(accion(hayDuplicados ? "Comparar posibles duplicados" : "Confirmar datos", true, () -> {
                ventana.dismiss();
                if (hayDuplicados) compararDuplicados(d);
                else confirmarAviso(d);
            }));
            if (hayDuplicados) tarjeta.addView(accion("Confirmar datos", false, () -> {
                ventana.dismiss();
                confirmarAviso(d);
            }));
        }
        if (ficha.getChildCount() == 0) texto(ficha, "No quedan avisos pendientes en este mes.", 15, cristal.gris, false);
        ventana.show();
    }

    private String etiquetaAviso(JSONObject item) {
        String banco = item.optString("banco");
        if (banco.isEmpty()) banco = item.optString("bancoReportante");
        String hora = java.time.Instant.ofEpochMilli(item.optLong("fecha"))
            .atZone(Registro.BOGOTA).format(DateTimeFormatter.ofPattern("HH:mm"));
        return tipoVisible(item) + " · " + dinero(new BigDecimal(item.optString("monto")), item.optString("moneda", CatalogoLocal.COP))
            + "\n" + banco + " · " + item.optString("origen") + " · " + hora;
    }

    private void confirmarAviso(JSONObject item) {
        LinearLayout ficha = campos();
        texto(ficha, etiquetaAviso(item), 17, cristal.tinta, true);
        boolean ingreso = item.optBoolean("ingreso");
        ArrayList<Registro.Opcion> cuentas = Registro.cuentas(this);
        cuentas.removeIf(c -> !c.moneda.equals(item.optString("moneda", CatalogoLocal.COP)));
        cuentas.add(0, new Registro.Opcion(null, "Elige una cuenta"));
        ArrayList<Registro.Opcion> categorias = Registro.categorias(this, ingreso ? "ingreso" : "gasto", item.optString("categoriaId"));
        categorias.add(0, new Registro.Opcion(null, "Elige una categoría"));
        Spinner cuenta = selector(ficha, ingreso ? "Cuenta destino" : "Cuenta origen", cuentas,
            indiceOpcion(cuentas, item.optString(ingreso ? "cuentaDestinoId" : "cuentaOrigenId")));
        Spinner categoria = selectorCategoria(ficha, "Categoría", categorias, indiceOpcion(categorias, item.optString("categoriaId")));
        String comercio = item.optString("comercio");
        if (!comercio.isEmpty()) texto(ficha, "Comercio · " + comercio, 15, cristal.tinta, true);
        if (Movimiento.plataforma(comercio)) {
            if (ingreso) ficha.addView(accion("Ganancia como conductor o repartidor", false,
                () -> categoria.setSelection(indiceOpcion(categorias, "ingresos_plataforma"))));
            else {
                ficha.addView(accion("Pasajero · Transporte", false,
                    () -> categoria.setSelection(indiceOpcion(categorias, "transporte"))));
                ficha.addView(accion("Comida o domicilio", false,
                    () -> categoria.setSelection(indiceOpcion(categorias, "domicilios_app"))));
            }
        }
        boolean comercioPse = "PSE".equals(item.optString("medio")) && comercio.isEmpty();
        EditText motivo = campo(ficha, comercioPse ? "Comercio o servicio pagado por PSE"
            : "Motivo (opcional)", item.optString("motivo"), false);
        Borrador fechaAviso = new Borrador();
        fechaAviso.fecha = LocalDate.parse(item.optString("fechaCivil"));
        controlesFecha(ficha, fechaAviso);
        AlertDialog ventana = new DialogoPrivado().setTitle("Revisión rápida").setView(envolver(ficha))
            .setNegativeButton("Volver", (d, w) -> revisarAvisos()).setPositiveButton("Confirmar", null).show();
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String idCuenta = ((Registro.Opcion) cuenta.getSelectedItem()).id;
            String idCategoria = ((Registro.Opcion) categoria.getSelectedItem()).id;
            if (idCuenta == null || idCategoria == null) {
                Toast.makeText(this, "Elige una cuenta y una categoría.", Toast.LENGTH_SHORT).show();
                return;
            }
            LocalDate fecha = fechaAviso.fecha;
            String otroId = item.optString(ingreso ? "cuentaOrigenId" : "cuentaDestinoId");
            String otra = otroId.isEmpty() ? null : otroId;
            String tipo = ingreso ? "ingreso" : "gasto";
            long monto = new BigDecimal(item.optString("monto")).movePointRight(2).longValueExact();
            String cupo = unirAvisos(avisoCupoMovimiento(fecha, tipo, monto, 0, ingreso ? otra : idCuenta,
                ingreso ? idCuenta : otra), ingreso ? "" : avisoFiscalSalida(fecha, monto, idCuenta));
            Runnable confirmar = () -> {
                try {
                    Registro.actualizarManual(this, item.optString("id"), ingreso ? "ingreso" : "gasto", fecha,
                        new BigDecimal(item.optString("monto")).movePointRight(2).longValueExact(),
                        ingreso ? otra : idCuenta, ingreso ? idCuenta : otra, idCategoria,
                        motivo.getText().toString().trim(), "completo", null, 0, null, null, item);
                } catch (android.database.sqlite.SQLiteException | IllegalStateException error) {
                    avisoModal("No se pudo confirmar", error instanceof SaludDatos.EdicionDesactualizada
                        ? "El movimiento cambió. Vuelve a abrir la revisión." : "Revisa las cuentas y vuelve a intentarlo.");
                    return;
                }
                ventana.dismiss();
                contenido.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM);
                revisarAvisos();
                if (!ingreso) avisoPresupuesto(fecha, idCategoria);
            };
            if (cupo.isEmpty()) confirmar.run();
            else new DialogoPrivado().setTitle("Cupo del depósito").setMessage(cupo)
                .setNegativeButton("Volver", null).setPositiveButton("Confirmar", (d, w) -> confirmar.run()).show();
        });
    }

    private void compararDuplicados(JSONObject original) {
        ArrayList<JSONObject> opciones = Registro.duplicados(this, original.optString("id"));
        if (opciones.isEmpty()) {
            avisoModal("Sin coincidencias", "El aviso no tiene sugerencias de duplicado pendientes.");
            return;
        }
        String[] etiquetas = new String[opciones.size()];
        for (int i = 0; i < opciones.size(); i++) etiquetas[i] = etiquetaAviso(opciones.get(i));
        new DialogoPrivado().setTitle("Posibles duplicados").setItems(etiquetas,
            (d, i) -> decidirDuplicado(original, opciones.get(i))).setNegativeButton("Cerrar", null).show();
    }

    private void mostrarOpcionDuplicada(LinearLayout ficha, JSONObject item, String titulo) {
        LinearLayout tarjeta = panel(ficha);
        texto(tarjeta, titulo + " · " + estadoVisible(item), 16, cristal.tinta, true);
        texto(tarjeta, etiquetaAviso(item), 15, cristal.tinta, false);
        texto(tarjeta, cuentaVisible(item, !item.optBoolean("ingreso"))
            + " · " + item.optString("categoria", "Sin categoría"), 14, cristal.gris, false);
        if (!item.optString("motivo").isEmpty()) {
            texto(tarjeta, item.optString("motivo"), 14, cristal.gris, false);
        }
    }

    private void decidirDuplicado(JSONObject uno, JSONObject otro) {
        LinearLayout ficha = campos();
        mostrarOpcionDuplicada(ficha, uno, "Aviso 1");
        mostrarOpcionDuplicada(ficha, otro, "Aviso 2");
        texto(ficha, "Si son el mismo pago, elige cuál conservar. Solo contarán su monto y sus datos.",
            15, cristal.gris, false);
        new DialogoPrivado().setTitle("¿Es el mismo pago?").setView(envolver(ficha))
            .setNegativeButton("Cancelar", null).setNeutralButton("Son distintos", (d, w) ->
                Registro.descartarDuplicado(this, uno.optString("id"), otro.optString("id")))
            .setPositiveButton("Elegir cuál conservar", (d, w) -> new DialogoPrivado()
                .setTitle("Fusionar y conservar")
                .setItems(new String[]{"Conservar aviso 1", "Conservar aviso 2"}, (x, indice) -> {
                    JSONObject mantener = indice == 0 ? uno : otro;
                    JSONObject unir = indice == 0 ? otro : uno;
                    try {
                        Registro.fusionar(this, mantener.optString("id"), unir.optString("id"));
                        detalleMovimiento(Registro.detalle(this, mantener.optString("id")));
                    } catch (IllegalArgumentException error) {
                        avisoModal("No se pudo fusionar", error.getMessage());
                    } catch (IllegalStateException | android.database.sqlite.SQLiteException error) {
                        avisoModal("No se pudo fusionar", "Abre de nuevo el aviso para ver si la sugerencia sigue disponible.");
                    }
                }).setNegativeButton("Cancelar", null).show()).show();
    }

    private void avisoModal(String titulo, String mensaje) {
        new DialogoPrivado()
            .setTitle(titulo)
            .setMessage(mensaje)
            .setPositiveButton("Aceptar", null)
            .show();
    }

    private void mostrarConTransicion() {
        contenido.animate().cancel();
        mostrar();
        if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
            contenido.setAlpha(.86f);
            contenido.animate().alpha(1f).setDuration(160).start();
        }
    }

    private void actualizarMovimientos() {
        if (!cursoresHistorial.isEmpty()) cursoresHistorial.clear();
        if (paginaActual == Pagina.HISTORIAL_CUENTA) {
            restaurarPagina(Pagina.HISTORIAL_CUENTA, idDetalle);
            return;
        }
        mostrar();
        if (paginaActual == Pagina.RECURRENCIAS) mostrarRecurrencias();
    }

    private void mostrar() {
        contenido.removeAllViews();
        if (!CatalogoLocal.COP.equals(monedaSeleccionada) && !CatalogoLocal.monedas(this).contains(monedaSeleccionada)) {
            monedaSeleccionada = CatalogoLocal.COP;
            filtroBanco = "";
        }
        Registro.ResumenMensual resumenMes = Registro.resumenMensual(this, mesSeleccionado, monedaSeleccionada);
        cargarActividad();
        TreeSet<String> entidades = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (int i = 0; i < datosActividad.length(); i++) {
            JSONObject item = datosActividad.optJSONObject(i);
            for (String campo : new String[]{"banco", "bancoOrigen", "bancoDestino", "bancoReportante"}) {
                String entidad = item.optString(campo);
                if (!entidad.isEmpty()) entidades.add(entidad);
            }
        }
        if (!filtroBanco.isEmpty() && !entidades.contains(filtroBanco)) filtroBanco = "";

        encabezadoPortada();
        if (!cristal.moderna) barraAsistente();
        String nombreMes = mesSeleccionado.format(DateTimeFormatter.ofPattern("MMMM uuuu", COLOMBIA));
        presentarBalance(resumenMes, nombreMes);
        if (cristal.moderna) sugerenciasPortada();
        disponibilidadPortada();
        totalCuentas();
        adelantoGastos(resumenMes.gastosCent);
        encabezadoActividad(entidades, resumenMes.pendientes);
        filtroActividad();
        representarActividad();
    }

    private static final String[] PERIODOS_ACTIVIDAD = {"Hoy", "Esta semana", "Este mes", "Todo", "Rango personalizado"};

    private LocalDate[] fechasActividad() {
        LocalDate hoy = hoyAsistente();
        switch (periodoActividad) {
            case 0: return new LocalDate[]{hoy, hoy};
            case 1:
                LocalDate lunes = hoy.minusDays(hoy.getDayOfWeek().getValue() - 1L);
                return new LocalDate[]{lunes, lunes.plusDays(6)};
            case 3: return new LocalDate[]{null, null};
            case 4: return new LocalDate[]{desdeActividad, hastaActividad};
            default: return new LocalDate[]{mesSeleccionado.atDay(1), mesSeleccionado.atEndOfMonth()};
        }
    }

    private void cargarActividad() {
        LocalDate[] fechas = fechasActividad();
        datosActividad = Registro.listaActividad(this, fechas[0], fechas[1], monedaSeleccionada);
    }

    private void filtroActividad() {
        LinearLayout controles = tarjetaPagina(contenido, 8);
        controles.setBackground(cristal.superficieAsistente(false));
        EditText consulta = campo(controles, "Buscar motivo, comercio, cuenta, categoría o etiqueta", consultaActividad, false);
        consulta.setContentDescription("Buscar en movimientos");
        consulta.setTextColor(cristal.tinta);
        consulta.setHintTextColor(cristal.gris);
        consulta.setSingleLine(true);
        consulta.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence texto, int inicio, int total, int despues) {}
            @Override public void onTextChanged(CharSequence texto, int inicio, int anterior, int total) {
                consultaActividad = texto.toString();
                temporizadorActividad.removeCallbacks(busquedaDiferida);
                temporizadorActividad.postDelayed(busquedaDiferida, 250L);
            }
            @Override public void afterTextChanged(android.text.Editable texto) {}
        });
        botonPeriodoActividad = accion(periodoVisible(), false, () -> new DialogoPrivado().setTitle("Fechas de actividad")
            .setSingleChoiceItems(PERIODOS_ACTIVIDAD, periodoActividad, (d, i) -> {
                d.dismiss();
                if (i == 4) {
                    seleccionarFecha(desdeActividad == null ? mesSeleccionado.atDay(1) : desdeActividad,
                        "Desde", inicio -> seleccionarFecha(hastaActividad == null || hastaActividad.isBefore(inicio)
                            ? inicio : hastaActividad, "Hasta", fin -> {
                                if (fin.isBefore(inicio)) {
                                    avisoModal("Revisa el rango", "La fecha final debe ser igual o posterior a la inicial.");
                                    return;
                                }
                                desdeActividad = inicio;
                                hastaActividad = fin;
                                cambiarPeriodoActividad(4);
                            }));
                } else cambiarPeriodoActividad(i);
            }).setNegativeButton("Cerrar", null).show());
        controles.addView(botonPeriodoActividad, new LinearLayout.LayoutParams(-1, -2));
        if (esReview()) {
            Button filtro = accion(CONTEXTOS.get(filtroContexto) + " ▾", false, () -> {});
            filtro.setOnClickListener(v -> new DialogoPrivado().setTitle("Filtrar por Trabajo o Personal")
                .setSingleChoiceItems(CONTEXTOS.toArray(new String[0]), filtroContexto, (d, i) -> {
                    filtroContexto = i;
                    filtro.setText(CONTEXTOS.get(i) + " ▾");
                    d.dismiss();
                    representarActividad();
                }).setNegativeButton("Cerrar", null).show());
            controles.addView(filtro, new LinearLayout.LayoutParams(-1, -2));
        }
        resultadosActividad = campos();
        contenido.addView(resultadosActividad, new LinearLayout.LayoutParams(-1, -2));
    }

    private void cambiarPeriodoActividad(int periodo) {
        periodoActividad = periodo;
        filtroBanco = "";
        mostrar();
    }

    private String periodoVisible() {
        return periodoActividad == 4 ? desdeActividad + " a " + hastaActividad + " ▾"
            : PERIODOS_ACTIVIDAD[periodoActividad] + " ▾";
    }

    private void representarActividad() {
        if (resultadosActividad == null || datosActividad == null) return;
        String consulta = consultaActividad.trim();
        ArrayList<JSONObject> visibles = new ArrayList<>();
        boolean porEdad = esReview() && filtroTipo == 3;
        LocalDate hoyEdad = hoyAsistente();
        for (int i = 0; i < datosActividad.length(); i++) {
            JSONObject item = datosActividad.optJSONObject(i);
            if (!filtroBanco.isEmpty() && !incluyeBanco(item, filtroBanco)) continue;
            boolean pendiente = !"completo".equals(item.optString("estado"));
            if ((filtroTipo == 1 && !item.optBoolean("ingreso"))
                    || (filtroTipo == 2 && !"gasto".equals(item.optString("tipo")))
                    || (filtroTipo == 3 && !pendiente)) continue;
            if (esReview() && !OrganizacionMovimiento.coincide(item.optString("contextoPersonal"), filtroContexto)) continue;
            if (!consulta.isEmpty() && !buscarMovimiento(item, consulta)) continue;
            if (porEdad && !AntiguedadPendiente.coincide(
                    LocalDate.parse(item.optString("fechaCivil")), hoyEdad, filtroEdadPendiente)) continue;
            visibles.add(item);
        }
        resultadosActividad.removeAllViews();
        if (porEdad) {
            java.util.Comparator<JSONObject> porFecha = java.util.Comparator
                .comparing((JSONObject item) -> item.optString("fechaCivil"))
                .thenComparingLong(item -> item.optLong("fecha")).thenComparing(item -> item.optString("id"));
            visibles.sort(pendientesAntiguosPrimero ? porFecha : porFecha.reversed());
            String[] edades = {"Cualquier antigüedad", "0 a 6 días", "7 a 29 días", "30 días o más", "Fecha futura"};
            accionPagina(resultadosActividad, edades[filtroEdadPendiente] + " ▾", false, () ->
                new DialogoPrivado().setTitle("Antigüedad según la fecha del movimiento")
                    .setSingleChoiceItems(edades, filtroEdadPendiente, (d, i) -> {
                        filtroEdadPendiente = i;
                        d.dismiss();
                        representarActividad();
                    }).setNegativeButton("Cerrar", null).show());
            accionPagina(resultadosActividad, pendientesAntiguosPrimero ? "Más antiguos primero" : "Más recientes primero",
                false, () -> { pendientesAntiguosPrimero = !pendientesAntiguosPrimero; representarActividad(); });
        }
        if (visibles.isEmpty()) {
            LinearLayout tarjeta = tarjetaPagina(resultadosActividad, 14);
            texto(tarjeta, "Sin movimientos para esta búsqueda", 16, cristal.tinta, true);
            return;
        }
        DateTimeFormatter formato = DateTimeFormatter.ofPattern("EEE d 'de' MMMM", COLOMBIA);
        String diaAnterior = "";
        LinearLayout grupo = null;
        for (JSONObject item : visibles) {
            String dia = item.optString("fechaCivil");
            if (!dia.equals(diaAnterior)) {
                TextView etiqueta = texto(resultadosActividad, capitalizar(LocalDate.parse(dia).format(formato)),
                    13, cristal.gris, true);
                etiqueta.setAccessibilityHeading(true);
                grupo = tarjetaPagina(resultadosActividad, 4);
                diaAnterior = dia;
            } else separador(grupo);
            movimiento(grupo, item);
        }
    }

    static boolean buscarMovimiento(JSONObject item, String consulta) {
        if (consulta.startsWith("#")) return Etiquetas.coincide(item.optString("etiquetas"), consulta);
        consulta = Movimiento.normalizarAlias(consulta);
        String original = Movimiento.normalizar(String.join(" ", item.optString("motivo"), item.optString("comercio"),
            item.optString("cuentaOrigen"), item.optString("cuentaDestino"), item.optString("banco"),
            item.optString("bancoOrigen"), item.optString("bancoDestino"), item.optString("bancoReportante"),
            item.optString("categoria"), item.optString("etiquetas")));
        String sinCambios = Movimiento.normalizarAlias(original);
        String normal = Movimiento.normalizarAlias(NormalizadorEntidades.menciones(original));
        String buscada = Movimiento.normalizarAlias(NormalizadorEntidades.menciones(Movimiento.normalizar(consulta)));
        return contienePalabras(sinCambios, consulta) || contienePalabras(normal, buscada);
    }

    private static boolean contienePalabras(String datos, String consulta) {
        for (String parte : consulta.split(" ")) if (!datos.contains(parte)) return false;
        return true;
    }

    private View navegacionPortada(Pagina seleccion) {
        LinearLayout marco = campos();
        int margen = margenPortada();
        boolean ampliada = accesosEnColumna();
        if (cristal.moderna) {
            marco.setPadding(margen, dp(4), margen, dp(6));
            marco.setClipChildren(false);
            marco.setClipToPadding(false);
            if (seleccion == Pagina.INICIO) {
                LinearLayout.LayoutParams espacio = new LinearLayout.LayoutParams(-1, -2);
                espacio.bottomMargin = dp(6);
                marco.addView(barraFlotante(), espacio);
            }
        } else {
            marco.setBackgroundColor(cristal.superficie);
            separador(marco);
            if (ampliada) {
                Button agregar = accion("+  Añadir movimiento", true, this::nuevo);
                LinearLayout.LayoutParams espacio = new LinearLayout.LayoutParams(-1, -2);
                espacio.setMargins(margen, dp(7), margen, 0);
                marco.addView(agregar, espacio);
            }
        }
        boolean experimentar = vidrioExperimental();
        LinearLayout barra;
        if (experimentar) {
            barra = new BarraVidrio(this,cristal);
            // Aprovecha el ancho a tamaño de teléfono, con celdas reales accesibles y sin un segundo resaltado.
            marco.setPadding(Math.min(margen,dp(12)),dp(4),Math.min(margen,dp(12)),dp(6));
            barra.setPadding(dp(4),dp(5),dp(4),dp(5));
            barra.setGravity(Gravity.CENTER_VERTICAL);
            marco.addView(barra,new LinearLayout.LayoutParams(-1,-2));
        } else {
            barra = fila(marco);
            if (cristal.moderna) {
                barra.setBackground(cristal.superficieAsistente(false));
                barra.setPadding(dp(8), dp(5), dp(8), dp(5));
                barra.setGravity(Gravity.CENTER_VERTICAL);
            } else barra.setPadding(margen / 2, dp(6), margen / 2, dp(4));
        }

        colocarDestino(barra, "Inicio", IconoPortada.Tipo.INICIO, seleccion == Pagina.INICIO, () -> {
            if (paginaActual != Pagina.INICIO) navegarA(this::volverInicio);
            else if (android.animation.ValueAnimator.areAnimatorsEnabled()) pantalla.smoothScrollTo(0, 0);
            else pantalla.scrollTo(0, 0);
        });
        colocarDestino(barra, "Cuentas", IconoPortada.Tipo.FONDOS, seleccion == Pagina.CUENTAS, () -> {
            if (paginaActual != Pagina.CUENTAS) navegarA(this::mostrarCuentas);
        });
        if (!ampliada && !cristal.moderna) {
            LinearLayout centro = columna(barra);
            centro.setGravity(Gravity.CENTER);
            ImageView agregar = accesoConIcono(IconoPortada.Tipo.SUMAR, "Añadir movimiento",
                cristal.sobrePrimario, 54, this::nuevo);
            agregar.setBackground(cristal.botonSolido(27, cristal.primario));
            centro.addView(agregar);
        }
        colocarDestino(barra, "Reportes", IconoPortada.Tipo.REPORTES, seleccion == Pagina.REPORTES, () -> {
            if (paginaActual != Pagina.REPORTES) navegarA(() -> mostrarReportes(mesSeleccionado));
        });
        if (cristal.moderna && esReview()) {
            colocarDestino(barra, "Presupuestos", IconoPortada.Tipo.PRESUPUESTO, seleccion == Pagina.PRESUPUESTOS, () -> {
                if (paginaActual != Pagina.PRESUPUESTOS) navegarA(this::verPresupuestos);
            });
        }
        colocarDestino(barra, "Ajustes", IconoPortada.Tipo.AJUSTES, seleccion == Pagina.AJUSTES, () -> {
            if (paginaActual != Pagina.AJUSTES) navegarA(this::ajustes);
        });
        return marco;
    }

    private void navegarA(Runnable destino) {
        volverACuenta = "";
        volverAHistorial = "";
        volverALista = "";
        destino.run();
    }

    private boolean esReview() {
        return CanalApp.esReview(this);
    }

    private void colocarDestino(LinearLayout fila, String nombre, IconoPortada.Tipo icono,
                                 boolean seleccionado, Runnable accion) {
        LinearLayout celda = new LinearLayout(this);
        celda.setOrientation(LinearLayout.VERTICAL);
        celda.setGravity(Gravity.CENTER);
        celda.setMinimumHeight(dp(52));
        BarraVidrio vidrio = fila instanceof BarraVidrio?(BarraVidrio)fila:null;
        int lado = vidrio==null?3:1;
        celda.setPadding(dp(lado),dp(6),dp(lado),dp(6));
        int tono = vidrio==null?(seleccionado?cristal.verde:cristal.gris):vidrio.tono(seleccionado);
        celda.addView(icono(icono,tono,21));
        if (vidrio != null) {
            EtiquetaDestino etiqueta = new EtiquetaDestino(this,nombre,tono,seleccionado);
            celda.addView(etiqueta,new LinearLayout.LayoutParams(-1,-2));
        } else {
            TextView etiqueta = texto(celda,nombre,12,tono,seleccionado);
            etiqueta.setGravity(Gravity.CENTER);
            etiqueta.setPadding(0,dp(3),0,0);
            etiqueta.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            etiqueta.setMaxLines(1);
            etiqueta.setEllipsize(android.text.TextUtils.TruncateAt.END);
            if (cristal.moderna && esReview() && accesosEnColumna()) etiqueta.setVisibility(View.GONE);
        }
        activarAcceso(celda,nombre,seleccionado,accion);
        if (vidrio != null) {
            celda.setBackground(vidrio.tocar());
            celda.setDefaultFocusHighlightEnabled(false);
            celda.setForeground(vidrio.marcoFoco());
        }
        celda.setTooltipText(nombre);
        float peso = vidrio==null && cristal.moderna && icono == IconoPortada.Tipo.PRESUPUESTO ? 1.36f : 1f;
        LinearLayout.LayoutParams espacio = new LinearLayout.LayoutParams(0,-2,peso);
        if (cristal.moderna) {
            espacio.leftMargin=dp(vidrio==null?2:1);
            espacio.rightMargin=dp(vidrio==null?2:1);
        }
        fila.addView(celda, espacio);
    }

    private int margenPortada() {
        int ancho = getResources().getConfiguration().screenWidthDp;
        return dp(Math.max(18, (ancho - 560) / 2));
    }

    private boolean accesosEnColumna() {
        android.content.res.Configuration configuracion = getResources().getConfiguration();
        return configuracion.screenWidthDp < 330 || configuracion.fontScale >= 1.4f;
    }

    private ImageView icono(IconoPortada.Tipo tipo, int color, int tamano) {
        ImageView imagen = new ImageView(this);
        imagen.setImageDrawable(new IconoPortada(tipo, color));
        imagen.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        imagen.setLayoutParams(new LinearLayout.LayoutParams(dp(tamano), dp(tamano)));
        return imagen;
    }

    private void activarAcceso(View vista, String nombre, boolean seleccionado, Runnable accion) {
        vista.setContentDescription(nombre);
        vista.setSelected(seleccionado);
        vista.setFocusable(true);
        vista.setBackground(cristal.acceso(seleccionado));
        vista.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View view,
                    android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(view, info);
                info.setClassName(Button.class.getName());
            }
        });
        vista.setOnClickListener(v -> accion.run());
        cristal.tacto(vista);
    }

    private LinearLayout marcoPagina(Pagina pagina, String id, String titulo) {
        if (paginaActual == Pagina.INICIO && pantalla.isLaidOut()) posicionInicio = pantalla.getScrollY();
        else if (paginaActual == Pagina.AJUSTES && lectura != null) posicionAjustes = lectura.getScrollY();
        if (listaDirectorio != null) posicionDirectorio = listaDirectorio.getFirstVisiblePosition();
        listaDirectorio = null;
        paginaActual = pagina;
        idDetalle = id;
        if (pagina != Pagina.REGISTRO) {
            registroEnPantalla = null;
            montoEnPantalla = null;
        }
        int margen = margenPortada();
        LinearLayout marco = new LinearLayout(this);
        marco.setOrientation(LinearLayout.VERTICAL);
        marco.setAccessibilityPaneTitle(titulo);

        LinearLayout encabezado = fila(marco);
        encabezado.setPadding(margen, dp(8), margen, dp(8));
        ImageView atras = icono(IconoPortada.Tipo.VOLVER, cristal.verde, 24);
        atras.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        atras.setPadding(dp(12), dp(12), dp(12), dp(12));
        atras.setTooltipText("Volver");
        activarAcceso(atras, "Volver", false, this::volver);
        encabezado.addView(atras, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout tituloPagina = columna(encabezado);
        tituloPagina.setPadding(dp(10), 0, 0, 0);
        texto(tituloPagina, titulo, 24, cristal.tinta, true).setAccessibilityHeading(true);
        separador(marco);
        return marco;
    }

    private void mostrarPagina(Pagina pagina, String id, String titulo, LinearLayout ficha) {
        LinearLayout marco = marcoPagina(pagina, id, titulo);
        int margen = margenPortada();
        if (pagina == Pagina.APOYO) {
            int ancho = getResources().getConfiguration().screenWidthDp;
            margen = dp(Math.max(18, (ancho - 840) / 2));
        }
        ficha.setPadding(margen, dp(12), margen, dp(24));
        lectura = envolver(ficha);
        marco.addView(lectura, new LinearLayout.LayoutParams(-1, 0, 1));
        Pagina destino = destinoNavegacion(pagina);
        if (cristal.moderna && destino != null) {
            marco.addView(navegacionPortada(destino), new LinearLayout.LayoutParams(-1, -2));
        }
        presentarLienzo(cristal.pagina(marco));
        if (cristal.moderna) AnimacionesIos.cambiarPagina(lectura);
        if (pagina == Pagina.AJUSTES && posicionAjustes > 0) {
            ScrollView ajustes = lectura;
            ajustes.post(() -> ajustes.scrollTo(0, posicionAjustes));
        }
    }

    private Pagina destinoNavegacion(Pagina pagina) {
        switch (pagina) {
            case CUENTAS: case REPORTES: case AJUSTES: case PRESUPUESTOS:
                return pagina;
            case CUENTA: case HISTORIAL_CUENTA:
                return esReview() ? Pagina.CUENTAS : null;
            case HERRAMIENTAS: case COMPROMISOS: case COMPROMISO: case ALCANCIAS:
            case ASISTENTE: case ETIQUETAS: case RECURRENCIAS: case COLECCIONES: case COLECCION:
                return esReview() ? Pagina.INICIO : null;
            case APP: case DIRECTORIO: case APOYO:
                return esReview() ? Pagina.AJUSTES : null;
            default:
                return null;
        }
    }

    private void separador(LinearLayout contenedor) {
        View linea = new View(this);
        linea.setBackgroundColor(cristal.separador());
        contenedor.addView(linea, new LinearLayout.LayoutParams(-1, dp(1)));
    }

    private LinearLayout tarjetaPagina(LinearLayout padre, int relleno) {
        LinearLayout tarjeta = new LinearLayout(this);
        tarjeta.setOrientation(LinearLayout.VERTICAL);
        tarjeta.setBackground(cristal.tarjetaLectura());
        int espacio = dp(relleno);
        tarjeta.setPadding(espacio, espacio, espacio, espacio);
        LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(-1, -2);
        parametros.bottomMargin = dp(12);
        padre.addView(tarjeta, parametros);
        return tarjeta;
    }

    private LinearLayout grupoAjustes(LinearLayout ficha, String titulo) {
        TextView seccion = texto(ficha, titulo, 14, cristal.gris, true);
        seccion.setPadding(dp(8), dp(4), dp(8), dp(8));
        seccion.setAccessibilityHeading(true);
        return tarjetaPagina(ficha, 4);
    }

    private void enlaceAjustes(LinearLayout grupo, String titulo, String estado, Runnable abrir) {
        if (grupo.getChildCount() > 0) separador(grupo);
        LinearLayout opcion = fila(grupo);
        opcion.setMinimumHeight(dp(52));
        opcion.setPadding(dp(12), dp(6), dp(8), dp(6));
        LinearLayout rotulo = columna(opcion);
        texto(rotulo, titulo, 16, cristal.tinta, true)
            .setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        if (estado != null) {
            texto(rotulo, estado, 13, cristal.gris, false)
                .setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        opcion.addView(icono(IconoPortada.Tipo.AVANZAR, cristal.verde, 20));
        activarAcceso(opcion, estado == null ? titulo : titulo + ". " + estado, false, abrir);
    }

    private void accionPagina(LinearLayout ficha, String titulo, boolean principal, Runnable abrir) {
        LinearLayout.LayoutParams espacio = new LinearLayout.LayoutParams(-1, -2);
        espacio.topMargin = dp(8);
        ficha.addView(accion(titulo, principal, abrir), espacio);
    }

    private ImageView accesoConIcono(IconoPortada.Tipo tipo, String nombre, int tono, int tamano, Runnable abrir) {
        ImageView imagen = icono(tipo, tono, tamano);
        imagen.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        imagen.setTooltipText(nombre);
        int relleno = dp((tamano - 22) / 2);
        imagen.setPadding(relleno, relleno, relleno, relleno);
        activarAcceso(imagen, nombre, false, abrir);
        return imagen;
    }

    private void barraAsistente() {
        LinearLayout tarjeta = tarjetaPagina(contenido, 6);
        tarjeta.setBackground(cristal.superficieAsistente(false));
        tarjeta.setElevation(dp(3));
        LinearLayout acciones = fila(tarjeta);
        EditText entrada = entradaAsistente(acciones);
        entradaPortada = entrada;
        if (mostrarMicrofono()) acciones.addView(accesoDictado(entrada, false));
        botonesAsistente(acciones, entrada, () -> enviarAsistente(entrada, false));
        Button chat = accion("Abrir asistente", false, this::chatAsistente);
        tarjeta.addView(chat, new LinearLayout.LayoutParams(-1, dp(48)));
    }

    private EditText entradaAsistente(LinearLayout fila) {
        EditText entrada = new EditText(this);
        entrada.setHint("Ej. 15k almuerzo en Nequi…");
        entrada.setContentDescription("Escribe un movimiento o una consulta");
        entrada.setTextSize(15);
        entrada.setTextColor(cristal.tinta);
        entrada.setHintTextColor(cristal.gris);
        entrada.setSingleLine(true);
        entrada.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);
        entrada.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(500)});
        entrada.setPadding(dp(10), 0, dp(4), 0);
        entrada.setBackgroundColor(Color.TRANSPARENT);
        fila.addView(entrada, new LinearLayout.LayoutParams(0, dp(48), 1));
        entrada.setText(borradorAsistente);
        entrada.setSelection(entrada.length());
        entrada.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                borradorAsistente = s.toString();
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        return entrada;
    }

    private void botonesAsistente(LinearLayout fila, EditText entrada, Runnable enviar) {
        Button enviarBoton = accion("↑", true, enviar);
        if (cristal.moderna) {
            enviarBoton.setBackground(cristal.boton(24, true));
            enviarBoton.setPadding(0, 0, 0, 0);
        }
        enviarBoton.setTextSize(23);
        enviarBoton.setContentDescription("Enviar al asistente");
        enviarBoton.setTooltipText("Enviar");
        LinearLayout.LayoutParams espacio = new LinearLayout.LayoutParams(dp(48), dp(48));
        espacio.leftMargin = dp(4);
        fila.addView(enviarBoton, espacio);
        entrada.setOnEditorActionListener((v, id, evento) -> {
            if (id != android.view.inputmethod.EditorInfo.IME_ACTION_SEND) return false;
            enviar.run();
            return true;
        });
    }

    private android.content.SharedPreferences preferenciasDictado() {
        return getSharedPreferences("dictado", MODE_PRIVATE);
    }

    private boolean mostrarMicrofono() {
        return esReview() && preferenciasDictado().getBoolean("activo", false) && DictadoLocal.disponible(this);
    }

    private View accesoDictado(EditText entrada, boolean conTexto) {
        String etiqueta = "Dictar";
        View control;
        if (conTexto) {
            Button boton = accion(etiqueta, false, () -> {});
            boton.setOnClickListener(v -> pulsarDictado(entrada, v));
            control = boton;
        } else {
            ImageView icono = accesoConIcono(IconoPortada.Tipo.MICROFONO, etiqueta, cristal.verde, 48, () -> {});
            icono.setBackground(cristal.boton(24, false));
            icono.setOnClickListener(v -> pulsarDictado(entrada, v));
            control = icono;
        }
        control.setContentDescription(etiqueta);
        control.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) {}

            @Override public void onViewDetachedFromWindow(View v) {
                if (controlDictado == v) dictado.cancelar();
            }
        });
        return control;
    }

    private void pulsarDictado(EditText entrada, View control) {
        if (!mostrarMicrofono()) return;
        if (dictado.activo()) {
            dictado.cancelar();
            return;
        }
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, REQ_MICROFONO);
            return;
        }
        controlDictado = control;
        etiquetaDictado(control, "Cancelar dictado", true);
        dictado.iniciar(this, new DictadoLocal.Eventos() {
            @Override public void listo() {
                Toast.makeText(Inicio.this, "Escuchando…", Toast.LENGTH_SHORT).show();
            }

            @Override public void texto(String frase) {
                if (!entrada.isAttachedToWindow() || !entrada.isShown()) return;
                String actual = entrada.getText().toString().trim();
                entrada.setText(actual.isEmpty() ? frase : actual + " " + frase);
                entrada.setSelection(entrada.length());
                if (CanalApp.esPruebas(Inicio.this)) herramientasSoporte().sugerirDictado(entrada, frase, actual);
                Toast.makeText(Inicio.this,
                    "Transcripción editable. Al enviarla, el asistente prepara una vista previa.", Toast.LENGTH_SHORT).show();
            }

            @Override public void error(String mensaje) {
                Toast.makeText(Inicio.this, mensaje, Toast.LENGTH_LONG).show();
            }

            @Override public void finalizado() {
                controlDictado = null;
                etiquetaDictado(control, "Dictar", false);
            }
        });
    }

    private void etiquetaDictado(View control, String etiqueta, boolean activo) {
        if (control instanceof Button) ((Button) control).setText(etiqueta);
        control.setSelected(activo);
        control.setContentDescription(etiqueta);
        control.setTooltipText(etiqueta);
    }

    @Override public void onRequestPermissionsResult(int solicitud, String[] permisos, int[] resultados) {
        super.onRequestPermissionsResult(solicitud, permisos, resultados);
        if (solicitud != REQ_MICROFONO || !esReview()) return;
        boolean concedido = resultados.length > 0 && resultados[0] == android.content.pm.PackageManager.PERMISSION_GRANTED;
        Toast.makeText(this, concedido ? "Pulsa el micrófono para dictar."
            : "Puedes escribir sin usar el micrófono.", Toast.LENGTH_LONG).show();
    }

    private void enviarAsistente(EditText entrada, boolean chat) {
        dictado.cancelar();
        String frase = entrada.getText().toString().trim();
        if (frase.isEmpty()) {
            entrada.setError("Escribe una frase primero");
            return;
        }
        android.view.inputmethod.InputMethodManager teclado = getSystemService(android.view.inputmethod.InputMethodManager.class);
        if (teclado != null) teclado.hideSoftInputFromWindow(entrada.getWindowToken(), 0);
        entrada.setText("");
        procesarEntradaAsistente(frase, chat, false);
    }

    private LocalDate hoyAsistente() {
        return LocalDate.now(Registro.BOGOTA);
    }

    private void procesarEntradaAsistente(String frase, boolean chat, boolean comprobante) {
        LocalDate hoy = hoyAsistente();
        BreBComprobante.Lectura breb = comprobante && CanalApp.esPruebas(this) ? BreBComprobante.revisar(frase) : null;
        String fraseOperacion = breb == null ? frase : breb.textoSinLlaves;
        AsistenteMonai.Consulta consulta = comprobante ? null : AsistenteMonai.consulta(frase);
        if (consulta != null) {
            responderAsistente(frase, consulta);
            return;
        }
        if (!comprobante && esReview() && AsistenteMonai.requiereAclaracionMonto(frase)) {
            AsistenteMonai.Interpretacion alternativa = AsistenteMonai.alternativaCienMilLucas(frase, hoy);
            String aclaracion = alternativa != null
                ? "«Cien mil lucas» mezcla dos escalas: podría significar $100.000 o $100.000.000 COP. "
                    + "No se guardó nada. Elige explícitamente $100.000 o edita la frase."
                : "La frase mezcla dos escalas monetarias. No se eligió ni guardó un importe; escribe el valor en cifras para aclararlo.";
            AlertDialog.Builder dialogo = new DialogoPrivado().setTitle("Aclara el monto")
                .setMessage(aclaracion).setNegativeButton("Editar frase", null);
            if (alternativa != null) dialogo.setPositiveButton("Usar $100.000", (d, w) ->
                confirmarAsistente(alternativa, frase, CatalogoLocal.COP));
            dialogo.show();
            return;
        }
        if (!comprobante) {
            List<AsistenteMonai.Parte> lote = AsistenteMonai.interpretarLote(frase, hoy);
            if (!lote.isEmpty()) {
                confirmarLote(lote);
                return;
            }
        }
        AsistenteMonai.Interpretacion lectura = AsistenteMonai.interpretar(fraseOperacion, hoy);
        Movimiento bancario = comprobante ? Movimiento.leer(fraseOperacion, "", breb != null && breb.entrada) : null;
        if (bancario != null && (lectura == null || lectura.tipo != AsistenteMonai.Tipo.TRANSFERENCIA
                || !esEntreCuentasAsistente(lectura, fraseOperacion))) {
            String cuenta = bancario.banco.isEmpty() ? bancario.bancoReportante : bancario.banco;
            AsistenteMonai.Tipo tipo = bancario.ingreso ? AsistenteMonai.Tipo.INGRESO : AsistenteMonai.Tipo.GASTO;
            lectura = AsistenteMonai.interpretarAviso(fraseOperacion, hoy, bancario.monto.movePointRight(2).longValueExact(), tipo,
                bancario.ingreso ? "" : cuenta, bancario.ingreso ? cuenta : "");
        }
        if (lectura != null) {
            // Do not reuse arbitrary OCR text as the movement description for Bre-B.
            if (breb != null) lectura = new AsistenteMonai.Interpretacion(lectura.montoCent,
                lectura.tipo, lectura.fecha, "Transferencia Bre-B", lectura.origen, lectura.destino);
            boolean ingresoBreB = breb != null && breb.entrada && bancario != null && bancario.ingreso
                && lectura.tipo == AsistenteMonai.Tipo.INGRESO;
            confirmarAsistente(lectura, fraseOperacion, comprobante ? CatalogoLocal.COP : monedaSeleccionada,
                ingresoBreB ? breb : null);
        } else if (comprobante) {
            revisarTextoComprobante(frase);
        } else if (chat) {
            agregarTurno(frase, "Prueba con «15k almuerzo», «Me pagaron 80 mil en Nequi» o «¿Cuánto gasté hoy?».");
            chatAsistente();
        } else {
            avisoModal("Revisa la frase", "Incluye un monto claro, como «15k almuerzo» o «12k + 3k mercado».");
        }
    }

    private boolean esEntreCuentasAsistente(AsistenteMonai.Interpretacion lectura, String frase) {
        Registro.SugerenciaAsistente sugerencia = Registro.sugerirAsistente(this, lectura, frase, CatalogoLocal.COP);
        return sugerencia.origen != null && sugerencia.destino != null && !sugerencia.origen.equals(sugerencia.destino);
    }

    private void revisarTextoComprobante(String textoLeido) {
        LinearLayout ficha = campos();
        texto(ficha, "Revisa el texto y deja un solo monto o escribe TOTAL antes del importe.", 14, cristal.gris, false);
        EditText entrada = campo(ficha, "Texto del comprobante", textoLeido, false);
        entrada.setMaxLines(8);
        AlertDialog.Builder builder = new DialogoPrivado().setTitle("Revisar comprobante").setView(envolver(ficha))
            .setNegativeButton("Cancelar", null).setPositiveButton("Detectar movimiento", null);
        if (!CanalApp.esPruebas(this) || BreBComprobante.revisar(textoLeido) == null) {
            builder.setNeutralButton("Importar aviso", (d, w) -> {
                String editado = entrada.getText().toString();
                if (CanalApp.esPruebas(this) && BreBComprobante.revisar(editado) != null) {
                    procesarEntradaAsistente(editado, false, true);
                } else importar(editado);
            });
        }
        AlertDialog dialogo = builder.show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String frase = entrada.getText().toString().trim();
            BreBComprobante.Lectura breb = CanalApp.esPruebas(this) ? BreBComprobante.revisar(frase) : null;
            String operacion = breb == null ? frase : breb.textoSinLlaves;
            Movimiento aviso = Movimiento.leer(operacion, "", breb != null && breb.entrada);
            boolean tieneAviso = aviso != null && AsistenteMonai.interpretarAviso(operacion, hoyAsistente(),
                aviso.monto.movePointRight(2).longValueExact(),
                aviso.ingreso ? AsistenteMonai.Tipo.INGRESO : AsistenteMonai.Tipo.GASTO, "", "") != null;
            if (!tieneAviso && AsistenteMonai.interpretar(operacion, hoyAsistente()) == null) {
                entrada.setError("Revisa el total y la fecha");
                return;
            }
            dialogo.dismiss();
            procesarEntradaAsistente(frase, false, true);
        });
    }

    private static final class FormularioLote {
        final AsistenteMonai.Interpretacion lectura;
        final Spinner origen;
        final Spinner destino;
        final Spinner categoria;
        final EditText motivo;
        final Borrador fecha;

        FormularioLote(AsistenteMonai.Interpretacion lectura, Spinner origen, Spinner destino, Spinner categoria,
                       EditText motivo, Borrador fecha) {
            this.lectura = lectura;
            this.origen = origen;
            this.destino = destino;
            this.categoria = categoria;
            this.motivo = motivo;
            this.fecha = fecha;
        }

        Registro.EntradaLote preparar() {
            String de = cuenta(origen), a = cuenta(destino);
            String cat = ((Registro.Opcion) categoria.getSelectedItem()).id;
            AsistenteMonai.Interpretacion editada = new AsistenteMonai.Interpretacion(lectura.montoCent,
                lectura.tipo, fecha.fecha, lectura.motivo, lectura.origen, lectura.destino);
            return new Registro.EntradaLote(editada, de, a, cat, motivo.getText().toString().trim());
        }

        private String cuenta(Spinner spinner) {
            return spinner == null ? null : ((Registro.Opcion) spinner.getSelectedItem()).id;
        }
    }

    private void confirmarLote(List<AsistenteMonai.Parte> lote) {
        String moneda = monedaSeleccionada;
        ArrayList<Registro.Opcion> cuentas = cuentasConFavoritas();
        cuentas.removeIf(c -> !moneda.equals(c.moneda));
        cuentas.add(0, new Registro.Opcion(null, "Sin asignar · Elegir cuenta"));
        ArrayList<FormularioLote> formularios = new ArrayList<>();
        LinearLayout ficha = campos();
        int n = 0;
        for (AsistenteMonai.Parte parte : lote) {
            AsistenteMonai.Interpretacion lectura = parte.lectura;
            Registro.SugerenciaAsistente sugerencia = Registro.sugerirAsistente(this, lectura, parte.texto, moneda);
            LinearLayout tarjeta = tarjetaPagina(ficha, 10);
            texto(tarjeta, ++n + " · " + lectura.tipo + " · "
                + saldoVisible(lectura.montoCent, moneda), 17, cristal.tinta, true);
            Borrador fecha = new Borrador();
            fecha.fecha = lectura.fecha;
            Spinner de = lectura.tipo == AsistenteMonai.Tipo.INGRESO ? null
                : selectorCuentaAsistente(tarjeta, "Cuenta de origen", cuentas, sugerencia.origen);
            Spinner a = lectura.tipo == AsistenteMonai.Tipo.GASTO ? null
                : selectorCuentaAsistente(tarjeta, "Cuenta de destino", cuentas, sugerencia.destino);
            ArrayList<Registro.Opcion> categorias = categoriasConVacio(lectura.tipo.id, sugerencia.categoria, "Sin categoría");
            Spinner categoria = selectorCategoria(tarjeta, "Categoría", categorias, indiceOpcion(categorias, sugerencia.categoria));
            explicarSugerencia(tarjeta, sugerencia, categoria.getSelectedItemPosition() > 0);
            EditText motivo = campo(tarjeta, "Motivo", sugerencia.motivo, false);
            controlesFecha(tarjeta, fecha);
            formularios.add(new FormularioLote(lectura, de, a, categoria, motivo, fecha));
        }
        AlertDialog dialogo = new DialogoPrivado().setTitle("Confirmar " + lote.size() + " movimientos")
            .setView(envolver(ficha)).setNegativeButton("Cancelar", null).setPositiveButton("Guardar todos", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            ArrayList<Registro.EntradaLote> entradas = new ArrayList<>();
            ArrayList<String> alertas = new ArrayList<>();
            for (FormularioLote formulario : formularios) {
                Registro.EntradaLote entrada = formulario.preparar();
                AsistenteMonai.Interpretacion lectura = entrada.lectura;
                if ((formulario.origen != null && entrada.origen == null)
                        || (formulario.destino != null && entrada.destino == null)
                        || (entrada.origen != null && entrada.origen.equals(entrada.destino))) {
                    avisoModal("Revisa las cuentas", "Selecciona una cuenta para cada movimiento y usa cuentas distintas en traslados.");
                    return;
                }
                if (Registro.mesCerrado(this, YearMonth.from(lectura.fecha))) {
                    avisoModal("Mes cerrado", "Reabre el mes desde Reportes antes de registrar sus movimientos.");
                    return;
                }
                String alerta = unirAvisos(avisoCupoMovimiento(lectura.fecha, lectura.tipo.id, lectura.montoCent, 0,
                    entrada.origen, entrada.destino), entrada.origen == null ? ""
                        : avisoFiscalSalida(lectura.fecha, lectura.montoCent, entrada.origen));
                if (!alerta.isEmpty() && !alertas.contains(alerta)) alertas.add(alerta);
                entradas.add(entrada);
            }
            Runnable guardar = () -> {
                try {
                    Registro.guardarLote(this, entradas);
                    if (CatalogoLocal.COP.equals(moneda)) for (Registro.EntradaLote entrada : entradas) {
                        if (entrada.lectura.tipo == AsistenteMonai.Tipo.GASTO)
                            avisoPresupuesto(entrada.lectura.fecha, entrada.categoria);
                    }
                    AsistenteMonai.Interpretacion ultima = entradas.get(entradas.size() - 1).lectura;
                    mesSeleccionado = YearMonth.from(ultima.fecha);
                    filtroBanco = "";
                    filtroTipo = 0;
                    dialogo.dismiss();
                    mostrar();
                    if (paginaActual == Pagina.ASISTENTE) chatAsistente();
                    Toast.makeText(this, entradas.size() + " movimientos guardados", Toast.LENGTH_SHORT).show();
                } catch (android.database.sqlite.SQLiteException | IllegalArgumentException | IllegalStateException error) {
                    avisoModal("No se guardó el lote", "Revisa las fechas y las cuentas. Puedes volver a intentarlo.");
                }
            };
            if (alertas.isEmpty()) guardar.run();
            else new DialogoPrivado().setTitle("Revisa los cupos")
                .setMessage(String.join("\n\n", alertas)).setNegativeButton("Volver", null)
                .setPositiveButton("Guardar todos", (d, w) -> guardar.run()).show();
        });
    }

    private Spinner selectorCuentaAsistente(LinearLayout caja, String etiqueta, ArrayList<Registro.Opcion> cuentas,
                                            String sugerida) {
        int inicial = indiceOpcion(cuentas, sugerida);
        Spinner selector = selector(caja, etiqueta, cuentas, inicial);
        if (cuentas.size() <= 1) return selector;
        android.widget.HorizontalScrollView carril = new android.widget.HorizontalScrollView(this);
        LinearLayout chips = new LinearLayout(this);
        carril.addView(chips);
        carril.setContentDescription("Elegir " + etiqueta.toLowerCase(COLOMBIA));
        caja.addView(carril, new LinearLayout.LayoutParams(-1, -2));
        for (int i = 1; i < cuentas.size(); i++) {
            int indice = i;
            Button chip = accion(cuentas.get(i).nombre, false, () -> selector.setSelection(indice));
            LinearLayout.LayoutParams espacio = new LinearLayout.LayoutParams(-2, -2);
            espacio.setMarginEnd(dp(6));
            chips.addView(chip, espacio);
        }
        carril.setVisibility(inicial == 0 ? View.VISIBLE : View.GONE);
        selector.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> padre, View vista, int posicion, long id) {
                carril.setVisibility(posicion == 0 ? View.VISIBLE : View.GONE);
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> padre) {
                carril.setVisibility(View.VISIBLE);
            }
        });
        return selector;
    }

    private void confirmarAsistente(AsistenteMonai.Interpretacion lectura, String frase, String moneda) {
        confirmarAsistente(lectura, frase, moneda, null);
    }

    private void confirmarAsistente(AsistenteMonai.Interpretacion lectura, String frase, String moneda,
                                      BreBComprobante.Lectura breb) {
        Registro.SugerenciaAsistente sugerencia = Registro.sugerirAsistente(this, lectura, frase, moneda);
        boolean porLlaveBreB = false;
        if (breb != null) {
            // The sending bank or sender's key is not evidence of the receiving account.
            if (breb.bancoDestino.isEmpty() || !Registro.cuentaElegibleBreB(this, sugerencia.destino,
                    breb.bancoDestino, lectura.fecha)) sugerencia.destino = null;
            LlavesBreBLocales.Vinculo vinculo = LlavesBreBLocales.buscar(this, breb.llaveDestino);
            if (vinculo != null) {
                porLlaveBreB = Registro.cuentaElegibleBreB(this, vinculo.cuenta, breb.bancoDestino, lectura.fecha);
                sugerencia.destino = porLlaveBreB ? vinculo.cuenta : null;
            }
            sugerencia.motivo = "Transferencia Bre-B";
        }
        Borrador borrador = new Borrador();
        borrador.fecha = lectura.fecha;
        borrador.medio = Movimiento.canalDePago(frase);
        ArrayList<Registro.Opcion> cuentas = cuentasConFavoritas();
        cuentas.removeIf(c -> !moneda.equals(c.moneda));
        cuentas.add(0, new Registro.Opcion(null, "Sin asignar · Elegir cuenta"));
        Registro.Opcion externa = new Registro.Opcion(null, "Cuenta externa", moneda, false);
        ArrayList<Registro.Opcion> categorias = categoriasConVacio(lectura.tipo.id, sugerencia.categoria, "Sin categoría");
        LinearLayout ficha = campos();
        LinearLayout campos = tarjetaPagina(ficha, 12);
        campos.setBackground(cristal.superficieAsistente(false));
        if (privacidad().getBoolean("ocultar_montos", false)) {
            texto(campos, "El formulario muestra el monto que vas a guardar.", 13, cristal.gris, false);
        }
        Spinner tipo = selector(campos, "Tipo de movimiento", Arrays.asList(AsistenteMonai.Tipo.values()), lectura.tipo.ordinal());
        TextView etiquetaMonto = texto(campos, "Monto en " + moneda, 14, cristal.tinta, true);
        EditText monto = campo(campos, "Monto", BigDecimal.valueOf(lectura.montoCent, 2).stripTrailingZeros().toPlainString(), true);
        LinearLayout bloqueOrigen = campos();
        campos.addView(bloqueOrigen);
        Spinner origen = selectorCuentaAsistente(bloqueOrigen, "Cuenta de origen", cuentas, sugerencia.origen);
        LinearLayout bloqueDestino = campos();
        campos.addView(bloqueDestino);
        Spinner destino = selectorCuentaAsistente(bloqueDestino, "Cuenta de destino", cuentas, sugerencia.destino);
        if (porLlaveBreB) texto(bloqueDestino, "Sugerida por tu llave Bre-B. Puedes cambiarla.", 13, cristal.gris, false);
        Spinner categoria = selectorCategoria(campos, "Categoría", categorias, indiceOpcion(categorias, sugerencia.categoria));
        TextView etiquetaMotivo = texto(campos, "Motivo", 14, cristal.tinta, true);
        explicarSugerencia(campos, sugerencia, categoria.getSelectedItemPosition() > 0);
        EditText motivo = campo(campos, "Escribe el motivo", sugerencia.motivo, false);
        final boolean accesible = CanalApp.esPruebas(this);
        FechaAsistente fechaForm = accesible ? fechaAsistenteAccesible(campos,borrador) : null;
        if (!accesible) controlesFecha(campos,borrador);
        TextView notaAccesible = accesible ? texto(campos, "", 14, cristal.gris, false) : null;
        final Runnable[] ordenar = {null};
        if (accesible) {
            AccesoFormulario.etiqueta(etiquetaMonto,monto);
            AccesoFormulario.etiqueta(etiquetaMotivo,motivo);
            selectorAccesible(campos,tipo);
            selectorAccesible(bloqueOrigen,origen);
            selectorAccesible(bloqueDestino,destino);
            selectorAccesible(campos,categoria);
            AccesoFormulario.quitarAtajosDuplicados(bloqueOrigen,origen);
            AccesoFormulario.quitarAtajosDuplicados(bloqueDestino,destino);
            notaAccesible.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            monto.setSingleLine(true);
            motivo.setMinLines(2);
            motivo.setHorizontallyScrolling(false);
            AccesoFormulario.siguiente(monto, () -> bloqueOrigen.getVisibility()==View.VISIBLE ? origen : destino);
            AccesoFormulario.siguiente(motivo, () -> fechaForm.botones.get(0));
        }
        AsistenteMonai.Tipo[] tipoVisible = {lectura.tipo};
        Runnable mostrarCuentas = () -> {
            AsistenteMonai.Tipo elegido = (AsistenteMonai.Tipo) tipo.getSelectedItem();
            bloqueOrigen.setVisibility(elegido == AsistenteMonai.Tipo.INGRESO ? View.GONE : View.VISIBLE);
            bloqueDestino.setVisibility(elegido == AsistenteMonai.Tipo.GASTO ? View.GONE : View.VISIBLE);
            if (elegido != tipoVisible[0]) {
                tipoVisible[0] = elegido;
                actualizarCategorias(categoria, elegido.id, elegido == lectura.tipo ? sugerencia.categoria : null);
                if (accesible) {
                    AccesoFormulario.seleccionarLegible(categoria,cristal.tinta);
                    notaAccesible.setText(elegido==AsistenteMonai.Tipo.TRANSFERENCIA ? "Elige origen y destino."
                        : elegido==AsistenteMonai.Tipo.INGRESO ? "Elige la cuenta de destino." : "Elige la cuenta de origen.");
                }
            }
            if (ordenar[0]!=null) ordenar[0].run();
        };
        tipo.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> p, View v, int i, long id) {
                mostrarCuentas.run();
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> p) {}
        });
        mostrarCuentas.run();
        AlertDialog dialogo = new DialogoPrivado().setTitle("Confirma el movimiento").setView(envolver(ficha))
            .setNegativeButton("Cancelar", null).setPositiveButton("Guardar", null).show();
        dialogo.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
            | android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        if (accesible) {
            Button cancelar=dialogo.getButton(AlertDialog.BUTTON_NEGATIVE), aceptar=dialogo.getButton(AlertDialog.BUTTON_POSITIVE);
            ordenar[0]=() -> {
                ArrayList<View> foco=new ArrayList<>();
                ArrayList<View> lecturaOrden=new ArrayList<>();
                foco.add(tipo); agregarSelectorLectura(lecturaOrden,campos,tipo);
                foco.add(monto);lecturaOrden.add(etiquetaMonto);lecturaOrden.add(monto);
                if (bloqueOrigen.getVisibility()==View.VISIBLE) {
                    foco.add(origen);agregarSelectorLectura(lecturaOrden,bloqueOrigen,origen);
                }
                if (bloqueDestino.getVisibility()==View.VISIBLE) {
                    foco.add(destino);agregarSelectorLectura(lecturaOrden,bloqueDestino,destino);
                }
                foco.add(categoria);agregarSelectorLectura(lecturaOrden,campos,categoria);
                foco.add(motivo);lecturaOrden.add(etiquetaMotivo);lecturaOrden.add(motivo);
                lecturaOrden.add(fechaForm.estado);foco.addAll(fechaForm.botones);lecturaOrden.addAll(fechaForm.botones);
                if (notaAccesible.length()>0)lecturaOrden.add(notaAccesible);
                foco.add(cancelar);foco.add(aceptar);lecturaOrden.add(cancelar);lecturaOrden.add(aceptar);
                AccesoFormulario.orden(foco,lecturaOrden);
            };
            ordenar[0].run();
        }
        Runnable guardar = () -> {
            AsistenteMonai.Tipo elegido = (AsistenteMonai.Tipo) tipo.getSelectedItem();
            Registro.Opcion de = elegido == AsistenteMonai.Tipo.INGRESO ? externa : (Registro.Opcion) origen.getSelectedItem();
            Registro.Opcion a = elegido == AsistenteMonai.Tipo.GASTO ? externa : (Registro.Opcion) destino.getSelectedItem();
            Long cantidad = leerMonto(monto.getText().toString(), false);
            if (cantidad == null) {
                monto.setError("Escribe un monto mayor a cero, con hasta dos decimales");
                if (accesible) monto.requestFocus();
                return;
            }
            if ((elegido != AsistenteMonai.Tipo.INGRESO && de.id == null)
                    || (elegido != AsistenteMonai.Tipo.GASTO && a.id == null)) {
                avisoModal("Elige la cuenta", cuentas.size() == 1
                    ? "Crea una cuenta en esta moneda desde Cuentas y vuelve a intentarlo."
                    : "Revisa las cuentas antes de confirmar.");
                return;
            }
            if (de.id != null && de.id.equals(a.id)) {
                avisoModal("Elige cuentas distintas", "Un traslado propio necesita un origen y un destino diferentes.");
                return;
            }
            borrador.tipo = Arrays.asList(TIPOS_REGISTRO).indexOf(elegido.id);
            borrador.monto = cantidad;
            borrador.motivo = motivo.getText().toString().trim();
            Registro.Opcion grupo = (Registro.Opcion) categoria.getSelectedItem();
            Runnable persistir = () -> guardarFormulario(borrador, elegido.id, de, a, grupo, null, 0, "completo", dialogo);
            String alerta = unirAvisos(avisoCupoMovimiento(borrador.fecha, elegido.id, cantidad, 0, de.id, a.id),
                de.id == null ? "" : avisoFiscalSalida(borrador.fecha, cantidad, de.id));
            if (alerta.isEmpty()) persistir.run();
            else new DialogoPrivado().setTitle("Revisa el cupo").setMessage(alerta)
                .setNegativeButton("Volver", null).setPositiveButton("Guardar", (d, w) -> persistir.run()).show();
        };
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> guardar.run());
    }

    private void selectorAccesible(LinearLayout caja,Spinner selector) {
        int previo=caja.indexOfChild(selector)-1;
        if(previo>=0 && caja.getChildAt(previo) instanceof TextView) {
            AccesoFormulario.etiqueta((TextView)caja.getChildAt(previo),selector);
            selector.setContentDescription(null);
        }
        AccesoFormulario.seleccionarLegible(selector,cristal.tinta);
    }

    private void agregarSelectorLectura(ArrayList<View> orden,LinearLayout caja,Spinner selector) {
        int previo=caja.indexOfChild(selector)-1;
        if(previo>=0 && caja.getChildAt(previo) instanceof TextView) orden.add(caja.getChildAt(previo));
        orden.add(selector);
    }

    private static final class FechaAsistente {
        TextView estado;
        final ArrayList<View> botones=new ArrayList<>();
    }

    private FechaAsistente fechaAsistenteAccesible(LinearLayout caja,Borrador borrador) {
        FechaAsistente fecha=new FechaAsistente();
        fecha.estado=texto(caja,"Fecha del movimiento · "+borrador.fecha,14,cristal.tinta,true);
        fecha.estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        java.util.function.Consumer<LocalDate> asignar=elegida->{
            borrador.fecha=elegida;
            fecha.estado.setText("Fecha del movimiento · "+elegida);
        };
        android.content.res.Configuration c=getResources().getConfiguration();
        boolean apilar=AccesoFormulario.columna(c.fontScale,c.screenWidthDp);
        LinearLayout atajos=apilar?caja:fila(caja);
        String[] dias={"Hoy","Ayer","Antier"};
        for(int i=0;i<dias.length;i++){
            final int indice=i;
            Button boton=accion(dias[i],false,()->asignar.accept(hoyAsistente().minusDays(indice)));
            boton.setContentDescription("Usar fecha de "+dias[i].toLowerCase(COLOMBIA));
            atajos.addView(boton,apilar?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-2,1));
            fecha.botones.add(boton);
        }
        Button calendario=accion("Elegir otra fecha",false,()->seleccionarFecha(borrador.fecha,"Fecha del movimiento",asignar));
        caja.addView(calendario,new LinearLayout.LayoutParams(-1,-2));
        fecha.botones.add(calendario);
        return fecha;
    }

    private void disponibilidadPortada() {
        LocalDate hoy = hoyAsistente();
        Registro.DisponibleAsistente estimacion = Registro.disponibleAsistente(this, hoy, monedaSeleccionada);
        LinearLayout tarjeta = tarjetaPagina(contenido, 14);
        String monto = "Disponible diario · " + saldoVisible(estimacion.diario, monedaSeleccionada);
        String ritmo = ritmoAsistente(hoy);
        TextView cifra = texto(tarjeta, monto, 17, cristal.tinta, true);
        Long previo = cifrasPortada.put("diario", estimacion.diario);
        if (cristal.moderna && !privacidad().getBoolean("ocultar_montos", false)) {
            AnimacionesIos.cifra(cifra, previo == null ? 0L : previo, estimacion.diario,
                v -> "Disponible diario · " + totalVisible(v));
        }
        texto(tarjeta, ritmo, 13, cristal.gris, false);
        activarAcceso(tarjeta, monto + ". " + ritmo + ". Ver cálculo", false,
            () -> responderAsistente("¿Cuánto puedo gastar hoy?", AsistenteMonai.Consulta.DIARIO));
        tarjeta.setBackground(cristal.superficieAsistente(true));
    }

    private String ritmoAsistente(LocalDate hoy) {
        LocalDate anterior = hoy.minusMonths(1);
        long actual = Registro.gastoAsistente(this, hoy.withDayOfMonth(1), hoy, monedaSeleccionada, null, null);
        long previo = Registro.gastoAsistente(this, anterior.withDayOfMonth(1), anterior, monedaSeleccionada, null, null);
        if (previo == 0) return actual == 0 ? "Aún sin gastos en ambos periodos"
            : "El mes anterior no tuvo gastos al mismo corte";
        if (actual == previo) return "Mismo ritmo que el mes anterior";
        long diferencia = Math.round((Math.abs((double) actual - previo) / previo) * 100);
        if (privacidad().getBoolean("ocultar_montos", false)) return "Comparativa al día · montos ocultos";
        return (diferencia == 0 ? "<1" : diferencia) + " % " + (actual > previo ? "más" : "menos")
            + " de gasto al mismo corte del mes anterior";
    }

    private void chatAsistente() {
        LinearLayout conversacion = campos();
        LinearLayout opciones = tarjetaPagina(conversacion, 12);
        opciones.setBackground(cristal.superficieAsistente(false));
        String[] sugerencias = {"¿Cómo voy este mes?", "¿Cuánto puedo gastar hoy?", "Resumen de gastos hormiga"};
        for (String sugerencia : sugerencias) {
            accionPagina(opciones, sugerencia, false, () -> responderAsistente(sugerencia, AsistenteMonai.consulta(sugerencia)));
        }
        accionPagina(opciones, "Leer comprobante", false, this::elegirComprobante);
        for (int i = historialAsistente.size() - 1; i >= 0; i--) {
            String[] turno = historialAsistente.get(i);
            LinearLayout burbuja = tarjetaPagina(conversacion, 14);
            burbuja.setBackground(cristal.superficieAsistente(true));
            texto(burbuja, turno[0], 14, cristal.verde, true);
            texto(burbuja, turno[1], 16, cristal.tinta, false);
        }

        LinearLayout marco = marcoPagina(Pagina.ASISTENTE, "", "Asistente");
        lectura = envolver(conversacion);
        lectura.setFillViewport(true);
        marco.addView(lectura, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout barra = new LinearLayout(this);
        barra.setOrientation(LinearLayout.HORIZONTAL);
        barra.setGravity(Gravity.CENTER_VERTICAL);
        int margen = margenPortada();
        barra.setPadding(margen, dp(4), margen, dp(8));
        barra.setBackground(cristal.superficieAsistente(false));
        EditText entrada = entradaAsistente(barra);
        if (mostrarMicrofono()) barra.addView(accesoDictado(entrada, false));
        botonesAsistente(barra, entrada, () -> enviarAsistente(entrada, true));
        marco.addView(barra, new LinearLayout.LayoutParams(-1, -2));
        Pagina destino = destinoNavegacion(Pagina.ASISTENTE);
        if (cristal.moderna && destino != null)
            marco.addView(navegacionPortada(destino), new LinearLayout.LayoutParams(-1, -2));
        presentarLienzo(cristal.pagina(marco, esReview()));
        if (cristal.moderna) AnimacionesIos.cambiarPagina(lectura);
    }

    private void agregarTurno(String pregunta, String respuesta) {
        if (historialAsistente.size() >= 12) historialAsistente.remove(0);
        historialAsistente.add(new String[]{pregunta, respuesta});
    }

    private void responderAsistente(String frase, AsistenteMonai.Consulta consulta) {
        agregarTurno(frase, respuestaAsistente(frase, consulta, hoyAsistente()));
        chatAsistente();
    }

    private String respuestaAsistente(String frase, AsistenteMonai.Consulta consulta, LocalDate hoy) {
        LocalDate desde = hoy.withDayOfMonth(1);
        switch (consulta) {
            case HOY:
            case MES:
            case CATEGORIA:
            case HORMIGA:
                String normal = Movimiento.normalizarAlias(frase);
                boolean soloHoy = consulta == AsistenteMonai.Consulta.HOY || Movimiento.coincideAlias(normal, "hoy");
                String periodo = soloHoy ? "Hoy" : "Este mes hasta hoy";
                String categoria = consulta == AsistenteMonai.Consulta.CATEGORIA ? Registro.categoriaEnFrase(this, normal) : null;
                if (consulta == AsistenteMonai.Consulta.CATEGORIA && categoria == null) {
                    return "No encontré esa categoría. Usa el nombre que aparece en Ajustes, por ejemplo Mercado.";
                }
                if (consulta == AsistenteMonai.Consulta.HORMIGA && !CatalogoLocal.COP.equals(monedaSeleccionada)) {
                    return "Cambia a COP para consultar gastos hormiga.";
                }
                Long tope = consulta == AsistenteMonai.Consulta.HORMIGA ? 1_000_000L : null;
                long gasto = Registro.gastoAsistente(this, soloHoy ? hoy : desde, hoy, monedaSeleccionada, categoria, tope);
                return periodo + " registras " + saldoVisible(gasto, monedaSeleccionada) + " en gastos confirmados"
                    + (tope == null ? "." : " de " + saldoVisible(tope, monedaSeleccionada) + " o menos por compra.");
            case DISPONIBLE:
            case DIARIO:
                Registro.DisponibleAsistente estimacion = Registro.disponibleAsistente(this, hoy, monedaSeleccionada);
                String saldo = "Saldo registrado con bolsillos descontados · " + saldoVisible(estimacion.saldoLibre, monedaSeleccionada);
                String compromisos = "Compromisos hasta fin de mes · " + saldoVisible(estimacion.compromisos, monedaSeleccionada);
                if (consulta == AsistenteMonai.Consulta.DISPONIBLE) {
                    return "Disponible estimado · " + saldoVisible(estimacion.saldoLibre - estimacion.compromisos, monedaSeleccionada)
                        + "\n" + saldo + "\n" + compromisos;
                }
                String presupuesto = estimacion.presupuesto == null ? "" : "\nPresupuesto restante · "
                    + saldoVisible(estimacion.presupuesto, monedaSeleccionada);
                return "Sugerencia · " + saldoVisible(estimacion.diario, monedaSeleccionada) + " por día durante "
                    + estimacion.dias + (estimacion.dias == 1 ? " día" : " días")
                    + "\n" + saldo + "\n" + compromisos + presupuesto;
            case RITMO:
                return ritmoAsistente(hoy);
            case PENDIENTES:
                return pagosPendientesAsistente(hoy);
            default:
                return "Puedes consultar gastos de hoy, gastos por categoría, saldo disponible y próximos pagos.";
        }
    }

    private String pagosPendientesAsistente(LocalDate hoy) {
        ArrayList<Compromiso> pagos = Registro.compromisosEnMoneda(this,monedaSeleccionada);
        pagos.removeIf(Compromiso::terminado);
        pagos.sort((a, b) -> a.siguiente().compareTo(b.siguiente()));
        int pendientes = Registro.resumenMensual(this, YearMonth.from(hoy), monedaSeleccionada).pendientes;
        StringBuilder respuesta = new StringBuilder("Movimientos por confirmar este mes · " + pendientes);
        if (!CanalApp.esPruebas(this)&&!CatalogoLocal.COP.equals(monedaSeleccionada)) return respuesta.toString();
        if (pagos.isEmpty()) return respuesta.append("\nNo tienes compromisos pendientes registrados.").toString();
        for (int i = 0; i < Math.min(5, pagos.size()); i++) {
            Compromiso pago = pagos.get(i);
            respuesta.append("\n").append(pago.nombre).append(" · ").append(pago.siguiente())
                .append(" · ").append(saldoVisible(pago.cuotaCent, pago.moneda));
        }
        if (pagos.size() > 5) respuesta.append("\nHay ").append(pagos.size() - 5).append(" más en Compromisos.");
        return respuesta.toString();
    }

    private void elegirComprobante() {
        Intent abrir = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "application/pdf"});
        startActivityForResult(abrir, REQ_COMPROBANTE_ASISTENTE);
    }

    private void opcionesComprobante(Uri uri, String mime, String textoAdjunto) {
        if (mime == null) mime = getContentResolver().getType(uri);
        if (mime == null || !(mime.startsWith("image/") || "application/pdf".equals(mime))) {
            avisoModal("Archivo no compatible", "Selecciona una imagen o un PDF.");
            return;
        }
        String formato = mime;
        leerComprobante(uri, formato, textoAdjunto);
    }

    private void leerComprobante(Uri uri, String mime, String adjunto) {
        if (leyendoComprobante) {
            Toast.makeText(this, "Espera a que termine la lectura actual", Toast.LENGTH_SHORT).show();
            return;
        }
        leyendoComprobante = true;
        Toast.makeText(this, "Leyendo en el teléfono…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            String resultado = "";
            android.graphics.Bitmap foto = null;
            try {
                foto = ComprobantesLocales.abrir(getApplicationContext(), uri, mime);
                resultado = ComprobantesLocales.leer(getApplicationContext(), foto);
            } catch (Exception | LinkageError error) {
                android.util.Log.d("MiDinero", "No se pudo leer el comprobante local");
            } finally {
                if (foto != null) foto.recycle();
            }
            String leido = resultado;
            runOnUiThread(() -> {
                leyendoComprobante = false;
                if (isFinishing() || isDestroyed()) return;
                String frase = leido.isEmpty() ? adjunto : leido + (adjunto.isEmpty() ? "" : "\n" + adjunto);
                if (frase.isEmpty()) {
                    avisoModal("No se pudo leer el comprobante", "Prueba con una imagen nítida. En PDF se lee la primera página.");
                    return;
                }
                procesarEntradaAsistente(frase.substring(0, Math.min(frase.length(), 12000)), false, true);
            });
        }, "lectura-comprobante").start();
    }

    private android.content.SharedPreferences experiencia() {
        return getSharedPreferences("experiencia", MODE_PRIVATE);
    }

    private boolean vidrioExperimental() {
        return CanalApp.esPruebas(this) && cristal.moderna && !cristal.marfil
            && experiencia().getBoolean("vidrio_navegacion_beta",false);
    }

    private void mostrarSelectorExperiencia() {
        if (selectorExperiencia != null && selectorExperiencia.isShowing()) return;
        LinearLayout lista = campos();
        CheckBox recordar = new CheckBox(this);
        recordar.setText("Recordar mi elección");
        recordar.setChecked(experiencia().getBoolean("recordar_modo_interfaz", false));
        lista.addView(recordar);
        AlertDialog dialogo = new DialogoPrivado().setTitle("Elige tu experiencia")
            .setView(envolver(lista)).setNegativeButton("Ahora no", null).create();
        selectorExperiencia = dialogo;
        dialogo.setOnDismissListener(d -> selectorExperiencia = null);
        ExperienciaVisual[] opciones = esReview() ? ExperienciaVisual.values()
            : new ExperienciaVisual[]{ExperienciaVisual.CLASICA, ExperienciaVisual.AZUL};
        for (ExperienciaVisual modo : opciones) {
            EstiloCristal muestra = new EstiloCristal(this, modo);
            LinearLayout tarjeta = tarjetaPagina(lista, 10);
            texto(tarjeta, modo.titulo, 17, muestra.marfil ? muestra.tinta : muestra.verde, true);
            texto(tarjeta, modo.descripcion, 13, muestra.gris, false);
            View previa = PrevisualizacionTema.crear(this, muestra);
            LinearLayout.LayoutParams previaParams = new LinearLayout.LayoutParams(-1, -2);
            previaParams.topMargin = dp(8);
            previaParams.bottomMargin = dp(2);
            tarjeta.addView(previa, previaParams);
            activarAcceso(tarjeta, modo.titulo, cristal.experiencia == modo, () -> {
                experiencia().edit().putBoolean("recordar_modo_interfaz", recordar.isChecked())
                    .putString("tema", modo.name()).putBoolean("modo_azul", modo == ExperienciaVisual.AZUL)
                    .putLong("rotacion_ms", 0).apply();
                dialogo.dismiss();
                if (cristal.experiencia != modo) cambiarExperiencia(modo);
            });
            tarjeta.setBackground(modo.moderna ? muestra.superficieAsistente(false) : muestra.tarjetaLectura());
        }
        if (CanalApp.esPruebas(this)) {
            CheckBox barra = new CheckBox(this);
            barra.setText("Probar barra Liquid Glass interactiva");
            barra.setChecked(experiencia().getBoolean("vidrio_navegacion_beta",false));
            lista.addView(barra);
            texto(lista,"Solo en los temas Azul, Verde y Roja Liquid Glass de esta instalación. Puedes volver a la barra anterior.",
                14,cristal.gris,false);
            barra.setOnCheckedChangeListener((boton,elegida)->{
                experiencia().edit().putBoolean("vidrio_navegacion_beta",elegida).apply();
                dialogo.dismiss();
                if (cristal.moderna && !cristal.marfil) cambiarExperiencia(cristal.experiencia);
            });
        }
        dialogo.show();
    }

    private static int temaAndroid(ExperienciaVisual modo) {
        switch (modo) {
            case AZUL: return R.style.TemaZafiro;
            case VERDE: return R.style.TemaJade;
            case ROJA: return R.style.TemaCoral;
            case MARFIL: return R.style.TemaMarfil;
            default: return R.style.TemaCristal;
        }
    }

    private void cambiarExperiencia(ExperienciaVisual modo) {
        boolean enAjustes = paginaActual == Pagina.AJUSTES;
        if (!enAjustes) posicionInicio = pantalla.getScrollY();
        else posicionAjustes = lectura.getScrollY();
        String frase = entradaPortada == null ? "" : entradaPortada.getText().toString();
        entradaPortada = null;
        temporizadorActividad.removeCallbacks(busquedaDiferida);
        cristal.halos(lienzoVisible, false);
        setTheme(temaAndroid(modo));
        cristal = new EstiloCristal(this, modo);
        crearPortada();
        mostrar();
        if (entradaPortada != null) entradaPortada.setText(frase);
        if (enAjustes) ajustes();
        else volverInicio();
    }

    private void selectorAlAbrir(Intent intento) {
        if (!Intent.ACTION_MAIN.equals(intento.getAction()) || !intento.hasCategory(Intent.CATEGORY_LAUNCHER)) return;
        getWindow().getDecorView().post(() -> {
            if (isFinishing() || isDestroyed() || requiereDesbloqueo() || configurarPrimeraApertura()) return;
            continuarInicio();
        });
    }

    private void continuarInicio() {
        getWindow().getDecorView().post(() -> {
            if (isFinishing() || isDestroyed()) return;
            if (esReview() && !Actualizaciones.decidida(this)) preguntarConexion(true);
            else if (CanalApp.esPruebas(this) && getSharedPreferences("privacidad_politica", MODE_PRIVATE)
                    .getInt("revision_leida", 0) != PrivacidadReview.REVISION_POLITICA
                    && paginaActual == Pagina.INICIO) {
                new DialogoPrivado().setTitle("Actualizamos la política de privacidad")
                    .setMessage("Consulta qué información utiliza Mi Dinero, cómo se procesa y cómo desactivar los servicios opcionales. Puedes continuar registrando a mano.")
                    .setNegativeButton("Leer después", null)
                    .setPositiveButton("Leer política", (d, w) -> politicaPrivacidadReview()).show();
            } else if (!experiencia().getBoolean("recordar_modo_interfaz", false)) mostrarSelectorExperiencia();
        });
    }

    private boolean configurarPrimeraApertura() {
        if (!esReview() || Registro.etapaInicio(this).isEmpty()) return false;
        abrirConfiguracionReview(true);
        return true;
    }

    private void abrirConfiguracionReview(boolean primera) {
        if (isDestroyed() || isFinishing() || (configuracionReview != null && configuracionReview.visible())) return;
        configuracionReview = new ConfiguracionReview(this, primera, cristal.experiencia, configuracionRestaurada, () -> {
            configuracionReview = null;
            dictado.cancelar();
            if (!Actualizaciones.conectada(this)) actualizacionPendiente = null;
            ExperienciaVisual elegida = RotacionTemas.actual(experiencia(), System.currentTimeMillis());
            cambiarExperiencia(elegida);
            revisarConexion(false);
        });
        configuracionRestaurada = null;
        configuracionReview.mostrar();
    }

    private void sugerenciasPortada() {
        android.widget.HorizontalScrollView deslizable = new android.widget.HorizontalScrollView(this);
        deslizable.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        deslizable.addView(chips);
        LinearLayout.LayoutParams espacio = new LinearLayout.LayoutParams(-1, -2);
        espacio.bottomMargin = dp(12);
        contenido.addView(deslizable, espacio);
        for (String frase : new String[]{"Asistente", "15k almuerzo Nequi", "850 mil ingreso", "¿Cómo voy este mes?", "Alcancías"}) {
            Runnable abrir = "Asistente".equals(frase) ? this::chatAsistente :
                "Alcancías".equals(frase) ? this::mostrarAlcancias : () -> procesarEntradaAsistente(frase, false, false);
            Button chip = accion(frase, false, abrir);
            LinearLayout.LayoutParams desplazamiento = new LinearLayout.LayoutParams(-2, -2);
            desplazamiento.rightMargin = dp(6);
            chips.addView(chip, desplazamiento);
        }
    }

    private View barraFlotante() {
        // El cristal es el fondo de la fila. Solo los controles participan en su medida.
        LinearLayout acciones = new LinearLayout(this);
        acciones.setGravity(Gravity.CENTER_VERTICAL);
        acciones.setPadding(dp(8), dp(5), dp(8), dp(5));
        acciones.setBackground(vidrioExperimental()
            ? BarraVidrio.fondoControl(cristal,getResources().getDisplayMetrics().density)
            : cristal.superficieAsistente(false));
        acciones.setClipChildren(true);
        acciones.setClipToPadding(true);
        entradaPortada = entradaAsistente(acciones);
        boolean dictadoDisponible = mostrarMicrofono();
        android.content.res.Configuration pantallaActual = getResources().getConfiguration();
        boolean dictadoEnOtraFila = dictadoDisponible
            && (pantallaActual.screenWidthDp < 370 || pantallaActual.fontScale >= 1.25f);
        if (dictadoDisponible && !dictadoEnOtraFila) acciones.addView(accesoDictado(entradaPortada, false));
        botonesAsistente(acciones, entradaPortada, () -> enviarAsistente(entradaPortada, false));
        ImageView recibo = accesoConIcono(IconoPortada.Tipo.IMPORTAR, "Leer recibo o captura", cristal.verde, 48,
            this::elegirComprobante);
        recibo.setBackground(cristal.boton(24, false));
        ImageView manual = accesoConIcono(IconoPortada.Tipo.SUMAR, "Registro manual", cristal.verde, 48, this::nuevo);
        manual.setBackground(cristal.boton(24, false));
        LinearLayout.LayoutParams margen = new LinearLayout.LayoutParams(dp(48), dp(48));
        margen.setMargins(dp(4), 0, dp(4), 0);
        acciones.addView(recibo, margen);
        acciones.addView(manual);
        if (!dictadoEnOtraFila) return acciones;
        LinearLayout barraConDictado = campos();
        View acceso = accesoDictado(entradaPortada, true);
        LinearLayout.LayoutParams espacio = new LinearLayout.LayoutParams(-2, -2);
        espacio.gravity = Gravity.END;
        espacio.bottomMargin = dp(4);
        barraConDictado.addView(acceso, espacio);
        barraConDictado.addView(acciones, new LinearLayout.LayoutParams(-1, -2));
        return barraConDictado;
    }

    private void cifraPortada(TextView vista, String clave, long valor) {
        Long previo = cifrasPortada.put(clave, valor);
        if (!cristal.moderna || privacidad().getBoolean("ocultar_montos", false)) return;
        AnimacionesIos.cifra(vista, previo == null ? 0L : previo, valor, this::totalVisible);
    }

    private int[] coloresReporte() {
        switch (cristal.experiencia) {
            case AZUL: return COLORES_AZULES;
            case ROJA: return COLORES_ROJOS;
            case MARFIL: return new int[]{0xff286d63, 0xff5c9e91, 0xffd45c52, 0xffc08b45, 0xff6582a0, 0xff8a789e};
            default: return COLORES_GASTO;
        }
    }

    private void encabezadoPortada() {
        LinearLayout encabezado = fila(contenido);
        ImageView logo = new ImageView(this);
        if (cristal.moderna) logo.setImageDrawable(new IconoPortada(IconoPortada.Tipo.FONDOS, cristal.verde));
        else logo.setImageResource(R.mipmap.ic_launcher);
        logo.setBackground(fondo(cristal.menta, 12));
        logo.setClipToOutline(true);
        logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        encabezado.addView(logo, new LinearLayout.LayoutParams(dp(36), dp(36)));
        LinearLayout marca = columna(encabezado);
        marca.setPadding(dp(10), 0, 0, 0);
        texto(marca, "Mi Dinero", 23, cristal.tinta, true);
        encabezado.addView(accesoConIcono(IconoPortada.Tipo.IMPORTAR, "Importar aviso",
            cristal.verde, 48, () -> importar("")));
        encabezado.addView(accesoConIcono(IconoPortada.Tipo.HERRAMIENTAS, "Herramientas",
            cristal.verde, 48, this::herramientas));
    }

    private String capitalizar(String valor) {
        return valor.substring(0, 1).toUpperCase(COLOMBIA) + valor.substring(1);
    }

    private void presentarBalance(Registro.ResumenMensual resumenMes, String nombreMes) {
        LinearLayout bloque = cristal.moderna ? tarjetaPagina(contenido, 12) : contenido;
        if (cristal.moderna) bloque.setBackground(cristal.balance());
        LinearLayout mes = fila(bloque);
        int tonoBalance = cristal.moderna && !cristal.marfil ? 0xfff2f8ff : cristal.tinta;
        mes.setPadding(0, dp(7), 0, 0);
        texto(columna(mes), capitalizar(nombreMes), 17, cristal.moderna && !cristal.marfil ? tonoBalance : cristal.verde, true);
        Button anteriorMes = botonMes(false);
        anteriorMes.setOnClickListener(v -> cambiarMes(-1));
        mes.addView(anteriorMes);
        Button siguienteMes = botonMes(true);
        siguienteMes.setOnClickListener(v -> cambiarMes(1));
        mes.addView(siguienteMes);

        boolean discreto = privacidad().getBoolean("ocultar_montos", false);
        LinearLayout saldo = fila(bloque);
        LinearLayout rotulo = columna(saldo);
        texto(rotulo, "Balance del mes", 14, cristal.moderna && !cristal.marfil ? tonoBalance : cristal.gris, false);
        TextView cifra = texto(rotulo, totalVisible(resumenMes.balanceCent), 46, tonoBalance, true);
        cifra.setLetterSpacing(-.055f);
        cifraPortada(cifra, "balance", resumenMes.balanceCent);
        saldo.addView(accesoConIcono(discreto ? IconoPortada.Tipo.OCULTO : IconoPortada.Tipo.OJO,
            discreto ? "Mostrar montos" : "Ocultar montos", cristal.moderna && !cristal.marfil ? tonoBalance : cristal.verde, 48, () -> {
                historialAsistente.clear();
                privacidad().edit().putBoolean("ocultar_montos", !discreto).apply();
                WidgetsFinanzas.actualizar(this);
                mostrar();
            }));
        selectorMoneda(contenido, this::mostrarConTransicion);

        LinearLayout totales = fila(contenido);
        boolean columna = accesosEnColumna();
        if (columna) totales.setOrientation(LinearLayout.VERTICAL);
        totales.setPadding(0, dp(10), 0, dp(16));
        metrica(totales, true, resumenMes.ingresosCent, columna);
        metrica(totales, false, resumenMes.gastosCent, columna);
    }

    private void metrica(LinearLayout totales, boolean ingreso, long centavos, boolean columna) {
        LinearLayout tarjeta = new LinearLayout(this);
        tarjeta.setOrientation(LinearLayout.VERTICAL);
        tarjeta.setPadding(dp(13), dp(8), dp(13), dp(9));
        tarjeta.setBackground(fondo(ingreso ? cristal.menta : cristal.arena, 19));
        LinearLayout.LayoutParams espacio = columna ? new LinearLayout.LayoutParams(-1, -2)
            : new LinearLayout.LayoutParams(0, -1, 1);
        if (!ingreso) espacio.setMargins(columna ? 0 : dp(9), columna ? dp(7) : 0, 0, 0);
        totales.addView(tarjeta, espacio);
        LinearLayout etiqueta = fila(tarjeta);
        int color = ingreso ? cristal.verde : cristal.rojo;
        etiqueta.addView(icono(ingreso ? IconoPortada.Tipo.ENTRADA : IconoPortada.Tipo.SALIDA, color, 16));
        TextView nombre = texto(columna(etiqueta), ingreso ? "Ingresos" : "Gastos", 13, color, true);
        nombre.setPadding(dp(6), dp(3), 0, dp(3));
        TextView cifra = texto(tarjeta, totalVisible(centavos), 20, cristal.tinta, true);
        cifra.setLetterSpacing(-.025f);
        cifraPortada(cifra, ingreso ? "ingresos" : "gastos", centavos);
    }

    private String totalVisible(long centavos) {
        return dinero(BigDecimal.valueOf(centavos, 2), monedaSeleccionada);
    }

    private void selectorMoneda(LinearLayout padre, Runnable mostrar) {
        ArrayList<String> monedas = CatalogoLocal.monedas(this);
        if (monedas.size() <= 1) return;
        Button selector = accion("Moneda · " + monedaSeleccionada + " ▾", false, () -> new DialogoPrivado()
            .setTitle("Moneda de los movimientos")
            .setSingleChoiceItems(monedas.toArray(new String[0]), monedas.indexOf(monedaSeleccionada), (d, i) -> {
                monedaSeleccionada = monedas.get(i);
                filtroBanco = "";
                d.dismiss();
                mostrar.run();
            }).setNegativeButton("Cancelar", null).show());
        selector.setTextColor(cristal.verde);
        padre.addView(selector, new LinearLayout.LayoutParams(-2, -2));
    }

    private void cambiarMes(int diferencia) {
        mesSeleccionado = mesSeleccionado.plusMonths(diferencia);
        mostrarConTransicion();
    }

    private void adelantoGastos(long total) {
        LinearLayout tarjeta = tarjetaPagina(contenido, 14);
        LinearLayout cabecera = fila(tarjeta);
        boolean columna = accesosEnColumna();
        if (columna) cabecera.setOrientation(LinearLayout.VERTICAL);
        texto(columna ? cabecera : columna(cabecera), "En qué gastaste", 20, cristal.tinta, true)
            .setAccessibilityHeading(true);
        Button reporte = accion("Ver reporte", false, () -> mostrarReportes(mesSeleccionado));
        reporte.setTextColor(cristal.verde);
        reporte.setBackground(cristal.acceso(false));
        cabecera.addView(reporte);

        if (privacidad().getBoolean("ocultar_montos", false)) {
            texto(tarjeta, "Muestra los montos para ver el desglose.", 14, cristal.gris, false);
            return;
        }
        ArrayList<Registro.GastoCategoria> categorias = Registro.gastosPorCategoria(this, mesSeleccionado, monedaSeleccionada);
        if (total <= 0 || categorias.isEmpty()) {
            texto(tarjeta, "Aún no hay gastos confirmados este mes.", 14, cristal.gris, false);
            return;
        }

        int limite = columna ? 3 : 4;
        boolean agrupar = categorias.size() > limite;
        int visibles = agrupar ? limite - 1 : Math.min(categorias.size(), limite);
        long resto = total;
        for (int i = 0; i < visibles; i++) resto -= categorias.get(i).totalCent;
        long mayor = Math.max(categorias.get(0).totalCent, resto);

        LinearLayout barras = fila(tarjeta);
        barras.setGravity(Gravity.TOP);
        barras.setPadding(0, dp(5), 0, 0);
        for (int i = 0; i < visibles; i++) {
            Registro.GastoCategoria cat = categorias.get(i);
            barraCategoria(barras, cat.categoria, cat.totalCent, total, mayor, coloresReporte()[i]);
        }
        if (agrupar) barraCategoria(barras, "Resto", resto, total, mayor, coloresReporte()[visibles]);
    }

    private void barraCategoria(LinearLayout barras, String nombre, long parte, long total, long mayor, int color) {
        LinearLayout categoria = new LinearLayout(this);
        categoria.setOrientation(LinearLayout.VERTICAL);
        categoria.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams espacio = new LinearLayout.LayoutParams(0, -2, 1);
        espacio.setMargins(dp(3), 0, dp(3), 0);
        barras.addView(categoria, espacio);

        android.widget.FrameLayout pista = new android.widget.FrameLayout(this);
        pista.setBackground(fondo(cristal.papel, 12));
        LinearLayout.LayoutParams caja = new LinearLayout.LayoutParams(-1, dp(76));
        caja.bottomMargin = dp(3);
        categoria.addView(pista, caja);
        View barra = new View(this);
        barra.setBackground(fondo(color, 12));
        int alto = Math.max(dp(2), (int) Math.round(dp(76) * (double) parte / mayor));
        pista.addView(barra, new android.widget.FrameLayout.LayoutParams(-1, alto, Gravity.BOTTOM));

        String porcentaje = Math.round(parte * 100.0 / total) + "%";
        TextView titulo = texto(categoria, nombre, 12, cristal.tinta, true);
        titulo.setGravity(Gravity.CENTER);
        titulo.setMaxLines(2);
        titulo.setEllipsize(android.text.TextUtils.TruncateAt.END);
        texto(categoria, porcentaje, 12, cristal.gris, false).setGravity(Gravity.CENTER);
        categoria.setContentDescription(nombre + ", " + porcentaje + ", " + totalVisible(parte));
        categoria.setScreenReaderFocusable(true);
    }

    private void tramoGastos(LinearLayout pista, long parte, long total, int color) {
        if (parte <= 0) return;
        View tramo = new View(this);
        tramo.setBackgroundColor(color);
        pista.addView(tramo, new LinearLayout.LayoutParams(0, -1, (float) parte / total));
    }

    private void herramientas() {
        LinearLayout ficha = campos();
        LinearLayout enlaces = tarjetaPagina(ficha, 4);
        enlaceAjustes(enlaces, "Revisar avisos", null, this::revisarAvisos);
        if (esReview()) enlaceAjustes(enlaces, "Configurar detección de avisos", null, this::ajustarLecturaAvisos);
        if (CanalApp.esPruebas(this)) {
            enlaceAjustes(enlaces, "Pedidos contra entrega", "Sin mensajes ni cobros automáticos", this::pedidosContraEntrega);
            enlaceAjustes(enlaces, "Comparar costos por canal", "Bre-B, PSE o tarjeta", this::compararCostosCanales);
        }
        enlaceAjustes(enlaces, "Presupuestos", null, this::verPresupuestos);
        enlaceAjustes(enlaces, "Compromisos", null, this::mostrarCompromisos);
        enlaceAjustes(enlaces, "Alcancías", null, this::mostrarAlcancias);
        if (CanalApp.esReview(this)) {
            enlaceAjustes(enlaces, "Listas de movimientos", null, this::mostrarColecciones);
            enlaceAjustes(enlaces, "Etiquetas", null, this::mostrarEtiquetas);
            enlaceAjustes(enlaces, "Recurrencias", null, this::mostrarRecurrencias);
        }
        mostrarPagina(Pagina.HERRAMIENTAS, "", "Herramientas", ficha);
    }

    private void mostrarColecciones() {
        LinearLayout ficha = campos();
        accionPagina(ficha, "Nueva lista", true, () -> editarColeccion(null, this::mostrarColeccion));
        ArrayList<Registro.Opcion> listas = Registro.colecciones(this);
        if (listas.isEmpty()) texto(ficha, "Reúne los movimientos de un viaje, una casa o un proyecto en una lista.",
            15, cristal.gris, false);
        for (Registro.Opcion lista : listas) {
            enlaceAjustes(tarjetaPagina(ficha, 8), lista.nombre, null, () -> mostrarColeccion(lista.id));
        }
        mostrarPagina(Pagina.COLECCIONES, "", "Listas de movimientos", ficha);
    }

    private void editarColeccion(Registro.Opcion previa, java.util.function.Consumer<String> guardada) {
        LinearLayout ficha = campos();
        EditText entrada = campo(ficha, "Nombre de la lista", previa == null ? "" : previa.nombre, false);
        entrada.setSingleLine(true);
        AlertDialog dialogo = new DialogoPrivado().setTitle(previa == null ? "Nueva lista" : "Cambiar nombre")
            .setView(envolver(ficha)).setNegativeButton("Cancelar", null).setPositiveButton("Guardar", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                String id = Registro.guardarColeccion(this, previa == null ? null : previa.id, entrada.getText().toString());
                dialogo.dismiss();
                guardada.accept(id);
            } catch (IllegalArgumentException | IllegalStateException error) {
                entrada.setError(error.getMessage());
            }
        });
    }

    private void mostrarColeccion(String id) {
        volverALista = "";
        Registro.Opcion lista = null;
        for (Registro.Opcion candidata : Registro.colecciones(this)) {
            if (id.equals(candidata.id)) {
                lista = candidata;
                break;
            }
        }
        if (lista == null) {
            mostrarColecciones();
            return;
        }

        Registro.Opcion actual = lista;
        LinearLayout ficha = campos();
        JSONArray items = Registro.movimientosColeccion(this, id);
        accionPagina(ficha, "Añadir movimientos", true, () -> elegirMovimientosColeccion(actual, mesSeleccionado));
        LinearLayout acciones = tarjetaPagina(ficha, 8);
        enlaceAjustes(acciones, "Administrar lista", null, () -> opcionesColeccion(actual, items.length() > 0));
        for (java.util.Map.Entry<String, Registro.ResumenMensual> total : Registro.resumenColeccion(items).entrySet()) {
            String moneda = total.getKey();
            Registro.ResumenMensual resumen = total.getValue();
            LinearLayout importes = tarjetaPagina(ficha, 8);
            texto(importes, moneda + " · " + dinero(BigDecimal.valueOf(resumen.balanceCent, 2), moneda), 18, cristal.tinta, true);
            texto(importes, "Ingresos " + dinero(BigDecimal.valueOf(resumen.ingresosCent, 2), moneda) + " · Gastos "
                + dinero(BigDecimal.valueOf(resumen.gastosCent, 2), moneda), 14, cristal.gris, false);
            if (resumen.pendientes > 0) texto(importes, resumen.pendientes + " por confirmar", 13, cristal.ambar, false);
        }
        if (items.length() == 0) texto(ficha, "Selecciona movimientos existentes para empezar.", 15, cristal.gris, false);
        LinearLayout filas = null;
        String diaAnterior = "";
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            String dia = item.optString("fechaCivil");
            if (!dia.equals(diaAnterior) || filas == null) {
                texto(ficha, LocalDate.parse(dia).format(DateTimeFormatter.ofPattern("d MMM uuuu", COLOMBIA)),
                    13, cristal.gris, true);
                filas = tarjetaPagina(ficha, 4);
                diaAnterior = dia;
            } else separador(filas);
            movimiento(filas, item);
        }
        mostrarPagina(Pagina.COLECCION, id, actual.nombre, ficha);
    }

    private void opcionesColeccion(Registro.Opcion lista, boolean tieneMovimientos) {
        String[] opciones = tieneMovimientos ? new String[]{"Cambiar nombre", "Eliminar lista", "Compartir CSV de esta lista"}
            : new String[]{"Cambiar nombre", "Eliminar lista"};
        new DialogoPrivado().setTitle(lista.nombre).setItems(opciones, (d, w) -> {
            if (w == 0) editarColeccion(lista, this::mostrarColeccion);
            else if (w == 1) new DialogoPrivado().setTitle("¿Eliminar esta lista?")
                .setMessage("Los movimientos seguirán en Actividad.")
                .setNegativeButton("Cancelar", null).setPositiveButton("Eliminar lista", (x, y) -> {
                    Registro.eliminarColeccion(this, lista.id);
                    mostrarColecciones();
                }).show();
            else compartirExportacion("MiDinero-lista-" + LocalDate.now(Registro.BOGOTA) + ".csv",
                "text/csv", null, null, lista.id);
        }).setNegativeButton("Cerrar", null).show();
    }

    private void elegirMovimientosColeccion(Registro.Opcion lista, YearMonth mes) {
        JSONArray todos = Registro.listaMes(this, mes);
        JSONArray actuales = Registro.movimientosColeccion(this, lista.id);
        java.util.Set<String> yaEstan = new java.util.HashSet<>();
        for (int i = 0; i < actuales.length(); i++) yaEstan.add(actuales.optJSONObject(i).optString("id"));
        ArrayList<JSONObject> candidatos = new ArrayList<>();
        ArrayList<String> nombres = new ArrayList<>();
        for (int i = 0; i < todos.length(); i++) {
            JSONObject item = todos.optJSONObject(i);
            if (yaEstan.contains(item.optString("id"))) continue;
            String nombre = item.optString("motivo");
            if (nombre.isEmpty()) nombre = tipoVisible(item);
            nombres.add(item.optString("fechaCivil") + " · " + nombre + " · "
                + dinero(new BigDecimal(item.optString("monto")), item.optString("moneda", CatalogoLocal.COP)));
            candidatos.add(item);
        }
        java.util.Set<String> seleccion = new java.util.HashSet<>();
        AlertDialog.Builder opciones = new DialogoPrivado()
            .setTitle("Añadir movimientos · " + mes.format(DateTimeFormatter.ofPattern("MMMM uuuu", COLOMBIA)))
            .setNeutralButton("Elegir mes", (d, w) -> seleccionarFecha(mes.atDay(1), "Mes de los movimientos",
                elegida -> elegirMovimientosColeccion(lista, YearMonth.from(elegida))))
            .setNegativeButton("Cancelar", null);
        if (candidatos.isEmpty()) opciones.setMessage("No hay movimientos para añadir de este mes.");
        else opciones.setMultiChoiceItems(nombres.toArray(new String[0]), null, (d, w, marcado) -> {
            String id = candidatos.get(w).optString("id");
            if (marcado) seleccion.add(id); else seleccion.remove(id);
        }).setPositiveButton("Añadir", (d, w) -> {
            Registro.agregarAColeccion(this, lista.id, seleccion);
            mostrarColeccion(lista.id);
        });
        opciones.show();
    }

    private void editarColeccionesMovimiento(JSONObject item) {
        ArrayList<Registro.Opcion> listas = Registro.colecciones(this);
        String movimiento = item.optString("id");
        if (listas.isEmpty()) {
            editarColeccion(null, id -> {
                Registro.agregarAColeccion(this, id, java.util.Collections.singleton(movimiento));
                JSONObject actualizado = Registro.detalle(this, movimiento);
                if (actualizado != null) detalleMovimiento(actualizado);
                else volver();
            });
            return;
        }
        java.util.Set<String> seleccion = Registro.coleccionesMovimiento(this, movimiento);
        String[] nombres = new String[listas.size()];
        boolean[] marcadas = new boolean[listas.size()];
        for (int i = 0; i < listas.size(); i++) {
            nombres[i] = listas.get(i).nombre;
            marcadas[i] = seleccion.contains(listas.get(i).id);
        }
        new DialogoPrivado().setTitle("Listas del movimiento").setMultiChoiceItems(nombres, marcadas, (d, w, marcado) -> {
            String id = listas.get(w).id;
            if (marcado) seleccion.add(id); else seleccion.remove(id);
        }).setNegativeButton("Cancelar", null).setPositiveButton("Guardar", (d, w) -> {
            Registro.actualizarColecciones(this, movimiento, seleccion);
            JSONObject actualizado = Registro.detalle(this, movimiento);
            if (actualizado != null) detalleMovimiento(actualizado);
            else volver();
        }).show();
    }

    private void mostrarEtiquetas() {
        LinearLayout ficha = campos();
        ArrayList<Registro.Opcion> etiquetas = Registro.etiquetas(this);
        accionPagina(ficha, "Nueva etiqueta", true, () -> editarEtiqueta(null));
        if (etiquetas.isEmpty())
            texto(ficha, "Crea una etiqueta o añádela desde el detalle de un movimiento.", 15, cristal.gris, false);
        for (Registro.Opcion etiqueta : etiquetas) {
            LinearLayout tarjeta = tarjetaPagina(ficha, 8);
            enlaceAjustes(tarjeta, "#" + etiqueta.nombre, null, () -> opcionesEtiqueta(etiqueta));
        }
        mostrarPagina(Pagina.ETIQUETAS, "", "Etiquetas", ficha);
    }

    private void opcionesEtiqueta(Registro.Opcion etiqueta) {
        String[] acciones = {"Ver movimientos", "Cambiar nombre", "Eliminar etiqueta"};
        new DialogoPrivado().setTitle("#" + etiqueta.nombre).setItems(acciones, (d, i) -> {
            if (i == 0) verMovimientosEtiqueta(etiqueta.nombre);
            else if (i == 1) editarEtiqueta(etiqueta);
            else new DialogoPrivado().setTitle("Eliminar #" + etiqueta.nombre)
                .setMessage("La etiqueta se quitará de todos sus movimientos. Los registros se conservan.")
                .setNegativeButton("Cancelar", null).setPositiveButton("Eliminar", (x, b) -> {
                    Registro.eliminarEtiqueta(this, etiqueta.id);
                    mostrarEtiquetas();
                }).show();
        }).setNegativeButton("Cerrar", null).show();
    }

    private void editarEtiqueta(Registro.Opcion previa) {
        LinearLayout ficha = campos();
        EditText entrada = campo(ficha, "Nombre de la etiqueta", previa == null ? "" : previa.nombre, false);
        entrada.setSingleLine(true);
        AlertDialog dialogo = new DialogoPrivado().setTitle(previa == null ? "Nueva etiqueta" : "Cambiar nombre")
            .setView(envolver(ficha)).setNegativeButton("Cancelar", null).setPositiveButton("Guardar", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                Registro.guardarEtiqueta(this, previa == null ? null : previa.id, entrada.getText().toString());
                dialogo.dismiss();
                mostrarEtiquetas();
            } catch (IllegalArgumentException error) {
                entrada.setError(error.getMessage());
            }
        });
    }

    private void editarEtiquetasMovimiento(JSONObject item) {
        LinearLayout ficha = campos();
        EditText entrada = campo(ficha, "Etiquetas separadas por comas", item.optString("etiquetas"), false);
        texto(ficha, "Ejemplo: #viaje, #reembolsable", 13, cristal.gris, false);
        ArrayList<Registro.Opcion> etiquetas = Registro.etiquetas(this);
        if (!etiquetas.isEmpty()) {
            ArrayList<String> nombres = new ArrayList<>();
            nombres.add("Selecciona una etiqueta");
            for (Registro.Opcion etiqueta : etiquetas) nombres.add(etiqueta.nombre);
            Spinner lista = selector(ficha, "Etiquetas existentes", nombres, 0);
            alSeleccionar(lista, () -> {
                int seleccionada = lista.getSelectedItemPosition();
                if (seleccionada <= 0) return;
                String actual = entrada.getText().toString().trim();
                String nombre = nombres.get(seleccionada);
                if (!Etiquetas.coincide(actual, nombre)) {
                    entrada.setText(actual.isEmpty() ? nombre : actual + ", " + nombre);
                    entrada.setSelection(entrada.length());
                }
                lista.setSelection(0);
            });
        }
        AlertDialog dialogo = new DialogoPrivado().setTitle("Etiquetas del movimiento").setView(envolver(ficha))
            .setNegativeButton("Cancelar", null).setPositiveButton("Guardar", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                String id = item.optString("id");
                Registro.guardarEtiquetas(this, id, entrada.getText().toString());
                dialogo.dismiss();
                JSONObject actualizado = Registro.detalle(this, id);
                if (actualizado != null) detalleMovimiento(actualizado);
                else volver();
            } catch (IllegalArgumentException | IllegalStateException error) {
                entrada.setError(error.getMessage());
            }
        });
    }

    private void verMovimientosEtiqueta(String nombre) {
        consultaActividad = "#" + nombre;
        periodoActividad = 3;
        filtroBanco = "";
        filtroTipo = 0;
        volverInicio();
        mostrar();
        resultadosActividad.post(() -> {
            if (paginaActual == Pagina.INICIO) pantalla.scrollTo(0, Math.max(0, resultadosActividad.getTop() - dp(88)));
        });
    }

    private void encabezadoActividad(TreeSet<String> entidades, int pendientes) {
        TextView titulo = texto(contenido, "Movimientos", 23, cristal.tinta, true);
        titulo.setPadding(0, dp(7), 0, dp(5));
        titulo.setAccessibilityHeading(true);
        LinearLayout filtros = fila(contenido);
        boolean columna = accesosEnColumna();
        if (columna) filtros.setOrientation(LinearLayout.VERTICAL);
        Button cuentas = accion(filtroBanco.isEmpty() ? "Todas las cuentas ▾" : filtroBanco + " ▾",
            false, () -> elegirBanco(entidades));
        Button tipo = accion(TIPOS[filtroTipo] + " ▾", false, this::elegirTipo);
        filtros.addView(cuentas, columna ? new LinearLayout.LayoutParams(-1, -2)
            : new LinearLayout.LayoutParams(0, -2, 3));
        LinearLayout.LayoutParams separacion = columna ? new LinearLayout.LayoutParams(-1, -2)
            : new LinearLayout.LayoutParams(0, -2, 2);
        separacion.setMargins(columna ? 0 : dp(9), columna ? dp(8) : 0, 0, 0);
        filtros.addView(tipo, separacion);
        if (pendientes > 0) {
            String nombre = pendientes == 1 ? "1 movimiento pendiente" : pendientes + " movimientos pendientes";
            Button boton = accion(nombre + "  ›", false, () -> {
                filtroBanco = "";
                cambiarTipo(3);
            });
            boton.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            boton.setBackground(cristal.acceso(false));
            boton.setTextColor(cristal.verde);
            LinearLayout.LayoutParams margen = new LinearLayout.LayoutParams(-1, -2);
            margen.topMargin = dp(5);
            contenido.addView(boton, margen);
        }
    }

    private void mostrarAlcancias() {
        LinearLayout ficha = campos();
        accionPagina(ficha, "Crear alcancía", true, () -> editarAlcancia(null));
        ArrayList<Alcancia> metas = Alcancia.listar(this);
        if (metas.isEmpty()) {
            texto(ficha, "Define una meta y registra cuánto has apartado.", 15, cristal.gris, false);
        }
        boolean discreto = privacidad().getBoolean("ocultar_montos", false);
        LocalDate hoy = hoyAsistente();
        for (Alcancia meta : metas) {
            LinearLayout tarjeta = tarjetaPagina(ficha, 16);
            texto(tarjeta, meta.icono + "  " + meta.nombre, 20, cristal.tinta, true);
            texto(tarjeta, "Fecha límite · " + meta.limite, 14, cristal.gris, false);
            if (!discreto) {
                texto(tarjeta, saldoVisible(meta.guardado, meta.moneda) + " de "
                    + saldoVisible(meta.objetivo, meta.moneda), 17, cristal.tinta, true);
                android.widget.ProgressBar barra = new android.widget.ProgressBar(this, null,
                    android.R.attr.progressBarStyleHorizontal);
                barra.setMax(1000);
                barra.setProgress((int) Math.min(1000, Math.round(meta.guardado * 1000.0 / meta.objetivo)));
                barra.setProgressTintList(ColorStateList.valueOf(cristal.verde));
                barra.setProgressBackgroundTintList(ColorStateList.valueOf(cristal.separador()));
                barra.setContentDescription("Progreso de " + meta.nombre);
                tarjeta.addView(barra, new LinearLayout.LayoutParams(-1, dp(14)));
                String estado = meta.faltante() == 0 ? "Meta alcanzada"
                    : !meta.limite.isAfter(hoy) ? "Pendiente al cierre · " + saldoVisible(meta.faltante(), meta.moneda)
                    : saldoVisible(meta.sugerencia(hoy, true), meta.moneda) + " por quincena o "
                        + saldoVisible(meta.sugerencia(hoy, false), meta.moneda) + " por mes";
                texto(tarjeta, estado, 14, cristal.gris, false);
            }
            if (CanalApp.esPruebas(this)) accionPagina(tarjeta, "Calcular mis aportes", false, () -> planearAportes(meta));
            accionPagina(tarjeta, "Actualizar alcancía", false, () -> editarAlcancia(meta));
        }
        mostrarPagina(Pagina.ALCANCIAS, "", "Alcancías", ficha);
    }

    private void planearAportes(Alcancia meta) {
        LinearLayout ficha = campos();
        LocalDate hoy = LocalDate.now(Registro.BOGOTA);
        Borrador primera = new Borrador();
        Borrador ultima = new Borrador();
        primera.fecha = hoy;
        ultima.fecha = meta.limite.isBefore(hoy) ? hoy : meta.limite;
        selectorFechaAportes(ficha, "Primer aporte", primera);
        selectorFechaAportes(ficha, "Fecha objetivo", ultima);
        Spinner frecuencia = selector(ficha, "Frecuencia", Arrays.asList(PlanPresupuesto.Frecuencia.values()), 0);
        TextView resumen = texto(ficha, "Solo es un cálculo. No cambia tu alcancía ni registra movimientos.",
            14, cristal.gris, false);
        AlertDialog ventana = new DialogoPrivado().setTitle("Calcular mis aportes")
            .setView(envolver(ficha)).setNegativeButton("Cerrar", null).setPositiveButton("Calcular", null).show();
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (primera.fecha.isBefore(hoy)) {
                resumen.setText("El primer aporte debe ser hoy o en el futuro.");
                return;
            }
            try {
                PlanPresupuesto.Aporte aporte = PlanPresupuesto.aporte(meta.faltante(), primera.fecha, ultima.fecha,
                    (PlanPresupuesto.Frecuencia) frecuencia.getSelectedItem());
                if (aporte.aportes == 0) { resumen.setText("La meta ya se alcanzó."); return; }
                String monto = montoPlanAportes(aporte, meta.moneda);
                resumen.setText(monto + ". No se registró ningún aporte.");
            } catch (IllegalArgumentException error) {
                resumen.setText(error.getMessage());
            }
        });
    }

    private String montoPlanAportes(PlanPresupuesto.Aporte aporte, String moneda) {
        if (aporte.conCentavoAdicional == 0)
            return aporte.aportes + " aporte(s) de " + saldoVisible(aporte.normal, moneda);
        return aporte.conCentavoAdicional + " aporte(s) de " + saldoVisible(aporte.normal + 1, moneda)
            + " y " + (aporte.aportes - aporte.conCentavoAdicional) + " de " + saldoVisible(aporte.normal, moneda);
    }

    private void selectorFechaAportes(LinearLayout ficha, String titulo, Borrador fecha) {
        Button boton = accion(titulo + " · " + fecha.fecha, false, () -> {});
        ficha.addView(boton);
        boton.setOnClickListener(v -> new DatePickerDialog(this, (d, y, m, dia) -> {
            fecha.fecha = LocalDate.of(y, m + 1, dia);
            boton.setText(titulo + " · " + fecha.fecha);
        }, fecha.fecha.getYear(), fecha.fecha.getMonthValue() - 1, fecha.fecha.getDayOfMonth()).show());
    }

    private void editarAlcancia(Alcancia existente) {
        LinearLayout ficha = campos();
        String moneda = existente == null ? monedaSeleccionada : existente.moneda;
        EditText nombre = campo(ficha, "Nombre de la meta", existente == null ? "" : existente.nombre, false);
        EditText objetivo = campo(ficha, "Objetivo en " + moneda,
            existente == null ? "" : decimalMonto(existente.objetivo), true);
        EditText ahorro = campo(ficha, "Ya apartado en " + moneda,
            existente == null ? "0" : decimalMonto(existente.guardado), true);
        Spinner icono = selector(ficha, "Ícono", Arrays.asList(Alcancia.ICONOS),
            existente == null ? 0 : Math.max(0, Arrays.asList(Alcancia.ICONOS).indexOf(existente.icono)));
        Borrador fecha = new Borrador();
        fecha.fecha = existente == null ? hoyAsistente().plusMonths(3) : existente.limite;
        Button limite = accion("Fecha límite · " + fecha.fecha, false, () -> {});
        ficha.addView(limite);
        limite.setOnClickListener(v -> new DatePickerDialog(this, (d, y, m, dia) -> {
            fecha.fecha = LocalDate.of(y, m + 1, dia);
            limite.setText("Fecha límite · " + fecha.fecha);
        }, fecha.fecha.getYear(), fecha.fecha.getMonthValue() - 1, fecha.fecha.getDayOfMonth()).show());
        AlertDialog.Builder editor = new DialogoPrivado().setTitle(existente == null ? "Crear alcancía" : "Actualizar alcancía")
            .setView(envolver(ficha)).setNegativeButton("Cancelar", null).setPositiveButton("Guardar", null);
        if (existente != null) editor.setNeutralButton("Eliminar meta", (d, w) -> new DialogoPrivado()
            .setTitle("¿Eliminar la alcancía?").setMessage(existente.nombre)
            .setNegativeButton("Cancelar", null).setPositiveButton("Eliminar", (dialogo, cual) -> {
                Alcancia.quitar(this, existente.id);
                mostrarAlcancias();
            }).show());
        AlertDialog ventana = editor.show();
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String titulo = nombre.getText().toString().trim();
            if (titulo.isEmpty() || titulo.length() > 60) {
                nombre.setError("Usa entre 1 y 60 caracteres");
                return;
            }
            Long total = leerMonto(objetivo.getText().toString(), false);
            Long guardado = leerMonto(ahorro.getText().toString(), true);
            if (total == null || guardado == null) {
                (total == null ? objetivo : ahorro).setError("Revisa el monto");
                return;
            }
            try {
                Alcancia.guardar(this, new Alcancia(existente == null ? null : existente.id, titulo, total, guardado,
                    fecha.fecha, (String) icono.getSelectedItem(), moneda));
                ventana.dismiss();
                mostrarAlcancias();
            } catch (android.database.sqlite.SQLiteException | IllegalStateException error) {
                avisoModal("No se pudo guardar", "Revisa esta alcancía y vuelve a intentarlo.");
            }
        });
    }

    private String decimalMonto(long centavos) {
        return BigDecimal.valueOf(centavos, 2).stripTrailingZeros().toPlainString();
    }

    private YearMonth mesDeProyeccion(String valor) {
        try { return YearMonth.parse(valor); }
        catch (java.time.DateTimeException error) { return YearMonth.now(Registro.BOGOTA); }
    }

    private void mostrarProyeccionCaja(YearMonth mesReporte) {
        final LocalDate hoy = LocalDate.now(Registro.BOGOTA);
        final LocalDate hasta = hoy.plusDays(29);
        LinearLayout ficha = campos();
        DateTimeFormatter fecha = DateTimeFormatter.ofPattern("d MMM uuuu", COLOMBIA);
        texto(ficha, hoy.format(fecha) + " al " + hasta.format(fecha) + " · COP", 15, cristal.gris, true);
        texto(ficha, "Estimación de 30 días. No crea ni confirma movimientos.", 14, cristal.gris, false);
        if (privacidad().getBoolean("ocultar_montos", false)) {
            texto(ficha, "El modo discreto oculta los montos y el detalle de la proyección.", 15, cristal.gris, false);
            mostrarPagina(Pagina.PROYECCION_CAJA, mesReporte.toString(), "Calendario de caja", ficha);
            return;
        }
        LinearLayout resultado = campos();
        ficha.addView(resultado);
        texto(resultado, "Calculando saldo y vencimientos…", 14, cristal.gris, false);
        accionPagina(ficha, "Actualizar proyección", false, () -> mostrarProyeccionCaja(mesReporte));
        mostrarPagina(Pagina.PROYECCION_CAJA, mesReporte.toString(), "Calendario de caja", ficha);
        final View vista = lienzoVisible;
        final android.content.Context app = getApplicationContext();
        new Thread(() -> {
            ProyeccionCaja.Plan plan;
            try { plan = ProyeccionCajaLocal.leer(app, hoy, hasta); }
            catch (RuntimeException error) { plan = null; }
            final ProyeccionCaja.Plan calculada = plan;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed() || vista != lienzoVisible || requiereDesbloqueo()) return;
                resultado.removeAllViews();
                if (privacidad().getBoolean("ocultar_montos", false)) return;
                if (calculada == null) {
                    texto(resultado, "No se pudo calcular con estos datos. Intenta actualizar la proyección.",
                        15, cristal.gris, false);
                    return;
                }
                LinearLayout resumen = tarjetaPagina(resultado, 16);
                texto(resumen, "Saldo confirmado de hoy · " + montoProyeccion(calculada.inicial), 16, cristal.tinta, true);
                texto(resumen, "Saldo estimado al cierre · " + montoProyeccion(calculada.finalEstimado),
                    18, calculada.finalEstimado < 0 ? cristal.rojo : cristal.verde, true);
                texto(resumen, "Solo cuentas activas de saldo y en COP. Descuenta bolsillos; excluye cupos de crédito.",
                    14, cristal.gris, false);
                texto(resumen, "Marca las cuotas ya pagadas en Compromisos. No registres el mismo pago como cuota y como recurrencia: son agendas separadas.",
                    14, cristal.gris, false);
                if (calculada.dias.isEmpty()) {
                    texto(resultado, "No hay cambios confirmados ni cobros o pagos previstos en estas fechas.",
                        15, cristal.gris, false);
                }
                long saldo = calculada.inicial;
                for (ProyeccionCaja.Dia dia : calculada.dias) {
                    saldo = Math.addExact(saldo, Math.addExact(dia.confirmado, dia.previsto));
                    LinearLayout tarjeta = tarjetaPagina(resultado, 14);
                    texto(tarjeta, dia.fecha.format(fecha), 17, cristal.tinta, true).setAccessibilityHeading(true);
                    for (ProyeccionCaja.Apunte a : dia.detalles)
                        texto(tarjeta, (a.confirmado ? "Confirmado" : "Previsto") + " · " + a.nombre
                            + " · " + (a.cent >= 0 ? "+" : "−") + montoProyeccion(Math.abs(a.cent)), 14, cristal.tinta, false);
                    if (dia.omitidosDetalle > 0)
                        texto(tarjeta, "+" + dia.omitidosDetalle + " apuntes incluidos en el total de este día.",
                            14, cristal.gris, false);
                    texto(tarjeta, "Saldo estimado · " + montoProyeccion(saldo),
                        15, saldo < 0 ? cristal.rojo : cristal.tinta, true);
                }
            });
        }, "MiDinero-calendario-caja").start();
    }

    private String montoProyeccion(long centavos) {
        return dinero(BigDecimal.valueOf(centavos, 2), CatalogoLocal.COP);
    }

    private void herramientasNegocioPrivado(YearMonth mes) {
        if (!CanalApp.esPruebas(this)) return;
        final String moneda = monedaSeleccionada;
        LinearLayout ficha = campos();
        texto(ficha, "Consultas y notas privadas · " + mes + " · " + moneda, 16, cristal.tinta, true);
        texto(ficha, "No generan movimientos, no envían pagos y no cambian saldos.", 14, cristal.gris, false);
        accionPagina(ficha, "Comisiones previstas, ganadas y recibidas", false, () -> comisionesNegocio(mes, moneda));
        accionPagina(ficha, "Cuadre manual de efectivo COP", false, this::contarEfectivoNegocio);
        accionPagina(ficha, "Aportes y retiros del dueño", false, () -> aportesNegocio(mes, moneda));
        accionPagina(ficha, "Resultado por hora de un turno", false, () -> turnoNegocio(mes, moneda));
        accionPagina(ficha, "Comparar GMF estimado con un cargo", false, () -> compararGmfNegocio(mes));
        new DialogoPrivado().setTitle("Herramientas de negocio").setView(envolver(ficha))
            .setNegativeButton("Cerrar", null).show();
    }

    private ArrayList<JSONObject> movimientosNegocio(YearMonth mes, String moneda,
                                                       java.util.function.Predicate<JSONObject> criterio) {
        JSONArray consulta = Registro.listaMes(this, mes, moneda);
        ArrayList<JSONObject> salida = new ArrayList<>();
        for (int i = 0; i < consulta.length(); i++) {
            JSONObject item = consulta.optJSONObject(i);
            if (item != null && criterio.test(item)) salida.add(item);
        }
        return salida;
    }

    private String etiquetaMovimientoNegocio(JSONObject item) {
        String nombre = item.optString("motivo").trim();
        if (nombre.length() > 80) nombre = nombre.substring(0, 80) + "…";
        return item.optString("fechaCivil") + " · " + (nombre.isEmpty() ? tipoVisible(item) : nombre)
            + " · " + saldoVisible(NegocioExtrasLocal.movimientoCent(item), item.optString("moneda", CatalogoLocal.COP));
    }

    private void elegirMovimientoNegocio(String titulo, List<JSONObject> opciones,
                                         java.util.function.Consumer<JSONObject> elegir) {
        if (opciones.isEmpty()) { avisoModal("Sin movimientos compatibles", "Revisa el mes o la cuenta elegida."); return; }
        String[] rotulos = new String[opciones.size()];
        for (int i = 0; i < opciones.size(); i++) rotulos[i] = etiquetaMovimientoNegocio(opciones.get(i));
        new DialogoPrivado().setTitle(titulo).setItems(rotulos, (d, i) -> elegir.accept(opciones.get(i)))
            .setNegativeButton("Cancelar", null).show();
    }

    private void comisionesNegocio(YearMonth mes, String moneda) {
        LinearLayout ficha = campos();
        texto(ficha, "Seguimiento para " + mes + " · " + moneda + ". Cada comisión ocupa solo un estado. "
            + "Marcar Recibida no crea un ingreso.", 15, cristal.gris, false);
        List<NegocioExtrasLocal.Comision> lista = NegocioExtrasLocal.comisiones(this, mes, moneda);
        long[] total = new long[3];
        for (NegocioExtrasLocal.Comision comision : lista) total[comision.etapa] += comision.montoCent;
        for (int i = 0; i < total.length; i++)
            texto(ficha, NegocioExtrasLocal.ETAPAS[i] + " · " + saldoVisible(total[i], moneda), 16, cristal.tinta, true);
        AlertDialog[] dialogo = new AlertDialog[1];
        accionPagina(ficha, "Añadir comisión", true, () -> {
            dialogo[0].dismiss(); editarComisionNegocio(mes, moneda, null);
        });
        for (NegocioExtrasLocal.Comision comision : lista) {
            LinearLayout tarjeta = tarjetaPagina(ficha, 12);
            texto(tarjeta, comision.nombre + " · " + saldoVisible(comision.montoCent, moneda), 16, cristal.tinta, true);
            JSONObject recibo = comision.vinculo.isEmpty() ? null : Registro.detalle(this, comision.vinculo);
            String relacion = comision.vinculo.isEmpty() ? "" : NegocioExtrasLocal.contabilizado(recibo, "ingreso")
                ? " · Ingreso vinculado: " + etiquetaMovimientoNegocio(recibo) : " · El ingreso vinculado ya no está disponible";
            texto(tarjeta, NegocioExtrasLocal.ETAPAS[comision.etapa] + relacion, 14, cristal.gris, false);
            accionPagina(tarjeta, "Editar comisión", false, () -> {
                dialogo[0].dismiss(); editarComisionNegocio(mes, moneda, comision);
            });
        }
        dialogo[0] = new DialogoPrivado().setTitle("Comisiones").setView(envolver(ficha)).setNegativeButton("Cerrar", null).show();
    }

    private void editarComisionNegocio(YearMonth mes, String moneda, NegocioExtrasLocal.Comision actual) {
        LinearLayout ficha = campos();
        EditText nombre = campo(ficha, "Nombre · máximo 80 caracteres", actual == null ? "" : actual.nombre, false);
        EditText monto = campo(ficha, "Monto " + moneda + " sin miles", actual == null ? ""
            : BigDecimal.valueOf(actual.montoCent, 2).toPlainString(), false);
        Spinner etapa = selector(ficha, "Estado de la comisión", Arrays.asList(NegocioExtrasLocal.ETAPAS),
            actual == null ? 0 : actual.etapa);
        String[] vinculo = {actual == null ? "" : actual.vinculo};
        TextView vinculada = texto(ficha, vinculo[0].isEmpty() ? "Sin ingreso vinculado" : "Ingreso vinculado", 14, cristal.gris, false);
        accionPagina(ficha, "Elegir ingreso confirmado (opcional)", false, () -> {
            if (etapa.getSelectedItemPosition() != 2) {
                avisoModal("Solo las recibidas pueden vincularse", "Cambia el estado a Recibida para vincular un ingreso existente.");
                return;
            }
            elegirMovimientoNegocio("Ingreso ya registrado", movimientosNegocio(mes, moneda,
                item -> NegocioExtrasLocal.contabilizado(item, "ingreso")), item -> {
                    vinculo[0] = item.optString("id");
                    vinculada.setText(etiquetaMovimientoNegocio(item));
                });
        });
        accionPagina(ficha, "Quitar vínculo", false, () -> { vinculo[0] = ""; vinculada.setText("Sin ingreso vinculado"); });
        AlertDialog.Builder editor = new DialogoPrivado().setTitle("Registro de comisión").setView(envolver(ficha))
            .setNegativeButton("Volver", (d, w) -> comisionesNegocio(mes, moneda)).setPositiveButton("Guardar", null);
        if (actual != null) editor.setNeutralButton("Quitar comisión", (d, w) -> new DialogoPrivado()
            .setTitle("¿Quitar esta comisión?").setMessage("No se tocará el ingreso vinculado.")
            .setNegativeButton("Cancelar", (a, b) -> comisionesNegocio(mes, moneda))
            .setPositiveButton("Quitar", (a, b) -> { NegocioExtrasLocal.quitarComision(this, actual.id); comisionesNegocio(mes, moneda); }).show());
        AlertDialog dialogo = editor.show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                NegocioExtrasLocal.guardarComision(this, actual == null ? null : actual.id, nombre.getText().toString(),
                    moneda, NegocioExtrasLocal.centavos(monto.getText().toString()), etapa.getSelectedItemPosition(), vinculo[0], mes);
                dialogo.dismiss(); comisionesNegocio(mes, moneda);
            } catch (IllegalArgumentException | ArithmeticException error) {
                avisoModal("Revisa la comisión", error.getMessage());
            }
        });
    }

    private void contarEfectivoNegocio() {
        ArrayList<Registro.Opcion> opciones = new ArrayList<>();
        for (CuentasLocales.Saldo cuenta : saldosHoy()) if (cuenta.activa && cuenta.efectivo && CatalogoLocal.COP.equals(cuenta.moneda))
            opciones.add(new Registro.Opcion(cuenta.id, cuenta.nombre));
        if (opciones.isEmpty()) { avisoModal("Sin cuenta de efectivo COP", "Crea o activa una cuenta de efectivo para compararla."); return; }
        LinearLayout ficha = campos();
        texto(ficha, "Solo una comparación con el saldo registrado de hoy. En blanco equivale a 0.", 14, cristal.gris, false);
        Spinner cuenta = selector(ficha, "Cuenta de efectivo", opciones, 0);
        EditText[] campos = new EditText[NegocioExtrasLocal.DENOMINACIONES_COP.length];
        for (int i = 0; i < campos.length; i++)
            campos[i] = campo(ficha, "Unidades de " + dinero(BigDecimal.valueOf(NegocioExtrasLocal.DENOMINACIONES_COP[i])), "", false);
        AlertDialog dialogo = new DialogoPrivado().setTitle("Contar billetes y monedas COP").setView(envolver(ficha))
            .setNegativeButton("Cerrar", null).setPositiveButton("Comparar", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                int[] cantidades = new int[campos.length];
                for (int i = 0; i < cantidades.length; i++) {
                    String valor = campos[i].getText().toString().trim();
                    if (!valor.isEmpty() && !valor.matches("\\d{1,6}")) {
                        campos[i].setError("Ingresa una cantidad entera de 0 a 999999."); return;
                    }
                    cantidades[i] = valor.isEmpty() ? 0 : Integer.parseInt(valor);
                }
                long contado = NegocioExtrasLocal.arqueo(cantidades);
                String id = ((Registro.Opcion) cuenta.getSelectedItem()).id;
                CuentasLocales.Saldo saldo = CuentasLocales.buscarSaldo(saldosHoy(), id);
                if (saldo == null || !saldo.activa || !saldo.efectivo || !CatalogoLocal.COP.equals(saldo.moneda))
                    throw new IllegalArgumentException("La cuenta de efectivo ya no está disponible.");
                long dif = Math.subtractExact(contado, saldo.total);
                avisoModal("Resultado del arqueo", "Contado: " + saldoVisible(contado, "COP") + "\nRegistrado: "
                    + saldoVisible(saldo.total, "COP") + "\nDiferencia (contado − registrado): " + saldoVisible(dif, "COP")
                    + "\nNo se guardó ni cambió ningún registro.");
            } catch (IllegalArgumentException | ArithmeticException error) { avisoModal("Revisa el arqueo", error.getMessage()); }
        });
    }

    private void aportesNegocio(YearMonth mes, String moneda) {
        ArrayList<JSONObject> opciones = movimientosNegocio(mes, moneda, item -> NegocioExtrasLocal.admiteMarca(item, 1)
            || NegocioExtrasLocal.admiteMarca(item, 2) || NegocioExtrasLocal.admiteMarca(item, 3));
        java.util.Map<String, Integer> marcas = NegocioExtrasLocal.marcas(this);
        long[] total = new long[4];
        for (JSONObject item : opciones) {
            int marca = marcas.getOrDefault(item.optString("id"), 0);
            if (marca >= 1 && marca <= 3 && NegocioExtrasLocal.admiteMarca(item, marca))
                total[marca] += NegocioExtrasLocal.movimientoCent(item);
        }
        LinearLayout ficha = campos();
        texto(ficha, mes + " · " + moneda + ". Solo se suman los movimientos confirmados que marcaste explícitamente.",
            14, cristal.gris, false);
        texto(ficha, "Aportes del dueño: " + saldoVisible(total[1], moneda), 16, cristal.tinta, true);
        texto(ficha, "Retiros del dueño: " + saldoVisible(total[2], moneda), 16, cristal.tinta, true);
        texto(ficha, "Ventas marcadas: " + saldoVisible(total[3], moneda), 16, cristal.tinta, true);
        texto(ficha, "La etiqueta no cambia las cuentas, los montos ni el reporte contable original.", 14, cristal.gris, false);
        AlertDialog[] ventana = new AlertDialog[1];
        accionPagina(ficha, "Etiquetar un movimiento", false, () -> elegirMovimientoNegocio("Elige un movimiento confirmado",
            opciones, item -> {
                ArrayList<Integer> codigos = new ArrayList<>();
                for (int codigo = 0; codigo < NegocioExtrasLocal.MARCAS.length; codigo++)
                    if (NegocioExtrasLocal.admiteMarca(item, codigo)) codigos.add(codigo);
                String[] etiquetas = new String[codigos.size()];
                for (int i = 0; i < etiquetas.length; i++) etiquetas[i] = NegocioExtrasLocal.MARCAS[codigos.get(i)];
                int marcada = Math.max(0, codigos.indexOf(marcas.getOrDefault(item.optString("id"), 0)));
                new DialogoPrivado().setTitle("Cambiar solo la etiqueta").setSingleChoiceItems(etiquetas, marcada, (d, i) -> {
                    try {
                        NegocioExtrasLocal.marcarPropietario(this, item.optString("id"), codigos.get(i));
                        d.dismiss(); ventana[0].dismiss(); aportesNegocio(mes, moneda);
                    } catch (IllegalArgumentException error) { avisoModal("No se pudo etiquetar", error.getMessage()); }
                }).setNegativeButton("Cancelar", null).show();
            }));
        ventana[0] = new DialogoPrivado().setTitle("Aportes, retiros y ventas").setView(envolver(ficha))
            .setNegativeButton("Cerrar", null).show();
    }

    private void turnoNegocio(YearMonth mes, String moneda) {
        ArrayList<JSONObject> opciones = movimientosNegocio(mes, moneda, item -> NegocioExtrasLocal.admiteTurno(item, moneda));
        if (opciones.isEmpty()) { avisoModal("Sin movimientos para el turno", "Selecciona un mes con ingresos o gastos confirmados."); return; }
        LinearLayout ficha = campos();
        texto(ficha, "Selecciona ingresos y gastos ya anotados para ese turno. No se guarda ubicación ni se modifican los movimientos.",
            14, cristal.gris, false);
        EditText duracion = campo(ficha, "Duración del turno en minutos", "", false);
        boolean[] elegidos = new boolean[opciones.size()];
        String[] etiquetas = new String[opciones.size()];
        for (int i = 0; i < opciones.size(); i++)
            etiquetas[i] = ("ingreso".equals(opciones.get(i).optString("tipo")) ? "+ " : "− ") + etiquetaMovimientoNegocio(opciones.get(i));
        TextView detalle = texto(ficha, "Sin movimientos seleccionados.", 14, cristal.gris, false);
        accionPagina(ficha, "Elegir movimientos del turno", false, () -> {
            boolean[] borrador = elegidos.clone();
            new DialogoPrivado().setTitle("Elegir ingresos y gastos")
                .setMultiChoiceItems(etiquetas, borrador, (d, i, valor) -> borrador[i] = valor)
                .setNegativeButton("Cancelar", null).setPositiveButton("Aceptar", (d, n) -> {
                    System.arraycopy(borrador, 0, elegidos, 0, elegidos.length);
                    int cantidad = 0; for (boolean elegido : elegidos) if (elegido) cantidad++;
                    detalle.setText(cantidad + " movimientos elegidos.");
                }).show();
        });
        AlertDialog dialogo = new DialogoPrivado().setTitle("Resultado por hora").setView(envolver(ficha))
            .setNegativeButton("Cerrar", null).setPositiveButton("Calcular", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                int minutos = Integer.parseInt(duracion.getText().toString().trim());
                int cantidad = 0;
                long neto = 0;
                for (int i = 0; i < elegidos.length; i++) if (elegidos[i]) {
                    JSONObject vigente = Registro.detalle(this, opciones.get(i).optString("id"));
                    if (!NegocioExtrasLocal.admiteTurno(vigente, moneda)) throw new IllegalArgumentException("Un movimiento elegido cambió o ya no está disponible.");
                    cantidad++;
                    long valor = NegocioExtrasLocal.movimientoCent(vigente);
                    neto = Math.addExact(neto, "ingreso".equals(vigente.optString("tipo")) ? valor : -valor);
                }
                if (cantidad == 0) throw new IllegalArgumentException("Elige al menos un ingreso o gasto.");
                BigDecimal porHora = NegocioExtrasLocal.hora(neto, minutos);
                avisoModal("Neto del turno", "Neto de los movimientos elegidos: " + saldoVisible(neto, moneda)
                    + "\nPor hora: " + saldoVisible(porHora.movePointRight(2).longValueExact(), moneda)
                    + "\nLos gastos restan y el resultado puede ser negativo.");
            } catch (NumberFormatException error) { duracion.setError("Escribe minutos enteros, de 1 a 1.440."); }
            catch (IllegalArgumentException | ArithmeticException error) { avisoModal("Revisa el turno", error.getMessage()); }
        });
    }

    private void compararGmfNegocio(YearMonth mes) {
        elegirMovimientoNegocio("Selecciona un movimiento con estimación GMF", movimientosNegocio(mes, "COP",
            NegocioExtrasLocal::admiteEstimacion), estimado -> {
                ArrayList<JSONObject> cargos = movimientosNegocio(mes, "COP", item -> NegocioExtrasLocal.admiteCargo(estimado, item));
                elegirMovimientoNegocio("Elige tú el cargo real ya registrado", cargos, cargo -> {
                    JSONObject actualEstimado = Registro.detalle(this, estimado.optString("id"));
                    JSONObject actualCargo = Registro.detalle(this, cargo.optString("id"));
                    if (!NegocioExtrasLocal.admiteCargo(actualEstimado, actualCargo)) {
                        avisoModal("No se puede comparar", "El movimiento, la estimación o la cuenta ya no coincide."); return;
                    }
                    long previsto = actualEstimado.optLong("gmfCent");
                    long real = NegocioExtrasLocal.movimientoCent(actualCargo);
                    avisoModal("Comparación de GMF", "Estimación guardada: " + saldoVisible(previsto, "COP")
                        + "\nCargo elegido: " + saldoVisible(real, "COP") + "\nDiferencia (cargo − estimación): "
                        + saldoVisible(real - previsto, "COP") + "\nNo verifica que el cargo sea GMF y no altera movimientos.");
                });
            });
    }

    private void vistasAvanzadas(YearMonth mes) {
        if (!CanalApp.esPruebas(this)) return;
        final String moneda = monedaSeleccionada;
        LinearLayout ficha = campos();
        texto(ficha, mes + " · " + moneda + " · Funciona sin red y no modifica saldos.", 15, cristal.gris, false);
        accionPagina(ficha, "Gastos inusuales por categoría", false, () -> gastosInusuales(mes, moneda));
        accionPagina(ficha, "Gasto por día y hora real", false, () -> gastoDiaHora(mes, moneda));
        accionPagina(ficha, "Última actividad por cuenta", false, this::ultimaActividadCuentas);
        accionPagina(ficha, "Filtros de informes guardados", false, () -> filtrosInforme(mes, moneda));
        new DialogoPrivado().setTitle("Vistas avanzadas").setView(envolver(ficha))
            .setNegativeButton("Cerrar", null).show();
    }

    private ArrayList<Registro.Opcion> categoriasVistas() {
        ArrayList<Registro.Opcion> opciones = Registro.categorias(this);
        opciones.add(0, new Registro.Opcion("", "Sin categoría"));
        opciones.add(0, new Registro.Opcion(VistasLocales.CUALQUIERA, "Todas las categorías"));
        return opciones;
    }

    private ArrayList<JSONObject> gastosVistas(YearMonth mes, String moneda, String categoria) {
        JSONArray datos = Registro.listaMes(this, mes, moneda);
        ArrayList<JSONObject> gastos = new ArrayList<>();
        for (int i = 0; i < datos.length(); i++) {
            JSONObject item = datos.optJSONObject(i);
            if (VistasLocales.gasto(item) && (VistasLocales.CUALQUIERA.equals(categoria)
                    || categoria.equals(item.optString("categoriaId")))) gastos.add(item);
        }
        return gastos;
    }

    private void gastosInusuales(YearMonth mes, String moneda) {
        LinearLayout ficha = campos();
        ArrayList<Registro.Opcion> opciones = categoriasVistas();
        opciones.remove(0);
        texto(ficha, "Un gasto puede verse inusual si supera dos veces la mediana de gastos confirmados de la categoría, "
            + "en la misma moneda. Es una referencia local: no cambia registros ni envía avisos.", 14, cristal.gris, false);
        Spinner categoria = selector(ficha, "Categoría", opciones, 0);
        Spinner base = selector(ficha, "Historial anterior al mes del informe", Arrays.asList("3 meses completos", "6 meses completos"), 0);
        LinearLayout resultado = campos();
        accionPagina(ficha, "Calcular referencia", false, () -> {
            String id = ((Registro.Opcion) categoria.getSelectedItem()).id;
            int meses = base.getSelectedItemPosition() == 0 ? 3 : 6;
            YearMonth actual = YearMonth.from(hoyAsistente());
            YearMonth corte = mes.isAfter(actual) ? actual : mes;
            ArrayList<Long> historico = new ArrayList<>();
            for (int i = meses; i >= 1; i--) for (JSONObject gasto : gastosVistas(corte.minusMonths(i), moneda, id))
                historico.add(VistasLocales.centavos(gasto));
            Long umbral = VistasLocales.umbral(historico);
            resultado.removeAllViews();
            texto(resultado, "Base: " + corte.minusMonths(meses) + " a " + corte.minusMonths(1)
                + " · " + historico.size() + " gastos en " + moneda, 14, cristal.gris, false);
            if (umbral == null) {
                texto(resultado, "Datos insuficientes: hacen falta al menos 5 gastos en esa categoría.", 15, cristal.ambar, true);
                return;
            }
            texto(resultado, "Umbral: más de " + saldoVisible(umbral, moneda), 15, cristal.tinta, true);
            int total = 0;
            for (JSONObject gasto : gastosVistas(mes, moneda, id)) {
                long monto = VistasLocales.centavos(gasto);
                if (!VistasLocales.inusual(monto, umbral)) continue;
                total++;
                if (total > 30) continue;
                LinearLayout item = tarjetaPagina(resultado, 10);
                texto(item, "Inusual en esta referencia · " + gasto.optString("fechaCivil") + " · "
                    + saldoVisible(monto, moneda), 14, cristal.ambar, true);
                texto(item, gasto.optString("motivo", "Gasto"), 14, cristal.gris, false);
            }
            texto(resultado, total == 0 ? "No hay gastos por encima del umbral en este mes."
                : total + " gastos por encima del umbral" + (total > 30 ? " · se muestran 30" : "") + ".",
                14, cristal.gris, false);
        });
        ficha.addView(resultado);
        new DialogoPrivado().setTitle("Gastos inusuales").setView(envolver(ficha)).setNegativeButton("Cerrar", null).show();
    }

    private void gastoDiaHora(YearMonth mes, String moneda) {
        LinearLayout ficha = campos();
        ArrayList<JSONObject> gastos = gastosVistas(mes, moneda, VistasLocales.CUALQUIERA);
        long[] dia = new long[7], franja = new long[5];
        int sinHora = 0;
        for (JSONObject gasto : gastos) {
            LocalDate fecha = LocalDate.parse(gasto.optString("fechaCivil"));
            int tramo = VistasLocales.franja(VistasLocales.hora(this, gasto));
            long cent = VistasLocales.centavos(gasto);
            dia[VistasLocales.dia(fecha)] += cent;
            franja[tramo] += cent;
            if (tramo == 4) sinHora++;
        }
        texto(ficha, "Se usa la fecha del gasto, no el momento en que se registró ni la hora de un aviso. "
            + "Las horas se muestran solo cuando tú confirmaste la hora real.", 14, cristal.gris, false);
        String[] dias = {"Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"};
        String[] rangos = {"00:00–05:59", "06:00–11:59", "12:00–17:59", "18:00–23:59", "Sin hora real"};
        texto(ficha, "Por día de la semana", 16, cristal.tinta, true);
        for (int i = 0; i < dias.length; i++) texto(ficha, dias[i] + " · " + saldoVisible(dia[i], moneda), 14, cristal.gris, false);
        texto(ficha, "Por franja · hora de Colombia", 16, cristal.tinta, true);
        for (int i = 0; i < rangos.length; i++) texto(ficha, rangos[i] + " · " + saldoVisible(franja[i], moneda), 14, cristal.gris, false);
        texto(ficha, sinHora + " gastos sin una hora real confirmada.", 14, cristal.gris, false);
        AlertDialog[] dialogo = new AlertDialog[1];
        if (!gastos.isEmpty()) accionPagina(ficha, "Indicar hora real de un gasto", false, () -> {
            String[] rotulos = new String[gastos.size()];
            for (int i = 0; i < gastos.size(); i++) {
                JSONObject g = gastos.get(i);
                rotulos[i] = g.optString("fechaCivil") + " · " + g.optString("motivo") + " · "
                    + saldoVisible(VistasLocales.centavos(g), moneda);
            }
            new DialogoPrivado().setTitle("Elige un gasto confirmado").setItems(rotulos, (d, n) ->
                confirmarHoraVista(gastos.get(n), () -> { dialogo[0].dismiss(); gastoDiaHora(mes, moneda); }))
                .setNegativeButton("Cancelar", null).show();
        });
        dialogo[0] = new DialogoPrivado().setTitle("Gastos por día y hora").setView(envolver(ficha))
            .setNegativeButton("Cerrar", null).show();
    }

    private void confirmarHoraVista(JSONObject gasto, Runnable alGuardar) {
        LinearLayout ficha = campos();
        java.time.LocalDateTime actual = VistasLocales.hora(this, gasto);
        texto(ficha, "Indícala solo si conoces la hora real del gasto. No se modifica la fecha ni el saldo.",
            14, cristal.gris, false);
        EditText entrada = campo(ficha, "Hora real de Colombia · HH:mm", actual == null ? ""
            : actual.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")), false);
        AlertDialog ventana = new DialogoPrivado().setTitle("Hora de " + gasto.optString("fechaCivil")).setView(envolver(ficha))
            .setNegativeButton("Cancelar", null).setNeutralButton("Dejar sin hora", null).setPositiveButton("Guardar hora", null).show();
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try { guardarHoraVista(gasto, VistasLocales.hora24(entrada.getText().toString().trim()), ventana, alGuardar); }
            catch (IllegalArgumentException error) { entrada.setError(error.getMessage()); }
        });
        ventana.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> guardarHoraVista(gasto, null, ventana, alGuardar));
    }

    private void guardarHoraVista(JSONObject anterior, java.time.LocalTime hora, AlertDialog ventana, Runnable alGuardar) {
        JSONObject vigente = Registro.detalle(this, anterior.optString("id"));
        if (!VistasLocales.gasto(vigente) || !anterior.optString("fechaCivil").equals(vigente.optString("fechaCivil"))
                || !VistasLocales.guardarHora(this, vigente, hora)) {
            avisoModal("No se guardó la hora", "Revisa que el gasto todavía exista con la misma fecha.");
            return;
        }
        ventana.dismiss();
        alGuardar.run();
    }

    private void ultimaActividadCuentas() {
        LinearLayout ficha = campos();
        LocalDate hoy = hoyAsistente();
        java.util.Map<String, LocalDate> fechas = VistasLocales.actividad(this, hoy);
        texto(ficha, "Último ingreso, gasto o traslado confirmado hasta " + hoy
            + ". Los movimientos pendientes y los saldos iniciales no cuentan.", 14, cristal.gris, false);
        for (CuentasLocales.Saldo cuenta : saldosHoy()) {
            LocalDate ultima = fechas.get(cuenta.id);
            long dias = VistasLocales.antiguedad(ultima, hoy);
            LinearLayout tarjeta = tarjetaPagina(ficha, 12);
            texto(tarjeta, cuenta.nombre + " · " + cuenta.moneda + (cuenta.activa ? "" : " · archivada"), 16, cristal.tinta, true);
            texto(tarjeta, ultima == null ? "Nunca: sin actividad confirmada registrada hasta hoy"
                : ultima + " · " + (dias == 0 ? "Hoy" : dias == 1 ? "hace 1 día" : "hace " + dias + " días"),
                14, cristal.gris, false);
        }
        new DialogoPrivado().setTitle("Última actividad de cuentas").setView(envolver(ficha)).setNegativeButton("Cerrar", null).show();
    }

    private void filtrosInforme(YearMonth mes, String moneda) {
        LinearLayout ficha = campos();
        texto(ficha, "Recuerda categoría, moneda y período para otra consulta. No abre ni exporta archivos.",
            14, cristal.gris, false);
        AlertDialog[] ventana = new AlertDialog[1];
        accionPagina(ficha, "Guardar filtro nuevo", true, () -> { ventana[0].dismiss(); nuevoFiltroInforme(mes, moneda); });
        for (VistasLocales.Filtro filtro : VistasLocales.filtros(this)) {
            LinearLayout tarjeta = tarjetaPagina(ficha, 12);
            texto(tarjeta, filtro.nombre + " · " + filtro.moneda + " · "
                + (filtro.movil ? "período móvil" : "hasta " + filtro.mes), 16, cristal.tinta, true);
            accionPagina(tarjeta, "Consultar sin cambiar el informe original", false, () -> consultarFiltroInforme(filtro));
            accionPagina(tarjeta, "Quitar filtro", false, () -> new DialogoPrivado().setTitle("¿Quitar este filtro?")
                .setNegativeButton("Cancelar", null).setPositiveButton("Quitar", (d,w) -> {
                    if (VistasLocales.quitarFiltro(this, filtro)) { ventana[0].dismiss(); filtrosInforme(mes, moneda); }
                    else avisoModal("No se pudo quitar", "Vuelve a intentar.");
                }).show());
        }
        ventana[0] = new DialogoPrivado().setTitle("Filtros guardados").setView(envolver(ficha))
            .setNegativeButton("Cerrar", null).show();
    }

    private void nuevoFiltroInforme(YearMonth mes, String moneda) {
        LinearLayout ficha = campos();
        EditText nombre = campo(ficha, "Nombre del filtro", "", false);
        ArrayList<Registro.Opcion> categorias = categoriasVistas();
        Spinner categoria = selector(ficha, "Categoría", categorias, 0);
        Spinner meses = selector(ficha, "Período", Arrays.asList("Un mes", "Tres meses"), 0);
        CheckBox movil = new CheckBox(this);
        movil.setText("Mover el período con el mes actual");
        ficha.addView(movil);
        texto(ficha, "Moneda: " + moneda + ". Si no es móvil, el período termina en " + mes + ".", 14, cristal.gris, false);
        AlertDialog dialogo = new DialogoPrivado().setTitle("Guardar filtro").setView(envolver(ficha))
            .setNegativeButton("Volver", (d,w) -> filtrosInforme(mes, moneda)).setPositiveButton("Guardar", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                VistasLocales.Filtro filtro = new VistasLocales.Filtro("", nombre.getText().toString(), moneda,
                    ((Registro.Opcion) categoria.getSelectedItem()).id, mes, meses.getSelectedItemPosition() == 0 ? 1 : 3,
                    movil.isChecked());
                if (!VistasLocales.guardarFiltro(this, filtro)) throw new IllegalArgumentException("No se pudo guardar localmente.");
                dialogo.dismiss(); filtrosInforme(mes, moneda);
            } catch (IllegalArgumentException error) { nombre.setError(error.getMessage()); }
        });
    }

    private void consultarFiltroInforme(VistasLocales.Filtro filtro) {
        YearMonth actual = YearMonth.from(hoyAsistente()), inicio = filtro.inicio(actual), fin = filtro.fin(actual);
        long ingresos = 0, gastos = 0;
        int registros = 0;
        for (YearMonth mes = inicio; !mes.isAfter(fin); mes = mes.plusMonths(1)) {
            JSONArray datos = Registro.listaMes(this, mes, filtro.moneda);
            for (int i = 0; i < datos.length(); i++) {
                JSONObject item = datos.optJSONObject(i);
                if (!filtro.incluye(item)) continue;
                if ("ingreso".equals(item.optString("tipo"))) ingresos += VistasLocales.centavos(item);
                else if (VistasLocales.gasto(item)) gastos += VistasLocales.centavos(item);
                else continue;
                registros++;
            }
        }
        avisoModal(filtro.nombre, inicio + " a " + fin + " · " + filtro.moneda + " · " + registros + " movimientos"
            + "\nIngresos: " + saldoVisible(ingresos, filtro.moneda)
            + "\nGastos: " + saldoVisible(gastos, filtro.moneda) + "\nSolo consulta; sin traslados ni comisiones asociadas a traslados.");
    }

    private void mostrarReportes(YearMonth mesReporte) {
        LinearLayout ficha = campos();
        Registro.ResumenMensual resumen = Registro.resumenMensual(this, mesReporte, monedaSeleccionada);
        String nombreMes = mesReporte.format(DateTimeFormatter.ofPattern("MMMM uuuu", COLOMBIA));
        LinearLayout nav = fila(ficha);
        Button anterior = botonMes(false);
        anterior.setOnClickListener(v -> mostrarReportes(mesReporte.minusMonths(1)));
        nav.addView(anterior);
        TextView mes = texto(columna(nav), nombreMes, 17, cristal.tinta, true);
        mes.setGravity(Gravity.CENTER);
        Button siguiente = botonMes(true);
        siguiente.setOnClickListener(v -> mostrarReportes(mesReporte.plusMonths(1)));
        nav.addView(siguiente);
        selectorMoneda(ficha, () -> {
            mostrar();
            mostrarReportes(mesReporte);
        });

        LinearLayout totales = tarjetaPagina(ficha, 16);
        texto(totales, "Balance del mes", 14, cristal.gris, true);
        texto(totales, totalVisible(resumen.balanceCent), 30, cristal.tinta, true);
        separador(totales);
        texto(totales, "Ingresos confirmados · " + totalVisible(resumen.ingresosCent),
            15, cristal.verde, true);
        texto(totales, "Gastos confirmados · " + totalVisible(resumen.gastosCent),
            15, cristal.rojo, true);

        if (resumen.pendientes > 0) {
            String pendientes = resumen.pendientes == 1 ? "Ver 1 movimiento pendiente"
                : "Ver " + resumen.pendientes + " movimientos pendientes";
            accionPagina(ficha, pendientes, false, () -> {
                mesSeleccionado = mesReporte;
                filtroBanco = "";
                volver();
                cambiarTipo(3);
            });
        }

        boolean cerrado = Registro.mesCerrado(this, mesReporte);
        if (cerrado || mesReporte.isBefore(YearMonth.now(Registro.BOGOTA)))
            accionPagina(ficha, cerrado ? "Reabrir mes" : "Cerrar mes", false, () -> cierreMes(mesReporte, cerrado));
        if (CalidadReview.disponible(this)) {
            LinearLayout consumo = tarjetaPagina(ficha, 16);
            if (cerrado) {
                int correcciones = CalidadReview.cantidadCorrecciones(this, mesReporte);
                if (correcciones > 0) texto(ficha, correcciones + " correcciones vinculadas desde meses posteriores; "
                    + "no se incluyen en el saldo de este mes.", 14, cristal.gris, false);
            }
            long[] montosConsumo = CalidadReview.totalConsumo(this, mesReporte, monedaSeleccionada);
            texto(consumo, "Gastos esenciales y opcionales", 16, cristal.tinta, true).setAccessibilityHeading(true);
            texto(consumo, "Esenciales · " + totalVisible(montosConsumo[0]), 14, cristal.gris, false);
            texto(consumo, "Opcionales · " + totalVisible(montosConsumo[1]), 14, cristal.gris, false);
            texto(consumo, "Sin clasificar · " + totalVisible(montosConsumo[2]), 14, cristal.gris, false);
        }
        if (esReview()) accionPagina(ficha, "Calendario de caja · próximos 30 días", false,
            () -> mostrarProyeccionCaja(mesReporte));
        if (TandaCredito.disponible(this)) accionPagina(ficha, "Herramientas de crédito", false,
            () -> new TandaCredito(this, DialogoPrivado::new, this::saldoVisible, cristal.tinta).menu());
        if (CanalApp.esPruebas(this)) accionPagina(ficha, "Nómina y prestaciones", false,
            () -> detallePagoReview().abrirLaboral(mesReporte));
        if (CanalApp.esPruebas(this)) accionPagina(ficha, "Calculadoras de compra y vuelto", false, this::menuComprasRapidas);
        accionPagina(ficha, "Resumen mensual en PDF", false, () -> opcionesExportacion(mesReporte, monedaSeleccionada));
        if (CanalApp.esPruebas(this)) accionPagina(ficha, "Concentración de gasto por comercio", false,
            () -> concentracionComercios(mesReporte,monedaSeleccionada));
        accionPagina(ficha, "Comparar comercios", false, () -> mostrarComercios(mesReporte));
        if (NegocioLocal.disponible(this)) accionPagina(ficha, "Herramientas de negocio", false,
            () -> new NegocioReviewUi(this, DialogoPrivado::new, this::dinero).abrir());
        if (CanalApp.esPruebas(this)) accionPagina(ficha, "Herramientas de negocio (privado)", false,
            () -> herramientasNegocioPrivado(mesReporte));
        if (TandaAnalitica.disponible(this)) accionPagina(ficha, "Análisis del dinero", false,
            () -> analisisLocal().mostrar(mesReporte, monedaSeleccionada));
        if (CanalApp.esPruebas(this)) accionPagina(ficha, "Vistas avanzadas (privado)", false,
            () -> vistasAvanzadas(mesReporte));
        texto(ficha, "Gastos por categoría", 20, cristal.tinta, true).setAccessibilityHeading(true);
        LinearLayout desglose = tarjetaPagina(ficha, 16);
        if (privacidad().getBoolean("ocultar_montos", false)) {
            texto(desglose, "El modo discreto oculta el desglose de gastos.", 14, cristal.gris, false);
        } else if (resumen.gastosCent <= 0) {
            texto(desglose, "Sin gastos confirmados en este mes.", 14, cristal.gris, false);
        } else {
            ArrayList<Registro.GastoCategoria> categorias = Registro.gastosPorCategoria(this, mesReporte, monedaSeleccionada);
            if (cristal.moderna && !categorias.isEmpty()) anilloReporte(desglose, categorias, resumen.gastosCent, mesReporte);
            else {
                for (int i = 0; i < categorias.size(); i++) {
                    gastoEnReporte(desglose, categorias.get(i), resumen.gastosCent,
                        i < coloresReporte().length ? coloresReporte()[i] : cristal.gris);
                }
            }
        }
        mostrarPagina(Pagina.REPORTES, mesReporte.toString(), "Reporte mensual", ficha);
    }

    private void anilloReporte(LinearLayout desglose, ArrayList<Registro.GastoCategoria> categorias,
                                long total, YearMonth mes) {
        LinearLayout filas = campos();
        int[] colores = coloresReporte();
        AnilloGastos[] anillo = new AnilloGastos[1];
        java.util.function.IntConsumer mostrar = indice -> {
            anillo[0].seleccionar(indice);
            filas.removeAllViews();
            if (indice < 0) {
                for (int i = 0; i < categorias.size(); i++) {
                    int elegido = i;
                    Registro.GastoCategoria categoria = categorias.get(i);
                    enlaceAjustes(filas, categoria.categoria,
                        saldoVisible(categoria.totalCent, monedaSeleccionada) + " · "
                            + Math.round(categoria.totalCent * 100d / total) + "%",
                        () -> anillo[0].elegirSegmento(elegido));
                }
            } else {
                Registro.GastoCategoria cat = categorias.get(indice);
                gastoEnReporte(filas, cat, total, colores[indice % colores.length]);
                accionPagina(filas, "Ver todas las categorías", false, () -> anillo[0].elegirSegmento(-1));
                JSONArray lista = Registro.listaMes(this, mes, monedaSeleccionada);
                for (int i = 0; i < lista.length(); i++) {
                    JSONObject item = lista.optJSONObject(i);
                    String grupo = item.optString("categoria");
                    if (grupo.isEmpty()) grupo = "Sin categoría";
                    if ("gasto".equals(item.optString("tipo")) && "completo".equals(item.optString("estado"))
                            && !"Conciliación".equals(item.optString("origen")) && grupo.equals(cat.categoria))
                        movimiento(filas, item);
                }
            }
        };
        anillo[0] = new AnilloGastos(this, categorias, colores, cristal.separador(), mostrar);
        desglose.addView(anillo[0], new LinearLayout.LayoutParams(-1, dp(206)));
        desglose.addView(filas, new LinearLayout.LayoutParams(-1, -2));
        mostrar.accept(-1);
    }

    private void gastoEnReporte(LinearLayout desglose, Registro.GastoCategoria categoria, long total, int color) {
        int porcentaje = (int) Math.round(categoria.totalCent * 100.0 / total);
        LinearLayout fila = fila(desglose);
        if (accesosEnColumna()) fila.setOrientation(LinearLayout.VERTICAL);
        LinearLayout nombre = fila.getOrientation() == LinearLayout.VERTICAL ? fila : columna(fila);
        texto(nombre, categoria.categoria + " · " + porcentaje + "%", 15, cristal.tinta, true);
        texto(fila, totalVisible(categoria.totalCent), 14, cristal.gris, true);
        LinearLayout pista = new LinearLayout(this);
        pista.setBackground(fondo(cristal.separador(), 6));
        pista.setClipToOutline(true);
        LinearLayout.LayoutParams espacio = new LinearLayout.LayoutParams(-1, dp(8));
        espacio.bottomMargin = dp(12);
        desglose.addView(pista, espacio);
        tramoGastos(pista, categoria.totalCent, total, color);
        tramoGastos(pista, total - categoria.totalCent, total, cristal.separador());
    }

    private boolean incluyeBanco(JSONObject item, String banco) {
        return banco.equalsIgnoreCase(item.optString("banco"))
            || banco.equalsIgnoreCase(item.optString("bancoOrigen"))
            || banco.equalsIgnoreCase(item.optString("bancoDestino"))
            || banco.equalsIgnoreCase(item.optString("bancoReportante"))
            || banco.equalsIgnoreCase(item.optString("cuentaOrigen"))
            || banco.equalsIgnoreCase(item.optString("cuentaDestino"));
    }

    private void elegirBanco(TreeSet<String> entidades) {
        ArrayList<String> bancos = new ArrayList<>();
        bancos.add("Todas las cuentas");
        bancos.addAll(entidades);
        int elegido = filtroBanco.isEmpty() ? 0 : Math.max(0, bancos.indexOf(filtroBanco));
        new DialogoPrivado().setTitle("Filtrar por cuenta o banco")
            .setSingleChoiceItems(bancos.toArray(new String[0]), elegido, (dialogo, indice) -> {
                filtroBanco = indice == 0 ? "" : bancos.get(indice);
                dialogo.dismiss();
                mostrarConTransicion();
            }).setNegativeButton("Cancelar", null).show();
    }

    private void elegirTipo() {
        new DialogoPrivado().setTitle("Filtrar actividad")
            .setSingleChoiceItems(TIPOS, filtroTipo, (dialogo, tipo) -> {
                dialogo.dismiss();
                cambiarTipo(tipo);
            }).setNegativeButton("Cancelar", null).show();
    }

    private void cambiarTipo(int tipo) {
        filtroTipo = tipo;
        mostrarConTransicion();
    }

    private static String tipoVisible(JSONObject item) {
        if (!item.isNull("saldoConciliado")) return "Ajuste de saldo";
        if (item.optBoolean("retiro")) return "Retiro a efectivo";
        switch (item.optString("tipo")) {
            case "transferencia": return item.optBoolean("consignacion") ? "Consignación en efectivo" : "Transferencia";
            case "ingreso": return "Ingreso";
            default: return "Gasto";
        }
    }

    private static String estadoVisible(JSONObject item) {
        switch (item.optString("estado")) {
            case "completo": return "Confirmado";
            case "parcial": return "Borrador";
            default: return "Pendiente";
        }
    }

    private static String cuentaVisible(JSONObject item, boolean origen) {
        String cuenta = item.optString(origen ? "cuentaOrigen" : "cuentaDestino");
        if (!cuenta.isEmpty()) return cuenta;
        boolean ingreso = item.optBoolean("ingreso");
        String banco = origen
            ? (ingreso ? item.optString("bancoOrigen") : item.optString("banco"))
            : (ingreso ? item.optString("banco") : "");
        return banco.isEmpty() ? "Por identificar" : banco;
    }

    private void movimiento(LinearLayout grupo, JSONObject item) {
        String tipo = tipoVisible(item);
        boolean ingreso = item.optBoolean("ingreso");
        boolean traslado = "transferencia".equals(item.optString("tipo"));
        String motivo = item.optString("motivo");
        String categoria = item.optString("categoria");
        String nombre = motivo.isEmpty() ? (categoria.isEmpty() ? tipo : categoria) : motivo;
        String estado = estadoVisible(item);
        String cuenta = traslado ? cuentaVisible(item, true) + " → " + cuentaVisible(item, false)
            : cuentaVisible(item, !ingreso);
        boolean pendiente = !"completo".equals(item.optString("estado"));
        String subtitulo = "Por identificar".equals(cuenta) ? tipo : cuenta;
        boolean accesibleReview = CanalApp.esPruebas(this);
        if (pendiente && !accesibleReview) subtitulo += " · " + estado;
        String contexto = OrganizacionMovimiento.titulo(item.optString("contextoPersonal"));
        if (esReview() && !contexto.isEmpty()) subtitulo += " · " + contexto;
        boolean discreto = privacidad().getBoolean("ocultar_montos", false);
        String valor = (discreto || traslado ? "" : ingreso ? "+" : "−")
            + dinero(new BigDecimal(item.optString("monto")), item.optString("moneda", CatalogoLocal.COP));

        LinearLayout tarjeta = new LinearLayout(this);
        tarjeta.setGravity(Gravity.CENTER_VERTICAL);
        TextView insignia = null;
        if (cristal.moderna) {
            android.widget.FrameLayout gestos = new android.widget.FrameLayout(this);
            insignia = new TextView(this);
            insignia.setPadding(dp(12), 0, dp(12), 0);
            insignia.setTextColor(cristal.verde);
            insignia.setBackground(cristal.superficieAsistente(true));
            insignia.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            insignia.setVisibility(View.INVISIBLE);
            gestos.addView(insignia, new android.widget.FrameLayout.LayoutParams(-1, -1));
            gestos.addView(tarjeta, new android.widget.FrameLayout.LayoutParams(-1, -2));
            grupo.addView(gestos, new LinearLayout.LayoutParams(-1, -2));
        } else grupo.addView(tarjeta, new LinearLayout.LayoutParams(-1, -2));
        tarjeta.setMinimumHeight(dp(66));
        tarjeta.setPadding(dp(8), dp(8), dp(9), dp(8));
        IconoPortada.Tipo simbolo = traslado ? IconoPortada.Tipo.TRASLADO
            : ingreso ? IconoPortada.Tipo.ENTRADA : IconoPortada.Tipo.SALIDA;
        int tono = ingreso || traslado ? cristal.verde : cristal.rojo;
        ImageView sello = icono(simbolo, tono, 36);
        sello.setPadding(dp(9), dp(9), dp(9), dp(9));
        sello.setBackground(fondo(ingreso || traslado ? cristal.menta : cristal.arena, 18));
        tarjeta.addView(sello);
        LinearLayout detalle = columna(tarjeta);
        detalle.setPadding(dp(9), 0, dp(7), 0);
        texto(detalle, nombre, 16, cristal.tinta, true).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        texto(detalle, subtitulo, 12, pendiente ? cristal.ambar : cristal.gris, false)
            .setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        if (accesibleReview) mostrarEstadoRegistro(detalle, item, false);
        TextView monto = texto(accesosEnColumna() ? detalle : tarjeta, valor, 15,
            ingreso ? cristal.verde : cristal.tinta, true);
        monto.setGravity(accesosEnColumna() ? Gravity.START : Gravity.END);
        monto.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        activarAcceso(tarjeta, nombre + ", " + subtitulo + ", " + (accesibleReview ? estado + ", " : "")
            + (discreto ? "Monto oculto" : valor),
            false, () -> detalleMovimiento(item));
        if (insignia != null) {
            tarjeta.setBackground(cristal.tarjetaLectura());
            AnimacionesIos.deslizamiento(tarjeta, insignia, () -> accionesDeslizar(item, true),
                () -> accionesDeslizar(item, false));
        }
    }

    private void mostrarEstadoRegistro(LinearLayout padre, JSONObject item, boolean anunciar) {
        String codigo = item.optString("estado");
        LinearLayout filaEstado = fila(padre);
        filaEstado.setGravity(Gravity.CENTER_VERTICAL);
        TextView simbolo = texto(filaEstado, AccesoRegistroReview.senal(codigo), 14, cristal.tinta, true);
        simbolo.setPadding(0, 0, dp(6), 0);
        simbolo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        TextView rotulo = texto(filaEstado, AccesoRegistroReview.etiqueta(codigo), 13, cristal.tinta, true);
        if (!anunciar) rotulo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private void accionesDeslizar(JSONObject item, boolean derecha) {
        boolean cerrado = Registro.mesCerrado(this, YearMonth.from(LocalDate.parse(item.optString("fechaCivil"))));
        if (!derecha) {
            if (cerrado) detalleMovimiento(item);
            else motivo(item);
            return;
        }
        boolean pendiente = !"completo".equals(item.optString("estado"));
        boolean duplicable = !"transferencia".equals(item.optString("tipo"))
            && item.optString("transferenciaId").isEmpty() && item.isNull("saldoConciliado");
        AlertDialog.Builder dialogo = new DialogoPrivado().setTitle("Acciones del movimiento")
            .setNegativeButton("Ver detalle", (d, w) -> detalleMovimiento(item));
        if (pendiente && !cerrado && item.optString("transferenciaId").isEmpty()) {
            dialogo.setPositiveButton("Revisar y confirmar", (d, w) -> pasoMonto(borradorDesde(item)));
        }
        if (duplicable) dialogo.setNeutralButton("Duplicar", (d, w) -> duplicarParaHoy(item));
        dialogo.show();
    }

    private void duplicarParaHoy(JSONObject item) {
        Borrador copia = borradorDesde(item);
        copia.idExistente = null;
        copia.referencia = "";
        copia.fecha = LocalDate.now(Registro.BOGOTA);
        pasoMonto(copia);
    }

    private void seccionRecibo(LinearLayout ficha, String id) {
        if (id.isEmpty()) return;
        LinearLayout recibo = tarjetaPagina(ficha, 14);
        texto(recibo, "Recibo local (opcional)", 16, cristal.tinta, true);
        texto(recibo, "Solo en este dispositivo. No se incluye en las copias .mdc, SQLite ni CSV.",
            14, cristal.gris, false);
        boolean tiene = ReciboLocal.existe(this, id);
        texto(recibo, tiene ? "Hay un archivo adjunto." : "Sin archivo adjunto.", 14, cristal.gris, false);
        Runnable elegir = () -> {
            reciboMovimientoId = id;
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES,
                    new String[]{"application/pdf", "image/jpeg", "image/png", "image/webp"}), REQ_ADJUNTAR_RECIBO);
        };
        accionPagina(recibo, tiene ? "Cambiar recibo" : "Adjuntar recibo", false, () -> {
            if (!tiene) elegir.run();
            else new DialogoPrivado().setTitle("¿Cambiar el recibo?")
                .setMessage("El recibo anterior seguirá guardado si el nuevo no se puede adjuntar.")
                .setNegativeButton("Cancelar", null).setPositiveButton("Elegir otro", (d, w) -> elegir.run()).show();
        });
        if (tiene) {
            accionPagina(recibo, "Compartir recibo", false, () -> new DialogoPrivado()
                .setTitle("¿Compartir este archivo?")
                .setMessage("La aplicación que elijas podrá leer una copia. No se compartirá el movimiento ni el saldo.")
                .setNegativeButton("Cancelar", null).setPositiveButton("Elegir aplicación", (d, w) -> compartirRecibo(id)).show());
            accionPagina(recibo, "Quitar recibo", false, () -> new DialogoPrivado().setTitle("¿Quitar el recibo local?")
                .setMessage("El movimiento quedará intacto. Esto no borra el archivo que elegiste originalmente.")
                .setNegativeButton("Cancelar", null).setPositiveButton("Quitar", (d, w) -> {
                    ReciboLocal.eliminar(this, id);
                    refrescarRecibo(id);
                }).show());
        }
    }

    private void refrescarRecibo(String id) {
        if (isFinishing() || isDestroyed() || paginaActual != Pagina.MOVIMIENTO || !id.equals(idDetalle)) return;
        JSONObject movimiento = Registro.detalle(this, id);
        if (movimiento != null) detalleMovimiento(movimiento);
    }

    private void copiarDatoMovimiento(String etiqueta, String valor) {
        new DialogoPrivado().setTitle("¿Copiar " + etiqueta.toLowerCase(COLOMBIA) + "?")
            .setMessage("Se copiará solo este dato. Puede ser sensible: pégalo únicamente donde lo necesites.")
            .setNegativeButton("Cancelar", null).setPositiveButton("Copiar", (dialogo, opcion) -> {
                ClipboardManager portapapeles = getSystemService(ClipboardManager.class);
                if (portapapeles == null) return;
                ClipData dato = ClipData.newPlainText(etiqueta, valor);
                android.os.PersistableBundle extras = new android.os.PersistableBundle();
                extras.putBoolean("android.content.extra.IS_SENSITIVE", true);
                dato.getDescription().setExtras(extras);
                portapapeles.setPrimaryClip(dato);
                if (android.os.Build.VERSION.SDK_INT < 33)
                    android.widget.Toast.makeText(this, "Dato copiado", android.widget.Toast.LENGTH_SHORT).show();
            }).show();
    }

    private void menuComprasRapidas() {
        String[] opciones = {"Comparar ofertas por unidad", "Revisar envío gratis", "Calcular vuelto"};
        new DialogoPrivado().setTitle("Calculadoras de compra y vuelto").setItems(opciones,
            (d, i) -> abrirCalculadoraCompra(opciones[i], i)).setNegativeButton("Cerrar", null).show();
    }

    private void abrirCalculadoraCompra(String titulo, int opcion) {
        LinearLayout caja = campos();
        texto(caja, "Valores en COP. No guarda ni registra movimientos.", 14, cristal.gris, false);
        String[] etiquetas;
        if (opcion == 0) {
            texto(caja, "Usa la misma unidad en ambas ofertas, por ejemplo litros en ambas.", 14, cristal.gris, false);
            etiquetas = new String[]{"Precio A", "Envío A (0 si no aplica)", "Cantidad A",
                "Precio B", "Envío B (0 si no aplica)", "Cantidad B"};
        } else if (opcion == 1) {
            etiquetas = new String[]{"Subtotal actual", "Mínimo para envío gratis", "Costo de envío",
                "Precio del artículo necesario"};
        } else etiquetas = new String[]{"Total a cobrar", "Efectivo recibido"};
        EditText[] entradas = new EditText[etiquetas.length];
        for (int i = 0; i < etiquetas.length; i++) entradas[i] = campo(caja, etiquetas[i], "", true);
        TextView salida = texto(caja, "", 16, cristal.tinta, true);
        salida.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        accionPagina(caja, "Calcular", true, () -> {
            long[] montos = new long[entradas.length];
            BigDecimal[] cantidades = new BigDecimal[entradas.length];
            salida.setText("");
            for (int i = 0; i < entradas.length; i++) {
                entradas[i].setError(null);
                String dato = entradas[i].getText().toString();
                if (opcion == 0 && (i == 2 || i == 5)) {
                    try { cantidades[i] = ComprasRapidas.cantidad(dato); }
                    catch (IllegalArgumentException error) {
                        entradas[i].setError("Usa una cantidad mayor a cero, hasta con tres decimales.");
                        entradas[i].requestFocus();
                        return;
                    }
                } else {
                    Long monto = leerMonto(dato, true);
                    if (monto == null) {
                        entradas[i].setError("Ingresa un importe de cero o más.");
                        entradas[i].requestFocus();
                        return;
                    }
                    montos[i] = monto;
                }
            }
            String detalle;
            if (opcion == 0) {
                BigDecimal a = ComprasRapidas.unitario(montos[0], montos[1], cantidades[2]);
                BigDecimal b = ComprasRapidas.unitario(montos[3], montos[4], cantidades[5]);
                int orden = ComprasRapidas.comparar(montos[0], montos[1], cantidades[2], montos[3], montos[4], cantidades[5]);
                detalle = "A: " + a.stripTrailingZeros().toPlainString() + " COP/unidad (aprox.)\n"
                    + "B: " + b.stripTrailingZeros().toPlainString() + " COP/unidad (aprox.)\n"
                    + (orden < 0 ? "A cuesta menos por unidad." : orden > 0 ? "B cuesta menos por unidad." : "Cuestan lo mismo por unidad.");
            } else if (opcion == 1) {
                long falta = ComprasRapidas.envioFaltante(montos[0], montos[1]);
                long diferencia = ComprasRapidas.diferenciaEnvio(montos[2], montos[3]);
                if (falta == 0) detalle = "El subtotal ya alcanza el mínimo.";
                else if (montos[3] < falta) detalle = "Faltan " + mostrarImporteCompra(falta)
                    + " para el mínimo. Este artículo no lo alcanza.";
                else detalle = "Faltan " + mostrarImporteCompra(falta) + " para el mínimo. El artículo sí lo alcanza.\n"
                    + (diferencia == 0 ? "Las dos opciones cuestan lo mismo."
                        : "Agregar el artículo necesario cuesta "
                            + mostrarImporteCompra(Math.abs(diferencia))
                            + (diferencia < 0 ? " menos que pagar el envío." : " más que pagar el envío."));
            } else {
                long diferencia = ComprasRapidas.vuelto(montos[0], montos[1]);
                detalle = diferencia < 0 ? "Falta recibir " + mostrarImporteCompra(-diferencia) + "."
                    : "Vuelto: " + mostrarImporteCompra(diferencia) + ".";
                if (diferencia > 0) {
                    long[] piezas = ComprasRapidas.combinacionVuelto(diferencia);
                    if (piezas == null) detalle += "\nNo hay combinación exacta con las denominaciones sugeridas.";
                    else {
                        java.util.List<String> combinacion = new java.util.ArrayList<>();
                        for (int i = 0; i < piezas.length; i++) if (piezas[i] > 0)
                            combinacion.add(piezas[i] + " × " + mostrarImporteCompra(100L * ComprasRapidas.DENOMINACIONES_COP[i]));
                        detalle += "\nSi tienes estas denominaciones: " + String.join(" + ", combinacion);
                    }
                }
            }
            salida.setText(detalle);
        });
        new DialogoPrivado().setTitle(titulo).setView(envolver(caja)).setPositiveButton("Cerrar", null).show();
    }

    private String mostrarImporteCompra(long centavos) {
        return dinero(BigDecimal.valueOf(centavos, 2), CatalogoLocal.COP);
    }

    private void guardarRecibo(String id, Uri uri) {
        new Thread(() -> {
            try {
                if (Registro.detalle(getApplicationContext(), id) == null) throw new IOException("El movimiento ya no existe.");
                ReciboLocal.guardar(getApplicationContext(), id, uri);
                runOnUiThread(() -> refrescarRecibo(id));
            } catch (IOException | RuntimeException error) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) avisoModal("No se pudo adjuntar el recibo",
                        "Elige un PDF o una imagen JPG, PNG o WebP de hasta 8 MB.");
                });
            }
        }, "MiDinero-recibo-local").start();
    }

    private void compartirRecibo(String id) {
        new Thread(() -> {
            try {
                java.io.File copia = ReciboLocal.paraCompartir(getApplicationContext(), id);
                Uri uri = RespaldoFileProvider.uri(this, copia);
                String mime = getContentResolver().getType(uri);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    Intent envio = new Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    envio.setClipData(android.content.ClipData.newRawUri("Recibo", uri));
                    startActivity(Intent.createChooser(envio, "Compartir recibo"));
                });
            } catch (IOException | RuntimeException error) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) avisoModal("No se pudo compartir", "El archivo local ya no está disponible.");
                });
            }
        }, "MiDinero-compartir-recibo").start();
    }

    private void detalleMovimiento(JSONObject item) {
        if (paginaActual == Pagina.COLECCION) volverALista = idDetalle;
        LinearLayout ficha = campos();
        LinearLayout resumen = tarjetaPagina(ficha, 16);
        texto(resumen, dinero(new BigDecimal(item.optString("monto")), item.optString("moneda", CatalogoLocal.COP)), 32, cristal.tinta, true);
        if (CanalApp.esPruebas(this)) {
            texto(resumen, tipoVisible(item) + " · " + item.optString("fechaCivil"), 14, cristal.gris, false);
            mostrarEstadoRegistro(resumen, item, true);
        } else texto(resumen, tipoVisible(item) + " · " + estadoVisible(item) + " · " + item.optString("fechaCivil"),
            14, cristal.gris, false);

        LinearLayout recorrido = tarjetaPagina(ficha, 16);
        texto(recorrido, "¿De dónde llegó?", 18, cristal.tinta, true).setAccessibilityHeading(true);
        texto(recorrido, cuentaVisible(item, true), 16, cristal.gris, false);
        separador(recorrido);
        texto(recorrido, "¿A dónde se fue?", 18, cristal.tinta, true).setAccessibilityHeading(true);
        texto(recorrido, cuentaVisible(item, false), 16, cristal.gris, false);
        separador(recorrido);
        texto(recorrido, "¿Por qué?", 18, cristal.tinta, true).setAccessibilityHeading(true);
        String motivo = item.optString("motivo");
        String explicacion = item.optBoolean("consignacion") ? "Consignación de efectivo a tu cuenta" : "Motivo pendiente";
        texto(recorrido, motivo.isEmpty() ? explicacion : motivo, 16, cristal.gris, false);

        LinearLayout datos = tarjetaPagina(ficha, 16);
        String canal = item.optString("origen");
        if (!canal.isEmpty() && !"Conciliación".equals(canal) && !"Manual".equals(canal) && item.optLong("fecha") > 0) {
            String hora = java.time.Instant.ofEpochMilli(item.optLong("fecha")).atZone(Registro.BOGOTA)
                .format(DateTimeFormatter.ofPattern("HH:mm"));
            texto(datos, "Aviso registrado a las " + hora, 14, cristal.gris, false);
        }
        String categoria = item.optString("categoria");
        if (!categoria.isEmpty()) texto(datos, "Categoría · " + categoria, 14, cristal.gris, false);
        if (!item.isNull("comisionCent") && item.optLong("comisionCent") > 0) {
            texto(datos, "Comisión asociada (gasto) · "
                + dinero(BigDecimal.valueOf(item.optLong("comisionCent"), 2), item.optString("moneda", CatalogoLocal.COP)), 14, cristal.rojo, false);
        }
        String comercio = item.optString("comercio");
        if (!comercio.isEmpty()) texto(datos, "Comercio · " + comercio, 14, cristal.gris, false);
        String referencia = item.optString("referencia");
        if (!referencia.isEmpty()) texto(datos, "Referencia · " + referencia, 14, cristal.gris, false);
        if (CanalApp.esPruebas(this)) {
            String montoCopiable = new BigDecimal(item.optString("monto")).toPlainString();
            accionPagina(datos, "Copiar solo monto", false, () -> copiarDatoMovimiento("Monto", montoCopiable));
            if (!referencia.isEmpty()) accionPagina(datos, "Copiar solo referencia", false,
                () -> copiarDatoMovimiento("Referencia", referencia));
        }
        if (!item.isNull("saldoConciliado")) texto(datos, "Saldo conciliado · "
            + saldoVisible(item.optLong("saldoConciliado"), item.optString("moneda", CatalogoLocal.COP)),
            14, cristal.gris, false);
        String medio = item.optString("medio");
        if (!medio.isEmpty()) texto(datos, "Medio · " + medio, 14, cristal.gris, false);
        String emisor = item.optString("bancoReportante");
        if (!emisor.isEmpty()) texto(datos, "Aviso de " + emisor, 14, cristal.gris, false);
        if (item.optBoolean("recurrente")) texto(datos, "Registro recurrente", 14, cristal.gris, false);
        else if (!canal.isEmpty() && !canal.equals(emisor)) texto(datos, "Registro · " + canal, 14, cristal.gris, false);
        String gmf = item.optString("gmfEstado");
        if (!gmf.isEmpty()) {
            String estimacion = item.isNull("gmfCent") ? "Por confirmar"
                : dinero(BigDecimal.valueOf(item.optLong("gmfCent"), 2));
            texto(datos, "4×1000 estimado · " + estimacion, 14, cristal.gris, false);
            if (!item.isNull("gmfUvt")) {
                texto(datos, "UVT aplicada · " + tributoVisible(item.optLong("gmfUvt")), 13, cristal.gris, false);
            }
            if (!item.isNull("gmfTope")) {
                texto(datos, "Tope aplicado · " + tributoVisible(item.optLong("gmfTope")), 13, cristal.gris, false);
            }
            if (CanalApp.esPruebas(this)) accionPagina(datos, "Ver cálculo del 4×1000 guardado", false,
                () -> detallePagoReview().abrirGmf(item.optString("id")));
        }
        if (CanalApp.esPruebas(this) && "completo".equals(item.optString("estado"))
                && !CatalogoLocal.COP.equals(item.optString("moneda", CatalogoLocal.COP))
                && !"transferencia".equals(item.optString("tipo")) && item.optString("transferenciaId").isEmpty()
                && item.isNull("saldoConciliado") && !"Conciliación".equals(canal))
            accionPagina(datos, "Tasa de cambio y costos", false,
                () -> detallePagoReview().abrirCambio(item.optString("id"), item.optString("moneda")));
        if (datos.getChildCount() == 0) ficha.removeView(datos);
        if (esReview()) seccionRecibo(ficha, item.optString("id"));

        YearMonth mesMovimiento = YearMonth.from(LocalDate.parse(item.optString("fechaCivil")));
        boolean cerrado = Registro.mesCerrado(this, mesMovimiento);
        if (CalidadReview.disponible(this)) presentarAnotacionesCalidad(ficha, item, mesMovimiento, cerrado);
        if (CanalApp.esReview(this)) {
            String etiquetas = item.optString("etiquetas");
            LinearLayout tarjeta = tarjetaPagina(ficha, 14);
            texto(tarjeta, "Etiquetas", 16, cristal.tinta, true);
            if (!etiquetas.isEmpty()) {
                for (String nombre : etiquetas.split(", "))
                    enlaceAjustes(tarjeta, "#" + nombre, null, () -> verMovimientosEtiqueta(nombre));
            }
            if (!cerrado) accionPagina(tarjeta, etiquetas.isEmpty() ? "Añadir etiquetas" : "Editar etiquetas",
                false, () -> editarEtiquetasMovimiento(item));
            else if (etiquetas.isEmpty()) texto(tarjeta, "Sin etiquetas", 14, cristal.gris, false);
        }
        if (esReview()) {
            LinearLayout organizacion = tarjetaPagina(ficha, 14);
            String marca = OrganizacionMovimiento.titulo(item.optString("contextoPersonal"));
            texto(organizacion, "Trabajo o Personal", 16, cristal.tinta, true);
            texto(organizacion, marca.isEmpty() ? "Sin etiqueta" : marca, 14, cristal.gris, false);
            if (!cerrado) accionPagina(organizacion, "Cambiar etiqueta", false, () -> editarContexto(item));
            if (permiteApartado(item)) {
                Registro.ApartadoIngreso apartado = Registro.apartadoIngreso(this, item.optString("id"));
                texto(organizacion, apartado == null ? "Apartado virtual opcional, sin mover el saldo."
                    : apartado.nombre + " · " + saldoVisible(apartado.monto, item.optString("moneda", CatalogoLocal.COP)),
                    14, cristal.gris, false);
                accionPagina(organizacion, apartado == null ? "Apartar de este ingreso" : "Editar apartado virtual",
                    false, () -> editarApartado(item, apartado));
                if (apartado != null) accionPagina(organizacion, "Liberar apartado", false, () ->
                    new DialogoPrivado().setTitle("Liberar apartado virtual")
                        .setMessage("Quita esta anotación. El ingreso y el saldo no cambian.")
                        .setNegativeButton("Cancelar", null).setPositiveButton("Liberar", (d, w) -> {
                            Registro.liberarApartadoIngreso(this, item.optString("id"));
                            actualizarDetalleOrganizacion(item.optString("id"));
                        }).show());
            }
        }
        if (esReview()) {
            java.util.Set<String> ids = Registro.coleccionesMovimiento(this, item.optString("id"));
            LinearLayout listas = tarjetaPagina(ficha, 14);
            texto(listas, "Listas", 16, cristal.tinta, true);
            for (Registro.Opcion lista : Registro.colecciones(this)) {
                if (ids.contains(lista.id)) enlaceAjustes(listas, lista.nombre, null, () -> mostrarColeccion(lista.id));
            }
            accionPagina(listas, "Organizar en listas", false, () -> editarColeccionesMovimiento(item));
        }
        boolean temporal = CanalApp.esPruebas(this) && TrazabilidadReview.esAutorizacion(this,item.optString("id"));
        if (CanalApp.esPruebas(this)) trazabilidadMovimiento(ficha,item,cerrado,temporal);
        if (cerrado) {
            texto(ficha, "Mes cerrado", 14, cristal.gris, true);
        } else {
            if (!temporal && "por_confirmar".equals(item.optString("estado")) && "Manual".equals(item.optString("origen"))
                    && item.optString("transferenciaId").isEmpty()
                    && ("ingreso".equals(item.optString("tipo")) || !item.optString("cuentaOrigenId").isEmpty())
                    && ("gasto".equals(item.optString("tipo")) || !item.optString("cuentaDestinoId").isEmpty())) {
                accionPagina(ficha, "Confirmar movimiento", true, () -> confirmarPendiente(item));
            }
            if (!temporal && !"completo".equals(item.optString("estado")) && item.optString("transferenciaId").isEmpty()) {
                accionPagina(ficha, "Revisar y confirmar", true, () -> pasoMonto(borradorDesde(item)));
            }
            accionPagina(ficha, CanalApp.esPruebas(this) ? "Editar motivo" : "Editar motivo o eliminar",
                false, () -> motivo(item));
            if (CanalApp.esPruebas(this))
                accionPagina(ficha, "Eliminar movimiento", false, () -> pedirBorradoRapido(item));
        }
        if (!temporal && !"transferencia".equals(item.optString("tipo")) && item.optString("transferenciaId").isEmpty()
                && item.isNull("saldoConciliado")) {
            accionPagina(ficha, "Duplicar para hoy", false, () -> duplicarParaHoy(item));
            if (CanalApp.esReview(this) && !item.optBoolean("recurrente"))
                accionPagina(ficha, "Programar repetición", false, () -> editarRecurrencia(null, item));
        }
        String id = item.optString("id");
        if (CanalApp.esPruebas(this) && "gasto".equals(item.optString("tipo"))
                && "completo".equals(item.optString("estado")) && item.optString("transferenciaId").isEmpty()
                && item.isNull("saldoConciliado") && !"Conciliación".equals(item.optString("origen"))) {
            mostrarDetalleFinanciero(ficha, item, cerrado);
            if (TandaAnalitica.disponible(this)) accionPagina(ficha, "Cantidad y precio por unidad", false,
                () -> analisisLocal().medida(id, cerrado));
        }
        if (CanalApp.esPruebas(this) && "completo".equals(item.optString("estado"))
                && item.optString("transferenciaId").isEmpty() && item.isNull("saldoConciliado")
                && !"Conciliación".equals(item.optString("origen"))) {
            if ("gasto".equals(item.optString("tipo"))) {
                accionPagina(ficha, "Préstamo a otra persona", false, () -> pantallasSeguimiento().prestamo(item));
                accionPagina(ficha, "Seguimiento de disputa", false, () -> pantallasSeguimiento().disputa(item));
            } else if ("ingreso".equals(item.optString("tipo"))) {
                accionPagina(ficha, "Conciliar venta: bruto y comisiones", false,
                    () -> pantallasSeguimiento().conciliarVenta(item));
            }
        }
        if (!cerrado && !Registro.duplicados(this, id).isEmpty()) {
            accionPagina(ficha, "Posibles duplicados", false, () -> compararDuplicados(item));
        }
        if (CanalApp.esPruebas(this))
            accionPagina(ficha, "Historial de edición", false, () -> mostrarAuditoria(id, item.optString("moneda")));
        if (CanalApp.esPruebas(this) && "ingreso".equals(item.optString("tipo")) && "completo".equals(item.optString("estado"))
                && item.optString("transferenciaId").isEmpty() && item.isNull("saldoConciliado")
                && !"Conciliación".equals(item.optString("origen"))) {
            accionPagina(ficha, "Anotar bruto, retenciones y neto", false, () -> editarRetencionesLoc(item));
        }
        mostrarPagina(Pagina.MOVIMIENTO, id, "Detalle del movimiento", ficha);
    }

    private void mostrarHistorialImportaciones() {
        LinearLayout ficha = campos();
        texto(ficha, "Hasta 100 aplicaciones de CSV desde esta versión. Solo fecha y conteos; no se guarda el extracto.",
            14, cristal.gris, false);
        ArrayList<TrazabilidadReview.EntradaImportacion> historial = TrazabilidadReview.importaciones(this);
        if (historial.isEmpty()) texto(ficha, "Todavía no hay importaciones con resumen disponible.", 15, cristal.gris, false);
        DateTimeFormatter formato = DateTimeFormatter.ofPattern("d MMM uuuu · HH:mm", COLOMBIA);
        for (TrazabilidadReview.EntradaImportacion i : historial) {
            LinearLayout tarjeta = tarjetaPagina(ficha, 12);
            texto(tarjeta, java.time.Instant.ofEpochMilli(i.tiempo).atZone(Registro.BOGOTA).format(formato), 16, cristal.tinta, true);
            texto(tarjeta, i.aceptados + " aceptadas como pendientes · " + i.rechazados
                + " rechazadas por formato · " + i.omitidos + " no aplicadas", 14, cristal.gris, false);
        }
        new DialogoPrivado().setTitle("Historial de importaciones").setView(envolver(ficha)).setPositiveButton("Cerrar",null).show();
    }

    private void trazabilidadMovimiento(LinearLayout ficha, JSONObject item, boolean cerrado, boolean temporal) {
        String id = item.optString("id");
        TrazabilidadReview.Fechas fechas = TrazabilidadReview.fechas(this,id);
        LinearLayout tarjeta = grupoAjustes(ficha, "Fechas de la operación");
        texto(tarjeta, "Fecha en tus saldos · " + item.optString("fechaCivil"), 14, cristal.tinta, true);
        texto(tarjeta, "Compra · " + (fechas.compra == null ? "No anotada" : fechas.compra), 14, cristal.gris, false);
        texto(tarjeta, "Contabilización del banco · " + (fechas.contabilizacion == null ? "No anotada" : fechas.contabilizacion),
            14, cristal.gris, false);
        if (!cerrado) accionPagina(tarjeta, "Anotar fechas opcionales", false, () -> editarFechasOperacion(item,fechas));

        String contraparte = TrazabilidadReview.contrapartida(this,id,temporal);
        if (temporal || contraparte != null) {
            LinearLayout vinculo = grupoAjustes(ficha, temporal ? "Autorización temporal" : "Cargo definitivo");
            texto(vinculo, temporal ? "Esta autorización no afecta el saldo." : "Solo este cargo confirmado afecta el saldo.",
                15, cristal.tinta, true);
            if (contraparte != null) {
                JSONObject otro = Registro.detalle(this,contraparte);
                if (otro != null) accionPagina(vinculo, temporal ? "Ver cargo definitivo" : "Ver autorización temporal",
                    false, () -> detalleMovimiento(otro));
                else texto(vinculo, "La otra operación ya no está visible. El vínculo se conserva.", 14, cristal.gris, false);
            } else if (!cerrado) {
                accionPagina(vinculo, "Elegir cargo definitivo", false, () -> vincularCargoTemporal(item));
                accionPagina(vinculo, "Quitar marca temporal", false, () -> new DialogoPrivado().setTitle("¿Quitar la marca temporal?")
                    .setMessage("El registro seguirá pendiente y no cambiará el saldo.").setNegativeButton("Cancelar",null)
                    .setPositiveButton("Quitar",(d,w) -> {
                        TrazabilidadReview.desmarcarAutorizacion(this,id); actualizarDetalleOrganizacion(id);
                    }).show());
            }
        } else if (!cerrado && !"completo".equals(item.optString("estado")) && "gasto".equals(item.optString("tipo"))
                && !item.optString("cuentaOrigenId").isEmpty() && item.optString("transferenciaId").isEmpty()
                && item.isNull("saldoConciliado") && !"Conciliación".equals(item.optString("origen"))) {
            accionPagina(ficha, "Marcar como autorización temporal", false, () -> new DialogoPrivado()
                .setTitle("¿Es una autorización y no un cobro?")
                .setMessage("El registro queda fuera del saldo. Puedes vincular el cargo definitivo sin fusionarlos.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Marcar",(d,w) -> {
                    try { TrazabilidadReview.marcarAutorizacion(this,id); actualizarDetalleOrganizacion(id); }
                    catch (RuntimeException error) { avisoModal("No se pudo marcar", "Revisa que siga pendiente y tenga cuenta."); }
                }).show());
        }
    }

    private void editarFechasOperacion(JSONObject item, TrazabilidadReview.Fechas anterior) {
        LocalDate defecto = LocalDate.parse(item.optString("fechaCivil"));
        LocalDate[] fechas = {anterior.compra, anterior.contabilizacion};
        String[] nombres = {"Fecha de compra","Fecha de contabilización"};
        LinearLayout ficha = campos();
        texto(ficha, "Fechas informativas. Tus saldos y reportes siguen usando " + defecto + ".", 14, cristal.gris, false);
        for (int i=0; i<2; i++) {
            final int lado = i;
            TextView valor = texto(ficha, nombres[i] + " · " + (fechas[i] == null ? "No anotada" : fechas[i]),
                15, cristal.tinta, true);
            accionPagina(ficha, "Elegir " + nombres[i].toLowerCase(COLOMBIA), false, () ->
                seleccionarFecha(fechas[lado] == null ? defecto : fechas[lado], nombres[lado], fecha -> {
                    fechas[lado] = fecha;
                    valor.setText(nombres[lado] + " · " + fecha);
                }));
            accionPagina(ficha, "Quitar " + nombres[i].toLowerCase(COLOMBIA), false, () -> {
                fechas[lado] = null; valor.setText(nombres[lado] + " · No anotada");
            });
        }
        AlertDialog dialogo = new DialogoPrivado().setTitle("Anotar fechas de la operación").setView(envolver(ficha))
            .setNegativeButton("Cancelar",null).setPositiveButton("Guardar",null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                TrazabilidadReview.guardarFechas(this,item.optString("id"),fechas[0],fechas[1]);
                dialogo.dismiss(); actualizarDetalleOrganizacion(item.optString("id"));
            } catch (IllegalArgumentException error) { avisoModal("Revisa las fechas",error.getMessage()); }
        });
    }

    private void vincularCargoTemporal(JSONObject autorizacion) {
        ArrayList<JSONObject> cargos = new ArrayList<>();
        ArrayList<String> opciones = new ArrayList<>();
        for (String id : TrazabilidadReview.cargos(this,autorizacion.optString("id"))) {
            JSONObject item = Registro.detalle(this,id);
            if (item == null) continue;
            cargos.add(item);
            opciones.add(item.optString("fechaCivil") + " · " + item.optString("motivo", "Cargo") + " · "
                + dinero(new BigDecimal(item.optString("monto")),item.optString("moneda",CatalogoLocal.COP)));
        }
        if (cargos.isEmpty()) {
            avisoModal("Sin cargos definitivos", "Registra primero el cargo confirmado en la misma cuenta y moneda.");
            return;
        }
        new DialogoPrivado().setTitle("Elige el cargo definitivo de esta cuenta")
            .setItems(opciones.toArray(new String[0]),(d,i) -> new DialogoPrivado().setTitle("¿Vincular estos registros?")
                .setMessage(opciones.get(i) + "\n\nEl cargo ya está confirmado. La autorización queda fuera del saldo. No se crea ni fusiona ningún movimiento.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Vincular",(x,w) -> {
                    try {
                        TrazabilidadReview.vincular(this,autorizacion.optString("id"),cargos.get(i).optString("id"));
                        actualizarDetalleOrganizacion(autorizacion.optString("id"));
                    } catch (RuntimeException error) {
                        avisoModal("Vínculo no aplicado","Comprueba que siga confirmado y no esté vinculado a otra autorización.");
                    }
                }).show()).setNegativeButton("Cancelar",null).show();
    }

    private void mostrarAuditoria(String id, String moneda) {
        LinearLayout ficha = campos();
        texto(ficha, "Últimos 100 cambios desde que se añadió el historial.", 14, cristal.gris, false);
        java.util.List<SaludDatos.Cambio> historial = SaludDatos.historial(this, id);
        if (historial.isEmpty()) texto(ficha, "No hay ediciones registradas.", 15, cristal.gris, false);
        for (SaludDatos.Cambio cambio : historial) {
            String fecha = java.time.Instant.ofEpochMilli(cambio.cuando).atZone(Registro.BOGOTA)
                .format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
            LinearLayout grupo = grupoAjustes(ficha, fecha);
            for (int i = 0; i < SaludDatos.CAMPOS.length; i++) {
                if (!java.util.Objects.equals(cambio.antes[i], cambio.despues[i])) {
                    String antes = valorAuditoria(i, cambio.antes[i], moneda);
                    String despues = valorAuditoria(i, cambio.despues[i], moneda);
                    texto(grupo, SaludDatos.TITULOS[i] + (i==2 ? " (importe histórico)" : "") + ": " + antes + " → " + despues,
                        14, cristal.gris, false);
                }
            }
        }
        new DialogoPrivado().setTitle("Historial de edición").setView(envolver(ficha))
            .setPositiveButton("Cerrar", null).show();
    }

    private String valorAuditoria(int i, String valor, String moneda) {
        if (valor == null || valor.isEmpty()) return "Sin valor";
        if (i==2) {
            if (privacidad().getBoolean("ocultar_montos", false)) return "••••";
            return BigDecimal.valueOf(Long.parseLong(valor), 2).toPlainString();
        }
        if (i==8) return "Sí";
        if (i==3 || i==4) {
            for (Registro.Opcion cuenta : CuentasLocales.opciones(this))
                if (valor.equals(cuenta.id)) return cuenta.nombre;
            for (Registro.Opcion cuenta : CuentasLocales.cuentaHistorica(this, valor))
                if (valor.equals(cuenta.id)) return cuenta.nombre;
        }
        return valor;
    }

    private DetallePagoReviewUi detallePagoReview() {
        return new DetallePagoReviewUi(this, DialogoPrivado::new, this::saldoVisible,
            () -> privacidad().getBoolean("ocultar_montos", false), cristal.tinta, cristal.verde, cristal.papel);
    }

    private TandaAnalitica analisisLocal() {
        return new TandaAnalitica(this, DialogoPrivado::new, this::saldoVisible,
            privacidad().getBoolean("ocultar_montos", false));
    }

    private void mostrarDetalleFinanciero(LinearLayout ficha, JSONObject item, boolean cerrado) {
        String id = item.optString("id"), moneda = item.optString("moneda", CatalogoLocal.COP);
        long total = new BigDecimal(item.optString("monto")).movePointRight(2).longValueExact();
        LinearLayout partes = grupoAjustes(ficha, "Categorías de este gasto");
        ArrayList<DetalleFinanciero.Parte> reparto = DetalleFinanciero.partes(this, id);
        for (DetalleFinanciero.Parte p : reparto)
            texto(partes, p.nombre + " · " + saldoVisible(p.monto, moneda), 14, cristal.gris, false);
        if (reparto.isEmpty()) texto(partes, "Un solo gasto: el reparto no cambia cuentas ni saldos.", 14, cristal.gris, false);
        if (!cerrado) {
            accionPagina(partes, reparto.isEmpty() ? "Dividir por categorías" : "Editar categorías", false,
                () -> editarPartes(item, reparto, total));
            if (!reparto.isEmpty()) accionPagina(partes, "Quitar reparto", false, () -> new DialogoPrivado()
                .setTitle("Quitar reparto").setMessage("El gasto volverá a su categoría original y conservará el mismo monto.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Quitar",(d,w) -> {
                    try { DetalleFinanciero.guardarPartes(this,id,new ArrayList<>()); actualizarDetalleOrganizacion(id); }
                    catch (IllegalArgumentException e) { avisoModal("No se quitó el reparto",e.getMessage()); }
                }).show());
        }
        LinearLayout reembolsos = grupoAjustes(ficha, "Reembolsos vinculados");
        ArrayList<DetalleFinanciero.Cobro> recibidos = DetalleFinanciero.reembolsos(this,id);
        long recuperado = 0;
        for (DetalleFinanciero.Cobro cobro : recibidos) if (!cobro.eliminado) recuperado += cobro.monto;
        texto(reembolsos, "Recuperado · " + saldoVisible(recuperado,moneda) + " · Gasto neto informativo · "
            + saldoVisible(total-recuperado,moneda), 15, cristal.tinta, true);
        texto(reembolsos, "Vincula un ingreso ya guardado. Aquí no se crea ni se modifica ningún movimiento.",
            14, cristal.gris, false);
        for (DetalleFinanciero.Cobro c : recibidos) {
            String nombre = (c.motivo.isEmpty() ? "Ingreso" : c.motivo) + " · " + c.fecha;
            String monto = c.eliminado ? "Ingreso eliminado · no cuenta en el neto" : saldoVisible(c.monto,moneda);
            if (cerrado) texto(reembolsos,nombre + " · " + monto,14,cristal.gris,false);
            else enlaceAjustes(reembolsos,nombre,monto, () -> new DialogoPrivado().setTitle("Vínculo de reembolso")
                .setItems(c.eliminado ? new String[]{"Quitar vínculo"} : new String[]{"Editar monto", "Quitar vínculo"},(d,i) -> {
                    if (!c.eliminado && i==0) editarMontoReembolso(id,c,moneda,true);
                    else {
                        try { DetalleFinanciero.quitarReembolso(this,id,c.id); actualizarDetalleOrganizacion(id); }
                        catch (IllegalArgumentException e) { avisoModal("No se quitó el vínculo",e.getMessage()); }
                    }
                }).setNegativeButton("Cancelar",null).show());
        }
        if (!cerrado && recuperado < total) accionPagina(reembolsos,"Vincular ingreso confirmado",false,() -> elegirIngresoReembolso(id,moneda));
    }

    private void editarPartes(JSONObject gasto, ArrayList<DetalleFinanciero.Parte> anteriores, long total) {
        final String id = gasto.optString("id");
        final String moneda = gasto.optString("moneda", CatalogoLocal.COP);
        ArrayList<Registro.Opcion> categorias = Registro.categorias(this);
        if (categorias.size() < 2) {
            avisoModal("Faltan categorías","Necesitas al menos dos categorías distintas.");
            return;
        }
        LinearLayout ficha = campos();
        texto(ficha,"Las partes deben sumar " + saldoVisible(total,moneda) + ". No se crearán nuevos movimientos.",15,cristal.gris,false);
        LinearLayout filas = campos();
        ficha.addView(filas);
        ArrayList<Spinner> selectores = new ArrayList<>();
        ArrayList<EditText> montos = new ArrayList<>();
        ArrayList<LinearLayout> grupos = new ArrayList<>();
        java.util.function.Consumer<DetalleFinanciero.Parte> agregar = parte -> {
            int n = selectores.size()+1;
            LinearLayout grupo=campos();
            grupos.add(grupo); filas.addView(grupo);
            selectores.add(selector(grupo,"Categoría " + n,categorias,parte==null ? 0 : indiceOpcion(categorias,parte.categoria)));
            montos.add(campo(grupo,"Monto " + n,parte==null ? "" : valorEditable(parte.monto),true));
        };
        for (DetalleFinanciero.Parte p : anteriores) agregar.accept(p);
        while (selectores.size()<2) agregar.accept(null);
        accionPagina(ficha,"Añadir otra categoría",false,() -> {
            if (selectores.size()<12) agregar.accept(null);
            else avisoModal("Máximo de categorías","Puedes dividir el gasto en hasta 12 categorías.");
        });
        accionPagina(ficha,"Quitar última fila",false,() -> {
            if (selectores.size()<=2) return;
            montos.remove(montos.size()-1);
            selectores.remove(selectores.size()-1);
            filas.removeView(grupos.remove(grupos.size()-1));
        });
        AlertDialog d = new DialogoPrivado().setTitle("Dividir este gasto").setView(envolver(ficha))
            .setNegativeButton("Cancelar",null).setPositiveButton("Guardar reparto",null).show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            ArrayList<DetalleFinanciero.Parte> lista = new ArrayList<>();
            for (int i=0;i<montos.size();i++) {
                EditText campoMonto = montos.get(i);
                Long monto = OrganizacionMovimiento.saldoDigitado(campoMonto.getText().toString());
                if (monto==null || monto<=0) { campoMonto.setError("Escribe un monto positivo."); return; }
                Registro.Opcion cat = (Registro.Opcion)selectores.get(i).getSelectedItem();
                lista.add(new DetalleFinanciero.Parte(cat.id,cat.nombre,monto));
            }
            try { DetalleFinanciero.guardarPartes(this,id,lista); d.dismiss(); actualizarDetalleOrganizacion(id); }
            catch (IllegalArgumentException e) { avisoModal("Revisa el reparto",e.getMessage()); }
        });
    }

    private void elegirIngresoReembolso(String gasto,String moneda) {
        ArrayList<DetalleFinanciero.Cobro> candidatos = DetalleFinanciero.reembolsosElegibles(this,gasto);
        if (candidatos.isEmpty()) {
            avisoModal("Sin ingresos disponibles","Primero anota y confirma el ingreso recibido en esa moneda. No lo anotes dos veces.");
            return;
        }
        String[] opciones = new String[candidatos.size()];
        for (int i=0;i<opciones.length;i++) {
            DetalleFinanciero.Cobro c = candidatos.get(i);
            opciones[i] = c.fecha + " · " + (c.motivo.isEmpty() ? "Ingreso" : c.motivo) + " · " + saldoVisible(c.monto,moneda);
        }
        new DialogoPrivado().setTitle("Últimos ingresos elegibles").setItems(opciones,
            (d,i) -> editarMontoReembolso(gasto,candidatos.get(i),moneda,false)).setNegativeButton("Cancelar",null).show();
    }

    private void editarMontoReembolso(String gasto,DetalleFinanciero.Cobro ingreso,String moneda,boolean editar) {
        LinearLayout ficha=campos();
        texto(ficha,"El vínculo es informativo. No duplica el ingreso ni altera el gasto original.",14,cristal.gris,false);
        EditText monto=campo(ficha,"Monto vinculado en "+moneda,valorEditable(ingreso.monto),true);
        AlertDialog d=new DialogoPrivado().setTitle(editar ? "Editar vínculo" : "Confirmar reembolso").setView(envolver(ficha))
            .setNegativeButton("Cancelar",null).setPositiveButton("Guardar vínculo",null).show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Long valor=OrganizacionMovimiento.saldoDigitado(monto.getText().toString());
            if (valor==null || valor<=0) { monto.setError("Escribe un monto positivo."); return; }
            try { DetalleFinanciero.guardarReembolso(this,gasto,ingreso.id,valor,editar); d.dismiss(); actualizarDetalleOrganizacion(gasto); }
            catch (IllegalArgumentException e) { monto.setError(e.getMessage()); }
        });
    }

    private void actualizarDetalleOrganizacion(String id) {
        JSONObject vigente = Registro.detalle(this, id);
        if (vigente != null) detalleMovimiento(vigente);
        else mostrar();
    }

    private void editarContexto(JSONObject item) {
        String id = item.optString("id");
        String[] opciones = {"Sin etiqueta", "Trabajo", "Personal"};
        new DialogoPrivado().setTitle("Etiqueta del movimiento").setItems(opciones, (d, i) -> {
            try {
                Registro.guardarContextoPersonal(this, id, OrganizacionMovimiento.etiqueta(i));
                actualizarDetalleOrganizacion(id);
            } catch (IllegalArgumentException error) {
                avisoModal("No se cambió la etiqueta", error.getMessage());
            }
        }).setNegativeButton("Cancelar", null).show();
    }

    private boolean permiteApartado(JSONObject item) {
        return "ingreso".equals(item.optString("tipo")) && "completo".equals(item.optString("estado"))
            && item.optString("transferenciaId").isEmpty() && item.isNull("saldoConciliado")
            && !"Conciliación".equals(item.optString("origen")) && !item.optString("cuentaDestinoId").isEmpty();
    }

    private void editarApartado(JSONObject item, Registro.ApartadoIngreso previo) {
        String id = item.optString("id"), cuenta = item.optString("cuentaDestinoId");
        String moneda = item.optString("moneda", CatalogoLocal.COP);
        LinearLayout ficha = campos();
        texto(ficha, "Solo una anotación del ingreso en " + cuentaVisible(item, false)
            + ". No es un gasto ni una transferencia.", 15, cristal.gris, false);
        EditText nombre = campo(ficha, "Nombre del apartado", previo == null ? "" : previo.nombre, false);
        nombre.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(60)});
        EditText cantidad = campo(ficha, "Monto en " + moneda, previo == null ? "" : valorEditable(previo.monto), true);
        AlertDialog dialogo = new DialogoPrivado().setTitle("Apartado virtual")
            .setView(envolver(ficha)).setNegativeButton("Cancelar", null)
            .setPositiveButton("Confirmar apartado", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Long monto = OrganizacionMovimiento.saldoDigitado(cantidad.getText().toString());
            if (monto == null || monto <= 0) {
                cantidad.setError("Escribe un monto positivo");
                return;
            }
            if (nombre.getText().toString().trim().isEmpty()) {
                nombre.setError("Escribe el propósito del apartado");
                return;
            }
            try {
                Registro.guardarApartadoIngreso(this, id, cuenta, nombre.getText().toString(), monto);
                dialogo.dismiss();
                actualizarDetalleOrganizacion(id);
            } catch (IllegalArgumentException error) {
                cantidad.setError(error.getMessage());
            }
        });
    }

    private void confirmarPendiente(JSONObject item) {
        if (CanalApp.esPruebas(this) && TrazabilidadReview.esAutorizacion(this,item.optString("id"))) {
            avisoModal("Autorización temporal", "No se confirma como gasto. Desde el detalle puedes vincular el cargo definitivo.");
            return;
        }
        LocalDate fecha = LocalDate.parse(item.optString("fechaCivil"));
        long monto = new BigDecimal(item.optString("monto")).movePointRight(2).longValueExact();
        String tipo = item.optString("tipo");
        String origen = item.optString("cuentaOrigenId");
        String cupo = unirAvisos(avisoCupoMovimiento(fecha, tipo, monto, item.optLong("comisionCent", 0),
            origen, item.optString("cuentaDestinoId")), "ingreso".equals(tipo) ? "" : avisoFiscalSalida(fecha, monto, origen));
        new DialogoPrivado().setTitle("¿Ya se refleja en tu cuenta?")
            .setMessage("El movimiento y su comisión se incluirán en los saldos."
                + (cupo.isEmpty() ? "" : "\n\n" + cupo))
            .setNegativeButton("Volver", null).setPositiveButton("Confirmar", (d, w) -> {
                try {
                    String id = item.optString("id");
                    Registro.confirmarPendiente(this, id);
                    JSONObject actualizado = Registro.detalle(this, id);
                    if (actualizado != null) detalleMovimiento(actualizado);
                } catch (android.database.sqlite.SQLiteConstraintException | IllegalArgumentException error) {
                    avisoModal("No se pudo confirmar", "Revisa el movimiento y el cierre de su mes.");
                }
            }).show();
    }

    private void mostrarCuentas() {
        LinearLayout ficha = campos();
        ArrayList<CuentasLocales.Saldo> saldos = saldosHoy();
        java.util.Set<String> favoritas = CuentasLocales.favoritas(this);
        LinearLayout principales = grupoAjustes(ficha, "Cuentas principales");
        for (CuentasLocales.Saldo cuenta : saldos) {
            if (cuenta.activa && !cuenta.secundaria) filaCuenta(principales, cuenta, favoritas.contains(cuenta.id));
        }
        if (saldos.stream().anyMatch(c -> c.activa && c.secundaria)) {
            LinearLayout secundarias = grupoAjustes(ficha, "Cuentas secundarias");
            for (CuentasLocales.Saldo cuenta : saldos) {
                if (cuenta.activa && cuenta.secundaria) filaCuenta(secundarias, cuenta, favoritas.contains(cuenta.id));
            }
        }
        accionPagina(ficha, "Añadir cuenta", true, this::dialogoNuevaCuenta);
        if (CanalApp.esPruebas(this)) {
            enlaceAjustes(tarjetaPagina(ficha, 8), "Llaves Bre-B", "Opcional · Solo en este teléfono", this::llavesBreB);
        }
        if (saldos.stream().anyMatch(cuenta -> !cuenta.activa)) {
            LinearLayout archivadas = grupoAjustes(ficha, "Cuentas archivadas");
            for (CuentasLocales.Saldo cuenta : saldos) {
                if (!cuenta.activa) filaCuenta(archivadas, cuenta, false);
            }
        }
        accionPagina(ficha, "Fondos anotados manualmente", false, this::mostrarPatrimonio);
        mostrarPagina(Pagina.CUENTAS, "", "Cuentas y bolsillos", ficha);
    }

    private void llavesBreB() {
        ArrayList<Registro.Opcion> activas = Registro.cuentas(this);
        LinearLayout ficha = campos();
        AlertDialog[] lista = {null};
        texto(ficha, "Vincula una llave que ya tengas registrada en tu banco. Mi Dinero solo sugiere la cuenta "
            + "que recibe un ingreso; no registra la llave en Bre-B ni verifica o envía dinero.", 14, cristal.gris, false);
        texto(ficha, "Los vínculos no viajan en los respaldos. La llave completa no se guarda.", 14, cristal.gris, false);
        for (LlavesBreBLocales.Vinculo vinculo : LlavesBreBLocales.listar(this)) {
            String nombre = "Cuenta no disponible";
            for (Registro.Opcion cuenta : activas) if (vinculo.cuenta.equals(cuenta.id)) nombre = cuenta.nombre;
            enlaceAjustes(tarjetaPagina(ficha, 8), "Llave " + vinculo.mascara, nombre,
                () -> new DialogoPrivado().setTitle("Quitar vínculo Bre-B")
                    .setMessage("No cambia tu llave en el banco ni tus movimientos.")
                    .setNegativeButton("Cancelar", null).setPositiveButton("Quitar", (d, w) -> {
                        LlavesBreBLocales.eliminar(this, vinculo);
                        lista[0].dismiss();
                        llavesBreB();
                    }).show());
        }
        accionPagina(ficha, "Vincular una llave propia", true, () -> {
            lista[0].dismiss();
            agregarLlaveBreB();
        });
        lista[0] = new DialogoPrivado().setTitle("Llaves Bre-B").setView(envolver(ficha))
            .setNegativeButton("Cerrar", null).show();
    }

    private void agregarLlaveBreB() {
        ArrayList<Registro.Opcion> propias = Registro.cuentas(this);
        LocalDate hoy = hoyAsistente();
        propias.removeIf(c -> c.efectivo || !CatalogoLocal.COP.equals(c.moneda)
            || !Registro.cuentaElegibleBreB(this, c.id, "", hoy));
        if (propias.isEmpty()) {
            avisoModal("No hay cuentas disponibles", "Añade una cuenta bancaria propia activa en pesos colombianos.");
            return;
        }
        propias.add(0, new Registro.Opcion(null, "Elegir cuenta receptora"));
        LinearLayout ficha = campos();
        Spinner selector = selectorCuentaAsistente(ficha, "Cuenta receptora", propias, null);
        EditText llave = campo(ficha, "Escribe tu llave Bre-B", "", false);
        llave.setSingleLine(true);
        llave.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        llave.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        llave.setSaveEnabled(false);
        llave.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(254)});
        AlertDialog dialogo = new DialogoPrivado().setTitle("Vincular llave propia").setView(envolver(ficha))
            .setNegativeButton("Cancelar", null).setPositiveButton("Vincular", null).show();
        dialogo.setOnDismissListener(d -> llave.getText().clear());
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Registro.Opcion cuenta = (Registro.Opcion) selector.getSelectedItem();
            if (cuenta == null || cuenta.id == null || !Registro.cuentaElegibleBreB(this, cuenta.id, "", hoy)) {
                avisoModal("Elige una cuenta receptora", "El vínculo es opcional. Puedes cerrar este formulario.");
                return;
            }
            LlavesBreBLocales.Resultado resultado = LlavesBreBLocales.guardar(this, llave.getText().toString(), cuenta.id);
            switch (resultado) {
                case LLAVE_INVALIDA:
                    llave.setError("Revisa la llave. Escríbela completa y sin espacios.");
                    return;
                case YA_VINCULADA:
                    avisoModal("La llave ya tiene una cuenta", "Quita el vínculo anterior antes de asociarla a otra cuenta.");
                    return;
                case LIMITE:
                    avisoModal("Límite de llaves", "Quita un vínculo para crear otro.");
                    return;
                case NO_DISPONIBLE:
                    avisoModal("No se guardó el vínculo", "El almacenamiento seguro no está disponible.");
                    return;
                case GUARDADO:
                    dialogo.dismiss();
                    llavesBreB();
            }
        });
    }

    private ArrayList<CuentasLocales.Saldo> saldosHoy() {
        return CuentasLocales.saldos(this, LocalDate.now(Registro.BOGOTA));
    }

    private String saldoVisible(long monto, String moneda) {
        return dinero(BigDecimal.valueOf(monto, 2), moneda);
    }

    private static final String CLAVE_CUENTAS_OCULTAS = "cuentas_ocultas_en_resumen";

    static java.util.Set<String> cuentasOcultas(android.content.Context contexto) {
        if (!CanalApp.esPruebas(contexto)) return java.util.Collections.emptySet();
        return new java.util.HashSet<>(contexto.getSharedPreferences("privacidad_visual", MODE_PRIVATE)
            .getStringSet(CLAVE_CUENTAS_OCULTAS, java.util.Collections.emptySet()));
    }

    private void ajustarCuentasOcultas() {
        ArrayList<CuentasLocales.Saldo> cuentas = saldosHoy();
        java.util.Set<String> seleccion = cuentasOcultas(this);
        String[] etiquetas = new String[cuentas.size()];
        boolean[] valores = new boolean[cuentas.size()];
        for (int i = 0; i < cuentas.size(); i++) {
            CuentasLocales.Saldo cuenta = cuentas.get(i);
            etiquetas[i] = cuenta.nombre + " · " + cuenta.moneda + (cuenta.activa ? "" : " · Archivada");
            valores[i] = seleccion.contains(cuenta.id);
        }
        new DialogoPrivado().setTitle("Ocultar en el resumen y widgets")
            .setMultiChoiceItems(etiquetas, valores, (di, i, ocultar) -> {
                if (ocultar) seleccion.add(cuentas.get(i).id);
                else seleccion.remove(cuentas.get(i).id);
            }).setNegativeButton("Cancelar", null)
            .setNeutralButton("Mostrar todas", (di, i) -> guardarCuentasOcultas(java.util.Collections.emptySet()))
            .setPositiveButton("Guardar", (di, i) -> guardarCuentasOcultas(seleccion)).show();
    }

    private void guardarCuentasOcultas(java.util.Set<String> seleccion) {
        privacidad().edit().putStringSet(CLAVE_CUENTAS_OCULTAS, new java.util.HashSet<>(seleccion)).apply();
        WidgetsFinanzas.actualizar(this);
        ajustes();
    }

    private void totalCuentas() {
        java.util.Map<String, Long> totales = new java.util.TreeMap<>();
        java.util.Set<String> ocultas = cuentasOcultas(this);
        java.util.Set<String> monedasOcultas = new java.util.HashSet<>();
        for (CuentasLocales.Saldo cuenta : saldosHoy()) {
            totales.merge(cuenta.moneda, cuenta.total, Math::addExact);
            if (ocultas.contains(cuenta.id)) monedasOcultas.add(cuenta.moneda);
        }
        LinearLayout ficha = tarjetaPagina(contenido, 16);
        texto(ficha, "Saldo registrado en cuentas", 16, cristal.tinta, true);
        for (java.util.Map.Entry<String, Long> total : totales.entrySet()) {
            texto(ficha, total.getKey() + " · " + (monedasOcultas.contains(total.getKey())
                ? "Oculto por privacidad" : saldoVisible(total.getValue(), total.getKey())),
                18, cristal.tinta, true);
        }
        enlaceAjustes(ficha, "Ver cuentas y bolsillos", null, this::mostrarCuentas);
    }

    private void filaCuenta(LinearLayout lista, CuentasLocales.Saldo cuenta, boolean favorita) {
        LocalDate hoy = LocalDate.now(Registro.BOGOTA);
        PoliticaCuentas.Titular titular = PoliticaCuentas.titular(this, cuenta.id);
        NaturalezaCuenta naturaleza = PoliticaCuentas.naturaleza(this, cuenta.id, hoy);
        String estado = cuenta.moneda + " · " + saldoVisible(cuenta.total, cuenta.moneda)
            + "\n" + insigniaTitular(cuenta.id, naturaleza, titular, hoy);
        if (cuenta.activa) {
            Registro.CupoBajoMonto cupo = Registro.cupoBajoMonto(this, cuenta.id, hoy, cuenta.total);
            if (cupo != null && cupo.alerta()) estado += "\nTope de bajo monto · " + cupoRestante(cupo);
        }
        enlaceAjustes(lista, (favorita ? "★ " : "") + cuenta.nombre, estado, () -> detalleCuenta(cuenta.id));
    }

    private String insigniaTitular(String cuenta, NaturalezaCuenta naturaleza, PoliticaCuentas.Titular titular, LocalDate hoy) {
        if (naturaleza == NaturalezaCuenta.DEPOSITO_BAJO_MONTO)
            return "Exención estimada 65 UVT · " + titular.etiqueta();
        if (PoliticaCuentas.admiteMarca350(naturaleza)) {
            java.util.Set<String> marcas = PoliticaCuentas.marcasDelTitular(this, hoy, cuenta);
            if (marcas.contains(cuenta)) return (marcas.size() == 1 ? "Exenta 350 UVT" : "Exención por confirmar")
                + " · " + titular.etiqueta();
        }
        return titular.etiqueta();
    }

    private void detalleCuenta(String id) {
        CuentasLocales.Saldo cuenta = null;
        for (CuentasLocales.Saldo candidata : saldosHoy()) {
            if (id.equals(candidata.id)) cuenta = candidata;
        }
        if (cuenta == null) {
            mostrarCuentas();
            return;
        }
        mostrarDetalleCuenta(cuenta);
    }

    private SeguimientoPantallas pantallasSeguimiento() {
        return new SeguimientoPantallas(this, privacidad().getBoolean("ocultar_montos", false),
            privacidad().getBoolean("bloquear_capturas", false));
    }

    private void mostrarDetalleCuenta(CuentasLocales.Saldo cuenta) {
        LinearLayout ficha = campos();
        LinearLayout resumen = tarjetaPagina(ficha, 16);
        if (cuenta.credito) {
            long usado = cuenta.creditoUsado();
            texto(resumen, "Tarjeta de crédito · " + cuenta.moneda, 14, cristal.gris, true);
            texto(resumen, "Cupo usado · " + saldoVisible(usado, cuenta.moneda), 23, cristal.tinta, true);
            texto(resumen, cuenta.limite == null ? "Configura el cupo para consultar el disponible"
                : "Cupo disponible · " + saldoVisible(cuenta.creditoDisponible(), cuenta.moneda),
                15, cristal.gris, false);
            texto(resumen, "Compras sin estimación de GMF. El cupo usa tu saldo registrado.", 14, cristal.gris, false);
        } else {
            texto(resumen, "Saldo registrado · " + cuenta.moneda, 14, cristal.gris, true);
            texto(resumen, saldoVisible(cuenta.total, cuenta.moneda), 26, cristal.tinta, true);
            texto(resumen, "Apartado · " + saldoVisible(cuenta.reservado, cuenta.moneda), 14, cristal.gris, false);
            texto(resumen, "Libre · " + saldoVisible(cuenta.total - cuenta.reservado, cuenta.moneda),
                15, cristal.tinta, true);
        }
        if (!cuenta.activa) texto(resumen, "Archivada", 14, cristal.gris, false);

        if (!cuenta.credito && cuenta.limite != null && cuenta.total > cuenta.limite && !privacidad().getBoolean("ocultar_montos", false))
            texto(resumen, "Saldo por encima de tu límite", 14, cristal.ambar, true);
        LocalDate hoy = LocalDate.now(Registro.BOGOTA);
        NaturalezaCuenta naturaleza = PoliticaCuentas.naturaleza(this, cuenta.id, hoy);
        PoliticaCuentas.Titular titular = PoliticaCuentas.titular(this, cuenta.id);
        if (naturaleza != null) texto(resumen, naturaleza.toString(), 14, cristal.gris, false);
        texto(resumen, insigniaTitular(cuenta.id, naturaleza, titular, hoy), 14, cristal.verde, true);
        Registro.CupoBajoMonto cupo = Registro.cupoBajoMonto(this, cuenta.id, hoy, cuenta.total);
        if (cupo != null) mostrarCupoCuenta(ficha, cupo);
        if (PoliticaCuentas.admiteMarca350(naturaleza)) {
            java.util.Set<String> marcadas = PoliticaCuentas.marcasDelTitular(this, hoy, cuenta.id);
            if (marcadas.size() == 1 && marcadas.contains(cuenta.id)) {
                long topeGmf = naturaleza.topeGmfCent(PoliticaCuentas.uvt(this, hoy).pesos);
                long acumulado = Registro.acumuladoGmfTitular(this, hoy, cuenta.id);
                if (acumulado * 100d / topeGmf >= NaturalezaCuenta.PORCENTAJE_ALERTA_GMF_350)
                    texto(resumen, "Cupo restante de 350 UVT · "
                        + saldoVisible(Math.max(0, topeGmf - acumulado), CatalogoLocal.COP), 14, cristal.ambar, true);
            }
        }
        LinearLayout actividad = grupoAjustes(ficha, "Actividad");
        if (esReview()) enlaceAjustes(actividad, "Cuadrar saldo", "Solo comparar · no crea ajustes",
            () -> cuadrarSaldo(cuenta.id));
        if (CanalApp.esPruebas(this) && cuenta.credito)
            enlaceAjustes(actividad, "Comparar extracto y saldo actual", "Corte y movimientos posteriores",
                () -> pantallasSeguimiento().extracto(cuenta));
        enlaceAjustes(actividad, "Ver historial", null, () -> historialCuenta(cuenta.id, mesSeleccionado));
        if (cuenta.activa) {
            enlaceAjustes(actividad, "Conciliar saldo", null, () -> conciliarCuenta(cuenta));
            if (cuenta.efectivo && CatalogoLocal.COP.equals(cuenta.moneda)) {
                enlaceAjustes(actividad, "Contar billetes y monedas", null, () -> arqueoEfectivo(cuenta));
            }
            if (!cuenta.efectivo && !cuenta.credito) {
                enlaceAjustes(actividad, "Retirar a efectivo", null, () -> puenteEfectivo(cuenta, true));
                enlaceAjustes(actividad, "Consignar desde efectivo", null, () -> puenteEfectivo(cuenta, false));
                enlaceAjustes(actividad, "Registrar comisión bancaria", null,
                    () -> empezarRegistroDesdeCuenta(cuenta, false, "comisiones_banco"));
                enlaceAjustes(actividad, "Registrar rendimientos", null,
                    () -> empezarRegistroDesdeCuenta(cuenta, true, "rendimientos"));
            }
        }

        LinearLayout bolsillos = grupoAjustes(ficha, "Bolsillos");
        for (CuentasLocales.Bolsillo bolsillo : CuentasLocales.bolsillos(this, cuenta.id)) {
            enlaceAjustes(bolsillos, bolsillo.nombre, saldoVisible(bolsillo.monto, cuenta.moneda),
                () -> editarBolsillo(cuenta, bolsillo));
        }
        if (cuenta.activa && !cuenta.credito) enlaceAjustes(bolsillos, "Crear bolsillo", null, () -> editarBolsillo(cuenta, null));

        if (esReview()) {
            try (android.database.Cursor apartados = Registro.apartadosDeCuenta(this, cuenta.id)) {
                if (apartados.moveToFirst()) {
                    LinearLayout reservas = grupoAjustes(ficha, "Apartados de ingresos");
                    texto(reservas, "Anotaciones separadas del saldo y de los bolsillos de la cuenta.",
                        14, cristal.gris, false);
                    do {
                        String ingreso = apartados.getString(0);
                        enlaceAjustes(reservas, apartados.getString(1), saldoVisible(apartados.getLong(2), cuenta.moneda),
                            () -> actualizarDetalleOrganizacion(ingreso));
                    } while (apartados.moveToNext());
                }
            }
        }
        LinearLayout ajustesCuenta = grupoAjustes(ficha, "Ajustes de la cuenta");
        enlaceAjustes(ajustesCuenta, "Titularidad", titular.etiqueta(), () -> editarTitular(cuenta, titular));
        enlaceAjustes(ajustesCuenta, "Saldo de apertura", cuenta.inicio,
            () -> editarSaldoCuenta(cuenta));
        if (cuenta.activa && CatalogoLocal.permiteCambiarProducto(this, cuenta.id)) {
            enlaceAjustes(ajustesCuenta, "Editar entidad y producto", null,
                () -> formularioCuenta("", null, cuenta));
        }
        if (!cuenta.efectivo && !cuenta.credito && CatalogoLocal.COP.equals(cuenta.moneda)) {
            enlaceAjustes(ajustesCuenta, "Naturaleza de la cuenta",
                naturaleza == null ? "Por confirmar" : naturaleza.toString(), () -> editarNaturaleza(cuenta, naturaleza));
            EntidadFinanciera entidad = CatalogoLocal.entidadCuenta(this, cuenta.id);
            NaturalezaCuenta migracion = entidad.destinoMigracion(PoliticaCuentas.esMayorDeEdad(this));
            if (naturaleza == NaturalezaCuenta.DEPOSITO_BAJO_MONTO && migracion != null) {
                enlaceAjustes(ajustesCuenta, "Cambiar a " + migracion, null, () -> migrarNaturaleza(cuenta, migracion));
            }
        }
        if (cuenta.activa && PoliticaCuentas.admiteMarca350(naturaleza)) {
            boolean marcada = PoliticaCuentas.marcasDelTitular(this, hoy, cuenta.id).contains(cuenta.id);
            enlaceAjustes(ajustesCuenta, "Exención estimada de 4×1000", marcada ? "Marcada · 350 UVT" : "Gravada desde el primer peso",
                () -> marcarExentaDesdeCuenta(cuenta, marcada));
        }
        if (cuenta.activa) {
            enlaceAjustes(ajustesCuenta, cuenta.credito ? "Prioridad y cupo de crédito" : "Prioridad y límite", null, () -> configurarCuenta(cuenta));
            enlaceAjustes(ajustesCuenta, "Subir en el orden", null, () -> {
                CuentasLocales.reordenar(this, cuenta.id, -1);
                detalleCuenta(cuenta.id);
            });
            enlaceAjustes(ajustesCuenta, "Bajar en el orden", null, () -> {
                CuentasLocales.reordenar(this, cuenta.id, 1);
                detalleCuenta(cuenta.id);
            });
            boolean fija = CuentasLocales.favoritas(this).contains(cuenta.id);
            enlaceAjustes(ajustesCuenta, fija ? "Quitar de favoritas" : "Fijar como favorita", null, () -> {
                try {
                    CuentasLocales.fijar(this, cuenta.id, !fija);
                    detalleCuenta(cuenta.id);
                } catch (IllegalArgumentException error) {
                    avisoModal("Cuentas favoritas", error.getMessage());
                }
            });
        }
        enlaceAjustes(ajustesCuenta, cuenta.activa ? "Archivar cuenta" : "Reactivar cuenta", null, () -> {
            if (!cuenta.activa) {
                CuentasLocales.cambiarActiva(this, cuenta.id, true);
                detalleCuenta(cuenta.id);
                return;
            }
            new DialogoPrivado().setTitle("Archivar cuenta")
                .setMessage("La cuenta se oculta al registrar y conserva sus movimientos y su saldo.")
                .setNegativeButton("Cancelar", null).setPositiveButton("Archivar", (d, w) -> {
                    CuentasLocales.cambiarActiva(this, cuenta.id, false);
                    mostrarCuentas();
                }).show();
        });
        mostrarPagina(Pagina.CUENTA, cuenta.id, cuenta.nombre, ficha);
    }

    private void perfilUsuario() {
        LinearLayout ficha = campos();
        android.widget.Switch edad = new android.widget.Switch(this);
        edad.setText("Soy mayor de edad");
        edad.setChecked(PoliticaCuentas.esMayorDeEdad(this));
        ficha.addView(edad, new LinearLayout.LayoutParams(-1, dp(56)));
        texto(ficha, "La edad es declarada. Cambiarla modifica los tipos disponibles al crear o editar. "
            + "Las cuentas existentes conservan sus datos.", 14, cristal.gris, false);
        new DialogoPrivado().setTitle("Perfil del usuario").setView(ficha).setNegativeButton("Cancelar", null)
            .setPositiveButton("Guardar", (d, w) -> {
                PoliticaCuentas.guardarEdad(this, edad.isChecked());
                ajustes();
            }).show();
    }

    private void directorioEntidades() {
        LinearLayout marco = marcoPagina(Pagina.DIRECTORIO, "", "Entidades vigiladas");
        lectura = null;
        int margen = margenPortada();
        LinearLayout controles = campos();
        controles.setPadding(margen, dp(10), margen, dp(8));
        marco.addView(controles, new LinearLayout.LayoutParams(-1, -2));
        EditText filtro = campo(controles, "Buscar razón social", consultaDirectorio, false);
        filtro.setSingleLine(true);
        filtro.setContentDescription("Buscar razón social");
        filtro.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        TextView cuenta = texto(controles, "", 13, cristal.gris, false);
        cuenta.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);

        CatalogoLocal.Directorio directorio = CatalogoLocal.directorio(this);
        ListView lista = new ListView(this);
        listaDirectorio = lista;
        lista.setContentDescription("Razones sociales de entidades vigiladas");
        lista.setPadding(margen, 0, margen, dp(12));
        lista.setClipToPadding(false);
        lista.setDivider(new android.graphics.drawable.ColorDrawable(cristal.separador()));
        lista.setDividerHeight(dp(1));
        ArrayAdapter<Registro.Opcion> adaptador = new ArrayAdapter<Registro.Opcion>(this,
                android.R.layout.simple_list_item_1, new ArrayList<>()) {
            @Override public View getView(int posicion, View convertir, ViewGroup padre) {
                TextView fila = (TextView) super.getView(posicion, convertir, padre);
                fila.setText(getItem(posicion).nombre);
                fila.setTextColor(cristal.tinta);
                fila.setTextSize(16);
                fila.setMinHeight(dp(52));
                return fila;
            }
        };
        lista.setAdapter(adaptador);

        android.widget.FrameLayout resultados = new android.widget.FrameLayout(this);
        resultados.addView(lista, new android.widget.FrameLayout.LayoutParams(-1, -1));
        TextView vacio = new TextView(this);
        vacio.setText("Sin coincidencias en el directorio");
        vacio.setTextColor(cristal.gris);
        vacio.setTextSize(16);
        vacio.setGravity(Gravity.CENTER);
        resultados.addView(vacio, new android.widget.FrameLayout.LayoutParams(-1, -1));
        lista.setEmptyView(vacio);
        marco.addView(resultados, new LinearLayout.LayoutParams(-1, 0, 1));

        Runnable mostrar = () -> {
            ArrayList<Registro.Opcion> filtradas = directorio.buscar(consultaDirectorio);
            adaptador.setNotifyOnChange(false);
            adaptador.clear();
            adaptador.addAll(filtradas);
            adaptador.notifyDataSetChanged();
            cuenta.setText(filtradas.size() + " de " + directorio.total() + " · Superintendencia Financiera de Colombia");
            if (!filtradas.isEmpty()) lista.setSelection(Math.min(posicionDirectorio, filtradas.size() - 1));
        };
        filtro.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence texto, int inicio, int total, int despues) {}
            @Override public void onTextChanged(CharSequence texto, int inicio, int anterior, int total) {
                consultaDirectorio = texto.toString();
                posicionDirectorio = 0;
                mostrar.run();
            }
            @Override public void afterTextChanged(android.text.Editable texto) {}
        });
        filtro.setOnEditorActionListener((v, id, evento) -> {
            if (id != android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) return false;
            android.view.inputmethod.InputMethodManager teclado = getSystemService(android.view.inputmethod.InputMethodManager.class);
            if (teclado != null) teclado.hideSoftInputFromWindow(filtro.getWindowToken(), 0);
            filtro.clearFocus();
            return true;
        });
        lista.setOnItemClickListener((padre, vista, posicion, id) -> {
            Registro.Opcion elegida = adaptador.getItem(posicion);
            new DialogoPrivado().setTitle(elegida.nombre)
                .setMessage(CanalApp.esPruebas(this) ? fuenteDirectorioGrabada(elegida) : "")
                .setNegativeButton("Volver", null).setPositiveButton("Registrar una cuenta",
                    (d, w) -> dialogoNuevaCuenta(elegida.nombre, CatalogoLocal.bancoDeDirectorio(elegida.id))).show();
        });
        marco.setFocusableInTouchMode(true);
        presentarLienzo(cristal.pagina(marco));
        marco.requestFocus();
        mostrar.run();
    }

    private String fuenteDirectorioGrabada(Registro.Opcion entidad) {
        DatosPublicos.Dato meta = DatosPublicos.leer(this,DatosPublicos.SFC);
        if (meta != null && meta.consultado > 0L && meta.consultado <= System.currentTimeMillis()
                && meta.fuente.startsWith("https://www.datos.gov.co/")) {
            ArrayList<Registro.Opcion> verificados = DatosPublicos.entidades(this);
            if (verificados != null && verificados.stream().anyMatch(x -> entidad.id.equals(x.id)
                    && entidad.nombre.equals(x.nombre))) {
                LocalDate fecha = java.time.Instant.ofEpochMilli(meta.consultado).atZone(Registro.BOGOTA).toLocalDate();
                return "Fuente: directorio de la Superintendencia Financiera, en Datos Abiertos de Colombia."
                    + "\nÚltima consulta oficial guardada: " + fecha + ". No se consultó ahora.";
            }
        }
        return "Fuente del catálogo: Superintendencia Financiera de Colombia.\nFecha de verificación de esta ficha: desconocida.";
    }

    private void pedidosContraEntrega() {
        LinearLayout ficha = campos();
        texto(ficha, "Organiza pedido, entrega y cobro. No envía mensajes ni crea ingresos.", 15, cristal.gris, false);
        ArrayList<OperacionLocal.Pedido> lista = OperacionLocal.pedidos(this);
        if (lista.isEmpty()) texto(ficha, "Aún no hay pedidos.", 15, cristal.gris, false);
        AlertDialog dialogo = new DialogoPrivado().setTitle("Pedidos contra entrega").setView(envolver(ficha))
            .setNegativeButton("Cerrar",null).setPositiveButton("Nuevo pedido",(d,w) -> nuevoPedidoContraEntrega()).create();
        for (OperacionLocal.Pedido p : lista) accionPagina(ficha,p.etiqueta + " · " + p.estado + " · "
            + saldoVisible(p.monto,p.moneda),false,() -> {dialogo.dismiss(); detallePedidoContraEntrega(p);});
        dialogo.show();
    }

    private void nuevoPedidoContraEntrega() {
        LinearLayout ficha=campos();
        String moneda=monedaSeleccionada;
        EditText nombre=campo(ficha,"Referencia del pedido, sin datos de contacto","",false);
        EditText monto=campo(ficha,"Importe acordado en "+moneda,"",true);
        LocalDate[] fecha={LocalDate.now(Registro.BOGOTA)};
        Button calendario=accion("Fecha · "+fecha[0],false,()->{});
        calendario.setOnClickListener(v->seleccionarFecha(fecha[0],"Fecha del pedido",d->{fecha[0]=d;calendario.setText("Fecha · "+d);}));
        ficha.addView(calendario);
        AlertDialog dialogo=new DialogoPrivado().setTitle("Nuevo pedido contra entrega").setView(envolver(ficha))
            .setNegativeButton("Cancelar",null).setPositiveButton("Guardar",null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String n=nombre.getText().toString().trim();
            Long cents=leerMonto(monto.getText().toString(),false);
            if(n.isEmpty()||n.length()>80){nombre.setError("Referencia de 1 a 80 caracteres");return;}
            if(cents==null){monto.setError("Importe mayor que cero");return;}
            OperacionLocal.pedidoNuevo(this,n,cents,moneda,fecha[0]);dialogo.dismiss();pedidosContraEntrega();
        });
    }

    private void detallePedidoContraEntrega(OperacionLocal.Pedido p) {
        LinearLayout ficha=campos();
        texto(ficha,"Pedido del "+p.fecha+" · Estado: "+p.estado,16,cristal.tinta,true);
        texto(ficha,"Importe acordado · "+saldoVisible(p.monto,p.moneda),15,cristal.gris,false);
        if(p.ingreso!=null) {
            JSONObject registro=Registro.detalle(this,p.ingreso);
            texto(ficha,registro==null?"El ingreso vinculado dejó de estar visible."
                : "Ingreso vinculado del "+registro.optString("fechaCivil")+" · "
                    +dinero(new BigDecimal(registro.optString("monto")),p.moneda),14,cristal.gris,false);
        } else if("cobrado".equals(p.estado)) {
            texto(ficha,"Cobro anotado. No hay un ingreso confirmado vinculado.",14,cristal.gris,false);
        }
        AlertDialog dialogo=new DialogoPrivado().setTitle(p.etiqueta).setView(envolver(ficha))
            .setNegativeButton("Volver",(d,w)->pedidosContraEntrega()).create();
        if("pedido".equals(p.estado) || "entregado".equals(p.estado)) {
            String siguiente="pedido".equals(p.estado)?"entregado":"cobrado";
            accionPagina(ficha,"Marcar "+siguiente,false,()->confirmarEstadoPedido(p,siguiente,dialogo));
            accionPagina(ficha,"Cancelar pedido",false,()->confirmarEstadoPedido(p,"cancelado",dialogo));
        }
        if("cobrado".equals(p.estado)&&p.ingreso==null) accionPagina(ficha,"Vincular un ingreso confirmado",false,
            ()->{dialogo.dismiss();elegirIngresoPedido(p);});
        dialogo.show();
    }

    private void confirmarEstadoPedido(OperacionLocal.Pedido pedido,String estado,AlertDialog anterior) {
        new DialogoPrivado().setTitle("¿Marcar como "+estado+"?")
            .setMessage("Solo cambia el estado del pedido. No se registra dinero ni se contacta a nadie.")
            .setNegativeButton("Volver",null).setPositiveButton("Confirmar",(d,w)->{
                OperacionLocal.estado(this,pedido,estado);anterior.dismiss();pedidosContraEntrega();
            }).show();
    }

    private void elegirIngresoPedido(OperacionLocal.Pedido pedido) {
        ArrayList<String> ids=new ArrayList<>(), opciones=new ArrayList<>();
        for(String id:OperacionLocal.ingresos(this,pedido.moneda)){
            JSONObject item=Registro.detalle(this,id);if(item==null)continue;
            ids.add(id);
            opciones.add(item.optString("fechaCivil")+" · "+item.optString("motivo","Ingreso")
                +" · "+dinero(new BigDecimal(item.optString("monto")),pedido.moneda));
        }
        if(ids.isEmpty()){avisoModal("Sin ingresos para vincular","No hay un ingreso confirmado disponible en "+pedido.moneda+".");return;}
        new DialogoPrivado().setTitle("Elige un ingreso real ya registrado").setItems(opciones.toArray(new String[0]),(d,i)->
            new DialogoPrivado().setTitle("¿Vincular este ingreso?")
                .setMessage(opciones.get(i)+"\n\nSolo se conserva la referencia. El saldo no cambia.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Vincular",(x,w)->{
                    try{OperacionLocal.asociarIngreso(this,pedido,ids.get(i));pedidosContraEntrega();}
                    catch(RuntimeException e){avisoModal("No se vinculó","Revisa que siga confirmado y no esté vinculado a otro pedido.");}
                }).show()).setNegativeButton("Cancelar",null).show();
    }

    private void compararCostosCanales() {
        LinearLayout ficha=campos();
        String moneda=monedaSeleccionada;
        texto(ficha,"Para la misma operación anota los costos totales que te mostraron. Deja en blanco si no sabes; 0 significa sin costo.",14,cristal.gris,false);
        String[] canales={"Bre-B","PSE","Tarjeta"};
        EditText[] camposCosto=new EditText[canales.length];
        for(int i=0;i<canales.length;i++)camposCosto[i]=campo(ficha,canales[i]+" · costo en "+moneda,"",true);
        TextView resultado=texto(ficha,"No hay tarifas predeterminadas ni se hace el pago.",14,cristal.gris,false);
        accionPagina(ficha,"Comparar costos escritos",false,()->{
            Long[] valores=new Long[canales.length];
            int informados=0;
            for(int i=0;i<canales.length;i++) {
                String valor=camposCosto[i].getText().toString().trim(); if(valor.isEmpty())continue;
                valores[i]=leerMonto(valor,true); if(valores[i]==null){camposCosto[i].setError("Escribe un valor igual o mayor que 0");return;}
                informados++;
            }
            Long menor=OperacionLocal.menorCosto(valores);
            if(informados<2){resultado.setText("Anota dos costos o más para poder compararlos.");return;}
            ArrayList<String> mejores=new ArrayList<>();StringBuilder r=new StringBuilder();
            for(int i=0;i<canales.length;i++){
                r.append(canales[i]).append(" · ").append(valores[i]==null?"Sin dato":saldoVisible(valores[i],moneda)).append('\n');
                if(menor.equals(valores[i]))mejores.add(canales[i]);
            }
            r.append(mejores.size()>1?"Empate con menor costo ingresado: ":"Menor costo ingresado: ").append(String.join(", ",mejores));
            resultado.setText(r);
        });
        new DialogoPrivado().setTitle("Comparar costos por canal").setView(envolver(ficha)).setPositiveButton("Cerrar",null).show();
    }

    private void editarRetencionesLoc(JSONObject item) {
        String id=item.optString("id"), moneda=item.optString("moneda",CatalogoLocal.COP);
        long registrado=new BigDecimal(item.optString("monto")).movePointRight(2).longValueExact();
        long[] previo=OperacionLocal.retenciones(this,id);
        boolean discreto=privacidad().getBoolean("ocultar_montos",false);
        LinearLayout ficha=campos();
        texto(ficha,"Neto que ya recibiste · "+saldoVisible(registrado,moneda),16,cristal.tinta,true);
        texto(ficha,"Solo anota los importes de tu comprobante. No se calculan impuestos, no se presenta una declaración ni se crea otro ingreso.",14,cristal.gris,false);
        EditText bruto=campo(ficha,"Bruto",previo==null||discreto?"":valorEditable(previo[0]),true);
        EditText retenido=campo(ficha,"Total retenido",previo==null||discreto?"":valorEditable(previo[1]),true);
        EditText neto=campo(ficha,"Neto del comprobante",previo==null||discreto?"":valorEditable(previo[2]),true);
        AlertDialog d=new DialogoPrivado().setTitle("Bruto, retenciones y neto").setView(envolver(ficha))
            .setNegativeButton("Cancelar",null).setPositiveButton("Guardar",null).show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            Long b=leerMonto(bruto.getText().toString(),false), r=leerMonto(retenido.getText().toString(),true),
                n=leerMonto(neto.getText().toString(),false);
            if(b==null||r==null||n==null){avisoModal("Revisa los tres importes","Anota también el neto del comprobante.");return;}
            if(n!=registrado){neto.setError("El neto debe coincidir con el ingreso confirmado elegido");return;}
            try{OperacionLocal.guardarRetencion(this,id,b,r,n);d.dismiss();actualizarDetalleOrganizacion(id);}
            catch(IllegalArgumentException e){avisoModal("Neto inconsistente",e.getMessage());}
            catch(RuntimeException e){avisoModal("No se guardó","Revisa que el ingreso siga confirmado y con el mismo importe.");}
        });
    }

    private void concentracionComercios(YearMonth mes,String moneda) {
        LinearLayout ficha=campos();
        OperacionLocal.Concentracion c=OperacionLocal.concentracion(this,mes,moneda);
        texto(ficha,mes + " · " + moneda + " · Gastos confirmados, sin transferencias ni ajustes.",15,cristal.gris,false);
        if(privacidad().getBoolean("ocultar_montos",false)) {
            texto(ficha,"El modo discreto oculta montos, porcentajes y desglose.",14,cristal.gris,false);
        } else {
            texto(ficha,"Total de gastos · "+saldoVisible(c.total,moneda),18,cristal.tinta,true);
            texto(ficha,"Comercio identificado · "+OperacionLocal.porcentaje(c.conocido,c.total)+" % · Sin identificar: "
                +saldoVisible(c.sinIdentificar,moneda),14,cristal.gris,false);
            if(c.comercios.isEmpty())texto(ficha,"No hay gastos confirmados con un comercio identificado.",14,cristal.gris,false);
            else for(OperacionLocal.Comercio x:c.comercios.subList(0,Math.min(c.comercios.size(),10))) {
                LinearLayout tarjeta=tarjetaPagina(ficha,10);
                texto(tarjeta,x.nombre+" · "+OperacionLocal.porcentaje(x.suma,c.total)+" % del total",16,cristal.tinta,true);
                texto(tarjeta,saldoVisible(x.suma,moneda)+" · "+x.cantidad+" movimientos",14,cristal.gris,false);
            }
        }
        new DialogoPrivado().setTitle("Concentración por comercio").setView(envolver(ficha)).setPositiveButton("Cerrar",null).show();
    }

    private void migrarNaturaleza(CuentasLocales.Saldo cuenta, NaturalezaCuenta destino) {
        new DialogoPrivado().setTitle("Cambiar a " + destino)
            .setMessage("Continúa si tu entidad ya cambió el producto. Se conservarán el saldo, los movimientos "
                + "y las reglas de avisos de esta cuenta. Los cálculos nuevos usarán el tipo elegido desde hoy.")
            .setNegativeButton("Cancelar", null).setPositiveButton("Confirmar cambio", (d, w) -> {
                try {
                    PoliticaCuentas.cambiarNaturaleza(this, cuenta.id, destino);
                    detalleCuenta(cuenta.id);
                } catch (IllegalArgumentException error) {
                    avisoModal("Revisa el tipo de cuenta", error.getMessage());
                }
            }).show();
    }

    private <T> void opcionesSelector(Spinner selector, List<T> opciones) {
        ArrayAdapter<T> adaptador = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, opciones);
        adaptador.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        selector.setAdapter(adaptador);
    }

    private void editarNaturaleza(CuentasLocales.Saldo cuenta, NaturalezaCuenta previa) {
        LinearLayout ficha = campos();
        EntidadFinanciera entidad = CatalogoLocal.entidadCuenta(this, cuenta.id);
        boolean mayor = PoliticaCuentas.esMayorDeEdad(this);
        List<NaturalezaCuenta> opciones = !mayor && previa == NaturalezaCuenta.DEPOSITO_BAJO_MONTO
            ? java.util.Collections.singletonList(previa) : entidad.permitidas(mayor);
        Spinner naturaleza = selector(ficha, "Naturaleza de la cuenta", opciones,
            Math.max(0, opciones.indexOf(previa)));
        texto(ficha, "Elige el tipo que indica tu entidad. El cambio rige desde hoy y conserva los cálculos guardados.",
            14, cristal.gris, false);
        new DialogoPrivado().setTitle("Editar naturaleza").setView(envolver(ficha))
            .setNegativeButton("Cancelar", null).setPositiveButton("Guardar", (d, w) -> {
                try {
                    PoliticaCuentas.cambiarNaturaleza(this, cuenta.id, (NaturalezaCuenta) naturaleza.getSelectedItem());
                    detalleCuenta(cuenta.id);
                } catch (IllegalArgumentException error) {
                    avisoModal("Revisa el tipo de cuenta", error.getMessage());
                }
            }).show();
    }

    private String cupoRestante(Registro.CupoBajoMonto cupo) {
        return "Cupo de saldo · " + saldoVisible(cupo.disponibleSaldo(), CatalogoLocal.COP)
            + "\nCupo para débitos del mes · " + saldoVisible(cupo.disponibleDebitos(), CatalogoLocal.COP);
    }

    private void mostrarCupoCuenta(LinearLayout ficha, Registro.CupoBajoMonto cupo) {
        LinearLayout datos = tarjetaPagina(ficha, 16);
        boolean agotado = cupo.saldo >= cupo.tope || cupo.debitos >= cupo.tope;
        int color = agotado ? cristal.rojo : cupo.alerta() ? cristal.ambar : cristal.tinta;
        texto(datos, agotado ? "Cupo estimado agotado" : cupo.alerta() ? "Cerca del tope de bajo monto"
            : "Cupo del depósito de bajo monto", 16, color, true);
        texto(datos, "Tope · " + saldoVisible(cupo.tope, CatalogoLocal.COP), 14, cristal.gris, false);
        texto(datos, "Débitos registrados este mes · " + saldoVisible(cupo.debitos, CatalogoLocal.COP),
            14, cristal.gris, false);
        texto(datos, cupoRestante(cupo), 14, color, true);
        texto(datos, "El cupo de débitos se renueva al mes siguiente. Tu entidad determina si restringe operaciones.",
            13, cristal.gris, false);
    }

    private String avisoCupoMovimiento(LocalDate fecha, String tipo, long monto, long comision,
                                       String origen, String destino) {
        String de = "ingreso".equals(tipo) ? null : origen;
        String a = "gasto".equals(tipo) ? null : destino;
        boolean salida = PoliticaCuentas.naturaleza(this, de, fecha) == NaturalezaCuenta.DEPOSITO_BAJO_MONTO;
        boolean entrada = PoliticaCuentas.naturaleza(this, a, fecha) == NaturalezaCuenta.DEPOSITO_BAJO_MONTO;
        if (!salida && !entrada) return "";
        ArrayList<CuentasLocales.Saldo> saldos = CuentasLocales.saldos(this, fecha);
        ArrayList<String> avisos = new ArrayList<>();
        if (salida) agregarAvisoCupo(avisos, CuentasLocales.buscarSaldo(saldos, de), fecha, 0, monto + comision);
        if (entrada) agregarAvisoCupo(avisos, CuentasLocales.buscarSaldo(saldos, a), fecha, monto, 0);
        if (avisos.isEmpty()) return "";
        return String.join("\n\n", avisos)
            + "\n\nEl cupo de débitos se renueva al mes siguiente. Verifica posibles restricciones con tu entidad.";
    }

    private String unirAvisos(String cupo, String fiscal) {
        return cupo + (!cupo.isEmpty() && !fiscal.isEmpty() ? "\n\n" : "") + fiscal;
    }

    private String avisoFiscalSalida(LocalDate fecha, long monto, String origen) {
        if (!PoliticaCuentas.admiteMarca350(PoliticaCuentas.naturaleza(this, origen, fecha))) return "";
        Registro.Simulacion simulacion = Registro.simular(this, fecha, monto, origen, null, false, null);
        return simulacion.resultado.cercaDelTope ? avisoTopeGmf(simulacion) : "";
    }

    private void agregarAvisoCupo(ArrayList<String> avisos, CuentasLocales.Saldo cuenta,
                                  LocalDate fecha, long entra, long sale) {
        if (cuenta == null) return;
        Registro.CupoBajoMonto antes = Registro.cupoBajoMonto(this, cuenta.id, fecha, cuenta.total);
        if (antes == null) return;
        Registro.CupoBajoMonto despues = antes.proyectar(entra, sale);
        if (antes.alerta() || despues.alerta()) {
            String estado = despues.saldo > despues.tope || despues.debitos > despues.tope
                ? "Superaría el tope" : despues.saldo == despues.tope || despues.debitos == despues.tope
                    ? "Llegaría al tope" : "Cupo proyectado";
            avisos.add(cuenta.nombre + "\n" + estado + "\n" + cupoRestante(despues));
        }
    }

    private void presentarAnotacionesCalidad(LinearLayout ficha, JSONObject item, YearMonth mes, boolean cerrado) {
        String id = item.optString("id");
        if (!"completo".equals(item.optString("estado"))) return;
        String periodo = CalidadReview.correccion(this, id);
        boolean gasto = "gasto".equals(item.optString("tipo")) && !"Conciliación".equals(item.optString("origen"));
        ArrayList<String> cierres = !cerrado && mes.equals(YearMonth.now(Registro.BOGOTA))
            ? CalidadReview.cierresAnteriores(this, mes) : new ArrayList<>();
        if (!gasto && periodo.isEmpty() && cierres.isEmpty()) return;
        LinearLayout tarjeta = tarjetaPagina(ficha, 14);
        texto(tarjeta, "Anotaciones de revisión", 16, cristal.tinta, true);
        if (gasto) {
            String tipo = CalidadReview.consumo(this,id);
            texto(tarjeta, "Consumo · " + ("esencial".equals(tipo) ? "Esencial" : "opcional".equals(tipo)
                ? "Opcional" : "Sin clasificar"), 14, cristal.gris, false);
            if (!cerrado) accionPagina(tarjeta, "Clasificar gasto", false, () ->
                new DialogoPrivado().setTitle("Clasificar para el análisis").setItems(
                    new String[]{"Esencial", "Opcional", "Quitar clasificación"}, (d, indice) -> {
                    try {
                        CalidadReview.clasificar(this,id,new String[]{"esencial","opcional",""}[indice]);
                        actualizarDetalleOrganizacion(id);
                    } catch (RuntimeException error) {
                        avisoModal("No se cambió la clasificación", "Verifica que el gasto esté confirmado y el mes abierto.");
                    }
                }).setNegativeButton("Cancelar",null).show());
        }
        if (!periodo.isEmpty()) texto(tarjeta, "Corrección vinculada al periodo · " + periodo,14,cristal.gris,false);
        if (!cierres.isEmpty()) accionPagina(tarjeta, "Vincular corrección a un periodo cerrado", false, () ->
            new DialogoPrivado().setTitle("Periodo original").setItems(cierres.toArray(new String[0]), (d, indice) ->
                new DialogoPrivado().setTitle("Vincular a " + cierres.get(indice))
                    .setMessage("Solo crea un vínculo. El movimiento queda en el mes actual y el periodo cerrado no cambia.")
                    .setNegativeButton("Cancelar",null).setPositiveButton("Vincular",(x,w) -> {
                        try {
                            CalidadReview.vincularCorreccion(this,id,cierres.get(indice));
                            actualizarDetalleOrganizacion(id);
                        } catch (RuntimeException error) {
                            avisoModal("No se creó el vínculo", "Revisa que el periodo original siga cerrado y que esta corrección sea del mes actual.");
                        }
                    }).show()).setNegativeButton("Cancelar",null).show());
    }

    private void mostrarSesionesCuadre(String id) {
        LinearLayout contenido = campos();
        ArrayList<CalidadReview.Cuadre> sesiones = CalidadReview.sesiones(this,id);
        if (sesiones.isEmpty()) texto(contenido,"Aún no hay sesiones guardadas.",14,cristal.gris,false);
        for (CalidadReview.Cuadre sesion : sesiones) {
            LinearLayout tarjeta = tarjetaPagina(contenido,14);
            String fecha = java.time.Instant.ofEpochMilli(sesion.momento).atZone(Registro.BOGOTA)
                .format(DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm"));
            texto(tarjeta, fecha, 16, cristal.tinta, true);
            texto(tarjeta, "Declarado · " + saldoVisible(sesion.declarado,sesion.moneda),14,cristal.gris,false);
            texto(tarjeta, "Registrado · " + saldoVisible(sesion.registrado,sesion.moneda),14,cristal.gris,false);
            texto(tarjeta, "Diferencia · " + saldoVisible(sesion.diferencia,sesion.moneda),14,cristal.gris,false);
            texto(tarjeta, "Revisaste · " + (sesion.extracto ? "Extracto " : "") + (sesion.movimientos ? "Movimientos" : "")
                + (!sesion.extracto && !sesion.movimientos ? "Sin selección" : ""),14,cristal.gris,false);
        }
        new DialogoPrivado().setTitle("Sesiones de cuadre guardadas").setView(envolver(contenido))
            .setNegativeButton("Cerrar",null).show();
    }

    private void cuadrarSaldo(String id) {
        CuentasLocales.Saldo cuenta = CuentasLocales.buscarSaldo(saldosHoy(), id);
        if (cuenta == null) return;
        LinearLayout ficha = campos();
        boolean sesionesActivas = CalidadReview.disponible(this);
        texto(ficha, sesionesActivas ? "Solo compara, sin cambiar saldos. Se guarda una sesión solo si lo eliges."
            : "Solo compara. No se guarda el saldo que escribas ni se crea un ajuste.", 15, cristal.gris, false);
        EditText real = campo(ficha, cuenta.credito ? "Cupo usado que ves en el banco"
            : "Saldo que ves en el banco o en efectivo", "", false);
        real.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        real.setSingleLine(true);
        TextView resultado = texto(ficha, "", 16, cristal.tinta, true);
        resultado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        android.widget.CheckBox revisoExtracto = new android.widget.CheckBox(this);
        android.widget.CheckBox revisoMovimientos = new android.widget.CheckBox(this);
        if (sesionesActivas) {
            revisoExtracto.setText("Revisé el extracto o conteo de efectivo");
            revisoMovimientos.setText("Revisé los movimientos registrados");
            revisoExtracto.setTextColor(cristal.tinta);
            revisoMovimientos.setTextColor(cristal.tinta);
            ficha.addView(revisoExtracto);
            ficha.addView(revisoMovimientos);
            accionPagina(ficha,"Ver sesiones guardadas",false,() -> mostrarSesionesCuadre(id));
        }
        LinearLayout actividad = campos();
        ficha.addView(actividad);
        Runnable comparar = () -> {
            LocalDate hoy = LocalDate.now(Registro.BOGOTA);
            CuentasLocales.Saldo actual = CuentasLocales.buscarSaldo(CuentasLocales.saldos(this, hoy), id);
            if (actual == null) { resultado.setText("La cuenta ya no está disponible."); return; }
            long registrado = actual.credito ? actual.creditoUsado() : actual.total;
            String rotulo = actual.credito ? "Cupo registrado" : "Saldo registrado";
            String resumen = rotulo + " · " + saldoVisible(registrado, actual.moneda);
            String entrada = real.getText().toString();
            Long observado = OrganizacionMovimiento.saldoDigitado(entrada);
            if (!entrada.trim().isEmpty()) {
                if (observado == null || (actual.credito && observado < 0)) resumen += "\nRevisa el monto que escribiste.";
                else {
                    try {
                        long diferencia = Math.subtractExact(observado, registrado);
                        resumen += diferencia == 0 ? "\nLos montos coinciden."
                            : "\nDiferencia (real menos registrado) · " + saldoVisible(diferencia, actual.moneda);
                    } catch (ArithmeticException error) { resumen += "\nNo se pudo calcular la diferencia."; }
                }
            }
            resultado.setText(resumen);
            actividad.removeAllViews();
            texto(actividad, "Últimos movimientos confirmados", 15, cristal.tinta, true);
            JSONArray recientes = Registro.recientesParaCuadrar(this, id, actual.moneda, hoy);
            if (recientes.length() == 0) texto(actividad, "Aún no hay movimientos confirmados.", 14, cristal.gris, false);
            for (int i = 0; i < recientes.length(); i++) {
                JSONObject mov = recientes.optJSONObject(i);
                String motivo = mov.optString("motivo");
                boolean origen = id.equals(mov.optString("cuentaOrigenId"));
                boolean discreto = privacidad().getBoolean("ocultar_montos", false);
                texto(actividad, mov.optString("fechaCivil") + " · " + (motivo.isEmpty() ? tipoVisible(mov) : motivo)
                    + " · " + (discreto ? "" : origen ? "−" : "+") + dinero(new BigDecimal(mov.optString("monto")), actual.moneda),
                    14, cristal.gris, false);
            }
        };
        comparar.run();
        AlertDialog.Builder constructor = new DialogoPrivado().setTitle("Cuadrar saldo · " + cuenta.nombre)
            .setView(envolver(ficha)).setNegativeButton("Cerrar", null).setPositiveButton("Comparar", null);
        if (sesionesActivas) constructor.setNeutralButton("Guardar sesión",null);
        AlertDialog dialogo = constructor.show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> comparar.run());
        if (sesionesActivas) dialogo.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            Long entrada = OrganizacionMovimiento.saldoDigitado(real.getText().toString());
            if (entrada == null || (cuenta.credito && entrada < 0)) {
                real.setError("Escribe un saldo válido para guardar la comparación.");
                return;
            }
            boolean extracto = revisoExtracto.isChecked(), movimientos = revisoMovimientos.isChecked();
            new DialogoPrivado().setTitle("Guardar esta sesión")
                .setMessage("Guarda la comparación en la base local y sus respaldos, sin crear ajustes.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(x,w) -> {
                    try {
                        CalidadReview.guardarCuadre(this,id,entrada,extracto,movimientos);
                        comparar.run();
                        avisoModal("Sesión guardada","El saldo y los movimientos no cambiaron.");
                    } catch (RuntimeException error) {
                        avisoModal("Sesión no guardada","La cuenta o el saldo no están disponibles.");
                    }
                }).show();
        });
    }

    private void conciliarCuenta(CuentasLocales.Saldo cuenta) {
        LinearLayout ficha = campos();
        texto(ficha, "Saldo registrado · " + saldoVisible(cuenta.total, cuenta.moneda), 15, cristal.tinta, true);
        EditText real = campo(ficha, "Saldo del banco en " + cuenta.moneda, "", false);
        real.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED
            | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText motivo = campo(ficha, "Nota del ajuste (opcional)", "", false);
        AlertDialog dialogo = new DialogoPrivado().setTitle("Conciliar saldo").setView(envolver(ficha))
            .setNegativeButton("Cancelar", null).setPositiveButton("Revisar", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Long monto = leerSaldo(real.getText().toString());
            if (monto == null) {
                real.setError("Escribe el saldo que muestra tu banco");
                return;
            }
            revisarConciliacion(cuenta, monto, motivo.getText().toString().trim(), dialogo);
        });
    }

    private static Long leerSaldo(String entrada) {
        String limpio = entrada.trim();
        boolean negativo = limpio.startsWith("-");
        Long monto = leerMonto(negativo ? limpio.substring(1) : limpio, true);
        return monto == null ? null : Long.valueOf(negativo ? -monto : monto);
    }

    private void revisarConciliacion(CuentasLocales.Saldo cuenta, long real, String motivo, AlertDialog formulario) {
        long diferencia = real - cuenta.total;
        if (diferencia == 0) {
            avisoModal("El saldo coincide", "Tu cuenta ya muestra el mismo saldo.");
            return;
        }
        new DialogoPrivado().setTitle("Confirmar ajuste de saldo")
            .setMessage("Diferencia · " + saldoVisible(diferencia, cuenta.moneda)
                + "\nSaldo conciliado · " + saldoVisible(real, cuenta.moneda))
            .setNegativeButton("Volver", null).setPositiveButton("Crear ajuste", (d, w) -> {
                try {
                    Registro.conciliar(this, cuenta.id, LocalDate.now(Registro.BOGOTA), cuenta.total, real, motivo);
                    formulario.dismiss();
                    detalleCuenta(cuenta.id);
                } catch (android.database.sqlite.SQLiteConstraintException error) {
                    avisoModal("Mes cerrado", "Reabre el mes en Reportes para ajustar el saldo.");
                } catch (IllegalArgumentException error) {
                    avisoModal("Revisa el ajuste", error.getMessage());
                }
            }).show();
    }

    private final class SelectorTitular {
        private final Spinner tipo;
        private final EditText nombre;

        SelectorTitular(LinearLayout ficha, PoliticaCuentas.Titular anterior) {
            tipo = selector(ficha, "Titularidad", Arrays.asList("Cuenta propia", "Cuenta de otra persona"),
                anterior != null && anterior.externa() ? 1 : 0);
            nombre = campo(ficha, "Nombre del titular (opcional)", anterior == null ? "" : anterior.nombre, false);
            nombre.setSingleLine();
            nombre.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(80)});
            Runnable mostrar = () -> nombre.setVisibility(externa() ? View.VISIBLE : View.GONE);
            alSeleccionar(tipo, mostrar);
            mostrar.run();
        }

        boolean externa() { return tipo.getSelectedItemPosition() == 1; }
        String nombre() { return nombre.getText().toString(); }
    }

    private void editarTitular(CuentasLocales.Saldo cuenta, PoliticaCuentas.Titular titular) {
        LinearLayout ficha = campos();
        SelectorTitular selector = new SelectorTitular(ficha, titular);
        texto(ficha, "El cambio aplica desde hoy. La cuenta requerirá una nueva marca si cambia de titular.",
            14, cristal.gris, false);
        AlertDialog dialogo = new DialogoPrivado().setTitle("Titularidad").setView(envolver(ficha))
            .setNegativeButton("Cancelar", null).setPositiveButton("Guardar", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                PoliticaCuentas.asignarTitular(this, cuenta.id, selector.externa(), selector.nombre());
                dialogo.dismiss();
                detalleCuenta(cuenta.id);
            } catch (IllegalArgumentException error) {
                avisoModal("Revisa la titularidad", error.getMessage());
            }
        });
    }

    private void marcarExentaDesdeCuenta(CuentasLocales.Saldo cuenta, boolean marcada) {
        new DialogoPrivado().setTitle(marcada ? "Quitar marca de exención" : "Marcar cuenta exenta")
            .setMessage(marcada ? "Las salidas nuevas de esta cuenta se estimarán con GMF desde el primer peso."
                : "Se trasladará a esta cuenta la marca de 350 UVT de su titular, si ya tiene una. Los demás titulares conservan sus marcas.")
            .setNegativeButton("Cancelar", null).setPositiveButton("Confirmar", (d, w) -> {
                try {
                    if (marcada) PoliticaCuentas.quitarMarca(this, cuenta.id);
                    else PoliticaCuentas.cambiarMarca(this, cuenta.id);
                    detalleCuenta(cuenta.id);
                } catch (IllegalArgumentException error) {
                    avisoModal("Revisa la cuenta", error.getMessage());
                }
            }).show();
    }

    private void configurarCuenta(CuentasLocales.Saldo cuenta) {
        LinearLayout ficha = campos();
        CheckBox secundaria = new CheckBox(this);
        secundaria.setText("Mostrar en cuentas secundarias");
        secundaria.setChecked(cuenta.secundaria);
        secundaria.setEnabled(!cuenta.efectivo);
        ficha.addView(secundaria);
        EditText limite = campo(ficha, cuenta.credito ? "Cupo total de crédito" : "Saldo máximo recomendado", cuenta.limite == null ? "" : valorEditable(cuenta.limite), true);
        AlertDialog dialogo = new DialogoPrivado().setTitle("Prioridad y límite").setView(envolver(ficha))
            .setNegativeButton("Cancelar", null).setPositiveButton("Guardar", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String escrito = limite.getText().toString().trim();
            Long centavos = leerMonto(escrito, false);
            if (centavos == null && !escrito.isEmpty()) {
                limite.setError("Escribe un límite positivo o deja el campo vacío");
                return;
            }
            CuentasLocales.configurar(this, cuenta.id, secundaria.isChecked(), centavos);
            dialogo.dismiss();
            detalleCuenta(cuenta.id);
        });
    }

    private void puenteEfectivo(CuentasLocales.Saldo cuenta, boolean retirar) {
        boolean hayEfectivo = Registro.cuentas(this).stream()
            .anyMatch(c -> c.efectivo && c.moneda.equals(cuenta.moneda));
        if (!hayEfectivo) {
            avisoModal("Activa una billetera de efectivo", "Busca Efectivo en Cuentas archivadas o añade una billetera en "
                + cuenta.moneda + ".");
            return;
        }
        Borrador b = new Borrador();
        b.tipo = retirar ? RETIRAR_EFECTIVO : CONSIGNAR_EFECTIVO;
        b.cuentaFija = cuenta.id;
        if (retirar) b.origenId = cuenta.id;
        else b.destinoId = cuenta.id;
        b.medio = retirar ? "Cajero / corresponsal" : "Efectivo";
        volverACuenta = cuenta.id;
        registroRapido(b, "");
    }

    private void empezarRegistroDesdeCuenta(CuentasLocales.Saldo cuenta, boolean ingreso, String categoria) {
        Borrador b = new Borrador();
        b.tipo = ingreso ? 1 : 0;
        b.categoriaIdInicial = categoria;
        if (ingreso) b.destinoId = cuenta.id;
        else b.origenId = cuenta.id;
        volverACuenta = cuenta.id;
        registroRapido(b, "");
    }

    private void arqueoEfectivo(CuentasLocales.Saldo cuenta) {
        int[] valores = {100000, 50000, 20000, 10000, 5000, 2000, 1000, 500, 200, 100, 50};
        LinearLayout ficha = campos();
        ArrayList<EditText> cantidades = new ArrayList<>();
        for (int valor : valores) {
            LinearLayout fila = fila(ficha);
            texto(columna(fila), saldoVisible(valor * 100L, CatalogoLocal.COP), 15, cristal.tinta, true);
            EditText cantidad = campo(columna(fila), "Cantidad", "", true);
            cantidad.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            cantidad.setContentDescription("Cantidad de " + valor + " pesos");
            cantidad.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(8)});
            cantidades.add(cantidad);
        }
        AlertDialog dialogo = new DialogoPrivado().setTitle("Contar billetes y monedas").setView(envolver(ficha))
            .setNegativeButton("Cancelar", null).setPositiveButton("Revisar total", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            long total = 0;
            for (int i = 0; i < cantidades.size(); i++) {
                String cantidad = cantidades.get(i).getText().toString();
                if (!cantidad.isEmpty()) total += Long.parseLong(cantidad) * valores[i] * 100L;
            }
            if (total > 99_999_999_999_999L) {
                avisoModal("Revisa las cantidades", "El total ingresado supera el tamaño de un saldo.");
                return;
            }
            revisarConciliacion(cuenta, total, "Arqueo de efectivo", dialogo);
        });
    }

    private void historialCuenta(String id, YearMonth mes) {
        LocalDate hoy = LocalDate.now(Registro.BOGOTA);
        CuentasLocales.Saldo cuenta = CuentasLocales.buscarSaldo(saldosHoy(), id);
        if (cuenta == null) {
            mostrarCuentas();
            return;
        }
        LinearLayout ficha = campos();
        texto(ficha, cuenta.nombre, 17, cristal.tinta, true);
        LinearLayout periodo = fila(ficha);
        periodo.addView(botonMesHistorial(id, mes.minusMonths(1), false));
        texto(columna(periodo), capitalizar(mes.format(DateTimeFormatter.ofPattern("MMMM uuuu", COLOMBIA))),
            16, cristal.gris, true).setGravity(Gravity.CENTER);
        View siguiente = botonMesHistorial(id, mes.plusMonths(1), true);
        siguiente.setEnabled(mes.isBefore(YearMonth.from(hoy)));
        periodo.addView(siguiente);

        ArrayList<CuentasLocales.Dia> dias = CuentasLocales.historia(this, cuenta, mes, hoy);
        String clavePagina = id + "|" + mes;
        if (!clavePagina.equals(llavePaginaHistorial)) {
            cursoresHistorial.clear();
            llavePaginaHistorial = clavePagina;
        }
        Bundle cursor = cursoresHistorial.isEmpty() ? null : cursoresHistorial.get(cursoresHistorial.size() - 1);
        JSONArray items = Registro.paginaHistorialCuenta(this, id, mes, cursor == null ? null : cursor.getString("dia"),
            cursor == null ? 0 : cursor.getLong("registro"), cursor == null ? "" : cursor.getString("id"));
        long comisiones = Registro.comisionesHistorialCuenta(this, id, mes);
        LinearLayout resumen = tarjetaPagina(ficha, 16);
        if (!dias.isEmpty()) {
            texto(resumen, "Saldo al último día · " + saldoVisible(dias.get(dias.size() - 1).saldo, cuenta.moneda),
                16, cristal.tinta, true);
        }
        if (comisiones > 0) texto(resumen, "Comisiones del mes · " + saldoVisible(comisiones, cuenta.moneda),
            15, cristal.ambar, true);
        if (!privacidad().getBoolean("ocultar_montos", false) && !dias.isEmpty()) {
            texto(resumen, "Entradas · Salidas · Saldo diario", 13, cristal.gris, true);
            resumen.addView(new GraficoCuenta(dias), new LinearLayout.LayoutParams(-1, dp(130)));
        }
        accionPagina(ficha, "Ver cifras por día", false, () -> verDiasCuenta(cuenta, dias));
        accionPagina(ficha, "Exportar este mes en CSV", false, () -> exportarCuenta(id, mes));

        LinearLayout actividad = grupoAjustes(ficha, "Movimientos");
        int limite = Math.min(items.length(), NavegacionLocal.HISTORIAL_PAGINA);
        texto(actividad, "Página " + (cursoresHistorial.size() + 1) + " · " + limite + " movimientos",
            14, cristal.gris, false);
        if (limite == 0) texto(actividad, "No hay movimientos en esta página.", 14, cristal.gris, false);
        String fechaAnterior = "";
        for (int i = 0; i < limite; i++) {
            JSONObject item = items.optJSONObject(i);
            String fecha = item.optString("fechaCivil");
            if (!fecha.equals(fechaAnterior)) {
                texto(actividad, fecha, 14, cristal.tinta, true).setAccessibilityHeading(true);
                fechaAnterior = fecha;
            }
            String motivo = item.optString("motivo");
            BigDecimal monto = new BigDecimal(item.optString("monto"));
            if (id.equals(item.optString("cuentaOrigenId")) && !"ingreso".equals(item.optString("tipo"))) monto = monto.negate();
            String estado = fecha + " · " + dinero(monto, cuenta.moneda) + " · " + estadoVisible(item);
            enlaceAjustes(actividad, motivo.isEmpty() ? tipoVisible(item) : motivo, estado, () -> {
                volverAHistorial = id + "|" + mes;
                detalleMovimiento(item);
            });
        }
        if (!cursoresHistorial.isEmpty()) accionPagina(ficha, "Página anterior", false, () -> {
            cursoresHistorial.remove(cursoresHistorial.size() - 1);
            historialCuenta(id, mes);
        });
        if (items.length() > limite) accionPagina(ficha, "Página siguiente", true, () -> {
            JSONObject ultimo = items.optJSONObject(limite - 1);
            Bundle siguienteCursor = new Bundle();
            siguienteCursor.putString("dia", ultimo.optString("fechaCivil"));
            siguienteCursor.putLong("registro", ultimo.optLong("fecha"));
            siguienteCursor.putString("id", ultimo.optString("id"));
            cursoresHistorial.add(siguienteCursor);
            historialCuenta(id, mes);
        });
        mostrarPagina(Pagina.HISTORIAL_CUENTA, clavePagina, "Historial de la cuenta", ficha);
    }

    private Button botonMesHistorial(String id, YearMonth mes, boolean haciaAdelante) {
        Button boton = botonMes(haciaAdelante);
        boton.setOnClickListener(v -> historialCuenta(id, mes));
        return boton;
    }

    private void verDiasCuenta(CuentasLocales.Saldo cuenta, ArrayList<CuentasLocales.Dia> dias) {
        LinearLayout ficha = campos();
        for (CuentasLocales.Dia dia : dias) {
            texto(ficha, dia.fecha.toString(), 15, cristal.tinta, true);
            texto(ficha, "Entradas " + saldoVisible(dia.entradas, cuenta.moneda)
                + " · Salidas " + saldoVisible(dia.salidas, cuenta.moneda)
                + "\nSaldo " + saldoVisible(dia.saldo, cuenta.moneda), 14, cristal.gris, false);
        }
        new DialogoPrivado().setTitle("Saldo por día").setView(envolver(ficha))
            .setPositiveButton("Cerrar", null).show();
    }

    private final class GraficoCuenta extends View {
        private final ArrayList<CuentasLocales.Dia> dias;
        private final android.graphics.Paint pincel = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        GraficoCuenta(ArrayList<CuentasLocales.Dia> dias) {
            super(Inicio.this);
            this.dias = dias;
            setContentDescription("Ver cifras por día");
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override protected void onDraw(android.graphics.Canvas lienzo) {
            super.onDraw(lienzo);
            float paso = getWidth() / (float) dias.size();
            float base = getHeight() - dp(4);
            long menor = dias.get(0).saldo, mayor = menor, flujo = 1;
            for (CuentasLocales.Dia dia : dias) {
                menor = Math.min(menor, dia.saldo);
                mayor = Math.max(mayor, dia.saldo);
                flujo = Math.max(flujo, Math.max(dia.entradas, dia.salidas));
            }
            android.graphics.Path linea = new android.graphics.Path();
            for (int i = 0; i < dias.size(); i++) {
                CuentasLocales.Dia dia = dias.get(i);
                float x = i * paso;
                pincel.setColor(cristal.verde);
                lienzo.drawRect(x, base - base * dia.entradas / flujo, x + paso * .42f, base, pincel);
                pincel.setColor(cristal.rojo);
                lienzo.drawRect(x + paso * .45f, base - base * dia.salidas / flujo, x + paso * .87f, base, pincel);
                float y = base * (.9f - .8f * (dia.saldo - menor) / Math.max(1L, mayor - menor));
                if (i == 0) linea.moveTo(x + paso / 2, y);
                else linea.lineTo(x + paso / 2, y);
            }
            pincel.setStyle(android.graphics.Paint.Style.STROKE);
            pincel.setColor(cristal.tinta);
            pincel.setStrokeWidth(dp(2));
            lienzo.drawPath(linea, pincel);
            pincel.setStyle(android.graphics.Paint.Style.FILL);
        }
    }

    private void exportarCuenta(String id, YearMonth mes) {
        cuentaCsv = id;
        mesCsv = mes.toString();
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("text/csv").putExtra(Intent.EXTRA_TITLE, "MiDinero-cuenta-" + mes + ".csv");
        startActivityForResult(intent, REQ_EXPORTAR_CSV_CUENTA);
    }

    private void cierreMes(YearMonth mes, boolean cerrado) {
        new DialogoPrivado().setTitle(cerrado ? "Reabrir " + mes : "Cerrar " + mes)
            .setMessage(cerrado ? "Los movimientos podrán editarse de nuevo."
                : "Se bloquearán los cambios y los registros nuevos de este mes.")
            .setNegativeButton("Cancelar", null).setPositiveButton(cerrado ? "Reabrir" : "Cerrar mes", (d, w) -> {
                try {
                    Registro.cambiarCierre(this, mes, !cerrado);
                    mostrarReportes(mes);
                } catch (IllegalArgumentException error) {
                    avisoModal("No se pudo cerrar el mes", error.getMessage());
                }
            }).show();
    }

    private void editarSaldoCuenta(CuentasLocales.Saldo cuenta) {
        Borrador fecha = new Borrador();
        if (cuenta.inicio != null) fecha.fecha = LocalDate.parse(cuenta.inicio);
        LinearLayout ficha = campos();
        texto(ficha, "Indica el saldo al comenzar el día. Los movimientos desde esa fecha se suman a ese saldo.",
            14, cristal.gris, false);
        EditText monto = campo(ficha, "Saldo al comenzar el día",
            cuenta.inicio == null ? "" : valorEditable(cuenta.montoInicial), false);
        monto.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED
            | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        controlesFecha(ficha, fecha);
        AlertDialog.Builder builder = new DialogoPrivado().setTitle("Saldo de apertura").setView(envolver(ficha))
            .setNegativeButton("Cancelar", null).setPositiveButton("Guardar", null);
        if (cuenta.inicio != null) builder.setNeutralButton("Quitar saldo inicial", (d, w) -> {
            guardarApertura(cuenta, fecha.fecha, null);
        });
        AlertDialog dialogo = builder.show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String entrada = monto.getText().toString().trim();
            boolean negativo = entrada.startsWith("-");
            Long valor = leerMonto(negativo ? entrada.substring(1) : entrada, true);
            if (valor == null) {
                monto.setError("Escribe el monto inicial");
            } else if (fecha.fecha.isAfter(LocalDate.now(Registro.BOGOTA))) {
                avisoModal("Revisa la fecha", "Elige hoy o una fecha anterior.");
            } else {
                if (guardarApertura(cuenta, fecha.fecha, negativo ? -valor : valor)) dialogo.dismiss();
            }
        });
    }

    private boolean guardarApertura(CuentasLocales.Saldo cuenta, LocalDate fecha, Long saldo) {
        try {
            CuentasLocales.saldoInicial(this, cuenta.id, fecha, saldo);
            detalleCuenta(cuenta.id);
            return true;
        } catch (android.database.sqlite.SQLiteConstraintException error) {
            avisoModal("Mes cerrado", "Reabre el mes correspondiente en Reportes para cambiar el saldo de apertura.");
            return false;
        }
    }

    private void editarBolsillo(CuentasLocales.Saldo cuenta, CuentasLocales.Bolsillo bolsillo) {
        LinearLayout ficha = campos();
        EditText nombre = campo(ficha, "Nombre, ej. Arriendo", bolsillo == null ? "" : bolsillo.nombre, false);
        EditText monto = campo(ficha, "Total apartado en " + cuenta.moneda,
            bolsillo == null ? "" : valorEditable(bolsillo.monto), true);
        texto(ficha, "Escribe 0 para dejar libre lo que habías apartado.", 14, cristal.gris, false);
        AlertDialog dialogo = new DialogoPrivado().setTitle(bolsillo == null ? "Crear bolsillo" : "Editar bolsillo")
            .setView(envolver(ficha)).setNegativeButton("Cancelar", null).setPositiveButton("Guardar", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Long valor = leerMonto(monto.getText().toString(), true);
            if (valor == null) {
                monto.setError("Escribe el importe que quieres apartar");
                return;
            }
            try {
                CuentasLocales.guardarBolsillo(this, cuenta.id, bolsillo, nombre.getText().toString(), valor);
                dialogo.dismiss();
                detalleCuenta(cuenta.id);
            } catch (IllegalArgumentException error) {
                monto.setError(error.getMessage());
            } catch (android.database.sqlite.SQLiteConstraintException error) {
                nombre.setError("Ya tienes un bolsillo con ese nombre.");
            }
        });
    }

    private void mostrarPatrimonio() {
        Patrimonio patrimonio = Registro.patrimonio(this);
        LinearLayout ficha = campos();
        texto(ficha, "Total anotado", 14, cristal.gris, true);
        texto(ficha, dinero(BigDecimal.valueOf(patrimonio.totalVisible(), 2)), 30, cristal.tinta, true);
        texto(ficha, "Personal · " + dinero(BigDecimal.valueOf(patrimonio.personal, 2)), 17, cristal.tinta, false);
        texto(ficha, "Ahorros · " + dinero(BigDecimal.valueOf(patrimonio.ahorros, 2)), 17, cristal.tinta, false);
        if (patrimonio.negocioActivo) {
            texto(ficha, "Negocio · " + dinero(BigDecimal.valueOf(patrimonio.negocio, 2)), 17, cristal.tinta, false);
        }
        texto(ficha, "Anota lo que tienes hoy. Si ya anotaste una plata en ahorros, no la repitas en personal.",
            14, cristal.gris, false);
        new DialogoPrivado().setTitle("Mis fondos").setView(ficha)
            .setNegativeButton("Cerrar", null).setPositiveButton("Editar saldos", (d, w) -> editarPatrimonio(patrimonio))
            .show();
    }

    private void editarPatrimonio(Patrimonio anterior) {
        LinearLayout ficha = campos();
        texto(ficha, "Dinero personal", 14, cristal.tinta, true);
        EditText personal = campo(ficha, "Pesos", valorEditable(anterior.personal), true);
        texto(ficha, "Ahorros", 14, cristal.tinta, true);
        EditText ahorros = campo(ficha, "Pesos", valorEditable(anterior.ahorros), true);
        CheckBox negocioActivo = new CheckBox(this);
        negocioActivo.setText("También manejo dinero de un negocio");
        negocioActivo.setChecked(anterior.negocioActivo);
        ficha.addView(negocioActivo);
        EditText negocio = campo(ficha, "Saldo del negocio en pesos", valorEditable(anterior.negocio), true);
        negocio.setVisibility(anterior.negocioActivo ? View.VISIBLE : View.GONE);
        negocioActivo.setOnCheckedChangeListener((v, habilitado) ->
            negocio.setVisibility(habilitado ? View.VISIBLE : View.GONE));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(ficha);
        AlertDialog dialogo = new DialogoPrivado().setTitle("Editar fondos").setView(scroll)
            .setNegativeButton("Cancelar", null).setPositiveButton("Guardar", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Long saldoPersonal = leerFondo(personal);
            Long saldoAhorros = leerFondo(ahorros);
            Long saldoNegocio = negocioActivo.isChecked() ? leerFondo(negocio) : Long.valueOf(anterior.negocio);
            if (saldoPersonal == null || saldoAhorros == null || saldoNegocio == null) return;
            Registro.guardarPatrimonio(this,
                new Patrimonio(saldoPersonal, saldoAhorros, saldoNegocio, negocioActivo.isChecked()));
            dialogo.dismiss();
            mostrarPatrimonio();
        });
    }

    private static Long leerFondo(EditText campo) {
        try {
            return Patrimonio.leerCentavos(campo.getText().toString());
        } catch (IllegalArgumentException error) {
            campo.setError(error.getMessage());
            return null;
        }
    }

    private static String valorEditable(long centavos) {
        return BigDecimal.valueOf(centavos, 2).stripTrailingZeros().toPlainString();
    }

    private void mostrarRecurrencias() {
        LinearLayout ficha = campos();
        ArrayList<Recurrencia> reglas = Registro.recurrencias(this);
        if (CanalApp.esPruebas(this) && RelojRecurrencias.pausado(this)) {
            texto(ficha, "Se suspendió la generación automática tras detectar un posible cambio de fecha.",
                15, cristal.gris, true);
            accionPagina(ficha, "Revisar fecha del teléfono", true, () -> {
                LocalDate fecha=LocalDate.now(Registro.BOGOTA);
                new DialogoPrivado().setTitle("¿La fecha es correcta?")
                    .setMessage("Fecha en Colombia: "+fecha+". Confírmala solo si es correcta. "
                        +"Los movimientos anteriores no se modifican; si hay registros programados de fechas "
                        +"pasadas, se podrán preparar como pendientes al reanudar.")
                    .setNegativeButton("Dejar en pausa", null).setPositiveButton("Confirmar fecha", (d,w)-> {
                        if (RelojRecurrencias.confirmar(this,fecha)) RecurrenciasAutomaticas.revisar(this);
                        mostrarRecurrencias();
                    }).show();
            });
        }
        accionPagina(ficha, "Nueva recurrencia", true, () -> editarRecurrencia(null, null));
        if (reglas.isEmpty())
            texto(ficha, "Programa ingresos o gastos que se repiten, como el arriendo o la nómina.",
                15, cristal.gris, false);
        for (Recurrencia regla : reglas) {
            LinearLayout tarjeta = tarjetaPagina(ficha, 14);
            texto(tarjeta, regla.nombre, 18, cristal.tinta, true);
            texto(tarjeta, regla.frecuencia + " · "
                + dinero(BigDecimal.valueOf(regla.montoCent, 2), regla.moneda), 15, cristal.gris, false);
            String estado = regla.terminada() ? "Finalizada" : regla.activa ? "Próximo registro · " + regla.proximo() : "Pausada";
            texto(tarjeta, estado, 14, cristal.gris, false);
            if (regla.omitidos > 0)
                texto(tarjeta, regla.omitidos + " fechas omitidas en meses cerrados", 13, cristal.gris, false);
            accionPagina(tarjeta, "Editar recurrencia", false, () -> editarRecurrencia(regla, null));
            if (!regla.terminada()) {
                accionPagina(tarjeta, regla.activa ? "Pausar" : "Reanudar", false, () -> {
                    try {
                        Registro.activarRecurrencia(this, regla.id, !regla.activa, LocalDate.now(Registro.BOGOTA));
                    } catch (IllegalStateException ex) {
                        mostrarRecurrencias();
                        avisoModal("Revisa la fecha", ex.getMessage());
                        return;
                    }
                    RecurrenciasAutomaticas.revisar(this);
                    mostrarRecurrencias();
                });
            }
        }
        mostrarPagina(Pagina.RECURRENCIAS, "", "Recurrencias", ficha);
    }

    private void editarRecurrencia(Recurrencia previa, JSONObject origen) {
        LinearLayout ficha = campos();
        LocalDate hoy = LocalDate.now(Registro.BOGOTA);
        LocalDate inicio = previa != null ? previa.proximo() : origen != null ? hoy.plusMonths(1) : hoy;
        LocalDate[] primera = {inicio};
        LocalDate[] hasta = {previa == null ? null : previa.hasta};
        boolean ingreso = previa != null ? "ingreso".equals(previa.tipo) : origen != null && origen.optBoolean("ingreso");
        String plantilla = previa != null ? previa.nombre : origen != null ? origen.optString("motivo") : "";
        String montoInicial = previa != null ? valorEditable(previa.montoCent)
            : origen != null ? origen.optString("monto") : "";
        String cuentaInicial = previa != null ? previa.cuenta : origen == null ? null
            : origen.optString(ingreso ? "cuentaDestinoId" : "cuentaOrigenId");
        String categoriaInicial = previa != null ? previa.categoria : origen == null ? null : origen.optString("categoriaId");
        String monedaInicial = previa != null ? previa.moneda : origen == null ? monedaSeleccionada
            : origen.optString("moneda", CatalogoLocal.COP);
        EditText nombre = campo(ficha, "Nombre", plantilla, false);
        Spinner tipo = selector(ficha, "Tipo de movimiento", Arrays.asList("Gasto", "Ingreso"), ingreso ? 1 : 0);
        EditText monto = campo(ficha, "Monto", montoInicial, true);
        ArrayList<Registro.Opcion> cuentas = Registro.cuentas(this);
        cuentas.add(0, new Registro.Opcion(null, "Sin cuenta asignada"));
        Spinner cuenta = selector(ficha, "Cuenta", cuentas, indiceOpcion(cuentas, cuentaInicial));
        EditText moneda = campo(ficha, "Moneda sin cuenta asignada", monedaInicial, false);
        alSeleccionar(cuenta, () -> moneda.setVisibility(cuenta.getSelectedItemPosition() == 0 ? View.VISIBLE : View.GONE));

        ArrayList<Registro.Opcion> categorias = categoriasConVacio(ingreso ? "ingreso" : "gasto", categoriaInicial, "Sin categoría");
        Spinner categoria = selectorCategoria(ficha, "Categoría", categorias, indiceOpcion(categorias, categoriaInicial));
        boolean[] ingresoActual = {ingreso};
        alSeleccionar(tipo, () -> {
            boolean elegida = tipo.getSelectedItemPosition() == 1;
            if (elegida == ingresoActual[0]) return;
            ingresoActual[0] = elegida;
            actualizarCategorias(categoria, elegida ? "ingreso" : "gasto", elegida == ingreso ? categoriaInicial : null);
        });
        Recurrencia.Frecuencia frecuenciaInicial = previa == null ? Recurrencia.Frecuencia.MENSUAL : previa.frecuencia;
        Spinner frecuencia = selector(ficha, "Frecuencia", Arrays.asList(Recurrencia.Frecuencia.values()), frecuenciaInicial.ordinal());
        Button fecha = accion("Próximo registro · " + primera[0], false, () -> {});
        fecha.setOnClickListener(v -> seleccionarFecha(primera[0], "Próximo registro", elegida -> {
            primera[0] = elegida;
            fecha.setText("Próximo registro · " + elegida);
        }));
        ficha.addView(fecha);
        Button fin = accion(hasta[0] == null ? "Añadir fecha final" : "Fecha final · " + hasta[0], false, () -> {});
        fin.setOnClickListener(v -> seleccionarFecha(hasta[0] == null ? primera[0] : hasta[0], "Fecha final", elegida -> {
            hasta[0] = elegida;
            fin.setText("Fecha final · " + elegida);
        }));
        ficha.addView(fin);
        accionPagina(ficha, "Quitar fecha final", false, () -> {
            hasta[0] = null;
            fin.setText("Añadir fecha final");
        });
        CheckBox confirmar = new CheckBox(this);
        confirmar.setText("Confirmar automáticamente al vencimiento");
        confirmar.setChecked(previa != null && previa.confirmar);
        ficha.addView(confirmar);
        texto(ficha, "Los atrasados se dejan pendientes. Solo se generan registros en Mi Dinero.", 14, cristal.gris, false);

        AlertDialog dialogo = new DialogoPrivado().setTitle(previa == null ? "Nueva recurrencia" : "Editar recurrencia")
            .setView(envolver(ficha)).setNegativeButton("Cancelar", null).setPositiveButton("Guardar", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                Long centavos = MontoRapido.centavos(monto.getText().toString());
                if (centavos == null || centavos <= 0L) throw new IllegalArgumentException("Escribe un monto mayor que cero.");
                Registro.Opcion elegida = (Registro.Opcion) cuenta.getSelectedItem();
                Registro.Opcion categoriaElegida = (Registro.Opcion) categoria.getSelectedItem();
                Recurrencia.Frecuencia periodo = (Recurrencia.Frecuencia) frecuencia.getSelectedItem();
                boolean conservarAncla = previa != null && periodo == previa.frecuencia && primera[0].equals(previa.proximo());
                if (!conservarAncla && primera[0].isBefore(hoy))
                    throw new IllegalArgumentException("Elige hoy o una fecha futura para comenzar.");
                if (hasta[0] != null && hasta[0].isBefore(primera[0]))
                    throw new IllegalArgumentException("La fecha final debe quedar después del inicio o el mismo día.");
                String codigo = elegida.id == null ? CatalogoLocal.normalizarMoneda(moneda.getText().toString()) : elegida.moneda;
                Recurrencia regla = new Recurrencia(previa == null ? null : previa.id, origen == null ? null : origen.optString("id"),
                    nombre.getText().toString().trim(), tipo.getSelectedItemPosition() == 1 ? "ingreso" : "gasto",
                    elegida.id, categoriaElegida.id, centavos, codigo, periodo,
                    conservarAncla ? previa.inicio : primera[0], hasta[0], 0, true, confirmar.isChecked(), 0);
                Registro.guardarRecurrencia(this, regla);
                dialogo.dismiss();
                RecurrenciasAutomaticas.revisar(this);
                mostrarRecurrencias();
            } catch (IllegalArgumentException | IllegalStateException error) {
                avisoModal("Revisa la recurrencia", error.getMessage());
            }
        });
    }

    private void mostrarCompromisos() {
        LinearLayout ficha = campos();
        ArrayList<Compromiso> lista = Registro.compromisos(this);
        if (lista.isEmpty()) texto(ficha, "Anota una mensualidad o un pago en cuotas para ver qué te falta.",
            16, cristal.gris, false);
        accionPagina(ficha, "Añadir compromiso", true, () -> editarCompromiso(null));
        if(CiclosTarjetaLocal.disponible(this)) accionPagina(ficha,"Cortes y pagos de tarjetas",false,
            () -> new FichasTarjeta(this,DialogoPrivado::new,this::saldoVisible,cristal.tinta).abrirCreditos());
        for (Compromiso c : lista) {
            String estado = c.terminado() ? "Pagado" : c.plazoFijo()
                ? c.pagadas + " de " + c.cuotasProgramadas() + " cuotas pagadas" : "Mensual sin fecha final";
            if (CanalApp.esPruebas(this)) {
                long atraso = SeguimientoLocal.diasVencidos(c,LocalDate.now(Registro.BOGOTA));
                if (atraso > 0) estado += " · " + atraso + (atraso == 1 ? " día vencido" : " días vencidos");
            }
            accionPagina(ficha, c.nombre + " · " + estado, false, () -> detalleCompromiso(c));
        }
        mostrarPagina(Pagina.COMPROMISOS, "", "Compromisos", ficha);
    }

    private ScrollView envolver(LinearLayout contenido) {
        ScrollView vista = new ScrollView(this);
        vista.addView(contenido);
        return vista;
    }

    private void detalleCompromiso(Compromiso c) {
        LinearLayout ficha = campos();
        LinearLayout resumen = tarjetaPagina(ficha, 16);
        texto(resumen, c.nombre, 22, cristal.tinta, true);
        texto(resumen, c.esTarjeta()?"Pago de tarjeta · "+c.moneda:"Cuota mensual", 14, cristal.gris, true);
        if(c.esTarjeta()) {
            texto(resumen,"Fecha de corte · "+c.corteTarjeta,15,cristal.gris,false);
            texto(resumen,"Fecha límite de pago · "+c.primera,15,cristal.gris,false);
        }
        texto(resumen, saldoVisible(c.cuotaCent, c.moneda), 28, cristal.tinta, true);
        if (c.plazoFijo()) {
            texto(resumen, "Total pactado · " + saldoVisible(c.totalCent(), c.moneda), 16, cristal.tinta, true);
            texto(resumen, "Pendiente · " + saldoVisible(c.pendienteCent(), c.moneda), 16, cristal.tinta, false);
            texto(resumen, "Pagadas · " + c.pagadas + " de " + c.cuotasProgramadas(), 15, cristal.gris, false);
            texto(resumen, "Última cuota · " + c.ultima(), 15, cristal.gris, false);
            if (c.limite != null) texto(resumen, "Fecha límite · " + c.limite, 15, cristal.gris, false);
        } else {
            texto(resumen, "Mensualidad sin plazo fijo · " + c.pagadas + " pagos anotados", 15, cristal.gris, false);
        }
        texto(resumen, c.terminado() ? "Compromiso completado" : "Próxima cuota · " + c.siguiente(),
            15, cristal.verde, true);
        if (CanalApp.esPruebas(this) && !c.terminado()) {
            long atraso = SeguimientoLocal.diasVencidos(c,LocalDate.now(Registro.BOGOTA));
            if (atraso > 0) texto(resumen, "Desde la cuota más antigua sin marcar: " + atraso
                + (atraso == 1 ? " día vencido. " : " días vencidos. ") + "No se calculan intereses ni multas.",
                15, cristal.ambar, true);
        }
        if (!c.terminado() && c.pagadas < 600) {
            accionPagina(ficha, "Marcar pagada", true, () -> {
                Runnable anotar=()-> {
                    try {
                        Compromiso actualizado=c.cambiarPagadas(c.pagadas+1);
                        Registro.guardarCompromiso(this,actualizado);
                        detalleCompromiso(actualizado);
                    } catch(IllegalArgumentException ex) {
                        avisoModal("No se cambió el compromiso",ex.getMessage());
                    }
                };
                if(c.esTarjeta())new DialogoPrivado().setTitle("¿Ya hiciste este pago?")
                    .setMessage("Solo anota el pago en Compromisos. No mueve dinero ni crea un movimiento.")
                    .setNegativeButton("Cancelar",null).setPositiveButton("Anotar como pagada",(d,w)->anotar.run()).show();
                else anotar.run();
            });
        }
        if(!c.esTarjeta()) accionPagina(ficha, "Editar", false, () -> editarCompromiso(c));
        else texto(ficha,"Gestiona los ciclos pendientes desde la ficha de la tarjeta. Los ya pagados quedan como historial.",
            14,cristal.gris,false);
        mostrarPagina(Pagina.COMPROMISO, c.id, "Detalle del compromiso", ficha);
    }

    private void editarCompromiso(Compromiso existente) {
        LinearLayout ficha = campos();
        EditText nombre = campo(ficha, "Nombre, por ejemplo Plan estudiante", existente == null ? "" : existente.nombre, false);
        EditText valor = campo(ficha, "Cuota en pesos", existente == null ? "" : valorEditable(existente.cuotaCent), true);
        Spinner tipo = selector(ficha, "Tipo de cobro",
            Arrays.asList("Mensual sin plazo fijo", "Número de cuotas", "Hasta una fecha"),
            existente == null ? 0 : existente.limite != null ? 2 : existente.plazoFijo() ? 1 : 0);
        EditText cuotas = campo(ficha, "Total de cuotas, por ejemplo 12",
            existente == null || existente.cuotas == 0 ? "" : Integer.toString(existente.cuotas), true);
        cuotas.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        EditText pagadas = campo(ficha, "Cuotas ya pagadas",
            existente == null ? "0" : Integer.toString(existente.pagadas), true);
        pagadas.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        LocalDate[] primera = {existente == null ? LocalDate.now(Registro.BOGOTA) : existente.primera};
        Button fecha = accion("Primera cuota · " + primera[0], false, () -> {});
        fecha.setOnClickListener(v -> new DatePickerDialog(this, (p, anio, mes, dia) -> {
            primera[0] = LocalDate.of(anio, mes + 1, dia);
            fecha.setText("Primera cuota · " + primera[0]);
        }, primera[0].getYear(), primera[0].getMonthValue() - 1, primera[0].getDayOfMonth()).show());
        ficha.addView(fecha);
        LocalDate[] fin = {existente == null ? null : existente.limite};
        Button elegirFin = accion(fin[0] == null ? "Elegir fecha final" : "Fecha final · " + fin[0], false, () -> {});
        elegirFin.setOnClickListener(v -> seleccionarFecha(fin[0] == null ? primera[0].plusMonths(1) : fin[0],
            "Fecha final del compromiso", elegida -> {
                fin[0] = elegida;
                elegirFin.setText("Fecha final · " + elegida);
            }));
        ficha.addView(elegirFin);
        Runnable mostrarPlazo = () -> {
            int tipoPago = tipo.getSelectedItemPosition();
            cuotas.setVisibility(tipoPago == 1 ? View.VISIBLE : View.GONE);
            elegirFin.setVisibility(tipoPago == 2 ? View.VISIBLE : View.GONE);
        };
        tipo.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> p, View v, int indice, long id) {
                mostrarPlazo.run();
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> p) {}
        });
        mostrarPlazo.run();
        AlertDialog.Builder constructor = new DialogoPrivado().setTitle("Compromiso mensual")
            .setView(envolver(ficha)).setNegativeButton("Cancelar", null)
            .setPositiveButton("Guardar", null);
        if (existente != null) constructor.setNeutralButton("Eliminar", (d, w) ->
            new DialogoPrivado().setTitle("¿Eliminar este compromiso?")
                .setNegativeButton("Cancelar", (x, y) -> detalleCompromiso(existente))
                .setPositiveButton("Eliminar", (x, y) -> {
                    Registro.eliminarCompromiso(this, existente.id);
                    mostrarCompromisos();
                }).show());
        AlertDialog ventana = constructor.show();
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                long cuota = Patrimonio.leerCentavos(valor.getText().toString());
                boolean fijo = tipo.getSelectedItemPosition() == 1;
                int cantidad = fijo ? Integer.parseInt(cuotas.getText().toString().trim()) : 0;
                if (fijo && cantidad == 0) {
                    cuotas.setError("Indica al menos una cuota");
                    return;
                }
                LocalDate limite = tipo.getSelectedItemPosition() == 2 ? fin[0] : null;
                if (tipo.getSelectedItemPosition() == 2 && limite == null) {
                    avisoModal("Falta la fecha final", "Elige cuándo termina el compromiso.");
                    return;
                }
                int anotadas = Integer.parseInt(pagadas.getText().toString().trim());
                Compromiso c = new Compromiso(existente == null ? java.util.UUID.randomUUID().toString() : existente.id,
                    nombre.getText().toString(), cuota, primera[0], cantidad, anotadas, limite);
                Registro.guardarCompromiso(this, c);
                ventana.dismiss();
                detalleCompromiso(c);
            } catch (NumberFormatException error) {
                avisoModal("Revisa las cuotas", "Escribe números enteros para la cantidad de cuotas.");
            } catch (IllegalArgumentException error) {
                avisoModal("Revisa el compromiso", error.getMessage());
            }
        });
    }

    private void apoyarProyecto() {
        String llave = getString(R.string.llave_apoyo_breb);
        if (!llave.isEmpty()) {
            mostrarApoyo(llave);
            return;
        }
        Uri enlace = Uri.parse(getString(R.string.enlace_apoyo).trim());
        boolean disponible = "https".equals(enlace.getScheme()) && enlace.getHost() != null;
        AlertDialog.Builder alerta = new DialogoPrivado().setTitle("Apoyar el proyecto")
            .setMessage("Mi Dinero es gratuito. Puedes apoyar su desarrollo con un aporte voluntario de monto libre, sin suscripciones ni permanencia."
                + (disponible ? "" : "\n\nEl enlace de aportes aún no está configurado."))
            .setNegativeButton("Cerrar", null);
        if (disponible) alerta.setPositiveButton("Abrir página de apoyo", (d, w) -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, enlace));
            } catch (android.content.ActivityNotFoundException error) {
                avisoModal("No se pudo abrir", "Abre el enlace desde un navegador.");
            }
        });
        alerta.show();
    }

    private void mostrarApoyo(String llave) {
        LinearLayout ficha = campos();
        LinearLayout mensaje = tarjetaPagina(ficha, 18);
        texto(mensaje, "Apoya el desarrollo ❤️", 23, cristal.tinta, true).setAccessibilityHeading(true);
        texto(mensaje, "Esta aplicación es completamente gratuita. Si disfrutas utilizarla y deseas contribuir "
            + "a su mantenimiento, desarrollo y futuras actualizaciones, puedes realizar una donación voluntaria "
            + "de cualquier importe.", 16, cristal.gris, false);

        LinearLayout metodos = campos();
        ficha.addView(metodos, new LinearLayout.LayoutParams(-1, -2));
        android.content.res.Configuration config = getResources().getConfiguration();
        boolean ladoALado = config.screenWidthDp >= 700 && config.fontScale < 1.4f;
        if (ladoALado) metodos.setOrientation(LinearLayout.HORIZONTAL);

        String titular = getString(R.string.titular_apoyo_breb);
        LinearLayout dale = tarjetaPagina(metodos, 16);
        marcaApoyo(dale, R.drawable.logo_apoyo_dale, "Dale! – Bre-B");
        texto(dale, titular, 15, cristal.gris, false);
        datoApoyo(dale, "Llave Bre-B", llave);
        copiarDatoApoyo(dale, "Copiar llave", "Llave copiada", "Llave Bre-B", llave);
        if (hayQrApoyo()) {
            accionPagina(dale, "Ampliar código QR", false, this::mostrarQrApoyo);
            accionPagina(dale, "Guardar código QR", false, this::guardarQrApoyo);
        }
        texto(dale, "Usa la llave en Bre-B desde la app de tu entidad.", 14, cristal.gris, false);

        LinearLayout bancolombia = tarjetaPagina(metodos, 16);
        marcaApoyo(bancolombia, R.drawable.logo_apoyo_bancolombia, "Bancolombia");
        texto(bancolombia, titular, 15, cristal.gris, false);
        String cuenta = getString(R.string.cuenta_apoyo_bancolombia);
        datoApoyo(bancolombia, "Cuenta de ahorros", cuenta);
        copiarDatoApoyo(bancolombia, "Copiar número de cuenta", "Número de cuenta copiado", "Cuenta de ahorros", cuenta);
        texto(bancolombia, "Puedes transferir a esta cuenta desde la app de tu entidad.", 14, cristal.gris, false);

        if (ladoALado) {
            dale.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
            LinearLayout.LayoutParams espacio = new LinearLayout.LayoutParams(0, -2, 1);
            espacio.setMarginStart(dp(12));
            bancolombia.setLayoutParams(espacio);
        }
        texto(ficha, "¡Gracias por formar parte de este proyecto!", 16, cristal.tinta, true);
        mostrarPagina(Pagina.APOYO, "", "Apoya este proyecto", ficha);
    }

    private void marcaApoyo(LinearLayout tarjeta, int logo, String nombre) {
        ImageView imagen = new ImageView(this);
        imagen.setImageResource(logo);
        imagen.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imagen.setPadding(dp(10), dp(7), dp(10), dp(7));
        imagen.setBackground(fondo(Color.WHITE, 12));
        imagen.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        tarjeta.addView(imagen, new LinearLayout.LayoutParams(dp(150), dp(52)));
        texto(tarjeta, nombre, 18, cristal.tinta, true).setAccessibilityHeading(true);
    }

    private void datoApoyo(LinearLayout tarjeta, String etiqueta, String dato) {
        texto(tarjeta, etiqueta, 14, cristal.gris, true);
        texto(tarjeta, dato, 24, cristal.tinta, true).setTextIsSelectable(true);
    }

    private void copiarDatoApoyo(LinearLayout tarjeta, String boton, String confirmacion, String etiqueta, String dato) {
        TextView estado = new TextView(this);
        estado.setTextSize(14);
        estado.setTextColor(cristal.verde);
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        estado.setVisibility(View.GONE);
        accionPagina(tarjeta, boton, true, () -> {
            ClipboardManager portapapeles = getSystemService(ClipboardManager.class);
            if (portapapeles == null) return;
            portapapeles.setPrimaryClip(ClipData.newPlainText(etiqueta, dato));
            estado.setVisibility(View.VISIBLE);
            estado.setText(confirmacion);
        });
        tarjeta.addView(estado, new LinearLayout.LayoutParams(-1, -2));
    }

    private boolean hayQrApoyo() {
        try (InputStream archivo = getAssets().open(ARCHIVO_QR_APOYO)) {
            return archivo.read() != -1;
        } catch (IOException error) {
            return false;
        }
    }

    private void mostrarQrApoyo() {
        try (InputStream archivo = getAssets().open(ARCHIVO_QR_APOYO)) {
            Bitmap qr = BitmapFactory.decodeStream(archivo);
            if (qr == null) throw new IOException();
            LinearLayout ficha = campos();
            ImageView imagen = new ImageView(this);
            imagen.setImageBitmap(qr);
            imagen.setAdjustViewBounds(true);
            imagen.setContentDescription("Código QR de Dale! para aportar por Bre-B");
            ficha.addView(imagen, new LinearLayout.LayoutParams(-1, -2));
            accionPagina(ficha, "Guardar código QR", true, this::guardarQrApoyo);
            mostrarPagina(Pagina.QR_APOYO, "", "Código QR de Dale!", ficha);
        } catch (IOException error) {
            avisoModal("Código QR no disponible", "Puedes copiar la llave desde Apoya este proyecto.");
        }
    }

    private void guardarQrApoyo() {
        Intent guardar = new Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("image/png")
            .putExtra(Intent.EXTRA_TITLE, NOMBRE_QR_APOYO);
        try {
            startActivityForResult(guardar, REQ_GUARDAR_QR_APOYO);
        } catch (android.content.ActivityNotFoundException error) {
            avisoModal("No se pudo abrir el selector de archivos", "Puedes volver a ampliar el código QR.");
        }
    }

    private void exportarQrApoyo(Uri destino) {
        new Thread(() -> {
            try (InputStream entrada = getAssets().open(ARCHIVO_QR_APOYO);
                 OutputStream salida = getContentResolver().openOutputStream(destino, "wt")) {
                if (salida == null) throw new IOException();
                byte[] buffer = new byte[8192];
                for (int leidos; (leidos = entrada.read(buffer)) != -1;) salida.write(buffer, 0, leidos);
            } catch (IOException | SecurityException error) {
                avisoExportacion("No se pudo guardar el código QR");
                return;
            }
            avisoExportacion("Código QR guardado");
        }, "MiDinero-guardar-qr").start();
    }

    private void buscarAccionesLocales() {
        if (!CanalApp.esPruebas(this)) return;
        LinearLayout ficha = campos();
        texto(ficha, "Busca el nombre de una función. Esto no busca ni crea movimientos.", 14, cristal.gris, false);
        EditText consulta = campo(ficha, "Buscar función o ajuste", "", false);
        LinearLayout resultados = campos();
        ficha.addView(resultados);
        java.util.LinkedHashMap<String, Runnable> acciones = new java.util.LinkedHashMap<>();
        acciones.put("Cuentas y categorías", this::gestionarCatalogos);
        acciones.put("Ver cuentas y saldos", this::mostrarCuentas);
        acciones.put("Informes del mes", () -> mostrarReportes(mesSeleccionado));
        acciones.put("Alcancías de ahorro", this::mostrarAlcancias);
        acciones.put("Respaldo y exportación", this::menuRespaldo);
        acciones.put("Privacidad visual", this::ajustarPrivacidad);
        acciones.put("Apariencia y experiencia", this::mostrarSelectorExperiencia);
        acciones.put("Directorio de entidades vigiladas (local)", this::directorioEntidades);
        acciones.put("Ajustes de dictado y micrófono", this::ajustarDictado);
        acciones.put("Ajustes de conexión y actualizaciones", this::opcionesActualizaciones);
        acciones.put("Ajustes del permiso de avisos bancarios", this::ajustarLecturaAvisos);
        if (Actualizaciones.conectada(this) && Actualizaciones.redDisponible(this))
            acciones.put("Indicadores económicos (abrir controles)", this::opcionesActualizaciones);
        AlertDialog[] dialogo = new AlertDialog[1];
        Runnable filtrar = () -> {
            resultados.removeAllViews();
            for (java.util.Map.Entry<String, Runnable> entry : acciones.entrySet()) {
                if (!NavegacionLocal.coincide(entry.getKey(), consulta.getText().toString())) continue;
                accionPagina(resultados, entry.getKey(), false, () -> {
                    dialogo[0].dismiss();
                    entry.getValue().run();
                });
            }
            if (resultados.getChildCount() == 0) texto(resultados, "No hay funciones con ese nombre.", 14, cristal.gris, false);
        };
        consulta.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int inicio, int antes, int n) { filtrar.run(); }
            @Override public void afterTextChanged(android.text.Editable s) { }
        });
        dialogo[0] = new DialogoPrivado().setTitle("Buscar funciones").setView(envolver(ficha))
            .setNegativeButton("Cerrar", null).show();
        filtrar.run();
    }

    private void escribirFechaMovimiento(LocalDate actual, java.util.function.Consumer<LocalDate> cambiar) {
        LinearLayout ficha = campos();
        EditText entrada = campo(ficha, "Fecha · dd/mm/aaaa",
            actual.format(DateTimeFormatter.ofPattern("dd/MM/uuuu", COLOMBIA)), false);
        texto(ficha, "No se aplica hasta que pulses Usar fecha. Puedes seguir usando el calendario.", 14, cristal.gris, false);
        AlertDialog ventana = new DialogoPrivado().setTitle("Escribir fecha")
            .setView(envolver(ficha)).setNegativeButton("Cancelar", null).setPositiveButton("Usar fecha", null).show();
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                LocalDate elegida = NavegacionLocal.fechaEscrita(entrada.getText().toString());
                cambiar.accept(elegida);
                ventana.dismiss();
            } catch (IllegalArgumentException error) { entrada.setError(error.getMessage()); }
        });
    }

    private HerramientasSoporte herramientasSoporte() {
        return new HerramientasSoporte(this, DialogoPrivado::new, privacidad().getBoolean("ocultar_montos", false));
    }

    private void ajustes() {
        LinearLayout ficha = campos();
        if (CanalApp.esPruebas(this)) accionPagina(ficha, "Buscar función o ajuste", false, this::buscarAccionesLocales);
        LinearLayout datos = grupoAjustes(ficha, "Tus datos");
        enlaceAjustes(datos, "Perfil del usuario", PoliticaCuentas.esMayorDeEdad(this) ? "Mayor de edad" : "Menor de edad",
            this::perfilUsuario);
        enlaceAjustes(datos, "Directorio de entidades vigiladas", null, this::directorioEntidades);
        enlaceAjustes(datos, "Mis fondos", null, this::mostrarPatrimonio);
        if (CanalApp.esPruebas(this)) enlaceAjustes(datos, "Soporte y pruebas locales", null,
            () -> herramientasSoporte().abrir());
        enlaceAjustes(datos, "Alcancías", null, this::mostrarAlcancias);
        enlaceAjustes(datos, "Cuentas y categorías", null, this::gestionarCatalogos);
        enlaceAjustes(datos, "Respaldo y exportación", resumenRespaldoEnAjustes(), this::menuRespaldo);

        LinearLayout preferencias = grupoAjustes(ficha, "Preferencias");
        enlaceAjustes(preferencias, "Apariencia y experiencia", cristal.experiencia.titulo,
            this::mostrarSelectorExperiencia);
        if (esReview()) enlaceAjustes(preferencias, "Icono de la aplicación",
            IconoLanzador.CIRUELA.equals(IconoLanzador.seleccionado(this)) ? "Moneda Azul" : "Clásico",
            () -> SelectorIconoLanzador.mostrar(this, cristal));
        if (esReview()) {
            enlaceAjustes(preferencias, "Volver a configurar Mi Dinero", "Incluye la rotación de temas", () -> abrirConfiguracionReview(false));
            enlaceAjustes(preferencias, "Indicadores económicos", resumenIndicadores(), () -> revisarConexion(true));
            enlaceAjustes(preferencias, "Reconocimiento de voz", mostrarMicrofono() ? "Activado" : "Apagado", this::ajustarDictado);
        }
        if (esReview()) {
            String lecturaAvisos = ConsentimientoAvisos.puedeLeer(this) ? "Activada"
                : ConsentimientoAvisos.concedido(this) ? "Falta el permiso de Android" : "Apagada";
            enlaceAjustes(preferencias, "Detección de avisos bancarios", lecturaAvisos, this::ajustarLecturaAvisos);
        }
        enlaceAjustes(preferencias, esReview() ? "Recordatorios" : "Notificaciones", null, this::notificaciones);
        if (CanalApp.esPruebas(this)) enlaceAjustes(preferencias, "Historial de importaciones CSV",
            "Resumen local, sin conservar los archivos", this::mostrarHistorialImportaciones);
        enlaceAjustes(preferencias, "Reglas de avisos", null, this::verAlias);
        enlaceAjustes(preferencias, "Probar un aviso", null, this::probarAviso);
        if (CanalApp.esPruebas(this)) {
            enlaceAjustes(preferencias, "Protección y recuperación de datos", null, this::proteccionRecuperacion);
            enlaceAjustes(preferencias, "Abrir demostración aislada", "Solo datos ficticios", this::abrirDemostracionAislada);
        }
        enlaceAjustes(preferencias, "Privacidad visual", null, this::ajustarPrivacidad);
        if (CanalApp.esPruebas(this)) enlaceAjustes(preferencias, "Ocultar cuentas en el resumen y widgets",
            "No cambia saldos ni reportes", this::ajustarCuentasOcultas);
        if (CanalApp.esPruebas(this)) enlaceAjustes(preferencias, "Permisos y datos guardados", null,
            this::verPermisosYDatos);
        if (esReview()) enlaceAjustes(preferencias, "Bloqueo biométrico o con código", BloqueoLocal.activo(this)
            ? "Activado" : "Apagado", this::ajustarBloqueo);

        LinearLayout acerca = grupoAjustes(ficha, "Sobre Mi Dinero");
        enlaceAjustes(acerca, "Detalles de la app", null, this::detalles);
        if (CanalApp.esPruebas(this)) enlaceAjustes(acerca, "Privacidad y tratamiento de datos",
            "Qué se lee, qué se guarda y cómo revocar", this::politicaPrivacidadReview);
        if (CanalApp.esPruebas(this)) enlaceAjustes(acerca, "Transparencia de red", null, this::transparenciaRedReview);
        enlaceAjustes(acerca, esReview() ? "Conexión y actualizaciones" : "Actualizaciones",
            esReview() ? (Actualizaciones.conectada(this) ? "Con conexión" : "Sin conexión") : null,
            this::opcionesActualizaciones);
        String tituloApoyo = getString(R.string.llave_apoyo_breb).isEmpty() ? "Apoyar el proyecto" : "Apoya este proyecto";
        enlaceAjustes(acerca, tituloApoyo, null, this::apoyarProyecto);
        mostrarPagina(Pagina.AJUSTES, "", "Ajustes", ficha);
    }

    private void politicaPrivacidadReview() {
        LinearLayout ficha = campos();
        texto(ficha, "Privacidad y tratamiento de datos", 20, cristal.tinta, true);
        texto(ficha, PrivacidadReview.ENCABEZADO, 14, cristal.gris, false);
        texto(ficha, "Avisos bancarios", 16, cristal.tinta, true);
        texto(ficha, PrivacidadReview.AVISOS, 14, cristal.gris, false);
        accionPagina(ficha, "Administrar detección de avisos", false, this::ajustarLecturaAvisos);
        texto(ficha, "Conexión y fuentes públicas", 16, cristal.tinta, true);
        texto(ficha, PrivacidadReview.RED, 14, cristal.gris, false);
        accionPagina(ficha, "Administrar conexión", false, this::transparenciaRedReview);
        texto(ficha, "Reconocimiento de voz", 16, cristal.tinta, true);
        texto(ficha, PrivacidadReview.VOZ_LOCAL, 14, cristal.gris, false);
        texto(ficha, PrivacidadReview.VOZ_ANDROID, 14, cristal.gris, false);
        accionPagina(ficha, "Administrar dictado", false, this::ajustarDictado);
        accionPagina(ficha, "Licencias de software de terceros", false, this::mostrarLicenciasPrivacidad);
        texto(ficha, "Almacenamiento, exportación y eliminación", 16, cristal.tinta, true);
        texto(ficha, PrivacidadReview.NEGOCIO, 14, cristal.gris, false);
        texto(ficha, PrivacidadReview.RESPALDOS, 14, cristal.gris, false);
        accionPagina(ficha, "Protección y recuperación de datos", false, this::proteccionRecuperacion);
        accionPagina(ficha, "He leído y comprendido la política", true, () -> {
            getSharedPreferences("privacidad_politica", MODE_PRIVATE).edit()
                .putInt("revision_leida", PrivacidadReview.REVISION_POLITICA).apply();
            Toast.makeText(this, "Lectura registrada. No se activó ningún permiso.", Toast.LENGTH_SHORT).show();
        });
        mostrarPagina(Pagina.APP, "", "Privacidad y tratamiento de datos", ficha);
    }

    private void mostrarLicenciasPrivacidad() {
        try (java.io.InputStream stream = getResources().openRawResource(R.raw.licencias_voz)) {
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            for (int leidos; (leidos = stream.read(buffer)) != -1;) bytes.write(buffer, 0, leidos);
            new DialogoPrivado().setTitle("Licencias de software de terceros")
                .setMessage(new String(bytes.toByteArray(), java.nio.charset.StandardCharsets.UTF_8))
                .setPositiveButton("Cerrar", null).show();
        } catch (java.io.IOException error) {
            avisoModal("Licencias", "No fue posible abrir el archivo de licencias.");
        }
    }

    private void verPermisosYDatos() {
        android.app.NotificationManager avisosAndroid = getSystemService(android.app.NotificationManager.class);
        android.app.NotificationChannel pendientes = avisosAndroid == null
            ? null : avisosAndroid.getNotificationChannel("motivos");
        boolean entrega = avisosAndroid != null && avisosAndroid.areNotificationsEnabled()
            && (pendientes == null || pendientes.getImportance() != android.app.NotificationManager.IMPORTANCE_NONE);
        boolean microfono = checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
            == android.content.pm.PackageManager.PERMISSION_GRANTED;
        avisoModal("Permisos y datos guardados",
            "Lectura de avisos bancarios: " + (ConsentimientoAvisos.puedeLeer(this) ? "habilitada"
                : ConsentimientoAvisos.permitidoPorAndroid(this) ? "autorizada en Android, apagada en Mi Dinero"
                : "sin acceso en Android")
            + "\nAlertas de pendientes: " + (entrega ? "permitidas en Android" : "bloqueadas en Android")
            + "\nMicrófono para dictado: " + (microfono ? "autorizado en Android" : "sin permiso en Android")
            + "\nBloqueo del dispositivo: " + (BloqueoLocal.disponible(this) ? "configurado" : "no configurado")
            + "\nArchivos: la app usa los que eliges en el selector de Android."
            + "\n\nEl respaldo completo copia la base local: movimientos (incluidos pendientes), cuentas, "
            + "titulares, categorías, presupuestos y demás datos registrados en la base. No incluye "
            + "archivos adjuntos guardados fuera de la base, el modelo de voz ni permisos de Android."
            + "\n\nEl CSV contiene movimientos del listado seleccionado y sus campos visibles de registro. "
            + "No reemplaza el respaldo de cuentas y configuración. No compartas estas copias sin revisar su contenido.");
    }

    private String resumenIndicadores() {
        if (!Actualizaciones.conectada(this)) return "Conserva los últimos valores guardados. Sin conexión.";
        StringBuilder resumen = new StringBuilder();
        for (String id : new String[]{DatosPublicos.TRM, DatosPublicos.IPC}) {
            DatosPublicos.Dato dato = DatosPublicos.leer(this, id);
            if (dato == null) continue;
            if (resumen.length() > 0) resumen.append(" · ");
            resumen.append(id.toUpperCase(java.util.Locale.ROOT)).append(" ").append(dato.valor)
                .append(" · ").append(dato.desde);
            if (dato.vencido(LocalDate.now(Registro.BOGOTA))) resumen.append(" (posiblemente desactualizado)");
        }
        return resumen.length() == 0 ? "Aún no se han consultado fuentes oficiales." : resumen.toString();
    }

    private void ajustarDictado() {
        LinearLayout ficha = campos();
        CheckBox activar = new CheckBox(this);
        activar.setText("Mostrar el botón de dictado");
        activar.setChecked(mostrarMicrofono());
        ficha.addView(activar);
        boolean sistema = preferenciasDictado().getBoolean("sistema", false);
        texto(ficha, Actualizaciones.conectada(this) && sistema ? "Motor preferido · Voz de Android"
            : "Motor preferido · Español descargado en el teléfono", 15, cristal.tinta, true);
        texto(ficha, PrivacidadReview.VOZ_LOCAL + " El permiso del micrófono se solicita al pulsar Dictar.",
            14, cristal.gris, false);
        ficha.addView(DescargaVozReview.crear(this, cristal, () -> activar.setChecked(true)));
        AlertDialog.Builder dialogo = new DialogoPrivado().setTitle("Reconocimiento de voz").setView(envolver(ficha))
            .setNegativeButton("Cancelar", null).setPositiveButton("Usar motor local", (d, w) ->
                guardarDictado(activar.isChecked(), false));
        if (Actualizaciones.conectada(this)) dialogo.setNeutralButton("Voz de Android", (d, w) ->
            new DialogoPrivado().setTitle("¿Autorizas usar el servicio de voz de Android?")
                .setMessage(PrivacidadReview.VOZ_ANDROID + " Si falla, Mi Dinero intenta usar Vosk si está instalado.")
                .setNegativeButton("Cancelar", null).setPositiveButton("Autorizar voz de Android", (x, y) ->
                    guardarDictado(true, true)).show());
        dialogo.show();
    }

    private void guardarDictado(boolean activo, boolean sistema) {
        dictado.cancelar();
        preferenciasDictado().edit().putBoolean("activo", activo).putBoolean("sistema", sistema).apply();
        cambiarExperiencia(cristal.experiencia);
    }

    private void preguntarConexion(boolean inicio) {
        if (selectorConexion != null && selectorConexion.isShowing()) return;
        selectorConexion = new DialogoPrivado().setTitle("¿Quieres usar Mi Dinero con internet?")
            .setMessage("Con conexión, Mi Dinero puede avisarte de nuevas funciones y correcciones, y consultar el valor oficial de la UVT.\n\n"
                + "Sin conexión, todo el registro sigue funcionando. No recibirás avisos automáticos de nuevas versiones y la UVT quedará en el valor guardado o en el que ingreses en Ajustes.\n\n"
                + "Tus cuentas y movimientos se guardan en este teléfono en ambos modos.")
            .setCancelable(!inicio)
            .setNegativeButton("Usar sin conexión", (d, w) -> elegirConexion(false))
            .setPositiveButton("Usar con conexión", (d, w) -> elegirConexion(true))
            .setOnDismissListener(d -> {
                selectorConexion = null;
                if (inicio && Actualizaciones.decidida(this)) continuarInicio();
            }).show();
    }

    private void elegirConexion(boolean conectar) {
        Actualizaciones.elegirConexion(this, conectar);
        if (conectar) revisarConexion(false);
        else {
            dictado.cancelar();
            actualizacionPendiente = null;
        }
        if (paginaActual == Pagina.AJUSTES) ajustes();
    }

    private void revisarConexion(boolean manual) {
        if (manual && esReview() && !Actualizaciones.conectada(this)) {
            avisoModal("Modo sin conexión", "Las consultas opcionales están apagadas. Puedes cambiar este modo en Transparencia de red.");
            return;
        }
        if (manual && !Actualizaciones.redDisponible(this)) {
            avisoModal("Sin conexión", "Cuando tengas internet podrás buscar cambios. Tu registro sigue disponible.");
            return;
        }
        boolean iniciada = Actualizaciones.comprobarReview(this, manual, resultado -> runOnUiThread(() -> {
            if (isFinishing() || isDestroyed() || !Actualizaciones.vigente(this, resultado)) return;
            if ((resultado.cambioUvt || !resultado.datosActualizados.isEmpty()) && paginaActual == Pagina.AJUSTES) ajustes();
            if (manual) {
                String version = CanalApp.esPruebas(this) ? "Esta edición independiente no consulta versiones de otras ramas."
                    : resultado.errorVersion ? "El canal de versiones no está disponible en este momento."
                    : resultado.version == null ? "No se encontró una versión nueva." : "Hay una versión nueva.";
                String fiscal = resultado.errorUvt ? "No se pudo comprobar la UVT oficial. Se conserva el valor guardado."
                    : resultado.uvt == null ? "" : "La DIAN publica " + dinero(BigDecimal.valueOf(resultado.uvt.pesos))
                        + " para " + resultado.uvt.anio + ". Se respetan los valores que hayas configurado manualmente.";
                if (resultado.errorDatos) fiscal += (fiscal.isEmpty() ? "" : "\n\n")
                    + "Algún indicador oficial no respondió. Se conservan sus últimos valores válidos.";
                if (!resultado.datosActualizados.isEmpty()) fiscal += (fiscal.isEmpty() ? "" : "\n\n")
                    + "Indicadores actualizados: " + String.join(", ", resultado.datosActualizados) + ".";
                if (resultado.version == null) avisoModal("Resultado de la búsqueda", version + "\n\n" + fiscal);
                else if (!fiscal.isEmpty()) android.widget.Toast.makeText(this, fiscal, android.widget.Toast.LENGTH_LONG).show();
            }
            if (resultado.version != null) {
                actualizacionPendiente = resultado.version;
                mostrarActualizacionPendiente();
            }
        }));
        if (manual) android.widget.Toast.makeText(this,
            iniciada ? (CanalApp.esPruebas(this) ? "Consultando indicadores oficiales…" : "Buscando versiones y valores de la UVT…")
                : "Ya hay una búsqueda en curso.",
            android.widget.Toast.LENGTH_SHORT).show();
    }

    private void transparenciaRedReview() {
        if (!CanalApp.esPruebas(this)) return;
        boolean conRed = Actualizaciones.conectada(this);
        LinearLayout ficha = campos();
        texto(ficha, conRed ? "Con conexión opcional" : "Sin conexión opcional", 20, cristal.tinta, true);
        texto(ficha, "El modo controla las conexiones opcionales de Mi Dinero, no el Wi-Fi o el tráfico de otras apps.",
            14, cristal.gris, false);
        texto(ficha, "Indicadores oficiales: solo cuando activas conexión y eliges Consultar. "
            + "Se accede a DIAN, DANE y datos.gov.co; reciben la petición y pueden ver tu IP, no tus movimientos. "
            + "Sin conexión se conservan los últimos valores guardados.", 14, cristal.gris, false);
        texto(ficha, "Actualizaciones de la edición independiente: no consulta ni descarga versiones de Review original o Estable.",
            14, cristal.gris, false);
        texto(ficha, "Modelo de voz español: descarga única de alphacephei.com cuando autorizas esa descarga; "
            + "después el dictado local no necesita red. No hay actualización automática del modelo.", 14, cristal.gris, false);
        texto(ficha, "Voz de Android: opcional con conexión, permiso propio y al pulsar Dictar; si el motor no es local, "
            + "el proveedor de Android puede recibir el audio o la transcripción, incluidos montos o entidades que menciones. Su tratamiento depende del proveedor.", 14, cristal.gris, false);
        texto(ficha, "Si abres un enlace o eliges otra app para compartir o guardar archivos, ese programa puede usar su propia red.",
            14, cristal.gris, false);
        AlertDialog.Builder panel = new DialogoPrivado().setTitle("Transparencia de red").setView(envolver(ficha))
            .setNegativeButton("Cerrar", null)
            .setNeutralButton(conRed ? "Desactivar conexiones" : "Activar conexiones", (d, w) -> {
                elegirConexion(!conRed);
                transparenciaRedReview();
            });
        if (conRed) panel.setPositiveButton("Consultar datos oficiales", (d, w) -> revisarConexion(true));
        panel.show();
    }

    private void opcionesActualizaciones() {
        if (CanalApp.esPruebas(this)) {
            transparenciaRedReview();
            return;
        }
        if (esReview()) {
            boolean conectada = Actualizaciones.conectada(this);
            AlertDialog.Builder opciones = new DialogoPrivado().setTitle("Conexión y actualizaciones")
                .setMessage((CanalApp.esPruebas(this) ? "Instalada · " + CalidadReview.edicion(this) + "\n\n" : "")
                    + (conectada
                    ? "Modo con conexión. Mi Dinero busca versiones al abrir y consulta la UVT oficial. Tus datos financieros se guardan en el teléfono."
                    : "Modo sin conexión. Tus datos y la UVT guardada siguen disponibles. Los avisos de nuevas versiones y la actualización automática de la UVT están desactivados."))
                .setNegativeButton("Cerrar", null)
                .setNeutralButton("Cambiar modo", (d, w) -> preguntarConexion(false));
            if (conectada) opciones.setPositiveButton("Buscar ahora", (d, w) -> revisarConexion(true));
            opciones.show();
            return;
        }
        android.content.SharedPreferences datos = Actualizaciones.datos(this);
        LinearLayout ficha = campos();
        CheckBox automaticas = new CheckBox(this);
        automaticas.setText("Comprobar al abrir si hay conexión");
        automaticas.setChecked(datos.getBoolean("consultar_auto", false));
        ficha.addView(automaticas);
        CheckBox estables = new CheckBox(this);
        boolean esReview = CanalApp.esReview(this);
        estables.setText("Solo versiones estables");
        estables.setChecked(datos.getBoolean("solo_estables", false));
        if (esReview) ficha.addView(estables);
        texto(ficha, "La comprobación se realiza al abrir la app. Si hay una versión disponible, podrás elegir qué hacer.",
            14, cristal.gris, false);
        new DialogoPrivado().setTitle("Actualizaciones").setView(envolver(ficha))
            .setNeutralButton("Configurar fuente", (d, w) -> configurarActualizaciones())
            .setNegativeButton("Cerrar", null).setPositiveButton("Guardar", (d, w) -> datos.edit()
                .putBoolean("consultar_auto", automaticas.isChecked())
                .putBoolean("solo_estables", esReview && estables.isChecked())
                .remove("ultima_apertura").apply()).show();
    }

    private void configurarActualizaciones() {
        android.content.SharedPreferences datos = Actualizaciones.datos(this);
        EditText campo = new EditText(this);
        campo.setSingleLine();
        campo.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        campo.setHint("Vacío para usar el canal oficial");
        campo.setText(datos.getString("fuente", ""));
        AlertDialog ventana = dialogo("Fuente de actualizaciones de esta edición", campo)
            .setPositiveButton("Guardar", null).show();
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String nueva = campo.getText().toString().trim();
            try {
                if (!nueva.isEmpty()) Actualizaciones.https(nueva);
            } catch (IllegalArgumentException error) {
                campo.setError("Escribe una dirección HTTPS válida");
                return;
            }
            android.content.SharedPreferences.Editor cambio = datos.edit();
            if (nueva.isEmpty()) cambio.remove("fuente"); else cambio.putString("fuente", nueva);
            cambio.remove("ultima_apertura").apply();
            ventana.dismiss();
        });
    }

    @Override public void onWindowFocusChanged(boolean activo) {
        super.onWindowFocusChanged(activo);
        if (activo && actualizacionPendiente != null)
            getWindow().getDecorView().post(this::mostrarActualizacionPendiente);
    }

    private void mostrarActualizacionPendiente() {
        if (actualizacionPendiente == null || !hasWindowFocus() || isFinishing() || isDestroyed() || requiereDesbloqueo()
                || configuracionReview != null && configuracionReview.visible()) return;
        Actualizaciones.Version version = actualizacionPendiente;
        actualizacionPendiente = null;
        boolean activas = esReview() ? Actualizaciones.conectada(this)
            : Actualizaciones.datos(this).getBoolean("consultar_auto", false);
        if (activas && !CanalApp.esPruebas(this) && Actualizaciones.canal(this).equals(version.canal)) mostrarActualizacion(version);
    }

    private void mostrarActualizacion(Actualizaciones.Version version) {
        if (!getPackageName().equals(version.paquete)) {
            elegirAccionActualizacion(version, "Estable se instala como una app independiente de Review.");
        } else elegirAccionActualizacion(version, null);
    }

    private void elegirAccionActualizacion(Actualizaciones.Version version, String detalle) {
        LinearLayout ficha = campos();
        if (CanalApp.esPruebas(this)) {
            texto(ficha, "Instalada · " + CalidadReview.edicion(this), 14, cristal.gris, false);
            texto(ficha, "Paquete disponible · " + version.paquete, 14, cristal.gris, false);
        }
        if (detalle != null) texto(ficha, detalle, 14, cristal.gris, false);
        android.content.SharedPreferences datos = Actualizaciones.datos(this);
        AlertDialog ventana = new DialogoPrivado().setTitle("Versión " + version.nombre + " disponible")
            .setView(envolver(ficha)).setNegativeButton("Cerrar", null).create();
        String[] botones = {"Actualizar", "Saltar esta versión", "Solo versiones estables", "Deshabilitar"};
        for (int i = 0; i < botones.length; i++) {
            int accion = i;
            accionPagina(ficha, botones[i], i == 0, () -> {
                ventana.dismiss();
                switch (accion) {
                    case 0:
                        if (esReview() && !Actualizaciones.conectada(this)) {
                            avisoModal("Modo sin conexión", "No se abrió el navegador para la actualización.");
                            break;
                        }
                        try {
                            startActivity(Actualizaciones.abrir(version));
                        } catch (android.content.ActivityNotFoundException error) {
                            avisoModal("Descarga", "Necesitas un navegador para abrir el enlace.");
                        }
                        break;
                    case 1:
                        datos.edit().putLong("saltar_" + version.canal, version.codigo).apply();
                        break;
                    case 2:
                        datos.edit().putBoolean("solo_estables", true).remove("ultima_apertura").apply();
                        break;
                    default:
                        if (esReview()) elegirConexion(false);
                        else datos.edit().putBoolean("consultar_auto", false).apply();
                }
            });
        }
        ventana.show();
    }

    private String resumenRespaldoEnAjustes() {
        if (CanalApp.esPruebas(this)) return SaludDatos.estadoVerificacion(this)
            + " · " + CalidadReview.edicion(this);
        if (esReview()) return "Copias manuales con contraseña";
        android.content.SharedPreferences datos = RespaldoSemanal.datos(this);
        if (!datos.contains("carpeta")) return "Copia semanal desactivada";
        long ultimo = datos.getLong("ultimo", 0);
        String estado = ultimo == 0 ? "Primera copia pendiente" : "Última copia: " + Registro.fechaCivil(ultimo);
        if (datos.getBoolean("error", false)) estado += " · Falló el último intento";
        return estado;
    }

    private void opcionesCifrado(boolean exportar) {
        Intent archivo = new Intent(exportar ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType(exportar ? "application/octet-stream" : "*/*");
        if (exportar) archivo.putExtra(Intent.EXTRA_TITLE, "MiDinero-" + LocalDate.now(Registro.BOGOTA) + ".mdc");
        startActivityForResult(archivo, exportar ? REQ_EXPORTAR_CIFRADO : REQ_RESTAURAR_CIFRADO);
    }

    private void claveRespaldo(Uri archivo, boolean exportar, boolean copiaDeRetorno) {
        claveRespaldo(archivo, exportar, copiaDeRetorno, false);
    }

    private void claveRespaldo(Uri archivo, boolean exportar, boolean copiaDeRetorno, boolean ensayo) {
        if (!exportar && esCsvSeleccionado(archivo)) {
            avisoModal("Este archivo es CSV", "Para recuperar las cuentas y los estados de Review, elige la copia cifrada .mdc. El CSV no es una copia completa.");
            return;
        }
        LinearLayout ficha = campos();
        if (copiaDeRetorno) texto(ficha, "Crea una contraseña para recuperar los datos actuales de Pruebas. "
            + "Solo después de verificar esta copia se reemplazarán los datos.", 15, cristal.gris, false);
        EditText clave = campo(ficha, "Contraseña del respaldo", "", false);
        clave.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText repetir = exportar ? campo(ficha, "Repite la contraseña", "", false) : null;
        if (repetir != null) repetir.setInputType(clave.getInputType());
        texto(ficha, "Usa de 8 a 256 caracteres. La contraseña se necesita para restaurar la copia.",
            14, cristal.gris, false);
        AlertDialog dialogo = new DialogoPrivado()
            .setTitle(copiaDeRetorno ? "Copia de retorno de Pruebas" : exportar ? "Cifrar respaldo" : "Abrir respaldo cifrado")
            .setView(envolver(ficha)).setNegativeButton("Cancelar", (d, w) -> { if (copiaDeRetorno) cerrarRespaldoPendiente(); })
            .setPositiveButton(copiaDeRetorno ? "Guardar y reemplazar" : "Continuar", null).show();
        if (copiaDeRetorno) dialogo.setOnCancelListener(d -> cerrarRespaldoPendiente());
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            int n = clave.length();
            if (n < 8 || n > 256) {
                clave.setError("Escribe de 8 a 256 caracteres.");
                return;
            }
            if (repetir != null && !android.text.TextUtils.equals(clave.getText(), repetir.getText())) {
                repetir.setError("Las contraseñas son distintas.");
                return;
            }
            char[] secreto = new char[n];
            clave.getText().getChars(0, n, secreto, 0);
            clave.getText().clear();
            if (repetir != null) repetir.getText().clear();
            dialogo.dismiss();
            if (copiaDeRetorno) {
                Respaldo.Vista pendiente = respaldoPendiente;
                respaldoPendiente = null;
                origenRespaldoPendiente = null;
                if (pendiente != null) aplicarRespaldo(pendiente, archivo, secreto);
                else Arrays.fill(secreto, '\0');
                return;
            }
            if (ensayo) {
                ensayarRespaldo(archivo, secreto);
                return;
            }
            if (!exportar) {
                previsualizarRespaldo(archivo, secreto);
                return;
            }
            new Thread(() -> {
                String mensaje;
                try {
                    Respaldo.exportarSqlite(getApplicationContext(), archivo, secreto);
                    if (CanalApp.esPruebas(this)) {
                        try {
                            Respaldo.ensayar(getApplicationContext(), archivo, secreto);
                            SaludDatos.marcarVerificado(this);
                            mensaje = "Copia cifrada guardada y comprobada.";
                        } catch (IOException | RuntimeException lectura) {
                            mensaje = "Se guardó el archivo, pero no se pudo comprobar. "
                                + "Usa «Ensayar respaldo» o guarda otra copia en una ubicación que permita volver a abrirla.";
                        }
                    } else mensaje = "Copia cifrada guardada en la ubicación que elegiste.";
                } catch (IOException | RuntimeException error) {
                    mensaje = "No se completó la copia. Elige una ubicación con espacio y vuelve a intentarlo.";
                } finally {
                    Arrays.fill(secreto, '\0');
                }
                String resultado = mensaje;
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) avisoModal("Respaldo cifrado", resultado);
                });
            }, "MiDinero-exportar-cifrado").start();
        });
    }

    private void ensayarRespaldo(Uri archivo, char[] clave) {
        new Thread(() -> {
            String resultado;
            try {
                Respaldo.Vista vista = Respaldo.ensayar(getApplicationContext(), archivo, clave);
                resultado = "El archivo se abrió y migró en una copia temporal. " + vista.cuentas
                    + " cuentas, " + vista.confirmados + " confirmados y " + vista.pendientes + " pendientes.";
            } catch (IOException | RuntimeException error) {
                resultado = "No pasó el ensayo: " + error.getMessage();
            } finally {
                Arrays.fill(clave, '\0');
            }
            String mensaje = resultado;
            runOnUiThread(() -> { if (!isFinishing() && !isDestroyed())
                avisoModal("Ensayo sin restaurar", mensaje + "\nTus datos actuales no cambiaron."); });
        }, "MiDinero-ensayo-respaldo").start();
    }

    private void mostrarDiagnosticoDatos() {
        new Thread(() -> {
            String mensaje;
            try {
                java.util.List<String> resultado;
                synchronized (Registro.class) {
                    java.io.File base = getDatabasePath("mi-dinero.sqlite");
                    try (android.database.sqlite.SQLiteDatabase lectura =
                        android.database.sqlite.SQLiteDatabase.openDatabase(base.getAbsolutePath(), null,
                            android.database.sqlite.SQLiteDatabase.OPEN_READONLY)) {
                        resultado = SaludDatos.diagnosticar(lectura);
                    }
                }
                mensaje = resultado.isEmpty() ? "Sin inconsistencias en estas comprobaciones."
                    : String.join("\n", resultado);
            } catch (RuntimeException error) {
                mensaje = "No se pudo completar la comprobación.";
            }
            String resultado = mensaje;
            runOnUiThread(() -> { if (!isFinishing() && !isDestroyed())
                avisoModal("Diagnóstico de datos", resultado + "\nNo se cambió ningún movimiento."); });
        }, "MiDinero-diagnostico-datos").start();
    }

    private void proteccionRecuperacion() {
        LinearLayout ficha=campos();
        boolean privado=!getApplicationContext().isDeviceProtectedStorage();
        boolean bloqueo=BloqueoLocal.activo(this), equipo=BloqueoLocal.disponible(this);
        texto(ficha,"Base activa",19,cristal.tinta,true).setAccessibilityHeading(true);
        texto(ficha,"Es SQLite en el almacenamiento privado de la app. "
            +(privado?"Este contexto usa almacenamiento protegido por credenciales del dispositivo."
                :"Este contexto no indica almacenamiento protegido por credenciales; no verifiques secretos aquí."),
            15,cristal.gris,false);
        texto(ficha,"Mi Dinero no aplica cifrado propio a la base activa. Esta pantalla no certifica el cifrado físico del teléfono."
            +" No activa, cambia ni prueba claves.",15,cristal.gris,false);
        texto(ficha,(equipo?"Android informa un bloqueo de pantalla configurado. ":"Android no informa un bloqueo de pantalla seguro. ")
            +(bloqueo?"El bloqueo de acceso de Mi Dinero está activado.":"El bloqueo de acceso de Mi Dinero está apagado.")
            +" Bloquear la pantalla de la app no cifra la base.",15,cristal.gris,false);
        texto(ficha,"Plan de recuperación",19,cristal.tinta,true).setAccessibilityHeading(true);
        texto(ficha,"1. Exporta un respaldo cifrado .mdc. El cifrado del archivo no reemplaza la protección del teléfono."
            +"\n2. Guarda dos copias en sitios bajo tu control y la contraseña por separado. No hay recuperación de esa contraseña."
            +"\n3. En otra instalación abre la vista previa y verifica cuenta, movimientos y fechas antes de restaurar."
            +" No aceptes reemplazar tus datos antes de comprobar tu copia de retorno. El CSV no es un respaldo completo.",
            15,cristal.gris,false);
        new DialogoPrivado().setTitle("Protección y recuperación").setView(envolver(ficha))
            .setNegativeButton("Cerrar",null).setPositiveButton("Abrir opciones de respaldo",(d,w)->menuRespaldo()).show();
    }

    private void abrirDemostracionAislada() {
        new DialogoPrivado().setTitle("¿Abrir la demostración?")
            .setMessage("Se inicia una base ficticia separada y temporal. No usa tus cuentas ni modifica Mi Dinero. Al salir se borra la práctica.")
            .setNegativeButton("Cancelar",null).setPositiveButton("Abrir demostración",(d,w)->
                startActivity(new Intent(this,DemoActivity.class))).show();
    }

    private void menuRespaldo() {
        if (esReview()) {
            boolean pruebas = CanalApp.esPruebas(this);
            String[] operaciones = {
                "Exportar respaldo completo (.mdc)", "Restaurar o migrar respaldo completo (.mdc)",
                "Archivos SQLite y CSV (sin cifrar)"
            };
            if (pruebas) operaciones = new String[]{operaciones[0], operaciones[1], operaciones[2],
                "Ensayar respaldo .mdc sin restaurar", "Diagnóstico de datos", SaludDatos.estadoVerificacion(this),
                "Intercambio Android ↔ Apple (cuentas y movimientos)"};
            new DialogoPrivado().setTitle("Respaldo y portabilidad").setItems(operaciones, (d, i) -> {
                if (i == 3) {
                    Intent archivo = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
                    startActivityForResult(archivo, REQ_ENSAYAR_RESPALDO);
                } else if (i == 4) mostrarDiagnosticoDatos();
                else if (i == 5) avisoModal("Copia cifrada comprobada",
                    "La fecha se registra al guardar y abrir una copia de esta instalación. "
                    + "El ensayo de un archivo anterior no reemplaza una copia actual.");
                else if (i == 6 && CanalApp.esPruebas(this)) menuIntercambio();
                else if (i == 2) menuRespaldoClasico();
                else if (i == 1 && CanalApp.esPruebas(this)) {
                    new DialogoPrivado().setTitle("Migrar desde Mi Dinero Review")
                        .setMessage("En la app anterior, abre Ajustes → Respaldo y exportación → Exportar respaldo cifrado "
                            + "y guarda el archivo .mdc. No elijas el CSV. Esto no toca la app anterior.")
                        .setNegativeButton("Cancelar", null).setPositiveButton("Elegir .mdc", (x, w) -> opcionesCifrado(false)).show();
                } else opcionesCifrado(i == 0);
            }).setNegativeButton("Cerrar", null).show();
            return;
        }
        menuRespaldoClasico();
    }

    private IntercambioSeleccion.Plan intercambioExportacionPendiente;
    private String perfilIntercambioPendiente;
    private static final String ALCANCE_INTERCAMBIO =
        "Intercambio v1 compatible con cuentas COP (efectivo, ahorro, corriente, depósitos bajo/ordinario o sin definir) y movimientos con cuentas asignadas, incluidos pendientes y transferencias. "
        + "No admite tarjetas de crédito, otras monedas, movimientos sin cuenta o anteriores al saldo inicial. Conserva la fecha civil, no la hora, y no equivale a MDC completo: no incluye fotos, presupuestos, deudas, compromisos, exenciones GMF, historial de eliminados ni vínculos avanzados de negocio.";
    private void menuIntercambio() {
        if(!CanalApp.esPruebas(this))return;
        if(privacidad().getBoolean("ocultar_montos",false)){avisoModal("Modo discreto","Desactívalo para intercambiar datos.");return;}
        intercambioExportacionPendiente=null;
        new DialogoPrivado().setTitle("Intercambio Android ↔ Apple")
            .setMessage(ALCANCE_INTERCAMBIO+"\n\nPuedes elegir las cuentas COP compatibles y revisar cuáles quedan fuera. Una transferencia y su comisión se omiten juntas si falta una cuenta o un registro incompatible. El archivo JSON NO está cifrado; conserva también tu MDC cifrado.")
            .setNegativeButton("Cancelar",null)
            .setNeutralButton("Importar JSON",(d,w)->{
                Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
                startActivityForResult(i,REQ_INTERCAMBIO_IMPORTAR);
            }).setPositiveButton("Exportar JSON",(d,w)->menuPerfilIntercambio()).show();
    }
    private void menuPerfilIntercambio(){
        if(privacidad().getBoolean("ocultar_montos",false))return;
        new DialogoPrivado().setTitle("¿Qué información quieres separar?")
            .setItems(new String[]{"Solo Negocio (cuentas clasificadas)","Solo Personal (cuentas clasificadas)",
                "Elegir manualmente cuentas COP compatibles","Clasificar una cuenta"},(d,w)->{
                if(w==0)prepararIntercambioExportacion(null,"negocio");
                else if(w==1)prepararIntercambioExportacion(null,"personal");
                else if(w==2)elegirCuentasIntercambio();
                else clasificarCuentaIntercambio();
            }).setNegativeButton("Cancelar",null).show();
    }
    private void clasificarCuentaIntercambio(){
        if(privacidad().getBoolean("ocultar_montos",false))return;
        try {
            ArrayList<IntercambioSeleccion.Cuenta> cs=new ArrayList<>();
            for(IntercambioSeleccion.Cuenta c:IntercambioLocal.catalogoExportacion(getApplicationContext()))if(c.elegible())cs.add(c);
            if(cs.isEmpty()){avisoModal("Sin cuentas compatibles","No hay cuentas COP compatibles para clasificar.");return;}
            String[] nombres=new String[cs.size()];
            for(int i=0;i<cs.size();i++)nombres[i]=cs.get(i).nombre+" · "+IntercambioFormato.s(cs.get(i).dato,"uso").replace("_"," ");
            new DialogoPrivado().setTitle("Asignar perfil de una cuenta").setItems(nombres,(d,w)->{
                IntercambioSeleccion.Cuenta cuenta=cs.get(w);
                String[] usos={"personal","negocio","sin_clasificar"};
                new DialogoPrivado().setTitle(cuenta.nombre)
                    .setItems(new String[]{"Personal","Negocio","Sin clasificar"},(d2,w2)->{
                        String uso=usos[w2];
                        new DialogoPrivado().setTitle("Confirmar clasificación")
                            .setMessage("Asignar "+cuenta.nombre+" a "+uso.replace("_"," ")+". Solo cambia su etiqueta; no se modifican saldos, movimientos ni titular. Las cuentas con movimientos contradictorios se excluyen de la exportación guiada.")
                            .setNegativeButton("Cancelar",null).setPositiveButton("Guardar etiqueta",(d3,w3)->{
                                if(privacidad().getBoolean("ocultar_montos",false))return;
                                try{IntercambioLocal.clasificarCuenta(getApplicationContext(),cuenta.id,uso);clasificarCuentaIntercambio();}
                                catch(RuntimeException e){avisoModal("No se guardó","La clasificación no se pudo guardar.");}
                            }).show();
                    }).setNegativeButton("Cancelar",null).show();
            }).setNegativeButton("Volver",(d,w)->menuPerfilIntercambio()).show();
        }catch(RuntimeException e){avisoModal("No se pudo leer","Vuelve a abrir el intercambio.");}
    }
    private void elegirCuentasIntercambio(){
        if(privacidad().getBoolean("ocultar_montos",false))return;
        new Thread(()->{
            try{
                java.util.List<IntercambioSeleccion.Cuenta> catalogo=IntercambioLocal.catalogoExportacion(getApplicationContext());
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed()||privacidad().getBoolean("ocultar_montos",false))return;
                    ArrayList<IntercambioSeleccion.Cuenta> compatibles=new ArrayList<>();
                    for(IntercambioSeleccion.Cuenta c:catalogo)if(c.elegible())compatibles.add(c);
                    if(compatibles.isEmpty()){
                        avisoModal("No hay cuentas compatibles","El intercambio v1 requiere cuentas COP no crediticias. Conserva tus cuentas de crédito, divisas y demás datos en un MDC cifrado.");
                        return;
                    }
                    String[] nombres=new String[compatibles.size()];boolean[] marcas=new boolean[compatibles.size()];
                    for(int i=0;i<compatibles.size();i++){
                        IntercambioSeleccion.Cuenta c=compatibles.get(i);
                        nombres[i]=c.nombre+(IntercambioFormato.b(c.dato,"activa")?"":" · inactiva");
                        marcas[i]=true;
                    }
                    int incompatibles=catalogo.size()-compatibles.size();
                    new DialogoPrivado().setTitle("Elegir cuentas COP · "+incompatibles+" no compatibles")
                        .setMultiChoiceItems(nombres,marcas,(d,i,activo)->marcas[i]=activo)
                        .setNegativeButton("Cancelar",null)
                        .setPositiveButton("Vista previa",(d,w)->{
                            java.util.Set<String> ids=new java.util.LinkedHashSet<>();
                            for(int i=0;i<marcas.length;i++)if(marcas[i])ids.add(compatibles.get(i).id);
                            if(ids.isEmpty()){avisoModal("Sin selección","Selecciona al menos una cuenta compatible.");return;}
                            prepararIntercambioExportacion(ids);
                        }).show();
                });
            }catch(RuntimeException err){
                runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())avisoModal("No se pudo leer el catálogo","Tus datos siguen intactos. Vuelve a abrir el intercambio.");});
            }
        },"MiDinero-seleccion-intercambio").start();
    }
    private void prepararIntercambioExportacion(java.util.Set<String> seleccion){
        prepararIntercambioExportacion(seleccion,null);
    }
    private void prepararIntercambioExportacion(java.util.Set<String> seleccion,String perfil){
        if(privacidad().getBoolean("ocultar_montos",false))return;
        new Thread(()->{
            try {
                IntercambioSeleccion.Plan plan=IntercambioLocal.prepararExportacion(getApplicationContext(),seleccion,perfil);
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed()||privacidad().getBoolean("ocultar_montos",false))return;
                    LinearLayout ficha=campos();
                    if(perfil!=null)texto(ficha,"Solo "+perfil+" · clasificación explícita por cuenta. No es una clasificación individual de movimientos. Las cuentas mixtas, sin clasificar o del otro perfil se excluyen. Las transferencias cruzadas y sus comisiones se omiten enteras; los saldos pueden diferir. Ningún dato original se borra.",15,cristal.tinta,true);
                    texto(ficha,IntercambioSeleccion.resumen(plan),15,cristal.tinta,false);
                    new DialogoPrivado().setTitle("Vista previa · exportar "+(plan.parcial()?"parcial":"cuentas"))
                        .setView(envolver(ficha)).setNegativeButton("Cancelar",null)
                        .setNeutralButton("Cambiar selección",(d,w)->menuPerfilIntercambio())
                        .setPositiveButton(plan.parcial()?"Guardar JSON parcial":"Guardar JSON",(d,w)->{
                            if(privacidad().getBoolean("ocultar_montos",false))return;
                            intercambioExportacionPendiente=plan;
                            perfilIntercambioPendiente=perfil;
                            String nombre="MiDinero-intercambio-"+(perfil==null?"":perfil+"-")+(plan.parcial()?"parcial-":"")+LocalDate.now(Registro.BOGOTA)+".json";
                            Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                                .setType("application/json").putExtra(Intent.EXTRA_TITLE,nombre);
                            try{startActivityForResult(i,REQ_INTERCAMBIO_EXPORTAR);}
                            catch(RuntimeException err){intercambioExportacionPendiente=null;avisoModal("No se pudo abrir el selector","Elige otra ubicación; tus datos no se modificaron.");}
                        }).show();
                });
            }catch(IllegalArgumentException err){
                runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())avisoModal("Exportación no preparada",err.getMessage());});
            }catch(org.json.JSONException | RuntimeException err){
                runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())avisoModal("Exportación no preparada","El archivo no pudo validarse. Tus datos no se modificaron.");});
            }
        },"MiDinero-vista-intercambio").start();
    }
    private void procesarIntercambio(Uri uri,boolean exportar) {
        final IntercambioSeleccion.Plan preparada=intercambioExportacionPendiente;
        final String perfil=perfilIntercambioPendiente;
        intercambioExportacionPendiente=null;perfilIntercambioPendiente=null;
        if(!CanalApp.esPruebas(this)||privacidad().getBoolean("ocultar_montos",false))return;
        if(exportar && preparada==null){
            avisoModal("Vista previa caducada","Vuelve a elegir las cuentas y revisa la vista previa. No se escribieron datos en el archivo.");
            return;
        }
        new Thread(()->{
            try {
                if(exportar){
                    IntercambioSeleccion.Plan actual=IntercambioLocal.prepararExportacion(getApplicationContext(),preparada.seleccion,perfil);
                    if(!preparada.mismo(actual))
                        throw new IllegalArgumentException("Los datos cambiaron desde la vista previa. Vuelve a seleccionar y confirmar; no se escribieron datos.");
                    if(privacidad().getBoolean("ocultar_montos",false))
                        throw new IllegalArgumentException("Modo discreto activado. No se escribieron datos.");
                    String json=actual.json;
                    try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        if(out==null)throw new IOException("No se pudo abrir el destino.");
                        out.write(json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    }
                    runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())avisoModal("Intercambio guardado",(preparada.parcial()?"JSON parcial guardado. Se omitieron "+preparada.omitidas.size()+" cuenta(s) y "+preparada.movimientosOmitidos()+" movimiento(s). Los saldos de destino pueden diferir. ":"JSON v1 guardado. ")+"Sin cifrado; conserva un MDC completo.");});
                } else {
                    byte[] bytes;
                    try(InputStream in=getContentResolver().openInputStream(uri);
                        java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
                        if(in==null)throw new IOException("No se pudo abrir el archivo.");
                        byte[] buffer=new byte[8192];int l,total=0;
                        while((l=in.read(buffer))!=-1) {
                            if(l==0)continue;
                            total=Math.addExact(total,l);
                            if(total>IntercambioFormato.MAX_BYTES)throw new IOException("El archivo supera 16 MiB.");
                            out.write(buffer,0,l);
                        }
                        bytes=out.toByteArray();
                    }
                    String json=java.nio.charset.StandardCharsets.UTF_8.newDecoder()
                        .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                        .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                        .decode(java.nio.ByteBuffer.wrap(bytes)).toString();
                    IntercambioLocal.Vista previa=IntercambioLocal.previsualizar(getApplicationContext(),IntercambioFormato.leer(json));
                    runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())confirmarIntercambio(previa);});
                }
            }catch(IllegalArgumentException e){
                runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())avisoModal(exportar?"Exportación cancelada":"Intercambio no aplicado",e.getMessage());});
            }catch(IOException | org.json.JSONException | RuntimeException e){
                runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())avisoModal(exportar?"Exportación no completada":"Intercambio no aplicado",exportar?"No se pudo guardar o validar el archivo completo. Si el selector creó un archivo, no lo uses; vuelve a exportar. Tus registros locales no se modificaron.":"No se pudo validar o abrir el archivo. No se importaron datos.");});
            }
        },"MiDinero-intercambio").start();
    }
    private void confirmarIntercambio(IntercambioLocal.Vista previa) {
        if(privacidad().getBoolean("ocultar_montos",false))return;
        StringBuilder mensaje=new StringBuilder("Se añadirán "+previa.cuentasNuevas+" cuenta(s) y "+previa.movimientosNuevos+" movimiento(s). Se conservarán sin duplicar "+previa.cuentasIguales+" cuenta(s) y "+previa.movimientosIguales+" movimiento(s) ya idénticos.\n\n");
        mensaje.append(IntercambioImportacionSaldos.resumen(previa.doc,previa.saldos));
        mensaje.append("\n\nNo reemplaza ni elimina cuentas o movimientos. Si cambian los datos o un mes cerrado impide la operación, se cancela todo. Conserva una copia cifrada MDC.");
        LinearLayout ficha=campos();texto(ficha,mensaje.toString(),15,cristal.tinta,false);
        new DialogoPrivado().setTitle("Vista previa · importar sin borrar").setView(envolver(ficha))
            .setNegativeButton("Cancelar",null).setPositiveButton("Añadir registros",(d,w)->{
                if(privacidad().getBoolean("ocultar_montos",false))return;
                new Thread(()->{
                    try {
                        IntercambioLocal.Vista r=IntercambioLocal.aplicar(getApplicationContext(),previa);
                        runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())avisoModal("Intercambio registrado",
                            "Añadidas "+r.cuentasNuevas+" cuenta(s) y "+r.movimientosNuevos+" movimiento(s). Saldos y campos v1 verificados sin sobrescribir ni duplicar registros idénticos.");});
                    }catch(RuntimeException e){
                        runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())avisoModal("Importación cancelada",e instanceof IllegalArgumentException||e instanceof IllegalStateException?e.getMessage():"No se reemplazaron datos. Revisa los conflictos y abre nuevamente el archivo.");});
                    }
                },"MiDinero-importar-intercambio").start();
            }).show();
    }

    private void menuRespaldoClasico() {
        ArrayList<String> opciones = new ArrayList<>(Arrays.asList(
            "Subir a Google Drive / Guardar respaldo",
            "Restaurar respaldo SQLite (.sqlite)",
            "Exportar movimientos para hoja de cálculo (.csv)"
        ));
        opciones.add(esReview() ? "Importar movimientos CSV" : "Copia semanal automática");
        new DialogoPrivado().setTitle("Respaldo y portabilidad")
            .setItems(opciones.toArray(new String[0]), (d, i) -> {
                String fecha = LocalDate.now(Registro.BOGOTA).toString();
                if (i == 0) {
                    opcionesExportacion(null, null);
                } else if (i == 1) {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("*/*");
                    startActivityForResult(intent, REQ_RESTAURAR_SQLITE);
                } else if (i == 2) {
                    String nombre = "MiDinero-" + fecha + ".csv";
                    new DialogoPrivado().setTitle("Exportar movimientos CSV")
                        .setNegativeButton("Cancelar", null)
                        .setNeutralButton("Subir a Drive / Compartir",
                            (x, w) -> compartirExportacion(nombre, "text/csv", null, null))
                        .setPositiveButton("Guardar en teléfono", (x, w) -> startActivityForResult(
                            new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                                .setType("text/csv").putExtra(Intent.EXTRA_TITLE, nombre), REQ_EXPORTAR_CSV)).show();
                } else if (!esReview()) opcionesRespaldoSemanal();
                else new DialogoPrivado().setTitle("CSV: solo movimientos")
                    .setMessage("No restaura cuentas, titularidades ni confirmaciones originales. "
                        + "Para migrar Mi Dinero usa el respaldo completo .mdc.")
                    .setNegativeButton("Cancelar", null).setPositiveButton("Importar hoja CSV", (x, w) ->
                        startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                            .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), REQ_IMPORTAR_CSV)).show();
            }).setNegativeButton("Cerrar", null).show();
    }

    private android.content.SharedPreferences plantillasCsv() {
        return getSharedPreferences("plantillas_csv_locales", MODE_PRIVATE);
    }

    private void leerImportacionCsv(Uri uri) {
        new Thread(() -> {
            try (InputStream entrada = getContentResolver().openInputStream(uri)) {
                if (entrada == null) throw new IOException("No se pudo abrir el archivo.");
                ImportacionCsv.Archivo archivo = ImportacionCsv.leer(entrada);
                boolean repetido = Registro.csvYaImportado(getApplicationContext(), ImportacionCsv.huella(archivo));
                java.util.Set<Integer> rechazadas = repetido
                    ? Registro.csvRechazadas(getApplicationContext(), ImportacionCsv.huella(archivo))
                    : java.util.Collections.emptySet();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (repetido && rechazadas.isEmpty()) avisarCsvRepetido();
                    else configurarImportacionCsv(archivo, archivo.columnas.clone(), false, false, true,
                        CatalogoLocal.COP, null, null, false, false, (char) 0, rechazadas);
                });
            } catch (IOException | RuntimeException error) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) avisoModal("Revisa el archivo CSV",
                        error instanceof IOException ? error.getMessage() : "No se pudo leer el CSV o verificar si ya se importó.");
                });
            }
        }, "MiDinero-leer-csv").start();
    }

    private void avisarCsvRepetido() {
        avisoModal("Este CSV ya se aplicó", "Es el mismo contenido que importaste antes, aunque cambie su nombre. "
            + "No se añadió ningún movimiento. Para agregar otros movimientos, selecciona un archivo distinto.");
    }

    private void configurarImportacionCsv(ImportacionCsv.Archivo archivo, int[] columnas, boolean mesPrimero,
                                         boolean positivosComoGasto, boolean negativosComoGasto,
                                         String monedaBase, String cuentaId, String bancoId, boolean recordar,
                                         boolean fechaConfirmada, char decimales, java.util.Set<Integer> rechazadas) {
        LinearLayout ficha = campos();
        if (!rechazadas.isEmpty()) texto(ficha, "Este CSV ya se aplicó. Solo podrás corregir " + rechazadas.size()
            + " filas rechazadas; las demás no se vuelven a importar.", 15, cristal.ambar, true);
        texto(ficha, "Fecha y Monto son obligatorios. Los datos quedan pendientes y no afectan el saldo hasta que los confirmes.",
            15, cristal.gris, false);
        ArrayList<Registro.Opcion> bancos = CatalogoLocal.entidades(this);
        bancos.removeIf(b -> "efectivo".equals(b.id));
        bancos.add(0, new Registro.Opcion("", "Sin banco / sin plantilla"));
        Spinner banco = selector(ficha, "Banco o entidad del archivo", bancos, indiceOpcion(bancos, bancoId));
        ArrayList<String> nombres = new ArrayList<>();
        nombres.add("Sin columna");
        nombres.addAll(archivo.encabezados);
        Spinner[] asignaciones = new Spinner[ImportacionCsv.CAMPOS.length];
        for (int i = 0; i < asignaciones.length; i++)
            asignaciones[i] = selector(ficha, ImportacionCsv.CAMPOS[i], nombres, columnas[i] + 1);
        Spinner orden = selector(ficha, "Fecha no ISO", Arrays.asList("Pedir si es ambigua", "Día / mes / año",
            "Mes / día / año"), !fechaConfirmada ? 0 : mesPrimero ? 2 : 1);
        Spinner montoFormato = selector(ficha, "Cantidad como 1.234 o 1,234",
            Arrays.asList("Pedir si es ambigua", "Coma decimal · punto de miles", "Punto decimal · coma de miles"),
            decimales == ',' ? 1 : decimales == '.' ? 2 : 0);
        Spinner positivos = selector(ficha, "Positivos sin tipo", Arrays.asList("Ingreso (+)", "Gasto (+)"), positivosComoGasto ? 1 : 0);
        Spinner negativos = selector(ficha, "Negativos sin tipo", Arrays.asList("Gasto (−)", "Ingreso (−)"), negativosComoGasto ? 0 : 1);
        texto(ficha, "Si una fila trae un tipo válido, prevalece sobre estas reglas.", 13, cristal.gris, false);
        EditText moneda = campo(ficha, "Moneda cuando el CSV no la indique", monedaBase, false);
        accionPagina(ficha, "Cargar plantilla del banco elegido", false, () -> {
            Registro.Opcion seleccion = (Registro.Opcion) banco.getSelectedItem();
            if (seleccion.id.isEmpty()) {
                avisoModal("Elige el banco", "Selecciona la entidad del archivo antes de cargar una plantilla.");
                return;
            }
            String guardada = plantillasCsv().getString(seleccion.id, null);
            if (guardada == null) {
                avisoModal("Sin plantilla", "Todavía no has guardado una plantilla local para " + seleccion.nombre + ".");
                return;
            }
            try {
                PlantillaCsv plantilla = PlantillaCsv.cargar(guardada, archivo.encabezados);
                for (int i = 0; i < asignaciones.length; i++) asignaciones[i].setSelection(plantilla.columnas[i] + 1);
                orden.setSelection(!plantilla.fechaConfirmada ? 0 : plantilla.mesPrimero ? 2 : 1);
                montoFormato.setSelection(plantilla.decimales == ',' ? 1 : plantilla.decimales == '.' ? 2 : 0);
                positivos.setSelection(plantilla.positivosComoGasto ? 1 : 0);
                negativos.setSelection(plantilla.negativosComoGasto ? 0 : 1);
                moneda.setText(plantilla.moneda);
                avisoModal("Plantilla cargada", "Revisa las columnas y los signos en la vista previa antes de aplicar.");
            } catch (org.json.JSONException | IllegalArgumentException error) {
                avisoModal("La plantilla no coincide", "Revisa los encabezados de este archivo y vuelve a asignar las columnas. No cambié tus selecciones.");
            }
        });
        CheckBox guardarPlantilla = new CheckBox(this);
        guardarPlantilla.setText("Recordar columnas, moneda y signos para este banco después de importar");
        guardarPlantilla.setChecked(recordar);
        if (rechazadas.isEmpty()) ficha.addView(guardarPlantilla);

        ArrayList<Registro.Opcion> cuentas = Registro.cuentas(this);
        cuentas.add(0, new Registro.Opcion("", "Sin asignar"));
        Spinner cuenta = selector(ficha, "Sugerir cuenta en ingresos y gastos de la misma moneda",
            cuentas, indiceOpcion(cuentas, cuentaId));
        AlertDialog dialogo = new DialogoPrivado().setTitle("Importar movimientos CSV").setView(envolver(ficha))
            .setNegativeButton("Cancelar", null).setPositiveButton(
                    rechazadas.isEmpty() ? "Vista previa" : "Elegir fila rechazada", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String base;
            try {
                base = CatalogoLocal.normalizarMoneda(moneda.getText().toString());
            } catch (IllegalArgumentException error) {
                moneda.setError(error.getMessage());
                return;
            }
            int[] seleccion = new int[asignaciones.length];
            for (int i = 0; i < asignaciones.length; i++) seleccion[i] = asignaciones[i].getSelectedItemPosition() - 1;
            if (seleccion[0] < 0 || seleccion[1] < 0 || seleccion[0] == seleccion[1]) {
                avisoModal("Faltan columnas", "Elige columnas distintas para Fecha y Monto.");
                return;
            }
            boolean guardar = rechazadas.isEmpty() && guardarPlantilla.isChecked();
            Registro.Opcion entidad = (Registro.Opcion) banco.getSelectedItem();
            if (guardar && entidad.id.isEmpty()) {
                avisoModal("Elige el banco", "Para recordar una plantilla debes indicar explícitamente su banco.");
                return;
            }
            int formatoMonto = montoFormato.getSelectedItemPosition();
            PlantillaCsv configuracion = new PlantillaCsv(seleccion, orden.getSelectedItemPosition() == 2,
                positivos.getSelectedItemPosition() == 1, negativos.getSelectedItemPosition() == 0, base,
                orden.getSelectedItemPosition() != 0, formatoMonto == 1 ? ',' : formatoMonto == 2 ? '.' : (char) 0);
            String plantilla = null;
            if (guardar) {
                try {
                    plantilla = configuracion.guardar(archivo.encabezados);
                } catch (org.json.JSONException | IllegalArgumentException error) {
                    avisoModal("No se puede guardar la plantilla", "Usa encabezados únicos en las columnas asignadas "
                        + "o desmarca la opción de recordar. Todavía puedes importar.");
                    return;
                }
            }
            Registro.Opcion elegida = (Registro.Opcion) cuenta.getSelectedItem();
            dialogo.dismiss();
            if (rechazadas.isEmpty()) previsualizarImportacionCsv(archivo, configuracion, entidad, elegida, plantilla);
            else elegirCorreccionCsv(archivo, configuracion, elegida, rechazadas, 0);
        });
    }

    private static String resumenSignosCsv(ImportacionCsv.Vista vista, boolean positivo) {
        int ingresos = 0, gastos = 0, transferencias = 0;
        for (ImportacionCsv.Fila fila : vista.movimientos) if (fila.positivo == positivo) {
            if ("ingreso".equals(fila.tipo)) ingresos++;
            else if ("gasto".equals(fila.tipo)) gastos++;
            else transferencias++;
        }
        return (positivo ? "Positivos (+): " : "Negativos (−): ") + ingresos + " ingresos · " + gastos + " gastos"
            + (transferencias > 0 ? " · " + transferencias + " transferencias" : "");
    }

    private void previsualizarImportacionCsv(ImportacionCsv.Archivo archivo, PlantillaCsv configuracion,
            Registro.Opcion entidad, Registro.Opcion cuenta, String plantilla) {
        new Thread(() -> {
            ImportacionCsv.Vista vista = ImportacionCsv.preparar(archivo, configuracion.columnas, configuracion.mesPrimero,
                configuracion.positivosComoGasto, configuracion.negativosComoGasto, configuracion.moneda,
                configuracion.fechaConfirmada, configuracion.decimales, java.util.Collections.emptyMap(), null);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                LinearLayout ficha = campos();
                texto(ficha, vista.movimientos.size() + " movimientos válidos antes de revisar repetidos", 19, cristal.tinta, true);
                texto(ficha, resumenSignosCsv(vista, true), 14, cristal.tinta, false);
                texto(ficha, resumenSignosCsv(vista, false), 14, cristal.tinta, false);
                if (vista.omitidas > 0)
                    texto(ficha, vista.omitidas + " filas omitidas por formato. Primeras filas afectadas: " + vista.filasInvalidas + ".",
                        14, cristal.ambar, false);
                if (!vista.fechasAmbiguas.isEmpty() || !vista.montosAmbiguos.isEmpty())
                    texto(ficha, "Hay " + vista.fechasAmbiguas.size() + " fechas y " + vista.montosAmbiguos.size()
                        + " montos ambiguos. Ajusta el formato del extracto para incluirlos; no se adivinarán.",
                        15, cristal.ambar, true);
                compararTotalesCsv(ficha, vista, configuracion.moneda);
                texto(ficha, "Todos los movimientos quedan pendientes y no cambian tus saldos.",
                    14, cristal.gris, false);
                if (!cuenta.id.isEmpty()) texto(ficha, "Cuenta sugerida para ingresos y gastos en " + cuenta.moneda
                    + ": " + cuenta.nombre + ".", 14, cristal.gris, false);
                if (plantilla != null) texto(ficha, "Se guardará la plantilla local para " + entidad.nombre
                    + " solo si se aplica el archivo.", 14, cristal.gris, false);
                for (ImportacionCsv.Fila fila : vista.movimientos.subList(0, Math.min(vista.movimientos.size(), 5))) {
                    LinearLayout tarjeta = tarjetaPagina(ficha, 12);
                    texto(tarjeta, fila.motivo.isEmpty() ? "Movimiento CSV" : fila.motivo, 15, cristal.tinta, true);
                    texto(tarjeta, fila.fecha + " · " + capitalizar(fila.tipo) + " · CSV " + (fila.positivo ? "+" : "−")
                        + dinero(BigDecimal.valueOf(fila.montoCent, 2), fila.moneda), 14, cristal.gris, false);
                    if (!fila.etiquetas.isEmpty())
                        texto(tarjeta, String.join(", ", fila.etiquetas), 13, cristal.gris, false);
                }
                AlertDialog.Builder dialogo = new DialogoPrivado().setTitle("Vista previa del CSV").setView(envolver(ficha))
                    .setNegativeButton("Cancelar", null).setNeutralButton("Ajustar columnas", (d, w) ->
                        configurarImportacionCsv(archivo, configuracion.columnas, configuracion.mesPrimero,
                            configuracion.positivosComoGasto, configuracion.negativosComoGasto, configuracion.moneda,
                            cuenta.id, entidad.id, plantilla != null, configuracion.fechaConfirmada,
                            configuracion.decimales, java.util.Collections.emptySet()));
                if (!vista.movimientos.isEmpty() || !vista.rechazadas.isEmpty()) {
                    String aplicar = vista.movimientos.isEmpty() ? "Guardar solo filas rechazadas" : "Importar como pendientes";
                    dialogo.setPositiveButton(aplicar, (d, w) -> guardarImportacionCsv(
                        vista, cuenta.id.isEmpty() ? null : cuenta.id, entidad.id, plantilla));
                }
                dialogo.show();
            });
        }, "MiDinero-previsualizar-csv").start();
    }

    private void compararTotalesCsv(LinearLayout ficha, ImportacionCsv.Vista vista, String moneda) {
        LinearLayout comparacion = tarjetaPagina(ficha, 12);
        texto(comparacion, "Cuadrar con el extracto · " + moneda, 16, cristal.tinta, true);
        texto(comparacion, "Opcional. Escribe los totales del extracto sin signo ni separador de miles. "
            + "Se comparan los ingresos y gastos interpretados en esta moneda, sin transferencias y antes de excluir duplicados.",
            13, cristal.gris, false);
        EditText debitos = campo(comparacion, "Total débitos del extracto", "", false);
        EditText creditos = campo(comparacion, "Total créditos del extracto", "", false);
        TextView resultado = texto(comparacion, "", 14, cristal.gris, false);
        Runnable limpiar = () -> resultado.setText("");
        debitos.addTextChangedListener(observarTexto(limpiar));
        creditos.addTextChangedListener(observarTexto(limpiar));
        accionPagina(comparacion, "Comparar totales", false, () -> {
            long d, c;
            try {
                d = ImportacionCsv.totalDeclarado(debitos.getText().toString().trim());
                debitos.setError(null);
            } catch (IllegalArgumentException | ArithmeticException error) {
                debitos.setError("Escribe el total positivo (o 0), sin separador de miles.");
                return;
            }
            try {
                c = ImportacionCsv.totalDeclarado(creditos.getText().toString().trim());
                creditos.setError(null);
            } catch (IllegalArgumentException | ArithmeticException error) {
                creditos.setError("Escribe el total positivo (o 0), sin separador de miles.");
                return;
            }
            long[] interpretado = ImportacionCsv.subtotales(vista, moneda);
            long difD = interpretado[0] - d, difC = interpretado[1] - c;
            resultado.setText((difD == 0 && difC == 0 ? "Los totales coinciden." : "No coinciden. Revisa columnas, signos y filas omitidas.")
                + "\nDébitos leídos: " + saldoVisible(interpretado[0], moneda) + " · Diferencia: " + saldoVisible(difD, moneda)
                + "\nCréditos leídos: " + saldoVisible(interpretado[1], moneda) + " · Diferencia: " + saldoVisible(difC, moneda));
        });
    }

    private android.text.TextWatcher observarTexto(Runnable cambio) {
        return new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int inicio, int n, int despues) { }
            @Override public void onTextChanged(CharSequence s, int inicio, int antes, int n) { cambio.run(); }
            @Override public void afterTextChanged(android.text.Editable s) { }
        };
    }

    private void elegirCorreccionCsv(ImportacionCsv.Archivo archivo, PlantillaCsv configuracion,
                                     Registro.Opcion cuenta, java.util.Set<Integer> rechazadas, int pagina) {
        ArrayList<Integer> filas = new ArrayList<>(rechazadas);
        LinearLayout ficha = campos();
        int desde = pagina * 15, hasta = Math.min(desde + 15, filas.size());
        texto(ficha, "Solo se actualiza la fila que elijas. Las filas válidas ya aplicadas se mantienen intactas.",
            14, cristal.gris, false);
        AlertDialog[] dialogo = new AlertDialog[1];
        for (int i = desde; i < hasta; i++) {
            int fila = filas.get(i);
            if (fila < 2 || fila - 2 >= archivo.filas.size()) continue;
            accionPagina(ficha, "Corregir fila de datos " + (fila - 1), false, () -> {
                dialogo[0].dismiss();
                editarCorreccionCsv(archivo, configuracion, cuenta, rechazadas, pagina, fila);
            });
        }
        if (desde > 0) accionPagina(ficha, "Página anterior", false, () -> {
            dialogo[0].dismiss(); elegirCorreccionCsv(archivo, configuracion, cuenta, rechazadas, pagina - 1);
        });
        if (hasta < filas.size()) accionPagina(ficha, "Página siguiente", false, () -> {
            dialogo[0].dismiss(); elegirCorreccionCsv(archivo, configuracion, cuenta, rechazadas, pagina + 1);
        });
        dialogo[0] = new DialogoPrivado().setTitle("Corregir filas rechazadas")
            .setView(envolver(ficha)).setNegativeButton("Cerrar", null).show();
    }

    private void editarCorreccionCsv(ImportacionCsv.Archivo archivo, PlantillaCsv configuracion,
            Registro.Opcion cuenta, java.util.Set<Integer> rechazadas, int pagina, int fila) {
        LinearLayout ficha = campos();
        List<String> valores = archivo.filas.get(fila - 2);
        texto(ficha, "Valores del CSV: " + ImportacionCsv.celda(valores, configuracion.columnas[0]) + " · "
            + ImportacionCsv.celda(valores, configuracion.columnas[1]) + " · "
            + ImportacionCsv.celda(valores, configuracion.columnas[3]), 14, cristal.gris, false);
        EditText fecha = campo(ficha, "Fecha corregida · AAAA-MM-DD", "", false);
        EditText importe = campo(ficha, "Monto corregido · sin separador de miles", "", false);
        Spinner tipo = selector(ficha, "Tipo corregido", Arrays.asList("Elige", "Ingreso", "Gasto", "Transferencia"), 0);
        String monedaPrevia = ImportacionCsv.celda(valores, configuracion.columnas[5]);
        EditText moneda = campo(ficha, "Moneda", monedaPrevia.isEmpty() ? configuracion.moneda : monedaPrevia, false);
        AlertDialog dialogo = new DialogoPrivado().setTitle("Revisar esta fila rechazada")
            .setView(envolver(ficha)).setNegativeButton("Volver", (d, w) ->
                elegirCorreccionCsv(archivo, configuracion, cuenta, rechazadas, pagina))
            .setPositiveButton("Vista previa de esta fila", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (tipo.getSelectedItemPosition() == 0) {
                avisoModal("Selecciona el tipo", "Elige si el registro fue ingreso, gasto o transferencia.");
                return;
            }
            String divisa;
            try { divisa = CatalogoLocal.normalizarMoneda(moneda.getText().toString()); }
            catch (IllegalArgumentException error) { moneda.setError(error.getMessage()); return; }
            String clase = Arrays.asList("", "ingreso", "gasto", "transferencia").get(tipo.getSelectedItemPosition());
            String[] correccion = {fecha.getText().toString().trim(), importe.getText().toString().trim(), clase, divisa};
            ImportacionCsv.Vista vista = ImportacionCsv.preparar(archivo, configuracion.columnas, configuracion.mesPrimero,
                configuracion.positivosComoGasto, configuracion.negativosComoGasto, configuracion.moneda,
                configuracion.fechaConfirmada, configuracion.decimales,
                java.util.Collections.singletonMap(fila, correccion), java.util.Collections.singleton(fila));
            if (vista.movimientos.size() != 1) {
                avisoModal("La fila todavía no es válida", "Revisa la fecha AAAA-MM-DD, el monto sin miles y la moneda. "
                    + "Si la descripción o etiquetas no son válidas, vuelve a ajustar sus columnas.");
                return;
            }
            ImportacionCsv.Fila movimiento = vista.movimientos.get(0);
            new DialogoPrivado().setTitle("Confirmar solo esta fila")
                .setMessage(movimiento.fecha + " · " + capitalizar(movimiento.tipo) + " · "
                    + saldoVisible(movimiento.montoCent, movimiento.moneda)
                    + "\nSe guardará como pendiente. No se vuelven a aplicar las otras filas.")
                .setNegativeButton("Seguir editando", null)
                .setPositiveButton("Aplicar fila", (d, w) -> {
                    dialogo.dismiss();
                    guardarImportacionCsv(vista, cuenta.id.isEmpty() ? null : cuenta.id, "", null);
                }).show();
        });
    }

    private void guardarImportacionCsv(ImportacionCsv.Vista vista, String cuenta, String banco, String plantilla) {
        new Thread(() -> {
            try {
                if (CanalApp.esPruebas(this)) {
                    java.io.File base = getDatabasePath("mi-dinero.sqlite");
                    java.io.File carpeta = base.getParentFile();
                    if (carpeta == null || !carpeta.isDirectory()) carpeta = getFilesDir();
                    EspacioMiDinero.exigir(carpeta, Math.addExact(base.length(),
                        EspacioMiDinero.estimarCsv(vista)), 1, "importar los movimientos CSV");
                }
                Registro.ResultadoCsv resultado = Registro.guardarCsv(getApplicationContext(), vista, cuenta);
                boolean pendienteGuardar = plantilla != null && resultado.nuevos > 0;
                boolean guardada = pendienteGuardar && plantillasCsv().edit().putString(banco, plantilla).commit();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (resultado.archivoRepetido) {
                        avisarCsvRepetido();
                        return;
                    }
                    avisoModal("Importación CSV terminada", resultado.nuevos + " agregados como pendientes\n"
                        + resultado.repetidos + " repetidos · " + resultado.cerrados + " en meses cerrados"
                        + (resultado.rechazadosRestantes == 0 ? "" : "\n" + resultado.rechazadosRestantes
                            + " filas rechazadas. Para corregirlas, vuelve a elegir el mismo archivo sin editarlo.")
                        + (!pendienteGuardar ? "" : guardada ? "\nPlantilla local guardada." : "\nNo se pudo guardar la plantilla local."));
                });
            } catch (IOException error) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) avisoModal("No se pudo iniciar la importación", error.getMessage());
                });
            } catch (RuntimeException error) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) avisoModal("No se pudo completar la importación CSV",
                        "Puedes volver a elegir el mismo archivo. Si ya se aplicó, la app avisará y no lo duplicará.");
                });
            }
        }, "MiDinero-guardar-csv").start();
    }

    private void opcionesExportacion(YearMonth mes, String moneda) {
        boolean pdf = mes != null;
        String mime = pdf ? "application/pdf" : "application/octet-stream";
        String nombre = pdf ? "MiDinero-" + mes + "-" + moneda + ".pdf" : "MiDinero-" + hoyAsistente() + ".sqlite";
        new DialogoPrivado().setTitle(pdf ? "Resumen mensual" : "Respaldo SQLite")
            .setMessage(pdf ? "El PDF incluye saldos y movimientos de " + mes + " en " + moneda + "."
                : "La copia incluye tus cuentas, movimientos y ajustes locales.")
            .setNegativeButton("Cancelar", null)
            .setNeutralButton("Subir a Drive / Compartir", (d, w) -> compartirExportacion(nombre, mime, mes, moneda))
            .setPositiveButton(pdf ? "Guardar en teléfono" : "Guardar respaldo", (d, w) -> {
                if (pdf) {
                    mesPdf = mes.toString();
                    monedaPdf = moneda;
                }
                Intent guardar = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType(mime).putExtra(Intent.EXTRA_TITLE, nombre);
                startActivityForResult(guardar, pdf ? REQ_EXPORTAR_PDF : REQ_EXPORTAR_SQLITE);
            }).show();
    }

    private void compartirExportacion(String nombre, String mime, YearMonth mes, String moneda) {
        compartirExportacion(nombre, mime, mes, moneda, null);
    }

    private void compartirExportacion(String nombre, String mime, YearMonth mes, String moneda, String lista) {
        new Thread(() -> {
            try {
                Context app = getApplicationContext();
                java.io.File archivo = RespaldoFileProvider.preparar(app, nombre);
                try {
                    if ("application/octet-stream".equals(mime)) Respaldo.prepararSqlite(app, archivo);
                    else try (java.io.FileOutputStream destino = new java.io.FileOutputStream(archivo)) {
                        if ("text/csv".equals(mime)) Respaldo.escribirCsv(destino,
                            lista == null ? Registro.lista(app) : Registro.movimientosColeccion(app, lista));
                        else ResumenPdf.escribir(app, mes, moneda, destino);
                    }
                } catch (IOException | RuntimeException error) {
                    archivo.delete();
                    throw error;
                }
                Uri uri = RespaldoFileProvider.uri(app, archivo);
                Intent enviar = new Intent(Intent.ACTION_SEND).setType(mime)
                    .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                enviar.setClipData(android.content.ClipData.newRawUri(nombre, uri));
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        startActivity(Intent.createChooser(enviar, "Google Drive o compartir"));
                    }
                });
            } catch (IOException | RuntimeException error) {
                avisoExportacion("No se pudo preparar el archivo para compartir");
            }
        }, "MiDinero-compartir-exportacion").start();
    }

    private void avisoExportacion(String texto) {
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed()) Toast.makeText(this, texto, Toast.LENGTH_LONG).show();
        });
    }

    private void opcionesRespaldoSemanal() {
        android.content.SharedPreferences datos = RespaldoSemanal.datos(this);
        boolean configurada = datos.contains("carpeta");
        long ultima = datos.getLong("ultimo", 0);
        String estado = !configurada ? "Elige una carpeta del teléfono para guardar una copia cada semana."
            : ultima == 0 ? "La primera copia aún está pendiente."
            : "Última copia: " + Registro.fechaCivil(ultima);
        if (configurada && datos.getBoolean("error", false)) {
            long intento = datos.getLong("ultimo_intento", 0);
            estado += "\nFalló el último intento"
                + (intento == 0 ? "." : " (" + Registro.fechaCivil(intento) + ").")
                + " Revisa la carpeta o vuelve a intentarlo.";
        }
        AlertDialog.Builder dialogo = new DialogoPrivado().setTitle("Copia semanal automática")
            .setMessage(estado).setNegativeButton("Cerrar", null);
        if (configurada) {
            dialogo.setPositiveButton("Hacer copia ahora", (d, w) -> programarCopiaAhora());
            dialogo.setNeutralButton("Configurar", (d, w) -> new DialogoPrivado()
                .setTitle("Carpeta de copias")
                .setItems(new String[]{"Cambiar carpeta", "Desactivar copias semanales"}, (x, indice) -> {
                    if (indice == 0) elegirCarpetaRespaldos();
                    else {
                        RespaldoSemanal.desactivar(this);
                        if (paginaActual == Pagina.AJUSTES) ajustes();
                    }
                }).show());
        } else {
            dialogo.setPositiveButton("Elegir carpeta", (d, w) -> elegirCarpetaRespaldos());
        }
        dialogo.show();
    }

    private void elegirCarpetaRespaldos() {
        Intent selector = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
            .putExtra(Intent.EXTRA_LOCAL_ONLY, true)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(selector, REQ_CARPETA_RESPALDO);
    }

    private void programarCopiaAhora() {
        if (RespaldoSemanal.programar(this, true)) {
            avisoModal("Copia solicitada", "Android guardará la copia en la carpeta elegida. Puedes consultar el estado en Copia semanal automática.");
        } else {
            avisoModal("No se pudo programar", "Vuelve a intentarlo desde Copia semanal automática.");
        }
    }

    private void gestionarCatalogos() {
        String[] opciones = {"Gestionar cuentas y bolsillos", "4×1000 y UVT", "Añadir categoría", "Renombrar categoría"};
        new DialogoPrivado().setTitle("Cuentas y categorías").setItems(opciones, (d, i) -> {
            if (i == 0) mostrarCuentas();
            else if (i == 1) configurarGmf();
            else if (i == 2) dialogoNuevaCategoria();
            else dialogoRenombrarCategoria();
        }).setNegativeButton("Cerrar", null).show();
    }

    private void dialogoNuevaCuenta() {
        dialogoNuevaCuenta("", null);
    }

    private void dialogoNuevaCuenta(String sugerida, String bancoInicial) {
        formularioCuenta(sugerida, bancoInicial, null);
    }

    private void formularioCuenta(String sugerida, String bancoInicial, CuentasLocales.Saldo anterior) {
        LinearLayout caja = campos();
        ArrayList<EntidadFinanciera> entidades = CatalogoLocal.entidadesFinancieras(this);
        entidades.add(CatalogoLocal.personalizada());
        EntidadFinanciera actual = anterior == null
            ? (sugerida.isEmpty() ? null : CatalogoLocal.identificarEntidad(this, sugerida))
            : CatalogoLocal.entidadCuenta(this, anterior.id);
        if (bancoInicial != null) {
            if (bancoInicial.isEmpty()) actual = CatalogoLocal.personalizada();
            for (EntidadFinanciera e : entidades) if (bancoInicial.equals(e.id)) actual = e;
        }
        if (actual != null && actual.id != null) {
            String id = actual.id;
            if (entidades.stream().noneMatch(e -> id.equals(e.id))) actual = CatalogoLocal.personalizada();
        }
        if (actual == null) actual = sugerida.isEmpty() ? entidades.get(0) : CatalogoLocal.personalizada();
        EntidadFinanciera elegidaInicial = actual;
        ArrayList<EntidadFinanciera.Grupo> grupos = new ArrayList<>();
        for (EntidadFinanciera.Grupo grupo : EntidadFinanciera.Grupo.values())
            if (entidades.stream().anyMatch(e -> e.grupo() == grupo)) grupos.add(grupo);
        Spinner grupo = selector(caja, "Grupo de entidades", grupos, grupos.indexOf(actual.grupo()));
        Spinner entidad = selector(caja, "Entidad en Colombia", new ArrayList<EntidadFinanciera>(), 0);
        LinearLayout especial = campos();
        especial.setPadding(0, 0, 0, 0);
        caja.addView(especial);
        EditText otraEntidad = campo(especial, "Nombre de la entidad", sugerida, false);
        EditText otroTipo = campo(especial, "Tipo de cuenta o producto", "", false);
        SelectorTitular selectorTitular = new SelectorTitular(caja,
            anterior == null ? null : PoliticaCuentas.titular(this, anterior.id));
        String alias = anterior == null ? ""
            : CatalogoLocal.aliasCuenta(this, anterior.id);
        EditText nombre = campo(caja, "Nombre de la cuenta", alias, false);
        EditText moneda = campo(caja, "Moneda, ej. COP", anterior == null ? CatalogoLocal.COP : anterior.moneda, false);
        LinearLayout productos = campos();
        productos.setPadding(0, 0, 0, 0);
        caja.addView(productos);
        Spinner producto = selector(productos, "Tipo de producto", new ArrayList<String>(), 0);
        LinearLayout productoOtro = campos();
        productoOtro.setPadding(0, 0, 0, 0);
        caja.addView(productoOtro);
        Spinner tipoOtro = selector(productoOtro, "Producto del catálogo", new ArrayList<Registro.Opcion>(), 0);
        EditText cupo = campo(caja, "Cupo total de crédito (opcional)",
            anterior == null || anterior.limite == null || !anterior.credito ? "" : valorEditable(anterior.limite), true);
        CheckBox exenta = new CheckBox(this);
        exenta.setText("Marcar como cuenta exenta de este titular (350 UVT)");
        caja.addView(exenta);
        TextView explicacion = texto(caja, "", 14, cristal.gris, false);
        boolean mayor = PoliticaCuentas.esMayorDeEdad(this);
        ArrayList<NaturalezaCuenta> naturalezas = new ArrayList<>();
        EntidadFinanciera.Grupo[] grupoCargado = {null};

        Runnable explicar = () -> {
            EntidadFinanciera e = (EntidadFinanciera) entidad.getSelectedItem();
            if (e == null) return;
            int posicion = producto.getSelectedItemPosition();
            boolean credito = CatalogoLocal.PRODUCTO_CREDITO.equals(producto.getSelectedItem())
                || (tipoOtro.getSelectedItem() instanceof Registro.Opcion && productoOtro.getVisibility() == View.VISIBLE
                    && CatalogoLocal.PRODUCTO_CREDITO.equals(((Registro.Opcion) tipoOtro.getSelectedItem()).nombre));
            NaturalezaCuenta naturaleza = posicion >= 0 && posicion < naturalezas.size() ? naturalezas.get(posicion) : null;
            boolean marca = !credito && CatalogoLocal.COP.equalsIgnoreCase(moneda.getText().toString().trim())
                && PoliticaCuentas.admiteMarca350(naturaleza);
            cupo.setVisibility(credito ? View.VISIBLE : View.GONE);
            exenta.setVisibility(marca ? View.VISIBLE : View.GONE);
            if (!marca) exenta.setChecked(false);
            if (credito) explicacion.setText("Compras sin GMF. El cupo usado se estima con los movimientos registrados.");
            else if (e.perfil == EntidadFinanciera.Perfil.EFECTIVO) explicacion.setText("Efectivo o caja menor · sin GMF.");
            else if (naturaleza == NaturalezaCuenta.DEPOSITO_BAJO_MONTO)
                explicacion.setText("Estimación de exención de 65 UVT al mes y aviso del tope operativo de 210,50 UVT.");
            else if (marca) explicacion.setText(exenta.isChecked()
                ? "Usa la exención estimada de 350 UVT. Reemplaza la marca anterior de este titular."
                : "GMF estimado desde el primer peso retirado. Marca la casilla si corresponde a tu cuenta exenta.");
            else explicacion.setText("");
        };
        Runnable actualizarProducto = () -> {
            EntidadFinanciera e = (EntidadFinanciera) entidad.getSelectedItem();
            if (e == null) return;
            boolean personalizada = e.id == null;
            boolean enCop = CatalogoLocal.COP.equalsIgnoreCase(moneda.getText().toString().trim());
            boolean efectivo = e.perfil == EntidadFinanciera.Perfil.EFECTIVO;
            boolean guiado = enCop && !efectivo;
            naturalezas.clear();
            ArrayList<String> nombres = new ArrayList<>();
            if (guiado) {
                naturalezas.addAll(e.permitidas(mayor));
                for (NaturalezaCuenta n : naturalezas) nombres.add(n.toString());
                if (e.ofreceCredito(mayor)) nombres.add(CatalogoLocal.PRODUCTO_CREDITO);
            }
            opcionesSelector(producto, nombres);
            if (anterior != null && java.util.Objects.equals(e.id, elegidaInicial.id) && guiado) {
                NaturalezaCuenta vigente = PoliticaCuentas.naturaleza(this, anterior.id, LocalDate.now(Registro.BOGOTA));
                int preseleccion = anterior.credito ? nombres.indexOf(CatalogoLocal.PRODUCTO_CREDITO)
                    : naturalezas.indexOf(vigente);
                if (preseleccion >= 0) producto.setSelection(preseleccion);
            }
            productos.setVisibility(guiado ? View.VISIBLE : View.GONE);
            especial.setVisibility(personalizada ? View.VISIBLE : View.GONE);
            otroTipo.setVisibility(personalizada ? View.VISIBLE : View.GONE);
            productoOtro.setVisibility(!personalizada && !efectivo && (!guiado
                || e.perfil == EntidadFinanciera.Perfil.PERSONALIZADA) ? View.VISIBLE : View.GONE);
            if (!personalizada) opcionesSelector(tipoOtro, CatalogoLocal.tipos(this, e.id));
            explicar.run();
        };
        java.util.function.Consumer<EntidadFinanciera> seleccionarEntidad = preferida -> {
            EntidadFinanciera.Grupo seleccionado = (EntidadFinanciera.Grupo) grupo.getSelectedItem();
            if (preferida != null) seleccionado = preferida.grupo();
            if (seleccionado == null) return;
            grupoCargado[0] = seleccionado;
            ArrayList<EntidadFinanciera> lista = new ArrayList<>();
            int indice = 0;
            for (EntidadFinanciera candidata : entidades) if (candidata.grupo() == seleccionado) {
                if (preferida != null && java.util.Objects.equals(preferida.id, candidata.id)) indice = lista.size();
                lista.add(candidata);
            }
            opcionesSelector(entidad, lista);
            entidad.setSelection(indice);
            actualizarProducto.run();
        };
        alSeleccionar(grupo, () -> {
            if (grupo.getSelectedItem() != grupoCargado[0]) seleccionarEntidad.accept(null);
        });
        alSeleccionar(entidad, actualizarProducto);
        alSeleccionar(producto, explicar);
        alSeleccionar(tipoOtro, explicar);
        exenta.setOnCheckedChangeListener((vista, marcada) -> explicar.run());
        boolean[] eraCop = {CatalogoLocal.COP.equalsIgnoreCase(moneda.getText().toString().trim())};
        moneda.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int i, int n, int d) {}
            @Override public void onTextChanged(CharSequence s, int i, int a, int n) {
                boolean esCop = CatalogoLocal.COP.equalsIgnoreCase(s.toString().trim());
                if (eraCop[0] != esCop) {
                    eraCop[0] = esCop;
                    actualizarProducto.run();
                }
            }
            @Override public void afterTextChanged(android.text.Editable e) {}
        });
        seleccionarEntidad.accept(actual);
        AlertDialog dialogo = new DialogoPrivado().setTitle(anterior == null ? "Nueva cuenta" : "Editar entidad y producto")
            .setView(envolver(caja)).setNegativeButton("Cancelar", null).setPositiveButton("Guardar", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            EntidadFinanciera e = (EntidadFinanciera) entidad.getSelectedItem();
            if (e == null) return;
            if (e.id == null) {
                EntidadFinanciera conocida = CatalogoLocal.identificarEntidad(this, otraEntidad.getText().toString());
                if (conocida != null) {
                    for (EntidadFinanciera existente : entidades) {
                        if (conocida.id.equals(existente.id)) {
                            grupo.setSelection(grupos.indexOf(existente.grupo()));
                            seleccionarEntidad.accept(existente);
                            Toast.makeText(this, "Identifiqué " + conocida.nombre + ". Confirma el producto.",
                                Toast.LENGTH_LONG).show();
                            return;
                        }
                    }
                    otraEntidad.setError(conocida.nombre + " no está disponible para cuentas nuevas.");
                    return;
                }
            }
            int indice = producto.getSelectedItemPosition();
            NaturalezaCuenta naturaleza = productos.getVisibility() == View.VISIBLE && indice >= 0 && indice < naturalezas.size()
                ? naturalezas.get(indice) : null;
            boolean credito = productos.getVisibility() == View.VISIBLE
                && CatalogoLocal.PRODUCTO_CREDITO.equals(producto.getSelectedItem());
            Registro.Opcion otro = productoOtro.getVisibility() == View.VISIBLE ? (Registro.Opcion) tipoOtro.getSelectedItem() : null;
            String tipoEscrito = e.id == null ? otroTipo.getText().toString() : "";
            String valor = cupo.getText().toString().trim();
            Long limite = cupo.getVisibility() == View.VISIBLE ? leerMonto(valor, false) : null;
            if (cupo.getVisibility() == View.VISIBLE && limite == null && !valor.isEmpty()) {
                cupo.setError("Escribe un cupo positivo o deja el campo vacío");
                return;
            }
            try {
                CatalogoLocal.guardarCuenta(this, anterior == null ? null : anterior.id,
                    otro == null ? null : otro.id, otraEntidad.getText().toString(), tipoEscrito,
                    nombre.getText().toString(), moneda.getText().toString(), naturaleza, e.id, credito,
                    limite, exenta.getVisibility() == View.VISIBLE && exenta.isChecked(),
                    selectorTitular.externa(), selectorTitular.nombre());
                dialogo.dismiss();
                if (anterior == null) mostrarCuentas();
                else detalleCuenta(anterior.id);
            } catch (IllegalArgumentException | android.database.sqlite.SQLiteException error) {
                avisoModal("Revisa los datos", error instanceof IllegalArgumentException
                    ? error.getMessage() : "No se pudo guardar esa cuenta.");
            }
        });
    }

    private void alSeleccionar(Spinner selector, Runnable accion) {
        selector.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onNothingSelected(android.widget.AdapterView<?> padre) {}
            @Override public void onItemSelected(android.widget.AdapterView<?> padre, View vista, int posicion, long id) {
                accion.run();
            }
        });
    }

    private void configurarGmf() {
        LinearLayout ficha = campos();
        LocalDate hoy = LocalDate.now(Registro.BOGOTA);
        PoliticaCuentas.Uvt uvt = PoliticaCuentas.uvt(this, hoy);
        texto(ficha, "UVT " + hoy.getYear() + " · " + tributoVisible(uvt.pesos * 100), 17, cristal.tinta, true);
        texto(ficha, uvt.fuente, 14, cristal.gris, false);
        Button configurarValor = accion("Configurar valor de la UVT", false, () -> {});
        ficha.addView(configurarValor);
        texto(ficha, "Depósito de bajo monto", 16, cristal.tinta, true);
        texto(ficha, "Tope operativo de 210,50 UVT · " + tributoVisible(NaturalezaCuenta.topeOperativoCent(uvt.pesos)),
            14, cristal.gris, false);
        texto(ficha, "Exención estimada de 65 UVT por titular · "
            + tributoVisible(NaturalezaCuenta.DEPOSITO_BAJO_MONTO.topeGmfCent(uvt.pesos)), 14, cristal.gris, false);
        texto(ficha, "Cuenta propia exenta · 350 UVT", 16, cristal.tinta, true);
        Button elegir = accion("Elegir cuenta propia exenta", true, () -> {});
        ficha.addView(elegir);
        java.util.Set<String> marcadas = PoliticaCuentas.marcasOrdinarias(this, hoy);
        if (marcadas.size() > 1) {
            texto(ficha, "Hay varias marcas de la versión anterior. Elige la cuenta que quieres usar para la estimación.",
                14, cristal.ambar, true);
        } else if (marcadas.size() == 1) {
            CuentasLocales.Saldo cuenta = CuentasLocales.buscarSaldo(saldosHoy(), marcadas.iterator().next());
            if (cuenta != null) texto(ficha, cuenta.nombre, 14, cristal.gris, true);
            long tope = NaturalezaCuenta.DEPOSITO_ORDINARIO.topeGmfCent(uvt.pesos);
            long usado = Registro.acumuladoGmfLocal(this, hoy);
            texto(ficha, saldoVisible(usado, CatalogoLocal.COP) + " de " + saldoVisible(tope, CatalogoLocal.COP),
                14, cristal.gris, false);
            if (!privacidad().getBoolean("ocultar_montos", false)) {
                int porcentaje = (int) Math.min(100, usado * 100d / tope);
                barraPresupuesto(ficha, porcentaje, usado > tope ? cristal.rojo : porcentaje >= NaturalezaCuenta.PORCENTAJE_ALERTA_GMF_350 ? cristal.ambar : cristal.verde);
            }
        }
        texto(ficha, "La exención de 65 UVT aplica a personas naturales que cumplan las condiciones. "
            + "Consulta con tu entidad cuál depósito califica si tienes más de uno.", 13, cristal.gris, false);
        texto(ficha, "Las cuentas de terceros se marcan desde el detalle de cada cuenta.", 13, cristal.gris, false);
        texto(ficha, "El selector de 350 UVT configura la estimación local. "
            + "Confirma con tu entidad cómo aplica el beneficio.", 13, cristal.gris, false);
        AlertDialog dialogo = new DialogoPrivado().setTitle("4×1000 y UVT").setView(envolver(ficha))
            .setNegativeButton("Cerrar", null).show();
        configurarValor.setOnClickListener(v -> {
            dialogo.dismiss();
            ingresarUvt(hoy);
        });
        elegir.setOnClickListener(v -> {
            dialogo.dismiss();
            elegirCuentasGmf();
        });
    }

    private String tributoVisible(long centavos) {
        return saldoVisible(centavos, CatalogoLocal.COP) + " COP";
    }

    private void elegirCuentasGmf() {
        LocalDate hoy = LocalDate.now(Registro.BOGOTA);
        ArrayList<Registro.Opcion> cuentas = Registro.cuentas(this);
        cuentas.removeIf(c -> PoliticaCuentas.titular(this, c.id).externa()
            || !PoliticaCuentas.admiteMarca350(PoliticaCuentas.naturaleza(this, c.id, hoy)));
        cuentas.add(0, new Registro.Opcion(null, "Ninguna cuenta marcada"));
        java.util.Set<String> actuales = PoliticaCuentas.marcasOrdinarias(this, hoy);
        int inicial = actuales.isEmpty() ? 0 : -1;
        if (actuales.size() == 1) {
            String marcada = actuales.iterator().next();
            for (int i = 1; i < cuentas.size(); i++) if (marcada.equals(cuentas.get(i).id)) inicial = i;
        }
        int[] seleccion = {inicial};
        String[] nombres = cuentas.stream().map(c -> c.nombre).toArray(String[]::new);
        AlertDialog dialogo = new DialogoPrivado().setTitle("Cuenta exenta de 350 UVT")
            .setSingleChoiceItems(nombres, inicial, (d, i) -> seleccion[0] = i)
            .setNegativeButton("Cancelar", null).setPositiveButton("Guardar", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (seleccion[0] < 0) {
                Toast.makeText(this, "Elige una cuenta o selecciona Ninguna.", Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                PoliticaCuentas.cambiarMarca(this, cuentas.get(seleccion[0]).id);
                dialogo.dismiss();
                configurarGmf();
            } catch (IllegalArgumentException error) {
                avisoModal("Revisa la cuenta", error.getMessage());
            }
        });
    }

    private void ingresarUvt(LocalDate fecha) {
        int anio = fecha.getYear();
        LinearLayout ficha = campos();
        EditText valorUvt = campo(ficha, "Valor en pesos enteros",
            String.valueOf(PoliticaCuentas.uvt(this, fecha).pesos), true);
        valorUvt.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        texto(ficha, "Este valor se usa para las estimaciones nuevas del año. Las estimaciones guardadas conservan su UVT.",
            14, cristal.gris, false);
        AlertDialog dialogo = new DialogoPrivado().setTitle("Valor UVT de " + anio).setView(envolver(ficha))
            .setNegativeButton("Cancelar", null)
            .setNeutralButton("Usar valor de referencia", (d, w) -> {
                PoliticaCuentas.guardarUvt(this, anio, null);
                configurarGmf();
            }).setPositiveButton("Guardar", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String cantidad = valorUvt.getText().toString().trim();
            if (!cantidad.matches("[0-9]{1,7}")) {
                valorUvt.setError("Escribe el valor en pesos enteros, sin separadores.");
                return;
            }
            try {
                PoliticaCuentas.guardarUvt(this, anio, Long.valueOf(cantidad));
                dialogo.dismiss();
                configurarGmf();
            } catch (IllegalArgumentException error) {
                valorUvt.setError(error.getMessage());
            }
        });
    }

    private void dialogoNuevaCategoria() {
        EditText entrada = new EditText(this);
        entrada.setHint("Ej. Educación, Mascotas, Ocio");
        dialogo("Nueva categoría", entrada)
            .setPositiveButton("Guardar", (d, w) -> {
                String nombre = entrada.getText().toString().trim();
                if (!nombre.isEmpty()) {
                    Registro.crearCategoria(this, nombre);
                    Toast.makeText(this, "Categoría guardada", Toast.LENGTH_SHORT).show();
                }
            }).show();
    }

    private void dialogoRenombrarCategoria() {
        ArrayList<Registro.Opcion> categorias = Registro.categorias(this);
        if (categorias.isEmpty()) return;
        LinearLayout caja = campos();
        Spinner selectorCat = selectorCategoria(caja, "Categoría a editar", categorias, 0);
        EditText nuevoNombre = campo(caja, "Nuevo nombre", categorias.get(0).nombre, false);
        new DialogoPrivado().setTitle("Renombrar categoría")
            .setView(caja)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Actualizar", (d, w) -> {
                Registro.Opcion elegida = categorias.get(selectorCat.getSelectedItemPosition());
                String nombre = nuevoNombre.getText().toString().trim();
                if (!nombre.isEmpty()) {
                    Registro.renombrarCategoria(this, elegida.id, nombre);
                    Toast.makeText(this, "Categoría actualizada", Toast.LENGTH_SHORT).show();
                }
            }).show();
    }

    private void detalles() {
        LinearLayout ficha = campos();
        LinearLayout informacion = tarjetaPagina(ficha, 18);
        ImageView logo = new ImageView(this);
        if (cristal.moderna) logo.setImageDrawable(new IconoPortada(IconoPortada.Tipo.FONDOS, cristal.verde));
        else logo.setImageResource(R.mipmap.ic_launcher);
        logo.setBackground(fondo(cristal.moderna ? cristal.menta : (cristal.oscuro ? 0xff193d38 : 0xffd9ede6), 16));
        logo.setClipToOutline(true);
        logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        informacion.addView(logo, new LinearLayout.LayoutParams(dp(64), dp(64)));
        texto(informacion, getString(R.string.nombre_app), 24, cristal.tinta, true);
        texto(informacion, "Creada por Cristian David Burbano Sevillano", 16, cristal.tinta, true);
        try {
            android.content.pm.PackageInfo instalada = getPackageManager().getPackageInfo(getPackageName(), 0);
            texto(informacion, (esReview() ? "Mi Dinero " + instalada.versionName + " Review · Versión de prueba · Compilación "
                    : "Versión " + instalada.versionName + " · Compilación ") + instalada.getLongVersionCode(),
                14, cristal.gris, false);
            texto(informacion, getPackageName(), 13, cristal.gris, false);
        } catch (PackageManager.NameNotFoundException error) {
            android.util.Log.w("MisMovimientos", "No se pudo leer la versión", error);
        }
        texto(informacion, esReview()
            ? "Funciona con o sin internet. Tus datos se guardan en este teléfono. Tú eliges si quieres exportarlos o compartirlos."
            : "Registro personal de ingresos y gastos. Los movimientos se guardan localmente en tu teléfono.",
            15, cristal.gris, false);
        if (esReview()) {
            LinearLayout historial = tarjetaPagina(ficha, 18);
            texto(historial, "Historial de actualizaciones", 18, cristal.tinta, true);
            texto(historial, HistorialPublicacionesReview.AVISO, 14, cristal.gris, false);
            for (HistorialPublicacionesReview.Entrada entrada : HistorialPublicacionesReview.PUBLICADAS) {
                texto(historial, entrada.version + " · Compilación " + entrada.codigo, 16, cristal.tinta, true);
                texto(historial, "Publicación confirmada: " + entrada.fecha, 13, cristal.gris, false);
                texto(historial, entrada.novedades, 14, cristal.tinta, false);
            }
        }
        mostrarPagina(Pagina.APP, "", "Detalles de la app", ficha);
    }

    private void explicarLecturaAvisos() {
        new DialogoPrivado().setTitle("¿Permites detectar avisos bancarios?")
            .setMessage(PrivacidadReview.AVISOS)
            .setNegativeButton("Ahora no", null)
            .setPositiveButton("Permitir detección", (d, w) -> {
                ConsentimientoAvisos.guardar(this, true);
                if (!ConsentimientoAvisos.permitidoPorAndroid(this)) abrirPermisoAvisos();
                else if (paginaActual == Pagina.AJUSTES) ajustes();
            }).show();
    }

    private void ajustarLecturaAvisos() {
        if (!ConsentimientoAvisos.concedido(this)) {
            explicarLecturaAvisos();
            return;
        }
        new DialogoPrivado().setTitle("Detección de avisos bancarios")
            .setMessage(ConsentimientoAvisos.puedeLeer(this)
                ? "Activada para tus entidades registradas."
                : "Falta conceder a Mi Dinero el acceso a las notificaciones en Android.")
            .setNegativeButton("Cerrar", null)
            .setNeutralButton("Desactivar", (d, w) -> {
                ConsentimientoAvisos.guardar(this, false);
                if (paginaActual == Pagina.AJUSTES) ajustes();
            })
            .setPositiveButton("Permiso en Android", (d, w) -> abrirPermisoAvisos()).show();
    }

    private boolean abrirPermisoAvisos() {
        try {
            startActivityForResult(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS), REQ_LECTURA_AVISOS);
            return true;
        } catch (android.content.ActivityNotFoundException noDisponible) {
            avisoModal("Ajustes de Android", "Busca «Acceso a notificaciones» en los ajustes de tu teléfono.");
            return false;
        }
    }

    private void notificaciones() {
        if (esReview()) {
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            } else {
                startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
            }
            return;
        }
        NotificationManager gestor = getSystemService(NotificationManager.class);
        boolean acceso = gestor.isNotificationListenerAccessGranted(
            new android.content.ComponentName(this, Avisos.class));
        boolean pedir = Build.VERSION.SDK_INT >= 33
            && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED;
        String[] opciones = {acceso ? "Administrar detección de avisos" : "Activar detección de avisos",
            pedir ? "Activar recordatorios" : "Administrar recordatorios"};
        new DialogoPrivado().setTitle("Notificaciones")
            .setItems(opciones, (dialogo, indice) -> {
                if (indice == 0) startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                else if (pedir) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
                else startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
            }).setNegativeButton("Cerrar", null).show();
    }

    private static final String[] TIPOS_REGISTRO = {"gasto", "ingreso", "transferencia"};
    private static final String[] NOMBRES_REGISTRO = {"Gasto", "Ingreso", "Transferencia"};
    private static final int CONSIGNAR_EFECTIVO = 3;
    private static final int RETIRAR_EFECTIVO = 4;
    private static final String[] MEDIOS_MANUALES =
        {"Sin medio", "Bre-B · llave", "QR", "Redeban", "Transfiya", "PSE", "Datáfono", "Cajero / corresponsal", "Efectivo"};

    private static final class Borrador {
        String idExistente;
        JSONObject estadoInicial;
        String cuentaFija;
        String referencia = "";
        String medio = "";
        boolean pendiente;
        LocalDate fecha = LocalDate.now(Registro.BOGOTA);
        long monto;
        int tipo;
        String origenId;
        String destinoId;
        String categoriaIdInicial = "";
        String motivo = "";
        String acumulado = "";
        String comision = "";
        boolean demo;
        boolean seguir;
        boolean recuperarRapido;

        boolean consignacion() {
            return tipo == CONSIGNAR_EFECTIVO;
        }

        boolean retiro() {
            return tipo == RETIRAR_EFECTIVO;
        }

        boolean puente() {
            return consignacion() || retiro();
        }

        String tipoGuardado() {
            return puente() ? "transferencia" : TIPOS_REGISTRO[tipo];
        }
    }

    private static int indiceOpcion(ArrayList<Registro.Opcion> opciones, String idBuscado) {
        if (idBuscado == null || idBuscado.isEmpty()) return 0;
        for (int i = 0; i < opciones.size(); i++) {
            if (idBuscado.equals(opciones.get(i).id)) return i;
        }
        return 0;
    }

    private Borrador borradorDesde(JSONObject item) {
        Borrador b = new Borrador();
        b.idExistente = item.optString("id");
        b.estadoInicial = item;
        b.fecha = LocalDate.parse(item.optString("fechaCivil"));
        b.monto = new BigDecimal(item.optString("monto")).movePointRight(2).longValueExact();
        int idxTipo = Arrays.asList(TIPOS_REGISTRO).indexOf(item.optString("tipo"));
        b.tipo = item.optBoolean("consignacion") ? CONSIGNAR_EFECTIVO
            : item.optBoolean("retiro") ? RETIRAR_EFECTIVO : Math.max(0, idxTipo);
        b.referencia = item.optString("referencia");
        b.medio = item.optString("medio");
        b.origenId = item.optString("cuentaOrigenId");
        b.destinoId = item.optString("cuentaDestinoId");
        b.categoriaIdInicial = item.optString("categoriaId");
        b.motivo = item.optString("motivo");
        if (!item.isNull("comisionCent") && item.optLong("comisionCent") > 0) {
            b.comision = BigDecimal.valueOf(item.optLong("comisionCent"), 2)
                .stripTrailingZeros().toPlainString();
        }
        return b;
    }

    private void nuevo() {
        if (!CanalApp.esPruebas(this)) {
            registroRapido(new Borrador(), "");
            return;
        }
        BorradorRapidoPrivado archivo = new BorradorRapidoPrivado(this);
        AccesoRegistroReview.BorradorLocal recuperable = archivo.leer();
        if (recuperable == null) {
            registroRapido(new Borrador(), "");
            return;
        }
        new DialogoPrivado().setTitle("Registro rápido sin guardar")
            .setMessage("Hay un borrador temporal en este teléfono. No es un movimiento guardado.")
            .setNegativeButton("Cancelar", null)
            .setNeutralButton("Descartar", (d,w) -> {
                archivo.descartar();
                registroRapido(new Borrador(), "");
            }).setPositiveButton("Recuperar", (d,w) -> {
                Borrador b = new Borrador();
                b.fecha = recuperable.fecha;
                b.tipo = recuperable.tipo;
                b.recuperarRapido = true;
                registroRapido(b, recuperable.monto);
            }).show();
    }

    private void conservarEditorRapido() {
        Borrador b = registroEnPantalla;
        if (paginaActual != Pagina.REGISTRO || b == null || montoEnPantalla == null
                || !b.recuperarRapido || !permiteRecuperarRapido(b)) return;
        BorradorRapidoPrivado archivo = new BorradorRapidoPrivado(this);
        String monto = montoEnPantalla.getText().toString();
        if (monto.isEmpty()) { archivo.descartar(); return; }
        try {
            archivo.guardar(new AccesoRegistroReview.BorradorLocal(b.fecha, monto, b.tipo,
                System.currentTimeMillis()));
        } catch (IllegalArgumentException e) {
            archivo.descartar();
        }
    }

    private boolean permiteRecuperarRapido(Borrador b) {
        return CanalApp.esPruebas(this) && b.idExistente == null && b.cuentaFija == null && !b.puente();
    }

    private void indicarCampoInvalido(View campo, String mensaje) {
        if (campo instanceof EditText) ((EditText) campo).setError(mensaje);
        campo.setFocusableInTouchMode(true);
        campo.requestFocus();
        campo.requestRectangleOnScreen(new android.graphics.Rect(0, 0, campo.getWidth(), campo.getHeight()), false);
        campo.announceForAccessibility(mensaje);
        if (!(campo instanceof EditText)) Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show();
    }

    private void espaciadoFormulario(AlertDialog dialogo) {
        if (!CanalApp.esPruebas(this)) return;
        for (int posicion : new int[]{AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE,
                AlertDialog.BUTTON_NEUTRAL}) {
            Button boton = dialogo.getButton(posicion);
            if (boton == null || boton.getVisibility() != View.VISIBLE) continue;
            boton.setMinWidth(dp(48));
            boton.setMinHeight(dp(48));
        }
    }

    private void registroRapido(Borrador borrador, String valor) {
        LinearLayout ficha = campos();
        LinearLayout tarjeta = tarjetaPagina(ficha, 16);
        texto(tarjeta, borrador.puente() ? (borrador.retiro() ? "Monto que retiraste" : "Monto que llegó a tu cuenta") : "Monto", 15, cristal.gris, true);
        LinearLayout linea = fila(tarjeta);
        EditText monto = campo(columna(linea), "0", valor, false);
        monto.setContentDescription("Monto del movimiento");
        monto.setTextSize(36);
        monto.setTextColor(cristal.tinta);
        monto.setHintTextColor(cristal.gris);
        monto.setSingleLine(true);
        monto.setKeyListener(android.text.method.DigitsKeyListener.getInstance("0123456789,+-. "));
        monto.setRawInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        monto.setBackgroundTintList(ColorStateList.valueOf(cristal.separador()));
        LinearLayout operaciones = fila(tarjeta);
        for (String signo : new String[]{"+", "-"}) {
            Button tecla = accion(signo, false, () -> {
                int cursor = Math.max(0, monto.getSelectionStart());
                monto.getText().insert(cursor, signo);
                monto.setSelection(cursor + signo.length());
            });
            tecla.setContentDescription("+".equals(signo) ? "Sumar al monto" : "Restar al monto");
            LinearLayout.LayoutParams toque = new LinearLayout.LayoutParams(0, -2, 1);
            if (CanalApp.esPruebas(this)) {
                tecla.setMinWidth(dp(48));
                toque.setMargins(dp(4), dp(4), dp(4), dp(4));
            }
            operaciones.addView(tecla, toque);
        }

        LinearLayout directo = new LinearLayout(this);
        directo.setOrientation(LinearLayout.VERTICAL);

        if (borrador.puente()) {
            texto(ficha, borrador.retiro() ? "De tu cuenta al efectivo" : "De tu efectivo a tu cuenta", 16, cristal.tinta, true);
            if (borrador.cuentaFija == null) accionPagina(ficha, "Cambiar tipo de movimiento", false, () -> {
                borrador.tipo = 2;
                registroRapido(borrador, monto.getText().toString());
            });
        } else {
            elegirTipoRegistro(ficha, borrador, () -> opcionesRegistroDirecto(directo, borrador, monto));
        }

        ficha.addView(directo, new LinearLayout.LayoutParams(-1, -2));
        controlesFecha(ficha, borrador);
        if (CanalApp.esPruebas(this)) {
            AccesoRegistroReview.EdicionMonto edicion = new AccesoRegistroReview.EdicionMonto();
            Button deshacer = accion("Deshacer último cambio de monto", false, () -> {
                edicion.deshacer(previo -> {
                    monto.setText(previo);
                    monto.setSelection(monto.length());
                    monto.setError(null);
                });
            });
            deshacer.setEnabled(false);
            LinearLayout.LayoutParams espacio = new LinearLayout.LayoutParams(-1, -2);
            espacio.topMargin = dp(8);
            ficha.addView(deshacer, espacio);
            monto.addTextChangedListener(new android.text.TextWatcher() {
                @Override public void beforeTextChanged(CharSequence valor, int a, int c, int n) {
                    edicion.guardarAnterior(valor.toString());
                }
                @Override public void onTextChanged(CharSequence valor, int a, int b, int c) {}
                @Override public void afterTextChanged(android.text.Editable valor) {
                    deshacer.setEnabled(edicion.sePuedeDeshacer());
                }
            });
            if (permiteRecuperarRapido(borrador)) {
                CheckBox recuperar = new CheckBox(this);
                recuperar.setText("Recuperar el monto, tipo y fecha si se interrumpe");
                recuperar.setMinHeight(dp(48));
                recuperar.setChecked(borrador.recuperarRapido);
                ficha.addView(recuperar);
                texto(ficha, "Copia temporal solo en este teléfono. No guarda cuentas ni registra movimientos.", 13, cristal.gris, false);
                recuperar.setOnCheckedChangeListener((boton, elegido) -> {
                    borrador.recuperarRapido = elegido;
                    if (elegido) conservarEditorRapido();
                    else new BorradorRapidoPrivado(this).descartar();
                });
            }
        }
        accionPagina(ficha, borrador.puente() ? "Continuar" : "Registro con detalles", false, () -> {
            Long centavos = MontoRapido.centavos(monto.getText().toString());
            if (centavos == null) {
                indicarCampoInvalido(monto, "Escribe un monto positivo o una suma/resta válida.");
                return;
            }
            borrador.monto = centavos;
            getSystemService(android.view.inputmethod.InputMethodManager.class)
                .hideSoftInputFromWindow(monto.getWindowToken(), 0);
            monto.clearFocus();
            pasoCuentas(borrador);
        });
        if (!borrador.puente()) {
            accionPagina(ficha, "Consignar efectivo", false, () -> {
                borrador.tipo = CONSIGNAR_EFECTIVO;
                borrador.medio = "Efectivo";
                registroRapido(borrador, monto.getText().toString());
            });
        }
        registroEnPantalla = borrador;
        montoEnPantalla = monto;
        mostrarPagina(Pagina.REGISTRO, "", borrador.puente() ? (borrador.retiro() ? "Retirar a efectivo" : "Consignar efectivo") : "Nuevo movimiento", ficha);
    }

    private void elegirTipoRegistro(LinearLayout ficha, Borrador borrador, Runnable alCambiar) {
        texto(ficha, "Tipo de movimiento", 15, cristal.tinta, true);
        boolean vertical = accesosEnColumna();
        RadioGroup tipos = new RadioGroup(this);
        tipos.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        ficha.addView(tipos, new LinearLayout.LayoutParams(-1, -2));
        for (String tipo : NOMBRES_REGISTRO) {
            RadioButton opcion = new RadioButton(this);
            opcion.setId(View.generateViewId());
            opcion.setButtonDrawable(null);
            opcion.setGravity(Gravity.CENTER);
            opcion.setText(tipo);
            opcion.setTextSize(13);
            opcion.setMinHeight(dp(48));
            RadioGroup.LayoutParams espacio = vertical ? new RadioGroup.LayoutParams(-1, -2)
                : new RadioGroup.LayoutParams(0, -2, 1);
            espacio.setMargins(dp(2), dp(2), dp(2), dp(2));
            tipos.addView(opcion, espacio);
            opcion.setOnCheckedChangeListener((boton, elegido) -> {
                boton.setTextColor(elegido ? cristal.sobrePrimario : cristal.tinta);
                boton.setBackground(cristal.boton(14, elegido));
            });
            opcion.setTextColor(cristal.tinta);
            opcion.setBackground(cristal.boton(14, false));
        }
        tipos.setOnCheckedChangeListener((grupo, id) -> {
            View elegido = grupo.findViewById(id);
            if (elegido != null) {
                borrador.tipo = grupo.indexOfChild(elegido);
                alCambiar.run();
            }
        });
        tipos.check(tipos.getChildAt(borrador.tipo).getId());
    }

    private void opcionesRegistroDirecto(LinearLayout ficha, Borrador b, EditText monto) {
        ficha.removeAllViews();
        if (b.tipo > 1) return;
        boolean ingreso = b.tipo == 1;
        ArrayList<Registro.Opcion> cuentas = cuentasConFavoritas();
        cuentas.add(0, new Registro.Opcion(null, "Elige una cuenta"));
        String actual = ingreso ? b.destinoId : b.origenId;
        String sugerida = actual == null ? CuentasLocales.sugerida(this, b.tipoGuardado(), !ingreso) : actual;
        Spinner cuenta = selector(ficha, ingreso ? "¿A qué cuenta entra?" : "¿De qué cuenta sale?",
            cuentas, indiceOpcion(cuentas, sugerida));
        accesosFavoritos(ficha, cuenta, cuentas);
        ArrayList<Registro.Opcion> categorias = categoriasConVacio(b.tipoGuardado(),
            b.idExistente == null ? null : b.categoriaIdInicial, "Elige una categoría");
        Spinner categoria = selectorCategoria(ficha, "Categoría", categorias, indiceOpcion(categorias, b.categoriaIdInicial));
        recordarSeleccion(cuenta, id -> {
            if (ingreso) b.destinoId = id == null ? "" : id;
            else b.origenId = id == null ? "" : id;
        });
        recordarSeleccion(categoria, id -> b.categoriaIdInicial = id == null ? "" : id);
        accionPagina(ficha, "Guardar rápido", true, () -> {
            Long centavos = MontoRapido.centavos(monto.getText().toString());
            Registro.Opcion elegida = (Registro.Opcion) cuenta.getSelectedItem();
            Registro.Opcion grupo = (Registro.Opcion) categoria.getSelectedItem();
            if (centavos == null) {
                indicarCampoInvalido(monto, "Escribe un monto positivo o una suma/resta válida.");
                return;
            }
            if (elegida.id == null || grupo.id == null) {
                if (elegida.id == null) indicarCampoInvalido(cuenta, "Elige una cuenta.");
                else indicarCampoInvalido(categoria, "Elige una categoría.");
                return;
            }
            b.monto = centavos;
            Registro.Opcion externa = new Registro.Opcion(null, "Cuenta externa");
            Registro.Opcion origen = ingreso ? externa : elegida;
            Registro.Opcion destino = ingreso ? elegida : externa;
            Runnable guardar = () -> {
                getSystemService(android.view.inputmethod.InputMethodManager.class)
                    .hideSoftInputFromWindow(monto.getWindowToken(), 0);
                guardarFormulario(b, b.tipoGuardado(), origen, destino, grupo, null, 0, "completo", null);
            };
            Registro.Simulacion gmf = evaluarGmf(b, origen, elegida.moneda)
                ? Registro.simular(this, b.fecha, b.monto, origen.id, null, false, b.idExistente) : null;
            String cupo = avisoCupoMovimiento(b.fecha, b.tipoGuardado(), b.monto, 0, origen.id, destino.id);
            String fiscal = gmf != null && gmf.resultado.cercaDelTope ? avisoTopeGmf(gmf) : "";
            if (cupo.isEmpty() && fiscal.isEmpty()) guardar.run();
            else new DialogoPrivado().setTitle(cupo.isEmpty() ? "Tope mensual del 4×1000" : "Cupo del depósito")
                .setMessage(unirAvisos(cupo, fiscal))
                .setNegativeButton("Volver", null).setPositiveButton("Guardar", (d, w) -> guardar.run()).show();
        });
    }

    private void accesosFavoritos(LinearLayout padre, Spinner selector, ArrayList<Registro.Opcion> cuentas) {
        java.util.Set<String> fijas = CuentasLocales.favoritas(this);
        boolean columna = accesosEnColumna();
        LinearLayout renglon = null;
        int columnaActual = 0;
        for (int i = 0; i < cuentas.size(); i++) {
            Registro.Opcion cuenta = cuentas.get(i);
            if (!fijas.contains(cuenta.id)) continue;
            int posicion = i;
            Button acceso = accion(cuenta.nombre, false, () -> selector.setSelection(posicion));
            if (renglon == null || columna || columnaActual == 2) {
                renglon = fila(padre);
                columnaActual = 0;
            }
            LinearLayout.LayoutParams espacio = new LinearLayout.LayoutParams(0, -2, 1);
            espacio.setMargins(dp(2), dp(2), dp(2), dp(2));
            renglon.addView(acceso, espacio);
            columnaActual++;
        }
    }

    private void recordarSeleccion(Spinner spinner, java.util.function.Consumer<String> cambiar) {
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> padre, View v, int posicion, long id) {
                cambiar.accept(((Registro.Opcion) padre.getItemAtPosition(posicion)).id);
            }

            @Override public void onNothingSelected(android.widget.AdapterView<?> padre) {}
        });
    }

    private ArrayList<Registro.Opcion> cuentasConFavoritas() {
        ArrayList<Registro.Opcion> opciones = Registro.cuentas(this);
        java.util.Set<String> favoritas = CuentasLocales.favoritas(this);
        opciones.replaceAll(c -> favoritas.contains(c.id)
            ? new Registro.Opcion(c.id, "★ " + c.nombre, c.moneda, c.efectivo) : c);
        return opciones;
    }

    private LinearLayout campos() {
        LinearLayout caja = new LinearLayout(this);
        caja.setOrientation(LinearLayout.VERTICAL);
        caja.setPadding(dp(22), dp(8), dp(22), dp(12));
        return caja;
    }

    private ArrayList<Registro.Opcion> categoriasConVacio(String tipo, String historica, String vacio) {
        ArrayList<Registro.Opcion> opciones = Registro.categorias(this, tipo, historica);
        opciones.add(0, new Registro.Opcion(null, vacio));
        return opciones;
    }

    private void actualizarCategorias(Spinner selector, String tipo, String historica) {
        Registro.Opcion actual = (Registro.Opcion) selector.getSelectedItem();
        ArrayList<Registro.Opcion> opciones = categoriasConVacio(tipo, historica, "Sin categoría");
        opcionesSelector(selector, opciones);
        int posicion = indiceOpcion(opciones, actual == null ? null : actual.id);
        selector.setSelection(posicion == 0 ? indiceOpcion(opciones, historica) : posicion);
    }

    private Spinner selectorCategoria(LinearLayout caja, String etiqueta, List<Registro.Opcion> opciones, int seleccion) {
        Spinner spinner = esReview() ? new Spinner(this) {
            @Override public boolean performClick() {
                elegirCategoria(this);
                return true;
            }
        } : new Spinner(this);
        return prepararSelector(caja, etiqueta, opciones, seleccion, spinner);
    }

    private void elegirCategoria(Spinner selector) {
        ArrayList<Registro.Opcion> todas = new ArrayList<>();
        for (int i = 0; i < selector.getCount(); i++) todas.add((Registro.Opcion) selector.getItemAtPosition(i));
        LinearLayout caja = campos();
        EditText buscar = campo(caja, "Busca por nombre o grupo", "", false);
        buscar.setSingleLine(true);

        ListView lista = new ListView(this);
        ArrayAdapter<Registro.Opcion> adaptador = new ArrayAdapter<Registro.Opcion>(this, android.R.layout.simple_list_item_1) {
            @Override public View getView(int posicion, View vista, ViewGroup padre) {
                Registro.Opcion opcion = getItem(posicion);
                TextView fila = (TextView) super.getView(posicion, vista, padre);
                fila.setText(opcion.grupo.isEmpty() ? opcion.nombre : opcion.nombre + " · " + opcion.grupo);
                fila.setTextColor(cristal.tinta);
                fila.setTextSize(15);
                fila.setSingleLine(false);
                return fila;
            }
        };
        lista.setAdapter(adaptador);
        int alto = Math.min(dp(420), getResources().getDisplayMetrics().heightPixels / 2);
        caja.addView(lista, new LinearLayout.LayoutParams(-1, alto));
        TextView vacio = texto(caja, "Sin categorías para esa búsqueda", 14, cristal.gris, false);
        Runnable filtrar = () -> {
            String consulta = Movimiento.normalizarAlias(buscar.getText().toString());
            adaptador.setNotifyOnChange(false);
            adaptador.clear();
            for (Registro.Opcion opcion : todas) {
                if (contienePalabras(Movimiento.normalizarAlias(opcion.nombre + " " + opcion.grupo), consulta)) adaptador.add(opcion);
            }
            adaptador.notifyDataSetChanged();
            vacio.setVisibility(adaptador.isEmpty() ? View.VISIBLE : View.GONE);
        };
        buscar.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence t, int i, int n, int d) {}
            @Override public void onTextChanged(CharSequence t, int i, int a, int n) { filtrar.run(); }
            @Override public void afterTextChanged(android.text.Editable t) {}
        });
        AlertDialog dialogo = new DialogoPrivado().setTitle("Elegir categoría")
            .setView(caja).setNegativeButton("Cerrar", null).show();
        lista.setOnItemClickListener((padre, vista, posicion, id) -> {
            selector.setSelection(todas.indexOf(adaptador.getItem(posicion)));
            dialogo.dismiss();
        });
        dialogo.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        caja.setFocusableInTouchMode(true);
        caja.requestFocus();
        filtrar.run();
    }

    private <T> Spinner selector(LinearLayout caja, String etiqueta, List<T> opciones, int seleccion) {
        return prepararSelector(caja, etiqueta, opciones, seleccion, new Spinner(this));
    }

    private <T> Spinner prepararSelector(LinearLayout caja, String etiqueta, List<T> opciones, int seleccion, Spinner spinner) {
        texto(caja, etiqueta, 14, cristal.tinta, true);
        spinner.setContentDescription(etiqueta);
        opcionesSelector(spinner, opciones);
        spinner.setSelection(seleccion);
        caja.addView(spinner, new LinearLayout.LayoutParams(-1, dp(48)));
        return spinner;
    }

    private EditText campo(LinearLayout caja, String ayuda, String valor, boolean numerico) {
        EditText campo = new EditText(this);
        campo.setHint(ayuda);
        if (numerico) campo.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
            | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        campo.setText(valor);
        campo.setFontFeatureSettings("tnum");
        caja.addView(campo);
        return campo;
    }

    private static Long leerMonto(String texto, boolean permitirCero) {
        String cantidad = texto.trim().replace(',', '.');
        if (!cantidad.matches("[0-9]{1,12}([.][0-9]{1,2})?")) return null;
        long centavos = new BigDecimal(cantidad).movePointRight(2).longValueExact();
        return (permitirCero || centavos > 0) ? centavos : null;
    }

    private void pasoMonto(Borrador borrador) {
        if (CanalApp.esPruebas(this) && TrazabilidadReview.esAutorizacion(this,borrador.idExistente)) {
            avisoModal("Autorización temporal", "No se confirma como gasto. Desde el detalle puedes vincular el cargo definitivo.");
            return;
        }
        LinearLayout caja = campos();
        Spinner tipo = selector(caja, "Tipo de movimiento",
            Arrays.asList("Gasto", "Ingreso", "Transferencia propia", "Consignar efectivo", "Retirar a efectivo"), borrador.tipo);
        EditText monto = campo(caja, "Monto del movimiento", borrador.monto == 0 ? ""
            : BigDecimal.valueOf(borrador.monto, 2).stripTrailingZeros().toPlainString(), true);
        monto.setHint("Monto o suma, ej. 12000 + 3500");
        monto.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        monto.setSingleLine();
        controlesFecha(caja, borrador);
        AlertDialog dialogo = new DialogoPrivado()
            .setTitle((borrador.idExistente == null ? "1 de 3" : "Completar · 1 de 3") + " · Monto y fecha")
            .setView(envolver(caja)).setNegativeButton("Cancelar", null).setPositiveButton("Siguiente", null).show();
        espaciadoFormulario(dialogo);
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Long centavos = MontoRapido.centavos(monto.getText().toString());
            if (centavos == null) {
                indicarCampoInvalido(monto, "Escribe un monto positivo o una suma/resta válida.");
                return;
            }
            borrador.monto = centavos;
            borrador.tipo = tipo.getSelectedItemPosition();
            dialogo.dismiss();
            pasoCuentas(borrador);
        });
    }

    private void seleccionarFecha(LocalDate inicial, String titulo, java.util.function.Consumer<LocalDate> elegir) {
        DatePickerDialog calendario = new DatePickerDialog(this,
            (picker, anio, mes, dia) -> elegir.accept(LocalDate.of(anio, mes + 1, dia)),
            inicial.getYear(), inicial.getMonthValue() - 1, inicial.getDayOfMonth());
        calendario.setTitle(titulo);
        cristal.dialogo(calendario.getWindow());
        if (privacidad().getBoolean("bloquear_capturas", false) && calendario.getWindow() != null)
            calendario.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        calendario.show();
        if (cristal.moderna && calendario.getWindow() != null) AnimacionesIos.expandir(calendario.getWindow().getDecorView());
    }

    private void controlesFecha(LinearLayout caja, Borrador borrador) {
        TextView fecha = texto(caja, "Fecha · " + borrador.fecha, 14, cristal.gris, true);
        java.util.function.Consumer<LocalDate> actualizar = elegida -> {
            borrador.fecha = elegida;
            fecha.setText("Fecha · " + elegida);
        };
        LinearLayout fechasRapidas = fila(caja);
        String[] dias = {"Hoy", "Ayer", "Antier"};
        for (int i = 0; i < dias.length; i++) {
            int resta = i;
            fechasRapidas.addView(accion(dias[i], false, () -> actualizar.accept(hoyAsistente().minusDays(resta))),
                new LinearLayout.LayoutParams(0, -2, 1));
        }
        LinearLayout filaCalendario = accesosEnColumna() ? fila(caja) : fechasRapidas;
        filaCalendario.addView(accion("Calendario", false,
            () -> seleccionarFecha(borrador.fecha, "Fecha del movimiento", actualizar)),
            new LinearLayout.LayoutParams(0, -2, 1.35f));
        if (CanalApp.esPruebas(this)) accionPagina(caja, "Escribir fecha", false,
            () -> escribirFechaMovimiento(borrador.fecha, actualizar));
    }

    private void pasoCuentas(Borrador borrador) {
        LinearLayout caja = campos();
        ArrayList<Registro.Opcion> origenes = cuentasConFavoritas();
        ArrayList<Registro.Opcion> destinos = new ArrayList<>(origenes);
        if (borrador.puente()) {
            origenes.removeIf(cuenta -> cuenta.efectivo != borrador.consignacion());
            destinos.removeIf(cuenta -> cuenta.efectivo != borrador.retiro());
            if (borrador.cuentaFija != null) {
                ArrayList<Registro.Opcion> banco = borrador.retiro() ? origenes : destinos;
                ArrayList<Registro.Opcion> efectivo = borrador.retiro() ? destinos : origenes;
                banco.removeIf(c -> !c.id.equals(borrador.cuentaFija));
                if (!banco.isEmpty()) {
                    String moneda = banco.get(0).moneda;
                    efectivo.removeIf(c -> !moneda.equals(c.moneda));
                }
            }
        } else {
            Registro.Opcion externa = new Registro.Opcion(null, "Por identificar o cuenta externa");
            origenes.add(0, externa);
            destinos.add(0, externa);
        }
        if (borrador.idExistente == null && borrador.tipo <= 1) {
            if (borrador.tipo == 0 && borrador.origenId == null)
                borrador.origenId = CuentasLocales.sugerida(this, "gasto", true);
            if (borrador.tipo == 1 && borrador.destinoId == null)
                borrador.destinoId = CuentasLocales.sugerida(this, "ingreso", false);
        }
        if (borrador.idExistente != null) {
            conservarCuentaArchivada(origenes, borrador.origenId);
            conservarCuentaArchivada(destinos, borrador.destinoId);
        }
        if (borrador.puente()) {
            if (origenes.isEmpty() || destinos.isEmpty()) {
                avisoModal("Falta una cuenta", "Activa una cuenta y una billetera de efectivo en la misma moneda.");
                return;
            }
            if (origenes.size() > 1) origenes.add(0, new Registro.Opcion(null, "Elige el origen"));
            if (destinos.size() > 1) destinos.add(0, new Registro.Opcion(null, "Elige el destino"));
        }
        String preguntaOrigen = borrador.tipo == 0 ? "Cuenta origen" : "¿De dónde vino este dinero?";
        Spinner origen = selector(caja, preguntaOrigen, origenes, indiceOpcion(origenes, borrador.origenId));
        Spinner destino = selector(caja, borrador.consignacion() ? "Cuenta que recibió la recarga" : "Cuenta destino",
            destinos, indiceOpcion(destinos, borrador.destinoId));
        AlertDialog dialogo = new DialogoPrivado().setTitle("2 de 3 · Cuentas")
            .setView(envolver(caja)).setNegativeButton("Atrás", (d, w) -> {
                borrador.origenId = ((Registro.Opcion) origen.getSelectedItem()).id;
                borrador.destinoId = ((Registro.Opcion) destino.getSelectedItem()).id;
                if (paginaActual != Pagina.REGISTRO) pasoMonto(borrador);
            }).setPositiveButton("Siguiente", null).show();
        espaciadoFormulario(dialogo);
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Registro.Opcion de = (Registro.Opcion) origen.getSelectedItem();
            Registro.Opcion a = (Registro.Opcion) destino.getSelectedItem();
            if (borrador.puente() && (de.id == null || a.id == null)) {
                indicarCampoInvalido(de.id == null ? origen : destino, "Elige las dos cuentas.");
                return;
            }
            if (de.id != null && de.id.equals(a.id)) {
                indicarCampoInvalido(destino, "Elige dos cuentas distintas.");
                return;
            }
            try {
                CatalogoLocal.monedaMovimiento(de.id, de.moneda, a.id, a.moneda);
            } catch (IllegalArgumentException error) {
                indicarCampoInvalido(destino, error.getMessage());
                return;
            }
            borrador.origenId = de.id;
            borrador.destinoId = a.id;
            dialogo.dismiss();
            pasoMotivo(borrador, de, a);
        });
    }

    private void conservarCuentaArchivada(ArrayList<Registro.Opcion> opciones, String id) {
        if (id == null || id.isEmpty() || opciones.stream().anyMatch(c -> id.equals(c.id))) return;
        ArrayList<Registro.Opcion> historica = CuentasLocales.cuentaHistorica(this, id);
        opciones.addAll(historica);
    }

    private static boolean consignacion(Borrador borrador, Registro.Opcion origen, Registro.Opcion destino) {
        return "transferencia".equals(borrador.tipoGuardado()) && origen.efectivo
            && destino.id != null && !destino.efectivo;
    }

    private boolean evaluarGmf(Borrador borrador, Registro.Opcion origen, String moneda) {
        return CatalogoLocal.COP.equals(moneda) && borrador.tipo != 1 && !origen.efectivo
            && !("gasto".equals(borrador.tipoGuardado()) && CatalogoLocal.esCredito(this, origen.id));
    }

    private void pasoMotivo(Borrador borrador, Registro.Opcion origen, Registro.Opcion destino) {
        LinearLayout caja = campos();
        ArrayList<Registro.Opcion> categorias = categoriasConVacio(borrador.tipoGuardado(),
            borrador.idExistente == null ? null : borrador.categoriaIdInicial, "Sin categoría");
        Spinner categoria = selectorCategoria(caja, "Categoría", categorias, indiceOpcion(categorias, borrador.categoriaIdInicial));
        boolean recarga = consignacion(borrador, origen, destino);
        EditText motivo = campo(caja, recarga ? "Punto de recarga (opcional), ej. OXXO" : "Motivo del movimiento",
            borrador.motivo, false);

        EditText referencia = campo(caja, "Referencia o aprobación (opcional)", borrador.referencia, false);
        referencia.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(120)});
        ArrayList<String> medios = new ArrayList<>(Arrays.asList(MEDIOS_MANUALES));
        if (!borrador.medio.isEmpty() && !medios.contains(borrador.medio)) medios.add(borrador.medio);
        Spinner medio = selector(caja, "Medio de pago", medios, Math.max(0, medios.indexOf(borrador.medio)));
        CheckBox pendiente = new CheckBox(this);
        pendiente.setText("Todavía no se refleja en la cuenta");
        pendiente.setChecked(borrador.pendiente);
        caja.addView(pendiente);
        boolean esTransferencia = "transferencia".equals(borrador.tipoGuardado());
        String moneda = CatalogoLocal.monedaMovimiento(origen.id, origen.moneda, destino.id, destino.moneda);
        EditText comision = campo(caja, "Comisión en " + moneda + " (opcional)", borrador.comision, true);
        comision.setVisibility(esTransferencia ? View.VISIBLE : View.GONE);

        boolean evaluarGmf = evaluarGmf(borrador, origen, moneda);
        EditText acumulado = campo(caja, "Otro acumulado mensual (COP)", borrador.acumulado, true);
        if (evaluarGmf) texto(caja, "La simulación usa tus registros. Ingresa otro acumulado si tu banco indica un valor distinto.",
            13, cristal.gris, false);
        acumulado.setVisibility(evaluarGmf ? View.VISIBLE : View.GONE);
        CheckBox demo = new CheckBox(this);
        demo.setText("Simular con reglas de demostración");
        demo.setChecked(borrador.demo);
        demo.setVisibility(evaluarGmf ? View.VISIBLE : View.GONE);
        caja.addView(demo);

        CheckBox seguir = new CheckBox(this);
        seguir.setText("Seguir anotando después de guardar");
        seguir.setChecked(borrador.seguir);
        seguir.setVisibility(borrador.idExistente == null ? View.VISIBLE : View.GONE);
        caja.addView(seguir);
        Runnable leerCampos = () -> {
            borrador.motivo = motivo.getText().toString().trim();
            borrador.referencia = referencia.getText().toString().trim();
            borrador.medio = medio.getSelectedItemPosition() == 0 ? "" : (String) medio.getSelectedItem();
            borrador.pendiente = pendiente.isChecked();
            Registro.Opcion elegida = (Registro.Opcion) categoria.getSelectedItem();
            borrador.categoriaIdInicial = elegida.id == null ? "" : elegida.id;
            borrador.comision = comision.getText().toString().trim();
            borrador.acumulado = acumulado.getText().toString().trim();
            borrador.demo = demo.isChecked();
            borrador.seguir = seguir.isChecked();
        };
        ScrollView scroll = new ScrollView(this);
        scroll.addView(caja);
        AlertDialog dialogo = new DialogoPrivado().setTitle("3 de 3 · Motivo y categoría")
            .setView(scroll).setNegativeButton("Atrás", (d, w) -> {
                leerCampos.run();
                pasoCuentas(borrador);
            }).setPositiveButton(evaluarGmf ? "Ver simulación" : "Revisar", null).show();
        espaciadoFormulario(dialogo);
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            leerCampos.run();
            long comisionCent = 0L;
            if (esTransferencia && !borrador.comision.isEmpty()) {
                Long leida = leerMonto(borrador.comision, true);
                if (leida == null) {
                    indicarCampoInvalido(comision, "Escribe la comisión sin separador de miles.");
                    return;
                }
                comisionCent = leida;
            }
            Long previo = evaluarGmf && !borrador.acumulado.isEmpty()
                ? leerMonto(borrador.acumulado, true) : null;
            if (evaluarGmf && !borrador.acumulado.isEmpty() && previo == null) {
                indicarCampoInvalido(acumulado, "Escribe el acumulado sin separador de miles.");
                return;
            }
            revisar(borrador, origen, destino, (Registro.Opcion) categoria.getSelectedItem(),
                previo, comisionCent, moneda, dialogo);
        });
    }

    private void revisar(Borrador borrador, Registro.Opcion origen, Registro.Opcion destino,
                         Registro.Opcion categoria, Long previo, long comisionCent, String moneda, AlertDialog paso) {
        String tipo = borrador.tipoGuardado();
        boolean recarga = consignacion(borrador, origen, destino);
        String mensaje = dinero(BigDecimal.valueOf(borrador.monto, 2), moneda)
            + "\n" + origen.nombre + " → " + destino.nombre;
        if (comisionCent > 0) {
            mensaje += "\nComisión asociada (gasto): " + dinero(BigDecimal.valueOf(comisionCent, 2), moneda);
        }
        if (evaluarGmf(borrador, origen, moneda)) {
            Registro.Simulacion simulacion = Registro.simular(this, borrador.fecha, borrador.monto,
                origen.id, previo, borrador.demo, borrador.idExistente);
            Long impuesto = simulacion.resultado.impuestoCent;
            mensaje += "\n\n4×1000 estimado" + (borrador.demo ? " · DEMO" : "") + "\n";
            mensaje += impuesto == null ? "Por confirmar. Revisa la regla y el acumulado aplicables."
                : (simulacion.resultado.estado == co.registro.movimientos.fiscal.CalculadoraGmf.Estado.EXENTO
                    ? "Exento · " : "Gravado · ") + dinero(BigDecimal.valueOf(impuesto, 2));
            Long tope = simulacion.snapshot.getAsLong("tope_cent");
            if (tope != null) mensaje += "\nTope de la regla: " + dinero(BigDecimal.valueOf(tope, 2));
            if (simulacion.resultado.cercaDelTope) mensaje += "\n" + avisoTopeGmf(simulacion);
            if (borrador.demo) mensaje += "\nLos valores de demostración no se guardan como cálculo fiscal.";
        }
        String cupo = avisoCupoMovimiento(borrador.fecha, tipo, borrador.monto, comisionCent, origen.id, destino.id);
        if (!cupo.isEmpty()) mensaje += "\n\n" + cupo;
        boolean propio = "transferencia".equals(tipo) && origen.id != null && destino.id != null;
        boolean completo = !borrador.pendiente && (propio
            || (categoria.id != null && (borrador.tipo == 1 || origen.id != null)
                && (borrador.tipo == 0 || destino.id != null)));
        String guardar = completo ? (recarga ? "Guardar consignación" : "Guardar confirmado") : "Guardar pendiente";
        AlertDialog confirmar = new DialogoPrivado().setTitle(recarga ? "Revisar consignación" : "Revisar movimiento").setMessage(mensaje)
            .setNegativeButton("Volver", null)
            .setNeutralButton("Guardar borrador", (d, w) -> guardarFormulario(borrador, tipo, origen, destino,
                categoria, previo, comisionCent, "parcial", paso))
            .setPositiveButton(guardar, (d, w) -> guardarFormulario(borrador, tipo, origen, destino,
                categoria, previo, comisionCent, completo ? "completo" : "por_confirmar", paso)).show();
        espaciadoFormulario(confirmar);
    }

    private static String avisoTopeGmf(Registro.Simulacion simulacion) {
        return simulacion.resultado.estado == co.registro.movimientos.fiscal.CalculadoraGmf.Estado.GRAVADO
            ? "Con este movimiento superarías el tope según el acumulado registrado."
            : "Con este movimiento alcanzarías al menos el " + simulacion.porcentajeAlerta
                + " % del tope según el acumulado registrado.";
    }

    private void guardarFormulario(Borrador borrador, String tipo, Registro.Opcion origen,
                                   Registro.Opcion destino, Registro.Opcion categoria, Long previo,
                                   long comisionCent, String estado, AlertDialog paso) {
        String id;
        try {
            id = persistirFormulario(borrador, tipo, origen, destino, categoria, previo, comisionCent, estado);
        } catch (android.database.sqlite.SQLiteException | IllegalStateException | IllegalArgumentException error) {
            if (error instanceof SaludDatos.EdicionDesactualizada) {
                avisoModal("El movimiento cambió", "No se sobrescribió nada. Abre otra vez el detalle para editar la versión actual.");
            } else if (Registro.mesCerrado(this, YearMonth.from(borrador.fecha))) {
                avisoModal("Mes cerrado", "Reabre el mes desde Reportes antes de guardar.");
            } else if (borrador.idExistente != null && Registro.apartadoIngreso(this, borrador.idExistente) != null
                    && error.getMessage() != null && error.getMessage().contains("apartado virtual")) {
                avisoModal("El ingreso tiene un apartado", "Libera o reduce el apartado virtual en el detalle para poder cambiar el ingreso.");
            } else if (error.getMessage()!=null && (error.getMessage().contains("quita primero el reparto")
                    || error.getMessage().contains("quita primero los vínculos"))) {
                avisoModal("El movimiento tiene un reparto o reembolso","Quita el vínculo o reparto antes de editar este movimiento. Los datos no cambiaron.");
            } else {
                avisoModal("No se pudo guardar", "Revisa el movimiento e inténtalo de nuevo.");
            }
            return;
        }
        if (borrador.recuperarRapido && CanalApp.esPruebas(this)) {
            borrador.recuperarRapido = false;
            new BorradorRapidoPrivado(this).descartar();
        }
        if (paso != null) paso.dismiss();
        filtroBanco = "";
        filtroTipo = 0;
        mesSeleccionado = YearMonth.from(borrador.fecha);
        contenido.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM);
        monedaSeleccionada = CatalogoLocal.monedaMovimiento(origen.id, origen.moneda, destino.id, destino.moneda);
        if (CatalogoLocal.COP.equals(monedaSeleccionada) && "completo".equals(estado)
                && ("gasto".equals(tipo) || comisionCent > 0)) {
            avisoPresupuesto(borrador.fecha, "gasto".equals(tipo) ? categoria.id : "comisiones_banco");
        }
        if (borrador.seguir && borrador.idExistente == null) {
            Borrador siguiente = new Borrador();
            siguiente.tipo = borrador.tipo;
            siguiente.seguir = true;
            if (paginaActual == Pagina.REGISTRO) registroRapido(siguiente, "");
            else pasoMonto(siguiente);
            return;
        }
        JSONObject guardado = Registro.detalle(this, id);
        if (guardado != null) detalleMovimiento(guardado);
    }

    private String persistirFormulario(Borrador borrador, String tipo, Registro.Opcion origen,
                                       Registro.Opcion destino, Registro.Opcion categoria, Long previo,
                                       long comisionCent, String estado) {
        if (borrador.idExistente == null) {
            return Registro.guardarManual(this, tipo, borrador.fecha, borrador.monto, origen.id,
                destino.id, categoria.id, borrador.motivo, estado, previo, comisionCent, borrador.medio, borrador.referencia);
        }
        Registro.actualizarManual(this, borrador.idExistente, tipo, borrador.fecha, borrador.monto, origen.id,
            destino.id, categoria.id, borrador.motivo, estado, previo, comisionCent, borrador.medio,
            borrador.referencia, borrador.estadoInicial);
        return borrador.idExistente;
    }

    private void guardar(Movimiento movimiento, String canal, String textoAviso) {
        filtroBanco = "";
        filtroTipo = 0;
        long ahora = System.currentTimeMillis();
        mesSeleccionado = YearMonth.from(Registro.fechaCivil(ahora));
        monedaSeleccionada = CatalogoLocal.COP;
        String id = Registro.guardar(this, movimiento, canal, "", ahora, textoAviso);
        getIntent().putExtra("movimiento", id);
        abrirMotivo();
    }

    private void importar(String borrador) {
        LinearLayout ficha = campos();
        EditText entrada = campo(ficha, "Ej. BBVA: recibiste $55.000 en tu cuenta", borrador, false);
        ArrayList<Registro.Opcion> entidades = CatalogoLocal.entidades(this);
        entidades.add(0, new Registro.Opcion(null, "Detectar automáticamente"));
        Spinner emisor = selector(ficha, "Entidad del aviso en COP", entidades, 0);
        new DialogoPrivado().setTitle("Importar texto de un aviso").setView(envolver(ficha))
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Revisar", (d, w) -> {
                Registro.Opcion entidad = (Registro.Opcion) emisor.getSelectedItem();
                Movimiento movimiento = Movimiento.leer(entrada.getText().toString(), entidad.id == null ? "" : entidad.nombre);
                if (movimiento == null) {
                    new DialogoPrivado().setTitle("No se reconoció el movimiento")
                        .setMessage("Incluye el nombre del banco, una frase de ingreso o pago y un monto, como $55.000.")
                        .setPositiveButton("Volver a intentar", (x, y) -> importar(entrada.getText().toString()))
                        .setNegativeButton("Cerrar", null).show();
                    return;
                }
                new DialogoPrivado().setTitle("Revisar movimiento")
                    .setMessage((movimiento.ingreso ? "Ingreso" : "Gasto") + " · " + dinero(movimiento.monto)
                        + "\n" + detalleBancario(movimiento.banco, movimiento.ingreso, movimiento.bancoOrigen,
                            movimiento.bancoReportante, movimiento.medio))
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Guardar", (x, y) -> guardar(movimiento, "Texto pegado", entrada.getText().toString())).show();
            }).show();
    }

    private String detalleBancario(String banco, boolean ingreso, String origen, String reportante, String medio) {
        StringBuilder detalle = new StringBuilder(ingreso ? "Cuenta receptora: " : "Entidad: ");
        detalle.append(banco.isEmpty() ? "Sin identificar" : banco);
        if (!origen.isEmpty()) detalle.append("\nBanco de origen: ").append(origen);
        if (!reportante.isEmpty() && !reportante.equals(banco)) detalle.append("\nAviso de ").append(reportante);
        if (!medio.isEmpty()) detalle.append("\n").append(medio);
        return detalle.toString();
    }

    private void probarAviso() {
        LinearLayout ficha = campos();
        EditText textoAviso = campo(ficha, "Pega un aviso de ejemplo", "", false);
        AlertDialog ventana = new DialogoPrivado().setTitle("Probar un aviso")
            .setView(envolver(ficha)).setNegativeButton("Cerrar", null).setPositiveButton("Analizar", null).show();
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String aviso = textoAviso.getText().toString();
            Movimiento resultado = Movimiento.leer(aviso, "");
            if (resultado == null) {
                textoAviso.setError("No se detectó un movimiento. Incluye el banco y el monto.");
                return;
            }
            String comercio = Movimiento.comercio(aviso);
            avisoModal("Vista previa del aviso", (resultado.ingreso ? "Ingreso · " : "Gasto · ")
                + dinero(resultado.monto) + "\nEntidad · " + resultado.banco
                + (comercio.isEmpty() ? "" : "\nComercio · " + comercio)
                + (resultado.medio.isEmpty() ? "" : "\nMedio · " + resultado.medio));
        });
    }

    private void mostrarComercios(YearMonth mes) {
        LinearLayout ficha = campos();
        texto(ficha, capitalizar(mes.format(DateTimeFormatter.ofPattern("MMMM uuuu", COLOMBIA)))
            + " y mes anterior · " + monedaSeleccionada, 15, cristal.gris, true);
        java.util.Map<String, long[]> montos = Registro.gastosComercios(this, mes, monedaSeleccionada);
        for (java.util.Map.Entry<String, long[]> partida : montos.entrySet()) {
            LinearLayout tarjeta = tarjetaPagina(ficha, 16);
            texto(tarjeta, partida.getKey(), 17, cristal.tinta, true);
            texto(tarjeta, "Este mes · " + saldoVisible(partida.getValue()[0], monedaSeleccionada)
                + "\nMes anterior · " + saldoVisible(partida.getValue()[1], monedaSeleccionada), 14, cristal.gris, false);
        }
        if (montos.isEmpty()) texto(ficha, "Aún no hay gastos confirmados con comercios reconocidos.",
            14, cristal.gris, false);
        new DialogoPrivado().setTitle("Comparar comercios").setView(envolver(ficha)).setPositiveButton("Cerrar", null).show();
    }

    private Registro.BorradoReversible borradoPendiente;
    private long vencimientoBorrado;
    private View avisoBorrado;

    private void quitarAvisoBorrado() {
        if (avisoBorrado != null && avisoBorrado.getParent() instanceof ViewGroup) {
            ((ViewGroup) avisoBorrado.getParent()).removeView(avisoBorrado);
        }
        avisoBorrado = null;
    }

    private void mostrarAvisoBorrado() {
        quitarAvisoBorrado();
        Registro.BorradoReversible token = borradoPendiente;
        if (token == null || requiereDesbloqueo()) return;
        long restante = vencimientoBorrado - android.os.SystemClock.uptimeMillis();
        if (restante <= 0) { borradoPendiente = null; return; }
        LinearLayout aviso = new LinearLayout(this);
        aviso.setGravity(Gravity.CENTER_VERTICAL);
        aviso.setPadding(dp(14), dp(4), dp(6), dp(4));
        aviso.setBackground(cristal.tarjetaLectura());
        aviso.setElevation(dp(10));
        aviso.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        TextView mensaje = new TextView(this);
        mensaje.setText("Movimiento eliminado");
        mensaje.setTextColor(cristal.tinta);
        aviso.addView(mensaje, new LinearLayout.LayoutParams(0, -2, 1));
        aviso.addView(accion("Deshacer", false, () -> {
            if (borradoPendiente != token || android.os.SystemClock.uptimeMillis() >= vencimientoBorrado) return;
            borradoPendiente = null;
            quitarAvisoBorrado();
            try {
                Registro.deshacerBorrado(this, token);
                actualizarMovimientos();
                android.widget.Toast.makeText(this, "Movimiento recuperado", android.widget.Toast.LENGTH_SHORT).show();
            } catch (IllegalArgumentException | SaludDatos.EdicionDesactualizada error) {
                avisoModal("No se pudo deshacer", "La anotación o su período cambió. No se recuperó parcialmente.");
            }
        }));
        android.widget.FrameLayout.LayoutParams colocacion = new android.widget.FrameLayout.LayoutParams(
            -1, -2, Gravity.BOTTOM);
        colocacion.setMargins(dp(12), 0, dp(12), dp(86));
        avisoBorrado = aviso;
        addContentView(aviso, colocacion);
        aviso.postDelayed(() -> {
            if (borradoPendiente == token && android.os.SystemClock.uptimeMillis() >= vencimientoBorrado) {
                borradoPendiente = null;
                quitarAvisoBorrado();
            }
        }, restante);
    }

    private void pedirBorradoRapido(JSONObject item) {
        try {
            Registro.PlanBorrado plan = Registro.prepararBorrado(this, item);
            if (plan.vinculado) {
                new DialogoPrivado().setTitle("¿Eliminar movimiento vinculado?")
                    .setMessage("También afectará los elementos relacionados. Las comisiones de una transferencia se eliminan junto con ella. Podrás deshacerlo de inmediato.")
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Eliminar", (d, w) -> aplicarBorradoRapido(item, plan)).show();
            } else aplicarBorradoRapido(item, plan);
        } catch (IllegalArgumentException error) {
            avisoModal("Mes cerrado", "Reabre el mes en Reportes antes de eliminar.");
        } catch (SaludDatos.EdicionDesactualizada error) {
            avisoModal("El movimiento cambió", "No se eliminó. Vuelve a abrir el detalle.");
        }
    }

    private void aplicarBorradoRapido(JSONObject item, Registro.PlanBorrado plan) {
        try {
            borradoPendiente = Registro.borrarReversible(this, item, plan);
            android.view.accessibility.AccessibilityManager accesibilidad =
                (android.view.accessibility.AccessibilityManager) getSystemService(ACCESSIBILITY_SERVICE);
            int duracion = accesibilidad == null ? 8000 : accesibilidad.getRecommendedTimeoutMillis(8000,
                android.view.accessibility.AccessibilityManager.FLAG_CONTENT_TEXT
                    | android.view.accessibility.AccessibilityManager.FLAG_CONTENT_CONTROLS);
            vencimientoBorrado = android.os.SystemClock.uptimeMillis() + duracion;
            volver();
            mostrarAvisoBorrado();
        } catch (IllegalArgumentException error) {
            avisoModal("Mes cerrado", "No se eliminó. Reabre el mes en Reportes.");
        } catch (SaludDatos.EdicionDesactualizada error) {
            avisoModal("El movimiento cambió", "No se eliminó. Vuelve a abrir el detalle.");
        }
    }

    private void motivo(JSONObject item) {
        boolean ingreso = item.optBoolean("ingreso");
        String id = item.optString("id");
        if (Registro.mesCerrado(this, YearMonth.from(LocalDate.parse(item.optString("fechaCivil"))))) {
            avisoModal("Mes cerrado", "Reabre el mes en Reportes antes de editar.");
            return;
        }
        EditText entrada = new EditText(this);
        entrada.setHint(ingreso ? "Ej. Pago de un cliente" : "Ej. Mercado");
        entrada.setText(item.optString("motivo"));
        AlertDialog.Builder editorMotivo = dialogo(
            ingreso ? "¿De dónde salió este ingreso?" : "¿En qué gastaste?", entrada);
        if (!CanalApp.esPruebas(this)) editorMotivo.setNeutralButton("Eliminar", (d, w) -> new DialogoPrivado()
                .setTitle("¿Eliminar este movimiento?")
                .setMessage(esReview() && Registro.apartadoIngreso(this, id) != null
                    ? "Al eliminar el ingreso también dejarás de ver su apartado virtual." : null)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (x, y) -> {
                    try { Registro.editar(this, id, "", true, item); }
                    catch (SaludDatos.EdicionDesactualizada cambio) {
                        avisoModal("El movimiento cambió", "No se eliminó. Vuelve a abrir el detalle.");
                        return;
                    }
                    volver();
                }).show());
        editorMotivo.setPositiveButton("Guardar", (d, w) -> {
                try { Registro.editar(this, id, entrada.getText().toString().trim(), false, item); }
                catch (SaludDatos.EdicionDesactualizada cambio) {
                    avisoModal("El movimiento cambió", "No se cambió el motivo. Vuelve a abrir el detalle.");
                    return;
                }
                JSONObject actualizado = Registro.detalle(this, id);
                if (actualizado != null) detalleMovimiento(actualizado);
                else volver();
            })
            .show();
    }

    private AlertDialog.Builder dialogo(String titulo, EditText entrada) {
        LinearLayout caja = new LinearLayout(this);
        caja.setPadding(dp(20), dp(4), dp(20), dp(4));
        caja.addView(entrada, new LinearLayout.LayoutParams(-1, -2));
        return new DialogoPrivado().setTitle(titulo).setView(caja).setNegativeButton("Cancelar", null);
    }

    private TextView texto(LinearLayout caja, String valor, int tamano, int color, boolean negrita) {
        TextView texto = new TextView(this);
        texto.setText(valor);
        texto.setTextSize(tamano);
        texto.setFontFeatureSettings("tnum");
        texto.setTextColor(color);
        texto.setPadding(0, dp(4), 0, dp(4));
        if (negrita) texto.setTypeface(null, Typeface.BOLD);
        caja.addView(texto);
        return texto;
    }

    private GradientDrawable fondo(int color, int radio) {
        GradientDrawable forma = new GradientDrawable();
        forma.setColor(color);
        forma.setCornerRadius(dp(radio));
        return forma;
    }

    private LinearLayout fila(LinearLayout padre) {
        LinearLayout fila = new LinearLayout(this);
        fila.setGravity(Gravity.CENTER_VERTICAL);
        padre.addView(fila, new LinearLayout.LayoutParams(-1, -2));
        return fila;
    }

    private LinearLayout columna(LinearLayout fila) {
        LinearLayout columna = new LinearLayout(this);
        columna.setOrientation(LinearLayout.VERTICAL);
        fila.addView(columna, new LinearLayout.LayoutParams(0, -2, 1));
        return columna;
    }

    private Button accion(String titulo, boolean principal, Runnable accion) {
        Button boton = new Button(this);
        boton.setText(titulo);
        boton.setAllCaps(false);
        boton.setTextSize(14);
        boton.setTextColor(principal ? cristal.sobrePrimario : cristal.tinta);
        boton.setBackground(cristal.boton(999, principal));
        boton.setStateListAnimator(null);
        boton.setFontFeatureSettings("tnum");
        cristal.tacto(boton);
        boton.setMinHeight(dp(48));
        boton.setMinimumWidth(0);
        boton.setMinWidth(0);
        boton.setPadding(dp(10), dp(6), dp(10), dp(6));
        boton.setOnClickListener(v -> accion.run());
        return boton;
    }

    private Button botonMes(boolean siguiente) {
        Button boton = accion(siguiente ? "›" : "‹", false, () -> {});
        boton.setContentDescription(siguiente ? "Mes siguiente" : "Mes anterior");
        boton.setTextSize(22);
        boton.setGravity(Gravity.CENTER);
        boton.setIncludeFontPadding(false);
        int area = dp(48);
        boton.setLayoutParams(new LinearLayout.LayoutParams(area, area));
        boton.setBackground(cristal.flecha(area, dp(38)));
        boton.setPadding(0, 0, 0, 0);
        return boton;
    }

    private int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }

    private String dinero(BigDecimal monto) {
        return dinero(monto, CatalogoLocal.COP);
    }

    private String dinero(BigDecimal monto, String moneda) {
        if (privacidad().getBoolean("ocultar_montos", false)) return "••••";
        NumberFormat formato = NumberFormat.getNumberInstance(COLOMBIA);
        formato.setMinimumFractionDigits(monto.stripTrailingZeros().scale() > 0 ? 2 : 0);
        formato.setMaximumFractionDigits(2);
        String signo = monto.signum() < 0 ? "−" : "";
        return CatalogoLocal.COP.equals(moneda) ? signo + "$" + formato.format(monto.abs())
            : signo + formato.format(monto.abs()) + " " + moneda;
    }
}

