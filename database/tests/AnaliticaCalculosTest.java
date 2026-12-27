package co.registro.movimientos;

public final class AnaliticaCalculosTest {
    static void igual(Object a,Object b) {
        if (a==null?b!=null:!a.equals(b)) throw new AssertionError(a+" != "+b);
    }
    public static void main(String[] args) {
        igual("arroz integral",AnaliticaCalculos.articulo("  ARROZ  Integral "));
        igual(1750L,AnaliticaCalculos.cantidad("1,750"));
        for (String invalido:new String[]{"1.000.000","0","-4","0,0001","1e3","1000000,001"}) {
            try { AnaliticaCalculos.cantidad(invalido); throw new AssertionError(invalido); }
            catch(IllegalArgumentException esperado) {}
        }
        igual(650000L,AnaliticaCalculos.precio(1300000,2000));
        igual(667L,AnaliticaCalculos.precio(1000,1500));
        igual(null,AnaliticaCalculos.media(0,0));
        igual(3L,AnaliticaCalculos.media(5,2));
        igual(null,AnaliticaCalculos.cobertura(2000,0,31));
        igual(0L,AnaliticaCalculos.cobertura(-2000,1000,31));
        igual(46L,AnaliticaCalculos.cobertura(1500,1000,31));
        igual(5L,AnaliticaCalculos.cambioNoExplicado(100,200,70,40,-15));
    }
}
