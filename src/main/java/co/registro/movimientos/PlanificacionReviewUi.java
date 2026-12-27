package co.registro.movimientos;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Button;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

final class PlanificacionReviewUi {
    private static final Locale COLOMBIA = new Locale("es", "CO");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("d MMM uuuu", COLOMBIA);
    private static final DateTimeFormatter MES = DateTimeFormatter.ofPattern("MMMM uuuu", COLOMBIA);
    private final Activity app;
    private final Supplier<AlertDialog.Builder> dialogos;
    private final BiFunction<Long, String, String> monto;
    private final BooleanSupplier discreto;
    private final String monedaCop = "COP";
    private final int tinta;
    private final int acento;
    private final int fondoBoton;
    private final LocalDate inicio;
    private final PeriodoPresupuesto periodo;

    PlanificacionReviewUi(Activity app, Supplier<AlertDialog.Builder> dialogos,
                           BiFunction<Long, String, String> monto, BooleanSupplier discreto,
                           int tinta, int acento, int fondoBoton, PeriodoPresupuesto periodo, LocalDate inicio) {
        this.app = app;
        this.dialogos = dialogos;
        this.monto = monto;
        this.discreto = discreto;
        this.tinta = tinta;
        this.acento = acento;
        this.fondoBoton = fondoBoton;
        this.periodo = periodo;
        this.inicio = inicio;
    }

    static String resumenRitmo(long gastado, long limite, LocalDate inicio, LocalDate siguiente, LocalDate hoy) {
        PlanificacionReview.Ritmo r = PlanificacionReview.ritmo(gastado, limite, inicio, siguiente, hoy);
        NumberFormat fmt = NumberFormat.getPercentInstance(COLOMBIA);
        fmt.setMaximumFractionDigits(1);
        return fmt.format(r.gasto) + " gastado · " + fmt.format(r.tiempo) + " del periodo transcurrido";
    }

    private int dp(int n) { return Math.round(n * app.getResources().getDisplayMetrics().density); }
    private AlertDialog.Builder dialogo(String titulo) { return dialogos.get().setTitle(titulo); }
    private String cop(long cent) { return monto.apply(cent, monedaCop); }
    private String verFecha(LocalDate d) { return d.format(FECHA); }

    private LinearLayout campos() {
        LinearLayout c = new LinearLayout(app);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(20), dp(10), dp(20), dp(10));
        return c;
    }

    private ScrollView envolver(LinearLayout c) {
        ScrollView s = new ScrollView(app);
        s.addView(c);
        return s;
    }

    private void parrafo(LinearLayout c, String texto) {
        TextView t = new TextView(app);
        t.setTextColor(tinta);
        t.setTextSize(15);
        t.setText(texto);
        t.setPadding(0, dp(5), 0, dp(6));
        c.addView(t, new LinearLayout.LayoutParams(-1, -2));
    }

    private void boton(LinearLayout c, String etiqueta, Runnable accion) {
        Button b = new Button(app);
        b.setAllCaps(false);
        b.setMinHeight(dp(48));
        b.setTextColor(tinta);
        b.setBackgroundTintList(ColorStateList.valueOf(fondoBoton));
        b.setText(etiqueta);
        b.setOnClickListener(v -> seguro(accion));
        c.addView(b, new LinearLayout.LayoutParams(-1, -2));
    }

    private EditText campo(LinearLayout c, String etiqueta, String inicial, int tipo, int max) {
        TextView t = new TextView(app);
        t.setTextColor(tinta);
        t.setText(etiqueta);
        c.addView(t);
        EditText e = new EditText(app);
        e.setId(android.view.View.generateViewId());
        t.setLabelFor(e.getId());
        e.setTextColor(tinta);
        e.setHintTextColor(acento);
        e.setBackgroundTintList(ColorStateList.valueOf(acento));
        e.setSingleLine(true);
        e.setInputType(tipo);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        e.setText(inicial);
        c.addView(e, new LinearLayout.LayoutParams(-1, -2));
        return e;
    }

    private void seguro(Runnable accion) {
        if (!CanalApp.esPruebas(app) || app.isFinishing() || app.isDestroyed()) return;
        if (discreto.getAsBoolean()) {
            dialogo("Modo discreto").setMessage("Desactiva temporalmente el modo discreto para consultar o editar estos datos.")
                .setPositiveButton("Cerrar", null).show();
            return;
        }
        try { accion.run(); }
        catch (IllegalArgumentException error) {
            dialogo("Revisa el dato").setMessage(error.getMessage() == null ? "El valor no es válido." : error.getMessage())
                .setPositiveButton("Entendido", null).show();
        } catch (RuntimeException error) {
            dialogo("No fue posible completar la acción").setMessage("Vuelve a abrir esta pantalla e inténtalo otra vez.")
                .setPositiveButton("Cerrar", null).show();
        }
    }

    private static long leerCop(EditText input, boolean cero) {
        String s = input.getText().toString().trim().replace(',', '.');
        if (!s.matches("[0-9]{1,12}(\\.[0-9]{1,2})?"))
            throw new IllegalArgumentException("Escribe el valor en pesos, sin separadores de miles.");
        long cent = new BigDecimal(s).movePointRight(2).longValueExact();
        if (!cero && cent <= 0) throw new IllegalArgumentException("El valor debe ser mayor que cero.");
        return cent;
    }

    private static String editable(long cent) {
        return cent == 0 ? "" : BigDecimal.valueOf(cent, 2).stripTrailingZeros().toPlainString();
    }

    private AlertDialog guardar(String titulo, LinearLayout c, String accion, Runnable onSave) {
        AlertDialog dialogo = dialogo(titulo).setView(envolver(c)).setNegativeButton("Cancelar", null)
            .setPositiveButton(accion, null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> seguro(onSave));
        return dialogo;
    }

    void abrir() { seguro(this::menu); }

    private void menu() {
        String[] acciones = {"Tope compartido por categorías", "Proyectos", "Calculadora por uso", "Cortes de tarjeta"};
        dialogo("Planificación de gastos").setItems(acciones, (d, i) -> seguro(() -> {
            if (i == 0) grupo();
            else if (i == 1) proyectos();
            else if (i == 2) costo();
            else cortes(YearMonth.from(inicio));
        })).setNegativeButton("Cerrar", null).show();
    }

    private void grupo() {
        LocalDate siguiente = periodo.siguiente(inicio);
        PlanificacionReviewLocal.Grupo g = PlanificacionReviewLocal.grupo(app, periodo, inicio);
        LinearLayout c = campos();
        parrafo(c, periodo.titulo + " · " + verFecha(inicio) + " al " + verFecha(siguiente.minusDays(1)));
        parrafo(c, "Vista adicional en COP. No crea gastos ni cambia tus presupuestos individuales.");
        if (g.limite > 0) {
            long gastado = PlanificacionReviewLocal.gastoGrupo(app, inicio, siguiente, g.categorias);
            parrafo(c, g.categorias.size() + " categorías · " + cop(gastado) + " de " + cop(g.limite));
            parrafo(c, resumenRitmo(gastado, g.limite, inicio, siguiente, LocalDate.now(Registro.BOGOTA)));
            ArrayList<String> nombres = new ArrayList<>();
            for (Registro.Opcion op : Registro.categorias(app, "gasto", ""))
                if (g.categorias.contains(op.id)) nombres.add(op.nombre);
            if (!nombres.isEmpty()) parrafo(c, String.join(" · ", nombres));
        } else parrafo(c, "Aún no hay un tope compartido en este periodo.");
        AlertDialog ventana = dialogo("Tope compartido").setView(envolver(c)).setNegativeButton("Volver", (d, w) -> menu())
            .setPositiveButton(g.limite > 0 ? "Editar" : "Configurar", (d, w) -> seguro(() -> elegirCategorias(g)))
            .show();
        if (g.limite > 0) boton(c, "Quitar tope", () -> dialogo("¿Quitar este tope?")
            .setMessage("Se quitará este tope compartido. Tus gastos y otros presupuestos no cambian.")
            .setNegativeButton("Cancelar", null).setPositiveButton("Quitar", (d, w) -> seguro(() -> {
                PlanificacionReviewLocal.quitarGrupo(app, periodo, inicio); ventana.dismiss(); grupo();
            })).show());
    }

    private void elegirCategorias(PlanificacionReviewLocal.Grupo g) {
        ArrayList<Registro.Opcion> ops = Registro.categorias(app, "gasto", "");
        if (ops.size() < 2) throw new IllegalArgumentException("Necesitas al menos dos categorías de gasto disponibles.");
        String[] nombres = new String[ops.size()];
        boolean[] marcadas = new boolean[ops.size()];
        for (int i = 0; i < ops.size(); i++) {
            nombres[i] = ops.get(i).nombre;
            marcadas[i] = g.categorias.contains(ops.get(i).id);
        }
        AlertDialog ventana = dialogo("Selecciona las categorías").setMultiChoiceItems(nombres, marcadas,
            (d, pos, marcado) -> marcadas[pos] = marcado).setNegativeButton("Cancelar", null)
            .setPositiveButton("Continuar", null).show();
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> seguro(() -> {
            Set<String> ids = new LinkedHashSet<>();
            for (int i = 0; i < ops.size(); i++) if (marcadas[i]) ids.add(ops.get(i).id);
            if (ids.size() < 2 || ids.size() > 64) throw new IllegalArgumentException("Selecciona entre dos y 64 categorías.");
            ventana.dismiss();
            LinearLayout c = campos();
            parrafo(c, ids.size() + " categorías. Si divides un gasto, solo cuenta la parte de las categorías seleccionadas.");
            EditText monto = campo(c, "Límite total (pesos COP)", editable(g.limite),
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL, 15);
            AlertDialog[] guardado = new AlertDialog[1];
            guardado[0] = guardar("Límite del grupo", c, "Guardar", () -> {
                PlanificacionReviewLocal.guardarGrupo(app, periodo, inicio, leerCop(monto, false), ids);
                guardado[0].dismiss();
                grupo();
            });
        }));
    }

    private void proyectos() {
        LinearLayout c = campos();
        parrafo(c, "Presupuestos de proyecto en COP. Solo cuentan gastos confirmados vinculados por ti.");
        ArrayList<PlanificacionReviewLocal.Proyecto> proyectos = PlanificacionReviewLocal.proyectos(app);
        AlertDialog d = dialogo("Proyectos").setView(envolver(c)).setNegativeButton("Volver", (v, w) -> menu())
            .setPositiveButton("Nuevo", (v, w) -> seguro(() -> editarProyecto(null))).show();
        for (PlanificacionReviewLocal.Proyecto p : proyectos)
            boton(c, p.nombre + " · " + verFecha(p.fechaLimite), () -> { d.dismiss(); proyecto(p); });
        if (proyectos.isEmpty()) parrafo(c, "Aún no hay proyectos.");
    }

    private void editarProyecto(PlanificacionReviewLocal.Proyecto p) {
        LinearLayout c = campos();
        EditText nombre = campo(c, "Nombre", p == null ? "" : p.nombre, InputType.TYPE_CLASS_TEXT, 64);
        EditText limite = campo(c, "Límite (pesos COP)", p == null ? "" : editable(p.limite),
            InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL, 15);
        EditText fecha = campo(c, "Fecha límite (AAAA-MM-DD)", p == null ? YearMonth.from(inicio).atEndOfMonth().toString()
            : p.fechaLimite.toString(), InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_DATE, 10);
        AlertDialog[] dialog = new AlertDialog[1];
        dialog[0] = guardar(p == null ? "Nuevo proyecto" : "Editar proyecto", c, "Guardar", () -> {
            LocalDate fechaLimite;
            try { fechaLimite = LocalDate.parse(fecha.getText().toString().trim()); }
            catch (java.time.DateTimeException error) { fecha.setError("Usa AAAA-MM-DD, por ejemplo 2027-01-31."); return; }
            PlanificacionReviewLocal.Proyecto listo = PlanificacionReviewLocal.guardarProyecto(app, p,
                nombre.getText().toString(), leerCop(limite, false), fechaLimite);
            dialog[0].dismiss();
            proyecto(listo);
        });
    }

    private void proyecto(PlanificacionReviewLocal.Proyecto p) {
        LinearLayout c = campos();
        long gastado = 0;
        int usados = 0;
        ArrayList<PlanificacionReviewLocal.Importe> gastos = PlanificacionReviewLocal.gastosProyecto(app, p);
        for (PlanificacionReviewLocal.Importe x : gastos) {
            if (!x.fecha.isAfter(p.fechaLimite)) { gastado = Math.addExact(gastado, x.cent); usados++; }
        }
        parrafo(c, "Hasta " + verFecha(p.fechaLimite) + " · " + cop(gastado) + " de " + cop(p.limite));
        parrafo(c, usados + " gastos cuentan. " + (p.vinculados.size() - usados)
            + " vínculos no cuentan (fuera de plazo, no confirmados o ya no disponibles). No se cambia el historial.");
        final AlertDialog d = dialogo(p.nombre).setView(envolver(c)).setNegativeButton("Volver", (v, w) -> proyectos())
            .setPositiveButton("Vincular gastos", (v, w) -> seguro(() -> mesVincular(p))).show();
        boton(c, "Editar proyecto", () -> { d.dismiss(); editarProyecto(p); });
        boton(c, "Quitar proyecto", () -> dialogo("¿Quitar este proyecto?")
            .setMessage("No se borrarán movimientos. Solo se quitará el proyecto y sus vínculos.")
            .setNegativeButton("Cancelar", null).setPositiveButton("Quitar", (x, y) -> seguro(() -> {
                PlanificacionReviewLocal.quitarProyecto(app, p); d.dismiss(); proyectos();
            })).show());
        for (PlanificacionReviewLocal.Importe gasto : gastos)
            parrafo(c, etiquetaGasto(gasto) + (gasto.fecha.isAfter(p.fechaLimite) ? " · fuera de plazo" : ""));
    }

    private void mesVincular(PlanificacionReviewLocal.Proyecto p) {
        LinearLayout c = campos();
        EditText input = campo(c, "Mes a revisar (AAAA-MM)", YearMonth.from(inicio).toString(), InputType.TYPE_CLASS_DATETIME, 7);
        EditText palabra = campo(c, "Filtrar por motivo (opcional)", "", InputType.TYPE_CLASS_TEXT, 80);
        AlertDialog[] d = new AlertDialog[1];
        d[0] = guardar("Selecciona un mes", c, "Buscar", () -> {
            YearMonth mes;
            try { mes = YearMonth.parse(input.getText().toString().trim()); }
            catch (java.time.DateTimeException error) { input.setError("Usa AAAA-MM, por ejemplo 2027-01."); return; }
            ArrayList<PlanificacionReviewLocal.Importe> gastos = PlanificacionReviewLocal.elegibles(app, mes,
                p.fechaLimite, palabra.getText().toString().trim());
            if (gastos.isEmpty()) { input.setError("No hay coincidencias en ese mes."); return; }
            if (gastos.size() > PlanificacionReviewLocal.LIMITE_VINCULOS) {
                palabra.setError("Hay demasiados resultados. Filtra por motivo."); return;
            }
            d[0].dismiss();
            elegirGastos(p, gastos);
        });
    }

    private String etiquetaGasto(PlanificacionReviewLocal.Importe x) {
        return verFecha(x.fecha) + " · " + (x.motivo.isEmpty() ? "Sin motivo" : x.motivo) + " · " + monto.apply(x.cent, x.moneda);
    }

    private void elegirGastos(PlanificacionReviewLocal.Proyecto p, ArrayList<PlanificacionReviewLocal.Importe> gastos) {
        String[] opciones = new String[gastos.size()];
        boolean[] marcados = new boolean[gastos.size()];
        for (int i = 0; i < gastos.size(); i++) {
            PlanificacionReviewLocal.Importe g = gastos.get(i);
            opciones[i] = etiquetaGasto(g);
            marcados[i] = p.vinculados.contains(g.id);
        }
        AlertDialog dialogo = dialogo("Vínculos · " + p.nombre)
            .setMultiChoiceItems(opciones, marcados, (d, i, marca) -> marcados[i] = marca)
            .setNegativeButton("Cancelar", null).setPositiveButton("Guardar", null).show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> seguro(() -> {
            Set<String> visibles = new LinkedHashSet<>(), elegidos = new LinkedHashSet<>();
            for (int i = 0; i < gastos.size(); i++) {
                String id = gastos.get(i).id;
                visibles.add(id);
                if (marcados[i]) elegidos.add(id);
            }
            PlanificacionReviewLocal.Proyecto actualizado = PlanificacionReviewLocal.vincular(app, p, visibles, elegidos);
            dialogo.dismiss();
            proyecto(actualizado);
        }));
    }

    private void costo() {
        LinearLayout c = campos();
        parrafo(c, "Calcula con los usos que tú indiques. No guarda datos ni monitoriza tu actividad.");
        EditText precio = campo(c, "Costo total (pesos COP)", "", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL, 15);
        EditText usos = campo(c, "Usos anotados", "", InputType.TYPE_CLASS_NUMBER, 7);
        TextView resultado = new TextView(app);
        resultado.setTextColor(tinta);
        resultado.setTextSize(17);
        resultado.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
        c.addView(resultado);
        guardar("Costo por uso", c, "Calcular", () -> {
            resultado.setText("");
            int veces;
            try { veces = Integer.parseInt(usos.getText().toString().trim()); }
            catch (NumberFormatException error) { usos.setError("Escribe un número entero positivo."); return; }
            if (veces <= 0 || veces > 1_000_000) { usos.setError("Escribe entre 1 y 1.000.000 de usos."); return; }
            long costo = PlanificacionReview.costoPorUso(leerCop(precio, true), veces).movePointRight(2).longValueExact();
            resultado.setText(cop(costo) + " por uso");
        });
    }

    private void cortes(YearMonth mes) {
        ArrayList<Registro.Opcion> tarjetas = new ArrayList<>();
        for (Registro.Opcion cuenta : Registro.cuentas(app))
            if (CatalogoLocal.esCredito(app, cuenta.id)) tarjetas.add(cuenta);
        if (tarjetas.isEmpty()) {
            dialogo("Cortes de tarjeta").setMessage("Primero añade una cuenta de tarjeta de crédito a Mi Dinero.")
                .setPositiveButton("Cerrar", null).show();
            return;
        }
        String[] nombres = new String[tarjetas.size()];
        for (int i = 0; i < tarjetas.size(); i++) nombres[i] = tarjetas.get(i).nombre;
        dialogo("Tarjeta · " + mes.format(MES)).setItems(nombres, (d, i) -> seguro(() -> {
            Registro.Opcion tarjeta = tarjetas.get(i);
            int dia = PlanificacionReviewLocal.corteGuardado(app, tarjeta.id);
            if (dia == 0) configurarCorte(tarjeta, mes, 0); else mostrarCorte(tarjeta, mes, dia);
        })).setNegativeButton("Volver", (d, w) -> menu()).show();
    }

    private void configurarCorte(Registro.Opcion tarjeta, YearMonth mes, int dia) {
        LinearLayout c = campos();
        parrafo(c, "Este corte se guarda solo aquí. En meses más cortos se usa el último día.");
        EditText input = campo(c, "Día de corte (1–31)", dia == 0 ? "" : Integer.toString(dia), InputType.TYPE_CLASS_NUMBER, 2);
        AlertDialog[] d = new AlertDialog[1];
        d[0] = guardar("Configurar corte", c, "Guardar", () -> {
            int x;
            try { x = Integer.parseInt(input.getText().toString()); }
            catch (NumberFormatException error) { input.setError("Indica el día de corte."); return; }
            if (x < 1 || x > 31) { input.setError("Elige un día del 1 al 31."); return; }
            PlanificacionReviewLocal.guardarCorte(app, tarjeta.id, x);
            d[0].dismiss();
            mostrarCorte(tarjeta, mes, x);
        });
    }

    private void mostrarCorte(Registro.Opcion tarjeta, YearMonth mes, int dia) {
        PlanificacionReview.Ciclo ciclo = PlanificacionReview.ciclo(mes, dia);
        ArrayList<PlanificacionReviewLocal.Cargo> cargos = PlanificacionReviewLocal.cargos(app, tarjeta.id, ciclo);
        Map<String, Long> totales = new TreeMap<>();
        int operacion = 0;
        for (PlanificacionReviewLocal.Cargo cargo : cargos) {
            PlanificacionReviewLocal.Importe x = cargo.gasto;
            if (!cargo.contabilizacion) operacion++;
            totales.merge(x.moneda, x.cent, Math::addExact);
        }
        LinearLayout c = campos();
        parrafo(c, "Del " + verFecha(ciclo.inicio) + " al " + verFecha(ciclo.cierre) + " · " + cargos.size() + " cargos confirmados");
        parrafo(c, operacion + " agrupados por fecha del movimiento porque no tienen fecha de contabilización.");
        for (Map.Entry<String, Long> total : totales.entrySet())
            parrafo(c, total.getKey() + " · " + monto.apply(total.getValue(), total.getKey()));
        AlertDialog d = dialogo(tarjeta.nombre + " · " + mes.format(MES)).setView(envolver(c))
            .setNegativeButton("Anterior", (x, y) -> seguro(() -> mostrarCorte(tarjeta, mes.minusMonths(1), dia)))
            .setNeutralButton("Cerrar", null)
            .setPositiveButton("Siguiente", (x, y) -> seguro(() -> mostrarCorte(tarjeta, mes.plusMonths(1), dia))).show();
        boton(c, "Cambiar día de corte", () -> { d.dismiss(); configurarCorte(tarjeta, mes, dia); });
        for (int i = 0; i < Math.min(cargos.size(), 100); i++) {
            PlanificacionReviewLocal.Cargo x = cargos.get(i);
            parrafo(c, etiquetaGasto(x.gasto) + (x.contabilizacion ? " · contabilizado" : " · movimiento"));
        }
        if (cargos.size() > 100) parrafo(c, "Se muestran 100; el total incluye todos los cargos del ciclo.");
    }
}
