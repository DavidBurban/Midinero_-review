package co.registro.movimientos;

import java.time.LocalDate;

public final class PruebaRecurrencia {
    public static void main(String[] args) {
        LocalDate enero = LocalDate.of(2027, 1, 31);
        Recurrencia.Frecuencia mensual = Recurrencia.Frecuencia.MENSUAL;
        igual(LocalDate.of(2027, 2, 28), mensual.fecha(enero, 1));
        igual(LocalDate.of(2027, 3, 31), mensual.fecha(enero, 2));
        igual(0L, mensual.primerIndiceDesde(enero, enero));
        igual(1L, mensual.primerIndiceDesde(enero, LocalDate.of(2027, 2, 28)));
        igual(2L, mensual.primerIndiceDesde(enero, LocalDate.of(2027, 3, 1)));
        igual(3L, mensual.primerIndiceDesde(enero, LocalDate.of(2027, 4, 1)));

        LocalDate bisiesto = LocalDate.of(2028, 2, 29);
        Recurrencia.Frecuencia anual = Recurrencia.Frecuencia.ANUAL;
        igual(LocalDate.of(2029, 2, 28), anual.fecha(bisiesto, 1));
        igual(LocalDate.of(2032, 2, 29), anual.fecha(bisiesto, 4));

        Recurrencia.Frecuencia quincenal = Recurrencia.Frecuencia.DOS_SEMANAS;
        igual(LocalDate.of(2027, 2, 14), quincenal.fecha(enero, 1));
        igual(2L, quincenal.primerIndiceDesde(enero, LocalDate.of(2027, 2, 15)));

        Recurrencia finalizada = new Recurrencia("regla", null, "Arriendo", "gasto",
            null, null, 150000000, "COP", mensual, enero, LocalDate.of(2027, 2, 28),
            2, true, false, 0);
        igual(true, finalizada.terminada());
    }

    private static void igual(Object esperado, Object real) {
        if (!esperado.equals(real)) throw new AssertionError(esperado + " != " + real);
    }
}
