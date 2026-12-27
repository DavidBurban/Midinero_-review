package co.registro.movimientos;
import java.time.LocalDate;
import java.math.BigInteger;
import java.util.*;
import static co.registro.movimientos.IntercambioFormato.*;

/** Predicción exacta de suma aditiva: lo que ya existe no se vuelve a sumar. */
final class IntercambioImportacionSaldos {
    private static final BigInteger MAX=BigInteger.valueOf(Long.MAX_VALUE);
    private IntercambioImportacionSaldos(){}
    static final class Cuenta {
        final BigInteger antes,archivo,apertura,impacto,despues;
        final boolean nueva;
        final int confirmados,pendientes,posteriores,identicos;
        Cuenta(BigInteger antes,BigInteger archivo,BigInteger apertura,BigInteger impacto,boolean nueva,
                int c,int p,int f,int iguales){
            this.antes=antes;this.archivo=archivo;this.apertura=apertura;this.impacto=impacto;this.nueva=nueva;
            despues=antes.add(apertura).add(impacto);
            confirmados=c;pendientes=p;posteriores=f;identicos=iguales;
        }
        @Override public boolean equals(Object o){
            if(!(o instanceof Cuenta))return false;Cuenta c=(Cuenta)o;
            return antes.equals(c.antes)&&archivo.equals(c.archivo)&&apertura.equals(c.apertura)&&impacto.equals(c.impacto)
                &&nueva==c.nueva&&confirmados==c.confirmados&&pendientes==c.pendientes&&posteriores==c.posteriores&&identicos==c.identicos;
        }
        @Override public int hashCode(){return Objects.hash(antes,archivo,apertura,impacto,nueva,confirmados,pendientes,posteriores,identicos);}
    }
    static final class Vista {
        final LocalDate corte;
        final Map<String,Cuenta> cuentas;
        Vista(LocalDate corte,Map<String,Cuenta> c){this.corte=corte;cuentas=Collections.unmodifiableMap(new LinkedHashMap<>(c));}
        @Override public boolean equals(Object o){return o instanceof Vista&&corte.equals(((Vista)o).corte)&&cuentas.equals(((Vista)o).cuentas);}
        @Override public int hashCode(){return Objects.hash(corte,cuentas);}
        void comprobarResultado(Map<String,Long> reales){
            for(Map.Entry<String,Cuenta> e:cuentas.entrySet()){
                Long saldo=reales.get(e.getKey());
                if(saldo==null||!e.getValue().despues.equals(BigInteger.valueOf(saldo)))
                    throw new IllegalStateException("El saldo después de insertar no coincide con la vista previa. Se revierte toda la importación.");
            }
        }
    }
    private static final class Acum {
        BigInteger antes,archivo,apertura,impacto=BigInteger.ZERO,absoluto;
        boolean nueva;int c,p,f,i;
        Acum(BigInteger antes,BigInteger archivo,BigInteger apertura,BigInteger absoluto,boolean nueva){
            this.antes=antes;this.archivo=archivo;this.apertura=apertura;this.absoluto=absoluto;this.nueva=nueva;
        }
        void riesgo(BigInteger n){
            absoluto=absoluto.add(n.abs());
            if(absoluto.compareTo(MAX)>0)throw new IllegalArgumentException("La suma combinada de importes de una cuenta supera el rango entero seguro. No se importará nada.");
        }
        Cuenta cuenta(){
            BigInteger fin=antes.add(apertura).add(impacto);
            if(fin.abs().compareTo(MAX)>0)throw new IllegalArgumentException("El saldo combinado supera el rango seguro.");
            return new Cuenta(antes,archivo,apertura,impacto,nueva,c,p,f,i);
        }
    }
    static Vista calcular(Documento doc,Set<String> nuevasC,Set<String> nuevosM,Map<String,Long> locales,
            List<IntercambioSeleccion.Fila> filasLocales,LocalDate corte){
        IntercambioSaldos.Vista soloArchivo=IntercambioSaldos.calcular(doc,Collections.emptyMap(),corte);
        LinkedHashMap<String,Acum> porCuenta=new LinkedHashMap<>();
        for(Map<String,Object> c:doc.cuentas){
            String id=s(c,"id");boolean nueva=nuevasC.contains(id);
            Long saldo=locales.get(id);
            if(!nueva&&saldo==null)throw new IllegalArgumentException("No se pudo calcular el saldo local de una cuenta existente. Conserva el MDC; no se importará sin una vista fiable.");
            BigInteger inicial=BigInteger.valueOf(n(c,"saldoInicialCent")),apertura=BigInteger.ZERO;
            String f=s(c,"fechaSaldoInicial");
            if(nueva&&(f==null||!LocalDate.parse(f).isAfter(corte)))apertura=inicial;
            porCuenta.put(id,new Acum(nueva?BigInteger.ZERO:BigInteger.valueOf(saldo),soloArchivo.cuentas.get(id).archivoCent,
                apertura,inicial.abs(),nueva));
        }
        // Límite conservador de importes absolutos existentes y nuevos, no limitado a un solo día.
        for(IntercambioSeleccion.Fila fila:filasLocales){
            Map<String,Object> m=fila.dato;
            String a=s(m,"origenId"),b=s(m,"destinoId");BigInteger n=BigInteger.valueOf(n(m,"importeCent"));
            for(String id:referencias(a,b)){
                Acum x=porCuenta.get(id);if(x==null)continue;
                if(x.nueva)throw new IllegalArgumentException("Una cuenta supuestamente nueva ya tiene referencias locales. No se importará.");
                x.riesgo(n);
            }
        }
        for(Map<String,Object> m:doc.movimientos){
            String id=s(m,"id"),a=s(m,"origenId"),b=s(m,"destinoId");
            boolean nuevo=nuevosM.contains(id);
            BigInteger n=BigInteger.valueOf(n(m,"importeCent"));
            for(String cuenta:referencias(a,b)){
                Acum x=porCuenta.get(cuenta);
                if(x==null)throw new IllegalArgumentException("Cuenta de movimiento no incluida.");
                if(!nuevo){
                    if(x.nueva)throw new IllegalArgumentException("Un movimiento existente refiere a una cuenta nueva; no se importará.");
                    x.i++;continue;
                }
                x.riesgo(n);
                if(!"confirmado".equals(s(m,"estado"))){x.p++;continue;}
                if(LocalDate.parse(s(m,"fecha")).isAfter(corte)){x.f++;continue;}
                x.c++;x.impacto=x.impacto.add(cuenta.equals(a)?n.negate():n);
            }
        }
        LinkedHashMap<String,Cuenta> resultado=new LinkedHashMap<>();
        for(Map.Entry<String,Acum> e:porCuenta.entrySet())resultado.put(e.getKey(),e.getValue().cuenta());
        return new Vista(corte,resultado);
    }
    private static List<String> referencias(String a,String b){
        ArrayList<String> r=new ArrayList<>(2);if(a!=null)r.add(a);if(b!=null&&!b.equals(a))r.add(b);return r;
    }
    static String resumen(Documento d,Vista v){
        StringBuilder s=new StringBuilder("Comparación al "+v.corte+" (fecha civil Colombia). Solo los confirmados hasta ese día cambian el saldo.\n");
        for(Map<String,Object> c:d.cuentas){
            Cuenta x=v.cuentas.get(s(c,"id"));
            s.append("\n• ").append(s(c,"nombre")).append(x.nueva?" · NUEVA":" · YA EXISTE").append("\n");
            s.append("  Saldo registrado antes: ").append(IntercambioSaldos.cop(x.antes)).append("\n");
            s.append("  Saldo solo del archivo: ").append(IntercambioSaldos.cop(x.archivo)).append("\n");
            if(x.nueva)s.append("  Saldo inicial añadido una sola vez: ").append(IntercambioSaldos.cop(x.apertura)).append("\n");
            s.append("  Efecto de nuevos confirmados: ").append(IntercambioSaldos.cop(x.impacto)).append("\n");
            s.append("  Saldo proyectado después: ").append(IntercambioSaldos.cop(x.despues)).append("\n");
            s.append("  Confirmados nuevos al corte: ").append(x.confirmados).append(" · Idénticos omitidos: ").append(x.identicos).append("\n");
            if(x.pendientes>0)s.append("  Pendientes nuevos sin sumar: ").append(x.pendientes).append("\n");
            if(x.posteriores>0)s.append("  Confirmados futuros sin sumar al corte: ").append(x.posteriores).append("\n");
        }
        s.append("\nEl saldo del archivo no se suma otra vez al local: solo se incorporan altas nuevas. No es saldo bancario, ajuste ni traspaso real de dinero. Se verificará el saldo de cada cuenta después de insertar, antes de confirmar SQLite; una diferencia revierte todo.");
        return s.toString();
    }
}
