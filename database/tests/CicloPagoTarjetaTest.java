package co.registro.movimientos;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class CicloPagoTarjetaTest {
    private static final LocalDate CORTE=LocalDate.of(2027,1,31),LIMITE=LocalDate.of(2027,2,17);
    static void igual(Object a,Object b) {
        if(a==null?b!=null:!a.equals(b))throw new AssertionError(a+" != "+b);
    }
    static CicloPagoTarjeta c(String id,String moneda,Long monto,String estado) {
        return new CicloPagoTarjeta(id,id,"Ficticia",moneda,CORTE,LIMITE,monto,estado,null);
    }
    static ProyeccionCaja.Plan proyectar(String moneda,List<Compromiso> compromisos) {
        return ProyeccionCaja.calcular(CORTE,LIMITE.plusDays(2),100000,
            compromisos.stream().filter(p->moneda.equals(p.moneda)).collect(Collectors.toList()),
            List.of(),Set.of(),Map.of(),List.of());
    }
    public static void main(String[] args) {
        CicloPagoTarjeta borrador=c("uno","COP",10000L,"borrador");
        igual(true,borrador.tieneDatos());igual(null,borrador.comoCompromiso());
        igual(false,c("uno","COP",null,"borrador").tieneDatos());
        igual(false,c("uno","COP",0L,"borrador").tieneDatos());
        igual(false,new CicloPagoTarjeta("uno","uno","Ficticia","COP",CORTE,null,10000L,"borrador",null).tieneDatos());
        try {new CicloPagoTarjeta("uno","uno","Ficticia","COP",CORTE,CORTE.minusDays(1),10000L,"borrador",null);
            throw new AssertionError("Fecha invertida aceptada");}
        catch(IllegalArgumentException esperado){}
        Compromiso futuro=c("uno","COP",10000L,"pendiente").comoCompromiso();
        igual("ciclo-tarjeta/uno",futuro.id);igual(LIMITE,futuro.siguiente());igual(CORTE,futuro.corteTarjeta);
        igual(1,futuro.cuotas);igual("COP",futuro.moneda);
        ProyeccionCaja.Plan plan=proyectar("COP",List.of(futuro));
        igual(1,plan.dias.size());igual(1,plan.dias.get(0).detalles.size());igual(-10000L,plan.dias.get(0).previsto);
        igual(90000L,plan.finalEstimado);
        igual(0,proyectar("USD",List.of(futuro)).dias.size());
        Compromiso pagado=c("uno","COP",10000L,"pagado").comoCompromiso();
        igual(true,pagado.terminado());igual(0,proyectar("COP",List.of(pagado)).dias.size());
        Compromiso manual=new Compromiso("manual","Dato local",10000L,LIMITE,1,1);
        igual(true,CicloPagoTarjeta.coincideManual(manual,borrador));
        igual(false,CicloPagoTarjeta.coincideManual(manual,c("dos","USD",10000L,"borrador")));
        igual(false,CicloPagoTarjeta.coincideManual(new Compromiso("otro","Dato local",10000L,LIMITE,2,0),borrador));
        Compromiso enlazado=manual.asociarTarjeta("COP",CORTE);
        igual(true,enlazado.terminado());igual(false,CicloPagoTarjeta.coincideManual(enlazado,borrador));
        igual(0,proyectar("COP",List.of(enlazado)).dias.size());
        igual("USD",c("dos","USD",20000L,"pendiente").comoCompromiso().cambiarPagadas(1).moneda);
    }
}
