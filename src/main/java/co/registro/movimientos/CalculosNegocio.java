package co.registro.movimientos;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

final class CalculosNegocio {
    private CalculosNegocio() {}

    // Todos los valores monetarios son centavos COP. La tasa se recibe en puntos
    // básicos: 1 % = 100 pb. No representa una tarifa oficial ni consulta bancos.
    static final class VentaEstimada {
        final BigInteger cobrado, comision, neto, utilidad;
        final BigDecimal margen;
        VentaEstimada(BigInteger cobrado, BigInteger comision, BigInteger neto, BigInteger utilidad) {
            this.cobrado=cobrado; this.comision=comision; this.neto=neto; this.utilidad=utilidad;
            this.margen=cobrado.signum()==0 ? null : new BigDecimal(utilidad)
                .multiply(BigDecimal.valueOf(100)).divide(new BigDecimal(cobrado), 2, RoundingMode.HALF_UP);
        }
    }
    private static final BigInteger BASE_TASA=BigInteger.valueOf(10_000);

    private static void validarTasa(long puntosBasicos) {
        if (puntosBasicos < 0 || puntosBasicos >= 10_000)
            throw new IllegalArgumentException("La tarifa debe estar entre 0 y 99,99 %.");
    }

    static VentaEstimada estimarVenta(long precio, long descuento, long costo, long puntosBasicos, long cargoFijo) {
        validarTasa(puntosBasicos);
        if (precio <= 0 || descuento < 0 || descuento >= precio || costo < 0 || cargoFijo < 0)
            throw new IllegalArgumentException("Escribe un precio positivo, un descuento menor al precio y costes no negativos.");
        BigInteger cobrado=BigInteger.valueOf(precio).subtract(BigInteger.valueOf(descuento));
        BigInteger comision=cobrado.multiply(BigInteger.valueOf(puntosBasicos))
            .add(BigInteger.valueOf(5_000)).divide(BASE_TASA).add(BigInteger.valueOf(cargoFijo));
        BigInteger neto=cobrado.subtract(comision);
        return new VentaEstimada(cobrado, comision, neto, neto.subtract(BigInteger.valueOf(costo)));
    }

    // Encuentra el menor cobro en centavos que deja la utilidad solicitada,
    // respetando exactamente el redondeo al centavo de la comisión porcentual.
    static BigInteger precioMinimo(long costo, long utilidadObjetivo, long puntosBasicos, long cargoFijo) {
        validarTasa(puntosBasicos);
        if (costo < 0 || utilidadObjetivo < 0 || cargoFijo < 0)
            throw new IllegalArgumentException("Los costes y la utilidad deben ser no negativos.");
        BigInteger objetivo=BigInteger.valueOf(costo).add(BigInteger.valueOf(utilidadObjetivo))
            .add(BigInteger.valueOf(cargoFijo));
        BigInteger divisor=BASE_TASA.subtract(BigInteger.valueOf(puntosBasicos));
        BigInteger numerador=objetivo.multiply(BASE_TASA).subtract(BigInteger.valueOf(4_999));
        // Si los costes son cero, seguimos solicitando un precio de al menos un centavo.
        if (numerador.signum()<=0) return BigInteger.ONE;
        return numerador.add(divisor.subtract(BigInteger.ONE)).divide(divisor).max(BigInteger.ONE);
    }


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
