package co.registro.movimientos;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

public final class PruebaPlantillaCsv {
    private static final String COLUMBIANO = "Fecha;Monto;Tipo;Descripción\r\n"
        + "31/01/2026;$ 1.234,56;;Abono\r\n"
        + "31/01/2026;−350,50;;Compra\r\n"
        + "31/01/2026;(45,50);ingreso;Tipo explícito\r\n"
        + "31/01/2026;1e3;;No inventar montos\r\n";

    public static void main(String[] args) throws Exception {
        ImportacionCsv.Archivo a = leer(COLUMBIANO);
        String huella = ImportacionCsv.huella(a);
        comprobar(huella.length() == 64, "huella solo del archivo válido");
        igual(huella, ImportacionCsv.huella(leer(COLUMBIANO)));
        comprobar(!huella.equals(ImportacionCsv.huella(leer("\uFEFF" + COLUMBIANO))), "huella de bytes, no de filas");
        comprobar(!huella.equals(ImportacionCsv.huella(leer(COLUMBIANO.replace("\r\n", "\n")))), "bytes exactos");
        igual("", ImportacionCsv.claveArchivo("evitar claves ajenas"));
        igual("csv_archivo_aplicado_v1:" + huella, ImportacionCsv.claveArchivo(huella));

        ImportacionCsv.Vista signo = ImportacionCsv.preparar(a, a.columnas, false, false, true, "COP");
        igual(huella, signo.huella);
        igual(3, signo.movimientos.size());
        igual(1, signo.omitidas);
        igual(123456L, signo.movimientos.get(0).montoCent);
        igual(true, signo.movimientos.get(0).positivo);
        igual("ingreso", signo.movimientos.get(0).tipo);
        igual(35050L, signo.movimientos.get(1).montoCent);
        igual(false, signo.movimientos.get(1).positivo);
        igual("gasto", signo.movimientos.get(1).tipo);
        igual("ingreso", signo.movimientos.get(2).tipo);
        ImportacionCsv.Vista inversa = ImportacionCsv.preparar(a, a.columnas, false, true, false, "COP");
        igual(huella, inversa.huella);
        igual("gasto", inversa.movimientos.get(0).tipo);
        igual("ingreso", inversa.movimientos.get(1).tipo);
        igual("ingreso", inversa.movimientos.get(2).tipo);
        igual(signo.movimientos.get(0).id, ImportacionCsv.preparar(leer(COLUMBIANO), a.columnas,
            false, false, true, "COP").movimientos.get(0).id);

        PlantillaCsv ajuste = new PlantillaCsv(a.columnas, false, false, true, "COP");
        String guardada = ajuste.guardar(a.encabezados);
        comprobar(!guardada.contains("Abono") && !guardada.contains("350"), "ninguna fila se guarda en la plantilla");
        PlantillaCsv reordenada = PlantillaCsv.cargar(guardada, Arrays.asList("Descripción","Monto","Tipo"," Fecha "));
        igual(3, reordenada.columnas[0]);
        igual(1, reordenada.columnas[1]);
        igual(0, reordenada.columnas[2]);
        igual("COP", reordenada.moneda);
        igual(false, reordenada.positivosComoGasto);
        igual(true, reordenada.negativosComoGasto);
        incompatible(guardada, Arrays.asList("Descripción","Suma","Tipo","Fecha"));
        incompatible(guardada, Arrays.asList("Descripción","Monto","Monto","Tipo","Fecha"));
        try {
            leer("fecha,monto\n31/01/2026,\"10");
            throw new AssertionError("Se aceptó un archivo incompleto");
        } catch (IOException esperado) {}
        try {
            ImportacionCsv.leer(new ByteArrayInputStream(new byte[]{(byte) 0xFF}));
            throw new AssertionError("Se aceptó codificación corrupta");
        } catch (IOException esperado) {}
        System.out.println("Plantilla CSV: monto COP, signos, tipo explícito, huella exacta, reordenación, rechazo y privacidad.");
    }

    private static void incompatible(String guardada, List<String> columnas) throws Exception {
        try {
            PlantillaCsv.cargar(guardada, columnas);
            throw new AssertionError("Se eligieron columnas inexistentes o ambiguas");
        } catch (IllegalArgumentException esperado) {}
    }

    private static ImportacionCsv.Archivo leer(String texto) throws Exception {
        return ImportacionCsv.leer(new ByteArrayInputStream(texto.getBytes(StandardCharsets.UTF_8)));
    }

    private static void igual(Object esperado, Object real) {
        comprobar(esperado.equals(real), esperado + " != " + real);
    }

    private static void comprobar(boolean razon, String mensaje) {
        if (!razon) throw new AssertionError(mensaje);
    }
}
