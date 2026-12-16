package co.registro.movimientos;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/** Controles de línea a 24 puntos, independientes de la densidad del teléfono. */
final class IconoPortada extends Drawable {
    enum Tipo { INICIO, FONDOS, REPORTES, AJUSTES, IMPORTAR, AVISOS, PRESUPUESTO, COMPROMISOS, OJO, OCULTO,
        VOLVER, AVANZAR, SUMAR, ENTRADA, SALIDA, TRASLADO, HERRAMIENTAS, MICROFONO }

    private final Tipo tipo;
    private final Paint pintura = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path trazo = new Path();

    IconoPortada(Tipo tipo, int color) {
        this.tipo = tipo;
        pintura.setColor(color);
        pintura.setStrokeWidth(1.65f);
        pintura.setStrokeCap(Paint.Cap.ROUND);
        pintura.setStrokeJoin(Paint.Join.ROUND);
        pintura.setStyle(Paint.Style.STROKE);
    }

    @Override public void draw(Canvas lienzo) {
        Rect caja = getBounds();
        if (caja.isEmpty()) return;
        int marca = lienzo.save();
        lienzo.translate(caja.left, caja.top);
        lienzo.scale(caja.width() / 24f, caja.height() / 24f);
        switch (tipo) {
            case INICIO:
                linea(lienzo, 3, 11, 12, 4, 21, 11);
                linea(lienzo, 5.5f, 10, 5.5f, 20, 10, 20, 10, 15, 14, 15, 14, 20, 18.5f, 20, 18.5f, 10);
                break;
            case FONDOS:
                linea(lienzo, 4, 8, 16, 4, 18, 8);
                lienzo.drawRoundRect(3, 8, 21, 20, 3, 3, pintura);
                lienzo.drawRoundRect(14, 12, 21, 16, 2, 2, pintura);
                lienzo.drawPoint(17, 14, pintura);
                break;
            case REPORTES:
                linea(lienzo, 4, 4, 4, 20, 21, 20);
                lienzo.drawLine(8, 16, 8, 12, pintura);
                lienzo.drawLine(13, 16, 13, 7, pintura);
                lienzo.drawLine(18, 16, 18, 10, pintura);
                break;
            case AJUSTES:
                lienzo.drawLine(4, 6, 20, 6, pintura);
                lienzo.drawLine(4, 12, 20, 12, pintura);
                lienzo.drawLine(4, 18, 20, 18, pintura);
                lienzo.drawLine(8, 4, 8, 8, pintura);
                lienzo.drawLine(15, 10, 15, 14, pintura);
                lienzo.drawLine(10, 16, 10, 20, pintura);
                break;
            case IMPORTAR:
                linea(lienzo, 4, 14, 4, 20, 20, 20, 20, 14);
                linea(lienzo, 8, 11, 12, 15, 16, 11);
                lienzo.drawLine(12, 4, 12, 15, pintura);
                break;
            case AVISOS:
                lienzo.drawRoundRect(4, 4, 20, 17, 3, 3, pintura);
                linea(lienzo, 7, 17, 7, 21, 11, 17);
                lienzo.drawLine(8, 9, 16, 9, pintura);
                lienzo.drawLine(8, 13, 13, 13, pintura);
                break;
            case PRESUPUESTO:
                lienzo.drawCircle(12, 12, 8, pintura);
                linea(lienzo, 12, 4, 12, 12, 19, 16);
                break;
            case COMPROMISOS:
                lienzo.drawRoundRect(4, 6, 20, 21, 2, 2, pintura);
                lienzo.drawLine(4, 11, 20, 11, pintura);
                lienzo.drawLine(8, 4, 8, 8, pintura);
                lienzo.drawLine(16, 4, 16, 8, pintura);
                linea(lienzo, 9, 15, 11, 17, 15, 13);
                break;
            case VOLVER:
                linea(lienzo, 13, 5, 6, 12, 13, 19);
                lienzo.drawLine(6, 12, 20, 12, pintura);
                break;
            case AVANZAR:
                linea(lienzo, 9, 6, 15, 12, 9, 18);
                break;
            case SUMAR:
                lienzo.drawLine(12, 5, 12, 19, pintura);
                lienzo.drawLine(5, 12, 19, 12, pintura);
                break;
            case ENTRADA:
                lienzo.drawLine(6, 6, 18, 18, pintura);
                linea(lienzo, 10, 18, 18, 18, 18, 10);
                break;
            case SALIDA:
                lienzo.drawLine(6, 18, 18, 6, pintura);
                linea(lienzo, 10, 6, 18, 6, 18, 14);
                break;
            case TRASLADO:
                linea(lienzo, 4, 8, 20, 8, 16, 4);
                linea(lienzo, 20, 16, 4, 16, 8, 20);
                break;
            case MICROFONO:
                lienzo.drawRoundRect(9, 3, 15, 14, 3, 3, pintura);
                lienzo.drawArc(6, 7, 18, 17.5f, 0, 180, false, pintura);
                lienzo.drawLine(12, 17.5f, 12, 21, pintura);
                lienzo.drawLine(9, 21, 15, 21, pintura);
                break;
            case HERRAMIENTAS:
                lienzo.drawRoundRect(3, 3, 10, 10, 1.5f, 1.5f, pintura);
                lienzo.drawRoundRect(14, 3, 21, 10, 1.5f, 1.5f, pintura);
                lienzo.drawRoundRect(3, 14, 10, 21, 1.5f, 1.5f, pintura);
                lienzo.drawRoundRect(14, 14, 21, 21, 1.5f, 1.5f, pintura);
                break;
            case OJO:
            case OCULTO:
                trazo.reset();
                trazo.moveTo(3, 12);
                trazo.cubicTo(8, 5, 16, 5, 21, 12);
                trazo.cubicTo(16, 19, 8, 19, 3, 12);
                lienzo.drawPath(trazo, pintura);
                lienzo.drawCircle(12, 12, 2.3f, pintura);
                if (tipo == Tipo.OCULTO) lienzo.drawLine(5, 4, 19, 20, pintura);
                break;
        }
        lienzo.restoreToCount(marca);
    }

    private void linea(Canvas lienzo, float... puntos) {
        trazo.reset();
        trazo.moveTo(puntos[0], puntos[1]);
        for (int i = 2; i < puntos.length; i += 2) trazo.lineTo(puntos[i], puntos[i + 1]);
        lienzo.drawPath(trazo, pintura);
    }

    @Override public void setAlpha(int alpha) {
        pintura.setAlpha(alpha);
        invalidateSelf();
    }

    @Override public void setColorFilter(ColorFilter filtro) {
        pintura.setColorFilter(filtro);
        invalidateSelf();
    }

    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
