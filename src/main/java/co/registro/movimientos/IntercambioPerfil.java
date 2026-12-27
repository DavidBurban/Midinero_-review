package co.registro.movimientos;

import java.util.*;
import static co.registro.movimientos.IntercambioFormato.s;

/** Perfil exclusivamente explícito de cada cuenta; la etiqueta del registro solo excluye por seguridad. */
final class IntercambioPerfil {
    static boolean usoValido(String uso){return List.of("personal","negocio","sin_clasificar").contains(uso);}
    static final class Resultado {
        final List<IntercambioSeleccion.Cuenta> catalogo; final Set<String> ids;
        Resultado(List<IntercambioSeleccion.Cuenta> c,Set<String> i){catalogo=c;ids=i;}
    }
    static Resultado seleccionar(List<IntercambioSeleccion.Cuenta> cs,List<IntercambioSeleccion.Fila> fs,String perfil){
        if(!"personal".equals(perfil)&&!"negocio".equals(perfil))throw new IllegalArgumentException("Elige Personal o Negocio.");
        Map<String,String> usos=new HashMap<>();
        LinkedHashSet<String> elegidas=new LinkedHashSet<>();
        for(IntercambioSeleccion.Cuenta c:cs)if(c.elegible()){
            String uso=s(c.dato,"uso");usos.put(c.id,uso);
            if(perfil.equals(uso))elegidas.add(c.id);
        }
        Map<String,IntercambioSeleccion.Fila> porId=new HashMap<>();
        for(IntercambioSeleccion.Fila f:fs)porId.put(f.id(),f);
        Set<String> mezcla=new HashSet<>();
        String contexto="negocio".equals(perfil)?"trabajo":"personal";
        for(IntercambioSeleccion.Fila f:fs){
            String etiqueta=s(f.dato,"contexto");
            if(etiqueta==null||etiqueta.isEmpty()||contexto.equals(etiqueta))continue;
            String a=s(f.dato,"origenId"),b=s(f.dato,"destinoId");
            // Las comisiones de transferencia cruzada se excluyen por vínculo, no prueban por sí mismas mezcla.
            if(f.transferenciaId!=null){
                IntercambioSeleccion.Fila t=porId.get(f.transferenciaId);
                if(t!=null&&"transferencia".equals(t.tipo())&&
                    (!perfil.equals(usos.get(s(t.dato,"origenId")))||!perfil.equals(usos.get(s(t.dato,"destinoId")))))continue;
            }
            if("transferencia".equals(f.tipo())&&
                (!perfil.equals(usos.get(a))||!perfil.equals(usos.get(b))))continue;
            if(elegidas.contains(a))mezcla.add(a);
            if(elegidas.contains(b))mezcla.add(b);
        }
        elegidas.removeAll(mezcla);
        List<IntercambioSeleccion.Cuenta> catalogo=new ArrayList<>();
        for(IntercambioSeleccion.Cuenta c:cs){
            if(!c.elegible()||elegidas.contains(c.id)){catalogo.add(c);continue;}
            String uso=usos.get(c.id),motivo=mezcla.contains(c.id)?"Cuenta mixta o etiqueta ambigua: revisa manualmente":
               "sin_clasificar".equals(uso)?"Cuenta sin clasificar":"Cuenta del otro perfil";
            catalogo.add(IntercambioSeleccion.Cuenta.incompatible(c.id,c.nombre,c.moneda,motivo));
        }
        if(elegidas.isEmpty())throw new IllegalArgumentException("No hay cuentas de ese perfil sin ambigüedad. Clasifica cada cuenta compatible y revisa las que mezclan movimientos. No se exportará nada.");
        return new Resultado(catalogo,elegidas);
    }
    private IntercambioPerfil(){}
}
