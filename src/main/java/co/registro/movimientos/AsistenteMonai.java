package co.registro.movimientos;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Intérprete local de español colombiano. No necesita Android ni una conexión de red. */
public final class AsistenteMonai {
    public enum Tipo {
        GASTO("gasto", "Gasto"), INGRESO("ingreso", "Ingreso"), TRANSFERENCIA("transferencia", "Traslado propio");
        public final String id;
        private final String etiqueta;
        Tipo(String id, String etiqueta) { this.id = id; this.etiqueta = etiqueta; }
        @Override public String toString() { return etiqueta; }
    }

    public enum Consulta { HOY, MES, CATEGORIA, DISPONIBLE, DIARIO, PENDIENTES, HORMIGA, RITMO, DESCONOCIDA }

    public static final class Interpretacion {
        public final long montoCent;
        public final Tipo tipo;
        public final LocalDate fecha;
        public final String motivo;
        public final String origen;
        public final String destino;

        Interpretacion(long montoCent, Tipo tipo, LocalDate fecha, String motivo, String origen, String destino) {
            this.montoCent = montoCent;
            this.tipo = tipo;
            this.fecha = fecha;
            this.motivo = motivo;
            this.origen = origen;
            this.destino = destino;
        }
    }

    private static final long MAXIMO_CENT = 99_999_999_999_999L;
    private static final String TERMINO = "(?:cop[ \\t]*)?\\$?[ \\t]*([0-9]+(?:[.,][0-9]+)*)(?:[ \\t]*(millones|millon|mil|lucas?|barras?|palos?|k)\\b)?";
    private static final Pattern MONTO = Pattern.compile("(?<![\\p{L}\\d/.,])" + TERMINO + "(?![\\p{L}\\d/]|[.,]\\d)");
    private static final Pattern POSITIVO = Pattern.compile("[ \\t]*\\+[ \\t]*");
    private static final Pattern NEGATIVO = Pattern.compile("(?<![\\p{L}\\d])[-−][ \\t]*(?:cop[ \\t]*)?\\$?[ \\t]*[0-9]");
    private static final Pattern ESCALAS_EN_CONFLICTO = Pattern.compile(
        "\\bmil[ \\t]+(?:lucas?|barras?|palos?)\\b|\\b(?:lucas?|barras?|palos?)[ \\t]+mil\\b"
            + "|(?<![\\p{L}\\d])(?:[0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{4,})[ \\t]+(?:lucas?|barras?|palos?)\\b");
    private static final Pattern CIEN_MIL_LUCAS = Pattern.compile("(?<![\\p{L}\\d])(?:cien|100)[ \\t]+mil[ \\t]+lucas?\\b");
    private static final Pattern PALO = Pattern.compile("\\bpalos?\\b");
    private static final Pattern BARRA = Pattern.compile("\\bbarras?\\b");
    private static final Pattern OBJETO_BARRA = Pattern.compile("\\bbarras?[ \\t]+(?:de|del)[ \\t]+[\\p{L}]");
    private static final Pattern OBJETO_PALO = Pattern.compile("\\bpalos?[ \\t]+(?:de|del)[ \\t]+[\\p{L}]");
    private static final Pattern MONEDA_EXTRANJERA = Pattern.compile(
        "(?i)(?:\\b(?:usd|eur|gbp|mxn|ars|clp|pen|brl|cad|aud|chf|dolares?|euros?|libras?|soles)\\b|[€£¥])");
    private static final Pattern FECHA = Pattern.compile(
        "(?<![0-9])(?:([0-9]{4})-([0-9]{2})-([0-9]{2})|([0-9]{1,2})/([0-9]{1,2})(?:/([0-9]{2}|[0-9]{4}))?)(?![0-9])");
    private static final Pattern HORA = Pattern.compile("(?<![0-9])[0-9]{1,2}:[0-9]{2}(?::[0-9]{2})?(?![0-9])");
    private static final Pattern TRASLADO = Pattern.compile(
        "\\b(?:pase|pasa|transferi|transferiste|traslade|traslado|transferencia|retire|saque|consigne)\\b");
    private static final Pattern ENTRADA = Pattern.compile(
        "\\b(?:me pagaron|me consignaron|recibi|recibiste|recibido|recibida|me entro|vendi|ingreso|abono recibido|me prestaron|me dieron un prestamo|me desembolsaron|me devolvieron|me adelantaron)\\b");
    private static final Pattern GASTO = Pattern.compile(
        "\\b(?:gaste|gasta|gasto|gastar|gastaste|gastaron|pague|pagaste|compre|compraste|me cobraron|retire|retiraste)\\b");
    private static final Pattern FALLIDO = Pattern.compile(
        "\\b(?:rechazad[oa]|no se pudo|no exitos[oa]|fallid[oa]|cancelad[oa]|revers[oa]|otp|clave dinamica"
            + "|clave temporal|codigo de verificacion|codigo de seguridad|codigo de autenticacion"
            + "|saldo disponible|promo exclusiva|promocion exclusiva|oferta exclusiva)\\b");
    private static final Pattern VIA = Pattern.compile("(?:\\b(?:de|desde)\\s+|^)([^\\n]+?)\\s+(?:a|hacia|para)\\s+([^\\n]+)");
    private static final Pattern COMERCIO_AVISO = Pattern.compile(
        "(?iu)\\ba\\s+(?!la llave\\b)([^\\n]{2,100}?)\\s+el\\s+\\d{1,2}/");
    private static final Pattern TOTAL = Pattern.compile(
        "(?m)^\\s*(?:(?:gran )?total(?: a pagar| pagado| de la compra)?|valor (?:total|pagado|enviado|recibido)|monto(?: total)?)\\s*[:=]?\\s*("
            + TERMINO + ")(?![\\p{L}\\d/]|[.,]\\d)");

    private AsistenteMonai() {}

    public static Consulta consulta(String frase) {
        if (frase == null) return null;
        String s = Movimiento.normalizarAlias(frase);
        boolean pregunta = frase.indexOf('?') >= 0 || frase.indexOf('¿') >= 0 || s.startsWith("cuanto ")
            || s.startsWith("cuantos ") || s.startsWith("que pagos") || s.startsWith("resumen ")
            || s.startsWith("como voy") || s.startsWith("saldo ");
        if (!pregunta) return null;
        if (s.contains("pendiente") || s.contains("por pagar")) return Consulta.PENDIENTES;
        if (s.contains("hormiga")) return Consulta.HORMIGA;
        if (s.contains("ritmo") || s.contains("mes anterior")) return Consulta.RITMO;
        if (s.contains("puedo gastar hoy") || s.contains("puedo gastar por dia")) return Consulta.DIARIO;
        if (s.contains("disponible") || s.contains("me queda") || s.startsWith("saldo ")) return Consulta.DISPONIBLE;
        if (s.contains("llevo en ") || s.contains("gaste en ") || s.contains("gastado en ")) return Consulta.CATEGORIA;
        if (s.contains("gaste") || s.contains("gastado") || s.contains("como voy") || s.contains("resumen"))
            return s.contains("hoy") ? Consulta.HOY : Consulta.MES;
        return Consulta.DESCONOCIDA;
    }

    public static Interpretacion interpretar(String frase, LocalDate hoy) {
        if (frase == null || frase.trim().isEmpty() || frase.length() > 12000) return null;
        String normalizada = normalizarFrase(frase);
        // Una divisa explícita distinta de COP requiere conversión elegida por el usuario.
        if (MONEDA_EXTRANJERA.matcher(normalizada).find() || requiereAclaracionMonto(frase)) return null;
        // «Palo» y «barra» son jerga monetaria solo en una frase con intención financiera clara.
        boolean accionFinanciera = GASTO.matcher(normalizada).find() || ENTRADA.matcher(normalizada).find()
            || TRASLADO.matcher(normalizada).find();
        if ((PALO.matcher(normalizada).find() && (!accionFinanciera || OBJETO_PALO.matcher(normalizada).find()))
                || (BARRA.matcher(normalizada).find() && (!accionFinanciera || OBJETO_BARRA.matcher(normalizada).find()))) return null;
        String texto = NumeroHablado.convertir(normalizada);
        if (FALLIDO.matcher(texto).find()) return null;

        LocalDate fecha = fecha(texto, hoy);
        if (fecha == null) return null;
        String limpia = HORA.matcher(FECHA.matcher(texto).replaceAll(" ")).replaceAll(" ");
        Amount importe = monto(limpia);
        if (importe == null) return null;

        boolean traslado = TRASLADO.matcher(limpia).find();
        String palabras = Movimiento.normalizarAlias(limpia);
        boolean ingresoClaro = CategoriasFinancieras.sugerida(palabras, Tipo.INGRESO) != null;
        boolean salidaClara = GASTO.matcher(limpia).find() || CategoriasFinancieras.sugerida(palabras, Tipo.GASTO) != null;
        boolean entrada = ENTRADA.matcher(limpia).find() || ingresoClaro && !salidaClara && !traslado;
        if (traslado && limpia.matches("(?s).*\\b(?:saque|retire|consigne)\\b.*")
                && !limpia.matches("(?s).*(?:\\b(?:a|hacia|para)\\s+|\\bdesde\\s+efectivo\\b).*")) {
            traslado = false;
        }
        Tipo tipo = entrada ? Tipo.INGRESO : traslado ? Tipo.TRANSFERENCIA : Tipo.GASTO;
        String sinMonto = (limpia.substring(0, importe.inicio) + " " + limpia.substring(importe.fin)).trim();
        String sinVerbos = quitarVerbos(sinMonto.replaceAll("\\by (?:pague|pago) (?:con|por) ", " con "));
        String origen = "";
        String destino = "";
        if (tipo == Tipo.TRANSFERENCIA) {
            Matcher via = VIA.matcher(sinVerbos);
            if (via.find()) {
                origen = NormalizadorEntidades.menciones(via.group(1).trim());
                destino = NormalizadorEntidades.menciones(via.group(2).trim());
            }
        }
        String motivo = limpiarMotivo(sinVerbos);
        // Evita trasladar líneas enteras de una factura al motivo del movimiento.
        if (motivo.length() > 180) motivo = motivo.substring(0, 180).trim();
        return new Interpretacion(importe.centavos, tipo, fecha, motivo, origen, destino);
    }

    /** Indica frases que mezclan escalas y no deben convertirse automáticamente. */
    public static boolean requiereAclaracionMonto(String frase) {
        return frase != null && ESCALAS_EN_CONFLICTO.matcher(normalizarFrase(frase)).find();
    }

    /** Alternativa explícita solicitada por el usuario para «cien mil lucas»; no se aplica sola. */
    public static Interpretacion alternativaCienMilLucas(String frase, LocalDate hoy) {
        if (frase == null) return null;
        String normalizada = normalizarFrase(frase);
        Matcher alternativa = CIEN_MIL_LUCAS.matcher(normalizada);
        if (!alternativa.find()) return null;
        String corregida = alternativa.replaceFirst("100000");
        return interpretar(corregida, hoy);
    }

    private static String normalizarFrase(String frase) {
        // Android y los teclados web suelen insertar NBSP/narrow NBSP al dictar o pegar importes.
        return Movimiento.normalizar(frase.replaceAll("\\p{Zs}+", " "));
    }

    static final class Parte {
        final Interpretacion lectura;
        final String texto;

        Parte(Interpretacion lectura, String texto) {
            this.lectura = lectura;
            this.texto = texto;
        }
    }

    private static final Pattern SEPARAR_LOTE = Pattern.compile(
        "(?i)[;\\n]+|\\s+(?:y(?: luego)?|luego)\\s+(?=(?:gasté|gaste|pagué|pague|compré|compre|recibí|recibi|"
            + "me pagaron|transferí|transferi|pasé|pase|cop|\\$|[0-9]))");
    private static final Pattern CUENTA_FINAL = Pattern.compile(
        "(?i)\\b(?:en|con|por)\\s+([\\p{L}][\\p{L}0-9 ._-]{0,48})[.!]?$");

    static java.util.List<Parte> interpretarLote(String frase, LocalDate hoy) {
        if (frase == null || frase.length() > 12000) return java.util.Collections.emptyList();
        String[] trozos = SEPARAR_LOTE.split(frase, -1);
        if (trozos.length < 2 || trozos.length > 12) return java.util.Collections.emptyList();
        java.util.ArrayList<Parte> resultado = new java.util.ArrayList<>();
        Matcher cuenta = CUENTA_FINAL.matcher(trozos[trozos.length - 1].trim());
        String contexto = cuenta.find() ? " " + cuenta.group() : "";
        for (int i = 0; i < trozos.length; i++) {
            String texto = trozos[i].trim();
            Interpretacion lectura = interpretar(texto, hoy);
            if (lectura == null) return java.util.Collections.emptyList();
            if (i + 1 < trozos.length && !CUENTA_FINAL.matcher(texto).find() && lectura.tipo != Tipo.TRANSFERENCIA)
                texto += contexto;
            resultado.add(new Parte(lectura, texto));
        }
        return resultado;
    }

    static Interpretacion interpretarAviso(String texto, LocalDate hoy, long centavos, Tipo tipo, String origen, String destino) {
        String normal = Movimiento.normalizar(texto);
        if (FALLIDO.matcher(normal).find()) return null;
        LocalDate fecha = fecha(normal, hoy);
        if (fecha == null) return null;
        Interpretacion natural = interpretar(texto, hoy);
        String motivo = natural == null ? "" : natural.motivo;
        if (motivo.isEmpty()) {
            Matcher comercio = COMERCIO_AVISO.matcher(texto);
            if (comercio.find() && !comercio.group(1).matches(".*[0-9@*].*")) motivo = comercio.group(1).trim();
            else if (Movimiento.coincideAlias(Movimiento.normalizarAlias(texto), "codigo qr")) motivo = "Pago con QR";
        }
        return new Interpretacion(centavos, tipo, fecha, motivo, origen, destino);
    }

    private static String quitarVerbos(String texto) {
        String limpio = TRASLADO.matcher(texto).replaceAll(" ");
        limpio = ENTRADA.matcher(limpio).replaceAll(" ");
        return GASTO.matcher(limpio).replaceAll(" ").trim();
    }

    private static String limpiarMotivo(String texto) {
        String limpio = texto.replaceAll("\\b(?:hoy|ayer|antier|anteayer)\\b", " ")
            .replaceAll("(?m)^\\s*(?:total a pagar|total pagado|total|valor total|monto)\\s*[:=]?\\s*$", " ")
            .replaceAll("\\s+", " ").replaceAll("^[\\s:;,.$]+|[\\s:;,]+$", "").trim();
        // Una entidad mencionada como medio/cuenta no es parte del concepto del gasto.
        limpio = NormalizadorEntidades.quitarMencionFinal(limpio);
        // Convierte expresiones conversacionales como «en un almuerzo» en el concepto «almuerzo».
        return limpio.replaceFirst("(?iu)^(?:(?:en|de|por|para|pesos?|cop)\\s+)+", "")
            .replaceFirst("(?iu)^(?:un|una|el|la|los|las)\\s+", "")
            .replaceAll("\\s+", " ").trim();
    }

    private static LocalDate fecha(String texto, LocalDate hoy) {
        Matcher m = FECHA.matcher(texto);
        if (m.find()) {
            try {
                if (m.group(1) != null) return LocalDate.of(Integer.parseInt(m.group(1)),
                    Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
                int anio = m.group(6) == null ? hoy.getYear() : Integer.parseInt(m.group(6));
                if (anio < 100) anio += 2000;
                return LocalDate.of(anio, Integer.parseInt(m.group(5)), Integer.parseInt(m.group(4)));
            } catch (DateTimeException e) {
                return null;
            }
        }
        String normal = Movimiento.normalizarAlias(texto);
        if (Movimiento.coincideAlias(normal, "antier") || Movimiento.coincideAlias(normal, "anteayer"))
            return hoy.minusDays(2);
        return Movimiento.coincideAlias(normal, "ayer") ? hoy.minusDays(1) : hoy;
    }

    private static final class Amount {
        final int inicio;
        final int fin;
        final long centavos;
        Amount(int inicio, int fin, long centavos) { this.inicio = inicio; this.fin = fin; this.centavos = centavos; }
    }

    private static Amount monto(String texto) {
        if (NEGATIVO.matcher(texto).find()) return null;
        Matcher total = TOTAL.matcher(texto);
        if (total.find()) {
            int inicio = total.start(1), fin = total.end(1);
            Long centavos = convertir(total.group(2), total.group(3));
            if (centavos == null || total.find()) return null;
            return new Amount(inicio, fin, centavos);
        }
        Matcher m = MONTO.matcher(texto);
        if (!m.find()) return null;
        Long centavos = convertir(m.group(1), m.group(2));
        if (centavos == null) return null;
        int inicio = m.start();
        int fin = m.end();
        while (m.find()) {
            if (!POSITIVO.matcher(texto.substring(fin, m.start())).matches()) return null;
            Long siguiente = convertir(m.group(1), m.group(2));
            if (siguiente == null || centavos > MAXIMO_CENT - siguiente) return null;
            centavos += siguiente;
            fin = m.end();
        }
        if (fin < texto.length() && texto.substring(fin).trim().startsWith("+")) return null;
        return new Amount(inicio, fin, centavos);
    }

    private static Long convertir(String numero, String unidad) {
        long factor = 1;
        if (unidad != null) factor = unidad.startsWith("millon") || unidad.startsWith("palo")
            ? 1_000_000 : 1_000;
        String decimal = numero;
        if (numero.matches("[0-9]{1,3}(\\.[0-9]{3})+(,[0-9]{1,2})?")) {
            decimal = numero.replace(".", "").replace(',', '.');
        } else if (numero.matches("[0-9]{1,3}(,[0-9]{3})+(\\.[0-9]{1,2})?")) {
            decimal = numero.replace(",", "");
        } else {
            decimal = numero.replace(',', '.');
        }
        try {
            BigDecimal n = new BigDecimal(decimal).multiply(BigDecimal.valueOf(factor)).movePointRight(2);
            long valor = n.longValueExact();
            return valor <= 0 || valor > MAXIMO_CENT ? null : valor;
        } catch (ArithmeticException | NumberFormatException e) {
            return null;
        }
    }
}
