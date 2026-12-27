package co.registro.movimientos;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;

public final class PruebaRevisionCsv {
    public static void main(String[] args) throws Exception {
        String csv = "Fecha;Monto;Tipo;Descripción;Moneda\n"
            + "04/05/2026;1.234;gasto;Ambigua;COP\n"
            + "2026-05-06;1200,25;ingreso;Ingreso válido;COP\n"
            + "05/31/2026;-100,20;gasto;Fecha no ambigua;COP\n"
            + "2026-05-06;900;ingreso;Otra moneda;USD\n"
            + "2026-05-06;500;transferencia;Traslado;COP\n";
        ImportacionCsv.Archivo a = ImportacionCsv.leer(
            new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));
        ImportacionCsv.Vista previa = ImportacionCsv.preparar(a, a.columnas, false, false, true, "COP",
            false, (char) 0, Collections.emptyMap(), null);
        test(previa.movimientos.size() == 4 && previa.rechazadas.equals(Arrays.asList(2)), "se rechaza solo la ambigua");
        test(previa.fechasAmbiguas.contains(2) && previa.montosAmbiguos.contains(2), "marca ambas causas");
        test(previa.movimientos.get(1).fecha.equals(LocalDate.of(2026, 5, 31)), "interpreta la única fecha posible");
        test(Arrays.equals(ImportacionCsv.subtotales(previa, "COP"), new long[]{10020, 120025}),
            "totales por moneda no incluyen traslados");
        ImportacionCsv.Vista formato = ImportacionCsv.preparar(a, a.columnas, false, false, true, "COP",
            true, ',', Collections.emptyMap(), null);
        test(formato.movimientos.get(0).montoCent == 123400 && formato.movimientos.get(0).fecha.equals(LocalDate.of(2026, 5, 4)), "formato explícito");
        ImportacionCsv.Vista discrepante = ImportacionCsv.preparar(a, a.columnas, false, false, true, "COP",
            true, '.', Collections.emptyMap(), null);
        test(discrepante.rechazadas.contains(2), "rechaza tres decimales en lugar de redondear");
        test(ImportacionCsv.totalDeclarado("0") == 0 && ImportacionCsv.totalDeclarado("1200,25") == 120025, "declarados");
        try {
            ImportacionCsv.totalDeclarado("1.234");
            throw new AssertionError("total ambiguo aceptado");
        } catch (IllegalArgumentException esperado) { }
        String[] cambio = {"2026-05-04", "1234.50", "gasto", "COP"};
        ImportacionCsv.Vista correccion = ImportacionCsv.preparar(a, a.columnas, false, false, true, "COP",
            false, (char) 0, Collections.singletonMap(2, cambio), Collections.singleton(2));
        test(correccion.correccion && correccion.movimientos.size() == 1 && correccion.movimientos.get(0).renglon == 2
             && correccion.movimientos.get(0).montoCent == 123450, "solo la fila seleccionada se corrige");
        LocalDate hoy = LocalDate.of(2026, 5, 31);
        test(AntiguedadPendiente.coincide(hoy.minusDays(6), hoy, 1)
            && !AntiguedadPendiente.coincide(hoy.minusDays(7), hoy, 1)
            && AntiguedadPendiente.coincide(hoy.minusDays(7), hoy, 2)
            && AntiguedadPendiente.coincide(hoy.minusDays(30), hoy, 3)
            && AntiguedadPendiente.coincide(hoy.plusDays(1), hoy, 4), "ventanas de antigüedad");
        test("pdf".equals(ReciboLocal.extension("%PDF-1.7".getBytes(StandardCharsets.UTF_8))), "PDF");
        test("jpg".equals(ReciboLocal.extension(new byte[]{(byte)0xff,(byte)0xd8,(byte)0xff})), "JPG");
        try {
            ReciboLocal.extension("<html>".getBytes(StandardCharsets.UTF_8));
            throw new AssertionError("recibo inválido aceptado");
        } catch (IOException esperado) { }
        try {
            ReciboLocal.copiar(new ByteArrayInputStream(new byte[2]), new ByteArrayOutputStream(), ReciboLocal.LIMITE);
            throw new AssertionError("archivo pasa el límite");
        } catch (IOException esperado) { }
        System.out.println("CSV, antigüedad y recibos: formatos, sumas, filas corregibles, límites y tipos verificados.");
    }
    private static void test(boolean pasa, String mensaje) {
        if (!pasa) throw new AssertionError(mensaje);
    }
}
