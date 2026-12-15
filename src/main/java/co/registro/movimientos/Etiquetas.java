package co.registro.movimientos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class Etiquetas {
    private Etiquetas() {}

    static String nombre(String texto) {
        String nombre = texto.trim().replaceFirst("^#+", "").trim().replaceAll("\\s+", " ");
        if (nombre.length() > 40 || Movimiento.normalizarAlias(nombre).isEmpty()
                || nombre.indexOf(',') >= 0 || nombre.indexOf(';') >= 0
                || nombre.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Usa una etiqueta de hasta 40 caracteres, sin comas ni punto y coma.");
        }
        return nombre;
    }

    static List<String> leer(String texto) {
        Map<String, String> nombres = new LinkedHashMap<>();
        for (String fragmento : texto.split("[,;\\r\\n]")) {
            if (fragmento.trim().isEmpty()) continue;
            String nombre = nombre(fragmento);
            nombres.putIfAbsent(Movimiento.normalizarAlias(nombre), nombre);
        }
        return new ArrayList<>(nombres.values());
    }

    static boolean coincide(String nombres, String buscada) {
        String clave = Movimiento.normalizarAlias(buscada);
        if (clave.isEmpty()) return false;
        for (String nombre : nombres.split(","))
            if (clave.equals(Movimiento.normalizarAlias(nombre))) return true;
        return false;
    }
}
