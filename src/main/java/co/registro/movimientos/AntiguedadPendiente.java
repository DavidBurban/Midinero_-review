package co.registro.movimientos;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

final class AntiguedadPendiente {
    private AntiguedadPendiente() { }

    static boolean coincide(LocalDate fecha, LocalDate hoy, int filtro) {
        long dias = ChronoUnit.DAYS.between(fecha, hoy);
        switch (filtro) {
            case 1: return dias >= 0 && dias < 7;
            case 2: return dias >= 7 && dias < 30;
            case 3: return dias >= 30;
            case 4: return dias < 0;
            default: return true;
        }
    }
}
