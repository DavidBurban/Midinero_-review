package co.registro.movimientos;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

final class Recurrencia {
    enum Frecuencia {
        DIARIA("Diaria", 1, 0),
        SEMANAL("Semanal", 7, 0),
        DOS_SEMANAS("Cada dos semanas", 14, 0),
        MENSUAL("Mensual", 0, 1),
        BIMESTRAL("Cada dos meses", 0, 2),
        TRIMESTRAL("Trimestral", 0, 3),
        ANUAL("Anual", 0, 12);

        private final String titulo;
        private final int dias;
        private final int meses;

        Frecuencia(String titulo, int dias, int meses) {
            this.titulo = titulo;
            this.dias = dias;
            this.meses = meses;
        }

        LocalDate fecha(LocalDate inicio, long indice) {
            return meses == 0 ? inicio.plusDays(indice * dias) : inicio.plusMonths(indice * meses);
        }

        long primerIndiceDesde(LocalDate inicio, LocalDate desde) {
            if (!desde.isAfter(inicio)) return 0;
            long indice = meses == 0 ? ChronoUnit.DAYS.between(inicio, desde) / dias
                : ChronoUnit.MONTHS.between(inicio.withDayOfMonth(1), desde.withDayOfMonth(1)) / meses;
            return fecha(inicio, indice).isBefore(desde) ? indice + 1 : indice;
        }

        @Override public String toString() { return titulo; }
    }

    final String id;
    final String origen;
    final String nombre;
    final String tipo;
    final String cuenta;
    final String categoria;
    final long montoCent;
    final String moneda;
    final Frecuencia frecuencia;
    final LocalDate inicio;
    final LocalDate hasta;
    final long siguiente;
    final boolean activa;
    final boolean confirmar;
    final int omitidos;

    Recurrencia(String id, String origen, String nombre, String tipo, String cuenta, String categoria,
                long montoCent, String moneda, Frecuencia frecuencia, LocalDate inicio, LocalDate hasta,
                long siguiente, boolean activa, boolean confirmar, int omitidos) {
        this.id = id;
        this.origen = origen;
        this.nombre = nombre;
        this.tipo = tipo;
        this.cuenta = cuenta;
        this.categoria = categoria;
        this.montoCent = montoCent;
        this.moneda = moneda;
        this.frecuencia = frecuencia;
        this.inicio = inicio;
        this.hasta = hasta;
        this.siguiente = siguiente;
        this.activa = activa;
        this.confirmar = confirmar;
        this.omitidos = omitidos;
    }

    LocalDate proximo() { return frecuencia.fecha(inicio, siguiente); }

    boolean terminada() { return hasta != null && proximo().isAfter(hasta); }
}
