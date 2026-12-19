package co.registro.movimientos;

public class PruebaOrganizacionMovimiento {
    public static void main(String[] args) {
        exige(OrganizacionMovimiento.saldoDigitado("$ 480.000,75") == 48000075L);
        exige(OrganizacionMovimiento.saldoDigitado("500000,75") == 50000075L);
        exige(OrganizacionMovimiento.saldoDigitado("−500,10") == -50010L);
        exige(OrganizacionMovimiento.saldoDigitado("0") == 0);
        exige(OrganizacionMovimiento.saldoDigitado("1.23.000") == null);
        exige(OrganizacionMovimiento.saldoDigitado("1000000000000") == null);
        exige(OrganizacionMovimiento.saldoDigitado("cien") == null);
        exige(OrganizacionMovimiento.saldoDigitado("480000") - OrganizacionMovimiento.saldoDigitado("500000") == -2000000);
        exige(OrganizacionMovimiento.coincide("trabajo", 1) && !OrganizacionMovimiento.coincide("personal", 1));
        exige(OrganizacionMovimiento.coincide("personal", 2) && !OrganizacionMovimiento.coincide("", 2));
        exige(OrganizacionMovimiento.coincide("", 3) && !OrganizacionMovimiento.coincide("trabajo", 3));
        exige(OrganizacionMovimiento.coincide("", 0) && OrganizacionMovimiento.coincide("trabajo", 0));
        System.out.println("12 controles de saldo y etiquetas pasaron");
    }
    private static void exige(boolean condicion) {
        if (!condicion) throw new AssertionError();
    }
}
