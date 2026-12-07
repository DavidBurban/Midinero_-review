package co.registro.movimientos;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class MontoRapido {
    private static final Pattern TERMINO = Pattern.compile(
        "\\s*([+-]?)\\s*([0-9][0-9.,]*)\\s*");
    private static final long MAXIMO = 99_999_999_999_999L;

    private MontoRapido() {}

    static Long centavos(String entrada) {
        if (entrada.length() > 200) return null;
        Matcher matcher = TERMINO.matcher(entrada);
        long total = 0;
        int siguiente = 0;
        while (siguiente < entrada.length()) {
            matcher.region(siguiente, entrada.length());
            if (!matcher.lookingAt()) return null;
            String signo = matcher.group(1);
            if (siguiente == 0 ? !signo.isEmpty() : signo.isEmpty()) return null;
            Long valor = termino(matcher.group(2));
            if (valor == null) return null;
            total += "-".equals(signo) ? -valor : valor;
            siguiente = matcher.end();
        }
        return total > 0 && total <= MAXIMO ? total : null;
    }

    private static Long termino(String valor) {
        if (valor.matches("[0-9]{1,3}(\\.[0-9]{3})+(,[0-9]{1,2})?")) {
            valor = valor.replace(".", "");
        }
        valor = valor.replace(',', '.');
        if (!valor.matches("[0-9]{1,12}(\\.[0-9]{1,2})?")) return null;
        return new BigDecimal(valor).movePointRight(2).longValueExact();
    }
}
