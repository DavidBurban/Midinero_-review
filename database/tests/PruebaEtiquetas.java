package co.registro.movimientos;

import java.io.StringReader;
import java.util.Arrays;
import org.json.JSONObject;

public final class PruebaEtiquetas {
    public static void main(String[] args) throws Exception {
        igual(Arrays.asList("Vacaciones", "Mamá", "Viaje familiar"),
            Etiquetas.leer("#Vacaciones, Mamá, #MAMA;Viaje familiar"));
        igual(true, Etiquetas.coincide("Mamá, Viaje familiar", "#mama"));
        igual(false, Etiquetas.coincide("Mamá, Viaje familiar", "#viaje"));
        igual(false, Etiquetas.coincide("", "#"));
        JSONObject movimiento = new JSONObject().put("motivo", "Almuerzo")
            .put("etiquetas", "Mamá, Viaje familiar");
        igual(true, Inicio.buscarMovimiento(movimiento, "#Viaje familiar"));
        igual(false, Inicio.buscarMovimiento(movimiento, "#Almuerzo"));
        igual(true, Inicio.buscarMovimiento(movimiento, "almuerzo mamá"));

        ImportacionCsv.Archivo archivo = ImportacionCsv.leer(new StringReader(
            "Date,Amount,Tags\n2026-12-01,30000,\"#Viaje, #Viaje;Hotel\""));
        ImportacionCsv.Fila fila = ImportacionCsv.preparar(archivo, archivo.columnas, false, true, "COP").movimientos.get(0);
        igual(Arrays.asList("Viaje", "Hotel"), fila.etiquetas);
        System.out.println("Etiquetas: acentos, filtrado exacto, nombres duplicados e importación comprobados.");
    }

    private static void igual(Object esperado, Object real) {
        if (!esperado.equals(real)) throw new AssertionError(esperado + " != " + real);
    }
}
