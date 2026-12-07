package co.registro.movimientos;

import java.math.BigDecimal;

/** Saldos declarados por el usuario, independientes de los movimientos. */
final class Patrimonio {
    final long personal;
    final long ahorros;
    final long negocio;
    final boolean negocioActivo;

    Patrimonio(long personal, long ahorros, long negocio, boolean negocioActivo) {
        this.personal = validar(personal);
        this.ahorros = validar(ahorros);
        this.negocio = validar(negocio);
        this.negocioActivo = negocioActivo;
    }

    long totalVisible() {
        return personal + ahorros + (negocioActivo ? negocio : 0);
    }

    static long leerCentavos(String texto) {
        String monto = texto.trim().replace(',', '.');
        if (!monto.matches("[0-9]{1,12}(\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException("Escribe un monto sin separador de miles");
        }
        return validar(new BigDecimal(monto).movePointRight(2).longValueExact());
    }

    private static long validar(long centavos) {
        if (centavos < 0 || centavos > 99_999_999_999_999L) {
            throw new IllegalArgumentException("Monto fuera del rango permitido");
        }
        return centavos;
    }
}
