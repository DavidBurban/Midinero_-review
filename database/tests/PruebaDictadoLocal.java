package co.registro.movimientos;

import java.nio.file.Files;
import java.nio.file.Path;

/** Verifica que Review siempre usa español colombiano y distribuye el modelo local. */
public final class PruebaDictadoLocal {
    public static void main(String[] args) throws Exception {
        if (!"es-CO".equals(DictadoLocal.IDIOMA)) throw new AssertionError("Idioma de dictado");
        Path modelo = Path.of("src/review/assets/voz/vosk-model-small-es-0.42.zip");
        if (!Files.isRegularFile(modelo)) throw new AssertionError("Falta el modelo empaquetado");
        if (Files.size(modelo) < 30_000_000L) throw new AssertionError("El modelo parece incompleto");
        System.out.println("Dictado: es-CO y modelo local empaquetado");
    }
}
