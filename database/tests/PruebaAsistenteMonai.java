package co.registro.movimientos;

import java.time.LocalDate;
import java.util.Objects;

import static co.registro.movimientos.AsistenteMonai.Tipo.GASTO;
import static co.registro.movimientos.AsistenteMonai.Tipo.INGRESO;
import static co.registro.movimientos.AsistenteMonai.Tipo.TRANSFERENCIA;

public final class PruebaAsistenteMonai {
    private static final LocalDate HOY = LocalDate.of(2026, 11, 19);
    private static int casos;

    public static void main(String[] args) {
        movimiento("Gasté $15.000 en almuerzo", 1_500_000, GASTO);
        movimiento("15000 de la ruta", 1_500_000, GASTO);
        movimiento("Pagué 15 mil del plan celular", 1_500_000, GASTO);
        movimiento("Pagué $15.000.", 1_500_000, GASTO);
        movimiento("18k almuerzo en Nequi", 1_800_000, GASTO);
        movimiento("Compré mercado por 20 lucas", 2_000_000, GASTO);
        movimiento("Me pagaron 1.5 millones de nómina", 150_000_000, INGRESO);
        movimiento("12k + 3k en el D1", 1_500_000, GASTO);
        movimiento("Me cobraron $24,500.00 por PSE", 2_450_000, GASTO);
        movimiento("Me entró COP 3.500,25 de intereses", 350_025, INGRESO);
        movimiento("Recibí 100000 a mi Nequi", 10_000_000, INGRESO);
        movimiento("Me consignaron 80 mil en Daviplata", 8_000_000, INGRESO);
        movimiento("Vendí una chaqueta en 50k", 5_000_000, INGRESO);
        movimiento("35.000 de gasolina con tarjeta de Nu Colombia", 3_500_000, GASTO);
        movimiento("Pagué 7 lucas de pasajes", 700_000, GASTO);
        movimiento("1,25 millones de quincena me pagaron", 125_000_000, INGRESO);
        movimiento("1k+2k+3k para las onces", 600_000, GASTO);
        movimiento("Me cobraron COP $980 del parqueadero", 98_000, GASTO);
        movimiento("Pagué 22k por Nequi ayer", 2_200_000, GASTO, HOY.minusDays(1), "", "");
        movimiento("Compré $6.200 de frutas antier", 620_000, GASTO, HOY.minusDays(2), "", "");
        movimiento("Pagué $5.000 el 17/11/2026 a las 20:04", 500_000, GASTO, HOY.minusDays(2), "", "");
        movimiento("Recibí $1.234.567 el 2026-11-17", 123_456_700, INGRESO, HOY.minusDays(2), "", "");
        movimiento("Pasé 35 mil de Bancolombia a Nequi", 3_500_000, TRANSFERENCIA, HOY, "bancolombia", "nequi");
        movimiento("Transferí 45k de Nu a Daviplata", 4_500_000, TRANSFERENCIA, HOY, "nu colombia", "daviplata");
        movimiento("Saqué de Bancolombia a Efectivo 80 lucas", 8_000_000, TRANSFERENCIA, HOY, "bancolombia", "efectivo");
        movimiento("Consigné de Efectivo hacia BBVA 100 mil", 10_000_000, TRANSFERENCIA, HOY, "efectivo", "bbva");
        movimiento("Recibiste 50k de una transferencia", 5_000_000, INGRESO);
        movimiento("Carulla\nSubtotal 20.000\nTOTAL a pagar: $23.800\nFecha 17/11/26\nReferencia 98765",
            2_380_000, GASTO, HOY.minusDays(2), "", "");
        rechazar("Gasté -$15.000");
        rechazar("Gasté 15k y 3k");
        rechazar("Me cobraron $20.000 y $15.000");
        rechazar("Compré 20k el 31/11/2026");
        rechazar("Compra rechazada por $21.000");
        rechazar("Tu clave dinámica es 120750");
        rechazar("Pagué cero pesos");
        rechazar("12k +");
        rechazar("Compré $0");
        consulta("¿Cuánto gasté hoy?", AsistenteMonai.Consulta.HOY);
        consulta("Cuánto gasté este mes", AsistenteMonai.Consulta.MES);
        consulta("¿Cuánto llevo en Mercado?", AsistenteMonai.Consulta.CATEGORIA);
        consulta("¿Cuánto me queda disponible?", AsistenteMonai.Consulta.DISPONIBLE);
        consulta("Qué pagos tengo pendientes", AsistenteMonai.Consulta.PENDIENTES);
        consulta("¿Cuánto puedo gastar hoy?", AsistenteMonai.Consulta.DIARIO);
        consulta("Resumen de gastos hormiga", AsistenteMonai.Consulta.HORMIGA);
        consulta("¿Cómo voy este mes?", AsistenteMonai.Consulta.MES);
        consulta("¿Cómo va mi ritmo frente al mes anterior?", AsistenteMonai.Consulta.RITMO);
        AsistenteMonai.Interpretacion aviso = AsistenteMonai.interpretarAviso(
            "Bancolombia: transferiste $24,500.00 desde tu cuenta *4315 a Infinia S.A.S.-PXT el 17/11/26 a las 20:53. Dudas al 018000912345.",
            HOY, 2_450_000, GASTO, "Bancolombia", "");
        igual(HOY.minusDays(2), aviso.fecha, "fecha bancaria");
        igual("Bancolombia", aviso.origen, "banco emisor");
        igual(2_450_000L, aviso.montoCent, "monto bancario");
        igual("Infinia S.A.S.-PXT", aviso.motivo, "comercio del aviso");
        casos++;
        System.out.println(casos + " casos de español colombiano y comprobantes correctos");
    }

    private static void rechazar(String frase) {
        igual(null, AsistenteMonai.interpretar(frase, HOY), frase);
        casos++;
    }

    private static void movimiento(String frase, long cent, AsistenteMonai.Tipo tipo) {
        movimiento(frase, cent, tipo, HOY, "", "");
    }

    private static void movimiento(String frase, long cent, AsistenteMonai.Tipo tipo, LocalDate fecha,
                                   String origen, String destino) {
        AsistenteMonai.Interpretacion resultado = AsistenteMonai.interpretar(frase, HOY);
        if (resultado == null) throw new AssertionError("Sin resultado para " + frase);
        igual(cent, resultado.montoCent, frase);
        igual(tipo, resultado.tipo, frase);
        igual(fecha, resultado.fecha, frase);
        igual(origen, resultado.origen, frase);
        igual(destino, resultado.destino, frase);
        casos++;
    }

    private static void consulta(String frase, AsistenteMonai.Consulta espera) {
        igual(espera, AsistenteMonai.consulta(frase), frase);
        casos++;
    }

    private static void igual(Object espera, Object actual, String frase) {
        if (!Objects.equals(espera, actual)) throw new AssertionError(frase + " → " + actual + ", esperado " + espera);
    }
}
