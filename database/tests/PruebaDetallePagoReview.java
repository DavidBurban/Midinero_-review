package co.registro.movimientos;

import java.math.BigDecimal;

public final class PruebaDetallePagoReview {
    private static void check(boolean ok,String razon) { if(!ok) throw new AssertionError(razon); }
    private static void esperaError(Runnable accion) {
        try { accion.run(); throw new AssertionError("Faltó rechazar el dato"); }
        catch (IllegalArgumentException ok) { }
    }

    public static void main(String[] args) {
        BigDecimal aplicada = DetallePagoReview.tasa("4200,00"), ref = DetallePagoReview.tasa("4000");
        DetallePagoReview.Cambio gasto = DetallePagoReview.cambio(10_000, aplicada, ref, 300_000L, false);
        check(gasto.equivalenteCop==42_000_000L && gasto.referenciaCop==40_000_000L,"equivalentes en centavos COP");
        check(gasto.diferenciaCop==2_000_000L && gasto.costoTotalCop==2_300_000L,"spread de gasto más cargo");
        DetallePagoReview.Cambio ingreso = DetallePagoReview.cambio(10_000, aplicada, ref, 300_000L, true);
        check(ingreso.diferenciaCop==-2_000_000L && ingreso.costoTotalCop==-1_700_000L,"signo favorable en ingreso");
        DetallePagoReview.Cambio redondeo = DetallePagoReview.cambio(1, new BigDecimal("2.5"), null, 0L, false);
        check(redondeo.equivalenteCop==3 && redondeo.referenciaCop==null && redondeo.costoTotalCop==null,"mitad hacia arriba, no inventa referencia");
        check(DetallePagoReview.cambio(3,aplicada,ref,null,false).costoTotalCop==null,"no inventa comisión");
        esperaError(() -> DetallePagoReview.tasa("0,0"));
        esperaError(() -> DetallePagoReview.tasa("4.200,05"));
        esperaError(() -> DetallePagoReview.tasa("0.0000001"));
        esperaError(() -> DetallePagoReview.cambio(Long.MAX_VALUE,aplicada,ref,null,false));
        check(DetallePagoReview.esperado(false,345_000,12_000)==333_000,"nómina manual");
        check(DetallePagoReview.esperado(true,345_000,0)==345_000,"prestación manual");
        esperaError(() -> DetallePagoReview.esperado(true,100,1));
        esperaError(() -> DetallePagoReview.esperado(false,100,101));
        System.out.println("DetallePagoReview: 13 comprobaciones correctas.");
    }
}
