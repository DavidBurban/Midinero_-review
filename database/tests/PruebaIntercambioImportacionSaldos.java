package co.registro.movimientos;
import java.nio.file.*;
import java.time.LocalDate;
import java.math.BigInteger;
import java.util.*;
import static co.registro.movimientos.IntercambioFormato.*;

public final class PruebaIntercambioImportacionSaldos {
    static void exige(boolean b,String m){if(!b)throw new AssertionError(m);}
    static Map<String,Object> copia(Map<String,Object> m,Object... cambios){
        Map<String,Object> n=new LinkedHashMap<>(m);for(int i=0;i<cambios.length;i+=2)n.put((String)cambios[i],cambios[i+1]);
        return Collections.unmodifiableMap(n);
    }
    static Set<String> ids(List<Map<String,Object>> l){Set<String> r=new LinkedHashSet<>();for(var m:l)r.add(s(m,"id"));return r;}
    static List<IntercambioSeleccion.Fila> filas(List<Map<String,Object>> ms){List<IntercambioSeleccion.Fila> r=new ArrayList<>();for(var m:ms)r.add(new IntercambioSeleccion.Fila(m,"COP",null));return r;}
    static long fin(IntercambioImportacionSaldos.Vista v,String id){return v.cuentas.get(id).despues.longValue();}
    static void rechaza(Runnable r){try{r.run();throw new AssertionError("Debió rechazar");}catch(IllegalArgumentException|IllegalStateException esperado){}}
    public static void main(String[] args)throws Exception{
        Documento doc=leer(Files.readString(Path.of("database/tests/fixtures/intercambio-v1.json")));
        LocalDate corte=LocalDate.parse("2026-12-27");String cash="fixture-efectivo",ahorro="fixture-ahorro";
        var todos=IntercambioImportacionSaldos.calcular(doc,ids(doc.cuentas),ids(doc.movimientos),Map.of(),List.of(),corte);
        exige(fin(todos,cash)==115000&&fin(todos,ahorro)==330000,"cuentas nuevas y saldo inicial una vez");
        todos.comprobarResultado(Map.of(cash,115000L,ahorro,330000L));
        rechaza(()->todos.comprobarResultado(Map.of(cash,114999L,ahorro,330000L)));
        exige(todos.cuentas.get(cash).pendientes==1,"pendiente no altera saldo");
        var repetido=IntercambioImportacionSaldos.calcular(doc,Set.of(),Set.of(),Map.of(cash,115000L,ahorro,330000L),filas(doc.movimientos),corte);
        exige(fin(repetido,cash)==115000&&fin(repetido,ahorro)==330000,"reimportar no duplica el saldo");
        exige(repetido.cuentas.get(cash).apertura.signum()==0&&repetido.cuentas.get(cash).impacto.signum()==0,"no suma saldo inicial o movimientos idénticos");
        List<Map<String,Object>> mas=new ArrayList<>(doc.movimientos);
        mas.add(copia(doc.movimientos.get(0),"id","nuevo-50","importeCent",50000L));
        Documento ampliado=new Documento(doc.cuentas,mas);
        var uno=IntercambioImportacionSaldos.calcular(ampliado,Set.of(),Set.of("nuevo-50"),Map.of(cash,115000L,ahorro,330000L),filas(doc.movimientos),corte);
        exige(fin(uno,ahorro)==380000&&uno.cuentas.get(ahorro).impacto.equals(BigInteger.valueOf(50000)),"solo sumar alta nueva");
        var mixta=IntercambioImportacionSaldos.calcular(doc,Set.of(ahorro),Set.of("fixture-ingreso","fixture-transferencia","fixture-pendiente"),
            Map.of(cash,95000L),filas(List.of(doc.movimientos.get(1))),corte);
        exige(fin(mixta,cash)==115000&&fin(mixta,ahorro)==330000,"una cuenta existente y otra nueva con traslado");
        var futuro=copia(doc.movimientos.get(0),"id","futuro","fecha","2027-01-10","importeCent",25000L);
        List<Map<String,Object>> nf=new ArrayList<>(doc.movimientos);nf.add(futuro);
        var f=IntercambioImportacionSaldos.calcular(new Documento(doc.cuentas,nf),Set.of(),Set.of("futuro"),
            Map.of(cash,115000L,ahorro,330000L),filas(doc.movimientos),corte);
        exige(fin(f,ahorro)==330000&&f.cuentas.get(ahorro).posteriores==1,"futuro no suma al corte");
        rechaza(()->IntercambioImportacionSaldos.calcular(doc,Set.of(),Set.of(),Map.of(cash,115000L),filas(doc.movimientos),corte));
        rechaza(()->IntercambioImportacionSaldos.calcular(doc,Set.of(ahorro),Set.of(),Map.of(cash,115000L),filas(doc.movimientos),corte));
        var alto=copia(doc.movimientos.get(0),"importeCent",Long.MAX_VALUE);
        rechaza(()->IntercambioImportacionSaldos.calcular(doc,Set.of(),Set.of(),Map.of(cash,1L,ahorro,1L),filas(List.of(alto)),corte));
        exige(!uno.equals(IntercambioImportacionSaldos.calcular(ampliado,Set.of(),Set.of("nuevo-50"),Map.of(cash,115000L,ahorro,330001L),filas(doc.movimientos),corte)),"cambio saldo destino invalida");
        String r=IntercambioImportacionSaldos.resumen(ampliado,uno);
        exige(r.contains("Saldo proyectado después")&&r.contains("no se suma otra vez")&&r.contains("una diferencia revierte todo"),"explicación precisa");
        System.out.println("Vista importación: nuevas/idénticas mixtas, saldo inicial una vez, delta exacto, futuro/pendiente, comprobación final y rollback protector: OK.");
    }
}
