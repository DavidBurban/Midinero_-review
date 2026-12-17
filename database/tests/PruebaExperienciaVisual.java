package co.registro.movimientos;

public final class PruebaExperienciaVisual {
    public static void main(String[] args) {
        igual(ExperienciaVisual.CLASICA, ExperienciaVisual.guardada(null, false));
        igual(ExperienciaVisual.AZUL, ExperienciaVisual.guardada(null, true));
        igual(ExperienciaVisual.AZUL, ExperienciaVisual.guardada("desconocida", true));
        igual(5, ExperienciaVisual.values().length);
        igual(ExperienciaVisual.MARFIL, ExperienciaVisual.guardada("MARFIL", true));
        for (ExperienciaVisual modo : ExperienciaVisual.values()) {
            igual(modo, ExperienciaVisual.guardada(modo.name(), true));
            igual(modo, ExperienciaVisual.guardada(modo.name(), false));
            igual(modo != ExperienciaVisual.CLASICA, modo.moderna);
        }
    }

    private static void igual(Object esperado, Object real) {
        if (!esperado.equals(real)) throw new AssertionError(esperado + " != " + real);
    }
}
