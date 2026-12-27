package co.registro.movimientos;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

final class CalculosNegocio {
    private CalculosNegocio() {}

    static long equilibrio(long costosFijos, long precioUnidad, long costoUnidad) {
        if (costosFijos < 0 || costoUnidad < 0 || precioUnidad <= costoUnidad)
            throw new IllegalArgumentException("El precio debe superar el coste variable por unidad.");
        long margen = precioUnidad - costoUnidad;
        return costosFijos == 0 ? 0 : 1 + (costosFijos - 1) / margen;
    }

    static BigInteger costoRuta(long centesimasKm, long costoCentPorKm) {
        if (centesimasKm < 0 || costoCentPorKm < 0) throw new IllegalArgumentException("Los valores no pueden ser negativos.");
        return BigDecimal.valueOf(centesimasKm, 2).multiply(BigDecimal.valueOf(costoCentPorKm))
            .setScale(0, RoundingMode.HALF_UP).toBigIntegerExact();
    }
}
