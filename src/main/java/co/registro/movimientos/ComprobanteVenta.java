package co.registro.movimientos;

/** Valida valores sin Android ni acceso a dinero, base de datos o red. */
final class ComprobanteVenta {
    static final long LIMITE_CENT=99_999_999_999_999L;
    private ComprobanteVenta() {}
    static long total(long cantidad,long precioCent) {
        if(cantidad<1 || cantidad>1_000_000 || precioCent<1 || precioCent>LIMITE_CENT
                || cantidad>LIMITE_CENT/precioCent)
            throw new IllegalArgumentException("Revisa la cantidad, precio o total de la venta.");
        return cantidad*precioCent;
    }
    static long pago(long importe,long total,String modo) {
        modo(modo);
        if(total<1 || total>LIMITE_CENT || importe<0 || importe>total
                || ("pendiente".equals(modo)?importe!=0:importe==0))
            throw new IllegalArgumentException("El abono debe ser positivo y no superar el total pendiente.");
        return importe;
    }

    /** Huella de igualdad del payload, no se usa como cifrado o identificación personal. */
    static String huella(String... campos) {
        try {
            java.security.MessageDigest d=java.security.MessageDigest.getInstance("SHA-256");
            for(String campo:campos) {
                byte[] datos=campo==null?null:campo.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                d.update(java.nio.ByteBuffer.allocate(4).putInt(datos==null?-1:datos.length).array());
                if(datos!=null)d.update(datos);
            }
            StringBuilder resultado=new StringBuilder();
            for(byte b:d.digest()) resultado.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
            return resultado.toString();
        } catch(java.security.NoSuchAlgorithmException error) {throw new IllegalStateException(error);}
    }

    static String texto(String dato,int maximo,String campo) {
        String limpio=dato==null?"":dato.trim();
        if(limpio.isEmpty() || limpio.length()>maximo || limpio.codePoints().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Escribe "+campo+" de 1 a "+maximo+" caracteres, en una sola línea.");
        return limpio;
    }
    static String modo(String modo) {
        if(!"nuevo".equals(modo) && !"existente".equals(modo) && !"pendiente".equals(modo))
            throw new IllegalArgumentException("Selecciona cómo registrar el pago.");
        return modo;
    }
}
