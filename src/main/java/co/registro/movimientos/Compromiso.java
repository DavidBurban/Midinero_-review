package co.registro.movimientos;

import java.time.LocalDate;
import java.util.Objects;

final class Compromiso {
    final String id;
    final String nombre;
    final long cuotaCent;
    final LocalDate primera;
    final int cuotas;
    final LocalDate limite;
    final int pagadas;
    final String moneda;
    final LocalDate corteTarjeta;

    Compromiso(String id, String nombre, long cuotaCent, LocalDate primera, int cuotas, int pagadas) {
        this(id, nombre, cuotaCent, primera, cuotas, pagadas, null);
    }

    Compromiso(String id, String nombre, long cuotaCent, LocalDate primera, int cuotas, int pagadas, LocalDate limite) {
        this(id,nombre,cuotaCent,primera,cuotas,pagadas,limite,"COP",null);
    }

    private Compromiso(String id, String nombre, long cuotaCent, LocalDate primera, int cuotas, int pagadas,
        LocalDate limite, String moneda, LocalDate corteTarjeta) {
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
        this.limite = limite;
        this.moneda = moneda;
        this.corteTarjeta = corteTarjeta;
        if (limite != null && (cuotas > 0 || limite.isBefore(primera)
                || cuotasProgramadas() > 600 || pagadas > cuotasProgramadas())) {
            throw new IllegalArgumentException("Revisa la fecha final y las cuotas ya pagadas");
        }
    }

    boolean plazoFijo() { return cuotas > 0 || limite != null; }
    boolean terminado() { return plazoFijo() && pagadas == cuotasProgramadas(); }
    Long totalCent() { return plazoFijo() ? cuotaCent * cuotasProgramadas() : null; }
    Long pendienteCent() { return plazoFijo() ? cuotaCent * (cuotasProgramadas() - pagadas) : null; }
    LocalDate ultima() { return plazoFijo() ? primera.plusMonths(cuotasProgramadas() - 1L) : null; }
    LocalDate siguiente() { return terminado() ? null : primera.plusMonths(pagadas); }

    long cuotasProgramadas() { return limite == null ? cuotas : ocurrenciasHasta(limite); }

    long pendientesHasta(LocalDate fecha) {
        long ocurrencias = ocurrenciasHasta(fecha);
        if (plazoFijo()) ocurrencias = Math.min(ocurrencias, cuotasProgramadas());
        return Math.max(0, ocurrencias - pagadas);
    }

    private long ocurrenciasHasta(LocalDate fecha) {
        if (fecha.isBefore(primera)) return 0;
        long meses = java.time.temporal.ChronoUnit.MONTHS.between(java.time.YearMonth.from(primera),
            java.time.YearMonth.from(fecha));
        return primera.plusMonths(meses).isAfter(fecha) ? meses : meses + 1;
    }

    boolean esTarjeta() { return corteTarjeta!=null; }

    Compromiso asociarTarjeta(String moneda, LocalDate corte) {
        return new Compromiso(id,nombre,cuotaCent,primera,cuotas,pagadas,limite,moneda,corte);
    }

    Compromiso cambiarPagadas(int cantidad) {
        return new Compromiso(id, nombre, cuotaCent, primera, cuotas, cantidad, limite,moneda,corteTarjeta);
    }
}
