package co.registro.movimientos;

import java.util.LinkedHashMap;
import java.util.Map;

public final class PruebaNumeroHablado {
    public static void main(String[] args) {
        Map<String, String> casos = new LinkedHashMap<>();
        casos.put("Gasté quince mil pesos en almuerzo", "Gasté 15000 en almuerzo");
        casos.put("Recibí cien mil pesos en Bancolombia", "Recibí 100000 en Bancolombia");
        casos.put("Pagué cincuenta mil pesos de internet", "Pagué 50000 de internet");
        casos.put("ochenta mil pesos", "80000");
        casos.put("doscientos mil", "200000");
        casos.put("un millon doscientos mil pesos", "1200000");
        casos.put("veinticinco mil pesos", "25000");
        casos.put("treinta y cinco mil pesos", "35000");
        casos.put("novecientos mil pesos", "900000");
        casos.put("me pagaron doscientos mil pesos en efectivo", "me pagaron 200000 en efectivo");
        for (Map.Entry<String, String> caso : casos.entrySet()) {
            String real = NumeroHablado.convertir(caso.getKey());
            if (!caso.getValue().equals(real))
                throw new AssertionError(caso.getKey() + " -> " + real + " (esperado " + caso.getValue() + ")");
        }
        System.out.println(casos.size() + " casos de cantidades habladas correctos");
    }
}
