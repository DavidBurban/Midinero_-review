package co.registro.movimientos;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

final class ImportacionCsv {
    static final String[] CAMPOS = {"Fecha", "Monto", "Descripción", "Tipo", "Categoría", "Moneda", "Identificador", "Etiquetas"};
    private static final String[][] ALIAS = {
        {"fecha", "date", "datetime", "timestamp", "transactiondate", "transaction date", "fecha transaccion"},
        {"monto", "amount", "importe", "valor", "monto cop", "transactionamount", "transaction amount"},
        {"motivo", "description", "descripcion", "title", "titulo", "note", "notes", "nota", "name", "concepto", "merchant", "transaction title"},
        {"tipo", "type", "transactiontype", "transaction type", "entry type", "tipo movimiento", "income expense"},
        {"categoria", "category", "category name", "categoryname", "categoría del gasto"},
        {"moneda", "currency", "currency code", "currencycode", "divisa"},
        {"id", "transaction id", "transactionid", "identificador", "uuid"},
        {"etiquetas", "etiqueta", "tags", "tag"}
    };
    private static final int MAX_FILAS = 20_000;
    private static final int MAX_CAMPO = 8192;
    private static final int MAX_COLUMNAS = 80;
    private static final int MAX_ARCHIVO = 5 * 1024 * 1024;
    private static final long MAX_CENT = 99_999_999_999_999L;
    private static final DateTimeFormatter DIA_MES = formato("d/M/uuuu");
    private static final DateTimeFormatter MES_DIA = formato("M/d/uuuu");

    private ImportacionCsv() {}

    static final class Archivo {
        final List<String> encabezados;
        final List<List<String>> filas;
        final int[] columnas;
        final boolean formatoMiDinero;

        Archivo(List<String> encabezados, List<List<String>> filas) {
            this.encabezados = encabezados;
            this.filas = filas;
            columnas = new int[CAMPOS.length];
            List<String> normalizados = new ArrayList<>();
            for (String encabezado : encabezados) normalizados.add(Movimiento.normalizarAlias(encabezado));
            formatoMiDinero = normalizados.contains("gmf estado") && normalizados.contains("cuenta origen")
                && normalizados.contains("monto cop");
            for (int i = 0; i < ALIAS.length; i++) {
                columnas[i] = -1;
                for (String nombre : ALIAS[i]) {
                    int indice = normalizados.indexOf(nombre);
                    if (indice >= 0) {
                        columnas[i] = indice;
                        break;
                    }
                }
            }
        }
    }

    static final class Fila {
        final String id;
        final LocalDate fecha;
        final String tipo;
        final long montoCent;
        final String motivo;
        final String categoria;
        final String moneda;
        final List<String> etiquetas;

        Fila(String id, LocalDate fecha, String tipo, long montoCent, String motivo, String categoria, String moneda,
                List<String> etiquetas) {
            this.id = id;
            this.fecha = fecha;
            this.tipo = tipo;
            this.montoCent = montoCent;
            this.motivo = motivo;
            this.categoria = categoria;
            this.moneda = moneda;
            this.etiquetas = etiquetas;
        }
    }

    static final class Vista {
        final List<Fila> movimientos = new ArrayList<>();
        final List<Integer> filasInvalidas = new ArrayList<>();
        int omitidas;
    }

    static Archivo leer(Reader origen) throws IOException {
        BufferedReader entrada = new BufferedReader(origen);
        entrada.mark(1);
        if (entrada.read() != 0xfeff) entrada.reset();
        char separador = separador(entrada);
        List<List<String>> filas = new ArrayList<>();
        List<String> fila = new ArrayList<>();
        StringBuilder campo = new StringBuilder();
        boolean entreComillas = false;
        boolean cierre = false;
        int caracteres = 0;
        for (int leido; (leido = entrada.read()) != -1;) {
            if (++caracteres > MAX_ARCHIVO) throw new IOException("El CSV supera el límite de 5 MB.");
            char c = (char) leido;
            if (entreComillas) {
                if (c == '"') {
                    entreComillas = false;
                    cierre = true;
                } else campo.append(c);
            } else if (c == '"' && (cierre || campo.length() == 0)) {
                if (cierre) campo.append('"');
                entreComillas = true;
                cierre = false;
            } else if (c == separador || c == '\n' || c == '\r') {
                agregarCampo(fila, campo);
                cierre = false;
                if (c != separador) {
                    agregarFila(filas, fila);
                    fila = new ArrayList<>();
                }
            } else if (cierre) {
                if (!Character.isWhitespace(c)) throw new IOException("Hay una columna entre comillas mal cerrada.");
            } else {
                if (c == 0 || c == '"') throw new IOException("Hay comillas o caracteres inválidos en el CSV.");
                campo.append(c);
            }
            if (campo.length() > MAX_CAMPO) throw new IOException("Una columna supera los 8.192 caracteres.");
        }
        if (entreComillas) throw new IOException("Hay una columna entre comillas sin cerrar.");
        agregarCampo(fila, campo);
        agregarFila(filas, fila);
        if (filas.isEmpty() || filas.get(0).size() < 2) throw new IOException("El CSV necesita una fila con nombres de columnas.");
        List<String> encabezados = filas.remove(0);
        return new Archivo(encabezados, filas);
    }

    private static void agregarCampo(List<String> fila, StringBuilder campo) throws IOException {
        if (fila.size() == MAX_COLUMNAS) throw new IOException("El CSV tiene más de 80 columnas.");
        fila.add(campo.toString());
        campo.setLength(0);
    }

    private static void agregarFila(List<List<String>> filas, List<String> fila) throws IOException {
        for (String campo : fila) {
            if (campo.trim().isEmpty()) continue;
            if (filas.size() > MAX_FILAS) throw new IOException("Importa hasta 20.000 movimientos por archivo.");
            filas.add(fila);
            return;
        }
    }

    private static char separador(BufferedReader entrada) throws IOException {
        char[] opciones = {',', ';', '\t'};
        int[] cantidad = new int[opciones.length];
        entrada.mark(MAX_CAMPO + 1);
        boolean comillas = false;
        for (int i = 0; i < MAX_CAMPO; i++) {
            int c = entrada.read();
            if (c == -1 || (!comillas && (c == '\r' || c == '\n'))) break;
            if (c == '"') comillas = !comillas;
            if (comillas) continue;
            for (int j = 0; j < opciones.length; j++) if (c == opciones[j]) cantidad[j]++;
        }
        entrada.reset();
        int mejor = 0;
        for (int j = 1; j < opciones.length; j++) if (cantidad[j] > cantidad[mejor]) mejor = j;
        return opciones[mejor];
    }

    static Vista preparar(Archivo archivo, int[] columnas, boolean mesPrimero, boolean positivosComoGasto, String monedaBase) {
        if (columnas[0] < 0 || columnas[1] < 0 || columnas[0] == columnas[1])
            throw new IllegalArgumentException("Selecciona columnas diferentes para Fecha y Monto.");
        Vista vista = new Vista();
        Map<String, Integer> repeticiones = new HashMap<>();
        for (int i = 0; i < archivo.filas.size(); i++) {
            List<String> valores = archivo.filas.get(i);
            try {
                LocalDate fecha = fecha(celda(valores, columnas[0]), mesPrimero);
                long centavos = monto(celda(valores, columnas[1]));
                String motivo = celda(valores, columnas[2]);
                String tipo = tipo(celda(valores, columnas[3]), centavos, positivosComoGasto);
                String categoria = celda(valores, columnas[4]);
                String moneda = celda(valores, columnas[5]).toUpperCase(Locale.ROOT);
                if (moneda.isEmpty()) moneda = monedaBase;
                if (!moneda.matches("[A-Z][A-Z0-9]{2,7}")) throw new IllegalArgumentException();
                String idExterno = celda(valores, columnas[6]);
                List<String> etiquetas = Etiquetas.leer(celda(valores, columnas[7]));
                String id;
                if (archivo.formatoMiDinero && !idExterno.isEmpty()) {
                    id = idExterno;
                } else if (!idExterno.isEmpty()) {
                    id = "csv_" + uuid("id" + '\0' + idExterno);
                } else {
                    String datos = fecha + "\0" + tipo + "\0" + Math.abs(centavos) + "\0" + moneda + "\0" + motivo + "\0" + categoria;
                    int repeticion = repeticiones.merge(datos, 1, Integer::sum);
                    id = "csv_" + uuid(datos + '\0' + repeticion);
                }
                vista.movimientos.add(new Fila(id, fecha, tipo, Math.abs(centavos), motivo, categoria, moneda, etiquetas));
            } catch (IllegalArgumentException | ArithmeticException | DateTimeParseException error) {
                vista.omitidas++;
                if (vista.filasInvalidas.size() < 5) vista.filasInvalidas.add(i + 2);
            }
        }
        return vista;
    }

    private static String uuid(String texto) {
        return UUID.nameUUIDFromBytes(texto.getBytes(StandardCharsets.UTF_8)).toString();
    }

    private static String celda(List<String> fila, int columna) {
        return columna < 0 || columna >= fila.size() ? "" : fila.get(columna).trim();
    }

    private static DateTimeFormatter formato(String patron) {
        return DateTimeFormatter.ofPattern(patron).withResolverStyle(ResolverStyle.STRICT);
    }

    private static LocalDate fecha(String texto, boolean mesPrimero) {
        if (texto.matches("\\d{4}-\\d{2}-\\d{2}([ T].*)?"))
            return LocalDate.parse(texto.substring(0, 10));
        return LocalDate.parse(texto.replace('.', '/').replace('-', '/'), mesPrimero ? MES_DIA : DIA_MES);
    }

    private static long monto(String entrada) {
        String valor = entrada.replace('−', '-').replaceAll("[\\s\\p{Zs}$€£]", "");
        if (valor.startsWith("'")) valor = valor.substring(1);
        if (valor.startsWith("(") && valor.endsWith(")")) valor = "-" + valor.substring(1, valor.length() - 1);
        int punto = valor.lastIndexOf('.');
        int coma = valor.lastIndexOf(',');
        if (punto >= 0 || coma >= 0) {
            char dec = punto > coma ? '.' : ',';
            int pos = Math.max(punto, coma);
            String entero = valor.substring(0, pos);
            String fraccion = valor.substring(pos + 1);
            char miles = dec == '.' ? ',' : '.';
            if (fraccion.matches("\\d{1,2}") && entero.indexOf(dec) == -1) {
                valor = entero(entero, miles) + "." + fraccion;
            } else valor = entero(valor, dec);
        }
        long centavos = new BigDecimal(valor).movePointRight(2).longValueExact();
        if (centavos == 0 || centavos < -MAX_CENT || centavos > MAX_CENT) throw new IllegalArgumentException();
        return centavos;
    }

    private static String entero(String valor, char miles) {
        String clave = java.util.regex.Pattern.quote(String.valueOf(miles));
        if (valor.indexOf(miles) == -1) return valor;
        if (!valor.matches("[+-]?\\d{1,3}(" + clave + "\\d{3})+")) throw new IllegalArgumentException();
        return valor.replace(String.valueOf(miles), "");
    }

    private static String tipo(String texto, long centavos, boolean positivosComoGasto) {
        switch (Movimiento.normalizarAlias(texto)) {
            case "income": case "ingreso": case "ingresos": case "credit": case "deposit": return "ingreso";
            case "expense": case "gasto": case "gastos": case "debit": case "withdrawal": return "gasto";
            case "transfer": case "transferencia": case "traslado": return "transferencia";
            case "": return centavos < 0 || positivosComoGasto ? "gasto" : "ingreso";
            default: throw new IllegalArgumentException();
        }
    }
}
