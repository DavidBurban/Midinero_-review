package co.registro.movimientos;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Locale;

final class NavegacionLocal {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu", Locale.ROOT)
        .withResolverStyle(ResolverStyle.STRICT);
    static final int HISTORIAL_PAGINA = 50;
    private NavegacionLocal() { }

    static LocalDate fechaEscrita(String entrada) {
        if (!entrada.matches("[0-9]{2}/[0-9]{2}/[0-9]{4}"))
            throw new IllegalArgumentException("Usa exactamente dd/mm/aaaa, por ejemplo 05/12/2026.");
        try {
            LocalDate fecha = LocalDate.parse(entrada, FECHA);
            if (fecha.getYear() < 1) throw new IllegalArgumentException("El año empieza en 0001.");
            return fecha;
        } catch (java.time.format.DateTimeParseException error) {
            throw new IllegalArgumentException("Esa fecha no existe. No se guardó ningún cambio.");
        }
    }

    static boolean coincide(String etiqueta, String consulta) {
        String normal = Movimiento.normalizarAlias(etiqueta);
        for (String palabra : Movimiento.normalizarAlias(consulta).split(" "))
            if (!palabra.isEmpty() && !normal.contains(palabra)) return false;
        return true;
    }

    // Coincide en dirección y desempates con ORDER BY de Registro.consultar(...).
    static final String LIMITE_HISTORIAL = " AND (m.fecha<? OR (m.fecha=? AND m.registrado_ms<?)"
        + " OR (m.fecha=? AND m.registrado_ms=? AND m.id>?))";
}
