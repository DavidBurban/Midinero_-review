package co.registro.movimientos;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

final class ConfiguracionReview {
    private static final String[] TITULOS = {"Bienvenida", "Conectividad", "Avisos bancarios", "Ajustes restringidos",
        "Reconocimiento de voz", "Apariencia", "Privacidad y respaldo", "Resumen"};
    private static final String[] FRECUENCIAS = {"Cada hora", "Cada día", "Cada semana"};
    private static final long[] INTERVALOS = {TimeUnit.HOURS.toMillis(1), TimeUnit.DAYS.toMillis(1), TimeUnit.DAYS.toMillis(7)};
    private final Activity app;
    private final boolean primera;
    private final Runnable terminar;
    private final EstiloCristal estilo;
    private final SharedPreferences experiencia;
    private final Set<String> participantes;
    private LinearLayout cuerpo;
    private AlertDialog ventana;
    private TextView permiso;
    private int paso;
    private boolean conexion;
    private boolean avisos;
    private boolean politicaLeida;
    private boolean voz;
    private boolean rotacion;
    private boolean cambioTema;
    private int frecuencia = 1;
    private ExperienciaVisual tema;
    private String iconoLanzador;

    ConfiguracionReview(Activity app, boolean primera, ExperienciaVisual actual, Bundle estado, Runnable terminar) {
        this.app = app;
        this.primera = primera;
        this.terminar = terminar;
        estilo = new EstiloCristal(app, actual);
        experiencia = app.getSharedPreferences("experiencia", Activity.MODE_PRIVATE);
        conexion = Actualizaciones.conectada(app);
        avisos = ConsentimientoAvisos.concedido(app);
        politicaLeida = app.getSharedPreferences("privacidad_politica", Activity.MODE_PRIVATE)
            .getInt("revision_leida", 0) == PrivacidadReview.REVISION_POLITICA;
        voz = app.getSharedPreferences("dictado", Activity.MODE_PRIVATE).getBoolean("activo", false);
        tema = actual;
        iconoLanzador = primera ? IconoLanzador.CLASICO : IconoLanzador.seleccionado(app);
        rotacion = experiencia.getLong("rotacion_ms", 0) > 0;
        for (int i = 0; i < INTERVALOS.length; i++) {
            if (INTERVALOS[i] == experiencia.getLong("rotacion_ms", 0)) frecuencia = i;
        }
        participantes = new HashSet<>(experiencia.getStringSet("rotacion_temas",
            java.util.Collections.emptySet()));
        if (estado != null) {
            paso = estado.getInt("paso");
            conexion = estado.getBoolean("conexion");
            avisos = estado.getBoolean("avisos");
            politicaLeida = estado.getBoolean("politicaLeida", politicaLeida);
            voz = estado.getBoolean("voz");
            tema = ExperienciaVisual.guardada(estado.getString("tema"), false);
            iconoLanzador = estado.getString("iconoLanzador", iconoLanzador);
            rotacion = estado.getBoolean("rotacion");
            cambioTema = estado.getBoolean("cambioTema");
            frecuencia = estado.getInt("frecuencia");
            participantes.clear();
            participantes.addAll(estado.getStringArrayList("participantes"));
        }
    }

    Bundle estado() {
        Bundle datos = new Bundle();
        datos.putBoolean("primera", primera);
        datos.putInt("paso", paso);
        datos.putBoolean("conexion", conexion);
        datos.putBoolean("avisos", avisos);
        datos.putBoolean("politicaLeida", politicaLeida);
        datos.putBoolean("voz", voz);
        datos.putString("tema", tema.name());
        datos.putString("iconoLanzador", iconoLanzador);
        datos.putBoolean("rotacion", rotacion);
        datos.putBoolean("cambioTema", cambioTema);
        datos.putInt("frecuencia", frecuencia);
        datos.putStringArrayList("participantes", new java.util.ArrayList<>(participantes));
        return datos;
    }

    void mostrar() {
        ScrollView desplazable = new ScrollView(app);
        desplazable.setFillViewport(false);
        cuerpo = vertical();
        cuerpo.setPadding(dp(22), dp(8), dp(22), dp(16));
        desplazable.addView(cuerpo);
        ventana = new AlertDialog.Builder(app).setTitle("Configura Mi Dinero")
            .setView(desplazable).setCancelable(!primera)
            .setNegativeButton("Atrás", null).setPositiveButton("Continuar", null).create();
        ventana.show();
        ventana.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        estilo.dialogo(ventana.getWindow());
        ventana.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> {
            if (paso > 0) paso--;
            else if (!primera) {
                ventana.dismiss();
                return;
            } else return;
            presentar();
        });
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (paso == 5 && rotacion && participantes.size() < 2) {
                android.widget.Toast.makeText(app, "Selecciona al menos dos temas.", android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            if ((paso == 6 || paso == 7) && CanalApp.esPruebas(app) && !politicaLeida) {
                android.widget.Toast.makeText(app, "Confirma que leíste la política; esto no autoriza permisos opcionales.",
                    android.widget.Toast.LENGTH_LONG).show();
                if (paso == 7) { paso = 6; presentar(); }
                return;
            }
            if (paso == 7) guardar();
            else {
                paso++;
                presentar();
            }
        });
        presentar();
    }

    boolean visible() {
        return ventana != null && ventana.isShowing();
    }

    void actualizarPermiso() {
        if (permiso != null) permiso.setText(ConsentimientoAvisos.permitidoPorAndroid(app)
            ? "Android ya permite el acceso." : "Android todavía no permite el acceso.");
    }

    private void presentar() {
        permiso = null;
        cuerpo.removeAllViews();
        ((ScrollView) cuerpo.getParent()).scrollTo(0, 0);
        ventana.getButton(AlertDialog.BUTTON_NEGATIVE).setText(paso == 0 ? "Cerrar" : "Atrás");
        ventana.getButton(AlertDialog.BUTTON_NEGATIVE).setVisibility(paso == 0 && primera ? View.GONE : View.VISIBLE);
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).setText(paso == 7 ? "Finalizar" : "Continuar");
        texto(cuerpo, "Paso " + (paso + 1) + " de 8", 13, estilo.verde);
        ProgressBar progreso = new ProgressBar(app, null, android.R.attr.progressBarStyleHorizontal);
        progreso.setMax(8);
        progreso.setProgress(paso + 1);
        progreso.setContentDescription("Paso " + (paso + 1) + " de 8");
        cuerpo.addView(progreso);
        texto(cuerpo, TITULOS[paso], 24, estilo.tinta);
        switch (paso) {
            case 0:
                texto("Organiza tus finanzas. Registra movimientos a mano, con avisos compatibles o dictando en español.");
                texto("Mi Dinero funciona con o sin internet y guarda tus registros en este teléfono. Puedes usarlo sin crear una cuenta ni entregar claves bancarias.");
                if (CanalApp.esPruebas(app)) texto("Tú decides cada permiso. La detección de avisos y el dictado son opcionales; puedes continuar sin activarlos. En Ajustes encontrarás Privacidad y tratamiento de datos.");
                break;
            case 1:
                conectividad();
                break;
            case 2:
                texto(PrivacidadReview.AVISOS);
                casilla("He leído esta información y autorizo detectar avisos bancarios", avisos, valor -> avisos = valor);
                break;
            case 3:
                restringidos();
                break;
            case 4:
                texto("«Gasté quince mil pesos en el almuerzo y pagué con Nequi» puede proponerte un gasto de $15.000 COP en Alimentación, con Nequi si ya está registrada. Revisa y corrige la propuesta antes de guardar.");
                texto(PrivacidadReview.VOZ_LOCAL);
                texto(PrivacidadReview.VOZ_ANDROID);
                texto("El permiso del micrófono de Android se pide al pulsar Dictar. No necesitas concederlo para registrar a mano.");
                CheckBox activarVoz = new CheckBox(app);
                activarVoz.setText("Mostrar el botón de dictado local");
                activarVoz.setChecked(voz);
                activarVoz.setOnCheckedChangeListener((v, marcada) -> voz = marcada);
                cuerpo.addView(activarVoz);
                cuerpo.addView(DescargaVozReview.crear(app, estilo, () -> {
                    voz = true;
                    activarVoz.setChecked(true);
                }));
                break;
            case 5:
                apariencia();
                break;
            case 6:
                if (CanalApp.esPruebas(app)) {
                    texto(PrivacidadReview.ENCABEZADO);
                    texto(PrivacidadReview.AVISOS);
                    texto(PrivacidadReview.RED);
                    texto(PrivacidadReview.VOZ_LOCAL);
                    texto(PrivacidadReview.VOZ_ANDROID);
                    texto(PrivacidadReview.NEGOCIO);
                }
                texto(PrivacidadReview.RESPALDOS);
                texto("Guarda la contraseña del MDC por separado. También puedes activar el bloqueo de pantalla.");
                if (CanalApp.esPruebas(app)) casilla("He leído y comprendido la política de privacidad. Esto no activa permisos opcionales.",
                    politicaLeida, valor -> politicaLeida = valor);
                break;
            case 7:
                resumen();
                break;
            default:
                throw new IllegalStateException();
        }
    }

    private void conectividad() {
        radio(cuerpo, "Sin conexión", "Con conexión", conexion, valor -> conexion = valor);
        texto("Sin conexión. El registro manual y los avisos compatibles funcionan localmente. No hay consultas automáticas; si lo pides, puedes descargar una vez el modelo de voz y luego dictar sin red. Los indicadores podrían quedar desactualizados y no habrá avisos de nuevas versiones.");
        texto(CanalApp.esPruebas(app)
            ? PrivacidadReview.RED
            : "Con conexión. Consulta indicadores oficiales, directorio y nuevas versiones. Usa datos móviles y las fuentes pueden conocer tu dirección IP. El dictado del sistema es opcional y podría procesar audio externamente con un consentimiento aparte.");
        texto("Los registros financieros se guardan en el teléfono en ambos modos.");
    }

    private void restringidos() {
        texto(Build.MANUFACTURER + " " + Build.MODEL + " · Android " + Build.VERSION.RELEASE);
        if (!avisos) {
            texto("Elegiste continuar con el registro manual. Puedes volver a este paso desde Ajustes.");
            return;
        }
        permiso = texto(cuerpo, "", 16, estilo.verde);
        actualizarPermiso();
        if (Build.VERSION.SDK_INT >= 33) {
            texto("Si Android muestra «Ajustes restringidos» al instalar por APK, abre Información de Mi Dinero, busca el menú de tres puntos y elige «Permitir ajustes restringidos» si aparece. Regresa y activa el acceso a notificaciones.");
            texto("La ubicación del menú depende del fabricante y la versión. Si no aparece, revisa el aviso del sistema o continúa a mano. Mantén Google Play Protect activado. Sus alertas de seguridad del APK son distintas de este permiso.");
            boton("Información de Mi Dinero", () -> abrir(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + app.getPackageName()))));
        }
        boton("Abrir acceso a notificaciones", () -> new AlertDialog.Builder(app)
            .setTitle("Autorizar detección de avisos")
            .setMessage(PrivacidadReview.AVISOS)
            .setNegativeButton("Ahora no", (d, w) -> { avisos = false; presentar(); })
            .setPositiveButton("Acepto y abrir Android", (d, w) ->
                abrir(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))).show());
        texto("Pulsa Continuar para omitir este permiso.");
    }

    private void apariencia() {
        LinearLayout temas = vertical();
        for (ExperienciaVisual modo : ExperienciaVisual.values()) {
            EstiloCristal muestra = new EstiloCristal(app, modo);
            RadioButton fila = new RadioButton(app);
            fila.setId(View.generateViewId());
            fila.setText(modo.titulo + "\n" + modo.descripcion);
            fila.setTextColor(muestra.tinta);
            fila.setMinHeight(dp(56));
            temas.addView(fila);
            if (modo == tema) fila.setChecked(true);
            fila.setOnClickListener(v -> {
                tema = modo;
                cambioTema = true;
                for (int i = 0; i < temas.getChildCount(); i++) {
                    View hijo = temas.getChildAt(i);
                    if (hijo instanceof RadioButton) ((RadioButton) hijo).setChecked(hijo == fila);
                }
            });
            View previa = PrevisualizacionTema.crear(app, muestra);
            LinearLayout.LayoutParams previaParams = new LinearLayout.LayoutParams(-1, -2);
            previaParams.leftMargin = dp(12);
            previaParams.rightMargin = dp(4);
            previaParams.bottomMargin = dp(10);
            temas.addView(previa, previaParams);
            previa.setOnClickListener(v -> {
                tema = modo;
                cambioTema = true;
                for (int i = 0; i < temas.getChildCount(); i++) {
                    View hijo = temas.getChildAt(i);
                    if (hijo instanceof RadioButton) ((RadioButton) hijo).setChecked(hijo == fila);
                }
            });
        }
        cuerpo.addView(temas);
        texto(cuerpo, "Icono de la aplicación", 18, estilo.tinta);
        texto("Elige el icono que aparecerá en el inicio de Android. Solo se aplicará al finalizar la configuración.");
        cuerpo.addView(SelectorIconoLanzador.crearVista(app, estilo, iconoLanzador,
            elegido -> iconoLanzador = elegido));
        casilla("Rotar automáticamente", rotacion, valor -> {
            rotacion = valor;
            cambioTema = true;
            presentar();
        });
        if (!rotacion) return;
        for (ExperienciaVisual modo : ExperienciaVisual.values()) {
            casilla("Incluir " + modo.titulo, participantes.contains(modo.name()), valor -> {
                if (valor) participantes.add(modo.name()); else participantes.remove(modo.name());
                cambioTema = true;
            });
        }
        RadioGroup opciones = new RadioGroup(app);
        for (int i = 0; i < FRECUENCIAS.length; i++) {
            int posicion = i;
            RadioButton radio = new RadioButton(app);
            radio.setId(View.generateViewId());
            radio.setText(FRECUENCIAS[i]);
            opciones.addView(radio);
            if (frecuencia == i) opciones.check(radio.getId());
            radio.setOnClickListener(v -> { frecuencia = posicion; cambioTema = true; });
        }
        cuerpo.addView(opciones);
    }

    private void resumen() {
        texto("Conectividad · " + (conexion ? "Con conexión" : "Sin conexión"));
        texto("Acceso a notificaciones · " + (ConsentimientoAvisos.permitidoPorAndroid(app) ? "Concedido por Android" : "Sin permiso"));
        texto("Detección automática · " + (avisos ? (ConsentimientoAvisos.permitidoPorAndroid(app) ? "Activada" : "Pendiente del permiso de Android") : "Apagada"));
        texto("Reconocimiento de voz · " + (!voz ? "Apagado" : ModeloVozLocal.disponible(app)
            ? "Modelo local listo" : "Activado; falta descargar el modelo para dictar sin conexión"));
        texto("Tema · " + tema.titulo);
        texto("Icono · " + (IconoLanzador.CIRUELA.equals(iconoLanzador) ? "Moneda Azul" : "Clásico"));
        texto("Rotación · " + (rotacion ? FRECUENCIAS[frecuencia] + " · " + participantes.size() + " temas" : "Apagada"));
        texto("Privacidad · Almacenamiento local y respaldo manual");
    }

    private void guardar() {
        if (CanalApp.esReview(app) && !IconoLanzador.aplicar(app, iconoLanzador)) {
            android.widget.Toast.makeText(app, "No se pudo cambiar el icono; se conservó la opción segura.",
                android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        if (CanalApp.esPruebas(app) && politicaLeida) {
            app.getSharedPreferences("privacidad_politica", Activity.MODE_PRIVATE).edit()
                .putInt("revision_leida", PrivacidadReview.REVISION_POLITICA).apply();
        }
        Actualizaciones.elegirConexion(app, conexion);
        ConsentimientoAvisos.guardar(app, avisos);
        app.getSharedPreferences("dictado", Activity.MODE_PRIVATE).edit().putBoolean("activo", voz).apply();
        if (primera || cambioTema) experiencia.edit().putBoolean("recordar_modo_interfaz", true)
            .putString("tema", tema.name()).putBoolean("modo_azul", tema == ExperienciaVisual.AZUL)
            .putLong("rotacion_ms", rotacion ? INTERVALOS[frecuencia] : 0)
            .putLong("rotacion_desde", System.currentTimeMillis())
            .putStringSet("rotacion_temas", new HashSet<>(participantes)).apply();
        if (primera) Registro.etapaInicio(app, "");
        ventana.dismiss();
        terminar.run();
    }

    private void abrir(Intent intento) {
        try {
            app.startActivity(intento);
        } catch (android.content.ActivityNotFoundException noDisponible) {
            android.widget.Toast.makeText(app, "Abre Ajustes de Android para buscar la opción.", android.widget.Toast.LENGTH_LONG).show();
        }
    }

    private void casilla(String titulo, boolean marcada, java.util.function.Consumer<Boolean> cambio) {
        CheckBox entrada = new CheckBox(app);
        entrada.setText(titulo);
        entrada.setChecked(marcada);
        entrada.setOnCheckedChangeListener((v, seleccionada) -> cambio.accept(seleccionada));
        cuerpo.addView(entrada);
    }

    private void radio(LinearLayout destino, String a, String b, boolean segunda, java.util.function.Consumer<Boolean> cambio) {
        RadioGroup opciones = new RadioGroup(app);
        for (String opcion : new String[]{a, b}) {
            RadioButton casilla = new RadioButton(app);
            casilla.setId(View.generateViewId());
            casilla.setText(opcion);
            opciones.addView(casilla);
            if (segunda == opcion.equals(b)) opciones.check(casilla.getId());
            casilla.setOnClickListener(v -> cambio.accept(opcion.equals(b)));
        }
        destino.addView(opciones);
    }

    private void boton(String titulo, Runnable accion) {
        Button boton = new Button(app);
        boton.setText(titulo);
        boton.setOnClickListener(v -> accion.run());
        cuerpo.addView(boton);
    }

    private void texto(String frase) {
        texto(cuerpo, frase, 16, estilo.tinta);
    }

    private TextView texto(LinearLayout destino, String frase, int tamano, int color) {
        TextView vista = new TextView(app);
        vista.setText(frase);
        vista.setTextSize(tamano);
        vista.setTextColor(color);
        vista.setPadding(0, dp(7), 0, dp(7));
        destino.addView(vista);
        return vista;
    }

    private LinearLayout vertical() {
        LinearLayout vista = new LinearLayout(app);
        vista.setOrientation(LinearLayout.VERTICAL);
        return vista;
    }

    private int dp(int n) {
        return Math.round(n * app.getResources().getDisplayMetrics().density);
    }
}
