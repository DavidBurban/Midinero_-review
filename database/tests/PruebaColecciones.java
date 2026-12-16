package co.registro.movimientos;

import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

public final class PruebaColecciones {
    public static void main(String[] args) throws Exception {
        JSONArray movimientos = new JSONArray()
            .put(movimiento("gasto", "completo", "4500", "COP", "Manual"))
            .put(movimiento("ingreso", "completo", "15000", "COP", "Manual"))
            .put(movimiento("gasto", "por_confirmar", "9000", "COP", "Aviso"))
            .put(movimiento("gasto", "completo", "40.98", "USD", "Manual"))
            .put(movimiento("gasto", "completo", "50000", "COP", "Conciliación"))
            .put(movimiento("transferencia", "completo", "50000", "COP", "Manual"));
        Map<String, Registro.ResumenMensual> resumen = Registro.resumenColeccion(movimientos);
        if (resumen.size() != 2) throw new AssertionError("Se mezclaron monedas");
        Registro.ResumenMensual cop = resumen.get("COP");
        if (cop.ingresosCent != 1_500_000 || cop.gastosCent != 450_000 || cop.pendientes != 1) {
            throw new AssertionError("Totales confirmados y pendientes en COP");
        }
        if (resumen.get("USD").gastosCent != 4098) throw new AssertionError("Precisión en USD");
    }

    private static JSONObject movimiento(String tipo, String estado, String monto, String moneda,
                                         String origen) throws Exception {
        return new JSONObject().put("tipo", tipo).put("estado", estado).put("monto", monto)
            .put("moneda", moneda).put("origen", origen);
    }
}
