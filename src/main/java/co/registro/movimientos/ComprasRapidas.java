package co.registro.movimientos;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class ComprasRapidas {
    private ComprasRapidas() {}
    static BigDecimal cantidad(String entrada) {
        String valor = entrada.trim().replace(',', '.');
        if (!valor.matches("[0-9]{1,9}([.][0-9]{1,3})?")) throw new IllegalArgumentException();
        BigDecimal cantidad = new BigDecimal(valor);
        if (cantidad.signum() <= 0) throw new IllegalArgumentException();
        return cantidad;
    }
    static BigDecimal unitario(long precio, long envio, BigDecimal cantidad) {
        return BigDecimal.valueOf(Math.addExact(precio, envio), 2)
            .divide(cantidad, 6, RoundingMode.HALF_UP);
    }
    static int comparar(long precioA, long envioA, BigDecimal cantidadA,
                         long precioB, long envioB, BigDecimal cantidadB) {
        return BigDecimal.valueOf(Math.addExact(precioA, envioA)).multiply(cantidadB)
            .compareTo(BigDecimal.valueOf(Math.addExact(precioB, envioB)).multiply(cantidadA));
    }
    static long envioFaltante(long subtotal, long minimo) { return Math.max(0, minimo - subtotal); }
    static long diferenciaEnvio(long envio, long adicional) { return adicional - envio; }
    static final int[] DENOMINACIONES_COP = {100000, 50000, 20000, 10000, 5000, 2000, 1000, 500, 200, 100, 50};
    static long[] combinacionVuelto(long centavos) {
        if (centavos < 0 || centavos % 5000 != 0) return null;
        long pesos = centavos / 100;
        long[] piezas = new long[DENOMINACIONES_COP.length];
        for (int i = 0; i < piezas.length; i++) {
            piezas[i] = pesos / DENOMINACIONES_COP[i];
            pesos %= DENOMINACIONES_COP[i];
        }
        return pesos == 0 ? piezas : null;
    }
    static long vuelto(long precio, long recibido) { return recibido - precio; }
}
