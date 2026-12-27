package co.registro.movimientos;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public final class HerramientasSoporteTest {
    static void igual(Object a,Object b) {
        if (a==null?b!=null:!a.equals(b)) throw new AssertionError(a+" != "+b);
    }
    public static void main(String[] args) {
        long hora=3600000L, dia=24*hora;
        long t=Instant.parse("2027-01-01T04:58:00Z").toEpochMilli();
        IdentidadFecha previo=new IdentidadFecha(t,hora,1,false);
        igual(LocalDate.of(2026,12,31),IdentidadFecha.dia(t));
        igual(false,IdentidadFecha.requiereConfirmacion(previo,new IdentidadFecha(t+hora,2*hora,1,false)));
        igual(true,IdentidadFecha.requiereConfirmacion(previo,new IdentidadFecha(t+3*60000,hora+60000,1,false)));
        igual(true,IdentidadFecha.requiereConfirmacion(previo,new IdentidadFecha(t+dia,2*hora,1,false)));
        igual(true,IdentidadFecha.requiereConfirmacion(previo,new IdentidadFecha(t-hora,2*hora,1,false)));
        igual(false,IdentidadFecha.requiereConfirmacion(previo,new IdentidadFecha(t+hora,100,2,false)));
        igual(true,IdentidadFecha.requiereConfirmacion(previo,new IdentidadFecha(t+8*dia,100,2,false)));
        igual(true,IdentidadFecha.requiereConfirmacion(IdentidadFecha.leer(previo.guardar(true)),
            new IdentidadFecha(t+hora,2*hora,1,false)));
        igual("menos de 100 MiB",SoporteSeguroDatos.espacio(98324L));
        igual(false,SoporteSeguroDatos.diagnostico("/mnt/usuario",123,29,838721,22,true,false,false,false).contains("/mnt"));
        igual(false,SoporteSeguroDatos.diagnostico("1.7.34.6",56,29,838721,22,true,false,false,false).contains("838721"));
        for(int i=0;i<3;i++) igual(SoporteSeguroDatos.muestra(i),SoporteSeguroDatos.muestra(i));

        LocalDate hoy=LocalDate.of(2026,12,19);
        Map<String,String> reglas=new LinkedHashMap<>(); reglas.put("Té Fictiño","Té Ficticio");
        igual("Gasté quince mil pesos en Té Ficticio",CorreccionLiteral.proponer(
            "Gasté quince mil pesos en Té Fictiño",reglas,hoy));
        igual(null,CorreccionLiteral.proponer("Gasté 15000 Té Fictiño",reglas,hoy));
        igual(null,CorreccionLiteral.proponer("Gasté 15000 en Té Fictiño Especial",reglas,hoy));
        igual(null,CorreccionLiteral.proponer("Pasé 15 mil de Nequi para Té Fictiño",reglas,hoy));
        igual(true,CorreccionLiteral.conflicto("Té Fictiño Especial",reglas));
        igual(false,CorreccionLiteral.conflicto("Panadería Ficticia",reglas));
        for(String invalido:new String[]{"Té 12","quince","mañana","cop","gasta","té mil","té\\n#","-Pan"}) {
            try { CorreccionLiteral.nombre(invalido); throw new AssertionError(invalido); }
            catch (IllegalArgumentException esperado) {}
        }
    }
}
