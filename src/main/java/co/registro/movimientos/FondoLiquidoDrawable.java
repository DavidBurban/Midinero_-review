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
    private final int[] degradado;
    private final RadialGradient[] halos;
    private LinearGradient cielo;
    private float fase;
    private ValueAnimator animacion;

    FondoLiquidoDrawable(boolean oscuro, ExperienciaVisual experiencia) {
        int[] tonos;
        switch (experiencia) {
            case VERDE:
                degradado = oscuro ? new int[]{0xff0e2219, 0xff153a29, 0xff194238}
                    : new int[]{0xffe1f3e4, 0xffccecd9, 0xffe3f4df};
                tonos = oscuro ? new int[]{0x420e8e74, 0x3c4fa947}
                    : new int[]{0x5032a481, 0x5068b558, 0x55a3e4c0};
                break;
            case ROJA:
                degradado = oscuro ? new int[]{0xff250e1a, 0xff3a1832, 0xff5b243c}
                    : new int[]{0xffffe8ee, 0xffffd9da, 0xfff7e4f4};
                tonos = oscuro ? new int[]{0x4abb3574, 0x458f4c6f}
                    : new int[]{0x55dd6294, 0x40f37d71, 0x66f6a7d3};
                break;
            default:
                degradado = oscuro ? new int[]{0xff061326, 0xff0b2242, 0xff102a54}
                    : new int[]{0xffd6e9ff, 0xffbae0ff, 0xffdce4ff};
                tonos = oscuro ? new int[]{0x4d2563eb, 0x4006b6d4}
                    : new int[]{0x552563eb, 0x4d0ea5e9, 0x667dd3fc};
        }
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
        animacion.setDuration(16000);
        animacion.setRepeatCount(ValueAnimator.INFINITE);
        animacion.setInterpolator(new LinearInterpolator());
        animacion.addUpdateListener(a -> {
            fase = (float) a.getAnimatedValue();
            invalidateSelf();
        });
        float faseAnterior = fase;
        animacion.start();
        animacion.setCurrentFraction(faseAnterior);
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
            degradado,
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
