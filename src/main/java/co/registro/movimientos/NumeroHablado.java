package co.registro.movimientos;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class NumeroHablado {
    private static final Map<String, Integer> NUMEROS = new HashMap<>();
    private static final Pattern CANTIDAD;
    static {
        cargar(0, 1, "cero un dos tres cuatro cinco seis siete ocho nueve diez once doce trece catorce quince dieciseis diecisiete dieciocho diecinueve veinte veintiuno veintidos veintitres veinticuatro veinticinco veintiseis veintisiete veintiocho veintinueve");
        cargar(30, 10, "treinta cuarenta cincuenta sesenta setenta ochenta noventa");
        cargar(200, 100, "doscientos trescientos cuatrocientos quinientos seiscientos setecientos ochocientos novecientos");
        NUMEROS.put("uno", 1);
        NUMEROS.put("una", 1);
        NUMEROS.put("veintiun", 21);
        NUMEROS.put("cien", 100);
        NUMEROS.put("ciento", 100);
        String unidad = String.join("|", NUMEROS.keySet()) + "|mil|millon|millones|lucas?|barras?|palos?";
        String inicio = "(?!(?:lucas?|barras?|palos?)\\b)(?:" + unidad + ")";
        CANTIDAD = Pattern.compile("\\b((?:" + inicio + ")\\b(?:[ \\t]+(?:y[ \\t]+)?(?:" + unidad + ")\\b){0,16})([ \\t]+pesos?\\b)?");
    }

    private NumeroHablado() {}

    private static void cargar(int inicial, int paso, String nombres) {
        for (String nombre : nombres.split(" ")) {
            NUMEROS.put(nombre, inicial);
            inicial += paso;
        }
    }

    static String convertir(String texto) {
        // Esta construcción es inequívoca como 1,5 millones en español colombiano.
        texto = texto.replaceAll("\\b(?:un|uno|1)[ \\t]+palos?[ \\t]+y[ \\t]+medio\\b", "1500000");
        Matcher buscar = CANTIDAD.matcher(texto);
        StringBuffer salida = new StringBuffer();
        while (buscar.find()) {
            String palabras = buscar.group(1);
            // No conviertas la unidad aislada después de un número escrito con cifras:
            // "15 mil" debe seguir llegando al parser monetario como una sola cantidad.
            if (texto.substring(0, buscar.start()).matches("(?s).*\\d[ \\t]+$")) continue;
            if (buscar.group(2) == null && !palabras.matches(".*\\b(?:mil|millon|millones|lucas?|barras?|palos?)\\b.*")) continue;
            long total = valor(palabras);
            if (total > 0) buscar.appendReplacement(salida, Long.toString(total));
        }
        return buscar.appendTail(salida).toString();
    }

    private static long valor(String palabras) {
        long total = 0;
        long parcial = 0;
        long ultimoFactor = Long.MAX_VALUE;
        int anterior = 1000;
        for (String palabra : palabras.split(" +")) {
            if ("y".equals(palabra)) continue;
            Integer suma = NUMEROS.get(palabra);
            if (suma != null) {
                if (suma >= anterior || anterior < 30 || (anterior < 100 && suma > 9)) return 0;
                parcial += suma;
                anterior = suma;
            } else {
                long factor = palabra.startsWith("millon") || palabra.startsWith("palo") ? 1_000_000 : 1_000;
                if (factor >= ultimoFactor || parcial > 999) return 0;
                total += Math.max(1, parcial) * factor;
                ultimoFactor = factor;
                parcial = 0;
                anterior = 1000;
            }
        }
        return total + parcial;
    }
}
