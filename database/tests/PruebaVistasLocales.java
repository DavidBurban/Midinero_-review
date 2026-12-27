package co.registro.movimientos;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Collections;
import org.json.JSONObject;

public final class PruebaVistasLocales {
    public static void main(String[] args) throws Exception {
        comprobar(VistasLocales.umbral(Collections.emptyList()) == null, "base insuficiente");
        Long umbral = VistasLocales.umbral(Arrays.asList(100L, 100000L, 300L, 200L, 400L));
        comprobar(umbral == 600 && VistasLocales.inusual(601, umbral) && !VistasLocales.inusual(600, umbral), "mediana robusta");
        LocalDate fecha = LocalDate.of(2026, 5, 31);
        comprobar(VistasLocales.dia(fecha) == 6, "domingo");
        comprobar(VistasLocales.franja(VistasLocales.leerHora(null, fecha)) == 4
            && VistasLocales.leerHora("2026-05-30T23:50:00", fecha) == null, "no se infiere de fecha ni se usa hora obsoleta");
        comprobar(VistasLocales.franja(VistasLocales.leerHora("2026-05-31T23:50:00", fecha)) == 3, "franja de hora confirmada");
        try { VistasLocales.hora24("24:00"); throw new AssertionError("hora inválida aceptada"); }
        catch (IllegalArgumentException esperado) { }
        comprobar(VistasLocales.antiguedad(null, fecha) == -1 && VistasLocales.antiguedad(fecha, fecha) == 0
            && VistasLocales.antiguedad(fecha.minusDays(24), fecha) == 24, "actividad y nunca");
        YearMonth actual = YearMonth.from(fecha);
        VistasLocales.Filtro fijo = new VistasLocales.Filtro("f", "Casa", "COP", "hogar", actual.minusMonths(1), 3, false);
        VistasLocales.Filtro movil = new VistasLocales.Filtro("m", "Todo", "COP", "*", actual.minusMonths(1), 1, true);
        comprobar(fijo.inicio(actual).equals(actual.minusMonths(3)) && movil.fin(actual).equals(actual), "recupera fijo y móvil");
        JSONObject registro = new JSONObject().put("estado", "completo").put("tipo","gasto").put("moneda","COP").put("categoriaId","hogar");
        comprobar(fijo.incluye(registro) && VistasLocales.gasto(registro), "filtra categoría y estado");
        registro.put("estado", "parcial");
        comprobar(!fijo.incluye(registro) && !VistasLocales.gasto(registro), "excluye pendientes");
        comprobar(!Actualizaciones.permitirConsultaReview(true, true, false, true)
            && !Actualizaciones.permitirConsultaReview(true, true, true, false)
            && Actualizaciones.permitirConsultaReview(true, true, true, true)
            && Actualizaciones.permitirConsultaReview(true, false, true, false)
            && !Actualizaciones.permitirConsultaReview(false, false, true, true), "permiso red por edición y acción");
        comprobar(!Actualizaciones.permitirCanalVersion(true, true)
            && !Actualizaciones.permitirCanalVersion(false, false)
            && Actualizaciones.permitirCanalVersion(false, true), "separa canales de actualización");
        System.out.println("Vistas locales: umbral, hora fiable, antigüedad, filtros y política de red comprobados.");
    }
    private static void comprobar(boolean pasa, String msg) { if (!pasa) throw new AssertionError(msg); }
}
