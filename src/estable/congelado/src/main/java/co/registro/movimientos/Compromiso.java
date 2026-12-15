package co.registro.movimientos;

import java.time.LocalDate;
import java.util.Objects;

final class Compromiso {
    final String id;
    final String nombre;
    final long cuotaCent;
    final LocalDate primera;
    final int cuotas;
    final int pagadas;

    Compromiso(String id, String nombre, long cuotaCent, LocalDate primera, int cuotas, int pagadas) {
        if (nombre.trim().isEmpty() || cuotaCent <= 0 || cuotaCent > 99_999_999_999_999L
                || cuotas < 0 || cuotas > 600 || pagadas < 0 || pagadas > 600
                || (cuotas > 0 && pagadas > cuotas)) {
            throw new IllegalArgumentException("Revisa el nombre, el monto y el número de cuotas");
        }
        this.id = Objects.requireNonNull(id);
        this.nombre = nombre.trim();
        this.cuotaCent = cuotaCent;
        this.primera = Objects.requireNonNull(primera);
        this.cuotas = cuotas;
        this.pagadas = pagadas;
    }

    boolean plazoFijo() { return cuotas > 0; }
    boolean terminado() { return plazoFijo() && pagadas == cuotas; }
    Long totalCent() { return plazoFijo() ? cuotaCent * cuotas : null; }
    Long pendienteCent() { return plazoFijo() ? cuotaCent * (cuotas - pagadas) : null; }
    LocalDate ultima() { return plazoFijo() ? primera.plusMonths(cuotas - 1L) : null; }
    LocalDate siguiente() { return terminado() ? null : primera.plusMonths(pagadas); }

    Compromiso cambiarPagadas(int cantidad) {
        return new Compromiso(id, nombre, cuotaCent, primera, cuotas, cantidad);
    }
}
