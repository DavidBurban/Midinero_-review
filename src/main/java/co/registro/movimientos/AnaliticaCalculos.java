package co.registro.movimientos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.Locale;

final class AnaliticaCalculos {
    private AnaliticaCalculos() {}
    static String articulo(String nombre) {
        return Normalizer.normalize(nombre, Normalizer.Form.NFKC).trim()
            .replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
    static long cantidad(String valor) {
        if (!valor.trim().matches("[0-9]{1,7}([.,][0-9]{1,3})?")) throw new IllegalArgumentException();
        long mil = new BigDecimal(valor.trim().replace(',', '.')).movePointRight(3).longValueExact();
        if (mil < 1 || mil > 1_000_000_000L) throw new IllegalArgumentException();
        return mil;
    }
    static Long precio(long cent, long milUnidades) {
        return milUnidades <= 0 ? null : dividir(BigDecimal.valueOf(cent).movePointRight(3), milUnidades);
    }
    static Long media(long cent, long n) {
        return n <= 0 ? null : dividir(BigDecimal.valueOf(cent), n);
    }
    static Long cobertura(long liquidez, long esenciales, int dias) {
        if (esenciales <= 0 || dias <= 0) return null;
        return BigDecimal.valueOf(Math.max(0, liquidez)).multiply(BigDecimal.valueOf(dias))
            .divide(BigDecimal.valueOf(esenciales), 0, RoundingMode.FLOOR).longValueExact();
    }
    static long cambioNoExplicado(long antes, long despues, long aportes, long resultados, long ajustes) {
        return Math.subtractExact(Math.subtractExact(Math.subtractExact(Math.subtractExact(despues, antes),
            aportes), resultados), ajustes);
    }
    private static long dividir(BigDecimal num, long den) {
        return num.divide(BigDecimal.valueOf(den), 0, RoundingMode.HALF_UP).longValueExact();
    }
}
