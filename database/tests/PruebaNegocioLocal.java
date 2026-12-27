package co.registro.movimientos;
import java.math.BigDecimal;
import org.json.JSONObject;

public final class PruebaNegocioLocal {
    private static JSONObject movimiento(String id, String tipo, String moneda, String cuenta, String estado) throws Exception {
        return new JSONObject().put("id", id).put("tipo", tipo).put("moneda", moneda).put("cuentaOrigenId", cuenta)
            .put("estado", estado).put("monto", "1234.56").put("transferenciaId", "");
    }

    public static void main(String[] args) throws Exception {
        comprobar(NegocioExtrasLocal.centavos("0,50") == 50, "centavos");
        invalido(() -> NegocioExtrasLocal.centavos("1.000"));
        invalido(() -> NegocioExtrasLocal.centavos("-123"));
        int[] conteo = new int[NegocioExtrasLocal.DENOMINACIONES_COP.length];
        conteo[0] = 2; conteo[8] = 4;
        comprobar(NegocioExtrasLocal.arqueo(conteo) == 20080000, "arqueo por denominaciones");
        conteo[0] = -1; invalido(() -> NegocioExtrasLocal.arqueo(conteo));
        comprobar(new BigDecimal("-2490.00").equals(NegocioExtrasLocal.hora(-373500, 90)), "turno con pérdida");
        comprobar(new BigDecimal("18000.00").equals(NegocioExtrasLocal.hora(900000, 30)), "turno con utilidad");
        invalido(() -> NegocioExtrasLocal.hora(150000, 0));
        JSONObject entrada = movimiento("ing", "ingreso", "COP", "", "completo");
        JSONObject salida = movimiento("gasto", "gasto", "COP", "cuenta-a", "completo").put("gmfCent", 300);
        JSONObject cargo = movimiento("cargo", "gasto", "COP", "cuenta-a", "completo");
        JSONObject traslado = movimiento("traslado", "transferencia", "COP", "cuenta-a", "completo");
        JSONObject pendiente = movimiento("pend", "gasto", "COP", "cuenta-a", "parcial");
        JSONObject internacional = movimiento("int", "gasto", "USD", "cuenta-a", "completo");
        comprobar(NegocioExtrasLocal.admiteMarca(entrada, 1) && NegocioExtrasLocal.admiteMarca(entrada, 3)
            && !NegocioExtrasLocal.admiteMarca(entrada, 2), "aporte y venta explícitos");
        comprobar(NegocioExtrasLocal.admiteMarca(salida, 2) && !NegocioExtrasLocal.admiteMarca(salida, 3), "retiro separado de la venta");
        comprobar(NegocioExtrasLocal.admiteMarca(traslado, 1) && NegocioExtrasLocal.admiteMarca(traslado, 2)
            && !NegocioExtrasLocal.admiteTurno(traslado, "COP"), "traslado etiquetable sin sumarlo al turno");
        comprobar(NegocioExtrasLocal.admiteTurno(salida, "COP") && !NegocioExtrasLocal.admiteTurno(internacional, "COP")
            && !NegocioExtrasLocal.admiteTurno(pendiente, "COP"), "turno con entradas reales en una sola moneda");
        comprobar(NegocioExtrasLocal.admiteCargo(salida, cargo)
            && !NegocioExtrasLocal.admiteCargo(salida, salida)
            && !NegocioExtrasLocal.admiteCargo(salida, internacional)
            && !NegocioExtrasLocal.admiteCargo(salida, pendiente)
            && !NegocioExtrasLocal.admiteCargo(salida, movimiento("b", "gasto", "COP", "cuenta-b", "completo")),
            "comparación GMF explícita en la misma cuenta");
        comprobar(NegocioExtrasLocal.movimientoCent(cargo)-salida.optLong("gmfCent") == 123156, "diferencia de cargo");
        System.out.println("Negocio local: denominaciones, neto firmado, marcas y GMF verificados.");
    }
    private static void comprobar(boolean pasa, String msg) { if (!pasa) throw new AssertionError(msg); }
    private static void invalido(Runnable intento) {
        try { intento.run(); throw new AssertionError("se aceptó un valor inválido"); }
        catch (IllegalArgumentException esperado) { }
    }
}
