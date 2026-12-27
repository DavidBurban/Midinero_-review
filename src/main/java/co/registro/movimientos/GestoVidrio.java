package co.registro.movimientos;

/** Estado sin Android: no cambia la pestaña hasta que termina un arrastre válido. */
final class GestoVidrio {
    enum Fase { INACTIVO, TOQUE, ARRASTRE, VERTICAL, ANULADO }
    enum Fin { TOQUE, SOLTAR, OMITIR }

    private final float holgura;
    private Fase fase=Fase.INACTIVO;
    private int puntero=-1;
    private float x0,y0;
    private static final float DOMINANCIA=1.18f;

    GestoVidrio(float holgura) {this.holgura=Math.max(1f,holgura);}
    Fase fase(){return fase;}
    void iniciar(int id,float x,float y) {puntero=id;x0=x;y0=y;fase=Fase.TOQUE;}
    Fase mover(int id,float x,float y) {
        if(fase!=Fase.TOQUE && fase!=Fase.ARRASTRE)return fase;
        if(id!=puntero){fase=Fase.ANULADO;return fase;}
        if(fase==Fase.ARRASTRE)return fase;
        float dx=Math.abs(x-x0),dy=Math.abs(y-y0);
        if(dx>holgura && dx>dy*DOMINANCIA)fase=Fase.ARRASTRE;
        else if(dy>holgura && (dy>dx*DOMINANCIA || dy>2f*holgura))fase=Fase.VERTICAL;
        return fase;
    }
    void cancelar(){fase=Fase.ANULADO;}
    void limpiar(){fase=Fase.INACTIVO;puntero=-1;}
    int puntero(){return puntero;}
    Fin soltar(int id,boolean dentro) {
        Fin fin=id!=puntero?Fin.OMITIR:fase==Fase.TOQUE?Fin.TOQUE:fase==Fase.ARRASTRE && dentro?Fin.SOLTAR:Fin.OMITIR;
        limpiar();
        return fin;
    }

    static int cercana(float x,float[] centros,int seleccionada){
        if(centros.length==0 || !Float.isFinite(x))return -1;
        int mejor=-1;
        float distancia=Float.POSITIVE_INFINITY;
        for(int i=0;i<centros.length;i++){
            if(!Float.isFinite(centros[i]))continue;
            float actual=Math.abs(centros[i]-x);
            if(actual<distancia || actual==distancia && i==seleccionada){distancia=actual;mejor=i;}
        }
        return mejor;
    }

    static float limitar(float x,float[] centros){
        float min=Float.POSITIVE_INFINITY,max=Float.NEGATIVE_INFINITY;
        for(float centro:centros)if(Float.isFinite(centro)){min=Math.min(min,centro);max=Math.max(max,centro);}
        return Float.isFinite(min)?Math.max(min,Math.min(max,x)):x;
    }
}
