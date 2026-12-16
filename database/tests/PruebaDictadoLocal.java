package co.registro.movimientos;

import java.util.Arrays;
import java.util.Collections;
import java.util.Objects;

public final class PruebaDictadoLocal {
    public static void main(String[] args) {
        igual(null, DictadoLocal.elegirIdioma(Collections.emptyList()));
        igual(null, DictadoLocal.elegirIdioma(Arrays.asList("en-US", null, "fr-FR")));
        igual("es-CO", DictadoLocal.elegirIdioma(Arrays.asList("es-ES", "es-419", "es_CO")));
        igual("es-419", DictadoLocal.elegirIdioma(Arrays.asList("es-ES", "es-419", "es-MX")));
        igual("es-ES", DictadoLocal.elegirIdioma(Arrays.asList("en-US", "es-ES")));
    }

    private static void igual(String esperado, String real) {
        if (!Objects.equals(esperado, real)) throw new AssertionError(esperado + " != " + real);
    }
}
