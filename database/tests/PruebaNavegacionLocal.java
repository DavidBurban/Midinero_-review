package co.registro.movimientos;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Map;

public final class PruebaNavegacionLocal {
    public static void main(String[] args) throws Exception {
        ok(NavegacionLocal.coincide("Cuentas y categorías", "CUENTAS categoria")
            && !NavegacionLocal.coincide("Cuentas y categorías", "almuerzo")
            && NavegacionLocal.coincide("Ajustes del permiso", ""), "busca etiquetas, no movimientos");
        ok(NavegacionLocal.fechaEscrita("29/02/2028").equals(LocalDate.of(2028, 2, 29)), "fecha válida");
        for (String fecha : Arrays.asList("29/02/2026", "31/04/2028", "1/02/2028", "2028-02-01", "01/02/0000", " 01/02/2028")) {
            try { NavegacionLocal.fechaEscrita(fecha); throw new AssertionError("aceptó " + fecha); }
            catch (IllegalArgumentException esperado) { }
        }
        RefrescoOpcional<String> lote = new RefrescoOpcional<>();
        lote.agregar("balance", new int[]{1, 2, 2}); lote.agregar("categorias", new int[]{4});
        lote.agregar("balance", new int[]{1, 3});
        Map<String, int[]> todo = lote.tomar();
        ok(Arrays.equals(todo.get("balance"), new int[]{1,2,3})
            && Arrays.equals(todo.get("categorias"), new int[]{4}) && lote.tomar().isEmpty(), "unión por proveedor sin pérdida");
        lote.agregar("balance", new int[]{8});
        ok(Arrays.equals(lote.tomar().get("balance"), new int[]{8}), "trabajo que llega después inicia otro lote");
        ok(EspacioMiDinero.requerido(100, 2) == EspacioMiDinero.RESERVA + 200
            && EspacioMiDinero.alcanza(EspacioMiDinero.RESERVA + 100L, 100, 1)
            && !EspacioMiDinero.alcanza(EspacioMiDinero.RESERVA + 99L, 100, 1), "límites de espacio");
        ok(EspacioMiDinero.tamanoRestaurar(-1) == EspacioMiDinero.MAX_RESTAURAR
            && EspacioMiDinero.tamanoRestaurar(4096) == 4096, "tamaños conocidos y no declarados");
        try { EspacioMiDinero.tamanoRestaurar(EspacioMiDinero.MAX_RESTAURAR + 1);
            throw new AssertionError("aceptó archivo declarado demasiado grande"); }
        catch (IOException esperado) { }
        File lleno = new File(".") { @Override public long getUsableSpace() { return 0; } };
        ByteArrayOutputStream simulado = new ByteArrayOutputStream();
        try (OutputStream limitado = EspacioMiDinero.limitarRestauracion(simulado, lleno)) {
            try { limitado.write(1); throw new AssertionError("escribió sin espacio"); }
            catch (IOException esperado) { }
        }
        ok(simulado.size() == 0, "falta de espacio frena antes de escribir");
        System.out.println("Navegación local: búsqueda, fechas estrictas, coalescencia y límites probados.");
    }
    private static void ok(boolean test, String mensaje) { if (!test) throw new AssertionError(mensaje); }
}
