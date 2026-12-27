package co.registro.movimientos;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Only explicit recipient-key labels on an incoming Bre-B receipt are evidence of a match. */
final class BreBComprobante {
    private static final Pattern CANAL = Pattern.compile("(?i)\\bbre[ \\t\\p{Pd}]+b\\b");
    private static final Pattern LLAVE = Pattern.compile(
        "^([ \\t]*(?:(?:tu|mi)[ \\t]+)?llave(?:[ \\t]+[^:=]{0,80})?)[ \\t]*[:=][ \\t]*(.*?)\\s*$",
        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern DESTINO = Pattern.compile(
        "^(?:tu llave|mi llave|llave(?: bre b)? (?:(?:de|del|de la) )?(?:destino|receptor[ae]?|destinatari[oa]|beneficiari[oa]))(?: bre b)?$");
    private static final Pattern ORIGEN = Pattern.compile(
        "^llave(?: bre b)? (?:(?:de|del|de la) )?(?:origen|emisor[ae]?|ordenante|remitente)(?: bre b)?$");
    private static final Pattern ENTRADA = Pattern.compile(
        "\\b(recibiste|te enviaron|recibida|recibido|recibio|abono recibido)\\b");
    private static final Pattern SALIDA = Pattern.compile(
        "\\b(enviaste|transferiste|pagaste|compraste|pago exitoso|transferencia enviada|envio exitoso|envio realizado)\\b");
    private static final Pattern NO_CONFIRMADO = Pattern.compile(
        "\\b(pendiente|rechazad[oa]|fallid[oa]|cancelad[oa]|revers[oa]|programad[oa]|solicitud|simulacion|no recibid[oa]|no exitosa?)\\b");
    private static final Pattern BANCO = Pattern.compile(
        "^[ \\t]*(?:banco|entidad)[ \\t]+(?:de[ \\t]+)?(?:destino|receptor[ae]?|destinatari[oa])[ \\t]*[:=][ \\t]*(.*?)\\s*$",
        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private BreBComprobante() {}

    static String normalizarLlave(String valor) {
        if (valor == null || valor.length() > 260) return null;
        String v = Normalizer.normalize(valor.trim(), Normalizer.Form.NFC);
        if (v.matches("[0-9]{4,18}")) return v;
        if (v.matches("\\+573[0-9]{9}")) return v.substring(3);
        if (v.matches("(?:@|)[a-zA-Z0-9][a-zA-Z0-9_.-]{1,49}") && (v.startsWith("@") || v.matches(".*[0-9].*"))) return v;
        if (v.length() <= 254 && v.matches("[a-zA-Z0-9_+.-]{1,64}@[a-zA-Z0-9-]+(?:\\.[a-zA-Z0-9-]+)+")) {
            int arroba = v.lastIndexOf('@');
            return v.substring(0, arroba) + v.substring(arroba).toLowerCase(Locale.ROOT);
        }
        return null;
    }

    static final class Lectura {
        final String textoSinLlaves;
        final String llaveDestino;
        final String bancoDestino;
        final boolean entrada;
        Lectura(String textoSinLlaves, String llaveDestino, String bancoDestino, boolean entrada) {
            this.textoSinLlaves = textoSinLlaves;
            this.llaveDestino = llaveDestino;
            this.bancoDestino = bancoDestino;
            this.entrada = entrada;
        }
    }

    static Lectura revisar(String texto) {
        if (texto == null || texto.length() > 12000 || !CANAL.matcher(texto).find()) return null;
        String llave = null;
        String banco = "";
        boolean duda = false;
        StringBuilder limpio = new StringBuilder(texto.length());
        for (String linea : texto.split("\\R", -1)) {
            Matcher campo = LLAVE.matcher(linea);
            if (campo.matches()) {
                String titulo = Movimiento.normalizarAlias(campo.group(1));
                if (DESTINO.matcher(titulo).matches()) {
                    String encontrada = normalizarLlave(campo.group(2));
                    if (encontrada == null || llave != null && !llave.equals(encontrada)) duda = true;
                    if (llave == null) llave = encontrada;
                } else if (!ORIGEN.matcher(titulo).matches()) {
                    // A bare label is not sufficient to establish transfer direction.
                    duda = true;
                }
                continue; // Never copy a labeled key into the proposed ledger text.
            }
            Matcher entidad = BANCO.matcher(linea);
            if (entidad.matches()) {
                String encontrada = NormalizadorEntidades.clave(entidad.group(1));
                if (encontrada.isEmpty() || !banco.isEmpty() && !banco.equals(encontrada)) duda = true;
                if (banco.isEmpty()) banco = encontrada;
            }
            if (limpio.length() > 0) limpio.append('\n');
            limpio.append(linea);
        }
        String sinLlaves = limpio.toString();
        String normal = Movimiento.normalizar(sinLlaves);
        boolean entrada = ENTRADA.matcher(normal).find() && !SALIDA.matcher(normal).find()
            && !NO_CONFIRMADO.matcher(normal).find();
        String bancoPropio = Movimiento.bancoDestinoExplicitoBreB(sinLlaves);
        if (bancoPropio == null || !bancoPropio.isEmpty() && !banco.isEmpty() && !banco.equals(bancoPropio)) duda = true;
        if (duda) banco = "";
        else if (banco.isEmpty()) banco = bancoPropio;
        return new Lectura(sinLlaves, entrada && !duda ? llave : null, banco, entrada);
    }
}
