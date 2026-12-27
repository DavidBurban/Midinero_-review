package co.registro.movimientos;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.FilterInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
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
        private String huella = "";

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
        final boolean positivo;
        final int renglon;

        Fila(String id, LocalDate fecha, String tipo, long montoCent, String motivo, String categoria, String moneda,
                List<String> etiquetas, boolean positivo, int renglon) {
            this.id = id;
            this.fecha = fecha;
            this.tipo = tipo;
            this.montoCent = montoCent;
            this.motivo = motivo;
            this.categoria = categoria;
            this.moneda = moneda;
            this.etiquetas = etiquetas;
            this.positivo = positivo;
            this.renglon = renglon;
        }
    }

    static final class Vista {
        final List<Fila> movimientos = new ArrayList<>();
        final List<Integer> filasInvalidas = new ArrayList<>();
        final List<Integer> rechazadas = new ArrayList<>();
        final java.util.Set<Integer> fechasAmbiguas = new java.util.LinkedHashSet<>();
        final java.util.Set<Integer> montosAmbiguos = new java.util.LinkedHashSet<>();
        int omitidas;
        boolean correccion;
        String huella = "";
    }

    static Archivo leer(InputStream origen) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException imposible) {
            throw new IllegalStateException("SHA-256 no disponible", imposible);
        }
        InputStream limite = new FilterInputStream(origen) {
            int bytes;
            private void contar(int n) throws IOException {
                if (n > 0 && (bytes += n) > MAX_ARCHIVO) throw new IOException("El CSV supera el límite de 5 MB.");
            }
            @Override public int read() throws IOException {
                int valor = super.read();
                contar(valor == -1 ? 0 : 1);
                return valor;
            }
            @Override public int read(byte[] destino, int indice, int longitud) throws IOException {
                int n = super.read(destino, indice, longitud);
                contar(n);
                return n;
            }
        };
        Archivo archivo = leer(new InputStreamReader(
            new DigestInputStream(limite, digest), StandardCharsets.UTF_8.newDecoder()));
        StringBuilder hexadecimal = new StringBuilder(64);
        for (byte b : digest.digest()) {
            hexadecimal.append(Character.forDigit((b & 0xff) >>> 4, 16))
                       .append(Character.forDigit(b & 15, 16));
        }
        archivo.huella = hexadecimal.toString();
        return archivo;
    }

    static String claveArchivo(String huella) {
        return huella != null && huella.matches("[0-9a-f]{64}") ? "csv_archivo_aplicado_v1:" + huella : "";
    }

    static String huella(Archivo archivo) {
        return archivo.huella;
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
        return preparar(archivo, columnas, mesPrimero, positivosComoGasto, true, monedaBase);
    }

    static Vista preparar(Archivo archivo, int[] columnas, boolean mesPrimero, boolean positivosComoGasto,
                         boolean negativosComoGasto, String monedaBase) {
        return preparar(archivo, columnas, mesPrimero, positivosComoGasto, negativosComoGasto,
            monedaBase, true, '*', java.util.Collections.emptyMap(), null);
    }

    static Vista preparar(Archivo archivo, int[] columnas, boolean mesPrimero, boolean positivosComoGasto,
                         boolean negativosComoGasto, String monedaBase, boolean fechaConfirmada,
                         char decimales, Map<Integer, String[]> correcciones, java.util.Set<Integer> seleccion) {
        if (columnas[0] < 0 || columnas[1] < 0 || columnas[0] == columnas[1])
            throw new IllegalArgumentException("Selecciona columnas diferentes para Fecha y Monto.");
        Vista vista = new Vista();
        vista.huella = archivo.huella;
        vista.correccion = seleccion != null;
        Map<String, Integer> repeticiones = new HashMap<>();
        for (int i = 0; i < archivo.filas.size(); i++) {
            List<String> valores = archivo.filas.get(i);
            int renglon = i + 2;
            if (seleccion != null && !seleccion.contains(renglon)) continue;
            try {
                String[] ajuste = correcciones.get(renglon);
                String textoFecha = ajuste == null ? celda(valores, columnas[0]) : ajuste[0];
                String textoMonto = ajuste == null ? celda(valores, columnas[1]) : ajuste[1];
                if (!fechaConfirmada && ajuste == null && fechaAmbigua(textoFecha)) {
                    vista.fechasAmbiguas.add(renglon);
                }
                if (decimales == 0 && ajuste == null && montoAmbiguo(textoMonto)) {
                    vista.montosAmbiguos.add(renglon);
                }
                if (vista.fechasAmbiguas.contains(renglon) || vista.montosAmbiguos.contains(renglon))
                    throw new IllegalArgumentException();
                boolean mesAntes = ajuste == null && (fechaConfirmada ? mesPrimero : requiereMesPrimero(textoFecha));
                if (ajuste != null && (!textoFecha.matches("\\d{4}-\\d{2}-\\d{2}")
                        || !textoMonto.matches("[+-]?\\d+(?:[.,]\\d{1,2})?")))
                    throw new IllegalArgumentException();
                LocalDate fecha = fecha(textoFecha, mesAntes);
                long centavos = monto(textoMonto, ajuste == null ? decimales : (char) 0);
                String motivo = celda(valores, columnas[2]);
                String tipo = tipo(ajuste == null ? celda(valores, columnas[3]) : ajuste[2], centavos, positivosComoGasto, negativosComoGasto);
                String categoria = celda(valores, columnas[4]);
                String moneda = (ajuste == null ? celda(valores, columnas[5]) : ajuste[3]).toUpperCase(Locale.ROOT);
                if (moneda.isEmpty()) moneda = monedaBase;
                if (!moneda.matches("[A-Z][A-Z0-9]{2,7}")) throw new IllegalArgumentException();
                String idExterno = celda(valores, columnas[6]);
                List<String> etiquetas = Etiquetas.leer(celda(valores, columnas[7]));
                String id;
                if (seleccion != null && idExterno.isEmpty()) {
                    id = "csv_" + uuid("fila-corregida" + '\0' + archivo.huella + '\0' + renglon);
                } else if (archivo.formatoMiDinero && !idExterno.isEmpty()) {
                    id = idExterno;
                } else if (!idExterno.isEmpty()) {
                    id = "csv_" + uuid("id" + '\0' + idExterno);
                } else {
                    String datos = fecha + "\0" + tipo + "\0" + Math.abs(centavos) + "\0" + moneda + "\0" + motivo + "\0" + categoria;
                    int repeticion = repeticiones.merge(datos, 1, Integer::sum);
                    id = "csv_" + uuid(datos + '\0' + repeticion);
                }
                vista.movimientos.add(new Fila(id, fecha, tipo, Math.abs(centavos), motivo, categoria, moneda, etiquetas, centavos > 0, renglon));
            } catch (IllegalArgumentException | ArithmeticException | DateTimeParseException error) {
                vista.omitidas++;
                vista.rechazadas.add(renglon);
                if (vista.filasInvalidas.size() < 5) vista.filasInvalidas.add(i + 2);
            }
        }
        return vista;
    }

    private static String uuid(String texto) {
        return UUID.nameUUIDFromBytes(texto.getBytes(StandardCharsets.UTF_8)).toString();
    }

    static String celda(List<String> fila, int columna) {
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

    private static boolean requiereMesPrimero(String texto) {
        if (!texto.matches("\\d{1,2}[-/.]\\d{1,2}[-/.]\\d{4}")) return false;
        String[] partes = texto.split("[-/.]");
        return Integer.parseInt(partes[1]) > 12;
    }

    static boolean fechaAmbigua(String texto) {
        if (!texto.matches("\\d{1,2}[-/.]\\d{1,2}[-/.]\\d{4}")) return false;
        String[] partes = texto.split("[-/.]");
        int uno = Integer.parseInt(partes[0]), dos = Integer.parseInt(partes[1]);
        return uno != dos && uno > 0 && uno <= 12 && dos > 0 && dos <= 12;
    }

    static boolean montoAmbiguo(String texto) {
        return texto.replaceAll("[\\s\\p{Zs}$€£()'−+-]", "").matches("[0-9]{1,3}[.,][0-9]{3}");
    }

    static long totalDeclarado(String texto) {
        if (montoAmbiguo(texto)) throw new IllegalArgumentException("Escribe el total sin separador de miles.");
        if (texto.trim().matches("0+(?:[.,]0{1,2})?")) return 0;
        long n = monto(texto, (char) 0);
        if (n < 0) throw new IllegalArgumentException("Escribe el total sin signo negativo.");
        return n;
    }

    static long[] subtotales(Vista vista, String moneda) {
        long[] totales = new long[2];
        for (Fila fila : vista.movimientos) if (moneda.equals(fila.moneda)) {
            if ("gasto".equals(fila.tipo)) totales[0] += fila.montoCent;
            else if ("ingreso".equals(fila.tipo)) totales[1] += fila.montoCent;
        }
        return totales;
    }

    private static long monto(String entrada, char decimales) {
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
            if (montoAmbiguo(entrada) && decimales == dec)
                throw new IllegalArgumentException("Usa hasta dos decimales.");
            if (fraccion.matches("\\d{1,2}") && entero.indexOf(dec) == -1) {
                valor = entero(entero, miles) + "." + fraccion;
            } else valor = entero(valor, dec);
        }
        if (!valor.matches("[+-]?\\d+(\\.\\d{1,2})?")) throw new IllegalArgumentException();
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

    private static String tipo(String texto, long centavos, boolean positivosComoGasto, boolean negativosComoGasto) {
        switch (Movimiento.normalizarAlias(texto)) {
            case "income": case "ingreso": case "ingresos": case "credit": case "deposit": return "ingreso";
            case "expense": case "gasto": case "gastos": case "debit": case "withdrawal": return "gasto";
            case "transfer": case "transferencia": case "traslado": return "transferencia";
            case "": return (centavos < 0 ? negativosComoGasto : positivosComoGasto) ? "gasto" : "ingreso";
            default: throw new IllegalArgumentException();
        }
    }
}
