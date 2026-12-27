package co.registro.movimientos;
import java.nio.file.*;
import java.util.*;
import java.time.LocalDate;
import java.math.BigInteger;
import static co.registro.movimientos.IntercambioFormato.*;

public final class PruebaIntercambioSaldos {
    static void exige(boolean b,String m){if(!b)throw new AssertionError(m);}
    static Map<String,Object> copia(Map<String,Object> m,Object... cambios){
        Map<String,Object> n=new LinkedHashMap<>(m);
        for(int i=0;i<cambios.length;i+=2)n.put((String)cambios[i],cambios[i+1]);
        return Collections.unmodifiableMap(n);
    }
    public static void main(String[] args)throws Exception{
        Documento d=leer(Files.readString(Path.of("database/tests/fixtures/intercambio-selectivo-android-v1.json")));
        String id="fixture-efectivo";
        LocalDate corte=LocalDate.parse("2026-12-27");
        IntercambioSaldos.Vista v=IntercambioSaldos.calcular(d,Map.of(id,115000L),corte);
        IntercambioSaldos.Cuenta c=v.cuentas.get(id);
        exige(c.archivoCent.equals(BigInteger.valueOf(95000)),"Saldo de archivo a corte");
        exige(c.diferencia().equals(BigInteger.valueOf(-20000)),"Diferencia archivo − origen");
        exige(c.pendientes==1&&c.posteriores==0,"pendiente excluido del saldo");
        exige(IntercambioSaldos.detalle(c).contains("COP 950,00"),"presentación COP exacta");
        exige(IntercambioSaldos.detalle(c).contains("Diferencia archivo − origen"),"diferencia visible");
        exige(IntercambioSaldos.calcular(d,Map.of(),corte).cuentas.get(id).diferencia()==null,"no inventar saldo origen ausente");
        exige(IntercambioSaldos.detalle(IntercambioSaldos.calcular(d,Map.of(),corte).cuentas.get(id)).contains("no disponible"),"explicar origen no calculable");
        List<Map<String,Object>> movs=new ArrayList<>(d.movimientos);
        movs.add(copia(movs.get(0),"id","futuro","tipo","ingreso","origenId",null,"destinoId",id,"fecha","2027-01-05","importeCent",3000L));
        c=IntercambioSaldos.calcular(new Documento(d.cuentas,movs),Map.of(id,115000L),corte).cuentas.get(id);
        exige(c.archivoCent.equals(BigInteger.valueOf(95000))&&c.posteriores==1,"no sumar confirmados futuros al corte");
        c=IntercambioSaldos.calcular(new Documento(d.cuentas,movs),Map.of(id,115000L),corte.plusDays(15)).cuentas.get(id);
        exige(c.archivoCent.equals(BigInteger.valueOf(98000))&&c.posteriores==0,"confirmado acumulado al corte posterior");
        Map<String,Object> nueva=copia(d.cuentas.get(0),"fechaSaldoInicial","2027-01-01");
        c=IntercambioSaldos.calcular(new Documento(List.of(nueva),List.of()),Map.of(id,0L),corte).cuentas.get(id);
        exige(c.archivoCent.signum()==0,"saldo inicial futuro no entra antes de inicio");
        IntercambioSeleccion.limiteApple(5000,50000);
        try{IntercambioSeleccion.limiteApple(5001,1);throw new AssertionError("5001 cuentas aceptadas");}catch(IllegalArgumentException esperado){}
        try{IntercambioSeleccion.limiteApple(1,50001);throw new AssertionError("50001 movimientos aceptados");}catch(IllegalArgumentException esperado){}
        // Exceso teórico con 100000 filas del máximo individual: no debe desbordar Int64 ni exportarse.
        Map<String,Object> alto=copia(movs.get(0),"importeCent",99_999_999_999_999L);
        try{
            IntercambioSaldos.calcular(new Documento(d.cuentas,Collections.nCopies(100000,alto)),Map.of(),corte);
            throw new AssertionError("Desbordamiento agregado aceptado");
        }catch(IllegalArgumentException esperado){exige(esperado.getMessage().contains("rango entero seguro"),"mensaje de desbordamiento");}
        List<IntercambioSeleccion.Cuenta> cs=List.of(IntercambioSeleccion.Cuenta.validar(d.cuentas.get(0)));
        List<IntercambioSeleccion.Fila> fs=new ArrayList<>();
        for(Map<String,Object> m:d.movimientos)fs.add(new IntercambioSeleccion.Fila(m,"COP",null));
        IntercambioSeleccion.Plan p=IntercambioSeleccion.preparar(cs,fs,0,Set.of(id));
        IntercambioSeleccion.Plan a=p.conSaldos(Map.of(id,115000L),corte);
        IntercambioSeleccion.Plan b=p.conSaldos(Map.of(id,115000L),corte);
        exige(a.mismo(b),"mismo saldo y corte");
        exige(!a.mismo(p.conSaldos(Map.of(id,100000L),corte)),"cambio total local invalida vista previa");
        exige(!a.mismo(p.conSaldos(Map.of(id,115000L),corte.plusDays(1))),"cambio corte invalida vista previa");
        exige(a.json.equals(p.json),"no alterar archivo ni saldo inicial");
        String resumen=IntercambioSeleccion.resumen(a);
        exige(resumen.contains("2026-12-27")&&resumen.contains("no saldos bancarios verificados")&&resumen.contains("no crea cobro, ajuste ni transferencia"),"disclaimer en vista");
        System.out.println("Saldos selectivos: fuente registrada115000¢, archivo95000¢, delta−20000¢, pendiente y futuro excluidos, corte, origen no disponible y protección Int64: OK.");
    }
}
