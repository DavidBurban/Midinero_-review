package co.registro.movimientos;

import java.math.BigDecimal;

final class OrganizacionMovimiento {
    private OrganizacionMovimiento() {}

    static String titulo(String marca) {
        switch (marca) {
            case "trabajo": return "Trabajo";
            case "personal": return "Personal";
            default: return "";
        }
    }

    static String etiqueta(int opcion) {
        return opcion == 1 ? "trabajo" : opcion == 2 ? "personal" : "";
    }

    static boolean coincide(String marca, int filtro) {
        if (filtro < 1 || filtro > 3) return true;
        return marca.equals(etiqueta(filtro));
    }

    static Long saldoDigitado(String entrada) {
        String limpio = entrada.trim().replace('−', '-').replace('\u00a0', ' ').replace('\u202f', ' ');
        boolean negativo = limpio.startsWith("-");
        if (negativo) limpio = limpio.substring(1).trim();
        if (limpio.startsWith("$")) limpio = limpio.substring(1).trim();
        if (limpio.isEmpty() || limpio.length() > 24) return null;
        String numero;
        if (limpio.matches("[0-9]{1,3}(\\.[0-9]{3})+(,[0-9]{1,2})?")) {
            numero = limpio.replace(".", "").replace(',', '.');
        } else if (limpio.matches("[0-9]{1,3}(,[0-9]{3})+(\\.[0-9]{1,2})")) {
            numero = limpio.replace(",", "");
        } else if (limpio.matches("[0-9]{1,12}([.,][0-9]{1,2})?")) {
            numero = limpio.replace(',', '.');
        } else return null;
        if (numero.indexOf('.') < 0 && numero.length() > 12) return null;
        if (numero.indexOf('.') > 12) return null;
        long monto = new BigDecimal(numero).movePointRight(2).longValueExact();
        return negativo ? -monto : monto;
    }
}
