package co.registro.movimientos;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.view.animation.DecelerateInterpolator;

final class EstiloCristal {
    final boolean oscuro;
    final ExperienciaVisual experiencia;
    final boolean moderna;
    final boolean marfil;
    final int tinta;
    final int gris;
    final int verde;
    final int rojo;
    final int ambar;
    final int papel;
    final int superficie;
    final int menta;
    final int arena;
    final int primario;
    final int sobrePrimario;
    private final Activity contexto;

    EstiloCristal(Activity contexto, ExperienciaVisual experiencia) {
        this.contexto = contexto;
        this.experiencia = experiencia;
        moderna = experiencia.moderna;
        marfil = experiencia == ExperienciaVisual.MARFIL;
        oscuro = (contexto.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
            == Configuration.UI_MODE_NIGHT_YES;
        boolean azul = experiencia == ExperienciaVisual.AZUL;
        boolean rojoTema = experiencia == ExperienciaVisual.ROJA;
        tinta = marfil ? tono(0xfff4f2ed, 0xff20242a) : rojoTema ? tono(0xffffedf2, 0xff391729) : azul ? tono(0xffedf6ff, 0xff102748) : tono(0xfff0f6e9, 0xff17291f);
        gris = marfil ? tono(0xffa8adb3, 0xff72777f) : rojoTema ? tono(0xffe5b9c5, 0xff73465a) : azul ? tono(0xffafc7e5, 0xff324f78) : tono(0xffb6c5b7, 0xff4c6255);
        verde = marfil ? tono(0xffa8ded2, 0xff286d63) : rojoTema ? tono(0xffffbfcf, 0xff8b1d48) : azul ? tono(0xff7dd3fc, 0xff1646a6) : tono(0xffb8e6ae, 0xff176146);
        rojo = marfil ? tono(0xffffb4a9, 0xffd45c52) : rojoTema ? tono(0xffffb898, 0xffa34a1b) : azul ? tono(0xffff8da1, 0xff9f163f) : tono(0xfff8c0a4, 0xff934b31);
        ambar = azul ? tono(0xfffbbf24, 0xff874700) : tono(0xffffc57c, 0xff835000);
        papel = marfil ? tono(0xff171a1e, 0xfff4f2ed) : rojoTema ? tono(0xff250e1a, 0xffffe8ee) : azul ? tono(0xff061326, 0xffd6e9ff) : tono(0xff151f19, 0xfff5f6ed);
        superficie = marfil ? tono(0xff252a30, 0xffffffff) : rojoTema ? tono(0xff442036, 0xfffff5f7) : azul ? tono(0xff142f52, 0xffecf6ff) : tono(0xff202e25, 0xfffdfdf8);
        menta = marfil ? tono(0xff293b38, 0xffe2efeb) : rojoTema ? tono(0xff63324d, 0xfffbd8e5) : azul ? tono(0xff1f4d80, 0xffc8e6ff) : tono(0xff283d2e, 0xffe4efda);
        arena = marfil ? tono(0xff3a3026, 0xfff1e8db) : rojoTema ? tono(0xff563729, 0xffffe7d7) : azul ? tono(0xff2e3155, 0xffe7e5ff) : tono(0xff3b3028, 0xfff4e8d8);
        primario = marfil ? tono(0xff84c9bb, 0xff286d63) : rojoTema ? tono(0xffad3763, 0xff981c4a) : azul ? tono(0xff2552b6, 0xff1d4ed8)
            : moderna ? tono(0xff216854, 0xff12604b) : tono(0xffc2eab2, 0xff1b503b);
        sobrePrimario = moderna ? Color.WHITE : tono(0xff183322, Color.WHITE);
    }

    private int tono(int noche, int dia) {
        return oscuro ? noche : dia;
    }

    private int dp(int cantidad) {
        return Math.round(cantidad * contexto.getResources().getDisplayMetrics().density);
    }

    View lienzo(ScrollView pantalla, View navegacion, boolean conTeclado) {
        LinearLayout contenido = new LinearLayout(contexto);
        contenido.setOrientation(LinearLayout.VERTICAL);
        contenido.addView(pantalla, new LinearLayout.LayoutParams(-1, 0, 1));
        contenido.addView(navegacion, new LinearLayout.LayoutParams(-1, -2));
        return pagina(contenido, conTeclado);
    }

    View pagina(LinearLayout contenido) {
        return pagina(contenido, false);
    }

    View pagina(LinearLayout contenido, boolean conTeclado) {
        Window ventana = contexto.getWindow();
        ventana.setStatusBarColor(Color.TRANSPARENT);
        ventana.setNavigationBarColor(Color.TRANSPARENT);
        ventana.setStatusBarContrastEnforced(false);
        ventana.setNavigationBarContrastEnforced(false);
        int banderas = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        if (!oscuro) banderas |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        ventana.getDecorView().setSystemUiVisibility(banderas);

        FrameLayout marco = new FrameLayout(contexto);
        if (moderna && !marfil) {
            FondoLiquidoDrawable fondo = new FondoLiquidoDrawable(oscuro, experiencia);
            marco.setBackground(fondo);
            fondo.vincular(marco);
        } else marco.setBackgroundColor(papel);
        marco.addView(contenido, new FrameLayout.LayoutParams(-1, -1));
        contenido.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bordes = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                if (conTeclado) {
                    // Una unión, no una suma: el teclado ya incluye la zona inferior del sistema.
                    android.graphics.Insets teclado = insets.getInsets(WindowInsets.Type.ime());
                    bordes = android.graphics.Insets.max(bordes, teclado);
                }
                v.setPadding(bordes.left, bordes.top, bordes.right, bordes.bottom);
            } else {
                // Android 10 entrega el recorte del IME en los insets legacy con adjustResize.
                v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        return marco;
    }

    void halos(View vista, boolean iniciar) {
        if (vista == null || !(vista.getBackground() instanceof FondoLiquidoDrawable)) return;
        FondoLiquidoDrawable fondo = (FondoLiquidoDrawable) vista.getBackground();
        if (iniciar) fondo.iniciar(); else fondo.detener();
    }

    Drawable balance() {
        switch (experiencia) {
            case MARFIL: return tarjetaPlana(26, superficie, separador());
            case ROJA: return vidrio(30, tono(0xbb49152f, 0xd485214d));
            case VERDE: return vidrio(30, tono(0xbb0f392b, 0xd41a624c));
            default: return vidrio(30, tono(0xbb091e42, 0xd4103670));
        }
    }

    Drawable tarjetaLectura() {
        if (marfil) return tarjetaPlana(22, superficie, separador());
        if (moderna) return vidrioConTinte(24, tono(0x92202020, 0x9fffffff), false);
        GradientDrawable tarjeta = relleno(24, superficie);
        tarjeta.setStroke(dp(1), separador());
        return tarjeta;
    }

    Drawable superficieAsistente(boolean leve) {
        if (marfil) return tarjetaPlana(24, leve ? menta : superficie, separador());
        if (moderna) return vidrioConTinte(30, leve ? tono(0xc4202020, 0xcdffffff) : tono(0xed202020, 0xeaffffff), !leve);
        int luz = oscuro ? (leve ? 0x6639553e : 0xef344c3a) : (leve ? 0xcccfe3c7 : 0xfafffff9);
        int base = oscuro ? 0xee22382d : 0xe0e0edda;
        GradientDrawable cristal = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{luz, base});
        cristal.setCornerRadius(dp(26));
        cristal.setStroke(dp(1), oscuro ? 0xff496551 : 0xffb5cdb0);
        return cristal;
    }

    int separador() {
        switch (experiencia) {
            case MARFIL: return tono(0xff3c4548, 0xffdedbd3);
            case AZUL: return tono(0xff335480, 0xffb7d4f4);
            case ROJA: return tono(0xff694057, 0xffebc9d8);
            default: return tono(0xff34463a, 0xffdce4d7);
        }
    }

    Drawable vidrio(int radio) {
        return vidrio(radio, tono(0x26ffffff, 0x5cffffff));
    }

    Drawable boton(int radio, boolean principal) {
        if (marfil) return botonSolido(radio, principal ? primario : superficie);
        if (moderna) {
            Drawable cara = vidrio(radio, principal ? primario : tono(0x26ffffff, 0x52ffffff));
            return new RippleDrawable(ColorStateList.valueOf(0x2cffffff), cara, relleno(radio, Color.WHITE));
        }
        return botonSolido(radio, principal ? primario : superficie);
    }

    Drawable acceso(boolean seleccionado) {
        return botonSolido(moderna ? 24 : 16, seleccionado ? menta : Color.TRANSPARENT);
    }

    Drawable flecha(int area, int circulo) {
        Drawable cara = botonSolido(999, superficie);
        int inicio = (area - circulo) / 2;
        int fin = area - circulo - inicio;
        return new InsetDrawable(cara, inicio, inicio, fin, fin);
    }

    Drawable botonSolido(int radio, int tinte) {
        GradientDrawable mascara = relleno(radio, Color.WHITE);
        return new RippleDrawable(ColorStateList.valueOf(oscuro ? 0x22ffffff : 0x2217503b),
            relleno(radio, tinte), mascara);
    }

    private GradientDrawable relleno(int radio, int color) {
        GradientDrawable forma = new GradientDrawable();
        forma.setColor(color);
        forma.setCornerRadius(dp(radio));
        return forma;
    }

    private Drawable tarjetaPlana(int radio, int color, int borde) {
        GradientDrawable tarjeta = relleno(radio, color);
        tarjeta.setStroke(dp(1), borde);
        return tarjeta;
    }

    private Drawable vidrioConTinte(int radio, int tinte, boolean saturado) {
        int color = tinte;
        if (oscuro) {
            int base = saturado ? superficie : papel;
            color = (tinte & 0xff000000) | (base & 0x00ffffff);
        }
        return vidrio(radio, color);
    }

    private Drawable vidrio(int radio, int tinte) {
        int luz = tono(0x28ffffff, 0x55ffffff);
        int borde = moderna ? (menta & 0x00ffffff) | 0xd9000000 : 0xb3ffffff;
        return new LayerDrawable(new Drawable[]{
            relleno(radio, tinte),
            new Reflejo(dp(radio), 0f, new int[]{luz, 0x0dffffff, 0x00ffffff}),
            new Reflejo(dp(radio), contexto.getResources().getDisplayMetrics().density, new int[]{0xeaffffff, 0x45ffffff, borde})
        });
    }

    void sombra(View vista, int elevacion) {
        vista.setElevation(dp(elevacion));
        int tinte = (verde & 0x00ffffff) | 0x58000000;
        vista.setOutlineAmbientShadowColor(tinte);
        vista.setOutlineSpotShadowColor(tinte);
    }

    void tacto(View vista) {
        if (moderna) {
            AnimacionesIos.tacto(vista);
            return;
        }
        vista.setOnTouchListener((v, evento) -> {
            if (!ValueAnimator.areAnimatorsEnabled()) return false;
            int accion = evento.getActionMasked();
            if (accion == MotionEvent.ACTION_DOWN || accion == MotionEvent.ACTION_UP || accion == MotionEvent.ACTION_CANCEL) {
                boolean presionado = accion == MotionEvent.ACTION_DOWN;
                v.animate().cancel();
                v.animate().scaleX(presionado ? .97f : 1f).scaleY(presionado ? .97f : 1f)
                    .setDuration(presionado ? 90 : 170)
                    .setInterpolator(new DecelerateInterpolator()).start();
            }
            return false;
        });
    }

    void dialogo(Window ventana) {
        if (ventana == null) return;
        if (marfil) {
            ventana.setBackgroundDrawable(new InsetDrawable(tarjetaPlana(26, superficie, separador()), dp(14), dp(8), dp(14), dp(8)));
            ventana.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            ventana.setDimAmount(.38f);
            return;
        }
        int tinte = moderna ? superficie : tono(0xff203735, 0xfff4faf7);
        Drawable flotante = vidrio(28, tinte);
        ventana.setBackgroundDrawable(new InsetDrawable(flotante, dp(14), dp(8), dp(14), dp(8)));
        ventana.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        ventana.setDimAmount(oscuro ? .65f : .40f);
    }

    /** Dibuja un reflejo interior o un trazo. El borde se mantiene hueco para no tapar el fondo. */
    private static final class Reflejo extends Drawable {
        private final float radio;
        private final float trazo;
        private final int[] colores;
        private final Paint pintura = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF figura = new RectF();

        Reflejo(float radio, float trazo, int[] colores) {
            this.radio = radio;
            this.trazo = trazo;
            this.colores = colores;
            if (trazo > 0f) {
                pintura.setStyle(Paint.Style.STROKE);
                pintura.setStrokeWidth(trazo);
            }
        }

        @Override protected void onBoundsChange(Rect zona) {
            super.onBoundsChange(zona);
            figura.set(zona);
            figura.inset(trazo / 2f, trazo / 2f);
            if (figura.isEmpty()) return;
            boolean borde = trazo > 0f;
            pintura.setShader(new LinearGradient(figura.left, figura.top,
                borde ? figura.right : figura.left,
                borde ? figura.bottom : figura.top + figura.height() * .45f,
                colores, borde ? new float[]{0f, .5f, 1f} : new float[]{0f, .38f, 1f},
                Shader.TileMode.CLAMP));
        }

        @Override public void draw(Canvas lienzo) {
            if (figura.isEmpty()) return;
            float curva = Math.min(Math.max(0f, radio - trazo / 2f), Math.min(figura.width(), figura.height()) / 2f);
            lienzo.drawRoundRect(figura, curva, curva, pintura);
        }

        @Override public void setAlpha(int alpha) {
            pintura.setAlpha(alpha);
            invalidateSelf();
        }

        @Override public void setColorFilter(ColorFilter filtro) {
            pintura.setColorFilter(filtro);
            invalidateSelf();
        }

        @Override public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
