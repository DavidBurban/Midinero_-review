package co.registro.movimientos;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.NavigableMap;

enum PeriodoPresupuesto {
    SEMANAL("Semanal"),
    QUINCENAL("Quincenal"),
    MENSUAL("Mensual"),
    ANUAL("Anual");

    final String titulo;

    PeriodoPresupuesto(String titulo) {
        this.titulo = titulo;
    }

    LocalDate inicio(LocalDate fecha) {
        switch (this) {
            case SEMANAL: return fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case QUINCENAL: return fecha.withDayOfMonth(fecha.getDayOfMonth() <= 15 ? 1 : 16);
            case ANUAL: return fecha.withDayOfYear(1);
            default: return fecha.withDayOfMonth(1);
        }
    }

    LocalDate siguiente(LocalDate inicio) {
        switch (this) {
            case SEMANAL: return inicio.plusWeeks(1);
            case QUINCENAL: return inicio.getDayOfMonth() == 1 ? inicio.withDayOfMonth(16) : inicio.withDayOfMonth(1).plusMonths(1);
            case ANUAL: return inicio.plusYears(1);
            default: return inicio.plusMonths(1);
        }
    }

    static final class Regla {
        final long limite;
        final boolean arrastra;
        final Long topeEntrada;

        Regla(long limite, boolean arrastra) {
            this(limite, arrastra, null);
        }

        Regla(long limite, boolean arrastra, Long topeEntrada) {
            this.limite = limite;
            this.arrastra = arrastra;
            this.topeEntrada = topeEntrada;
        }

        long limitar(long valor) {
            return topeEntrada == null ? valor : Math.min(valor, topeEntrada);
        }
    }

    long arrastre(LocalDate objetivo, NavigableMap<LocalDate, Regla> historial,
                  NavigableMap<LocalDate, Long> gastos, NavigableMap<LocalDate, Long> mesesSueltos) {
        // Cada periodo recibe el disponible positivo del anterior. Al detener la serie se reinicia el arrastre.
        LocalDate primero = historial.firstKey();
        for (java.util.Map.Entry<LocalDate, Regla> punto : historial.descendingMap().entrySet()) {
            if (!punto.getValue().arrastra) {
                primero = punto.getKey();
                break;
            }
        }
        long traslado = 0;
        for (LocalDate dia = primero; dia.isBefore(objetivo); dia = siguiente(dia)) {
            Regla regla = historial.floorEntry(dia).getValue();
            Long limiteDelMes = mesesSueltos.get(dia);
            long total = limiteDelMes == null ? suma(regla.limite, regla.arrastra ? regla.limitar(traslado) : 0) : limiteDelMes;
            traslado = regla.arrastra && limiteDelMes == null ? Math.max(0, total - gastos.getOrDefault(dia, 0L)) : 0;
        }
        Regla reglaObjetivo = historial.floorEntry(objetivo).getValue();
        return reglaObjetivo.arrastra ? reglaObjetivo.limitar(traslado) : 0L;
    }

    static long suma(long base, long adicional) {
        return base > Long.MAX_VALUE - adicional ? Long.MAX_VALUE : base + adicional;
    }

    @Override public String toString() {
        return titulo;
    }
}
