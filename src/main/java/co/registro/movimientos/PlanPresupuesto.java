package co.registro.movimientos;

import java.time.LocalDate;
import java.util.Map;

/** Regla sin datos Android ni escritura en el libro. Todos los montos están en centavos. */
final class PlanPresupuesto {
    enum Frecuencia {
        SEMANAL("Semanal"), QUINCENAL("Cada 15 días"), MENSUAL("Mensual");
        final String etiqueta;
        Frecuencia(String etiqueta) { this.etiqueta = etiqueta; }
        @Override public String toString() { return etiqueta; }
        LocalDate siguiente(LocalDate primera, int i) {
            if (this == MENSUAL) return primera.plusMonths(i);
            return primera.plusDays((this == SEMANAL ? 7L : 15L) * i);
        }
    }
    static final class Aporte {
        final int aportes;
        final long normal;
        final int conCentavoAdicional;
        Aporte(int aportes, long normal, int conCentavoAdicional) {
            this.aportes = aportes;
            this.normal = normal;
            this.conCentavoAdicional = conCentavoAdicional;
        }
    }
    private PlanPresupuesto() {}

    static LocalDate inicioMovil(LocalDate hoy, int dias) {
        if (dias != 30 && dias != 90) throw new IllegalArgumentException("Periodo inválido");
        return hoy.minusDays(dias - 1);
    }

    static Aporte aporte(long faltante, LocalDate primera, LocalDate limite, Frecuencia frecuencia) {
        if (faltante < 0 || primera.isAfter(limite) || limite.isAfter(primera.plusYears(20)))
            throw new IllegalArgumentException("Usa una fecha final igual o posterior, hasta 20 años desde el primer aporte.");
        if (faltante == 0) return new Aporte(0, 0, 0);
        int total = 0;
        while (!frecuencia.siguiente(primera, total).isAfter(limite)) total++;
        // Evita aportes de cero si faltan menos centavos que fechas disponibles.
        int usados = (int) Math.min(total, faltante);
        return new Aporte(usados, faltante / usados, (int) (faltante % usados));
    }

    static long equivalenteMensual(long anual) {
        if (anual < 0) throw new IllegalArgumentException("Monto inválido");
        return anual / 12 + (anual % 12 >= 6 ? 1 : 0);
    }

    /** Estados diarios: 0 esencial, 1 opcional, 2 sin clasificar (prioriza incertidumbre). */
    static int racha(LocalDate hoy, LocalDate inicio, Map<LocalDate, Integer> estados) {
        int total = 0;
        for (LocalDate dia = hoy.minusDays(1); !dia.isBefore(inicio); dia = dia.minusDays(1)) {
            if (estados.getOrDefault(dia, 0) != 0) break;
            total++;
        }
        return total;
    }
}
