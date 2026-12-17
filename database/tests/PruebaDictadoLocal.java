package co.registro.movimientos;

import java.nio.file.Files;
import java.nio.file.Path;

/** Verifica que Review ofrece un modelo español descargable, no incluido en la APK. */
public final class PruebaDictadoLocal {
    public static void main(String[] args) throws Exception {
        if (!"es-CO".equals(DictadoLocal.IDIOMA)) throw new AssertionError("Idioma de dictado");
        if (ModeloVozLocal.SHA256.length() != 64) throw new AssertionError("El modelo debe fijar SHA-256");
        if (ModeloVozLocal.TAMANO_DESCARGA < 30_000_000L) throw new AssertionError("Tamaño esperado del modelo incorrecto");
        if (Files.exists(Path.of("src/review/assets/voz"))) throw new AssertionError("El modelo no debe quedar empaquetable como asset");
        if (!ModeloVozLocal.URL_DESCARGA.startsWith("https://")) throw new AssertionError("La descarga debe usar HTTPS");
        System.out.println("Dictado es-CO: modelo HTTPS con SHA-256 fijado, descargable y fuera de la APK");
    }
}
