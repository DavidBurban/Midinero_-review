package co.registro.movimientos;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;

final class CreditoCalculos {
    static final long MAX = 99999999999999L;
    private static final MathContext PRECISION = MathContext.DECIMAL128;
    private CreditoCalculos() {}

    static long monto(String valor) {
        String s=valor.trim();
        if (s.isEmpty() || !s.matches("[0-9]{1,12}([.,][0-9]{1,2})?"))
            throw new IllegalArgumentException("Escribe el monto sin separadores de miles y hasta dos decimales.");
        return rango(new BigDecimal(s.replace(',','.')).movePointRight(2).longValueExact());
    }
    static long rango(long valor) {
        if (valor<0 || valor>MAX) throw new IllegalArgumentException("Monto fuera del rango admitido.");
        return valor;
    }
    static String proporcion(long usado, long limite) {
        if (limite<=0) throw new IllegalArgumentException("El cupo debe ser mayor que cero.");
        return BigDecimal.valueOf(usado).movePointRight(2)
            .divide(BigDecimal.valueOf(limite),2,RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
    static final class Fila {
        final int cuota;
        final LocalDate vence;
        final long capital, interes, pago, pendiente;
        Fila(int cuota, LocalDate vence, long capital, long interes, long pendiente) {
            this.cuota=cuota; this.vence=vence; this.capital=capital; this.interes=interes;
            this.pago=Math.addExact(capital,interes); this.pendiente=pendiente;
        }
    }
    static ArrayList<Fila> amortizar(long capital, BigDecimal tasaMensualPct, int meses, LocalDate primeraFecha) {
        rango(capital);
        if (capital<=0 || meses<1 || meses>360 || tasaMensualPct.signum()<0
                || tasaMensualPct.compareTo(new BigDecimal("30"))>0)
            throw new IllegalArgumentException("Usa un capital positivo, 1–360 cuotas y tasa mensual entre 0 y 30%.");
        BigDecimal r=tasaMensualPct.movePointLeft(2);
        BigDecimal dinero=BigDecimal.valueOf(capital);
        long fija;
        if (r.signum()==0) fija=dinero.divide(BigDecimal.valueOf(meses),0,RoundingMode.CEILING).longValueExact();
        else {
            BigDecimal factor=BigDecimal.ONE.add(r,PRECISION).pow(meses,PRECISION);
            fija=dinero.multiply(r,PRECISION).multiply(factor,PRECISION)
                .divide(factor.subtract(BigDecimal.ONE,PRECISION),0,RoundingMode.CEILING).longValueExact();
        }
        ArrayList<Fila> resultado=new ArrayList<>();
        long restante=capital;
        for (int i=0; i<meses && restante>0; i++) {
            long interes=BigDecimal.valueOf(restante).multiply(r,PRECISION)
                .setScale(0,RoundingMode.HALF_UP).longValueExact();
            long abono=(i==meses-1) ? restante : Math.min(restante,Math.max(1,fija-interes));
            restante-=abono;
            resultado.add(new Fila(i+1,primeraFecha.plusMonths(i),abono,interes,restante));
        }
        return resultado;
    }
}
