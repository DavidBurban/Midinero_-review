package co.registro.movimientos;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.*;
import static co.registro.movimientos.IntercambioFormato.*;

/** Compara saldos registrados locales con los reconstruibles de un subconjunto v1, sin escribir ni compensar. */
final class IntercambioSaldos {
    private IntercambioSaldos(){}
    private static final BigInteger MAX=BigInteger.valueOf(Long.MAX_VALUE);
    static final class Cuenta {
        final BigInteger archivoCent;
        final Long localCent;
        final int pendientes,posteriores;
        Cuenta(BigInteger archivo,Long local,int pend,int futuro){
            archivoCent=archivo;localCent=local;pendientes=pend;posteriores=futuro;
        }
        BigInteger diferencia(){
            return localCent==null?null:archivoCent.subtract(BigInteger.valueOf(localCent));
        }
        @Override public boolean equals(Object o){
            if(!(o instanceof Cuenta))return false;
            Cuenta c=(Cuenta)o;
            return archivoCent.equals(c.archivoCent)&&Objects.equals(localCent,c.localCent)
                &&pendientes==c.pendientes&&posteriores==c.posteriores;
        }
        @Override public int hashCode(){return Objects.hash(archivoCent,localCent,pendientes,posteriores);}
    }
    static final class Vista {
        final LocalDate corte;
        final Map<String,Cuenta> cuentas;
        Vista(LocalDate corte,Map<String,Cuenta> cuentas){
            this.corte=corte;this.cuentas=Collections.unmodifiableMap(new LinkedHashMap<>(cuentas));
        }
        @Override public boolean equals(Object o){return o instanceof Vista&&corte.equals(((Vista)o).corte)&&cuentas.equals(((Vista)o).cuentas);}
        @Override public int hashCode(){return Objects.hash(corte,cuentas);}
    }
    private static void riesgo(BigInteger absoluto){
        if(absoluto.compareTo(MAX)>0)
            throw new IllegalArgumentException("La suma de importes del intercambio excede el rango entero seguro. Selecciona menos cuentas o conserva el MDC completo.");
    }
    static Vista calcular(Documento doc,Map<String,Long> saldosLocales,LocalDate corte){
        Objects.requireNonNull(corte,"Corte requerido");
        Map<String,BigInteger> calculados=new LinkedHashMap<>();
        Map<String,Integer> pendientes=new HashMap<>(),posteriores=new HashMap<>();
        BigInteger absoluto=BigInteger.ZERO;
        for(Map<String,Object> c:doc.cuentas){
            long inicial=n(c,"saldoInicialCent");
            BigInteger valor=BigInteger.valueOf(inicial);
            absoluto=absoluto.add(valor.abs());riesgo(absoluto);
            String fecha=s(c,"fechaSaldoInicial");
            if(fecha!=null&&LocalDate.parse(fecha).isAfter(corte))valor=BigInteger.ZERO;
            calculados.put(s(c,"id"),valor);
        }
        for(Map<String,Object> m:doc.movimientos){
            String a=s(m,"origenId"),b=s(m,"destinoId"),estado=s(m,"estado");
            BigInteger importe=BigInteger.valueOf(n(m,"importeCent"));
            if(importe.signum()<=0)throw new IllegalArgumentException("Importe inválido en el intercambio.");
            // Límite conservador de suma absoluta: considera ambos lados de transferencias,
            // saldo inicial y todos los estados. Protege sumas de Int64 sin depender del orden.
            absoluto=absoluto.add(importe.multiply(BigInteger.valueOf(a!=null&&b!=null?2:1)));
            riesgo(absoluto);
            if(!"confirmado".equals(estado)){
                contar(pendientes,a,b);continue;
            }
            if(LocalDate.parse(s(m,"fecha")).isAfter(corte)){
                contar(posteriores,a,b);continue;
            }
            if(a!=null)calculados.compute(a,(id,saldo)->sumar(saldo,importe.negate()));
            if(b!=null)calculados.compute(b,(id,saldo)->sumar(saldo,importe));
        }
        Map<String,Cuenta> resultado=new LinkedHashMap<>();
        for(Map.Entry<String,BigInteger> c:calculados.entrySet()){
            String id=c.getKey();
            resultado.put(id,new Cuenta(c.getValue(),saldosLocales.get(id),pendientes.getOrDefault(id,0),posteriores.getOrDefault(id,0)));
        }
        return new Vista(corte,resultado);
    }
    private static BigInteger sumar(BigInteger a,BigInteger b){
        if(a==null)throw new IllegalArgumentException("Cuenta de movimiento no seleccionada.");
        return a.add(b);
    }
    private static void contar(Map<String,Integer> c,String a,String b){
        if(a!=null)c.merge(a,1,Math::addExact);
        if(b!=null&&!b.equals(a))c.merge(b,1,Math::addExact);
    }
    static String cop(BigInteger centavos){
        NumberFormat f=NumberFormat.getNumberInstance(new Locale("es","CO"));
        f.setMinimumFractionDigits(2);f.setMaximumFractionDigits(2);
        return "COP "+f.format(new BigDecimal(centavos,2));
    }
    static String detalle(Cuenta c){
        StringBuilder s=new StringBuilder();
        s.append("    Saldo local registrado: ").append(c.localCent==null?"no disponible":cop(BigInteger.valueOf(c.localCent))).append("\n");
        s.append("    Saldo reconstruido solo con el archivo: ").append(cop(c.archivoCent)).append("\n");
        if(c.diferencia()!=null)
            s.append("    Diferencia archivo − origen: ").append(c.diferencia().signum()>0?"+":"").append(cop(c.diferencia())).append("\n");
        if(c.pendientes>0)s.append("    Pendientes del archivo que no suman al saldo: ").append(c.pendientes).append("\n");
        if(c.posteriores>0)s.append("    Confirmados posteriores al corte: ").append(c.posteriores).append("\n");
        return s.toString();
    }
}
