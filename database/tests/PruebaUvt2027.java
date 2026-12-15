package co.registro.movimientos;

import co.registro.movimientos.fiscal.CalculadoraGmf;
import co.registro.movimientos.fiscal.NaturalezaCuenta;

public final class PruebaUvt2027 {
    public static void main(String[] args) {
        if (NaturalezaCuenta.VALOR_UVT_PREDETERMINADO != 52_374L) throw new AssertionError("Referencia 2026");
        topes(52_374L, 1_833_090_000L, 340_431_000L);
        topes(55_673L, 1_948_555_000L, 361_874_500L);
        System.out.println("Simulaciones GMF y topes de las dos vigencias correctos");
    }

    private static void topes(long uvt, long ordinario, long bajo) {
        simular(NaturalezaCuenta.CUENTA_AHORROS, uvt, ordinario);
        simular(NaturalezaCuenta.DEPOSITO_BAJO_MONTO, uvt, bajo);
    }

    private static void simular(NaturalezaCuenta naturaleza, long uvt, long esperado) {
        long tope = naturaleza.topeGmfCent(uvt);
        CalculadoraGmf.Resultado r = CalculadoraGmf.calcular(100_000L, tope - 50_000L, tope,
            CalculadoraGmf.Base.EXCESO, 4, true, 85);
        if (tope != esperado || r.baseGravableCent != 50_000L || r.impuestoCent != 200L)
            throw new AssertionError(naturaleza + " con UVT " + uvt);
    }
}
