package co.registro.movimientos;

enum ExperienciaVisual {
    CLASICA("Clásica Verde", "Interfaz original", false),
    AZUL("Azul Liquid Glass", "Cristal zafiro y cielo", true),
    VERDE("Verde Liquid Glass", "Cristal bosque y jade", true),
    ROJA("Roja Liquid Glass", "Cristal granate y coral", true),
    MARFIL("Marfil diario", "Tarjetas claras y acento petróleo", true);

    final String titulo;
    final String descripcion;
    final boolean moderna;

    ExperienciaVisual(String titulo, String descripcion, boolean moderna) {
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.moderna = moderna;
    }

    static ExperienciaVisual guardada(String nombre, boolean antesAzul) {
        if (nombre != null) {
            for (ExperienciaVisual experiencia : values()) {
                if (experiencia.name().equals(nombre)) return experiencia;
            }
        }
        return antesAzul ? AZUL : CLASICA;
    }
}
