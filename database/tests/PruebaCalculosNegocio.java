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
        System.out.println("Equilibrio y coste de recorrido verificados");
    }
}
