package co.registro.movimientos;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.io.IOException;
import java.net.URI;
import java.time.LocalDate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class UvtDian {
    private static final String DIRECTORIO = "https://normograma.dian.gov.co/dian/compilacion/docs/";
    private static final String COMPILACION = DIRECTORIO + "resolucion_dian_0227_2025.htm";
    private static final Pattern ARTICULO = Pattern.compile("(?i)(?:name|id)\\s*=\\s*[\"']1\\.2\\.1[\"']");
    private static final Pattern SIGUIENTE = Pattern.compile("(?i)(?:name|id)\\s*=\\s*[\"']1\\.2\\.2[\"']");
    private static final Pattern RESOLUCION = Pattern.compile(
        "(?i)href\\s*=\\s*[\"'](resolucion_dian_(\\d{1,6})_(20\\d{2})\\.htm)(?:#[^\"']*)?[\"']");
    private static final Pattern PESOS = Pattern.compile("\\(\\s*\\$\\s*([1-9]\\d{0,2}(?:\\.\\d{3})+|[1-9]\\d{3,6})\\s*\\)");
    private static final Pattern ANIO = Pattern.compile("\\b(?:ano gravable|ano) (20\\d{2})\\b");

    private UvtDian() {}

    static final class Valor {
        final int anio;
        final long pesos;
        final int resolucion;
        final int anioResolucion;
        final URI documento;

        Valor(int anio, long pesos, int resolucion, int anioResolucion, URI documento) {
            this.anio = anio;
            this.pesos = pesos;
            this.resolucion = resolucion;
            this.anioResolucion = anioResolucion;
            this.documento = documento;
        }
    }

    static Valor consultar(Actualizaciones.ConsultaReview consulta) throws IOException {
        String html = Actualizaciones.leerHttps(COMPILACION, "text/html", 768 * 1024, consulta, UvtDian::contieneArticulo);
        Valor valor = leerCompilacion(html);
        String oficial = Actualizaciones.leerHttps(valor.documento.toString(), "text/html", 512 * 1024, consulta, null);
        if (!confirmaResolucion(oficial, valor)) throw new IOException("El documento oficial no confirma el valor compilado.");
        return valor;
    }

    private static boolean contieneArticulo(String html) {
        return ARTICULO.matcher(html).find() && SIGUIENTE.matcher(html).find();
    }

    static Valor leerCompilacion(String html) throws IOException {
        Matcher inicio = ARTICULO.matcher(html);
        if (!inicio.find()) throw new IOException("No se encontró el artículo oficial de UVT.");
        Matcher fin = SIGUIENTE.matcher(html);
        if (!fin.find(inicio.end())) throw new IOException("Artículo oficial incompleto.");
        String articulo = html.substring(inicio.end(), fin.start());
        Matcher enlace = RESOLUCION.matcher(articulo);
        if (!enlace.find()) throw new IOException("No se encontró la resolución oficial que fija la UVT.");
        int resolucion = Integer.parseInt(enlace.group(2));
        int anioResolucion = Integer.parseInt(enlace.group(3));
        String disposicion = articulo.substring(enlace.end()).split("(?i)</p>", 2)[0];
        long pesos = pesos(disposicion);
        int anio = anio(disposicion);
        if (resolucion < 1 || anio < anioResolucion || anio > anioResolucion + 1)
            throw new IOException("Vigencia de UVT incongruente con la resolución.");
        return new Valor(anio, pesos, resolucion, anioResolucion, URI.create(DIRECTORIO + enlace.group(1)));
    }

    static boolean confirmaResolucion(String html, Valor valor) {
        // Se buscan en el mismo párrafo normativo el importe y el año. El índice de notas puede contener varios años.
        for (String parrafo : html.split("(?i)</p>")) {
            String normal = normalizar(parrafo);
            if (!normal.contains("fijar en") || !normal.contains("unidad de valor tributario")) continue;
            try {
                if (pesos(parrafo) == valor.pesos && anio(parrafo) == valor.anio) return true;
            } catch (IOException otroParrafo) {
                // El título y los considerandos no siempre incluyen el importe.
            }
        }
        return false;
    }

    private static long pesos(String texto) throws IOException {
        Matcher monto = PESOS.matcher(texto.replace("&nbsp;", " "));
        if (!monto.find()) throw new IOException("Falta el importe oficial de la UVT.");
        long pesos = Long.parseLong(monto.group(1).replace(".", ""));
        if (pesos < 1000 || pesos > 1_000_000 || monto.find()) throw new IOException("Valor de UVT inválido.");
        return pesos;
    }

    private static int anio(String texto) throws IOException {
        String normal = normalizar(texto);
        if (!normal.contains("unidad de valor tributario")) throw new IOException("El texto no corresponde a una UVT.");
        Matcher anio = ANIO.matcher(normal);
        if (!anio.find()) throw new IOException("Falta el año de vigencia.");
        return Integer.parseInt(anio.group(1));
    }

    private static String normalizar(String html) {
        return Movimiento.normalizarAlias(html.replaceAll("<[^>]+>", " ")
            .replace("&nbsp;", " ").replace("&ntilde;", "ñ").replace("&Ntilde;", "Ñ")
            .replace("&#241;", "ñ").replace("&#xF1;", "ñ"));
    }

    static boolean guardar(Context contexto, Valor valor, LocalDate hoy) {
        return guardar(Registro.db(contexto), valor, hoy);
    }

    static boolean guardar(SQLiteDatabase db, Valor valor, LocalDate hoy) {
        if (valor.anio < hoy.getYear() || valor.anio > hoy.getYear() + 1) return false;
        String[] anio = {String.valueOf(valor.anio)};
        db.beginTransaction();
        try {
            try (Cursor cerrado = db.rawQuery("SELECT 1 FROM cierres_anuales WHERE anio=?", anio)) {
                if (cerrado.moveToFirst()) return false;
            }
            try (Cursor anterior = db.rawQuery("SELECT anio_resolucion,resolucion FROM uvt_dian_local WHERE anio=?", anio)) {
                if (anterior.moveToFirst() && (valor.anioResolucion < anterior.getInt(0)
                        || valor.anioResolucion == anterior.getInt(0) && valor.resolucion <= anterior.getInt(1))) return false;
            }
            ContentValues datos = new ContentValues();
            datos.put("anio", valor.anio);
            datos.put("valor_pesos", valor.pesos);
            datos.put("documento", valor.documento.toString());
            datos.put("resolucion", valor.resolucion);
            datos.put("anio_resolucion", valor.anioResolucion);
            db.replaceOrThrow("uvt_dian_local", null, datos);
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }
}
