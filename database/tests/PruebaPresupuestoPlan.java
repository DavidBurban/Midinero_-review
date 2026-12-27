package co.registro.movimientos;

import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;

public final class PruebaPresupuestoPlan {
    private static void igual(Object exp, Object real) {
        if (!exp.equals(real)) throw new AssertionError(exp + " != " + real);
    }
    private static LocalDate fecha(String s) { return LocalDate.parse(s); }
    public static void main(String[] args) {
        LocalDate hoy = fecha("2028-03-01");
        igual(fecha("2028-02-01"), PlanPresupuesto.inicioMovil(hoy, 30));
        igual(fecha("2027-12-03"), PlanPresupuesto.inicioMovil(hoy, 90));
        var resultado = PlanPresupuesto.aporte(10_000, fecha("2028-01-31"), fecha("2028-03-31"),
            PlanPresupuesto.Frecuencia.MENSUAL);
        igual(3, resultado.aportes);
        igual(3333L, resultado.normal);
        igual(1, resultado.conCentavoAdicional);
        var unico = PlanPresupuesto.aporte(7750, hoy, hoy, PlanPresupuesto.Frecuencia.QUINCENAL);
        igual(1, unico.aportes);
        igual(7750L, unico.normal);
        igual(1, PlanPresupuesto.aporte(1, hoy, hoy.plusMonths(1), PlanPresupuesto.Frecuencia.SEMANAL).aportes);
        igual(0, PlanPresupuesto.aporte(0, hoy, hoy, PlanPresupuesto.Frecuencia.MENSUAL).aportes);
        try {
            PlanPresupuesto.aporte(1, hoy, hoy.minusDays(1), PlanPresupuesto.Frecuencia.SEMANAL);
            throw new AssertionError("Fecha inválida aceptada");
        } catch (IllegalArgumentException esperado) {}
        igual(12_345L, PlanPresupuesto.equivalenteMensual(148_140));
        igual(1L, PlanPresupuesto.equivalenteMensual(6));
        igual(0L, PlanPresupuesto.equivalenteMensual(5));

        igual(2, PlanPresupuesto.racha(hoy, hoy.minusDays(7), Map.of(
            hoy.minusDays(1), 0, hoy.minusDays(3), 1, hoy.minusDays(4), 2)));
        igual(0, PlanPresupuesto.racha(hoy, hoy.minusDays(7), Map.of(hoy.minusDays(1), 2)));
        igual(1, PlanPresupuesto.racha(hoy, hoy.minusDays(1), Map.of()));

        LocalDate enero = fecha("2028-01-01"), febrero = enero.plusMonths(1), marzo = febrero.plusMonths(1);
        var reglas = new TreeMap<LocalDate, PeriodoPresupuesto.Regla>();
        var gastos = new TreeMap<LocalDate, Long>();
        var excepciones = new TreeMap<LocalDate, Long>();
        reglas.put(enero, new PeriodoPresupuesto.Regla(10_000L, true));
        gastos.put(enero, 5_000L);
        igual(5_000L, PeriodoPresupuesto.MENSUAL.arrastre(febrero, reglas, gastos, excepciones));
        reglas.put(febrero, new PeriodoPresupuesto.Regla(10_000L, true, 2_000L));
        gastos.put(febrero, 9_000L);
        igual(2_000L, PeriodoPresupuesto.MENSUAL.arrastre(febrero, reglas, gastos, excepciones));
        reglas.put(marzo, new PeriodoPresupuesto.Regla(10_000L, true));
        igual(3_000L, PeriodoPresupuesto.MENSUAL.arrastre(marzo, reglas, gastos, excepciones));
        reglas.put(marzo, new PeriodoPresupuesto.Regla(10_000L, true, 0L));
        igual(0L, PeriodoPresupuesto.MENSUAL.arrastre(marzo, reglas, gastos, excepciones));
        reglas.put(marzo, new PeriodoPresupuesto.Regla(10_000L, true, 900L));
        excepciones.put(febrero, 50_000L);
        igual(0L, PeriodoPresupuesto.MENSUAL.arrastre(marzo, reglas, gastos, excepciones));
        System.out.println("Plan, fechas, racha y arrastre verificados");
    }
}
