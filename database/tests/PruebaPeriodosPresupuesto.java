package co.registro.movimientos;

import java.time.LocalDate;
import java.util.TreeMap;

public final class PruebaPeriodosPresupuesto {
    public static void main(String[] args) {
        PeriodoPresupuesto semanal = PeriodoPresupuesto.SEMANAL;
        igual("2026-12-28", semanal.inicio(fecha("2027-01-03")).toString());
        igual("2027-01-04", semanal.siguiente(fecha("2026-12-28")).toString());
        PeriodoPresupuesto quincenal = PeriodoPresupuesto.QUINCENAL;
        igual("2028-02-01", quincenal.inicio(fecha("2028-02-15")).toString());
        igual("2028-02-16", quincenal.inicio(fecha("2028-02-29")).toString());
        igual("2028-03-01", quincenal.siguiente(fecha("2028-02-16")).toString());
        igual("2029-01-01", PeriodoPresupuesto.ANUAL.siguiente(fecha("2028-01-01")).toString());

        var reglas = new TreeMap<LocalDate, PeriodoPresupuesto.Regla>();
        var gastos = new TreeMap<LocalDate, Long>();
        var excepciones = new TreeMap<LocalDate, Long>();
        LocalDate inicial = fecha("2027-01-04");
        LocalDate segunda = inicial.plusWeeks(1);
        LocalDate tercera = segunda.plusWeeks(1);
        LocalDate cuarta = tercera.plusWeeks(1);
        reglas.put(inicial, new PeriodoPresupuesto.Regla(100_00L, true));
        gastos.put(inicial, 65_00L);
        gastos.put(segunda, 105_00L);
        igual(35_00L, semanal.arrastre(segunda, reglas, gastos, excepciones));
        igual(30_00L, semanal.arrastre(tercera, reglas, gastos, excepciones));

        gastos.put(segunda, 145_00L);
        igual(0L, semanal.arrastre(tercera, reglas, gastos, excepciones));
        excepciones.put(segunda, 200_00L);
        igual(0L, semanal.arrastre(tercera, reglas, gastos, excepciones));
        reglas.put(tercera, new PeriodoPresupuesto.Regla(100_00L, false));
        reglas.put(cuarta, new PeriodoPresupuesto.Regla(100_00L, true));
        igual(0L, semanal.arrastre(cuarta, reglas.headMap(cuarta, true), gastos, excepciones));
    }

    private static LocalDate fecha(String texto) { return LocalDate.parse(texto); }

    private static void igual(Object esperado, Object real) {
        if (!esperado.equals(real)) throw new AssertionError(esperado + " != " + real);
    }
}
