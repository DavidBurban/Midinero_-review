package co.registro.movimientos;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Proyección conservada por moneda y fecha. No crea, confirma ni modifica apuntes. */
final class ProyeccionCaja {
    private ProyeccionCaja() {}

    static final class Apunte {
        final LocalDate fecha;
        final long cent;
        final boolean confirmado;
        final String nombre;

        Apunte(LocalDate fecha, long cent, boolean confirmado, String nombre) {
            this.fecha = fecha;
            this.cent = cent;
            this.confirmado = confirmado;
            this.nombre = nombre;
        }
    }

    static final class Dia {
        final LocalDate fecha;
        long confirmado;
        long previsto;
        int omitidosDetalle;
        final List<Apunte> detalles = new ArrayList<>();

        Dia(LocalDate fecha) { this.fecha = fecha; }

        void agregar(Apunte a) {
            if (a.confirmado) confirmado = Math.addExact(confirmado, a.cent);
            else previsto = Math.addExact(previsto, a.cent);
            if (detalles.size() < 12) detalles.add(a);
            else omitidosDetalle++;
        }
    }

    static final class Plan {
        final long inicial;
        final long finalEstimado;
        final List<Dia> dias;

        Plan(long inicial, long finalEstimado, List<Dia> dias) {
            this.inicial = inicial;
            this.finalEstimado = finalEstimado;
            this.dias = Collections.unmodifiableList(dias);
        }
    }

    static Plan calcular(LocalDate hoy, LocalDate hasta, long inicial, List<Compromiso> compromisos,
                         List<Recurrencia> reglas, Set<String> cuentasNoLiquidas,
                         Map<String, Set<LocalDate>> ocurrencias, List<Apunte> apuntes) {
        if (hasta.isBefore(hoy) || hasta.isAfter(hoy.plusDays(60)))
            throw new IllegalArgumentException("El intervalo de proyección no es válido");
        TreeMap<LocalDate, Dia> dias = new TreeMap<>();
        for (Apunte a : apuntes) {
            if (a.fecha.isAfter(hasta) || a.confirmado && !a.fecha.isAfter(hoy)) continue;
            agregar(dias, new Apunte(a.fecha.isBefore(hoy) ? hoy : a.fecha, a.cent, a.confirmado, a.nombre));
        }
        for (Compromiso c : compromisos) {
            long atrasadas = c.pendientesHasta(hoy.minusDays(1));
            if (atrasadas > 0) {
                agregar(dias, new Apunte(hoy, -Math.multiplyExact(c.cuotaCent, atrasadas), false,
                    c.nombre + " · " + atrasadas + (atrasadas == 1 ? " cuota vencida" : " cuotas vencidas")));
            }
            long limite = c.plazoFijo() ? c.cuotasProgramadas() : Long.MAX_VALUE;
            for (long i = c.pagadas + atrasadas; i < limite; i++) {
                LocalDate f = c.primera.plusMonths(i);
                if (f.isAfter(hasta)) break;
                agregar(dias, new Apunte(f, -c.cuotaCent, false, c.nombre + " · Cuota"));
            }
        }
        for (Recurrencia r : reglas) {
            if (!r.activa || r.cuenta != null && cuentasNoLiquidas.contains(r.cuenta)) continue;
            // Una ocurrencia creada antes no debe reaparecer aunque se haya reiniciado el índice al editar.
            Set<LocalDate> creadas = ocurrencias.getOrDefault(r.id, Collections.emptySet());
            long i = Math.max(r.siguiente, r.frecuencia.primerIndiceDesde(r.inicio, hoy));
            for (LocalDate f = r.frecuencia.fecha(r.inicio, i); !f.isAfter(hasta)
                    && (r.hasta == null || !f.isAfter(r.hasta)); f = r.frecuencia.fecha(r.inicio, ++i)) {
                if (!creadas.contains(f)) {
                    long monto = "ingreso".equals(r.tipo) ? r.montoCent : -r.montoCent;
                    agregar(dias, new Apunte(f, monto, false, r.nombre + " · Recurrente"
                        + (r.cuenta == null ? " sin cuenta" : "")));
                }
            }
        }
        long finalEstimado = inicial;
        for (Dia d : dias.values())
            finalEstimado = Math.addExact(finalEstimado, Math.addExact(d.confirmado, d.previsto));
        return new Plan(inicial, finalEstimado, new ArrayList<>(dias.values()));
    }

    private static void agregar(Map<LocalDate, Dia> dias, Apunte a) {
        dias.computeIfAbsent(a.fecha, Dia::new).agregar(a);
    }
}
