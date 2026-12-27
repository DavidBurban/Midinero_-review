package co.registro.movimientos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

final class PlanificacionReview {
    private PlanificacionReview() {}

    static final class Ritmo {
        final double gasto;
        final double tiempo;
        Ritmo(double gasto, double tiempo) { this.gasto = gasto; this.tiempo = tiempo; }
    }

    static Ritmo ritmo(long gastado, long limite, LocalDate inicio, LocalDate siguiente, LocalDate hoy) {
        long dias = ChronoUnit.DAYS.between(inicio, siguiente);
        if (gastado < 0 || limite <= 0 || dias <= 0) throw new IllegalArgumentException();
        long elapsed = hoy.isBefore(inicio) ? 0 : !hoy.isBefore(siguiente) ? dias :
            ChronoUnit.DAYS.between(inicio, hoy) + 1;
        return new Ritmo((double) gastado / limite, (double) elapsed / dias);
    }

    static final class Ciclo {
        final LocalDate inicio;
        final LocalDate cierre;
        Ciclo(LocalDate inicio, LocalDate cierre) { this.inicio = inicio; this.cierre = cierre; }
    }

    static Ciclo ciclo(YearMonth mesDeCierre, int dia) {
        if (dia < 1 || dia > 31) throw new IllegalArgumentException();
        YearMonth anterior = mesDeCierre.minusMonths(1);
        return new Ciclo(anterior.atDay(Math.min(dia, anterior.lengthOfMonth())).plusDays(1),
            mesDeCierre.atDay(Math.min(dia, mesDeCierre.lengthOfMonth())));
    }

    static BigDecimal costoPorUso(long centavos, int usos) {
        if (centavos < 0 || usos <= 0 || usos > 1_000_000) throw new IllegalArgumentException();
        return BigDecimal.valueOf(centavos, 2).divide(BigDecimal.valueOf(usos), 2, RoundingMode.HALF_UP);
    }
}
