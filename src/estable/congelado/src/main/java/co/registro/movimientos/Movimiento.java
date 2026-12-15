package co.registro.movimientos;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Movimiento {
    private static final Pattern MONTO = Pattern.compile(
        "(?:COP\\s*\\$?\\s*|\\$\\s*)"
            + "(?:([0-9]+(?:\\.[0-9]{3})*(?:,[0-9]{1,2})?)"
            + "|([0-9]+(?:,[0-9]{3})*(?:\\.[0-9]{1,2})?))"
            + "(?![0-9]|[.,][0-9.,])", Pattern.CASE_INSENSITIVE);
    private static final Pattern MONTO_NEGATIVO = Pattern.compile(
        "[-−]\\s*(?:COP\\s*\\$?|\\$)\\s*[0-9]|(?:COP\\s*\\$?|\\$)\\s*[-−]\\s*[0-9]",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern INGRESO = Pattern.compile(
        "\\b(recibiste|recibio|recibido|recibida|te enviaron|consignacion recibida|abono recibido)\\b");
    private static final Pattern GASTO = Pattern.compile(
        "\\b(pagaste|pago exitoso|pago exitosamente|compra exitosa|compra aprobada|realizaste una compra|compraste|enviaste|retiraste|transferiste|transferencia enviada)\\b");
    private static final String ENTIDAD =
        "(?:banco bogota|banco de bogota|banco caja social|banco falabella|banco popular"
        + "|banco de occidente|banco agrario|banco av villas|bancoomeva|bancolombia|nequi"
        + "|bbva|davivienda|daviplata|nubank|nu colombia|lulo bank|lulo|finandina"
        + "|scotiabank colpatria|colpatria|itau|banco union|banco pichincha|banco serfinanza"
        + "|banco santander|santander|movii|dale|rappi(?:pay)?|ual[aá])";
    private static final Pattern BANCO_MENCIONADO = Pattern.compile("\\b" + ENTIDAD + "\\b");
    private static final Pattern BANCO_EMISOR = Pattern.compile(
        "(?m)^[ \\t]*(" + ENTIDAD + "|banco [a-z][a-z ]{1,44})[ \\t]*(?=[:\\n])");
    private static final Pattern BANCO_CUENTA = Pattern.compile(
        "\\b(?:a tu (?:cuenta|billetera)(?: en| de)?|en tu (?:cuenta|billetera)(?: en| de)?"
        + "|a tu|(?:con|desde) tu tarjeta(?: de (?:credito|debito))?(?: de)?)\\s+(" + ENTIDAD + ")\\b");
    private static final Pattern BANCO_ORIGEN = Pattern.compile(
        "\\b(?:desde|proveniente de|enviad[oa] desde|de)\\s+(" + ENTIDAD + ")\\b");
    private static final Pattern TARJETA = Pattern.compile("\\btarjeta(?: de (credito|debito))?\\b");
    private static final Pattern EXCLUIR = Pattern.compile(
        "\\b(rechazad[oa]|fallid[oa]|cancelad[oa]|no exitos[oa]|no se pudo|pendiente|revers[oa]|codigo de seguridad|codigo de verificacion)\\b");

    final String banco;
    final boolean ingreso;
    final BigDecimal monto;
    final String bancoReportante;
    final String bancoOrigen;
    final String medio;

    Movimiento(String banco, boolean ingreso, BigDecimal monto, String bancoReportante,
               String bancoOrigen, String medio) {
        this.banco = banco;
        this.ingreso = ingreso;
        this.monto = monto;
        this.bancoReportante = bancoReportante;
        this.bancoOrigen = bancoOrigen;
        this.medio = medio;
    }

    static Movimiento leer(String texto, String bancoConocido) {
        String normal = Normalizer.normalize(texto, Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        if (EXCLUIR.matcher(normal).find() || MONTO_NEGATIVO.matcher(texto).find()) return null;
        boolean ingreso = INGRESO.matcher(normal).find();
        if (ingreso == GASTO.matcher(normal).find()) return null;
        Matcher candidato = MONTO.matcher(texto);
        if (!candidato.find()) return null;
        String formatoColombiano = candidato.group(1);
        String montoNormalizado = formatoColombiano != null
            ? formatoColombiano.replace(".", "").replace(",", ".")
            : candidato.group(2).replace(",", "");
        BigDecimal monto = new BigDecimal(montoNormalizado);
        if (monto.signum() <= 0 || monto.compareTo(new BigDecimal("1000000000000")) >= 0) return null;
        if (candidato.find()) return null;

        String reportante = bancoConocido.isEmpty() ? entidad(BANCO_EMISOR.matcher(normal)) : bancoConocido;
        Matcher cuenta = BANCO_CUENTA.matcher(normal);
        String banco = "";
        String textoSinCuenta = normal;
        if (cuenta.find()) {
            banco = nombre(cuenta.group(1));
            textoSinCuenta = normal.substring(0, cuenta.start()) + " " + normal.substring(cuenta.end());
        }
        String origen = ingreso ? entidad(BANCO_ORIGEN.matcher(textoSinCuenta)) : "";
        if (banco.isEmpty()) banco = reportante;
        if (banco.isEmpty() && origen.isEmpty()) {
            Matcher mencionado = BANCO_MENCIONADO.matcher(normal);
            while (mencionado.find()) {
                String entidad = nombre(mencionado.group());
                if (!banco.isEmpty() && !banco.equals(entidad)) return null;
                banco = entidad;
            }
        }
        if (banco.isEmpty() && origen.isEmpty()) return null;
        if (origen.equals(banco)) origen = "";

        Matcher tarjeta = TARJETA.matcher(normal);
        String medio = "";
        if (!ingreso && tarjeta.find()) {
            medio = "Tarjeta";
            if ("credito".equals(tarjeta.group(1))) medio = "Tarjeta de crédito";
            if ("debito".equals(tarjeta.group(1))) medio = "Tarjeta de débito";
        }
        return new Movimiento(banco, ingreso, monto, reportante, origen, medio);
    }

    static String bancoDePaquete(String paquete) {
        if ("com.todo1.mobile".equals(paquete)) return "Bancolombia";
        for (String parte : paquete.split("\\.")) {
            if (BANCO_MENCIONADO.matcher(parte).matches()) return nombre(parte);
        }
        return "";
    }

    private static String entidad(Matcher matcher) {
        return matcher.find() ? nombre(matcher.group(1)) : "";
    }

    private static String nombre(String entidad) {
        switch (entidad) {
            case "bbva": return "BBVA";
            case "banco bogota":
            case "banco de bogota": return "Banco de Bogotá";
            case "itau": return "Itaú";
            case "daviplata": return "DaviPlata";
            case "bancoomeva": return "Bancoomeva";
            case "nubank":
            case "nu colombia": return "Nu";
            case "banco av villas": return "Banco AV Villas";
            case "ualá":
            case "uala": return "Ualá";
            default:
                StringBuilder nombre = new StringBuilder();
                for (String palabra : entidad.trim().split(" +")) {
                    if (nombre.length() > 0) nombre.append(' ');
                    nombre.append(palabra.equals("de") ? palabra
                        : Character.toUpperCase(palabra.charAt(0)) + palabra.substring(1));
                }
                return nombre.toString();
        }
    }
}
