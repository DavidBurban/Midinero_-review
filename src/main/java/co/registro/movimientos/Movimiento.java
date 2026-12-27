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
        + "|banco de occidente|banco agrario|banco av villas|bancoomeva|bancolombia a la mano|bancolombia|nequi"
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

    private static final Pattern IRRELEVANTE = Pattern.compile(
        "\\b(?:otp|clave dinamica|clave temporal|codigo de autenticacion|codigo de un solo uso"
        + "|codigo para autorizar|codigo para confirmar|no compartas este codigo"
        + "|consulta de saldo|publicidad|promocion exclusiva|oferta exclusiva)\\b");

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

    static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    static String normalizarAlias(String texto) {
        return normalizar(texto).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    static boolean coincideAlias(String normal, String palabra) {
        return (" " + normal + " ").contains(" " + palabra + " ");
    }

    static String comercio(String texto) {
        String normal = normalizarAlias(texto);
        if (coincideAlias(normal, "mercamio")) return "Mercamío";
        if (coincideAlias(normal, "mercatodo")) return "Mercatodo";
        if (coincideAlias(normal, "d1")) return "D1";
        if (coincideAlias(normal, "tiendas ara") || coincideAlias(normal, "en ara") || "ara".equals(normal))
            return "Tiendas Ara";
        if (coincideAlias(normal, "carulla")) return "Carulla";
        if (coincideAlias(normal, "super inter") || coincideAlias(normal, "superinter")) return "Super Inter";
        if (coincideAlias(normal, "surtifamiliar")) return "Surtifamiliar";
        if (coincideAlias(normal, "almacenes exito") || coincideAlias(normal, "en exito")
                || coincideAlias(normal, "exito sas") || "exito".equals(normal)) return "Éxito";
        if (coincideAlias(normal, "uber")) return "Uber";
        if (coincideAlias(normal, "didi")) return "DiDi";
        if (coincideAlias(normal, "rappi") && !coincideAlias(normal, "rappi pay")
                && !coincideAlias(normal, "rappi pei")) return "Rappi";
        return "";
    }

    static boolean plataforma(String comercio) {
        return "Uber".equals(comercio) || "DiDi".equals(comercio) || "Rappi".equals(comercio);
    }

    static String canalDePago(String texto) {
        String normal = normalizarAlias(texto);
        if (coincideAlias(normal, "pse")) return "PSE";
        if (coincideAlias(normal, "transfiya") || coincideAlias(normal, "transfi ya")) return "Transfiya";
        if (coincideAlias(normal, "qr")) return "QR";
        if (coincideAlias(normal, "bre b")) return "Bre-B · llave";
        if (coincideAlias(normal, "redeban")) return "Redeban";
        return "";
    }

    static String bancoDestinoExplicitoBreB(String texto) {
        Matcher menciones = BANCO_CUENTA.matcher(NormalizadorEntidades.menciones(normalizar(texto)));
        String banco = "";
        while (menciones.find()) {
            String encontrado = NormalizadorEntidades.clave(nombre(menciones.group(1)));
            if (!banco.isEmpty() && !banco.equals(encontrado)) return null;
            banco = encontrado;
        }
        return banco;
    }

    static Movimiento leer(String texto, String bancoConocido) {
        return leer(texto, bancoConocido, false);
    }

    static Movimiento leer(String texto, String bancoConocido, boolean permitirBreBEntranteSinBanco) {
        String normal = normalizar(texto);
        if (EXCLUIR.matcher(normal).find() || IRRELEVANTE.matcher(normal).find()
                || MONTO_NEGATIVO.matcher(texto).find()) return null;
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

        normal = NormalizadorEntidades.menciones(normal);
        String reportante = bancoConocido.isEmpty() ? entidad(BANCO_EMISOR.matcher(normal)) : bancoConocido;
        if (!bancoConocido.isEmpty()) {
            String conocido = NormalizadorEntidades.clave(bancoConocido);
            if (BANCO_MENCIONADO.matcher(conocido).matches()) reportante = nombre(conocido);
        }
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
        if (banco.isEmpty() && origen.isEmpty() && !(ingreso && permitirBreBEntranteSinBanco)) return null;
        if (origen.equals(banco)) origen = "";

        Matcher tarjeta = TARJETA.matcher(normal);
        String medio = "";
        if (!ingreso && tarjeta.find()) {
            medio = "Tarjeta";
            if ("credito".equals(tarjeta.group(1))) medio = "Tarjeta de crédito";
            if ("debito".equals(tarjeta.group(1))) medio = "Tarjeta de débito";
        }
        String canal = canalDePago(texto);
        return new Movimiento(banco, ingreso, monto, reportante, origen, canal.isEmpty() ? medio : canal);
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
            case "bancolombia a la mano": return "Bancolombia A la Mano";
            case "lulo bank": return "Lulo Bank";
            case "rappipay": return "RappiPay";
            case "scotiabank colpatria": return "Scotiabank Colpatria";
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
