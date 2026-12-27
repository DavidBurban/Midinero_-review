package co.registro.movimientos;

import java.text.Normalizer;
import java.util.*;

/** Validación exacta de un pedido local, sin dependencias Android ni efectos de dinero. */
final class PedidoAgrupado {
    static final int MAX_LINEAS=20;
    private PedidoAgrupado(){}
    static final class Linea {
        final Long loteId;
        final String concepto,clave;
        final long cantidad,precioCent,totalCent;
        Linea(Long loteId,String concepto,long cantidad,long precioCent){
            if(loteId!=null&&loteId<=0)throw new IllegalArgumentException("Selecciona un lote válido.");
            this.loteId=loteId;
            this.concepto=ComprobanteVenta.texto(concepto,90,"el producto o servicio");
            this.cantidad=cantidad;this.precioCent=precioCent;
            totalCent=ComprobanteVenta.total(cantidad,precioCent);
            clave=loteId==null?"servicio:"+ComprobanteVenta.huella(Normalizer.normalize(this.concepto,Normalizer.Form.NFC).toLowerCase(Locale.ROOT)):"lote:"+loteId;
        }
        boolean servicio(){return loteId==null;}
    }
    static long total(List<Linea> lineas,boolean confirmar){
        if(lineas==null||lineas.isEmpty()||lineas.size()>MAX_LINEAS||confirmar&&lineas.size()<2)
            throw new IllegalArgumentException("Un pedido agrupado requiere entre 2 y 20 líneas.");
        long total=0;Set<String> claves=new HashSet<>();
        for(Linea l:lineas){
            if(l==null||!claves.add(l.clave))throw new IllegalArgumentException("Esa línea ya existe. Combina las cantidades del mismo lote o servicio.");
            if(total>ComprobanteVenta.LIMITE_CENT-l.totalCent)throw new IllegalArgumentException("El total del pedido supera el importe permitido.");
            total+=l.totalCent;
        }
        return total;
    }
    static boolean soloServicios(List<Linea> lineas){return lineas.stream().allMatch(Linea::servicio);}
    static String huella(String cliente,List<Linea> lineas,long importe,String modo,String cuenta,String existente){
        ArrayList<String> campos=new ArrayList<>(Arrays.asList("pedido",cliente,Long.toString(importe),modo,cuenta,existente,Integer.toString(lineas.size())));
        for(Linea l:lineas)Collections.addAll(campos,l.clave,l.concepto,Long.toString(l.cantidad),Long.toString(l.precioCent));
        return ComprobanteVenta.huella(campos.toArray(new String[0]));
    }
}
