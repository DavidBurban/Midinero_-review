package co.registro.movimientos;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

final class ClavePrivadaAviso {
    private static final String HEX = "0123456789abcdef";
    private ClavePrivadaAviso() {}

    // Android tags may contain app-supplied identifiers. Store a dedupe token, not the raw tag.
    // This is data minimization, not encryption or a guarantee of anonymity.
    static String minimizada(String valor) {
        if (valor.isEmpty()) return valor;
        try {
            byte[] resumen = MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8));
            StringBuilder salida = new StringBuilder("android-sha256:");
            for (byte b : resumen) salida.append(HEX.charAt((b & 255) >>> 4)).append(HEX.charAt(b & 15));
            return salida.toString();
        } catch (NoSuchAlgorithmException imposibleEnAndroid) {
            throw new IllegalStateException("Android no pudo minimizar el identificador de aviso",
                imposibleEnAndroid);
        }
    }
}
