package co.registro.movimientos;
import java.util.*;
import java.nio.file.*;
import static co.registro.movimientos.IntercambioFormato.*;
import static co.registro.movimientos.IntercambioSeleccion.*;
import static co.registro.movimientos.PruebaIntercambioSeleccion.*;
public final class PruebaIntercambioPerfil {
 public static void main(String[] args)throws Exception{
   Documento d=leer(Files.readString(Path.of("database/tests/fixtures/intercambio-v1.json")));
   String cash="fixture-efectivo",ahorro="fixture-ahorro";
   List<Cuenta> cs=new ArrayList<>();
   cs.add(Cuenta.validar(copia(d.cuentas.get(0),"uso","negocio")));
   cs.add(Cuenta.validar(copia(d.cuentas.get(1),"uso","personal")));
   cs.add(Cuenta.validar(copia(d.cuentas.get(0),"id","mixta","nombre","Cuenta mixta","uso","negocio")));
   cs.add(Cuenta.validar(copia(d.cuentas.get(0),"id","sin","nombre","Sin perfil","uso","sin_clasificar")));
   List<Fila> fs=new ArrayList<>();
   // Clasificar fixture de acuerdo con las cuentas, una transferencia cruzada y fee de contexto contrario.
   for(Map<String,Object> m:d.movimientos){
      String a=s(m,"origenId"),b=s(m,"destinoId");
      fs.add(fila(copia(m,"contexto","transferencia".equals(s(m,"tipo"))?"personal":
             cash.equals(a)||cash.equals(b)?"trabajo":"personal"),"COP",null));
   }
   Map<String,Object> gasto=d.movimientos.get(1),transfer=d.movimientos.get(2);
   fs.add(fila(copia(gasto,"id","fee","origenId",ahorro,"fecha",s(transfer,"fecha"),"contexto","trabajo","importeCent",300L),"COP","fixture-transferencia"));
   fs.add(fila(copia(gasto,"id","mezcla","origenId","mixta","contexto","personal"),"COP",null));
   var r=IntercambioPerfil.seleccionar(cs,fs,"negocio");
   exige(r.ids.equals(Set.of(cash)),"solo cuenta negocio limpia");
   Plan p=preparar(r.catalogo,fs,0,r.ids);
   exige(ids(p).equals(Set.of("fixture-gasto","fixture-pendiente")),"cruzado y fee omitidos, conservando pendientes");
   exige(resumen(p).contains("Cuenta mixta")&&resumen(p).contains("sin clasificar"),"motivo explícito");
   var personal=IntercambioPerfil.seleccionar(cs,fs,"personal");
   exige(personal.ids.equals(Set.of(ahorro)),"fee cruzado no descalifica cuenta personal");
   Plan q=preparar(personal.catalogo,fs,0,personal.ids);
   exige(!ids(q).contains("fee")&&!ids(q).contains("fixture-transferencia"),"grupo íntegro excluido");
   fs.add(fila(copia(gasto,"id","etiqueta-ambigua","origenId",cash,"contexto","desconocido"),"COP",null));
   try{IntercambioPerfil.seleccionar(cs,fs,"negocio");throw new AssertionError("cuenta ambigua aceptada");}catch(IllegalArgumentException esperado){}
   if(args.length>0)Files.writeString(Path.of(args[0]),p.json);
   System.out.println("Perfil explícito: negocio/personal, no inferencia, mixta/ambigua fuera, transferencias cruzadas + comisión fuera: OK.");
 }
}
