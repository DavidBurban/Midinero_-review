package co.registro.movimientos;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

final class IpcDane {
    private static final Pattern PERIODO = Pattern.compile("ano (20[0-9]{2}) mes ([0-9]{1,2})");
    private static final String[] MESES = {"enero", "febrero", "marzo", "abril", "mayo", "junio",
        "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"};

    private IpcDane() {}

    static DatosPublicos.Dato leer(byte[] archivo, String fuente, LocalDate hoy, long consulta) throws Exception {
        byte[] hoja = null;
        byte[] palabras = null;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(archivo))) {
            for (ZipEntry entrada; (entrada = zip.getNextEntry()) != null;) {
                if ("xl/worksheets/sheet1.xml".equals(entrada.getName())) hoja = contenido(zip);
                if ("xl/sharedStrings.xml".equals(entrada.getName())) palabras = contenido(zip);
                if (hoja != null && palabras != null) break;
            }
        }
        if (hoja == null || palabras == null) throw new IOException("Anexo nacional incompleto.");
        ArrayList<String> textos = new ArrayList<>();
        XmlPullParser xml = abrir(palabras);
        StringBuilder palabra = new StringBuilder();
        while (xml.next() != XmlPullParser.END_DOCUMENT) {
            if (xml.getEventType() == XmlPullParser.START_TAG && "t".equals(xml.getName())) palabra.append(xml.nextText());
            if (xml.getEventType() == XmlPullParser.END_TAG && "si".equals(xml.getName())) {
                textos.add(palabra.toString());
                palabra.setLength(0);
            }
        }
        xml = abrir(hoja);
        YearMonth periodo = null;
        boolean mensual = false;
        String columna = null;
        Map<String, String> fila = new LinkedHashMap<>();
        while (xml.next() != XmlPullParser.END_DOCUMENT) {
            if (xml.getEventType() == XmlPullParser.START_TAG && "c".equals(xml.getName())) {
                String clave = xml.getAttributeValue(null, "r");
                boolean referencia = "s".equals(xml.getAttributeValue(null, "t"));
                String valor = celda(xml);
                if (valor != null) fila.put(clave.replaceAll("[0-9]+", ""),
                    referencia ? textos.get(Integer.parseInt(valor)) : valor);
            }
            if (xml.getEventType() != XmlPullParser.END_TAG || !"row".equals(xml.getName())) continue;
            String etiqueta = Movimiento.normalizarAlias(fila.getOrDefault("A", ""));
            Matcher fecha = PERIODO.matcher(etiqueta);
            if (fecha.matches()) periodo = YearMonth.of(Integer.parseInt(fecha.group(1)), Integer.parseInt(fecha.group(2)));
            else if ("variaciones mensuales".equals(etiqueta)) mensual = true;
            else if (mensual && periodo != null && "mes".equals(etiqueta)) {
                String anio = Integer.toString(periodo.getYear());
                for (Map.Entry<String, String> dato : fila.entrySet()) if (anio.equals(dato.getValue())) columna = dato.getKey();
            } else if (columna != null && MESES[periodo.getMonthValue() - 1].equals(etiqueta)) {
                BigDecimal valor = new BigDecimal(fila.get(columna));
                if (periodo.atEndOfMonth().isAfter(hoy) || valor.abs().compareTo(BigDecimal.valueOf(100)) > 0)
                    throw new IOException("IPC oficial fuera de vigencia.");
                return new DatosPublicos.Dato(DatosPublicos.IPC, valor.toPlainString(), fuente,
                    periodo.atDay(1), periodo.atEndOfMonth(), consulta);
            }
            fila.clear();
        }
        throw new IOException("No se encontró el IPC mensual nacional.");
    }

    private static byte[] contenido(ZipInputStream entrada) throws IOException {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        byte[] bloque = new byte[4096];
        for (int n; (n = entrada.read(bloque)) != -1;) {
            if (salida.size() + n > 4 * 1024 * 1024) throw new IOException("Anexo excede el tamaño previsto.");
            salida.write(bloque, 0, n);
        }
        return salida.toByteArray();
    }

    private static XmlPullParser abrir(byte[] contenido) throws Exception {
        XmlPullParser xml = XmlPullParserFactory.newInstance().newPullParser();
        xml.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false);
        xml.setInput(new ByteArrayInputStream(contenido), null);
        return xml;
    }

    private static String celda(XmlPullParser xml) throws Exception {
        String valor = null;
        while (xml.next() != XmlPullParser.END_DOCUMENT) {
            if (xml.getEventType() == XmlPullParser.END_TAG && "c".equals(xml.getName())) return valor;
            if (xml.getEventType() == XmlPullParser.START_TAG && "v".equals(xml.getName())) valor = xml.nextText();
        }
        throw new IOException("Celda inválida.");
    }
}
