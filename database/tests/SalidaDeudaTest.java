package co.registro.movimientos;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class SalidaDeudaTest {
    private static void igual(Object a,Object b) {
        if(a==null?b!=null:!a.equals(b)) throw new AssertionError(a+" != "+b);
    }
    public static void main(String[] args) {
        LocalDate enero=LocalDate.of(2028,1,31);
        var cero=SalidaDeuda.calcular(10000,3000,BigDecimal.ZERO,enero,0,0,0);
        igual(SalidaDeuda.Estado.PAGADA,cero.estado);
        igual(4,cero.meses);
        igual(0L,cero.interesCent);
        igual(1000L,cero.ultimoPagoCent);
        igual(LocalDate.of(2028,4,30),cero.fechaFinal);
        var mensual=SalidaDeuda.calcular(10000,3000,BigDecimal.ZERO,enero,2000,0,0);
        igual(2,mensual.meses);
        igual(LocalDate.of(2028,2,29),mensual.fechaFinal);
        var unico=SalidaDeuda.calcular(10000,3000,BigDecimal.ZERO,enero,0,4000,2);
        igual(2,unico.meses);
        igual(7000L,unico.ultimoPagoCent);
        var fuera=SalidaDeuda.calcular(10000,3000,BigDecimal.ZERO,enero,0,4000,100);
        igual(4,fuera.meses); igual(1000L,fuera.ultimoPagoCent);

        var razonable=SalidaDeuda.calcular(10000,4000,BigDecimal.ONE,enero,0,0,0);
        igual(3,razonable.meses);
        igual(183L,razonable.interesCent);
        igual(2183L,razonable.ultimoPagoCent);
        igual(LocalDate.of(2028,3,31),razonable.fechaFinal);
        var acelerada=SalidaDeuda.calcular(10000,4000,BigDecimal.ONE,enero,0,3000,1);
        igual(2,acelerada.meses);
        igual(131L,acelerada.interesCent);
        igual(52L,razonable.interesCent-acelerada.interesCent);
        igual(3131L,acelerada.ultimoPagoCent);
        igual(0L,acelerada.saldoCent);

        var noCubre=SalidaDeuda.calcular(10000,99,BigDecimal.ONE,enero,10000,0,0);
        igual(SalidaDeuda.Estado.NO_AMORTIZA,noCubre.estado); igual(null,noCubre.fechaFinal);
        igual(SalidaDeuda.Estado.NO_AMORTIZA,SalidaDeuda.calcular(10000,100,BigDecimal.ONE,enero,0,0,0).estado);
        igual(2,SalidaDeuda.calcular(10000,100,BigDecimal.ONE,enero,0,10000,2).meses);
        var acotada=SalidaDeuda.calcular(10000,1,BigDecimal.ZERO,enero,0,0,0);
        igual(SalidaDeuda.Estado.LIMITE,acotada.estado);
        igual(600,acotada.meses);
        igual(9400L,acotada.saldoCent);
        igual(null,acotada.fechaFinal);
        var extremo=SalidaDeuda.calcular(CreditoCalculos.MAX,CreditoCalculos.MAX,BigDecimal.valueOf(30),
            enero,CreditoCalculos.MAX,CreditoCalculos.MAX,1);
        igual(SalidaDeuda.Estado.PAGADA,extremo.estado);
        igual(1,extremo.meses);

        // 12.682503 % E.A. ~= 1 % mensual.
        BigDecimal mensualEA=SalidaDeuda.tasaMensual("12,682503",true);
        if(mensualEA.subtract(BigDecimal.ONE).abs().compareTo(new BigDecimal("0.000001"))>=0) throw new AssertionError(mensualEA);
        igual(0,SalidaDeuda.tasaMensual("0",true).signum());
        igual(new BigDecimal("1.25"),SalidaDeuda.tasaMensual("1.25",false));
        for(String invalida:new String[]{"","-1","1.000,00","12%","NaN","30.01"}) {
            try{SalidaDeuda.tasaMensual(invalida,false);throw new AssertionError(invalida);}
            catch(IllegalArgumentException esperado){}
        }
    }
}
