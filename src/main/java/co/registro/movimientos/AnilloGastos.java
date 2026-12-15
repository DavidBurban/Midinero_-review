package co.registro.movimientos;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.function.IntConsumer;

final class AnilloGastos extends View {
    private final Paint pintura = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF circulo = new RectF();
    private final float[] segmentos;
    private final int[] colores;
    private final int pista;
    private final IntConsumer elegir;
    private float avance = 1f;
    private int seleccion = -1;
    private ValueAnimator dibujo;

    AnilloGastos(Context contexto, ArrayList<Registro.GastoCategoria> categorias,
                 int[] colores, int pista, IntConsumer elegir) {
        super(contexto);
        this.colores = colores;
        this.pista = pista;
        this.elegir = elegir;
        segmentos = new float[categorias.size()];
        double total = 0;
        for (Registro.GastoCategoria categoria : categorias) total += categoria.totalCent;
        for (int i = 0; i < segmentos.length; i++) segmentos[i] = (float) (categorias.get(i).totalCent * 360.0 / total);
        setContentDescription("Anillo de gastos. También puedes filtrar por categoría en la lista.");
        setClickable(true);
        pintura.setStyle(Paint.Style.STROKE);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (!ValueAnimator.areAnimatorsEnabled()) return;
        dibujo = ValueAnimator.ofFloat(0f, 1f);
        dibujo.setDuration(430);
        dibujo.addUpdateListener(a -> {
            avance = (float) a.getAnimatedValue();
            invalidate();
        });
        dibujo.start();
    }

    @Override protected void onDetachedFromWindow() {
        if (dibujo != null) dibujo.cancel();
        super.onDetachedFromWindow();
    }

    void seleccionar(int indice) {
        seleccion = indice;
        invalidate();
    }

    void elegirSegmento(int indice) {
        elegir.accept(indice);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float centroX = getWidth() / 2f, centroY = getHeight() / 2f;
        float lado = Math.min(getWidth(), getHeight());
        float radio = lado * .35f;
        pintura.setStrokeWidth(lado * .13f);
        circulo.set(centroX - radio, centroY - radio, centroX + radio, centroY + radio);
        pintura.setColor(pista);
        canvas.drawOval(circulo, pintura);
        float comienzo = 0;
        for (int i = 0; i < segmentos.length; i++) {
            float tramo = Math.min(segmentos[i], 360f * avance - comienzo);
            if (tramo <= 0f) break;
            float espacio = Math.min(1.2f, tramo / 4f);
            pintura.setColor(colores[i % colores.length]);
            pintura.setAlpha(seleccion < 0 || seleccion == i ? 255 : 92);
            canvas.drawArc(circulo, comienzo - 90f + espacio, tramo - espacio * 2f, false, pintura);
            comienzo += segmentos[i];
        }
        pintura.setAlpha(255);
    }

    @Override public boolean onTouchEvent(MotionEvent evento) {
        if (evento.getActionMasked() != MotionEvent.ACTION_UP) return super.onTouchEvent(evento);
        performClick();
        float x = evento.getX() - getWidth() / 2f, y = evento.getY() - getHeight() / 2f;
        double radio = Math.hypot(x, y) / Math.min(getWidth(), getHeight());
        if (radio < .27) elegir.accept(-1);
        else if (radio < .45) {
            double angulo = (Math.toDegrees(Math.atan2(y, x)) + 450d) % 360d;
            float finalSegmento = 0f;
            for (int i = 0; i < segmentos.length; i++) {
                finalSegmento += segmentos[i];
                if (angulo < finalSegmento || i == segmentos.length - 1) {
                    elegir.accept(i == seleccion ? -1 : i);
                    break;
                }
            }
        }
        return true;
    }

    @Override public boolean performClick() {
        super.performClick();
        return true;
    }
}
