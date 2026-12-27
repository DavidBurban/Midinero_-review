package co.registro.movimientos;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class DetallePagoReview {
    private DetallePagoReview() {}

    static final class Cambio {
        final long equivalenteCop;
        final Long referenciaCop, diferenciaCop, costoTotalCop;
        Cambio(long equivalenteCop, Long referenciaCop, Long diferenciaCop, Long costoTotalCop) {
            this.equivalenteCop = equivalenteCop;
            this.referenciaCop = referenciaCop;
            this.diferenciaCop = diferenciaCop;
            this.costoTotalCop = costoTotalCop;
        }
    }

    static BigDecimal tasa(String texto) {
        if (!texto.matches("[0-9]{1,9}([.,][0-9]{1,6})?"))
            throw new IllegalArgumentException("Usa hasta seis decimales, sin separadores de miles.");
        BigDecimal valor = new BigDecimal(texto.replace(',', '.'));
        if (valor.signum() <= 0) throw new IllegalArgumentException("La tasa debe ser mayor que cero.");
        return valor;
    }

    static Cambio cambio(long centExtranjero, BigDecimal aplicada, BigDecimal comparacion, Long comisionCop, boolean ingreso) {
        if (centExtranjero <= 0 || aplicada.signum() <= 0 || (comparacion != null && comparacion.signum() <= 0)
                || (comisionCop != null && comisionCop < 0)) throw new IllegalArgumentException("Los importes no son válidos.");
        try {
            long eq = BigDecimal.valueOf(centExtranjero).multiply(aplicada)
                .setScale(0, RoundingMode.HALF_UP).longValueExact();
            Long ref = comparacion == null ? null : BigDecimal.valueOf(centExtranjero).multiply(comparacion)
                .setScale(0, RoundingMode.HALF_UP).longValueExact();
            Long dif = ref == null ? null : ingreso ? Math.subtractExact(ref, eq) : Math.subtractExact(eq, ref);
            Long total = dif == null || comisionCop == null ? null : Math.addExact(dif, comisionCop);
            return new Cambio(eq, ref, dif, total);
        } catch (ArithmeticException error) { throw new IllegalArgumentException("El resultado supera el importe admitido."); }
    }

    static long esperado(boolean beneficio, long bruto, long deducciones) {
        if (bruto < 0 || deducciones < 0 || deducciones > bruto || (beneficio && deducciones != 0))
            throw new IllegalArgumentException("La deducción no puede superar el ingreso bruto.");
        return bruto - deducciones;
    }
}
