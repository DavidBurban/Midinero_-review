package co.registro.movimientos;

/** Colores originales de la interfaz; una sola elección de tinta conserva el contraste al deslizar. */
final class PaletaVidrio {
    final int barSuperior,barInferior, gotaSuperior,gotaCentro,gotaInferior,borde,bordeGota,tintaInactiva,tintaActiva;
    PaletaVidrio(int superficie,int menta,int papel,int tinta,int gris,int acento,boolean oscuro) {
        barSuperior=alpha(mezcla(superficie,0xffffffff,oscuro?.10f:.56f),244);
        barInferior=alpha(mezcla(superficie,menta,.64f),oscuro?237:245);
        gotaSuperior=alpha(mezcla(menta,0xffffffff,oscuro?.13f:.62f),245);
        gotaCentro=alpha(mezcla(menta,acento,oscuro?.08f:.12f),245);
        gotaInferior=alpha(mezcla(menta,superficie,.09f),245);
        borde=mezcla(superficie,acento,oscuro?.44f:.28f);
        bordeGota=mezcla(menta,acento,oscuro?.53f:.34f);
        int[] fondos={componer(barSuperior,papel),componer(barInferior,papel),componer(gotaSuperior,papel),
            componer(gotaCentro,papel),componer(gotaInferior,papel)};
        tintaActiva=seguro(acento,tinta,fondos);
        tintaInactiva=seguro(gris,tinta,fondos);
    }
    static int alpha(int c,int a){return (c&0x00ffffff)|(a<<24);}
    private static int canal(int c,int bit){return (c>>>bit)&255;}
    static int mezcla(int a,int b,float p){
        return 0xff000000 | (Math.round(canal(a,16)*(1-p)+canal(b,16)*p)<<16)
            | (Math.round(canal(a,8)*(1-p)+canal(b,8)*p)<<8) | Math.round(canal(a,0)*(1-p)+canal(b,0)*p);
    }
    static int componer(int frente,int fondo){return mezcla(fondo,frente,canal(frente,24)/255f);}
    private static double lineal(int c){double n=c/255.0;return n<=.04045?n/12.92:Math.pow((n+.055)/1.055,2.4);}
    private static double luz(int c){return .2126*lineal(canal(c,16))+.7152*lineal(canal(c,8))+.0722*lineal(canal(c,0));}
    static double contraste(int a,int b){double x=luz(a),y=luz(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);}
    static double peor(int color,int[] fondos) {
        double minimo=Double.POSITIVE_INFINITY;
        for(int fondo:fondos)minimo=Math.min(minimo,contraste(color,fondo));
        return minimo;
    }
    private static int seguro(int deseado,int base,int[] fondos){
        if(peor(deseado,fondos)>=4.5)return deseado;
        if(peor(base,fondos)>=4.5)return base;
        return peor(0xffffffff,fondos)>peor(0xff000000,fondos)?0xffffffff:0xff000000;
    }
}
