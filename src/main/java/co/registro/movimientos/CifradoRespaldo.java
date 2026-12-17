package co.registro.movimientos;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/** Formato 1: salt aleatorio, PBKDF2 y bloques AES-GCM autenticados, incluido el final. */
final class CifradoRespaldo {
    private static final byte[] FIRMA = "MDENC001".getBytes(StandardCharsets.US_ASCII);
    private static final int BLOQUE = 64 * 1024;
    private static final int ETIQUETA = 16;
    private static final int LIMITE = 4096;
    private static final int SALT = 16;
    private static final int PREFIJO = 8;

    private CifradoRespaldo() {}

    static void escribir(InputStream origen, OutputStream destino, char[] clave) throws IOException {
        byte[] cabecera = new byte[FIRMA.length + SALT + PREFIJO];
        new SecureRandom().nextBytes(cabecera);
        System.arraycopy(FIRMA, 0, cabecera, 0, FIRMA.length);
        DataOutputStream salida = new DataOutputStream(destino);
        try {
            SecretKeySpec llave = llave(clave, cabecera);
            salida.write(cabecera);
            byte[] buffer = new byte[BLOQUE];
            for (int orden = 0; orden <= LIMITE; orden++) {
                int n = llenar(origen, buffer);
                if (orden == LIMITE && n != 0) throw new IOException("El respaldo excede el tamaño admitido.");
                salida.writeInt(n);
                salida.write(operar(Cipher.ENCRYPT_MODE, llave, cabecera, orden, n, buffer, n));
                if (n == 0) {
                    salida.flush();
                    return;
                }
            }
        } catch (GeneralSecurityException error) {
            throw new IOException("No se pudo cifrar el respaldo.", error);
        }
    }

    static void leer(InputStream origen, OutputStream destino, char[] clave) throws IOException {
        DataInputStream entrada = new DataInputStream(origen);
        byte[] cabecera = new byte[FIRMA.length + SALT + PREFIJO];
        entrada.readFully(cabecera);
        if (!Arrays.equals(FIRMA, Arrays.copyOf(cabecera, FIRMA.length)))
            throw new IOException("El archivo no es un respaldo cifrado de Mi Dinero.");
        try {
            SecretKeySpec llave = llave(clave, cabecera);
            for (int orden = 0; orden <= LIMITE; orden++) {
                int n = entrada.readInt();
                if (n < 0 || n > BLOQUE || orden == LIMITE && n != 0) throw new IOException("Respaldo inválido.");
                byte[] datos = new byte[n + ETIQUETA];
                entrada.readFully(datos);
                byte[] plano = operar(Cipher.DECRYPT_MODE, llave, cabecera, orden, n, datos, datos.length);
                if (n == 0) {
                    if (entrada.read() != -1) throw new IOException("El archivo contiene datos adicionales.");
                    return;
                }
                destino.write(plano);
                Arrays.fill(plano, (byte) 0);
            }
        } catch (GeneralSecurityException error) {
            throw new IOException("Contraseña incorrecta o archivo alterado.", error);
        }
    }

    private static int llenar(InputStream origen, byte[] datos) throws IOException {
        int total = 0;
        while (total < datos.length) {
            int n = origen.read(datos, total, datos.length - total);
            if (n == -1) break;
            total += n;
        }
        return total;
    }

    private static byte[] operar(int modo, SecretKeySpec llave, byte[] cabecera, int orden, int n, byte[] datos,
                                 int longitud) throws GeneralSecurityException {
        byte[] nonce = ByteBuffer.allocate(12).put(cabecera, FIRMA.length + SALT, PREFIJO).putInt(orden).array();
        Cipher motor = Cipher.getInstance("AES/GCM/NoPadding");
        motor.init(modo, llave, new GCMParameterSpec(128, nonce));
        motor.updateAAD(cabecera);
        motor.updateAAD(ByteBuffer.allocate(4).putInt(n).array());
        return motor.doFinal(datos, 0, longitud);
    }

    private static SecretKeySpec llave(char[] clave, byte[] cabecera) throws GeneralSecurityException {
        if (clave == null || clave.length < 8 || clave.length > 256) throw new GeneralSecurityException();
        byte[] salt = Arrays.copyOfRange(cabecera, FIRMA.length, FIRMA.length + SALT);
        PBEKeySpec entrada = new PBEKeySpec(clave, salt, 600_000, 256);
        try {
            byte[] derivada = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(entrada).getEncoded();
            try {
                return new SecretKeySpec(derivada, "AES");
            } finally {
                Arrays.fill(derivada, (byte) 0);
            }
        } finally {
            entrada.clearPassword();
        }
    }
}
