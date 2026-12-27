package co.registro.movimientos;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

// Pure calculations, independent of the Android runtime.
public final class PruebaPlanificacionReview {
    private static void check(boolean condicion, String mensaje) {
        if (!condicion) throw new AssertionError(mensaje);
    }

    public static void main(String[] args) {
        LocalDate ini = LocalDate.parse("2028-02-01"), fin = LocalDate.parse("2028-03-01");
        PlanificacionReview.Ritmo actual = PlanificacionReview.ritmo(105, 100, ini, fin, ini.plusDays(14));
        check(Math.abs(actual.gasto - 1.05) < 0.0001, "sobregasto visible");
        check(Math.abs(actual.tiempo - 15d / 29d) < 0.0001, "febrero bisiesto, incluye hoy");
        check(PlanificacionReview.ritmo(0, 100, ini, fin, ini.minusDays(1)).tiempo == 0, "periodo futuro");
        check(PlanificacionReview.ritmo(0, 100, ini, fin, fin).tiempo == 1, "periodo cerrado");
        check(PlanificacionReview.costoPorUso(100, 3).equals(new BigDecimal("0.33")), "redondeo centavos");
        check(PlanificacionReview.costoPorUso(101, 2).equals(new BigDecimal("0.51")), "mitad hacia arriba");
        check(PlanificacionReview.costoPorUso(0, 3).equals(new BigDecimal("0.00")), "precio cero");
        try {
            PlanificacionReview.costoPorUso(100, 0);
            throw new AssertionError("no acepta cero usos");
        } catch (IllegalArgumentException ok) { }
        PlanificacionReview.Ciclo marzo = PlanificacionReview.ciclo(YearMonth.of(2028, 3), 31);
        check(marzo.inicio.equals(ini.plusMonths(1)), "mes siguiente a febrero en bisiesto");
        check(marzo.cierre.equals(LocalDate.parse("2028-03-31")), "cierre largo");
        PlanificacionReview.Ciclo feb = PlanificacionReview.ciclo(YearMonth.of(2027, 2), 31);
        check(feb.cierre.equals(LocalDate.parse("2027-02-28")), "cierre último día real");
        check(feb.inicio.equals(LocalDate.parse("2027-02-01")), "límite anterior sin hueco");
        PlanificacionReview.Ciclo enero = PlanificacionReview.ciclo(YearMonth.of(2028, 1), 15);
        check(enero.inicio.equals(LocalDate.parse("2027-12-16")), "salto de año");
        check(enero.cierre.equals(LocalDate.parse("2028-01-15")), "cierre inclusive");
        try {
            PlanificacionReview.ciclo(YearMonth.of(2027, 2), 32);
            throw new AssertionError("no acepta días imposibles");
        } catch (IllegalArgumentException ok) { }
        System.out.println("PlanificacionReview: 13 comprobaciones correctas.");
    }
}
