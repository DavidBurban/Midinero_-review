package co.registro.movimientos;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

public final class WidgetsFinanzas {
    static final String ACCION = "co.registro.movimientos.ABRIR_WIDGET";
    static final String REPORTES = "reportes";
    static final String PRESUPUESTOS = "presupuestos";
    private static final Locale COLOMBIA = Locale.forLanguageTag("es-CO");
    private static final DateTimeFormatter PERIODO = DateTimeFormatter.ofPattern("MMMM uuuu", COLOMBIA);
    private static final Executor HILO = Executors.newSingleThreadExecutor();
    private static final AtomicBoolean PROGRAMADA = new AtomicBoolean();

    private static final Object LOTE = new Object();
    private static final RefrescoOpcional<Tipo> IDS_LOTE = new RefrescoOpcional<>();
    private static final java.util.ArrayList<android.content.BroadcastReceiver.PendingResult> FIN_LOTE
        = new java.util.ArrayList<>();
    private static boolean esperandoLote;

    private static void agruparOpcional(Context contexto, Tipo tipo, int[] ids,
            android.content.BroadcastReceiver.PendingResult pendiente) {
        Context app = contexto.getApplicationContext();
        synchronized (LOTE) {
            IDS_LOTE.agregar(tipo, ids);
            if (pendiente != null) FIN_LOTE.add(pendiente);
            if (esperandoLote) return;
            esperandoLote = true;
        }
        Runnable iniciar = () -> {
            java.util.Map<Tipo, int[]> lotes;
            java.util.ArrayList<android.content.BroadcastReceiver.PendingResult> finales;
            synchronized (LOTE) {
                esperandoLote = false;
                lotes = IDS_LOTE.tomar();
                finales = new java.util.ArrayList<>(FIN_LOTE);
                FIN_LOTE.clear();
            }
            HILO.execute(() -> {
                try {
                    AppWidgetManager gestor = AppWidgetManager.getInstance(app);
                    if (gestor != null) for (java.util.Map.Entry<Tipo, int[]> lote : lotes.entrySet()) {
                        try { publicar(app, gestor, lote.getKey(), lote.getValue()); }
                        catch (RuntimeException error) {
                            android.util.Log.w("MiDinero", "No se pudo refrescar un widget", error);
                        }
                    }
                } finally {
                    for (android.content.BroadcastReceiver.PendingResult finalizado : finales) finalizado.finish();
                }
            });
        };
        if (!new android.os.Handler(app.getMainLooper()).postDelayed(iniciar, 250L)) iniciar.run();
    }

    private WidgetsFinanzas() {}

    public static final class Balance extends Widget {
        public Balance() { super(Tipo.BALANCE); }
    }

    public static final class Categorias extends Widget {
        public Categorias() { super(Tipo.CATEGORIAS); }
    }

    public static final class Presupuesto extends Widget {
        public Presupuesto() { super(Tipo.PRESUPUESTO); }
    }

    public static final class Limites extends Widget {
        public Limites() { super(Tipo.LIMITES); }
    }

    enum Tipo {
        BALANCE(R.string.widget_balance_titulo, "", Balance.class),
        CATEGORIAS(R.string.widget_categorias_titulo, REPORTES, Categorias.class),
        PRESUPUESTO(R.string.widget_presupuesto_titulo, PRESUPUESTOS, Presupuesto.class),
        LIMITES(R.string.widget_limites_titulo, PRESUPUESTOS, Limites.class);

        final int titulo;
        final String destino;
        final Class<? extends Widget> proveedor;

        Tipo(int titulo, String destino, Class<? extends Widget> proveedor) {
            this.titulo = titulo;
            this.destino = destino;
            this.proveedor = proveedor;
        }
    }

    public abstract static class Widget extends AppWidgetProvider {
        private final Tipo tipo;

        Widget(Tipo tipo) { this.tipo = tipo; }

        @Override public void onUpdate(Context contexto, AppWidgetManager gestor, int[] ids) {
            PendingResult pendiente = goAsync();
            if (CanalApp.esPruebas(contexto)) {
                agruparOpcional(contexto, tipo, ids, pendiente);
                return;
            }
            HILO.execute(() -> {
                try {
                    publicar(contexto, gestor, tipo, ids);
                } finally {
                    if (pendiente != null) pendiente.finish();
                }
            });
        }

        @Override public void onAppWidgetOptionsChanged(Context contexto, AppWidgetManager gestor, int id,
                                                        Bundle opciones) {
            onUpdate(contexto, gestor, new int[]{id});
        }
    }

    static void actualizar(Context contexto) {
        Context app = contexto.getApplicationContext();
        if (!CanalApp.esReview(app) || !PROGRAMADA.compareAndSet(false, true)) return;
        HILO.execute(() -> {
            PROGRAMADA.set(false);
            AppWidgetManager gestor = AppWidgetManager.getInstance(app);
            if (gestor == null) return;
            for (Tipo tipo : Tipo.values()) {
                int[] ids = gestor.getAppWidgetIds(new ComponentName(app, tipo.proveedor));
                publicar(app, gestor, tipo, ids);
            }
        });
    }

    private static void publicar(Context contexto, AppWidgetManager gestor, Tipo tipo, int[] ids) {
        if (ids.length == 0) return;
        YearMonth mes = YearMonth.now(Registro.BOGOTA);
        for (int id : ids) {
            Bundle opciones = gestor.getAppWidgetOptions(id);
            try {
                gestor.updateAppWidget(id, construir(contexto, tipo, mes,
                    opciones.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)));
            } catch (RuntimeException error) {
                android.util.Log.w("MiDinero", "No se pudo actualizar un widget", error);
                RemoteViews vista = base(contexto, tipo, mes);
                fila(vista, contexto, "Abre Mi Dinero para actualizar", "");
                gestor.updateAppWidget(id, vista);
            }
        }
    }

    static RemoteViews construir(Context contexto, Tipo tipo, YearMonth mes, int altoDp) {
        RemoteViews vista = base(contexto, tipo, mes);
        SharedPreferences privacidad = contexto.getSharedPreferences("privacidad_visual", Context.MODE_PRIVATE);
        if (privacidad.getBoolean("ocultar_montos", false) || privacidad.getBoolean("bloquear_capturas", false)) {
            fila(vista, contexto, "Montos ocultos", "");
            return vista;
        }
        if (!Inicio.cuentasOcultas(contexto).isEmpty()) {
            fila(vista, contexto, "Montos ocultos por privacidad de cuentas", "");
            return vista;
        }
        int espacio = Math.max(2, Math.min(5, (altoDp - 62) / 20));
        switch (tipo) {
            case BALANCE:
                Registro.ResumenMensual resumen = Registro.resumenMensual(contexto, mes, CatalogoLocal.COP);
                valor(vista, dinero(resumen.balanceCent));
                fila(vista, contexto, "Ingresos", dinero(resumen.ingresosCent));
                fila(vista, contexto, "Gastos", dinero(resumen.gastosCent));
                break;
            case CATEGORIAS:
                List<Registro.GastoCategoria> categorias = Registro.gastosPorCategoria(contexto, mes, CatalogoLocal.COP);
                if (categorias.isEmpty()) fila(vista, contexto, "Sin gastos confirmados", "");
                for (int i = 0; i < Math.min(espacio, categorias.size()); i++) {
                    Registro.GastoCategoria categoria = categorias.get(i);
                    fila(vista, contexto, categoria.categoria, dinero(categoria.totalCent));
                }
                break;
            case PRESUPUESTO:
            case LIMITES:
                List<Registro.Presupuesto> presupuestos = Registro.presupuestos(contexto, mes);
                if (presupuestos.isEmpty()) fila(vista, contexto, "Añade un presupuesto", "");
                else if (tipo == Tipo.PRESUPUESTO) resumenPresupuesto(vista, contexto, presupuestos);
                else for (int i = 0; i < Math.min(espacio, presupuestos.size()); i++) {
                    Registro.Presupuesto presupuesto = presupuestos.get(i);
                    fila(vista, contexto, presupuesto.categoria,
                        Math.round(presupuesto.gastado * 100d / presupuesto.limite) + " %");
                }
                break;
        }
        return vista;
    }

    private static void resumenPresupuesto(RemoteViews vista, Context contexto, List<Registro.Presupuesto> presupuestos) {
        long total = 0, gastado = 0;
        for (Registro.Presupuesto presupuesto : presupuestos) {
            total += presupuesto.limite;
            gastado += presupuesto.gastado;
        }
        long restante = total - gastado;
        valor(vista, dinero(Math.abs(restante)));
        fila(vista, contexto, restante < 0 ? "Por encima del presupuesto" : "Disponible del presupuesto", "");
        vista.setViewVisibility(R.id.widget_avance, View.VISIBLE);
        vista.setProgressBar(R.id.widget_avance, 100, (int) Math.min(100, Math.round(gastado * 100d / total)), false);
    }

    private static RemoteViews base(Context contexto, Tipo tipo, YearMonth mes) {
        RemoteViews vista = new RemoteViews(contexto.getPackageName(), R.layout.widget_finanzas);
        vista.setTextViewText(R.id.widget_titulo, contexto.getString(tipo.titulo));
        vista.setTextViewText(R.id.widget_periodo, mes.format(PERIODO) + " · COP");
        vista.removeAllViews(R.id.widget_filas);
        Intent abrir = new Intent(contexto, Inicio.class).setAction(ACCION)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra("widget", tipo.destino);
        vista.setOnClickPendingIntent(R.id.widget_finanzas, PendingIntent.getActivity(contexto, tipo.ordinal(), abrir,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        return vista;
    }

    private static void valor(RemoteViews vista, String importe) {
        vista.setViewVisibility(R.id.widget_valor, View.VISIBLE);
        vista.setTextViewText(R.id.widget_valor, importe);
    }

    private static void fila(RemoteViews vista, Context contexto, String nombre, String importe) {
        RemoteViews fila = new RemoteViews(contexto.getPackageName(), R.layout.widget_finanzas_fila);
        fila.setTextViewText(R.id.widget_fila_nombre, nombre);
        fila.setTextViewText(R.id.widget_fila_valor, importe);
        vista.addView(R.id.widget_filas, fila);
    }

    private static String dinero(long centavos) {
        BigDecimal monto = BigDecimal.valueOf(centavos, 2);
        NumberFormat formato = NumberFormat.getNumberInstance(COLOMBIA);
        formato.setMinimumFractionDigits(monto.stripTrailingZeros().scale() > 0 ? 2 : 0);
        formato.setMaximumFractionDigits(2);
        return (centavos < 0 ? "−$" : "$") + formato.format(monto.abs());
    }
}
