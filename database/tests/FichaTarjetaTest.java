package co.registro.movimientos;

public final class FichaTarjetaTest {
    static void igual(Object a,Object b) {
        if(a==null?b!=null:!a.equals(b)) throw new AssertionError(a+" != "+b);
    }
    public static void main(String[] args) {
        igual(null,TarjetaFichaCalculos.montoOpcional("  "));
        igual(0L,TarjetaFichaCalculos.montoOpcional("0"));
        igual(1001L,TarjetaFichaCalculos.montoOpcional("10,01"));
        igual(null,TarjetaFichaCalculos.tasaOpcional(""));
        igual(0L,TarjetaFichaCalculos.tasaOpcional("0"));
        igual(1234567L,TarjetaFichaCalculos.tasaOpcional("1.234567"));
        for(String mal:new String[]{"-1","1.000,00","1.222","NaN"}) {
            try{TarjetaFichaCalculos.montoOpcional(mal);throw new AssertionError(mal);}
            catch(IllegalArgumentException esperado){}
        }
        igual(null,TarjetaFichaCalculos.cupo(100000000L,null));
        igual(null,TarjetaFichaCalculos.cupo(null,40000000L));
        var cupo=TarjetaFichaCalculos.cupo(100000000L,40000000L);
        igual(60000000L,cupo.disponible);igual(0L,cupo.excedido);
        var exceso=TarjetaFichaCalculos.cupo(1000L,1300L);
        igual(0L,exceso.disponible);igual(300L,exceso.excedido);
        igual(0L,TarjetaFichaCalculos.cupo(0L,0L).disponible);
        var debito=TarjetaFichaCalculos.retiro(false,10000000L,600000L,null,11000000L);
        igual(10600000L,debito.total);igual(400000L,debito.fondosRestantes);
        igual(-600000L,TarjetaFichaCalculos.retiro(false,10000000L,600000L,null,10000000L).fondosRestantes);
        var incierto=TarjetaFichaCalculos.retiro(false,10000000L,null,null,11000000L);
        igual(10000000L,incierto.subtotal);igual(null,incierto.total);igual(null,incierto.fondosRestantes);
        var parcial=TarjetaFichaCalculos.retiro(true,10000000L,600000L,null,null);
        igual(10600000L,parcial.subtotal);igual(null,parcial.total);
        var completo=TarjetaFichaCalculos.retiro(true,10000000L,600000L,200000L,null);
        igual(10800000L,completo.total);igual(null,completo.fondosRestantes);
        igual(10000000L,TarjetaFichaCalculos.retiro(true,10000000L,0L,0L,null).total);
        try{TarjetaFichaCalculos.retiro(false,10000L,0L,1L,15000L);throw new AssertionError();}
        catch(IllegalArgumentException esperado){}
        try{TarjetaFichaCalculos.retiro(true,0L,0L,0L,null);throw new AssertionError();}
        catch(IllegalArgumentException esperado){}
    }
}
