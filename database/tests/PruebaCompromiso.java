package co.registro.movimientos;

import java.time.LocalDate;

public final class PruebaCompromiso {
    public static void main(String[] args) {
        LocalDate primera = LocalDate.of(2026, 11, 30);
        Compromiso fijo = new Compromiso("a", "Estudiante", 1_000_000, primera, 12, 0);
        if (fijo.totalCent() != 12_000_000 || fijo.pendienteCent() != 12_000_000) throw new AssertionError();
        if (!fijo.ultima().equals(LocalDate.of(2027, 10, 30))) throw new AssertionError();
        Compromiso mitad = fijo.cambiarPagadas(6);
        if (mitad.pendienteCent() != 6_000_000 || !mitad.siguiente().equals(LocalDate.of(2027, 5, 30))) {
            throw new AssertionError();
        }
        Compromiso terminado = fijo.cambiarPagadas(12);
        if (!terminado.terminado() || terminado.siguiente() != null || terminado.pendienteCent() != 0) {
            throw new AssertionError();
        }
        Compromiso mensual = new Compromiso("b", "Mensual", 1_000_000, LocalDate.of(2027, 1, 31), 0, 1);
        if (mensual.totalCent() != null || mensual.ultima() != null
                || !mensual.siguiente().equals(LocalDate.of(2027, 2, 28))
                || !mensual.cambiarPagadas(2).siguiente().equals(LocalDate.of(2027, 3, 31))) {
            throw new AssertionError();
        }
        try {
            fijo.cambiarPagadas(13);
            throw new AssertionError("Permitió pagar más cuotas que las pactadas");
        } catch (IllegalArgumentException esperado) {}
        System.out.println("6 escenarios de compromisos correctos");
    }
}
