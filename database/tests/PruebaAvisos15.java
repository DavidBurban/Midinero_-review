package co.registro.movimientos;

public final class PruebaAvisos15 {
    public static void main(String[] args) {
        descartar("Bancolombia: OTP. Pagaste $20.000");
        descartar("Nequi: código de autenticación. Pagaste $20.000");
        descartar("Nequi: consulta de saldo. Pagaste $20.000");
        descartar("BBVA: oferta exclusiva. Pagaste $20.000");
        Movimiento pago = Movimiento.leer("Bancolombia: pagaste $20.000 en ÉXITO.", "");
        if (pago == null || pago.ingreso) throw new AssertionError();
        if (!Movimiento.coincideAlias(Movimiento.normalizarAlias("En ÉXITO, hoy"), "exito")) throw new AssertionError();
        if (!Movimiento.coincideAlias(Movimiento.normalizarAlias("RAPPI*CO"), "rappi")) throw new AssertionError();
        if (Movimiento.coincideAlias(Movimiento.normalizarAlias("compra exitosa"), "exito")) throw new AssertionError();
        if (!"Mercamío".equals(Movimiento.comercio("Pagaste $5.000 en PAGOS*MERCAMIO CALI"))) throw new AssertionError();
        if (!"D1".equals(Movimiento.comercio("TIENDAS D1 SAS"))) throw new AssertionError();
        if (!"Éxito".equals(Movimiento.comercio("ALMACENES EXITO SA"))) throw new AssertionError();
        if (!Movimiento.comercio("Enviaste el pago con éxito").isEmpty()) throw new AssertionError();
        if (!Movimiento.comercio("RappiPay: compraste $2.000").isEmpty()) throw new AssertionError();
        if (!"DiDi".equals(Movimiento.comercio("PAGOS*DIDI FOOD"))) throw new AssertionError();
        if (!"PSE".equals(Movimiento.canalDePago("Aprobado por PSE"))) throw new AssertionError();
        System.out.println("15 casos de avisos, comercios y alias correctos");
    }

    private static void descartar(String texto) {
        if (Movimiento.leer(texto, "") != null) throw new AssertionError(texto);
    }
}
