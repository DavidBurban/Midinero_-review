package co.registro.movimientos;

import co.registro.movimientos.fiscal.CalculadoraGmf;
import co.registro.movimientos.fiscal.NaturalezaCuenta;

public final class PruebaNaturalezaCuenta {
    public static void main(String[] args) {
        long uvt = NaturalezaCuenta.VALOR_UVT_PREDETERMINADO;
        long operativo = NaturalezaCuenta.topeOperativoCent(uvt);
        long bajoMonto = NaturalezaCuenta.DEPOSITO_BAJO_MONTO.topeGmfCent(uvt);
        long ordinario = NaturalezaCuenta.DEPOSITO_ORDINARIO.topeGmfCent(uvt);
        if (operativo != 1_102_472_700L) throw new AssertionError("210,50 UVT");
        if (bajoMonto != 340_431_000L) throw new AssertionError("65 UVT");
        if (ordinario != 1_833_090_000L) throw new AssertionError("350 UVT");

        long umbral = 904_027_614L;
        if (NaturalezaCuenta.alertaCupo(umbral, operativo)) throw new AssertionError("Umbral exacto");
        if (!NaturalezaCuenta.alertaCupo(umbral + 1, operativo)) throw new AssertionError("Alerta superior a 82%");
        if (NaturalezaCuenta.topeOperativoCent(50_000) != 1_052_500_000L) throw new AssertionError("UVT configurable");

        validar(CalculadoraGmf.calcular(50_000, bajoMonto - 50_000, bajoMonto,
            CalculadoraGmf.Base.EXCESO, 4, true), CalculadoraGmf.Estado.EXENTO, 0);
        validar(CalculadoraGmf.calcular(50_000, bajoMonto - 25_000, bajoMonto,
            CalculadoraGmf.Base.EXCESO, 4, true), CalculadoraGmf.Estado.GRAVADO, 100);
        validar(CalculadoraGmf.calcular(50_000, bajoMonto, bajoMonto,
            CalculadoraGmf.Base.EXCESO, 4, true), CalculadoraGmf.Estado.GRAVADO, 200);
        validar(CalculadoraGmf.calcular(50_000, 0L, ordinario,
            CalculadoraGmf.Base.EXCESO, 4, true), CalculadoraGmf.Estado.EXENTO, 0);
        validar(CalculadoraGmf.calcular(50_000, null, 0L,
            CalculadoraGmf.Base.DEBITO, 4, true), CalculadoraGmf.Estado.GRAVADO, 200);
        if (CalculadoraGmf.calcular(1, 848L, 1000L, CalculadoraGmf.Base.EXCESO, 4, true, 85).cercaDelTope)
            throw new AssertionError("Antes del 85%");
        if (!CalculadoraGmf.calcular(1, 849L, 1000L, CalculadoraGmf.Base.EXCESO, 4, true, 85).cercaDelTope)
            throw new AssertionError("Al llegar al 85%");
        EntidadFinanciera ahorros = perfil(EntidadFinanciera.Perfil.AHORROS, true);
        EntidadFinanciera perfilOrdinario = perfil(EntidadFinanciera.Perfil.ORDINARIO, true);
        EntidadFinanciera bajo = perfil(EntidadFinanciera.Perfil.BAJO, true);
        EntidadFinanciera banco = perfil(EntidadFinanciera.Perfil.BANCARIO, false);
        if (ahorros.permitidas(false).size() != 1 || perfilOrdinario.permitidas(false).size() != 1)
            throw new AssertionError("Menor solo DBM");
        if (ahorros.destinoMigracion(false) != null || perfilOrdinario.destinoMigracion(false) != null)
            throw new AssertionError("Migración solo mayor");
        if (ahorros.destinoMigracion(true) != NaturalezaCuenta.CUENTA_AHORROS)
            throw new AssertionError("Migración a ahorros");
        if (perfilOrdinario.destinoMigracion(true) != NaturalezaCuenta.DEPOSITO_ORDINARIO)
            throw new AssertionError("Migración a ordinario");
        if (bajo.permitidas(true).contains(NaturalezaCuenta.CUENTA_AHORROS) || bajo.destinoMigracion(true) != null)
            throw new AssertionError("Entidad solo DBM");
        if (banco.permitidas(true).contains(NaturalezaCuenta.DEPOSITO_BAJO_MONTO)
                || !banco.permitidas(true).contains(NaturalezaCuenta.CUENTA_CORRIENTE))
            throw new AssertionError("Banco con ahorros/corriente");
        if (!perfil(EntidadFinanciera.Perfil.EFECTIVO, false).permitidas(true).isEmpty())
            throw new AssertionError("Efectivo");
        if (!NaturalezaCuenta.CUENTA_CORRIENTE.admiteMarca350() || !NaturalezaCuenta.CUENTA_AHORROS.admiteMarca350())
            throw new AssertionError("Marca en ahorros o corriente");
        System.out.println("21 casos de tipos de cuenta, edad y topes correctos");
    }

    private static EntidadFinanciera perfil(EntidadFinanciera.Perfil perfil, boolean restringirMenor) {
        return new EntidadFinanciera("prueba", "Prueba", perfil, "#000000", "◇", restringirMenor);
    }

    private static void validar(CalculadoraGmf.Resultado resultado, CalculadoraGmf.Estado estado, long impuesto) {
        if (resultado.estado != estado || resultado.impuestoCent == null || resultado.impuestoCent != impuesto)
            throw new AssertionError("Resultado incorrecto para " + estado);
    }
}
