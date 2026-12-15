package co.registro.movimientos;

import java.time.LocalDate;
import java.util.List;

public final class PruebaExperiencia {
    public static void main(String[] args) {
        LocalDate hoy = LocalDate.of(2026, 11, 14);
        List<AsistenteMonai.Parte> gastos = AsistenteMonai.interpretarLote("15k almuerzo y 4k café en Nequi", hoy);
        if (gastos.size() != 2 || gastos.get(0).lectura.montoCent != 1_500_000
                || gastos.get(1).lectura.montoCent != 400_000 || !gastos.get(0).texto.endsWith(" en Nequi"))
            throw new AssertionError("Lote sin monto o cuenta compartida");
        gastos = AsistenteMonai.interpretarLote("15k pan y queso; recibí 20k de Ana", hoy);
        if (gastos.size() != 2 || gastos.get(1).lectura.tipo != AsistenteMonai.Tipo.INGRESO)
            throw new AssertionError("Lote mixto con conjunción en el motivo");
        if (!AsistenteMonai.interpretarLote("15k; xxx", hoy).isEmpty()
                || !AsistenteMonai.interpretarLote("15k + 4k de almuerzo", hoy).isEmpty()
                || !AsistenteMonai.interpretarLote("pagué 4k;", hoy).isEmpty())
            throw new AssertionError("Lote incompleto o suma ordinaria");
        Alcancia meta = new Alcancia(null, "Viaje", 100_000, 25_000,
            LocalDate.of(2026, 12, 5), "✈", "COP");
        if (meta.sugerencia(hoy, true) != 37_500 || meta.sugerencia(hoy, false) != 75_000)
            throw new AssertionError("Cortes de ahorro erróneos");
        if (meta.sugerencia(LocalDate.of(2026, 12, 6), true) != 75_000)
            throw new AssertionError("Saldo de una meta vencida");
        System.out.println("7 casos de lotes y alcancías correctos");
    }
}
