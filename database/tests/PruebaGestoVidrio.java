package co.registro.movimientos;

public final class PruebaGestoVidrio {
    static void verificar(boolean condicion) {if(!condicion)throw new AssertionError("gesto de navegación");}
    public static void main(String[] args) {
        GestoVidrio g=new GestoVidrio(10);
        g.iniciar(7,40,30);
        verificar(g.mover(7,49,31)==GestoVidrio.Fase.TOQUE);
        verificar(g.soltar(7,true)==GestoVidrio.Fin.TOQUE);
        verificar(g.soltar(7,true)==GestoVidrio.Fin.OMITIR);
        g.iniciar(7,40,30);
        verificar(g.mover(7,43,44)==GestoVidrio.Fase.VERTICAL);
        verificar(g.mover(7,95,43)==GestoVidrio.Fase.VERTICAL);
        verificar(g.soltar(7,true)==GestoVidrio.Fin.OMITIR);
        g.iniciar(7,40,30);
        verificar(g.mover(7,54,32)==GestoVidrio.Fase.ARRASTRE);
        verificar(g.mover(7,94,32)==GestoVidrio.Fase.ARRASTRE);
        verificar(g.soltar(7,true)==GestoVidrio.Fin.SOLTAR);
        verificar(g.soltar(7,true)==GestoVidrio.Fin.OMITIR);
        g.iniciar(7,40,30);g.mover(7,70,31);
        verificar(g.soltar(7,false)==GestoVidrio.Fin.OMITIR);
        g.iniciar(7,40,30);g.mover(7,70,31);g.cancelar();
        verificar(g.soltar(7,true)==GestoVidrio.Fin.OMITIR);
        g.iniciar(7,40,30);
        verificar(g.mover(8,70,31)==GestoVidrio.Fase.ANULADO);
        verificar(g.soltar(8,true)==GestoVidrio.Fin.OMITIR);
        verificar(GestoVidrio.cercana(60,new float[]{20,60,100},0)==1);
        verificar(GestoVidrio.cercana(24,new float[]{100,60,20},0)==2);
        verificar(GestoVidrio.cercana(40,new float[]{20,60,100},1)==1);
        verificar(GestoVidrio.limitar(-12,new float[]{100,60,20})==20);
        verificar(GestoVidrio.cercana(20,new float[]{},0)==-1);

        // Anchuras ficticias en px del ancho disponible por pestaña, sin bajar la fuente pedida.
        verificar("Reportes".equals(RotuloVidrio.ajustar("Reportes",55,t->t.length()*6.5)));
        verificar("Info".equals(RotuloVidrio.ajustar("Reportes",55,t->t.length()*10.5)));
        verificar("Planes".equals(RotuloVidrio.ajustar("Presupuestos",55,t->t.length()*6.5)));
        verificar("Plan".equals(RotuloVidrio.ajustar("Presupuestos",55,t->t.length()*10.5)));
        verificar(RotuloVidrio.ajustar("Reportes",20,t->t.length()*10.5).isEmpty());

        medir(0xffecf6ff,0xffc8e6ff,0xffd6e9ff,0xff102748,0xff324f78,0xff1646a6,false);
        medir(0xff142f52,0xff1f4d80,0xff061326,0xffedf6ff,0xffafc7e5,0xff7dd3fc,true);
        medir(0xfffdfdf8,0xffe4efda,0xfff5f6ed,0xff17291f,0xff4c6255,0xff176146,false);
        medir(0xff202e25,0xff283d2e,0xff151f19,0xfff0f6e9,0xffb6c5b7,0xffb8e6ae,true);
        medir(0xfffff5f7,0xfffbd8e5,0xffffe8ee,0xff391729,0xff73465a,0xff8b1d48,false);
        medir(0xff442036,0xff63324d,0xff250e1a,0xffffedf2,0xffe5b9c5,0xffffbfcf,true);
        System.out.println("Slop, toque, horizontal/vertical, un commit, cancelación, fuera, multitouch, RTL y contraste 4.5:1 en 6 paletas: OK.");
    }
    static void medir(int sup,int men,int papel,int tinta,int gris,int acento,boolean noche){
        PaletaVidrio p=new PaletaVidrio(sup,men,papel,tinta,gris,acento,noche);
        int[] backgrounds={PaletaVidrio.componer(p.barSuperior,papel),PaletaVidrio.componer(p.barInferior,papel),
            PaletaVidrio.componer(p.gotaSuperior,papel),PaletaVidrio.componer(p.gotaCentro,papel),
            PaletaVidrio.componer(p.gotaInferior,papel)};
        verificar(PaletaVidrio.peor(p.tintaActiva,backgrounds)>=4.5 && PaletaVidrio.peor(p.tintaInactiva,backgrounds)>=4.5);
    }
}
