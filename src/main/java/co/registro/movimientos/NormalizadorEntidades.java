package co.registro.movimientos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Equivalencias explícitas de texto colombiano. No cambia el catálogo ni los nombres que guarda el usuario. */
final class NormalizadorEntidades {
    private static final Map<String, String> ALIAS;
    private static final Pattern MENCIONES;

    static {
        Map<String, String> alias = new HashMap<>();
        incluir(alias, "nequi", "neki", "neky", "neki bancolombia", "neki de bancolombia", "nequi de bancolombia");
        incluir(alias, "bancolombia a la mano", "banco colombia a la mano", "banco de colombia a la mano");
        incluir(alias, "bancolombia", "bancolobia", "banco colombia", "banco de colombia");
        incluir(alias, "daviplata", "davi plata", "daby plata", "dabiplata", "david plata", "davi plata de davivienda", "daviplata de davivienda");
        incluir(alias, "davivienda", "davi vivienda", "da vivienda", "davienda", "banco davivienda");
        incluir(alias, "bbva", "bva", "bb va", "b b v a", "be be uve a", "be be ve a", "bbva colombia", "banco bbva");
        incluir(alias, "banco de bogota", "banco bogota", "bogota", "bdb");
        incluir(alias, "nu colombia", "nu", "nubank", "nu bank", "cajita nu");
        incluir(alias, "lulo bank", "lulo", "lulobank", "luloban", "lulo banc", "banco lulo");
        incluir(alias, "rappipay", "rappi pay", "rappi pei", "rapi pay", "rappi");
        incluir(alias, "itau", "itau colombia", "banco itau", "banco itau colombia");
        incluir(alias, "uala", "wala", "uala bancar tecnologia co");
        incluir(alias, "scotiabank colpatria", "scotia bank colpatria", "scotiabank", "colpatria");
        incluir(alias, "finandina", "banco finandina", "banco finandina bic");
        incluir(alias, "banco av villas", "av villas", "avvillas", "villas", "banco a v villas");
        incluir(alias, "banco caja social", "caja social", "bcs");
        incluir(alias, "banco agrario", "agrario");
        incluir(alias, "banco falabella", "falabella");
        incluir(alias, "banco pichincha", "pichincha");
        incluir(alias, "banco de occidente", "occidente");
        incluir(alias, "banco popular", "popular");
        incluir(alias, "efectivo", "cash", "billete", "bolsillo", "caja menor");
        ALIAS = Collections.unmodifiableMap(alias);

        List<String> variantes = new ArrayList<>(ALIAS.keySet());
        variantes.sort(Comparator.comparingInt(String::length).reversed());
        variantes.replaceAll(v -> Pattern.quote(v).replace(" ", "\\E[ \\t.-]+\\Q"));
        MENCIONES = Pattern.compile("(?<![\\p{L}\\p{N}_])(?:" + String.join("|", variantes)
            + ")(?![\\p{L}\\p{N}_])");
    }

    private NormalizadorEntidades() {}

    private static void incluir(Map<String, String> alias, String nombre, String... variantes) {
        alias.put(nombre, nombre);
        for (String variante : variantes) alias.put(variante, nombre);
    }

    static String clave(String nombre) {
        String normal = Movimiento.normalizarAlias(nombre);
        return ALIAS.getOrDefault(normal, normal);
    }

    /** Corrige solo palabras completas y deja intactos la puntuación, el monto y los saltos de línea. */
    static String menciones(String textoNormalizado) {
        Matcher m = MENCIONES.matcher(textoNormalizado);
        if (!m.find()) return textoNormalizado;
        StringBuffer salida = new StringBuffer();
        do {
            m.appendReplacement(salida, Matcher.quoteReplacement(clave(m.group())));
        } while (m.find());
        return m.appendTail(salida).toString();
    }

    /** Quita solo una entidad reconocida al final de un motivo, junto con su preposición. */
    static String quitarMencionFinal(String textoNormalizado) {
        String texto = textoNormalizado == null ? "" : textoNormalizado.trim()
            .replaceAll("[\\s.,;:!?]+$", "");
        Matcher m = MENCIONES.matcher(texto);
        int inicio = -1;
        while (m.find()) if (m.end() == texto.length()) inicio = m.start();
        if (inicio < 0) return texto;
        String antes = texto.substring(0, inicio)
            .replaceFirst("(?iu)\\s+(?:con|en|por|desde|a)\\s*$", "").trim();
        return antes;
    }

    enum Producto {
        BAJO_MONTO("deposito de bajo monto", "cuenta de bajo monto", "bajo monto"),
        ORDINARIO("deposito ordinario", "deposito de monto ordinario"),
        AHORROS("cuenta de ahorros", "cuenta de ahorro", "ahorros"),
        CORRIENTE("cuenta corriente", "corriente"),
        CREDITO("tarjeta de credito", "tarjeta credito"),
        PREPAGO("tarjeta prepago", "tarjeta prepagada");

        final String[] nombres;

        Producto(String... nombres) {
            this.nombres = nombres;
        }

        static Producto detectar(String normal) {
            // «Corriente» a secas solo identifica el nombre de un producto en el catálogo.
            for (Producto producto : values()) {
                for (String nombre : producto.nombres) {
                    if (("corriente".equals(nombre) ? normal.equals(nombre)
                            : Movimiento.coincideAlias(normal, nombre))) return producto;
                }
            }
            return null;
        }
    }
}
