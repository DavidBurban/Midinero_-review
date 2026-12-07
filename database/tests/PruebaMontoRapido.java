package co.registro.movimientos;

public final class PruebaMontoRapido {
    public static void main(String[] args) {
        verificar("12000 + 3500", 1550000L);
        verificar("15.000 - 1.250,50", 1374950L);
        verificar("0001.25+2,75", 400L);
        verificar("12000-1000+10", 1101000L);
        verificar(" 5000 ", 500000L);
        verificar("999999999999.99", 99_999_999_999_999L);
        verificar("1000000000000", null);
        verificar("999999999999+1", null);
        verificar("10-10", null);
        verificar("10-11", null);
        verificar("10+", null);
        verificar("10++15", null);
        verificar("2*3", null);
        verificar("12,345", null);
        verificar("9999999999999999999", null);
        verificar("1".repeat(201), null);
        System.out.println("16 casos de la calculadora correctos");
    }

    private static void verificar(String entrada, Long esperado) {
        if (!java.util.Objects.equals(MontoRapido.centavos(entrada), esperado)) {
            throw new AssertionError("Resultado incorrecto: " + entrada);
        }
    }
}
