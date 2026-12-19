package co.registro.movimientos;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public final class PruebaPortabilidadMdc {
    public static void main(String[] argumentos) throws Exception {
        byte[] fuente = new byte[100_000];
        for (int i = 0; i < fuente.length; i++) fuente[i] = (byte)(i % 117);
        char[] claveFicticia = "solo-pruebas-ficticias".toCharArray();
        ByteArrayOutputStream fichero = new ByteArrayOutputStream();
        CifradoRespaldo.escribir(new ByteArrayInputStream(fuente), fichero, claveFicticia);
        ByteArrayOutputStream resultado = new ByteArrayOutputStream();
        CifradoRespaldo.leer(new ByteArrayInputStream(fichero.toByteArray()), resultado, claveFicticia);
        if (!Arrays.equals(fuente, resultado.toByteArray())) throw new AssertionError("Formato .mdc no conserva bytes");
        if (argumentos.length == 2) {
            Path origen = Path.of(argumentos[0]), restaurado = Path.of(argumentos[1]);
            ByteArrayOutputStream copia = new ByteArrayOutputStream();
            try (InputStream entrada = Files.newInputStream(origen)) {
                CifradoRespaldo.escribir(entrada, copia, claveFicticia);
            }
            try (OutputStream salida = Files.newOutputStream(restaurado)) {
                CifradoRespaldo.leer(new ByteArrayInputStream(copia.toByteArray()), salida, claveFicticia);
            }
        }
        System.out.println("Formato MDC: copia original preservada byte a byte.");
    }
}
