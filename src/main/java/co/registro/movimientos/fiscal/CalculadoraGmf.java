package co.registro.movimientos.fiscal;

public final class CalculadoraGmf {
    public enum Base { EXCESO, DEBITO, EXENCION_ESPECIAL }
    public enum Estado { EXENTO, GRAVADO, POR_CONFIRMAR }

    public static final class Resultado {
        public final Estado estado;
        public final Long baseGravableCent;
        public final Long impuestoCent;
        public final boolean cercaDelTope;

        private Resultado(Estado estado, Long baseGravableCent, Long impuestoCent, boolean cercaDelTope) {
            this.estado = estado;
            this.baseGravableCent = baseGravableCent;
            this.impuestoCent = impuestoCent;
            this.cercaDelTope = cercaDelTope;
        }
    }

    private CalculadoraGmf() {}

    /** Exceso, redondeo y umbral son supuestos que requieren validación fiscal. */
    public static Resultado calcular(long montoCent, Long acumuladoCent, Long topeCent,
                                     Base base, int tarifaPorMil, boolean reglaConfirmada) {
        return calcular(montoCent, acumuladoCent, topeCent, base, tarifaPorMil, reglaConfirmada, 90);
    }

    public static Resultado calcular(long montoCent, Long acumuladoCent, Long topeCent,
                                     Base base, int tarifaPorMil, boolean reglaConfirmada, int porcentajeAlerta) {
        if (montoCent <= 0 || montoCent > 99_999_999_999_999L
                || (acumuladoCent != null && acumuladoCent < 0)
                || (topeCent != null && topeCent < 0)
                || tarifaPorMil < 0 || tarifaPorMil > 1000 || porcentajeAlerta < 1 || porcentajeAlerta > 100) {
            throw new IllegalArgumentException("Parámetros GMF inválidos");
        }
        if (!reglaConfirmada || base == null
                || (base == Base.EXCESO && (topeCent == null || acumuladoCent == null))) {
            return new Resultado(Estado.POR_CONFIRMAR, null, null, false);
        }
        long gravable = 0;
        boolean cerca = false;
        if (base == Base.DEBITO) {
            gravable = montoCent;
        } else if (base == Base.EXCESO) {
            long disponible = Math.max(0L, topeCent - acumuladoCent);
            gravable = montoCent - Math.min(montoCent, disponible);
            long umbral = (topeCent / 100) * porcentajeAlerta + ((topeCent % 100) * porcentajeAlerta + 99) / 100;
            cerca = topeCent > 0 && (acumuladoCent >= umbral || montoCent >= umbral - acumuladoCent);
        }
        long impuesto = (gravable * tarifaPorMil + 500) / 1000;
        Estado estado = gravable > 0 && tarifaPorMil > 0 ? Estado.GRAVADO : Estado.EXENTO;
        return new Resultado(estado, gravable, impuesto, cerca);
    }
}
