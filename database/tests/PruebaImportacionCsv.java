package co.registro.movimientos;

import java.io.StringReader;
import java.time.LocalDate;

public final class PruebaImportacionCsv {
    public static void main(String[] args) throws Exception {
        ImportacionCsv.Archivo externo = ImportacionCsv.leer(new StringReader(
            "\uFEFFDate,Amount,Title,Type,Category,Currency,Transaction ID\r\n"
            + "2026-12-01,\"-15,500.00\",\"Almuerzo, café\ncon propina\",expense,Comida,COP,mo-1\r\n"
            + "12/06/2026,100.5,Salario,income,Trabajo,USD,mo-2\r\n"
            + "2026-02-30,50,Fecha inválida,expense,Comida,COP,mo-3\r\n"
            + "2026-12-02,12,Dirección desconocida,unknown,Comida,COP,mo-4"));
        ImportacionCsv.Vista vista = ImportacionCsv.preparar(externo, externo.columnas, true, true, "COP");
        igual(2, vista.movimientos.size());
        igual(2, vista.omitidas);
        igual(LocalDate.of(2026, 12, 6), vista.movimientos.get(1).fecha);
        igual(1550000L, vista.movimientos.get(0).montoCent);
        igual("Almuerzo, café\ncon propina", vista.movimientos.get(0).motivo);
        igual("USD", vista.movimientos.get(1).moneda);
        igual("ingreso", vista.movimientos.get(1).tipo);

        ImportacionCsv.Archivo espanol = ImportacionCsv.leer(new StringReader(
            "Fecha;Monto;Motivo\n5/12/2026;$ 12.345,50;\"Té \"\"verde\"\"\"\n"
            + "5/12/2026;$ 12.345,50;\"Té \"\"verde\"\"\"\n"
            + "5/12/2026;0;Debe omitirse"));
        ImportacionCsv.Vista primera = ImportacionCsv.preparar(espanol, espanol.columnas, false, true, "COP");
        ImportacionCsv.Vista repetida = ImportacionCsv.preparar(espanol, espanol.columnas, false, true, "COP");
        igual(2, primera.movimientos.size());
        igual(1234550L, primera.movimientos.get(0).montoCent);
        igual("Té \"verde\"", primera.movimientos.get(0).motivo);
        if (primera.movimientos.get(0).id.equals(primera.movimientos.get(1).id))
            throw new AssertionError("Se perdieron compras de contenido idéntico");
        igual(primera.movimientos.get(1).id, repetida.movimientos.get(1).id);
        igual("gasto", primera.movimientos.get(0).tipo);
        igual("ingreso", ImportacionCsv.preparar(espanol, espanol.columnas, false, false, "COP").movimientos.get(0).tipo);

        ImportacionCsv.Archivo propio = ImportacionCsv.leer(new StringReader(
            "id,fecha,tipo,estado,monto_cop,cuenta_origen,categoria,motivo,gmf_estado,moneda,monto\n"
            + "id-propio,2026-12-01,gasto,completo,,Tarjeta,Mercado,Leche,,USD,10.99"));
        ImportacionCsv.Fila original = ImportacionCsv.preparar(propio, propio.columnas, false, true, "COP").movimientos.get(0);
        igual("id-propio", original.id);
        igual(1099L, original.montoCent);
        try {
            ImportacionCsv.leer(new StringReader("fecha,monto\n2026-12-01,\"10"));
            throw new AssertionError("Se aceptó un CSV con comillas abiertas");
        } catch (java.io.IOException esperado) {}
        System.out.println("Importación CSV: comillas, duplicados, monedas, fechas, importes y archivos previos comprobados.");
    }

    private static void igual(Object esperado, Object real) {
        if (!esperado.equals(real)) throw new AssertionError(esperado + " != " + real);
    }
}
