package co.registro.movimientos;

import java.time.LocalDate;
import org.json.JSONObject;

public final class PruebaFechas176 {
    public static void main(String[] args) throws Exception {
        LocalDate primera = LocalDate.of(2026, 12, 31);
        Compromiso c = new Compromiso("test", "Seguro", 42_000, primera, 0, 0, LocalDate.of(2027, 2, 27));
        if (c.cuotasProgramadas() != 2 || !c.ultima().equals(LocalDate.of(2027, 1, 31))
                || c.pendientesHasta(LocalDate.of(2027, 3, 1)) != 2L) throw new AssertionError("Corte inclusivo");
        c = c.cambiarPagadas(2);
        if (!c.terminado() || c.siguiente() != null || c.pendienteCent() != 0L) throw new AssertionError("Fin");
        c = new Compromiso("test", "Seguro", 42_000, primera, 0, 0, LocalDate.of(2027, 2, 28));
        if (c.cuotasProgramadas() != 3 || c.pendientesHasta(LocalDate.of(2027, 2, 5)) != 2L)
            throw new AssertionError("Último día del mes");
        if (Inicio.alertaNueva(79, 100, 0) != 0 || Inicio.alertaNueva(80, 100, 0) != 1
                || Inicio.alertaNueva(85, 100, 1) != 0 || Inicio.alertaNueva(100, 100, 1) != 2
                || Inicio.alertaNueva(101, 100, 3) != 0 || Inicio.alertaNueva(80, 101, 0) != 0)
            throw new AssertionError("Alertas de presupuesto");
        JSONObject ejemplo = new JSONObject().put("motivo","Café de la mañana")
            .put("comercio","Dulcería").put("cuentaDestino","Ahorros").put("categoria","Compras");
        if (!Inicio.buscarMovimiento(ejemplo, "cafe ahorros") || !Inicio.buscarMovimiento(ejemplo, "dulce compras")
                || Inicio.buscarMovimiento(ejemplo, "mercado")) throw new AssertionError("Búsqueda local");
        System.out.println("12 comprobaciones de fechas, compromisos, búsqueda y alertas");
    }
}
