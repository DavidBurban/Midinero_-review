package co.registro.movimientos;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class PruebaUvtDian {
    private static final String DISPOSICION = "Fijar en cincuenta y dos mil pesos ($52.374) "
        + "el valor de la Unidad de Valor Tributario -UVT que regir&aacute; durante el a&ntilde;o 2026.";
    private static final String ARTICULO = "<a name=\"1.2.1\">UVT</a> "
        + "<A href=\"resolucion_dian_0238_2025.htm#1\">1</A> " + DISPOSICION
        + "</p><a name=\"1.2.2\">Otro artículo</a>";

    public static void main(String[] args) throws Exception {
        UvtDian.Valor valor = UvtDian.leerCompilacion(ARTICULO);
        if (valor.pesos != 52374 || valor.anio != 2026 || valor.resolucion != 238 || valor.anioResolucion != 2025
                || !"normograma.dian.gov.co".equals(valor.documento.getHost())) throw new AssertionError();
        if (!UvtDian.confirmaResolucion("<p>" + DISPOSICION + "</p>", valor)) throw new AssertionError();
        if (UvtDian.confirmaResolucion(DISPOSICION.replace("52.374", "55.673"), valor)) throw new AssertionError();
        if (UvtDian.confirmaResolucion(DISPOSICION.replace("2026", "2027"), valor)) throw new AssertionError();
        if (UvtDian.confirmaResolucion(DISPOSICION.replace("Fijar en", "Proyecto para fijar"), valor))
            throw new AssertionError();
        UvtDian.Valor siguiente = UvtDian.leerCompilacion(ARTICULO.replace("0238_2025", "0220_2026")
            .replace("52.374", "55.673").replace("o 2026.", "o 2027."));
        if (siguiente.pesos != 55673 || siguiente.anio != 2027) throw new AssertionError();
        rechazar(ARTICULO.replace("1.2.2", "1.2.3"));
        rechazar(ARTICULO.replace("resolucion_dian_0238_2025.htm", "https://otro.test/resolucion_dian_0238_2025.htm"));
        rechazar(ARTICULO.replace("o 2026.", "o 2030."));
        rechazar(ARTICULO.replace("($52.374)", "($52.374) ($55.673)"));
        if (args.length == 2) {
            UvtDian.Valor publicado = UvtDian.leerCompilacion(Files.readString(Path.of(args[0])));
            if (!UvtDian.confirmaResolucion(Files.readString(Path.of(args[1])), publicado))
                throw new AssertionError("La compilación de la DIAN no coincide con la resolución.");
            System.out.println("Normograma y resolución coinciden en " + publicado.anio + " y $" + publicado.pesos);
        }
        System.out.println("10 casos de consulta UVT correctos");
    }

    private static void rechazar(String html) throws Exception {
        try {
            UvtDian.leerCompilacion(html);
            throw new AssertionError("Se aceptó un artículo que no es válido.");
        } catch (IOException esperado) {}
    }
}
