package co.registro.movimientos;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONObject;

public final class Inicio extends Activity {
    private static final Locale COLOMBIA = Locale.forLanguageTag("es-CO");
    private static final int TINTA = Color.rgb(22, 44, 45);
    private static final int VERDE = Color.rgb(13, 102, 84);
    private static final int PAPEL = 0xfff7f7f2;
    private static final int GRIS = 0xff52615a;
    private static final int ROJO = 0xff8f3741;
    private static final String[] TIPOS = {"Todos", "Ingresos", "Gastos", "Pendientes"};
    private static final int REQ_EXPORTAR_SQLITE = 101;
    private static final int REQ_RESTAURAR_SQLITE = 102;
    private static final int REQ_EXPORTAR_CSV = 103;
    private static final int REQ_CARPETA_RESPALDO = 104;

    private static final String ACCION_RAPIDA = "co.registro.movimientos.REGISTRO_RAPIDO";
    private LinearLayout contenido;
    private String filtroBanco = "";
    private int filtroTipo;
    private YearMonth mesSeleccionado = YearMonth.now(Registro.BOGOTA);
    private final Runnable cambios = this::mostrar;

    @Override protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        RespaldoSemanal.programar(this, false);
        Actualizaciones.programar(this);
        getWindow().setStatusBarColor(PAPEL);
        getWindow().setNavigationBarColor(PAPEL);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        if (estado != null) {
            filtroBanco = estado.getString("filtroBanco", "");
            filtroTipo = estado.getInt("filtroTipo");
            String mesGuardado = estado.getString("mesSeleccionado");
            if (mesGuardado != null) mesSeleccionado = YearMonth.parse(mesGuardado);
        }
        ScrollView pantalla = new ScrollView(this);
        pantalla.setFillViewport(true);
        pantalla.setBackgroundColor(PAPEL);
        contenido = new LinearLayout(this);
        contenido.setOrientation(LinearLayout.VERTICAL);
        contenido.setPadding(dp(20), dp(20), dp(20), dp(24));
        pantalla.addView(contenido);
        setContentView(pantalla);
        aplicarPrivacidad();
        registrarAtajos();
        atenderEntrada();
    }

    @Override protected void onResume() {
        super.onResume();
        Registro.observar(cambios);
        mostrar();
    }

    @Override protected void onPause() {
        Registro.dejarDeObservar(cambios);
        super.onPause();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        atenderEntrada();
    }

    private void atenderEntrada() {
        Intent intent = getIntent();
        String accion = intent.getAction();
        if (Intent.ACTION_SEND.equals(accion) && "text/plain".equals(intent.getType())) {
            CharSequence compartido = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
            intent.setAction(null);
            intent.removeExtra(Intent.EXTRA_TEXT);
            if (compartido != null && compartido.length() > 0 && compartido.length() <= 12000) {
                importar(compartido.toString());
            } else {
                avisoModal("Texto no disponible", "Comparte un aviso bancario de hasta 12.000 caracteres.");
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
        if (privacidad().getBoolean("bloquear_capturas", false)) getWindow().addFlags(bandera);
        else getWindow().clearFlags(bandera);
    }

    private final class DialogoPrivado extends AlertDialog.Builder {
        DialogoPrivado() {
            super(Inicio.this);
        }

        @Override public AlertDialog create() {
            AlertDialog dialogo = super.create();
            if (privacidad().getBoolean("bloquear_capturas", false) && dialogo.getWindow() != null) {
                dialogo.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
            }
            return dialogo;
        }
    }

    private void ajustarPrivacidad() {
        android.content.SharedPreferences datos = privacidad();
        String[] opciones = {"Ocultar montos al consultar", "Bloquear capturas y vista en recientes"};
        String[] claves = {"ocultar_montos", "bloquear_capturas"};
        boolean[] marcadas = {datos.getBoolean(claves[0], false), datos.getBoolean(claves[1], false)};
        new DialogoPrivado().setTitle("Privacidad visual")
            .setMultiChoiceItems(opciones, marcadas, (d, indice, elegido) -> marcadas[indice] = elegido)
            .setNegativeButton("Cancelar", null).setPositiveButton("Guardar", (d, w) -> {
                datos.edit().putBoolean(claves[0], marcadas[0]).putBoolean(claves[1], marcadas[1]).apply();
                aplicarPrivacidad();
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

    @Override protected void onSaveInstanceState(Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putString("filtroBanco", filtroBanco);
        estado.putInt("filtroTipo", filtroTipo);
        estado.putString("mesSeleccionado", mesSeleccionado.toString());
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == REQ_CARPETA_RESPALDO) {
            try {
                int permisos = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                if ((permisos & Intent.FLAG_GRANT_WRITE_URI_PERMISSION) == 0) {
                    avisoModal("Carpeta de solo lectura", "Elige una carpeta donde se puedan guardar archivos.");
                    return;
                }
                getContentResolver().takePersistableUriPermission(uri, permisos);
                RespaldoSemanal.datos(this).edit().putString("carpeta", uri.toString())
                    .remove("ultimo").remove("error").apply();
                programarCopiaAhora();
            } catch (SecurityException error) {
                avisoModal("No se pudo guardar la carpeta", "Elige otra carpeta del teléfono.");
            }
        } else if (requestCode == REQ_EXPORTAR_SQLITE) {
            try {
                Respaldo.exportarSqlite(this, uri);
                avisoModal("Respaldo SQLite guardado",
                    "La copia de seguridad se exportó y verificó correctamente.");
            } catch (IOException | android.database.sqlite.SQLiteException | IllegalStateException | SecurityException error) {
                avisoModal("No se pudo exportar", error.getMessage());
            }
        } else if (requestCode == REQ_EXPORTAR_CSV) {
            try {
                Respaldo.exportarCsv(this, uri);
                avisoModal("CSV exportado",
                    "Los movimientos se exportaron listos para abrir en hojas de cálculo.");
            } catch (IOException | android.database.sqlite.SQLiteException | IllegalStateException | SecurityException error) {
                avisoModal("No se pudo exportar CSV", error.getMessage());
            }
        } else if (requestCode == REQ_RESTAURAR_SQLITE) {
            new DialogoPrivado()
                .setTitle("Confirmar restauración")
                .setMessage("Se validará la integridad del archivo y se reemplazarán los datos actuales de este teléfono. ¿Deseas continuar?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Restaurar", (d, w) -> {
                    try {
                        Respaldo.restaurarSqlite(this, uri);
                        avisoModal("Respaldo restaurado",
                            "La base de datos pasó todas las comprobaciones y quedó activa.");
                    } catch (IOException | android.database.sqlite.SQLiteException | IllegalStateException | SecurityException error) {
                        avisoModal("Respaldo rechazado", error.getMessage());
                    }
                }).show();
        }
    }

    private void avisoModal(String titulo, String mensaje) {
        new DialogoPrivado()
            .setTitle(titulo)
            .setMessage(mensaje)
            .setPositiveButton("Aceptar", null)
            .show();
    }

    private void mostrar() {
        contenido.removeAllViews();
        JSONArray lista = Registro.listaMes(this, mesSeleccionado);
        Registro.ResumenMensual resumenMes = Registro.resumenMensual(this, mesSeleccionado);

        TreeSet<String> entidades = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        ArrayList<JSONObject> visibles = new ArrayList<>();
        for (int i = 0; i < lista.length(); i++) {
            JSONObject item = lista.optJSONObject(i);
            for (String campo : new String[]{"banco", "bancoOrigen", "bancoDestino", "bancoReportante"}) {
                String entidad = item.optString(campo);
                if (!entidad.isEmpty()) entidades.add(entidad);
            }
            if (!filtroBanco.isEmpty() && !incluyeBanco(item, filtroBanco)) continue;
            boolean ingreso = item.optBoolean("ingreso");
            boolean pendiente = !"completo".equals(item.optString("estado"));
            if ((filtroTipo == 1 && !ingreso)
                    || (filtroTipo == 2 && !"gasto".equals(item.optString("tipo")))
                    || (filtroTipo == 3 && !pendiente)) continue;
            visibles.add(item);
        }

        if (!filtroBanco.isEmpty() && !entidades.contains(filtroBanco)) {
            filtroBanco = "";
            mostrar();
            return;
        }

        LinearLayout encabezado = fila(contenido);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        encabezado.addView(logo, new LinearLayout.LayoutParams(dp(42), dp(42)));
        LinearLayout titulo = columna(encabezado);
        titulo.setPadding(dp(9), 0, 0, 0);
        texto(titulo, getString(R.string.nombre_app), 23, TINTA, true);
        encabezado.addView(accion("Reportes", false, () -> mostrarReportes(mesSeleccionado)));
        Button btnAjustes = accion("Ajustes", false, this::ajustes);
        LinearLayout.LayoutParams margenAjustes = new LinearLayout.LayoutParams(-2, -2);
        margenAjustes.setMargins(dp(6), 0, 0, 0);
        encabezado.addView(btnAjustes, margenAjustes);
        encabezado.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout resumen = bloque(0xff153a35);
        LinearLayout cabeceraMes = fila(resumen);
        LinearLayout tituloBalance = columna(cabeceraMes);
        String nombreMes = mesSeleccionado.format(DateTimeFormatter.ofPattern("MMMM uuuu", COLOMBIA));
        texto(tituloBalance, "Balance del mes · " + nombreMes, 15, 0xffbfe5d7, false);
        cabeceraMes.addView(accion("‹", false, () -> {
            mesSeleccionado = mesSeleccionado.minusMonths(1);
            mostrar();
        }));
        Button siguienteMes = accion("›", false, () -> {
            mesSeleccionado = mesSeleccionado.plusMonths(1);
            mostrar();
        });
        LinearLayout.LayoutParams margenMes = new LinearLayout.LayoutParams(-2, -2);
        margenMes.setMargins(dp(6), 0, 0, 0);
        cabeceraMes.addView(siguienteMes, margenMes);

        texto(resumen, dinero(BigDecimal.valueOf(resumenMes.balanceCent, 2)), 35, Color.WHITE, true);
        boolean discreto = privacidad().getBoolean("ocultar_montos", false);
        resumen.addView(accion(discreto ? "Mostrar montos" : "Ocultar montos", false, () -> {
            privacidad().edit().putBoolean("ocultar_montos", !discreto).apply();
            mostrar();
        }));
        LinearLayout totales = fila(resumen);
        LinearLayout entrada = columna(totales);
        texto(entrada, "Ingresos", 14, 0xffbfe5d7, false);
        texto(entrada, dinero(BigDecimal.valueOf(resumenMes.ingresosCent, 2)), 18, Color.WHITE, true);
        LinearLayout salida = columna(totales);
        texto(salida, "Gastos", 14, 0xffffd4d7, false);
        texto(salida, dinero(BigDecimal.valueOf(resumenMes.gastosCent, 2)), 18, Color.WHITE, true);

        LinearLayout acciones = fila(contenido);
        acciones.addView(accion("Añadir movimiento", true, this::nuevo),
            new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams separacion = new LinearLayout.LayoutParams(0, -2, 1);
        separacion.setMargins(dp(8), 0, 0, 0);
        acciones.addView(accion("Importar aviso", false, () -> importar("")), separacion);

        LinearLayout.LayoutParams margenFondos = new LinearLayout.LayoutParams(-1, -2);
        margenFondos.topMargin = dp(8);
        LinearLayout accesos = fila(contenido);
        margenFondos.width = 0;
        margenFondos.weight = 1;
        accesos.addView(accion("Mis fondos", false, this::mostrarPatrimonio), margenFondos);
        LinearLayout.LayoutParams margenCompromisos = new LinearLayout.LayoutParams(0, -2, 1);
        margenCompromisos.setMargins(dp(8), dp(8), 0, 0);
        accesos.addView(accion("Compromisos", false, this::mostrarCompromisos), margenCompromisos);

        if (resumenMes.pendientes > 0) {
            String etiquetaPendientes = resumenMes.pendientes == 1
                ? "1 movimiento pendiente de confirmar"
                : resumenMes.pendientes + " movimientos pendientes de confirmar";
            Button btnPendientes = accion(etiquetaPendientes, false, () -> {
                filtroBanco = "";
                cambiarTipo(3);
            });
            LinearLayout.LayoutParams margenPend = new LinearLayout.LayoutParams(-1, -2);
            margenPend.topMargin = dp(8);
            contenido.addView(btnPendientes, margenPend);
        }

        texto(contenido, "Actividad", 24, TINTA, true);
        LinearLayout filtros = fila(contenido);
        filtros.addView(accion(filtroBanco.isEmpty() ? "Todas las cuentas ▾" : filtroBanco + " ▾",
            false, () -> elegirBanco(entidades)), new LinearLayout.LayoutParams(0, -2, 3));
        LinearLayout.LayoutParams anchoTipo = new LinearLayout.LayoutParams(0, -2, 2);
        anchoTipo.setMargins(dp(8), 0, 0, 0);
        filtros.addView(accion(TIPOS[filtroTipo] + " ▾", false, this::elegirTipo), anchoTipo);

        if (visibles.isEmpty()) {
            LinearLayout vacio = bloque(Color.WHITE);
            texto(vacio, lista.length() == 0 ? "Sin movimientos en " + nombreMes
                : "Sin resultados para estos filtros", 17, TINTA, true);
            texto(vacio, "Registra un movimiento manual, pega un aviso o cambia de mes.", 14, GRIS, false);
            return;
        }
        DateTimeFormatter formatoDia = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' uuuu", COLOMBIA);
        String diaAnterior = "";
        for (JSONObject item : visibles) {
            String dia = LocalDate.parse(item.optString("fechaCivil")).format(formatoDia);
            if (!dia.equals(diaAnterior)) texto(contenido, dia, 14, GRIS, true);
            diaAnterior = dia;
            movimiento(item);
        }
    }

    private void mostrarReportes(YearMonth mesReporte) {
        LinearLayout caja = campos();
        Registro.ResumenMensual resumen = Registro.resumenMensual(this, mesReporte);
        ArrayList<Registro.GastoCategoria> categorias = Registro.gastosPorCategoria(this, mesReporte);
        String nombreMes = mesReporte.format(DateTimeFormatter.ofPattern("MMMM uuuu", COLOMBIA));

        LinearLayout nav = fila(caja);
        LinearLayout tituloMes = columna(nav);
        texto(tituloMes, nombreMes.substring(0, 1).toUpperCase(COLOMBIA) + nombreMes.substring(1),
            19, TINTA, true);
        nav.addView(accion("‹", false, () -> mostrarReportes(mesReporte.minusMonths(1))));
        Button btnSig = accion("›", false, () -> mostrarReportes(mesReporte.plusMonths(1)));
        LinearLayout.LayoutParams mSig = new LinearLayout.LayoutParams(-2, -2);
        mSig.setMargins(dp(6), 0, 0, 0);
        nav.addView(btnSig, mSig);

        LinearLayout tarjetaResumen = new LinearLayout(this);
        tarjetaResumen.setOrientation(LinearLayout.VERTICAL);
        tarjetaResumen.setPadding(dp(14), dp(10), dp(14), dp(10));
        tarjetaResumen.setBackground(fondo(0xffe7ede5, 14));
        LinearLayout.LayoutParams mCard = new LinearLayout.LayoutParams(-1, -2);
        mCard.topMargin = dp(8);
        mCard.bottomMargin = dp(10);
        caja.addView(tarjetaResumen, mCard);

        texto(tarjetaResumen, "Ingresos confirmados: "
            + dinero(BigDecimal.valueOf(resumen.ingresosCent, 2)), 14, VERDE, true);
        texto(tarjetaResumen, "Gastos confirmados: "
            + dinero(BigDecimal.valueOf(resumen.gastosCent, 2)), 14, ROJO, true);
        texto(tarjetaResumen, "Balance del mes: "
            + dinero(BigDecimal.valueOf(resumen.balanceCent, 2)), 16, TINTA, true);

        if (resumen.pendientes > 0) {
            texto(caja, "Nota: Hay " + resumen.pendientes
                + " movimiento(s) pendiente(s) de confirmar que no se incluyen en estas cifras.",
                13, ROJO, true);
        }

        texto(caja, "Gastos por categoría", 17, TINTA, true);
        if (privacidad().getBoolean("ocultar_montos", false)) {
            texto(caja, "El modo discreto oculta el desglose de gastos.", 14, GRIS, false);
        } else if (categorias.isEmpty() || resumen.gastosCent <= 0) {
            texto(caja, "No hay gastos confirmados registrados en este mes.", 14, GRIS, false);
        } else {
            long mayor = categorias.get(0).totalCent;
            for (Registro.GastoCategoria cat : categorias) {
                int porcentaje = (int) Math.round((cat.totalCent * 100.0) / resumen.gastosCent);
                LinearLayout filaCat = fila(caja);
                LinearLayout colNombre = columna(filaCat);
                texto(colNombre, cat.categoria + " (" + porcentaje + "%)", 14, TINTA, true);
                texto(filaCat, dinero(BigDecimal.valueOf(cat.totalCent, 2)), 14, GRIS, true);

                LinearLayout pista = new LinearLayout(this);
                pista.setBackground(fondo(0xffe7ede5, 6));
                LinearLayout.LayoutParams lpPista = new LinearLayout.LayoutParams(-1, dp(10));
                lpPista.bottomMargin = dp(8);
                caja.addView(pista, lpPista);

                float proporcion = mayor > 0 ? Math.max(0.04f, (float) cat.totalCent / mayor) : 0f;
                View barra = new View(this);
                barra.setBackground(fondo(VERDE, 6));
                pista.addView(barra, new LinearLayout.LayoutParams(0, -1, proporcion));
                if (proporcion < 1f) {
                    View resto = new View(this);
                    pista.addView(resto, new LinearLayout.LayoutParams(0, -1, 1f - proporcion));
                }
            }
        }

        ScrollView scroll = new ScrollView(this);
        scroll.addView(caja);
        AlertDialog.Builder dlg = new DialogoPrivado()
            .setTitle("Reporte mensual")
            .setView(scroll)
            .setPositiveButton("Cerrar", null);
        if (resumen.pendientes > 0) {
            dlg.setNeutralButton("Ver pendientes", (d, w) -> {
                mesSeleccionado = mesReporte;
                cambiarTipo(3);
            });
        }
        dlg.show();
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
                mostrar();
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
        mostrar();
    }

    private static String tipoVisible(JSONObject item) {
        switch (item.optString("tipo")) {
            case "transferencia": return "Transferencia";
            case "ingreso": return "Ingreso";
            default: return "Gasto";
        }
    }

    private static String estadoVisible(JSONObject item) {
        switch (item.optString("estado")) {
            case "completo": return "Completo";
            case "parcial": return "Parcial";
            default: return "Por confirmar";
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

    private void movimiento(JSONObject item) {
        String tipo = tipoVisible(item);
        boolean ingreso = "Ingreso".equals(tipo);
        boolean transferencia = "Transferencia".equals(tipo);
        LinearLayout tarjeta = bloque(Color.WHITE);
        tarjeta.setBackground(new RippleDrawable(ColorStateList.valueOf(0x180d6654), fondo(Color.WHITE, 19), null));
        LinearLayout linea = fila(tarjeta);
        LinearLayout detalle = columna(linea);
        texto(detalle, tipo + " · " + estadoVisible(item), 14, GRIS, true);
        texto(linea, (transferencia ? "" : ingreso ? "+" : "−")
            + dinero(new BigDecimal(item.optString("monto"))), 19,
            transferencia ? TINTA : ingreso ? VERDE : ROJO, true);
        texto(tarjeta, cuentaVisible(item, true) + " → " + cuentaVisible(item, false), 16, TINTA, true);
        String nota = item.optString("motivo");
        if (!nota.isEmpty()) texto(tarjeta, nota, 15, GRIS, false);
        tarjeta.setFocusable(true);
        tarjeta.setOnClickListener(v -> detalleMovimiento(item));
    }

    private void detalleMovimiento(JSONObject item) {
        LinearLayout ficha = campos();
        texto(ficha, dinero(new BigDecimal(item.optString("monto"))), 30, TINTA, true);
        texto(ficha, tipoVisible(item) + " · " + estadoVisible(item) + " · " + item.optString("fechaCivil"),
            14, GRIS, false);
        texto(ficha, "¿De dónde llegó?", 18, TINTA, true);
        texto(ficha, cuentaVisible(item, true), 16, GRIS, false);
        texto(ficha, "¿A dónde se fue?", 18, TINTA, true);
        texto(ficha, cuentaVisible(item, false), 16, GRIS, false);
        texto(ficha, "¿Por qué?", 18, TINTA, true);
        String motivo = item.optString("motivo");
        texto(ficha, motivo.isEmpty() ? "Motivo pendiente" : motivo, 16, GRIS, false);
        String origenRegistro = item.optString("origen");
        if (!origenRegistro.isEmpty() && !"Manual".equals(origenRegistro) && item.optLong("fecha") > 0) {
            String hora = java.time.Instant.ofEpochMilli(item.optLong("fecha")).atZone(Registro.BOGOTA)
                .format(DateTimeFormatter.ofPattern("HH:mm"));
            texto(ficha, "Aviso registrado a las " + hora, 14, GRIS, false);
        }
        String categoria = item.optString("categoria");
        if (!categoria.isEmpty()) texto(ficha, "Categoría · " + categoria, 14, GRIS, false);
        if (!item.isNull("comisionCent") && item.optLong("comisionCent") > 0) {
            texto(ficha, "Comisión asociada (gasto) · "
                + dinero(BigDecimal.valueOf(item.optLong("comisionCent"), 2)), 14, ROJO, false);
        }
        String medio = item.optString("medio");
        if (!medio.isEmpty()) texto(ficha, "Medio · " + medio, 14, GRIS, false);
        String emisor = item.optString("bancoReportante");
        String canal = item.optString("origen");
        if (!emisor.isEmpty()) texto(ficha, "Aviso de " + emisor, 14, GRIS, false);
        if (!canal.isEmpty() && !canal.equals(emisor)) texto(ficha, "Registro · " + canal, 14, GRIS, false);
        String gmf = item.optString("gmfEstado");
        if (!gmf.isEmpty()) {
            String estimacion = item.isNull("gmfCent") ? "Por confirmar"
                : dinero(BigDecimal.valueOf(item.optLong("gmfCent"), 2));
            texto(ficha, "4×1000 estimado · " + estimacion, 14, GRIS, false);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(ficha);
        AlertDialog.Builder constructor = new DialogoPrivado()
            .setTitle("Detalle del movimiento")
            .setView(scroll)
            .setNegativeButton("Cerrar", null)
            .setNeutralButton("Editar motivo / eliminar", (d, w) -> motivo(item));
        if (!"completo".equals(item.optString("estado")) && item.optString("transferenciaId").isEmpty()) {
            constructor.setPositiveButton("Completar", (d, w) -> pasoMonto(borradorDesde(item)));
        }
        AlertDialog ventana = constructor.create();
        if (!"transferencia".equals(item.optString("tipo")) && item.optString("transferenciaId").isEmpty()) {
            ficha.addView(accion("Duplicar para hoy", false, () -> {
                Borrador copia = borradorDesde(item);
                copia.idExistente = null;
                copia.fecha = LocalDate.now(Registro.BOGOTA);
                ventana.dismiss();
                pasoMonto(copia);
            }));
        }
        ventana.show();
    }

    private void mostrarPatrimonio() {
        Patrimonio patrimonio = Registro.patrimonio(this);
        LinearLayout ficha = campos();
        texto(ficha, "Total anotado", 14, GRIS, true);
        texto(ficha, dinero(BigDecimal.valueOf(patrimonio.totalVisible(), 2)), 30, TINTA, true);
        texto(ficha, "Personal · " + dinero(BigDecimal.valueOf(patrimonio.personal, 2)), 17, TINTA, false);
        texto(ficha, "Ahorros · " + dinero(BigDecimal.valueOf(patrimonio.ahorros, 2)), 17, TINTA, false);
        if (patrimonio.negocioActivo) {
            texto(ficha, "Negocio · " + dinero(BigDecimal.valueOf(patrimonio.negocio, 2)), 17, TINTA, false);
        }
        texto(ficha, "Anota lo que tienes hoy. Si ya anotaste una plata en ahorros, no la repitas en personal.",
            14, GRIS, false);
        new DialogoPrivado().setTitle("Mis fondos").setView(ficha)
            .setNegativeButton("Cerrar", null).setPositiveButton("Editar saldos", (d, w) -> editarPatrimonio(patrimonio))
            .show();
    }

    private void editarPatrimonio(Patrimonio anterior) {
        LinearLayout ficha = campos();
        texto(ficha, "Dinero personal", 14, TINTA, true);
        EditText personal = campo(ficha, "Pesos", valorEditable(anterior.personal), true);
        texto(ficha, "Ahorros", 14, TINTA, true);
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

    private void mostrarCompromisos() {
        LinearLayout ficha = campos();
        ArrayList<Compromiso> lista = Registro.compromisos(this);
        AlertDialog ventana = new DialogoPrivado().setTitle("Compromisos")
            .setView(envolver(ficha)).setNegativeButton("Cerrar", null)
            .setPositiveButton("Añadir compromiso", (d, w) -> editarCompromiso(null)).create();
        if (lista.isEmpty()) texto(ficha, "Anota una mensualidad o un pago en cuotas para ver qué te falta.",
            16, GRIS, false);
        for (Compromiso c : lista) {
            String estado = c.terminado() ? "Pagado" : c.plazoFijo()
                ? c.pagadas + " de " + c.cuotas + " cuotas pagadas" : "Mensual sin fecha final";
            ficha.addView(accion(c.nombre + " · " + estado, false, () -> {
                ventana.dismiss();
                detalleCompromiso(c);
            }));
        }
        ventana.show();
    }

    private ScrollView envolver(LinearLayout contenido) {
        ScrollView vista = new ScrollView(this);
        vista.addView(contenido);
        return vista;
    }

    private void detalleCompromiso(Compromiso c) {
        LinearLayout ficha = campos();
        texto(ficha, "Cuota mensual", 14, GRIS, true);
        texto(ficha, dinero(BigDecimal.valueOf(c.cuotaCent, 2)), 28, TINTA, true);
        if (c.plazoFijo()) {
            texto(ficha, "Total pactado · " + dinero(BigDecimal.valueOf(c.totalCent(), 2)), 16, TINTA, true);
            texto(ficha, "Pendiente · " + dinero(BigDecimal.valueOf(c.pendienteCent(), 2)), 16, TINTA, false);
            texto(ficha, "Pagadas · " + c.pagadas + " de " + c.cuotas, 15, GRIS, false);
            texto(ficha, "Última cuota · " + c.ultima(), 15, GRIS, false);
        } else {
            texto(ficha, "Mensualidad sin plazo fijo · " + c.pagadas + " pagos anotados", 15, GRIS, false);
        }
        texto(ficha, c.terminado() ? "Compromiso completado" : "Próxima cuota · " + c.siguiente(),
            15, VERDE, true);
        AlertDialog.Builder detalle = new DialogoPrivado().setTitle(c.nombre).setView(envolver(ficha))
            .setNegativeButton("Volver", (d, w) -> mostrarCompromisos())
            .setNeutralButton("Editar", (d, w) -> editarCompromiso(c));
        if (!c.terminado() && c.pagadas < 600) detalle.setPositiveButton("Marcar pagada", (d, w) -> {
            Compromiso actualizado = c.cambiarPagadas(c.pagadas + 1);
            Registro.guardarCompromiso(this, actualizado);
            detalleCompromiso(actualizado);
        });
        detalle.show();
    }

    private void editarCompromiso(Compromiso existente) {
        LinearLayout ficha = campos();
        EditText nombre = campo(ficha, "Nombre, por ejemplo Plan estudiante", existente == null ? "" : existente.nombre, false);
        EditText valor = campo(ficha, "Cuota en pesos", existente == null ? "" : valorEditable(existente.cuotaCent), true);
        Spinner tipo = selector(ficha, "Tipo de cobro",
            java.util.Arrays.asList("Mensual sin plazo fijo", "Compromiso en cuotas"),
            existente != null && existente.plazoFijo() ? 1 : 0);
        EditText cuotas = campo(ficha, "Total de cuotas, por ejemplo 12",
            existente == null || !existente.plazoFijo() ? "" : Integer.toString(existente.cuotas), true);
        cuotas.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        EditText pagadas = campo(ficha, "Cuotas ya pagadas",
            existente == null ? "0" : Integer.toString(existente.pagadas), true);
        pagadas.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        tipo.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> padre, View v, int indice, long id) {
                cuotas.setVisibility(indice == 1 ? View.VISIBLE : View.GONE);
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> padre) {}
        });
        LocalDate[] primera = {existente == null ? LocalDate.now(Registro.BOGOTA) : existente.primera};
        Button fecha = accion("Primera cuota · " + primera[0], false, () -> {});
        fecha.setOnClickListener(v -> new DatePickerDialog(this, (p, anio, mes, dia) -> {
            primera[0] = LocalDate.of(anio, mes + 1, dia);
            fecha.setText("Primera cuota · " + primera[0]);
        }, primera[0].getYear(), primera[0].getMonthValue() - 1, primera[0].getDayOfMonth()).show());
        ficha.addView(fecha);
        AlertDialog.Builder constructor = new DialogoPrivado().setTitle("Compromiso mensual")
            .setView(envolver(ficha)).setNegativeButton("Cancelar", (d, w) -> mostrarCompromisos())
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
                int anotadas = Integer.parseInt(pagadas.getText().toString().trim());
                Compromiso c = new Compromiso(existente == null ? java.util.UUID.randomUUID().toString() : existente.id,
                    nombre.getText().toString(), cuota, primera[0], cantidad, anotadas);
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

    private void ajustes() {
        String[] opciones = {
            "Mis fondos",
            "Cuentas y categorías",
            "Respaldo y exportación (SQLite / CSV)",
            "Notificaciones",
            "Detalles de la app",
            "Apoyar el proyecto",
            "Actualizaciones",
            "Privacidad visual"
        };
        new DialogoPrivado().setTitle("Ajustes")
            .setItems(opciones, (dialogo, indice) -> {
                if (indice == 0) mostrarPatrimonio();
                else if (indice == 1) gestionarCatalogos();
                else if (indice == 2) menuRespaldo();
                else if (indice == 3) notificaciones();
                else if (indice == 4) detalles();
                else if (indice == 5) apoyarProyecto();
                else if (indice == 6) opcionesActualizaciones();
                else ajustarPrivacidad();
            }).setNegativeButton("Cerrar", null).show();
    }

    private void opcionesActualizaciones() {
        android.content.SharedPreferences datos = Actualizaciones.datos(this);
        String fuente = datos.getString("fuente", "");
        AlertDialog.Builder ventana = new DialogoPrivado().setTitle("Actualizaciones")
            .setMessage("Canal: " + ("review".equals(Actualizaciones.canal(this)) ? "Review" : "Estable")
                + (fuente.isEmpty() ? "\nConfigura la fuente HTTPS oficial de esta edición."
                    : "\nAndroid busca nuevas versiones a diario cuando tiene Internet."))
            .setNegativeButton("Cerrar", null)
            .setNeutralButton("Configurar fuente", (d, w) -> configurarActualizaciones(fuente));
        if (!fuente.isEmpty()) ventana.setPositiveButton("Buscar ahora", (d, w) -> buscarActualizacion(fuente));
        ventana.show();
    }

    private void configurarActualizaciones(String fuente) {
        EditText campo = new EditText(this);
        campo.setSingleLine();
        campo.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        campo.setHint("Dirección HTTPS del canal");
        campo.setText(fuente);
        AlertDialog ventana = dialogo("Fuente de actualizaciones", campo)
            .setPositiveButton("Guardar", null).show();
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String nueva = campo.getText().toString().trim();
            try {
                if (!nueva.isEmpty()) Actualizaciones.https(nueva);
            } catch (IllegalArgumentException error) {
                campo.setError("Escribe una dirección HTTPS válida");
                return;
            }
            Actualizaciones.datos(this).edit().putString("fuente", nueva).remove("avisada").apply();
            boolean programada = Actualizaciones.programar(this);
            ventana.dismiss();
            if (!nueva.isEmpty() && !programada) {
                avisoModal("Avisos pendientes", "Puedes consultar actualizaciones manualmente desde Ajustes.");
            } else if (!nueva.isEmpty() && Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 2);
            }
        });
    }

    private void buscarActualizacion(String fuente) {
        new Thread(() -> {
            try {
                Actualizaciones.Version version = Actualizaciones.consultar(getApplicationContext(), fuente);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (version == null) {
                        avisoModal("Estás al día", "Tu edición ya tiene la última versión publicada.");
                    } else {
                        new DialogoPrivado().setTitle("Versión " + version.nombre + " disponible")
                            .setNegativeButton("Cerrar", null)
                            .setPositiveButton("Abrir descarga", (d, w) -> {
                                try {
                                    startActivity(Actualizaciones.abrir(version));
                                } catch (android.content.ActivityNotFoundException error) {
                                    avisoModal("No se pudo abrir", "Necesitas un navegador para abrir la descarga.");
                                }
                            }).show();
                    }
                });
            } catch (Exception error) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        avisoModal("No se pudo consultar", "Revisa tu conexión y la fuente de esta edición.");
                    }
                });
            }
        }, "MiDinero-buscar-version").start();
    }

    private void menuRespaldo() {
        String[] opciones = {
            "Exportar respaldo SQLite (.sqlite)",
            "Restaurar respaldo SQLite (.sqlite)",
            "Exportar movimientos para hoja de cálculo (.csv)",
            "Copia semanal automática"
        };
        new DialogoPrivado().setTitle("Respaldo y portabilidad")
            .setItems(opciones, (d, i) -> {
                String fecha = LocalDate.now(Registro.BOGOTA).toString();
                if (i == 0) {
                    Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("application/octet-stream")
                        .putExtra(Intent.EXTRA_TITLE, "MiDinero-" + fecha + ".sqlite");
                    startActivityForResult(intent, REQ_EXPORTAR_SQLITE);
                } else if (i == 1) {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("*/*");
                    startActivityForResult(intent, REQ_RESTAURAR_SQLITE);
                } else if (i == 2) {
                    Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("text/csv")
                        .putExtra(Intent.EXTRA_TITLE, "MiDinero-" + fecha + ".csv");
                    startActivityForResult(intent, REQ_EXPORTAR_CSV);
                } else opcionesRespaldoSemanal();
            }).setNegativeButton("Cerrar", null).show();
    }

    private void opcionesRespaldoSemanal() {
        android.content.SharedPreferences datos = RespaldoSemanal.datos(this);
        boolean configurada = datos.contains("carpeta");
        long ultima = datos.getLong("ultimo", 0);
        String estado = !configurada ? "Elige una carpeta del teléfono para guardar una copia cada semana."
            : ultima == 0 ? "La primera copia aún está pendiente."
            : "Última copia: " + Registro.fechaCivil(ultima);
        if (configurada && datos.getBoolean("error", false)) {
            estado += "\nFalló el último intento. Revisa la carpeta o vuelve a intentarlo.";
        }
        AlertDialog.Builder dialogo = new DialogoPrivado().setTitle("Copia semanal automática")
            .setMessage(estado).setNegativeButton("Cerrar", null);
        if (configurada) {
            dialogo.setPositiveButton("Hacer copia ahora", (d, w) -> programarCopiaAhora());
            dialogo.setNeutralButton("Configurar", (d, w) -> new DialogoPrivado()
                .setTitle("Carpeta de copias")
                .setItems(new String[]{"Cambiar carpeta", "Desactivar copias semanales"}, (x, indice) -> {
                    if (indice == 0) elegirCarpetaRespaldos();
                    else RespaldoSemanal.desactivar(this);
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
        String[] opciones = {
            "Añadir cuenta",
            "Añadir categoría",
            "Renombrar categoría existente"
        };
        new DialogoPrivado().setTitle("Cuentas y categorías")
            .setItems(opciones, (d, i) -> {
                if (i == 0) dialogoNuevaCuenta();
                else if (i == 1) dialogoNuevaCategoria();
                else dialogoRenombrarCategoria();
            }).setNegativeButton("Cerrar", null).show();
    }

    private void dialogoNuevaCuenta() {
        LinearLayout caja = campos();
        ArrayList<Registro.Opcion> tipos = Registro.tiposCuenta(this);
        Spinner tipo = selector(caja, "Entidad y tipo de cuenta", tipos, 0);
        EditText nombre = campo(caja, "Alias (ej. Ahorros Principal, Tarjeta Débito)", "", false);
        new DialogoPrivado().setTitle("Nueva cuenta")
            .setView(caja)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Guardar", (d, w) -> {
                String alias = nombre.getText().toString().trim();
                if (alias.isEmpty() || tipos.isEmpty()) {
                    Toast.makeText(this, "Escribe un nombre para la cuenta", Toast.LENGTH_SHORT).show();
                    return;
                }
                Registro.crearCuenta(this, tipos.get(tipo.getSelectedItemPosition()).id, alias);
                Toast.makeText(this, "Cuenta añadida", Toast.LENGTH_SHORT).show();
            }).show();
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
        Spinner selectorCat = selector(caja, "Categoría a editar", categorias, 0);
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
        LinearLayout ficha = new LinearLayout(this);
        ficha.setOrientation(LinearLayout.VERTICAL);
        ficha.setPadding(dp(24), dp(12), dp(24), dp(8));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        ficha.addView(logo, new LinearLayout.LayoutParams(dp(56), dp(56)));
        texto(ficha, getString(R.string.nombre_app), 24, TINTA, true);
        texto(ficha, "Creada por Cristian David Burbano Sevillano", 16, TINTA, true);
        try {
            String version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            if (version != null) texto(ficha, "Versión " + version, 14, GRIS, false);
        } catch (PackageManager.NameNotFoundException error) {
            android.util.Log.w("MisMovimientos", "No se pudo leer la versión", error);
        }
        texto(ficha, "Registro personal de ingresos y gastos. Los movimientos se guardan localmente en tu teléfono.",
            15, GRIS, false);
        new DialogoPrivado().setTitle("Detalles de la app")
            .setView(ficha).setPositiveButton("Cerrar", null).show();
    }

    private void notificaciones() {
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

    private static final class Borrador {
        String idExistente;
        LocalDate fecha = LocalDate.now(Registro.BOGOTA);
        long monto;
        int tipo;
        int origen;
        int destino;
        int categoria;
        String origenIdInicial = "";
        String destinoIdInicial = "";
        String categoriaIdInicial = "";
        String motivo = "";
        String acumulado = "";
        String comision = "";
        boolean demo;
        boolean seguir;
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
        b.fecha = LocalDate.parse(item.optString("fechaCivil"));
        b.monto = new BigDecimal(item.optString("monto")).movePointRight(2).longValueExact();
        int idxTipo = Arrays.asList(TIPOS_REGISTRO).indexOf(item.optString("tipo"));
        b.tipo = Math.max(0, idxTipo);
        b.origenIdInicial = item.optString("cuentaOrigenId");
        b.destinoIdInicial = item.optString("cuentaDestinoId");
        b.categoriaIdInicial = item.optString("categoriaId");
        b.motivo = item.optString("motivo");
        if (!item.isNull("comisionCent") && item.optLong("comisionCent") > 0) {
            b.comision = BigDecimal.valueOf(item.optLong("comisionCent"), 2)
                .stripTrailingZeros().toPlainString();
        }
        return b;
    }

    private void nuevo() {
        pasoMonto(new Borrador());
    }

    private LinearLayout campos() {
        LinearLayout caja = new LinearLayout(this);
        caja.setOrientation(LinearLayout.VERTICAL);
        caja.setPadding(dp(22), dp(4), dp(22), dp(8));
        return caja;
    }

    private <T> Spinner selector(LinearLayout caja, String etiqueta, java.util.List<T> opciones, int seleccion) {
        texto(caja, etiqueta, 14, TINTA, true);
        Spinner spinner = new Spinner(this);
        spinner.setContentDescription(etiqueta);
        ArrayAdapter<T> adaptador = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, opciones);
        adaptador.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adaptador);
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
        LinearLayout caja = campos();
        Spinner tipo = selector(caja, "Tipo de movimiento",
            Arrays.asList("Gasto", "Ingreso", "Transferencia propia"), borrador.tipo);
        EditText monto = campo(caja, "Monto en pesos", borrador.monto == 0 ? ""
            : BigDecimal.valueOf(borrador.monto, 2).stripTrailingZeros().toPlainString(), true);
        monto.setHint("Monto o suma, ej. 12000 + 3500");
        monto.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        monto.setSingleLine();
        Button fecha = accion("Fecha · " + borrador.fecha, false, () -> {});
        fecha.setOnClickListener(v -> new DatePickerDialog(this,
            (picker, anio, mes, dia) -> {
                borrador.fecha = LocalDate.of(anio, mes + 1, dia);
                fecha.setText("Fecha · " + borrador.fecha);
            }, borrador.fecha.getYear(), borrador.fecha.getMonthValue() - 1, borrador.fecha.getDayOfMonth()).show());
        caja.addView(fecha);
        LinearLayout fechasRapidas = fila(caja);
        String[] dias = {"Hoy", "Ayer", "Antier"};
        for (int i = 0; i < dias.length; i++) {
            int resta = i;
            fechasRapidas.addView(accion(dias[i], false, () -> {
                borrador.fecha = LocalDate.now(Registro.BOGOTA).minusDays(resta);
                fecha.setText("Fecha · " + borrador.fecha);
            }), new LinearLayout.LayoutParams(0, -2, 1));
        }
        AlertDialog dialogo = new DialogoPrivado()
            .setTitle((borrador.idExistente == null ? "1 de 3" : "Completar · 1 de 3") + " · Monto y fecha")
            .setView(envolver(caja)).setNegativeButton("Cancelar", null).setPositiveButton("Siguiente", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Long centavos = MontoRapido.centavos(monto.getText().toString());
            if (centavos == null) {
                monto.setError("Escribe un monto positivo o una suma/resta válida");
                return;
            }
            borrador.monto = centavos;
            borrador.tipo = tipo.getSelectedItemPosition();
            dialogo.dismiss();
            pasoCuentas(borrador);
        });
    }

    private void pasoCuentas(Borrador borrador) {
        LinearLayout caja = campos();
        ArrayList<Registro.Opcion> cuentas = Registro.cuentas(this);
        cuentas.add(0, new Registro.Opcion(null, "Por identificar o cuenta externa"));
        if (!borrador.origenIdInicial.isEmpty()) {
            borrador.origen = indiceOpcion(cuentas, borrador.origenIdInicial);
            borrador.origenIdInicial = "";
        }
        if (!borrador.destinoIdInicial.isEmpty()) {
            borrador.destino = indiceOpcion(cuentas, borrador.destinoIdInicial);
            borrador.destinoIdInicial = "";
        }
        Spinner origen = selector(caja, "Cuenta origen", cuentas, borrador.origen);
        Spinner destino = selector(caja, "Cuenta destino", cuentas, borrador.destino);
        AlertDialog dialogo = new DialogoPrivado().setTitle("2 de 3 · Cuentas")
            .setView(caja).setNegativeButton("Atrás", (d, w) -> {
                borrador.origen = origen.getSelectedItemPosition();
                borrador.destino = destino.getSelectedItemPosition();
                pasoMonto(borrador);
            }).setPositiveButton("Siguiente", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            borrador.origen = origen.getSelectedItemPosition();
            borrador.destino = destino.getSelectedItemPosition();
            if (borrador.origen > 0 && borrador.origen == borrador.destino) {
                Toast.makeText(this, "Elige dos cuentas distintas", Toast.LENGTH_SHORT).show();
                return;
            }
            dialogo.dismiss();
            pasoMotivo(borrador, cuentas.get(borrador.origen), cuentas.get(borrador.destino));
        });
    }

    private void pasoMotivo(Borrador borrador, Registro.Opcion origen, Registro.Opcion destino) {
        LinearLayout caja = campos();
        ArrayList<Registro.Opcion> categorias = Registro.categorias(this);
        categorias.add(0, new Registro.Opcion(null, "Sin categoría"));
        if (!borrador.categoriaIdInicial.isEmpty()) {
            borrador.categoria = indiceOpcion(categorias, borrador.categoriaIdInicial);
            borrador.categoriaIdInicial = "";
        }
        Spinner categoria = selector(caja, "Categoría", categorias, borrador.categoria);
        EditText motivo = campo(caja, "Motivo del movimiento", borrador.motivo, false);

        boolean esTransferencia = borrador.tipo == 2;
        EditText comision = campo(caja, "Comisión del traslado en pesos (opcional)", borrador.comision, true);
        comision.setVisibility(esTransferencia ? View.VISIBLE : View.GONE);

        boolean evaluarGmf = borrador.tipo != 1;
        EditText acumulado = campo(caja, "Acumulado fiscal previo en pesos (opcional)", borrador.acumulado, true);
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
            borrador.categoria = categoria.getSelectedItemPosition();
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
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            leerCampos.run();
            long comisionCent = 0L;
            if (esTransferencia && !borrador.comision.isEmpty()) {
                Long leida = leerMonto(borrador.comision, true);
                if (leida == null) {
                    comision.setError("Escribe la comisión sin separador de miles");
                    return;
                }
                comisionCent = leida;
            }
            Long previo = evaluarGmf && !borrador.acumulado.isEmpty()
                ? leerMonto(borrador.acumulado, true) : null;
            if (evaluarGmf && !borrador.acumulado.isEmpty() && previo == null) {
                acumulado.setError("Escribe el acumulado sin separador de miles");
                return;
            }
            revisar(borrador, origen, destino, categorias.get(borrador.categoria),
                previo, comisionCent, dialogo);
        });
    }

    private void revisar(Borrador borrador, Registro.Opcion origen, Registro.Opcion destino,
                         Registro.Opcion categoria, Long previo, long comisionCent, AlertDialog paso) {
        String tipo = TIPOS_REGISTRO[borrador.tipo];
        String mensaje = dinero(BigDecimal.valueOf(borrador.monto, 2))
            + "\n" + origen.nombre + " → " + destino.nombre;
        if (comisionCent > 0) {
            mensaje += "\nComisión asociada (gasto): " + dinero(BigDecimal.valueOf(comisionCent, 2));
        }
        if (borrador.tipo != 1) {
            Registro.Simulacion simulacion = Registro.simular(this, borrador.fecha, borrador.monto,
                origen.id, previo, borrador.demo);
            Long impuesto = simulacion.resultado.impuestoCent;
            mensaje += "\n\n4×1000 estimado" + (borrador.demo ? " · DEMO" : "") + "\n";
            mensaje += impuesto == null ? "Por confirmar. Revisa la regla y el acumulado aplicables."
                : (simulacion.resultado.estado == co.registro.movimientos.fiscal.CalculadoraGmf.Estado.EXENTO
                    ? "Exento · " : "Gravado · ") + dinero(BigDecimal.valueOf(impuesto, 2));
            Long tope = simulacion.snapshot.getAsLong("tope_cent");
            if (tope != null) mensaje += "\nTope de la regla: " + dinero(BigDecimal.valueOf(tope, 2));
            if (simulacion.resultado.cercaDelTope) mensaje += "\nEste movimiento llega al 90 % del tope o lo supera.";
            if (borrador.demo) mensaje += "\nLos valores de demostración no se guardan como cálculo fiscal.";
        }
        boolean completo = !borrador.motivo.isEmpty() && categoria.id != null
            && (borrador.tipo == 1 || origen.id != null) && (borrador.tipo == 0 || destino.id != null);
        String[] opciones = {completo ? "Guardar completo" : "Guardar por confirmar", "Guardar borrador"};
        new DialogoPrivado().setTitle("Revisar movimiento").setMessage(mensaje)
            .setNegativeButton("Volver", null)
            .setNeutralButton(opciones[1], (d, w) -> guardarFormulario(borrador, tipo, origen, destino,
                categoria, previo, comisionCent, "parcial", paso))
            .setPositiveButton(opciones[0], (d, w) -> guardarFormulario(borrador, tipo, origen, destino,
                categoria, previo, comisionCent, completo ? "completo" : "por_confirmar", paso)).show();
    }

    private void guardarFormulario(Borrador borrador, String tipo, Registro.Opcion origen,
                                   Registro.Opcion destino, Registro.Opcion categoria, Long previo,
                                   long comisionCent, String estado, AlertDialog paso) {
        String id;
        try {
            id = persistirFormulario(borrador, tipo, origen, destino, categoria, previo, comisionCent, estado);
        } catch (android.database.sqlite.SQLiteException | IllegalStateException error) {
            avisoModal("No se pudo guardar", "Revisa el movimiento e inténtalo de nuevo.");
            return;
        }
        paso.dismiss();
        filtroBanco = "";
        filtroTipo = 0;
        mesSeleccionado = YearMonth.from(borrador.fecha);
        contenido.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM);
        if (borrador.seguir && borrador.idExistente == null) {
            Borrador siguiente = new Borrador();
            siguiente.tipo = borrador.tipo;
            siguiente.seguir = true;
            pasoMonto(siguiente);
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
                destino.id, categoria.id, borrador.motivo, estado, previo, comisionCent);
        }
        Registro.actualizarManual(this, borrador.idExistente, tipo, borrador.fecha, borrador.monto, origen.id,
            destino.id, categoria.id, borrador.motivo, estado, previo, comisionCent);
        return borrador.idExistente;
    }

    private void guardar(Movimiento movimiento, String canal) {
        filtroBanco = "";
        filtroTipo = 0;
        long ahora = System.currentTimeMillis();
        mesSeleccionado = YearMonth.from(Registro.fechaCivil(ahora));
        String id = Registro.guardar(this, movimiento, canal, "", ahora);
        getIntent().putExtra("movimiento", id);
        abrirMotivo();
    }

    private void importar(String borrador) {
        EditText entrada = new EditText(this);
        entrada.setHint("Ej. BBVA: recibiste $55.000 en tu cuenta");
        entrada.setText(borrador);
        dialogo("Importar texto de un aviso", entrada)
            .setPositiveButton("Revisar", (d, w) -> {
                Movimiento movimiento = Movimiento.leer(entrada.getText().toString(), "");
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
                    .setPositiveButton("Guardar", (x, y) -> guardar(movimiento, "Texto pegado")).show();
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

    private void motivo(JSONObject item) {
        boolean ingreso = item.optBoolean("ingreso");
        String id = item.optString("id");
        EditText entrada = new EditText(this);
        entrada.setHint(ingreso ? "Ej. Pago de un cliente" : "Ej. Mercado");
        entrada.setText(item.optString("motivo"));
        dialogo(ingreso ? "¿De dónde salió este ingreso?" : "¿En qué gastaste?", entrada)
            .setNeutralButton("Eliminar", (d, w) -> new DialogoPrivado()
                .setTitle("¿Eliminar este movimiento?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (x, y) -> Registro.editar(this, id, "", true)).show())
            .setPositiveButton("Guardar", (d, w) -> Registro.editar(this, id, entrada.getText().toString().trim(), false))
            .show();
    }

    private AlertDialog.Builder dialogo(String titulo, EditText entrada) {
        LinearLayout caja = new LinearLayout(this);
        caja.setPadding(dp(20), dp(4), dp(20), dp(4));
        caja.addView(entrada, new LinearLayout.LayoutParams(-1, -2));
        return new DialogoPrivado().setTitle(titulo).setView(caja).setNegativeButton("Cancelar", null);
    }

    private LinearLayout bloque(int color) {
        LinearLayout caja = new LinearLayout(this);
        caja.setOrientation(LinearLayout.VERTICAL);
        caja.setPadding(dp(16), dp(12), dp(16), dp(12));
        caja.setBackground(fondo(color, 19));
        LinearLayout.LayoutParams espacio = new LinearLayout.LayoutParams(-1, -2);
        espacio.topMargin = dp(10);
        espacio.bottomMargin = dp(5);
        contenido.addView(caja, espacio);
        return caja;
    }

    private void texto(LinearLayout caja, String valor, int tamano, int color, boolean negrita) {
        TextView texto = new TextView(this);
        texto.setText(valor);
        texto.setTextSize(tamano);
        texto.setTextColor(color);
        texto.setPadding(0, dp(4), 0, dp(4));
        if (negrita) texto.setTypeface(null, Typeface.BOLD);
        caja.addView(texto);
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
        boton.setTextColor(principal ? Color.WHITE : TINTA);
        boton.setBackground(new RippleDrawable(ColorStateList.valueOf(0x257caa98),
            fondo(principal ? VERDE : 0xffe7ede5, 15), null));
        boton.setMinHeight(dp(48));
        boton.setMinimumWidth(0);
        boton.setMinWidth(0);
        boton.setPadding(dp(10), dp(6), dp(10), dp(6));
        boton.setOnClickListener(v -> accion.run());
        return boton;
    }

    private int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }

    private String dinero(BigDecimal monto) {
        if (privacidad().getBoolean("ocultar_montos", false)) return "••••";
        NumberFormat formato = NumberFormat.getNumberInstance(COLOMBIA);
        formato.setMinimumFractionDigits(monto.stripTrailingZeros().scale() > 0 ? 2 : 0);
        formato.setMaximumFractionDigits(2);
        return (monto.signum() < 0 ? "−" : "") + "$" + formato.format(monto.abs());
    }
}

