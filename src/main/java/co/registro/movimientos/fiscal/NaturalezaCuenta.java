package co.registro.movimientos.fiscal;

public enum NaturalezaCuenta {
    DEPOSITO_BAJO_MONTO("Depósito de bajo monto"),
    DEPOSITO_ORDINARIO("Depósito ordinario"),
    CUENTA_AHORROS("Cuenta de ahorros"),
    CUENTA_CORRIENTE("Cuenta corriente");

    public static final long VALOR_UVT_PREDETERMINADO = 52_374;
    public static final int UVT_BAJO_MONTO_GMF = 65;
    public static final int UVT_ORDINARIO_GMF = 350;
    public static final int PORCENTAJE_ALERTA_CUPO = 82;
    public static final int PORCENTAJE_ALERTA_GMF_350 = 85;
    private final String etiqueta;

    NaturalezaCuenta(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    @Override public String toString() {
        return etiqueta;
    }

    // Trabajar en centavos permite representar 210,50 UVT con aritmética entera.
    public static long topeOperativoCent(long valorUvtPesos) {
        return Math.multiplyExact(valorUvtPesos, 21_050L);
    }

    public long topeGmfCent(long valorUvtPesos) {
        int uvt = this == DEPOSITO_BAJO_MONTO ? UVT_BAJO_MONTO_GMF : UVT_ORDINARIO_GMF;
        return Math.multiplyExact(valorUvtPesos, uvt * 100L);
    }

    public boolean admiteMarca350() { return this != DEPOSITO_BAJO_MONTO; }

    public static boolean alertaCupo(long usado, long tope) {
        long umbral = (tope / 100) * PORCENTAJE_ALERTA_CUPO
            + ((tope % 100) * PORCENTAJE_ALERTA_CUPO) / 100;
        return usado > umbral;
    }
}
