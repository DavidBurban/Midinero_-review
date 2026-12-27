package co.registro.movimientos;

import java.util.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import org.json.JSONException;
import static co.registro.movimientos.IntercambioFormato.*;

/** Selector de solo lectura. Mantiene contrato v1, nunca inventa saldos. */
final class IntercambioSeleccion {
    private IntercambioSeleccion(){}
    static final String OTRA_MONEDA="Otra moneda";
    static final String SIN_CUENTA="Cuenta requerida sin asignar o estructura inválida";
    static final String FUERA="Cuenta fuera de la selección o no compatible";
    static final String TRANSFERENCIA="Transferencia con una cuenta fuera de la selección";
    static final String DATOS="Fecha, importe o campos incompatibles con v1";
    static final String GRUPO="Grupo de transferencia/comisión incompleto o incompatible";

    static final class Cuenta {
        final String id,nombre,moneda,motivo;
        final Map<String,Object> dato;
        private Cuenta(String id,String nombre,String moneda,String motivo,Map<String,Object> dato){
            this.id=id;this.nombre=nombre;this.moneda=moneda;this.motivo=motivo;this.dato=dato;
        }
        static Cuenta incompatible(String id,String nombre,String moneda,String motivo){
            return new Cuenta(id,nombre,moneda,motivo,null);
        }
        static Cuenta validar(Map<String,Object> c){
            try{
                validarCuenta(c);
                return new Cuenta(s(c,"id"),s(c,"nombre"),s(c,"moneda"),null,c);
            }catch(JSONException | IllegalArgumentException e){
                return incompatible(s(c,"id"),s(c,"nombre"),s(c,"moneda"),"Datos de cuenta incompatibles con v1");
            }
        }
        boolean elegible(){return motivo==null&&dato!=null;}
    }
    static final class Fila {
        final Map<String,Object> dato;
        final String moneda,transferenciaId;
        Fila(Map<String,Object> d,String moneda,String vinculo){
            dato=d;this.moneda=moneda;transferenciaId=vinculo;
        }
        String id(){return s(dato,"id");}
        String tipo(){return s(dato,"tipo");}
    }
    static final class Plan {
        final Documento documento;
        final String json,huella;
        final Set<String> seleccion;
        final List<Cuenta> incluidas,omitidas;
        final Map<String,Integer> motivos,omitidosPorCuenta;
        final int totalActivos,eliminados,gruposOmitidos;
        final IntercambioSaldos.Vista saldos;
        Plan(Documento doc,String json,String huella,Set<String> sel,List<Cuenta> incl,List<Cuenta> omit,
             Map<String,Integer> mot,Map<String,Integer> porCuenta,int total,int eliminados,int grupos,IntercambioSaldos.Vista saldos){
            documento=doc;this.json=json;this.huella=huella;
            seleccion=Collections.unmodifiableSet(new LinkedHashSet<>(sel));
            incluidas=Collections.unmodifiableList(new ArrayList<>(incl));
            omitidas=Collections.unmodifiableList(new ArrayList<>(omit));
            motivos=Collections.unmodifiableMap(new LinkedHashMap<>(mot));
            omitidosPorCuenta=Collections.unmodifiableMap(new LinkedHashMap<>(porCuenta));
            totalActivos=total;this.eliminados=eliminados;gruposOmitidos=grupos;this.saldos=saldos;
        }
        int movimientosOmitidos(){return totalActivos-documento.movimientos.size();}
        boolean parcial(){return !omitidas.isEmpty()||movimientosOmitidos()>0;}
        boolean mismo(Plan p){
            return seleccion.equals(p.seleccion)&&huella.equals(p.huella)&&json.equals(p.json)&&Objects.equals(saldos,p.saldos);
        }
        Plan conSaldos(Map<String,Long> locales,java.time.LocalDate corte){
            return new Plan(documento,json,huella,seleccion,incluidas,omitidas,motivos,omitidosPorCuenta,
                totalActivos,eliminados,gruposOmitidos,IntercambioSaldos.calcular(documento,locales,corte));
        }
    }

    static Plan preparar(List<Cuenta> catalogo,List<Fila> filas,int eliminados,Set<String> seleccion) throws JSONException {
        if(seleccion.isEmpty())throw new IllegalArgumentException("Selecciona al menos una cuenta COP compatible.");
        ArrayList<Cuenta> incluidas=new ArrayList<>(),omitidas=new ArrayList<>();
        LinkedHashMap<String,Map<String,Object>> cuentas=new LinkedHashMap<>();
        HashSet<String> nombres=new HashSet<>(),idsCuenta=new HashSet<>();
        for(Cuenta c:catalogo){
            if(!idsCuenta.add(c.id))throw new IllegalArgumentException("Catálogo inconsistente: ID de cuenta duplicado.");
            if(seleccion.contains(c.id)&&c.elegible()){
                if(!nombres.add(canonNombre(c.nombre)))
                    throw new IllegalArgumentException("Hay cuentas seleccionadas con el mismo nombre. Elige solo una o renómbralas.");
                incluidas.add(c);cuentas.put(c.id,c.dato);
            }else omitidas.add(c.motivo==null?Cuenta.incompatible(c.id,c.nombre,c.moneda,"No seleccionada"):c);
        }
        if(!cuentas.keySet().equals(seleccion))throw new IllegalArgumentException("La selección cambió o contiene una cuenta no compatible. Vuelve a elegir.");
        LinkedHashMap<String,Fila> porId=new LinkedHashMap<>();
        LinkedHashMap<String,String> rechazo=new LinkedHashMap<>();
        for(Fila f:filas){
            if(porId.put(f.id(),f)!=null)throw new IllegalArgumentException("Movimientos duplicados en el origen.");
            String r=motivo(f,cuentas);if(r!=null)rechazo.put(f.id(),r);
        }
        // La comisión es otro movimiento, relacionado por transferencia_id. Tratar el componente conectado como conjunto.
        Map<String,Set<String>> vecinos=new HashMap<>();
        Set<String> relacionInvalida=new HashSet<>();
        for(Fila f:filas)if(f.transferenciaId!=null){
            Fila padre=porId.get(f.transferenciaId);
            if(padre==null){relacionInvalida.add(f.id());continue;}
            vecinos.computeIfAbsent(f.id(),x->new HashSet<>()).add(padre.id());
            vecinos.computeIfAbsent(padre.id(),x->new HashSet<>()).add(f.id());
            if(!"transferencia".equals(padre.tipo())||!"gasto".equals(f.tipo())||f.id().equals(padre.id())
                    ||!Objects.equals(s(f.dato,"origenId"),s(padre.dato,"origenId"))
                    ||!Objects.equals(f.moneda,padre.moneda)
                    ||!Objects.equals(s(f.dato,"estado"),s(padre.dato,"estado"))
                    ||!Objects.equals(s(f.dato,"fecha"),s(padre.dato,"fecha")))
                relacionInvalida.add(f.id());
        }
        Set<String> vistas=new HashSet<>();
        int grupos=0;
        for(Fila f:filas){
            if((!vecinos.containsKey(f.id())&&!relacionInvalida.contains(f.id()))||!vistas.add(f.id()))continue;
            ArrayList<String> miembros=new ArrayList<>();
            ArrayDeque<String> cola=new ArrayDeque<>();cola.add(f.id());
            boolean excluir=false;
            while(!cola.isEmpty()){
                String id=cola.removeFirst();miembros.add(id);
                if(rechazo.containsKey(id)||relacionInvalida.contains(id))excluir=true;
                for(String vecino:vecinos.getOrDefault(id,Collections.emptySet()))if(vistas.add(vecino))cola.add(vecino);
            }
            if(excluir){grupos++;for(String id:miembros)rechazo.put(id,GRUPO);}
        }
        ArrayList<Map<String,Object>> movs=new ArrayList<>();
        LinkedHashMap<String,Integer> motivos=new LinkedHashMap<>(),porCuenta=new LinkedHashMap<>();
        for(Fila f:filas){
            String r=rechazo.get(f.id());
            if(r==null)movs.add(f.dato);
            else{
                motivos.merge(r,1,Integer::sum);
                String a=s(f.dato,"origenId"),b=s(f.dato,"destinoId");
                if(a!=null&&cuentas.containsKey(a))porCuenta.merge(a,1,Integer::sum);
                if(b!=null&&!b.equals(a)&&cuentas.containsKey(b))porCuenta.merge(b,1,Integer::sum);
            }
        }
        limiteApple(cuentas.size(),movs.size());
        Documento doc=new Documento(new ArrayList<>(cuentas.values()),movs);
        String json=escribir(doc); // validación completa de tamaño, IDs y estructura antes de confirmar
        return new Plan(doc,json,huellaEstado(catalogo,filas,eliminados),seleccion,incluidas,omitidas,motivos,porCuenta,filas.size(),eliminados,grupos,null);
    }
    static void limiteApple(int cuentas,int movimientos){
        // La contraparte Apple v1 acepta hasta 5.000 cuentas y 50.000 movimientos por documento.
        if(cuentas>5000||movimientos>50000)
            throw new IllegalArgumentException("Apple admite hasta 5.000 cuentas y 50.000 movimientos por archivo v1; elige menos cuentas. El destino también tiene un límite de registros existentes. No se truncará la selección.");
    }
    private static String motivo(Fila f,Map<String,Map<String,Object>> cuentas) {
        if(!"COP".equals(f.moneda))return OTRA_MONEDA;
        String t=f.tipo(),a=s(f.dato,"origenId"),b=s(f.dato,"destinoId");
        if(!("ingreso".equals(t)&&a==null&&b!=null
                ||"gasto".equals(t)&&a!=null&&b==null
                ||"transferencia".equals(t)&&a!=null&&b!=null&&!a.equals(b)))return SIN_CUENTA;
        if(a!=null&&!cuentas.containsKey(a)||b!=null&&!cuentas.containsKey(b))
            return "transferencia".equals(t)?TRANSFERENCIA:FUERA;
        try{validarMovimiento(f.dato,cuentas);return null;}
        catch(JSONException | IllegalArgumentException e){return DATOS;}
    }
    // Incluye también registros excluidos. Si algo cambia durante la vista previa/selector, se recalcula y cancela.
    static String huellaEstado(List<Cuenta> cs,List<Fila> fs,int eliminados){
        try{
            MessageDigest d=MessageDigest.getInstance("SHA-256");
            campo(d,Integer.toString(eliminados));
            for(Cuenta c:cs){
                campo(d,"cuenta");campo(d,c.id);campo(d,c.nombre);campo(d,c.moneda);campo(d,c.motivo);
                mapaHuella(d,c.dato);
            }
            for(Fila f:fs){
                campo(d,"movimiento");campo(d,f.moneda);campo(d,f.transferenciaId);mapaHuella(d,f.dato);
            }
            StringBuilder s=new StringBuilder();for(byte b:d.digest())s.append(String.format(Locale.ROOT,"%02x",b&255));return s.toString();
        }catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    private static void mapaHuella(MessageDigest d,Map<String,Object> m){
        if(m==null){campo(d,null);return;}
        campo(d,Integer.toString(m.size()));
        for(Map.Entry<String,Object> e:m.entrySet()){
            campo(d,e.getKey());
            Object v=e.getValue();campo(d,v==null?null:String.valueOf(v));
        }
    }
    private static void campo(MessageDigest d,String s){
        if(s==null){d.update((byte)0);return;}
        d.update((byte)1);
        byte[] b=s.getBytes(StandardCharsets.UTF_8);
        d.update(java.nio.ByteBuffer.allocate(4).putInt(b.length).array());d.update(b);
    }

    static String resumen(Plan p){
        StringBuilder s=new StringBuilder((p.parcial()?"EXPORTACIÓN PARCIAL":"CUENTAS Y MOVIMIENTOS COMPATIBLES")+"\n\n");
        s.append("Cuentas incluidas: ").append(p.incluidas.size()).append(". Cuentas omitidas: ").append(p.omitidas.size()).append(".\n");
        s.append("Movimientos incluidos: ").append(p.documento.movimientos.size()).append(" de ").append(p.totalActivos)
            .append(" activos (").append(p.movimientosOmitidos()).append(" omitidos).\n");
        if(p.eliminados>0)s.append("Historial eliminado fuera del formato: ").append(p.eliminados).append(".\n");
        s.append("\nCUENTAS QUE IRÁN EN EL ARCHIVO\n");
        if(p.saldos!=null)s.append("Comparación al ").append(p.saldos.corte)
            .append(" (fecha civil de Colombia). Solo los movimientos confirmados hasta este corte cuentan para los saldos.\n");
        for(Cuenta c:p.incluidas){
            s.append("• ").append(c.nombre);
            int n=p.omitidosPorCuenta.getOrDefault(c.id,0);
            if(n>0)s.append(" · ").append(n).append(" movimiento(s) de esta cuenta omitido(s)");
            s.append("\n");
            if(p.saldos!=null)s.append(IntercambioSaldos.detalle(p.saldos.cuentas.get(c.id)));
        }
        if(p.saldos!=null)s.append("\nLos saldos reconstruidos representan únicamente las cuentas y movimientos del archivo a ese corte; no incluyen lo que ya exista en el destino. Son registros locales, no saldos bancarios verificados. La diferencia no crea cobro, ajuste ni transferencia.\n");
        if(!p.omitidas.isEmpty()){
            s.append("\nCUENTAS QUE NO SE EXPORTARÁN\n");
            for(Cuenta c:p.omitidas)s.append("• ").append(c.nombre).append(" (").append(c.moneda).append(") · ").append(c.motivo).append("\n");
        }
        if(!p.motivos.isEmpty()){
            s.append("\nMOVIMIENTOS OMITIDOS (sin duplicar conteos)\n");
            for(Map.Entry<String,Integer> e:p.motivos.entrySet())s.append("• ").append(e.getKey()).append(": ").append(e.getValue()).append("\n");
            if(p.gruposOmitidos>0)s.append("Grupos completos de transferencia/comisión excluidos: ").append(p.gruposOmitidos).append(".\n");
        }
        if(p.parcial())s.append("\nLos saldos al importar pueden diferir de los originales porque faltan movimientos. No se ajustarán ni se inventarán saldos. ");
        s.append("\nNo cambia tus datos locales, no incluye tarjetas, divisas ni otros módulos, y no conserva relaciones avanzadas (incluidas comisiones vinculadas). La fecha civil se conserva, no la hora. El JSON no está cifrado. Conserva también tu MDC completo.");
        return s.toString();
    }
}
