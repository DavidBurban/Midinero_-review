package co.registro.movimientos;
public final class PruebaComprobanteVenta {
    private static void falla(Runnable accion) {
        try { accion.run(); throw new AssertionError("Dato inválido aceptado"); }
        catch (IllegalArgumentException esperado) {}
    }
    public static void main(String[] args) {
        if (ComprobanteVenta.total(3,150000)!=450000) throw new AssertionError();
        if (ComprobanteVenta.total(1,ComprobanteVenta.LIMITE_CENT)!=ComprobanteVenta.LIMITE_CENT) throw new AssertionError();
        if (!"Cliente de prueba".equals(ComprobanteVenta.texto(" Cliente de prueba ",80,"cliente"))) throw new AssertionError();
        falla(()->ComprobanteVenta.total(0,100));
        falla(()->ComprobanteVenta.total(-1,100));
        falla(()->ComprobanteVenta.total(1,0));
        falla(()->ComprobanteVenta.total(1000001,1));
        falla(()->ComprobanteVenta.total(2,ComprobanteVenta.LIMITE_CENT));
        falla(()->ComprobanteVenta.texto("",80,"cliente"));
        falla(()->ComprobanteVenta.texto("A\nB",80,"cliente"));
        falla(()->ComprobanteVenta.texto("ABCDE",4,"cliente"));
        falla(()->ComprobanteVenta.modo("otro"));
        for (String modo:new String[]{"nuevo","existente","pendiente"}) ComprobanteVenta.modo(modo);
        if(ComprobanteVenta.pago(400,1000,"nuevo")!=400) throw new AssertionError();
        if(ComprobanteVenta.pago(0,1000,"pendiente")!=0) throw new AssertionError();
        falla(()->ComprobanteVenta.pago(0,1000,"nuevo"));
        falla(()->ComprobanteVenta.pago(1001,1000,"existente"));
        falla(()->ComprobanteVenta.pago(500,1000,"pendiente"));
        String h=ComprobanteVenta.huella("venta","x","100",null);
        if(!h.equals(ComprobanteVenta.huella("venta","x","100",null)) || h.length()!=64) throw new AssertionError();
        if(h.equals(ComprobanteVenta.huella("venta","x","101",null))) throw new AssertionError();
        if(ComprobanteVenta.huella("ab","c").equals(ComprobanteVenta.huella("a","bc"))) throw new AssertionError();
        if(ComprobanteVenta.huella("").equals(ComprobanteVenta.huella((String)null))) throw new AssertionError();
        System.out.println("Validación del comprobante, abono parcial y huella exacta verificada");
    }
}
