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
    final boolean azul;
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

    EstiloCristal(Activity contexto, boolean azul) {
        this.contexto = contexto;
        this.azul = azul;
        oscuro = (contexto.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
            == Configuration.UI_MODE_NIGHT_YES;
        tinta = azul ? (oscuro ? 0xffedf6ff : 0xff102748) : (oscuro ? 0xfff0f6e9 : 0xff17291f);
        gris = azul ? (oscuro ? 0xffafc7e5 : 0xff324f78) : (oscuro ? 0xffb6c5b7 : 0xff4c6255);
        verde = azul ? (oscuro ? 0xff7dd3fc : 0xff1646a6) : (oscuro ? 0xffb8e6ae : 0xff176146);
        rojo = azul ? (oscuro ? 0xffff8da1 : 0xff9f163f) : (oscuro ? 0xfff8c0a4 : 0xff934b31);
        ambar = azul ? (oscuro ? 0xfffbbf24 : 0xff874700) : (oscuro ? 0xffffc57c : 0xff835000);
        papel = azul ? (oscuro ? 0xff061326 : 0xffd6e9ff) : (oscuro ? 0xff151f19 : 0xfff5f6ed);
        superficie = azul ? (oscuro ? 0xff142f52 : 0xffecf6ff) : (oscuro ? 0xff202e25 : 0xfffdfdf8);
        menta = azul ? (oscuro ? 0xff164473 : 0xffc8e6ff) : (oscuro ? 0xff283d2e : 0xffe4efda);
        arena = azul ? (oscuro ? 0xff2e3155 : 0xffe7e5ff) : (oscuro ? 0xff3b3028 : 0xfff4e8d8);
        primario = azul ? (oscuro ? 0xff8ac8ff : 0xff1d4ed8) : (oscuro ? 0xffc2eab2 : 0xff1b503b);
        sobrePrimario = azul ? 0xffffffff : (oscuro ? 0xff183322 : 0xffffffff);
    }

    private int dp(int cantidad) {
        return Math.round(cantidad * contexto.getResources().getDisplayMetrics().density);
    }

    View lienzo(ScrollView pantalla, View navegacion) {
        LinearLayout contenido = new LinearLayout(contexto);
        contenido.setOrientation(LinearLayout.VERTICAL);
        contenido.addView(pantalla, new LinearLayout.LayoutParams(-1, 0, 1));
        contenido.addView(navegacion, new LinearLayout.LayoutParams(-1, -2));
        return pagina(contenido);
    }

    View pagina(LinearLayout contenido) {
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
        if (azul) {
            FondoLiquidoDrawable fondo = new FondoLiquidoDrawable(oscuro);
            marco.setBackground(fondo);
            fondo.vincular(marco);
        } else marco.setBackgroundColor(papel);
        marco.addView(contenido, new FrameLayout.LayoutParams(-1, -1));
        contenido.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bordes = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(bordes.left, bordes.top, bordes.right, bordes.bottom);
            } else {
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
        return vidrio(30, oscuro ? 0x80091e42 : 0x990f2d5c, false);
    }

    Drawable tarjetaLectura() {
        if (azul) return vidrio(24, oscuro ? 0x441b3969 : 0x8cffffff, false);
        GradientDrawable tarjeta = relleno(24, superficie);
        tarjeta.setStroke(dp(1), separador());
        return tarjeta;
    }

    Drawable superficieAsistente(boolean leve) {
        if (azul) return vidrio(28, oscuro ? 0x66122550 : 0x88ffffff, false);
        int luz = oscuro ? (leve ? 0x6639553e : 0xef344c3a) : (leve ? 0xcccfe3c7 : 0xfafffff9);
        int base = oscuro ? 0xee22382d : 0xe0e0edda;
        GradientDrawable cristal = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{luz, base});
        cristal.setCornerRadius(dp(26));
        cristal.setStroke(dp(1), oscuro ? 0xff496551 : 0xffb5cdb0);
        return cristal;
    }

    int separador() {
        return azul ? (oscuro ? 0xff335480 : 0xffb7d4f4) : (oscuro ? 0xff34463a : 0xffdce4d7);
    }

    Drawable vidrio(int radio) {
        return vidrio(radio, oscuro ? 0x26ffffff : 0x5cffffff, false);
    }

    Drawable boton(int radio, boolean principal) {
        if (azul) {
            Drawable cara = vidrio(radio, principal ? 0xf01d4ed8 : (oscuro ? 0x26ffffff : 0x52ffffff), false);
            return new RippleDrawable(ColorStateList.valueOf(0x30bae6fd), cara, relleno(radio, Color.WHITE));
        }
        return botonSolido(radio, principal ? primario : superficie);
    }

    Drawable acceso(boolean seleccionado) {
        return botonSolido(16, seleccionado ? menta : Color.TRANSPARENT);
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

    private Drawable vidrio(int radio, int tinte, boolean esmeralda) {
        int luz = oscuro ? 0x33ffffff : 0x66ffffff;
        int[] destellos = azul ? new int[]{0xccbae6fd, 0x55ffffff, 0x99bae6fd} : esmeralda
            ? new int[]{0xccbef2e2, 0x40ffffff, 0xb3bef2e2}
            : new int[]{0xf2ffffff, 0x40ffffff, 0xb3ffffff};
        return new LayerDrawable(new Drawable[]{
            relleno(radio, tinte),
            new Reflejo(dp(radio), 0f, new int[]{luz, oscuro ? 0x0dffffff : 0x18ffffff, 0x00ffffff}),
            new Reflejo(dp(radio), contexto.getResources().getDisplayMetrics().density * 1.35f, destellos)
        });
    }

    void sombra(View vista, int elevacion) {
        vista.setElevation(dp(elevacion));
        vista.setOutlineAmbientShadowColor(azul ? 0x60408fff : (oscuro ? 0x6050bfa7 : 0x604e7974));
        vista.setOutlineSpotShadowColor(azul ? 0x453653db : (oscuro ? 0x4542b7a2 : 0x47496d77));
    }

    void tacto(View vista) {
        if (azul) {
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
        int tinte = azul ? (oscuro ? 0xf2193159 : 0xf2edf6ff) : (oscuro ? 0xff203735 : 0xfff4faf7);
        Drawable flotante = vidrio(28, tinte, false);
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
