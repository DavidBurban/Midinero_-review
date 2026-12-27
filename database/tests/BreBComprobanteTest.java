package co.registro.movimientos;

public final class BreBComprobanteTest {
    private static int pruebas;
    private static void si(boolean ok, String caso) {
        pruebas++;
        if (!ok) throw new AssertionError(caso);
    }
    private static final String BASE = "Bre-B\nRecibiste $15.000\n";
    public static void main(String[] args) {
        BreBComprobante.Lectura normal = BreBComprobante.revisar(BASE
            + "Llave del beneficiario: @identificador-1\nLlave del ordenante: prueba@example.invalid\n"
            + "Banco de destino: Nu Colombia");
        si(normal.entrada && "@identificador-1".equals(normal.llaveDestino), "Llave explícita de destino");
        si("nu colombia".equals(normal.bancoDestino), "Banco explícito normalizado");
        si(!normal.textoSinLlaves.contains("@identificador") && !normal.textoSinLlaves.contains("@example"), "Llaves redactadas");
        Movimiento aviso = Movimiento.leer(normal.textoSinLlaves, "", normal.entrada);
        si(aviso != null && aviso.ingreso && aviso.monto.intValueExact() == 15000, "Parser de movimiento real reconoce monto");
        BreBComprobante.Lectura sinBanco = BreBComprobante.revisar(BASE + "Tu llave Bre-B: +573001234567");
        si("3001234567".equals(sinBanco.llaveDestino) && sinBanco.bancoDestino.isEmpty(), "Formato de teléfono +57 sin banco");
        si(Movimiento.leer(sinBanco.textoSinLlaves, "", true) != null
            && Movimiento.leer(sinBanco.textoSinLlaves, "") == null, "Sin banco solo en flujo Bre-B entrante");
        si(BreBComprobante.revisar("Bre-B\nEnviaste $15.000\nLlave destino: @identificador-1").llaveDestino == null, "Salida");
        si(BreBComprobante.revisar(BASE + "Llave remitente: @identificador-1").llaveDestino == null, "Solo origen");
        si(BreBComprobante.revisar(BASE + "Llave: @identificador-1").llaveDestino == null, "Lado desconocido");
        si(BreBComprobante.revisar(BASE + "Tu llave: @identificador-1\nLlave destino: @otro").llaveDestino == null, "Dos destinos");
        si(BreBComprobante.revisar(BASE + "Tu llave: @identificador-1\nLlave destino: @identificador-1").llaveDestino != null, "Duplicado idéntico");
        si(BreBComprobante.revisar(BASE + "Tu llave: ***4567").llaveDestino == null, "Máscara no coincide");
        si(BreBComprobante.revisar(BASE + "Pendiente\nTu llave: @identificador-1").llaveDestino == null, "No confirmado");
        si(BreBComprobante.revisar(BASE + "En tu cuenta de Nequi\nBanco destino: Bancolombia\nTu llave: @identificador-1").llaveDestino == null, "Bancos incompatibles");
        si(BreBComprobante.revisar("Recibiste $15.000\nLlave destino: @identificador-1") == null, "Canal ajeno");
        si(BreBComprobante.revisar(BASE + "Tu llave: x!ab@prueba.invalid").llaveDestino == null, "Formato no admitido");
        si("A1@example.invalid".equals(BreBComprobante.normalizarLlave("A1@EXAMPLE.INVALID")), "Solo dominio de correo ignora mayúsculas");
        si(BreBComprobante.normalizarLlave("300 123 4567") == null, "Sin adivinar dígitos OCR");
        System.out.println(pruebas + " comprobaciones Bre-B correctas.");
    }
}
