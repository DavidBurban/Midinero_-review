package co.registro.movimientos;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

final class ResumenPdf {
    private static final int ANCHO = 595, ALTO = 842, MARGEN = 44;
    private final PdfDocument documento;
    private final Paint tinta = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String periodo;
    private int numero;
    private PdfDocument.Page pagina;
    private int y;

    private ResumenPdf(PdfDocument documento, YearMonth mes, String moneda) {
        this.documento = documento;
        periodo = mes.format(DateTimeFormatter.ofPattern("MMMM uuuu", Locale.forLanguageTag("es-CO"))) + " · " + moneda;
    }

    static void escribir(Context contexto, YearMonth mes, String moneda, OutputStream destino) throws IOException {
        Registro.ResumenMensual resumen;
        ArrayList<Registro.GastoCategoria> categorias;
        JSONArray movimientos;
        synchronized (Registro.class) {
            resumen = Registro.resumenMensual(contexto, mes, moneda);
            categorias = Registro.gastosPorCategoria(contexto, mes, moneda);
            movimientos = Registro.listaMes(contexto, mes, moneda);
        }
        PdfDocument documento = new PdfDocument();
        try {
            ResumenPdf formato = new ResumenPdf(documento, mes, moneda);
            try {
                formato.hoja();
                formato.fila("Balance · " + importe(resumen.balanceCent), 18, true);
                formato.fila("Ingresos confirmados · " + importe(resumen.ingresosCent), 13, false);
                formato.fila("Gastos confirmados · " + importe(resumen.gastosCent), 13, false);
                formato.y += 14;
                formato.fila("Gastos por categoría", 15, true);
                if (categorias.isEmpty()) formato.fila("Sin gastos confirmados.", 12, false);
                for (Registro.GastoCategoria c : categorias) {
                    formato.fila(c.categoria + " · " + importe(c.totalCent), 12, false);
                }
                formato.y += 14;
                formato.fila("Movimientos del mes", 15, true);
                if (movimientos.length() == 0) formato.fila("Sin movimientos.", 12, false);
                for (int i = 0; i < movimientos.length(); i++) {
                    JSONObject item = movimientos.optJSONObject(i);
                    String tipo = item.optString("tipo"), fecha = item.optString("fechaCivil");
                    String valor = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO"))
                        .format(new BigDecimal(item.optString("monto")));
                    String estado = item.optString("estado");
                    formato.fila(fecha + " · " + tipo + " · " + valor + " · " + estado, 11, true);
                    String motivo = item.optString("motivo"), categoria = item.optString("categoria");
                    String de = item.optString("cuentaOrigen"), a = item.optString("cuentaDestino");
                    ArrayList<String> datos = new ArrayList<>();
                    if (!motivo.isEmpty()) datos.add(motivo);
                    if (!categoria.isEmpty()) datos.add(categoria);
                    if (!de.isEmpty() || !a.isEmpty()) datos.add(de.isEmpty() ? a : a.isEmpty() ? de : de + " → " + a);
                    String detalle = String.join(" · ", datos);
                    if (!detalle.isEmpty()) formato.fila(detalle, 10, false);
                    formato.y += 5;
                }
            } finally {
                formato.cerrarPagina();
            }
            documento.writeTo(destino);
        } finally {
            documento.close();
        }
    }

    private void hoja() {
        cerrarPagina();
        pagina = documento.startPage(new PdfDocument.PageInfo.Builder(ANCHO, ALTO, ++numero).create());
        y = 54;
        dibujar("Mi Dinero · Resumen mensual", 21, true);
        dibujar(periodo, 12, false);
        y += 19;
    }

    private void cerrarPagina() {
        if (pagina == null) return;
        Canvas lienzo = pagina.getCanvas();
        tinta.setTextSize(10);
        tinta.setTypeface(Typeface.DEFAULT);
        tinta.setColor(0xff375475);
        lienzo.drawText("Mi Dinero · " + numero, MARGEN, ALTO - 30, tinta);
        documento.finishPage(pagina);
        pagina = null;
    }

    private void fila(String texto, int tam, boolean negrita) {
        String resto = texto.replaceAll("\\s+", " ").trim();
        while (!resto.isEmpty()) {
            if (y > ALTO - MARGEN - tam) hoja();
            tinta.setTextSize(tam);
            tinta.setTypeface(negrita ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            int limite = tinta.breakText(resto, true, ANCHO - MARGEN * 2f, null);
            if (limite < resto.length()) {
                int palabra = resto.lastIndexOf(' ', Math.max(0, limite - 1));
                if (palabra > 0) limite = palabra;
                if (limite > 0 && Character.isHighSurrogate(resto.charAt(limite - 1))) limite--;
            }
            limite = Math.max(1, limite);
            dibujar(resto.substring(0, limite), tam, negrita);
            resto = resto.substring(limite).trim();
        }
    }

    private void dibujar(String texto, int tam, boolean negrita) {
        tinta.setTextSize(tam);
        tinta.setTypeface(negrita ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        tinta.setColor(negrita ? 0xff132c54 : 0xff375475);
        pagina.getCanvas().drawText(texto, MARGEN, y, tinta);
        y += tam + 5;
    }

    private static String importe(long centavos) {
        return NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO")).format(BigDecimal.valueOf(centavos, 2));
    }
}
