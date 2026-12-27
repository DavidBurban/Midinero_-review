package co.registro.movimientos;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewParent;
import android.view.accessibility.AccessibilityManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;

/** Capa de control, detrás de las pestañas reales. Sin captura, desenfoque ni mapa de bits. */
final class BarraVidrio extends LinearLayout {
    private final GestoVidrio gesto;
    private final AccessibilityManager accesibilidad;
    private final EstiloCristal estilo;
    private final Paint pintura=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF cuerpo=new RectF(),gota=new RectF();
    private float[] centros=new float[0];
    private float centro=Float.NaN, amplitud=1f, ultimaX;
    private LinearGradient fondo, reflejo;
    private ValueAnimator resorte;
    private boolean preparado=false;
    private final float densidad;
    private final PaletaVidrio tonos;
    private LinearGradient brilloSuperior;

    BarraVidrio(Context contexto,EstiloCristal estilo) {
        super(contexto);
        this.estilo=estilo;
        densidad=getResources().getDisplayMetrics().density;
        gesto=new GestoVidrio(ViewConfiguration.get(contexto).getScaledTouchSlop());
        accesibilidad=contexto.getSystemService(AccessibilityManager.class);
        tonos=new PaletaVidrio(estilo.superficie,estilo.menta,estilo.papel,estilo.tinta,estilo.gris,estilo.verde,estilo.oscuro);
        setWillNotDraw(false);
        setOrientation(HORIZONTAL);
        setClipChildren(false);
    }
    private float dp(float n){return n*densidad;}
    int tono(boolean seleccionada) {
        return seleccionada?tonos.tintaActiva:tonos.tintaInactiva;
    }
    Drawable tocar() {
        int foco=estilo.oscuro ? 0x16ffffff : 0x14213448, presion=estilo.oscuro ? 0x39ffffff : 0x29213448;
        ColorStateList estados=new ColorStateList(new int[][]{{android.R.attr.state_focused},
            {android.R.attr.state_pressed},{}},new int[]{foco,presion,presion});
        GradientDrawable mascara=new GradientDrawable();mascara.setCornerRadius(dp(24));mascara.setColor(Color.WHITE);
        return new RippleDrawable(estados,null,mascara);
    }
    Drawable marcoFoco() {
        android.graphics.drawable.StateListDrawable estados=new android.graphics.drawable.StateListDrawable();
        GradientDrawable aro=new GradientDrawable();aro.setColor(Color.TRANSPARENT);aro.setCornerRadius(dp(23));
        aro.setStroke(Math.max(1,Math.round(dp(2))),tonos.tintaActiva);
        estados.addState(new int[]{android.R.attr.state_focused},new android.graphics.drawable.InsetDrawable(aro,Math.round(dp(1))));
        estados.addState(new int[]{},new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        return estados;
    }
    static Drawable fondoControl(EstiloCristal e,float densidad){
        int a=PaletaVidrio.alpha(PaletaVidrio.mezcla(e.superficie,Color.WHITE,e.oscuro?.10f:.58f),e.oscuro?244:249);
        int z=PaletaVidrio.alpha(PaletaVidrio.mezcla(e.superficie,e.menta,.66f),e.oscuro?240:251);
        GradientDrawable forma=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{a,z});
        forma.setStroke(Math.max(1,Math.round(densidad)),PaletaVidrio.mezcla(e.menta,e.verde,e.oscuro?.48f:.23f));
        forma.setCornerRadius(26*densidad);
        return forma;
    }

    @Override protected void onSizeChanged(int w,int h,int viejoW,int viejoH){
        super.onSizeChanged(w,h,viejoW,viejoH);
        if(h<=0)return;
        fondo=new LinearGradient(0,0,0,h,tonos.barSuperior,tonos.barInferior,Shader.TileMode.CLAMP);
        brilloSuperior=new LinearGradient(0,dp(1),0,Math.max(dp(2),h*.48f),
            estilo.oscuro?0x40ffffff:0xa0ffffff,0x00ffffff,Shader.TileMode.CLAMP);
        reflejo=new LinearGradient(0,dp(4),0,Math.max(dp(5),h-dp(4)),
            new int[]{tonos.gotaSuperior,tonos.gotaCentro,tonos.gotaInferior},new float[]{0f,.44f,1f},Shader.TileMode.CLAMP);
    }
    @Override protected void onLayout(boolean cambio,int l,int t,int r,int b){
        super.onLayout(cambio,l,t,r,b);
        if(centros.length!=getChildCount())centros=new float[getChildCount()];
        for(int i=0;i<centros.length;i++){
            View v=getChildAt(i);centros[i]=v.getVisibility()==VISIBLE?(v.getLeft()+v.getRight())/2f:Float.NaN;
        }
        if(cambio){
            detenerAnimacion();
            if(gesto.fase()==GestoVidrio.Fase.ARRASTRE){gesto.cancelar();permitirPadre();}
            centro=Float.NaN;amplitud=1f;
        }
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        if(fondo==null || getWidth()<=0)return;
        float bordeMedio=dp(.5f);
        cuerpo.set(bordeMedio,bordeMedio,getWidth()-bordeMedio,getHeight()-bordeMedio);
        float radio=Math.min(dp(32),cuerpo.height()/2);
        relleno(c,cuerpo,radio,fondo);
        delinear(c,cuerpo,radio,tonos.borde,1);
        cuerpo.inset(dp(1),dp(1));
        pintura.setColor(Color.WHITE);pintura.setShader(brilloSuperior);
        c.drawRoundRect(cuerpo,Math.max(0,radio-dp(1)),Math.max(0,radio-dp(1)),pintura);
        pintura.setShader(null);
        int seleccion=seleccionada();
        if(seleccion<0 || seleccion>=centros.length)return;
        float x=Float.isNaN(centro)?centros[seleccion]:centro;
        int cercana=GestoVidrio.cercana(x,centros,seleccion);
        if(cercana<0)return;
        float media=Math.max(dp(12),(getChildAt(cercana).getWidth()-dp(2))/2f*amplitud);
        float altura=Math.max(dp(24),getHeight()-2*dp(6));
        if(amplitud>1f)altura*=1f-(amplitud-1f)*.24f;
        float y=getHeight()/2f;
        gota.set(Math.max(dp(3),x-media),y-altura/2,Math.min(getWidth()-dp(3),x+media),y+altura/2);
        float r=Math.min(gota.width(),gota.height())/2f;
        relleno(c,gota,r,reflejo);
        delinear(c,gota,r,tonos.bordeGota,1);
    }
    private void relleno(Canvas c,RectF f,float r,Shader s){
        pintura.setStyle(Paint.Style.FILL);pintura.setColor(Color.WHITE);pintura.setShader(s);
        c.drawRoundRect(f,r,r,pintura);pintura.setShader(null);
    }
    private void delinear(Canvas c,RectF f,float r,int color,float ancho){
        pintura.setStyle(Paint.Style.STROKE);pintura.setStrokeWidth(dp(ancho));pintura.setColor(color);
        c.drawRoundRect(f,r,r,pintura);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e){
        int accion=e.getActionMasked();
        if(accion==MotionEvent.ACTION_DOWN){
            detenerAnimacion();
            centro=Float.NaN;amplitud=1f;
            preparado=(accesibilidad==null || !accesibilidad.isTouchExplorationEnabled()) && seleccionada()>=0 && centros.length>1;
            gesto.limpiar();
            if(preparado)gesto.iniciar(e.getPointerId(0),e.getX(),e.getY());
            invalidate();
            boolean manejado=super.dispatchTouchEvent(e);
            return manejado || preparado;
        }
        if(!preparado)return super.dispatchTouchEvent(e);
        if(accion==MotionEvent.ACTION_POINTER_DOWN || accion==MotionEvent.ACTION_CANCEL){
            if(gesto.fase()==GestoVidrio.Fase.TOQUE)anularHijo(e);
            gesto.cancelar();permitirPadre();regresar();
            return true;
        }
        if(accion==MotionEvent.ACTION_MOVE){
            int indice=e.findPointerIndex(gesto.puntero());
            GestoVidrio.Fase anterior=gesto.fase();
            GestoVidrio.Fase fase=indice<0?GestoVidrio.Fase.ANULADO:
                gesto.mover(e.getPointerId(indice),e.getX(indice),e.getY(indice));
            if(indice<0)gesto.cancelar();
            if(fase==GestoVidrio.Fase.ARRASTRE){
                float x=e.getX(indice);
                if(anterior!=fase){
                    anularHijo(e);
                    ViewParent padre=getParent();
                    if(padre!=null)padre.requestDisallowInterceptTouchEvent(true);
                    ultimaX=x;
                }
                centro=GestoVidrio.limitar(x,centros);
                amplitud=ValueAnimator.areAnimatorsEnabled()?1f+Math.min(.06f,Math.abs(x-ultimaX)/dp(94)) : 1f;
                ultimaX=x;invalidate();return true;
            }
            if(fase==GestoVidrio.Fase.VERTICAL || fase==GestoVidrio.Fase.ANULADO){
                if(anterior==GestoVidrio.Fase.TOQUE)anularHijo(e);
                permitirPadre();
                return false;
            }
            super.dispatchTouchEvent(e);
            return true;
        }
        if(accion==MotionEvent.ACTION_UP){
            preparado=false;permitirPadre();
            boolean dentro=e.getX()>=0 && e.getX()<getWidth() && e.getY()>=0 && e.getY()<getHeight();
            GestoVidrio.Fin fin=gesto.soltar(e.getPointerId(0),dentro);
            if(fin==GestoVidrio.Fin.TOQUE) return super.dispatchTouchEvent(e);
            if(fin==GestoVidrio.Fin.SOLTAR){
                int seleccion=seleccionada(),destino=GestoVidrio.cercana(e.getX(),centros,seleccion);
                if(destino>=0)acercar(destino,destino!=seleccion);
                else regresar();
            } else regresar();
            return true;
        }
        return true;
    }

    private void anularHijo(MotionEvent e){
        MotionEvent cancelar=MotionEvent.obtain(e);
        cancelar.setAction(MotionEvent.ACTION_CANCEL);
        super.dispatchTouchEvent(cancelar);
        cancelar.recycle();
    }
    private int seleccionada(){
        for(int i=0;i<getChildCount();i++)if(getChildAt(i).isSelected())return i;
        return -1;
    }
    private void permitirPadre(){
        ViewParent padre=getParent();if(padre!=null)padre.requestDisallowInterceptTouchEvent(false);
    }
    private void regresar(){
        int seleccion=seleccionada();
        if(seleccion>=0 && seleccion<centros.length && !Float.isNaN(centro))acercar(seleccion,false);
        else {centro=Float.NaN;amplitud=1f;invalidate();}
    }

    private void acercar(int destino,boolean confirmar){
        detenerAnimacion();
        View v=getChildAt(destino);
        Runnable finaliza=()->{
            centro=Float.NaN;amplitud=1f;invalidate();
            if(confirmar && isAttachedToWindow() && v.isEnabled() && v.getParent()==this)v.performClick();
        };
        if(!ValueAnimator.areAnimatorsEnabled() || Float.isNaN(centro) || !isAttachedToWindow()){
            finaliza.run();return;
        }
        float inicio=centro,objetivo=centros[destino],estirado=amplitud;
        ValueAnimator actual=ValueAnimator.ofFloat(0,1);resorte=actual;
        actual.setDuration(135);actual.setInterpolator(new DecelerateInterpolator(1.7f));
        actual.addUpdateListener(a->{
            float cuota=(float)a.getAnimatedValue();
            centro=inicio+(objetivo-inicio)*cuota;amplitud=1f+(estirado-1f)*(1f-cuota);invalidate();
        });
        actual.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator anim){
                if(resorte!=actual)return;
                resorte=null;finaliza.run();
            }
        });
        actual.start();
    }
    private void detenerAnimacion(){
        if(resorte==null)return;
        ValueAnimator anterior=resorte;resorte=null;anterior.cancel();
    }
    @Override protected void onDetachedFromWindow(){
        detenerAnimacion();gesto.limpiar();preparado=false;centro=Float.NaN;amplitud=1f;
        super.onDetachedFromWindow();
    }

}
