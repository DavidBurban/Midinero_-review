package co.registro.movimientos;

import java.math.BigInteger;

public final class PruebaCalculosNegocio {
    static void igual(Object a, Object b) {
        if (!a.equals(b)) throw new AssertionError(a + " != " + b);
    }
    public static void main(String[] args) {
        igual(4L, CalculosNegocio.equilibrio(901, 500, 200));
        igual(3L, CalculosNegocio.equilibrio(900, 500, 200));
        igual(0L, CalculosNegocio.equilibrio(0, 500, 200));
        igual(Long.MAX_VALUE, CalculosNegocio.equilibrio(Long.MAX_VALUE, 2, 1));
        try {
            CalculosNegocio.equilibrio(100, 400, 400);
            throw new AssertionError("Margen cero aceptado");
        } catch (IllegalArgumentException esperado) {}
        igual(BigInteger.valueOf(100_000), CalculosNegocio.costoRuta(250, 40_000));
        igual(BigInteger.ONE, CalculosNegocio.costoRuta(50, 1));
        igual(new BigInteger("99999999999998000000000000"),
            CalculosNegocio.costoRuta(99_999_999_999_999L, 99_999_999_999_999L));
        CalculosNegocio.VentaEstimada venta=CalculosNegocio.estimarVenta(10000000,0,6000000,150,0);
        igual(BigInteger.valueOf(150000),venta.comision);
        igual(BigInteger.valueOf(9850000),venta.neto);
        igual(BigInteger.valueOf(3850000),venta.utilidad);
        igual("38.50",venta.margen.toPlainString());
        venta=CalculosNegocio.estimarVenta(1000,200,900,150,25);
        igual(BigInteger.valueOf(800),venta.cobrado);
        igual(BigInteger.valueOf(37),venta.comision);
        igual(BigInteger.valueOf(-137),venta.utilidad);
        for(long tasa:new long[]{0,1,150,5000,9999}) {
            for(long meta:new long[]{1,10,101,10000}) {
                long precio=CalculosNegocio.precioMinimo(11,meta,tasa,3).longValueExact();
                if(CalculosNegocio.estimarVenta(precio,0,11,tasa,3).utilidad.longValueExact()<meta)
                    throw new AssertionError("No llega al objetivo");
                if(precio>1 && CalculosNegocio.estimarVenta(precio-1,0,11,tasa,3).utilidad.longValueExact()>=meta)
                    throw new AssertionError("No es el mínimo");
            }
        }
        try {
            CalculosNegocio.estimarVenta(100,100,0,0,0);
            throw new AssertionError("Descuento total aceptado");
        } catch(IllegalArgumentException esperado) {}
        try {
            CalculosNegocio.precioMinimo(100,0,10000,0);
            throw new AssertionError("Comisión 100 % aceptada");
        } catch(IllegalArgumentException esperado) {}
        System.out.println("Equilibrio, recorrido, comisión, margen y precio objetivo verificados");
    }
}
