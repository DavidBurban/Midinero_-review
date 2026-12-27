package co.registro.movimientos;

import java.time.LocalDate;

public final class PruebaAccesoRegistroReview {
    private static int total;

    static void check(boolean condition) {
        if (!condition) throw new AssertionError("Falló el caso " + (total + 1));
        total++;
    }

    public static void main(String[] args) {
        for (String codigo : new String[]{"completo", "parcial", "por_confirmar"}) {
            check(!AccesoRegistroReview.senal(codigo).isEmpty());
            check(!AccesoRegistroReview.etiqueta(codigo).isEmpty());
        }
        check("!".equals(AccesoRegistroReview.senal("desconocido")));
        AccesoRegistroReview.EdicionMonto undo = new AccesoRegistroReview.EdicionMonto();
        check(!undo.sePuedeDeshacer());
        undo.guardarAnterior("1500 + ");
        undo.deshacer(anterior -> {
            check(anterior.equals("1500 + "));
            undo.guardarAnterior("Valor artificial del TextWatcher");
        });
        check(!undo.sePuedeDeshacer());

        long ahora = 100_000_000;
        AccesoRegistroReview.BorradorLocal d =
            new AccesoRegistroReview.BorradorLocal(LocalDate.of(2026,12,18), "1500 + ", 1, ahora);
        AccesoRegistroReview.BorradorLocal recuperado =
            AccesoRegistroReview.BorradorLocal.leer(d.serializar(), ahora + 100);
        check(recuperado != null && recuperado.tipo == 1 && "1500 + ".equals(recuperado.monto)
            && recuperado.fecha.equals(d.fecha));
        check(AccesoRegistroReview.BorradorLocal.leer(d.serializar(), ahora + AccesoRegistroReview.RETENCION_MS) == null);
        check(AccesoRegistroReview.BorradorLocal.leer(d.serializar(), ahora - 1) == null);
        check(AccesoRegistroReview.BorradorLocal.leer(d.serializar().replace("1500 + ", "referencia"), ahora) == null);
        check(AccesoRegistroReview.BorradorLocal.leer(d.serializar().replace("\n1\n", "\n4\n"), ahora) == null);
        check(AccesoRegistroReview.BorradorLocal.leer(d.serializar() + "\nvalor extra", ahora) == null);
        check(AccesoRegistroReview.BorradorLocal.leer("corrupto", ahora) == null);
        System.out.println(total + " comprobaciones de estado, deshacer y recuperación");
    }
}
