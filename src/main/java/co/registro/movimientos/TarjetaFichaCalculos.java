package co.registro.movimientos;

import java.math.BigDecimal;

final class TarjetaFichaCalculos {
    private TarjetaFichaCalculos() {}

    static Long montoOpcional(String s) {
        return s.trim().isEmpty()?null:CreditoCalculos.monto(s);
    }

    static Long tasaOpcional(String s) {
        String t=s.trim();
        if (t.isEmpty()) return null;
        if (!t.matches("[0-9]{1,4}([.,][0-9]{1,6})?"))
            throw new IllegalArgumentException("Escribe una tasa sin %, con hasta seis decimales, o deja el campo vacío.");
        return new BigDecimal(t.replace(',','.')).movePointRight(6).longValueExact();
    }

    static final class Cupo {
        final long disponible, excedido;
        Cupo(long d,long e) {disponible=d; excedido=e;}
    }

    /** No estima deuda desde cupo disponible ni mezcla las dos observaciones posibles. */
    static Cupo cupo(Long aprobado,Long observado) {
        if (aprobado==null||observado==null) return null;
        long diferencia=CreditoCalculos.rango(aprobado)-CreditoCalculos.rango(observado);
        return new Cupo(Math.max(0,diferencia),Math.max(0,-diferencia));
    }

    static final class Retiro {
        final long subtotal;
        final Long total, fondosRestantes;
        Retiro(long subtotal,Long total,Long fondosRestantes) {
            this.subtotal=subtotal; this.total=total; this.fondosRestantes=fondosRestantes;
        }
    }

    /** Operación ficticia única. No recibe un extracto ni suma lo que allí ya esté registrado. */
    static Retiro retiro(boolean credito,long principal,Long comision,Long interes,Long fondos) {
        if (CreditoCalculos.rango(principal)==0)
            throw new IllegalArgumentException("El valor que quieres simular debe ser mayor que cero.");
        if ((!credito&&interes!=null)||(credito&&fondos!=null))
            throw new IllegalArgumentException("Distingue los fondos de débito del interés de un avance.");
        long subtotal=principal;
        if (comision!=null) subtotal=Math.addExact(subtotal,CreditoCalculos.rango(comision));
        if (credito&&interes!=null) subtotal=Math.addExact(subtotal,CreditoCalculos.rango(interes));
        Long total=comision==null||(credito&&interes==null)?null:subtotal;
        Long restantes=total==null||fondos==null?null:CreditoCalculos.rango(fondos)-total;
        return new Retiro(subtotal,total,restantes);
    }
}
