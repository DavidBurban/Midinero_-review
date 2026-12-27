package co.registro.movimientos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Simulación local de una deuda existente. No emite órdenes ni modifica saldos. */
final class SalidaDeuda {
    static final int MAX_MESES=600;
    private static final BigDecimal MAX_TASA_MENSUAL=BigDecimal.valueOf(30);
    private SalidaDeuda() {}

    enum Estado { PAGADA, NO_AMORTIZA, LIMITE }
    static final class Resultado {
        final Estado estado;
        final int meses;
        final long interesCent, ultimoPagoCent, saldoCent;
        final LocalDate fechaFinal;
        Resultado(Estado estado,int meses,long interesCent,long ultimoPagoCent,long saldoCent,LocalDate fechaFinal) {
            this.estado=estado;
            this.meses=meses;
            this.interesCent=interesCent;
            this.ultimoPagoCent=ultimoPagoCent;
            this.saldoCent=saldoCent;
            this.fechaFinal=fechaFinal;
        }
    }

    static BigDecimal tasaMensual(String entrada,boolean anual) {
        String t=entrada.trim();
        if (!t.matches("[0-9]{1,4}([.,][0-9]{1,6})?"))
            throw new IllegalArgumentException("Escribe una tasa no negativa, sin %, con máximo seis decimales.");
        BigDecimal dato=new BigDecimal(t.replace(',','.'));
        BigDecimal tasa=anual
            ? BigDecimal.valueOf(100.0*StrictMath.expm1(StrictMath.log1p(dato.movePointLeft(2).doubleValue())/12.0))
            : dato;
        if (tasa.compareTo(MAX_TASA_MENSUAL)>0)
            throw new IllegalArgumentException("La tasa mensual equivalente supera el 30%, límite de esta simulación.");
        return tasa;
    }

    static Resultado calcular(long saldo,long ordinaria,BigDecimal tasaMensualPct,LocalDate primera,
            long mensualExtra,long unicoExtra,int numeroExtra) {
        CreditoCalculos.rango(saldo);
        CreditoCalculos.rango(ordinaria);
        CreditoCalculos.rango(mensualExtra);
        CreditoCalculos.rango(unicoExtra);
        if (saldo<=0||ordinaria<=0||tasaMensualPct.signum()<0||tasaMensualPct.compareTo(MAX_TASA_MENSUAL)>0
                ||primera==null||primera.getYear()<1900||primera.getYear()>2199
                ||(unicoExtra>0&&(numeroExtra<1||numeroExtra>MAX_MESES)))
            throw new IllegalArgumentException("Revisa el saldo, la cuota, la fecha o el número de cuota del extra.");
        long interesTotal=0;
        BigDecimal proporcion=tasaMensualPct.movePointLeft(2);
        for (int mes=1;mes<=MAX_MESES;mes++) {
            long interes=BigDecimal.valueOf(saldo).multiply(proporcion).setScale(0,RoundingMode.HALF_UP).longValueExact();
            long pago=Math.addExact(ordinaria,mensualExtra);
            if(unicoExtra>0&&mes==numeroExtra) pago=Math.addExact(pago,unicoExtra);
            boolean extraPendiente=unicoExtra>0&&numeroExtra>mes;
            // No capitalizamos faltantes ni suponemos recargos por mora.
            // El extra pactado va a capital: no permite disimular un faltante en el interés ordinario.
            if (ordinaria<interes || (pago==interes&&!extraPendiente))
                return new Resultado(Estado.NO_AMORTIZA,mes-1,interesTotal,0,saldo,null);
            interesTotal=Math.addExact(interesTotal,interes);
            long abono=Math.min(saldo,pago-interes);
            saldo-=abono;
            if (saldo==0)
                return new Resultado(Estado.PAGADA,mes,interesTotal,Math.addExact(interes,abono),0,primera.plusMonths(mes-1L));
        }
        return new Resultado(Estado.LIMITE,MAX_MESES,interesTotal,0,saldo,null);
    }
}
