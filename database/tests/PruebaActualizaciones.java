package co.registro.movimientos;

import java.nio.file.Files;
import java.nio.file.Path;

public final class PruebaActualizaciones {
    public static void main(String[] args) throws Exception {
        String estable = Files.readString(Path.of("distribucion/estable.json"));
        String review = Files.readString(Path.of("distribucion/review.json"));
        String paqueteEstable = "co.registro.movimientos";
        String paqueteReview = "co.registro.movimientos.prueba";
        Actualizaciones.Version promocion = Actualizaciones.leer(estable, "estable", paqueteEstable, 14);
        if (promocion.codigo != 16 || !"1.4".equals(promocion.nombre)) throw new AssertionError();
        Actualizaciones.Version preview = Actualizaciones.leer(review, "review", paqueteReview, 26);
        if (preview.codigo != 34 || !"1.7.9".equals(preview.nombre)) throw new AssertionError();
        Actualizaciones.Version desdeCompilacionInterna =
            Actualizaciones.leer(review, "review", paqueteReview, 19);
        if (desdeCompilacionInterna == null || desdeCompilacionInterna.codigo != preview.codigo)
            throw new AssertionError();
        if (Actualizaciones.leer(review, "review", paqueteReview, 34) != null) throw new AssertionError();
        if (Actualizaciones.leer(estable, "estable", paqueteEstable, 16) != null) throw new AssertionError();
        rechazar(estable, "review", paqueteReview);
        rechazar(review, "estable", paqueteEstable);
        rechazar(review, "review", paqueteEstable);
        rechazar(review.replace("https:", "http:"), "review", paqueteReview);
        System.out.println("9 casos de actualizaciones correctos");
    }

    private static void rechazar(String json, String canal, String paquete) throws Exception {
        try {
            Actualizaciones.leer(json, canal, paquete, 13);
            throw new AssertionError("Aceptó una fuente inválida");
        } catch (java.io.IOException | IllegalArgumentException esperado) {}
    }
}
