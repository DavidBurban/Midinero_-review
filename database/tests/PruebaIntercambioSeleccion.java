package co.registro.movimientos;

import java.util.*;
import java.nio.file.*;
import static co.registro.movimientos.IntercambioFormato.*;
import static co.registro.movimientos.IntercambioSeleccion.*;

public final class PruebaIntercambioSeleccion {
    static void exige(boolean b,String m){if(!b)throw new AssertionError(m);}
    static Map<String,Object> copia(Map<String,Object> m,Object... cambios){
        Map<String,Object> n=new LinkedHashMap<>(m);
        for(int i=0;i<cambios.length;i+=2)n.put((String)cambios[i],cambios[i+1]);
        return Collections.unmodifiableMap(n);
    }
    static Fila fila(Map<String,Object> m,String moneda,String padre){return new Fila(m,moneda,padre);}
    static Set<String> ids(Plan p){Set<String> s=new LinkedHashSet<>();for(Map<String,Object> m:p.documento.movimientos)s.add(IntercambioFormato.s(m,"id"));return s;}
    public static void main(String[] args)throws Exception{
        Documento d=leer(Files.readString(Path.of("database/tests/fixtures/intercambio-v1.json")));
        String efectivo="fixture-efectivo",ahorro="fixture-ahorro";
        List<Cuenta> cs=new ArrayList<>();
        for(Map<String,Object> c:d.cuentas)cs.add(Cuenta.validar(c));
        cs.add(Cuenta.incompatible("usd","Dólares prueba","USD","Moneda USD no compatible"));
        cs.add(Cuenta.incompatible("credito","Crédito prueba","COP","Tarjeta o cuenta de crédito"));
        List<Fila> fs=new ArrayList<>();
        for(Map<String,Object> m:d.movimientos)fs.add(fila(m,"COP",null));
        Map<String,Object> gasto=d.movimientos.get(1),transfer=d.movimientos.get(2);
        fs.add(fila(copia(gasto,"id","comision","origenId",ahorro,"fecha",s(transfer,"fecha"),"importeCent",300L),"COP","fixture-transferencia"));
        fs.add(fila(copia(gasto,"id","usd-gasto","origenId","usd"),"USD",null));
        fs.add(fila(copia(gasto,"id","credito-gasto","origenId","credito"),"COP",null));
        fs.add(fila(copia(gasto,"id","sin-cuenta","origenId",null),"COP",null));
        fs.add(fila(copia(gasto,"id","antes-saldo","origenId",ahorro,"fecha","2026-11-30"),"COP",null));
        // Otra transferencia desde COP hacia incompatible USD, con gasto comisión en la cuenta COP.
        fs.add(fila(copia(transfer,"id","tr-usd","destinoId","usd"),"COP",null));
        fs.add(fila(copia(gasto,"id","fee-usd","origenId",ahorro,"fecha",s(transfer,"fecha"),"importeCent",200L),"COP","tr-usd"));
        // Grupo con padre ausente (p.ej., registro eliminado previamente).
        fs.add(fila(copia(gasto,"id","orphan-fee","origenId",ahorro),"COP","padre-borrado"));
        List<Fila> original=List.copyOf(fs); List<Cuenta> originalC=List.copyOf(cs);
        Plan p=preparar(cs,fs,2,Set.of(efectivo,ahorro));
        exige(p.parcial(),"debe ser explícitamente parcial");
        exige(p.incluidas.size()==2&&p.omitidas.size()==2,"cuentas");
        exige(ids(p).equals(Set.of("fixture-ingreso","fixture-gasto","fixture-transferencia","fixture-pendiente","comision")),"grupo compatible completo y solo 5 filas");
        exige(p.movimientosOmitidos()==7,"7 filas excluidas");
        exige(p.gruposOmitidos==2,"dos grupos excluidos");
        exige(p.motivos.get(GRUPO)==3,"no exportar comisión aislada o padre ausente");
        exige(p.motivos.get(OTRA_MONEDA)==1 && p.motivos.get(FUERA)==1 && p.motivos.get(SIN_CUENTA)==1 && p.motivos.get(DATOS)==1,"motivos precisos");
        exige(p.motivos.values().stream().mapToInt(Integer::intValue).sum()==p.movimientosOmitidos(),"conteos sin duplicar");
        exige(leer(p.json).movimientos.equals(p.documento.movimientos),"JSON v1 aceptado");
        exige(p.documento.cuentas.equals(d.cuentas),"conserva IDs, titular, saldo inicial exacto");
        exige(resumen(p).contains("Los saldos al importar pueden diferir")&&resumen(p).contains("Dólares prueba")&&resumen(p).contains("Crédito prueba"),"explica exclusiones y saldo");
        Plan solo=preparar(cs,fs,2,Set.of(efectivo));
        exige(ids(solo).equals(Set.of("fixture-gasto","fixture-pendiente")),"transferencia sin ahorro se excluye junto a comisión");
        exige(solo.movimientosOmitidos()==10,"conteo al seleccionar una cuenta");
        exige(n(solo.documento.cuentas.get(0),"saldoInicialCent")==100000,"no fabricar saldo para compensar traslado omitido");
        exige(s(solo.documento.movimientos.get(1),"estado").equals("por_confirmar"),"pendiente no cambia");
        exige(solo.mismo(preparar(cs,fs,2,Set.of(efectivo))),"vista previa determinista");
        List<Fila> cambiado=new ArrayList<>(fs);cambiado.set(5,fila(copia(fs.get(5).dato,"importeCent",999L),"USD",null));
        exige(!solo.mismo(preparar(cs,cambiado,2,Set.of(efectivo))),"cambio en registro excluido invalida vista previa");
        exige(fs.equals(original)&&cs.equals(originalC),"origen no se modifica");
        try{preparar(cs,fs,2,Set.of("usd"));throw new AssertionError("cuenta USD aceptada");}catch(IllegalArgumentException esperado){}
        try{preparar(cs,fs,2,Set.of());throw new AssertionError("selección vacía aceptada");}catch(IllegalArgumentException esperado){}
        // Una comisión incompatible invalida también la transferencia que de otro modo tendría ambas cuentas.
        List<Fila> mala=new ArrayList<>(fs);mala.set(4,fila(fs.get(4).dato,"USD","fixture-transferencia"));
        Plan sinGrupo=preparar(cs,mala,2,Set.of(efectivo,ahorro));
        exige(!ids(sinGrupo).contains("fixture-transferencia")&&!ids(sinGrupo).contains("comision"),"todo el grupo omitido si una comisión no es compatible");
        if(args.length>0)Files.writeString(Path.of(args[0]),solo.json);
        System.out.println("Selección v1: 12 filas sintéticas, COP/USD/crédito, grupo transferencia+comisión, pendientes, exclusiones, huella y saldos sin ajustar: OK.");
    }
}
