package co.registro.movimientos;

import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;
import java.util.function.LongFunction;

final class AnimacionesIos {
    private static final TimeInterpolator RESORTE = t -> t >= 1f ? 1f
        : (float) (1d - Math.exp(-6d * t) * Math.cos(11d * t));

    private AnimacionesIos() {}

    static void tacto(View vista) {
        vista.setOnTouchListener((v, evento) -> {
            if (!ValueAnimator.areAnimatorsEnabled()) return false;
            int accion = evento.getActionMasked();
            if (accion == MotionEvent.ACTION_DOWN) {
                v.animate().cancel();
                v.animate().scaleX(.96f).scaleY(.96f).setDuration(85)
                    .setInterpolator(new DecelerateInterpolator()).start();
            } else if (accion == MotionEvent.ACTION_UP || accion == MotionEvent.ACTION_CANCEL) {
                soltar(v);
            }
            return false;
        });
    }

    private static void soltar(View vista) {
        vista.animate().cancel();
        if (!ValueAnimator.areAnimatorsEnabled()) {
            vista.setScaleX(1f);
            vista.setScaleY(1f);
            vista.setTranslationX(0f);
            return;
        }
        vista.animate().translationX(0f).scaleX(1f).scaleY(1f)
            .setDuration(340).setInterpolator(RESORTE).start();
    }

    static void expandir(View vista) {
        if (!ValueAnimator.areAnimatorsEnabled()) return;
        vista.setScaleX(.88f);
        vista.setScaleY(.88f);
        vista.setAlpha(0f);
        vista.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(320).setInterpolator(RESORTE).start();
    }

    static void cifra(TextView vista, long previa, long nueva, LongFunction<String> formato) {
        vista.setText(formato.apply(nueva));
        if (previa == nueva || !ValueAnimator.areAnimatorsEnabled()) return;
        ValueAnimator animador = ValueAnimator.ofFloat(0f, 1f);
        animador.setDuration(350);
        animador.setInterpolator(new DecelerateInterpolator());
        animador.addUpdateListener(a -> {
            if (vista.isAttachedToWindow()) {
                vista.setText(formato.apply(Math.round(previa + (nueva - (double) previa) * (float) a.getAnimatedValue())));
            }
        });
        animador.start();
    }

    static void microfono(View vista, boolean activo) {
        if (vista == null) return;
        Object anterior = vista.getTag();
        if (anterior instanceof ValueAnimator) ((ValueAnimator) anterior).cancel();
        vista.setTag(null);
        vista.setScaleX(1f);
        vista.setScaleY(1f);
        if (!activo || !ValueAnimator.areAnimatorsEnabled()) return;
        ValueAnimator onda = ValueAnimator.ofFloat(1f, .86f, 1.06f, 1f);
        onda.setDuration(840);
        onda.setRepeatCount(ValueAnimator.INFINITE);
        onda.addUpdateListener(a -> {
            float escala = (float) a.getAnimatedValue();
            vista.setScaleX(escala);
            vista.setScaleY(escala);
        });
        vista.setTag(onda);
        onda.start();
    }

    static void deslizamiento(View tarjeta, TextView insignia, Runnable derecha, Runnable izquierda) {
        float densidad = tarjeta.getResources().getDisplayMetrics().density;
        int margen = ViewConfiguration.get(tarjeta.getContext()).getScaledTouchSlop();
        tarjeta.setOnTouchListener(new View.OnTouchListener() {
            float x, y;
            boolean horizontal;

            @Override public boolean onTouch(View vista, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        x = e.getRawX();
                        y = e.getRawY();
                        horizontal = false;
                        if (ValueAnimator.areAnimatorsEnabled()) {
                            vista.animate().cancel();
                            vista.animate().scaleX(.96f).scaleY(.96f).setDuration(80).start();
                        }
                        break;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - x;
                        if (!horizontal && Math.abs(dx) > margen && Math.abs(dx) > Math.abs(e.getRawY() - y) * 1.35f) {
                            horizontal = true;
                            vista.getParent().requestDisallowInterceptTouchEvent(true);
                            vista.setPressed(false);
                        }
                        if (horizontal) {
                            if (ValueAnimator.areAnimatorsEnabled())
                                vista.setTranslationX(Math.max(-110 * densidad, Math.min(110 * densidad, dx)));
                            insignia.setGravity(android.view.Gravity.CENTER_VERTICAL
                                | (dx > 0 ? android.view.Gravity.START : android.view.Gravity.END));
                            insignia.setText(dx > 0 ? "Acciones" : "Editar");
                            insignia.setVisibility(View.VISIBLE);
                            return true;
                        }
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        boolean usar = horizontal;
                        horizontal = false;
                        insignia.setVisibility(View.INVISIBLE);
                        soltar(vista);
                        if (usar) {
                            float recorrido = e.getRawX() - x;
                            if (e.getActionMasked() == MotionEvent.ACTION_UP && Math.abs(recorrido) >= 64 * densidad) {
                                vista.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                                if (recorrido > 0) derecha.run(); else izquierda.run();
                            }
                            return true;
                        }
                        break;
                    default:
                        break;
                }
                return false;
            }
        });
    }
}
