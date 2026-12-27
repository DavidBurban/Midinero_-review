package co.registro.movimientos;

import java.time.LocalDate;

final class CicloPagoTarjeta {
    final String id,fichaId,nombre,moneda,estado,manualId;
    final LocalDate corte,limite;
    final Long pagoCent;
    CicloPagoTarjeta(String id,String fichaId,String nombre,String moneda,LocalDate corte,LocalDate limite,
            Long pagoCent,String estado,String manualId) {
        this.id=id;this.fichaId=fichaId;this.nombre=nombre;this.moneda=moneda;this.corte=corte;this.limite=limite;
        this.pagoCent=pagoCent;this.estado=estado;this.manualId=manualId;
        if(corte!=null&&limite!=null&&limite.isBefore(corte))
            throw new IllegalArgumentException("La fecha límite no puede ser anterior al corte.");
        if(pagoCent!=null) CreditoCalculos.rango(pagoCent);
    }
    boolean tieneDatos() { return corte!=null&&limite!=null&&pagoCent!=null&&pagoCent>0; }
    boolean editable() { return "borrador".equals(estado)||"pendiente".equals(estado); }
    static boolean coincideManual(Compromiso c,CicloPagoTarjeta p) {
        return "COP".equals(p.moneda)&&p.tieneDatos()&&!c.esTarjeta()&&c.cuotas==1&&c.limite==null
            &&c.cuotaCent==p.pagoCent&&c.primera.equals(p.limite);
    }
    Compromiso comoCompromiso() {
        if(!tieneDatos()||(!"pendiente".equals(estado)&&!"pagado".equals(estado))) return null;
        return new Compromiso("ciclo-tarjeta/"+id,nombre+" · Tarjeta",pagoCent,limite,1,
            "pagado".equals(estado)?1:0).asociarTarjeta(moneda,corte);
    }
}
