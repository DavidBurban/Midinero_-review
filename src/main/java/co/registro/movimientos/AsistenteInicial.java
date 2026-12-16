package co.registro.movimientos;

import android.app.Activity;
import android.app.Dialog;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Asistente de configuración inicial de Review 1.7.30. Ocho etapas con indicador de progreso.
 * No guarda nada hasta el último paso: las elecciones se aplican al pulsar «Finalizar».
 * Solo afirma lo que la app hace hoy; lo que aún no existe queda dicho con claridad.
 */
final class AsistenteInicial {
    interface Puente {
        /** Abre la pantalla de Android para conceder acceso a las notificaciones. */
        boolean abrirPermisoAvisos();

        /** Abre la información de la app en los ajustes de Android. */
        void abrirDetallesApp();

        ExperienciaVisual temaActual();

        /** Guarda las elecciones. No borra datos. */
        void terminar(boolean conConexion, ExperienciaVisual tema);
    }

    static final int TOTAL = 8;

    private final Activity actividad;
    private final Puente puente;
    private final boolean repetido;
    private final boolean noche;
    private final int fondo;
    private final int tinta;
    private final int gris;
    private final int acento = 0xFF1F8A5B;

    private Dialog dialogo;
    private LinearLayout contenido;
    private ProgressBar progreso;
    private TextView contador;
    private Button atras;
    private Button omitir;
    private Button siguiente;
    private TextView estadoPermiso;

    private int paso;
    private boolean conConexion;
    private ExperienciaVisual tema;

    AsistenteInicial(Activity actividad, Puente puente, boolean repetido) {
        this.actividad = actividad;
        this.puente = puente;
        this.repetido = repetido;
        this.noche = (actividad.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
            == Configuration.UI_MODE_NIGHT_YES;
        this.fondo = noche ? 0xFF111418 : 0xFFF7F8F6;
        this.tinta = noche ? 0xFFEDEDED : 0xFF1B1F1D;
        this.gris = noche ? 0xFF9AA19D : 0xFF5E6661;
        // Sin conexión es la opción predeterminada; al repetir se respeta lo ya elegido.
        this.conConexion = repetido && Actualizaciones.decidida(actividad) && Actualizaciones.conectada(actividad);
        this.tema = puente.temaActual();
    }

    boolean mostrando() {
        return dialogo != null && dialogo.isShowing();
    }

    void mostrar() {
        if (mostrando()) return;
        dialogo = new Dialog(actividad, android.R.style.Theme_DeviceDefault_DayNight);
        dialogo.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialogo.setCancelable(repetido);
        dialogo.setContentView(armarMarco());
        Window ventana = dialogo.getWindow();
        if (ventana != null) {
            ventana.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
            ventana.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(fondo));
        }
        dialogo.show();
        dibujar();
    }

    void cerrar() {
        if (dialogo != null) dialogo.dismiss();
        dialogo = null;
    }

    /** Se llama al volver de los ajustes de Android para actualizar el estado del permiso. */
    void refrescar() {
        if (!mostrando()) return;
        if (estadoPermiso != null) estadoPermiso.setText(textoEstadoPermiso());
    }

    private int dp(int valor) {
        return Math.round(valor * actividad.getResources().getDisplayMetrics().density);
    }

    private View armarMarco() {
        LinearLayout raiz = new LinearLayout(actividad);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setBackgroundColor(fondo);
        raiz.setPadding(dp(20), dp(24), dp(20), dp(16));

        contador = new TextView(actividad);
        contador.setTextColor(gris);
        contador.setTextSize(13);
        raiz.addView(contador);

        progreso = new ProgressBar(actividad, null, android.R.attr.progressBarStyleHorizontal);
        progreso.setMax(TOTAL);
        LinearLayout.LayoutParams barra = new LinearLayout.LayoutParams(-1, dp(6));
        barra.topMargin = dp(6);
        barra.bottomMargin = dp(12);
        raiz.addView(progreso, barra);

        ScrollView desplazable = new ScrollView(actividad);
        contenido = new LinearLayout(actividad);
        contenido.setOrientation(LinearLayout.VERTICAL);
        desplazable.addView(contenido, new ScrollView.LayoutParams(-1, -2));
        raiz.addView(desplazable, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout botones = new LinearLayout(actividad);
        botones.setGravity(Gravity.CENTER_VERTICAL);
        atras = new Button(actividad);
        atras.setText("Atrás");
        atras.setOnClickListener(v -> ir(paso - 1));
        omitir = new Button(actividad);
        omitir.setText("Omitir");
        omitir.setOnClickListener(v -> ir(paso + 1));
        siguiente = new Button(actividad);
        siguiente.setOnClickListener(v -> {
            if (paso == TOTAL - 1) finalizar();
            else ir(paso + 1);
        });
        botones.addView(atras, new LinearLayout.LayoutParams(-2, -2));
        botones.addView(new View(actividad), new LinearLayout.LayoutParams(0, 1, 1f));
        botones.addView(omitir, new LinearLayout.LayoutParams(-2, -2));
        botones.addView(siguiente, new LinearLayout.LayoutParams(-2, -2));
        raiz.addView(botones, new LinearLayout.LayoutParams(-1, -2));
        return raiz;
    }

    private void ir(int nuevo) {
        if (nuevo < 0 || nuevo >= TOTAL) return;
        paso = nuevo;
        dibujar();
    }

    private void finalizar() {
        puente.terminar(conConexion, tema);
        cerrar();
    }

    private void dibujar() {
        estadoPermiso = null;
        contenido.removeAllViews();
        contador.setText("Paso " + (paso + 1) + " de " + TOTAL);
        progreso.setProgress(paso + 1);
        atras.setVisibility(paso == 0 ? View.INVISIBLE : View.VISIBLE);
        boolean opcional = paso == 2 || paso == 3 || paso == 4;
        omitir.setVisibility(opcional ? View.VISIBLE : View.GONE);
        siguiente.setText(paso == TOTAL - 1 ? "Finalizar" : paso == 0 ? "Empezar" : "Siguiente");
        switch (paso) {
            case 0: bienvenida(); break;
            case 1: conectividad(); break;
            case 2: notificaciones(); break;
            case 3: ajustesRestringidos(); break;
            case 4: voz(); break;
            case 5: temas(); break;
            case 6: privacidadYRespaldo(); break;
            default: resumen(); break;
        }
    }

    // ---- Etapas ----

    private void bienvenida() {
        titulo("Bienvenido a Mi Dinero");
        parrafo("Tu dinero, ordenado y en tu teléfono.");
        punto("Administra tus finanzas personales: cuentas, billeteras, deudas y presupuestos.");
        punto("Registra movimientos a mano, desde avisos que tú autorices o dictando por voz.");
        punto("Guarda todo en este teléfono. No necesitas crear una cuenta.");
        punto("Funciona con o sin internet.");
        punto("No te pide usuarios ni claves del banco.");
        destacado("Mi Dinero no entra a tus cuentas bancarias, no interfiere con el uso de tu banco y no puede "
            + "mover ni retirar tu dinero. No ve tu saldo en el banco: solo registra los movimientos.");
        subtitulo("Importante");
        parrafo("Cuando usas la detección automática, Mi Dinero se basa únicamente en las notificaciones que da tu banco. "
            + "Si una notificación no llega, llega incompleta o con un error, ese movimiento no aparecerá en Mi Dinero "
            + "aunque sí esté reflejado en tu entidad bancaria. Por eso puedes revisar y registrar a mano lo que falte.");
    }

    private void conectividad() {
        titulo("¿Con o sin internet?");
        parrafo("Tú decides. Puedes cambiarlo después en Ajustes. Los registros financieros que guardas en Mi Dinero "
            + "no se sincronizan con servidores externos en ninguno de los dos modos.");
        RadioGroup grupo = new RadioGroup(actividad);
        RadioButton sin = new RadioButton(actividad);
        sin.setText("Sin conexión (recomendado)");
        sin.setTextColor(tinta);
        sin.setId(View.generateViewId());
        RadioButton con = new RadioButton(actividad);
        con.setText("Con conexión");
        con.setTextColor(tinta);
        con.setId(View.generateViewId());
        grupo.addView(sin);
        grupo.addView(con);
        grupo.check(conConexion ? con.getId() : sin.getId());
        grupo.setOnCheckedChangeListener((g, id) -> conConexion = id == con.getId());
        contenido.addView(grupo);

        subtitulo("Sin conexión");
        parrafo("Beneficios");
        punto("Funciona sin internet.");
        punto("Tus datos se guardan solo en el teléfono.");
        punto("Mi Dinero no hace consultas externas por su cuenta.");
        punto("El registro manual y por avisos autorizados sigue funcionando.");
        parrafo("Desventajas");
        punto("La UVT oficial no se actualiza sola; queda el valor guardado o el que escribas.");
        punto("No recibes avisos de versiones nuevas dentro de la app.");

        subtitulo("Con conexión");
        parrafo("Beneficios");
        punto("Consulta el valor oficial de la UVT publicado por la DIAN.");
        punto("Te avisa cuando hay una versión nueva de Mi Dinero.");
        parrafo("Desventajas");
        punto("Usa datos móviles o wifi.");
        punto("Algunas consultas dependen de que haya internet.");
        punto("Los sitios que se consultan pueden ver la dirección IP del teléfono.");
        parrafo("Elegir «Con conexión» no envía tus movimientos ni tu voz a ningún servidor.");
    }

    private void notificaciones() {
        titulo("Detección de avisos");
        parrafo("Es opcional. Si la activas, Mi Dinero propone movimientos a partir de los avisos de tus entidades registradas.");
        subtitulo("Qué pasa con tus avisos");
        punto("Android da un permiso general de «acceso a notificaciones». Con él la app puede ver los avisos del teléfono, "
            + "no solo los de bancos. Android no permite limitarlo.");
        punto("Mi Dinero solo analiza los avisos de las entidades que registraste. Los demás los ignora.");
        punto("El análisis se hace en el teléfono. El contenido no se envía a ningún servidor.");
        punto("Los avisos que parecen códigos de verificación o claves temporales se descartan y no generan movimientos.");
        punto("Cada sugerencia queda por revisar antes de contar como movimiento.");
        punto("Mi Dinero solo depende de lo que diga la notificación. Si el banco no la envía o trae un error, "
            + "el movimiento no se verá en Mi Dinero aunque sí esté en tu banco.");
        punto("Mi Dinero no ve tu saldo real en el banco ni puede consultarlo.");
        punto("Este permiso no permite hacer transferencias ni retirar dinero.");
        punto("Puedes desactivarlo cuando quieras en Ajustes o en los ajustes de Android.");
        estadoPermiso = parrafo(textoEstadoPermiso());
        Button activar = boton("Permitir detección");
        activar.setOnClickListener(v -> {
            ConsentimientoAvisos.guardar(actividad, true);
            if (!ConsentimientoAvisos.permitidoPorAndroid(actividad)) puente.abrirPermisoAvisos();
            refrescar();
        });
        Button manual = boton("Prefiero registrar a mano");
        manual.setOnClickListener(v -> {
            ConsentimientoAvisos.guardar(actividad, false);
            refrescar();
        });
    }

    private String textoEstadoPermiso() {
        if (ConsentimientoAvisos.puedeLeer(actividad)) return "Estado: detección activada.";
        if (ConsentimientoAvisos.concedido(actividad)) return "Estado: aceptaste, pero falta conceder el acceso en Android.";
        return "Estado: detección apagada. Registrarás a mano.";
    }

    private void ajustesRestringidos() {
        titulo("Si Android bloquea el permiso");
        parrafo("Mi Dinero se instala desde un archivo APK, no desde Google Play. En muchos teléfonos con Android 13 o "
            + "posterior, Android deja el acceso a notificaciones en gris hasta que tú lo permitas.");
        parrafo("Tu teléfono: " + Build.MANUFACTURER + " " + Build.MODEL + ", Android " + Build.VERSION.RELEASE + ".");
        subtitulo("Pasos generales");
        punto("1. Toca «Abrir información de la app».");
        punto("2. Busca el menú de tres puntos (arriba a la derecha) y elige «Permitir ajustes restringidos». "
            + "Si no aparece el menú, es que no hace falta.");
        punto("3. Confirma con tu huella, PIN o patrón si Android lo pide.");
        punto("4. Vuelve a Mi Dinero y toca «Abrir acceso a notificaciones» para activarlo.");
        parrafo("Los nombres y el lugar de estas opciones cambian según la marca y la versión del sistema "
            + "(Samsung, Xiaomi, Honor, Huawei, Motorola, Pixel, OPPO, Realme, Vivo, OnePlus). "
            + "Si no encuentras algo, busca «ajustes restringidos» en el buscador de Ajustes de tu teléfono. "
            + "Mi Dinero no evita esta protección; la decisión es tuya.");
        subtitulo("Play Protect es otra cosa");
        parrafo("Google Play Protect revisa las apps instaladas y puede avisar que Mi Dinero no es conocida porque no está "
            + "en Google Play. Recomendamos dejar Play Protect activado.");
        Button info = boton("Abrir información de la app");
        info.setOnClickListener(v -> puente.abrirDetallesApp());
        Button acceso = boton("Abrir acceso a notificaciones");
        acceso.setOnClickListener(v -> puente.abrirPermisoAvisos());
        estadoPermiso = parrafo(textoEstadoPermiso());
    }

    private void voz() {
        titulo("Registrar hablando");
        parrafo("Puedes escribir o dictar frases como:");
        destacado("«Gasté quince mil pesos en el almuerzo y pagué con Nequi»");
        parrafo("Mi Dinero propone: gasto de $15.000, concepto almuerzo, cuenta Nequi. Siempre ves una vista previa "
            + "para corregir antes de guardar.");
        punto("El dictado es opcional y está apagado de fábrica.");
        punto("El permiso del micrófono se pide solo cuando pulsas el micrófono por primera vez, no ahora.");
        punto("Mi Dinero pide al sistema usar solo el reconocimiento de voz del teléfono, sin conexión. Funciona en "
            + "Android 12 o posterior y si el teléfono tiene ese motor instalado.");
        punto("Si no está disponible, sigues con el registro escrito. Todo lo demás funciona igual.");
        punto("Mi Dinero no guarda grabaciones de audio.");
    }

    private void temas() {
        titulo("Elige tu estilo");
        parrafo("Toca una opción para verla. Puedes cambiarla después en Ajustes → Apariencia y experiencia.");
        for (ExperienciaVisual modo : ExperienciaVisual.values()) {
            EstiloCristal muestra = new EstiloCristal(actividad, modo);
            LinearLayout tarjeta = new LinearLayout(actividad);
            tarjeta.setOrientation(LinearLayout.VERTICAL);
            tarjeta.setPadding(dp(16), dp(14), dp(16), dp(14));
            tarjeta.setBackground(modo.moderna ? muestra.superficieAsistente(false) : muestra.tarjetaLectura());
            TextView nombre = new TextView(actividad);
            nombre.setText((tema == modo ? "✓ " : "") + modo.titulo);
            nombre.setTextSize(17);
            nombre.setTypeface(Typeface.DEFAULT_BOLD);
            nombre.setTextColor(muestra.verde);
            TextView detalle = new TextView(actividad);
            detalle.setText(modo.descripcion);
            detalle.setTextSize(13);
            detalle.setTextColor(muestra.gris);
            tarjeta.addView(nombre);
            tarjeta.addView(detalle);
            tarjeta.setOnClickListener(v -> {
                tema = modo;
                dibujar();
            });
            LinearLayout.LayoutParams espacio = new LinearLayout.LayoutParams(-1, -2);
            espacio.topMargin = dp(10);
            contenido.addView(tarjeta, espacio);
        }
        parrafo("La rotación automática de temas aún no está disponible.");
    }

    private void privacidadYRespaldo() {
        titulo("Privacidad y copias de seguridad");
        punto("Tus cuentas y movimientos se guardan solo en este teléfono.");
        punto("Mi Dinero no pide registro ni inicio de sesión y no sincroniza tus datos financieros con servidores.");
        punto("La app está marcada para que Android no la incluya en sus copias automáticas del sistema.");
        destacado("Si pierdes el teléfono, desinstalas Mi Dinero o restableces el equipo, perderás tus registros "
            + "si no tienes una copia.");
        parrafo("En Ajustes → Respaldo y exportación puedes guardar una copia, un CSV o un PDF en la carpeta que elijas, "
            + "y restaurar una copia con vista previa antes de reemplazar nada.");
        parrafo("Las copias aún no se cifran con contraseña. Guárdalas en un lugar que solo tú controles.");
    }

    private void resumen() {
        titulo("Todo listo");
        parrafo("Esto es lo que quedará configurado. Puedes cambiarlo cuando quieras en Ajustes.");
        punto("Conectividad: " + (conConexion ? "con conexión" : "sin conexión"));
        punto("Detección de avisos: " + (ConsentimientoAvisos.puedeLeer(actividad) ? "activada"
            : ConsentimientoAvisos.concedido(actividad) ? "falta conceder el acceso en Android" : "apagada (registro a mano)"));
        punto("Dictado por voz: opcional, se activa desde el micrófono");
        punto("Estilo: " + tema.titulo);
        punto("Privacidad: datos solo en el teléfono, sin cuenta");
        parrafo("Mi Dinero no accede a tu cuenta bancaria ni a tu dinero.");
    }

    // ---- Piezas de texto ----

    private TextView titulo(String texto) {
        TextView vista = nuevo(texto, 24, tinta);
        vista.setTypeface(Typeface.DEFAULT_BOLD);
        agregar(vista, 0, 8);
        return vista;
    }

    private TextView subtitulo(String texto) {
        TextView vista = nuevo(texto, 18, acento);
        vista.setTypeface(Typeface.DEFAULT_BOLD);
        agregar(vista, 18, 4);
        return vista;
    }

    private TextView parrafo(String texto) {
        TextView vista = nuevo(texto, 15, gris);
        agregar(vista, 6, 4);
        return vista;
    }

    private TextView punto(String texto) {
        TextView vista = nuevo("•  " + texto, 15, tinta);
        agregar(vista, 4, 2);
        return vista;
    }

    private TextView destacado(String texto) {
        TextView vista = nuevo(texto, 15, tinta);
        GradientDrawable caja = new GradientDrawable();
        caja.setColor(noche ? 0xFF1C2A23 : 0xFFE4F3EA);
        caja.setCornerRadius(dp(14));
        vista.setBackground(caja);
        vista.setPadding(dp(14), dp(12), dp(14), dp(12));
        agregar(vista, 14, 4);
        return vista;
    }

    private Button boton(String texto) {
        Button boton = new Button(actividad);
        boton.setText(texto);
        boton.setAllCaps(false);
        LinearLayout.LayoutParams datos = new LinearLayout.LayoutParams(-1, -2);
        datos.topMargin = dp(10);
        contenido.addView(boton, datos);
        return boton;
    }

    private TextView nuevo(String texto, int tamano, int color) {
        TextView vista = new TextView(actividad);
        vista.setText(texto);
        vista.setTextSize(tamano);
        vista.setTextColor(color);
        vista.setLineSpacing(0f, 1.1f);
        return vista;
    }

    private void agregar(View vista, int arriba, int abajo) {
        LinearLayout.LayoutParams datos = new LinearLayout.LayoutParams(-1, -2);
        datos.topMargin = dp(arriba);
        datos.bottomMargin = dp(abajo);
        contenido.addView(vista, datos);
    }
}
