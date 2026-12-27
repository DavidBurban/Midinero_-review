package co.registro.movimientos;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.ArrayList;

public final class PruebaCreditoCalculos {
    private static void igual(Object a,Object b){if(!a.equals(b))throw new AssertionError(a+" != "+b);}
    public static void main(String[] args){
        LocalDate f=LocalDate.parse("2028-01-31");
        var filas=CreditoCalculos.amortizar(10000,BigDecimal.ZERO,3,f);
        igual(filas.size(),3); igual(filas.get(0).capital,3334L); igual(filas.get(2).capital,3332L);
        igual(filas.get(1).vence,LocalDate.parse("2028-02-29"));
        igual(filas.get(2).vence,LocalDate.parse("2028-03-31"));
        var conInteres=CreditoCalculos.amortizar(120000,new BigDecimal("1.50"),12,f);
        igual(conInteres.size(),12); igual(conInteres.get(0).interes,1800L);
        igual(conInteres.stream().mapToLong(x->x.capital).sum(),120000L);
        igual(conInteres.get(11).pendiente,0L);
        igual(conInteres.stream().mapToLong(x->x.pago).sum(),
            120000L+conInteres.stream().mapToLong(x->x.interes).sum());
        igual(CreditoCalculos.monto("100,01"),10001L);
        igual(CreditoCalculos.proporcion(9999,8000),"124.99");
        try {CreditoCalculos.monto("10.000"); throw new AssertionError("ambiguous input");}
        catch(IllegalArgumentException esperado){}
    }
}
