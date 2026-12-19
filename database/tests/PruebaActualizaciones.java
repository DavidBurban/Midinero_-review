package co.registro.movimientos;

import java.nio.file.Files;
import java.nio.file.Path;

public final class PruebaActualizaciones {
    public static void main(String[] args) throws Exception {
        String estable = Files.readString(Path.of("distribucion/estable.json"));
        String review = Files.readString(Path.of("distribucion/review.json"));
        String paqueteEstable = "co.registro.movimientos";
        String paqueteReview = "co.registro.movimientos.prueba";
        Actualizaciones.Version promocion = Actualizaciones.leer(estable, "estable", paqueteEstable, 16);
        if (promocion.codigo != 36 || !"1.7.10".equals(promocion.nombre)) throw new AssertionError();
        Actualizaciones.Version preview = Actualizaciones.leer(review, "review", paqueteReview, 41);
        if (preview.codigo != 54 || !"1.7.34".equals(preview.nombre)) throw new AssertionError();
        Actualizaciones.Version desdeCompilacionInterna =
            Actualizaciones.leer(review, "review", paqueteReview, 19);
        if (desdeCompilacionInterna == null || desdeCompilacionInterna.codigo != preview.codigo)
            throw new AssertionError();
        if (Actualizaciones.leer(review, "review", paqueteReview, 54) != null) throw new AssertionError();
        if (Actualizaciones.leer(estable, "estable", paqueteEstable, 36) != null) throw new AssertionError();
        rechazar(estable, "review", paqueteReview);
        rechazar(review, "estable", paqueteEstable);
        rechazar(review, "review", paqueteEstable);
        rechazar(review.replace("https:", "http:"), "review", paqueteReview);
        long marca = 1_000_000_000L;
        long seisHoras = java.util.concurrent.TimeUnit.HOURS.toMillis(6);
        if (!Actualizaciones.venceConsulta(marca, 0L)
                || Actualizaciones.venceConsulta(marca + seisHoras - 1L, marca)
                || !Actualizaciones.venceConsulta(marca + seisHoras, marca)
                || !Actualizaciones.venceConsulta(marca - 1L, marca))
            throw new AssertionError("Control de comprobación al iniciar");
        System.out.println("13 casos de actualizaciones correctos");
    }

    private static void rechazar(String json, String canal, String paquete) throws Exception {
        try {
            Actualizaciones.leer(json, canal, paquete, 13);
            throw new AssertionError("Aceptó una fuente inválida");
        } catch (java.io.IOException | IllegalArgumentException esperado) {}
    }
}
