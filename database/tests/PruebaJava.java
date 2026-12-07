package co.registro.movimientos;

import co.registro.movimientos.fiscal.CalculadoraGmf;
import java.math.BigDecimal;

public final class PruebaJava {
    public static void main(String[] args) {
        verificar("Bancolombia: CLIENTE, transferiste $24,500.00 a tu llave", false, "24500");
        verificar("Bancolombia: CLIENTE pagaste $5,000.00 por codigo QR", false, "5000");
        verificar("Nequi: recibiste $55.000", true, "55000");
        verificar("BBVA: compra aprobada por $75,000.00 con tu tarjeta de crédito", false, "75000");
        if (Movimiento.leer("Nequi: pago fallido $55.000", "") != null) throw new AssertionError();
        var resultado = CalculadoraGmf.calcular(500_000, 1_799_600_000L, 1_800_000_000L,
            CalculadoraGmf.Base.EXCESO, 4, true);
        if (resultado.estado != CalculadoraGmf.Estado.GRAVADO || resultado.impuestoCent != 400
                || !resultado.cercaDelTope) throw new AssertionError();
        probarPatrimonio();
        System.out.println("20 casos Java correctos");
    }

    private static void probarPatrimonio() {
        saldo(new Patrimonio(0, 0, 0, false).totalVisible(), 0);
        saldo(new Patrimonio(100, 200, 0, false).totalVisible(), 300);
        saldo(new Patrimonio(100, 200, 300, false).totalVisible(), 300);
        saldo(new Patrimonio(100, 200, 300, true).totalVisible(), 600);
        saldo(new Patrimonio(0, 0, 300, true).totalVisible(), 300);
        saldo(new Patrimonio(0, 0, 300, false).negocio, 300);
        saldo(Patrimonio.leerCentavos("1000"), 100000);
        saldo(Patrimonio.leerCentavos(" 13,25 "), 1325);
        saldo(Patrimonio.leerCentavos("0.01"), 1);
        saldo(Patrimonio.leerCentavos("999999999999.99"), 99_999_999_999_999L);
        invalido("-1");
        invalido("1.000");
        invalido("1000000000000");
        if (Movimiento.leer("Nequi: pagaste −$55.000", "") != null) throw new AssertionError();
    }

    private static void saldo(long resultado, long esperado) {
        if (resultado != esperado) throw new AssertionError("Saldo " + resultado + ", esperado " + esperado);
    }

    private static void invalido(String monto) {
        try {
            Patrimonio.leerCentavos(monto);
        } catch (IllegalArgumentException esperado) {
            return;
        }
        throw new AssertionError("Monto inválido aceptado: " + monto);
    }

    private static void verificar(String aviso, boolean ingreso, String monto) {
        Movimiento m = Movimiento.leer(aviso, "");
        if (m == null || m.ingreso != ingreso || m.monto.compareTo(new BigDecimal(monto)) != 0) {
            throw new AssertionError(aviso);
        }
    }
}
