package co.registro.movimientos;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.animation.LinearInterpolator;

final class FondoLiquidoDrawable extends Drawable {
    private final Paint pintura = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix traslacion = new Matrix();
    private final boolean oscuro;
    private final RadialGradient[] halos;
    private LinearGradient cielo;
    private float fase;
    private ValueAnimator animacion;

    FondoLiquidoDrawable(boolean oscuro) {
        this.oscuro = oscuro;
        int[] tonos = oscuro ? new int[]{0x4d2563eb, 0x4006b6d4}
            : new int[]{0x552563eb, 0x4d0ea5e9, 0x667dd3fc};
        halos = new RadialGradient[tonos.length];
        for (int i = 0; i < tonos.length; i++) {
            halos[i] = new RadialGradient(0, 0, 1, tonos[i], tonos[i] & 0x00ffffff, Shader.TileMode.CLAMP);
        }
    }

    void vincular(View vista) {
        vista.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { iniciar(); }
            @Override public void onViewDetachedFromWindow(View v) { detener(); }
        });
    }

    void iniciar() {
        if (animacion != null || !ValueAnimator.areAnimatorsEnabled()) return;
        animacion = ValueAnimator.ofFloat(0f, 1f);
        animacion.setDuration(14000);
        animacion.setRepeatCount(ValueAnimator.INFINITE);
        animacion.setInterpolator(new LinearInterpolator());
        animacion.addUpdateListener(a -> {
            fase = (float) a.getAnimatedValue();
            invalidateSelf();
        });
        animacion.start();
    }

    void detener() {
        if (animacion != null) {
            animacion.cancel();
            animacion = null;
        }
    }

    @Override protected void onBoundsChange(Rect limites) {
        if (limites.isEmpty()) {
            cielo = null;
            return;
        }
        cielo = new LinearGradient(limites.left, limites.top, limites.right, limites.bottom,
            oscuro ? new int[]{0xff061326, 0xff0b2242, 0xff102a54} : new int[]{0xffd6e9ff, 0xffbae0ff, 0xffdce4ff},
            null, Shader.TileMode.CLAMP);
    }

    @Override public void draw(Canvas lienzo) {
        if (cielo == null) return;
        Rect area = getBounds();
        pintura.setShader(cielo);
        lienzo.drawRect(area, pintura);
        float lado = Math.max(area.width(), area.height());
        for (int i = 0; i < halos.length; i++) {
            double angulo = fase * Math.PI * 2.0 + i * 2.1;
            float x = area.left + area.width() * (.20f + i * .30f + .11f * (float) Math.cos(angulo));
            float y = area.top + area.height() * (.20f + i * .30f + .07f * (float) Math.sin(angulo));
            float radio = lado * (.43f + i * .04f);
            traslacion.setScale(radio, radio);
            traslacion.postTranslate(x, y);
            halos[i].setLocalMatrix(traslacion);
            pintura.setShader(halos[i]);
            lienzo.drawRect(area, pintura);
        }
    }

    @Override public void setAlpha(int alpha) { pintura.setAlpha(alpha); invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter filtro) { pintura.setColorFilter(filtro); invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
