package co.registro.movimientos;

import java.time.LocalDate;

/** Estado del editor, no del registro contable. Sin dependencias de Android. */
final class AccesoRegistroReview {
    static final long RETENCION_MS = 24L * 60 * 60 * 1000;

    static String senal(String estado) {
        switch (estado) {
            case "completo": return "✓";
            case "parcial": return "✎";
            default: return "!";
        }
    }

    static String etiqueta(String estado) {
        switch (estado) {
            case "completo": return "Confirmado";
            case "parcial": return "Borrador";
            default: return "Pendiente";
        }
    }

    static final class EdicionMonto {
        private String anterior;
        private boolean restaurando;

        void guardarAnterior(String valor) {
            if (!restaurando) anterior = valor;
        }

        boolean sePuedeDeshacer() { return anterior != null; }

        void deshacer(java.util.function.Consumer<String> restaurar) {
            if (!sePuedeDeshacer()) return;
            String valor = anterior;
            anterior = null;
            restaurando = true;
            try { restaurar.accept(valor); }
            finally { restaurando = false; }
        }
    }

    static final class BorradorLocal {
        final LocalDate fecha;
        final String monto;
        final int tipo;
        final long guardado;

        BorradorLocal(LocalDate fecha, String monto, int tipo, long guardado) {
            if (fecha == null || tipo < 0 || tipo > 2 || guardado <= 0 ||
                    monto == null || !monto.matches("(?=.*[0-9])[0-9,.+ \\-]{1,100}"))
                throw new IllegalArgumentException("Formato de borrador no recuperable");
            this.fecha = fecha;
            this.monto = monto;
            this.tipo = tipo;
            this.guardado = guardado;
        }

        boolean vigente(long ahora) { return ahora >= guardado && ahora - guardado < RETENCION_MS; }

        String serializar() { return "1\n" + guardado + "\n" + fecha + "\n" + tipo + "\n" + monto; }

        static BorradorLocal leer(String contenido, long ahora) {
            try {
                String[] partes = contenido.split("\n", -1);
                if (partes.length != 5 || !"1".equals(partes[0])) return null;
                BorradorLocal borrador = new BorradorLocal(LocalDate.parse(partes[2]), partes[4],
                    Integer.parseInt(partes[3]), Long.parseLong(partes[1]));
                return borrador.vigente(ahora) ? borrador : null;
            } catch (RuntimeException datosInvalidos) {
                return null;
            }
        }
    }
}
