package co.registro.movimientos;

import java.time.LocalDate;
import java.util.*;
import org.json.*;

/** Intercambio v1 exacto y limitado a cuentas COP compatibles, no respaldo completo. */
final class IntercambioFormato {
    static final long LIMITE=99_999_999_999_999L;
    static final int MAX_BYTES=16*1024*1024;
    static final String FORMATO="MiDineroIntercambio";
    private IntercambioFormato() {}
    static final class Documento {
        final List<Map<String,Object>> cuentas,movimientos;
        Documento(List<Map<String,Object>> c,List<Map<String,Object>> m) {
            cuentas=Collections.unmodifiableList(new ArrayList<>(c));
            movimientos=Collections.unmodifiableList(new ArrayList<>(m));
        }
    }
    static Map<String,Object> mapa(Object... pares) {
        LinkedHashMap<String,Object> m=new LinkedHashMap<>();
        for(int i=0;i<pares.length;i+=2) m.put((String)pares[i],pares[i+1]);
        return Collections.unmodifiableMap(m);
    }
    static String s(Map<String,Object> m,String k) {return (String)m.get(k);}
    static long n(Map<String,Object> m,String k) {return ((Number)m.get(k)).longValue();}
    static boolean b(Map<String,Object> m,String k) {return (Boolean)m.get(k);}
    static String canonNombre(String s) {
        return java.text.Normalizer.normalize(s.trim(),java.text.Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
    }
    private static Object campo(JSONObject o,String k) throws JSONException {
        if(!o.has(k))throw new IllegalArgumentException("Falta un campo obligatorio: "+k);
        Object v=o.get(k); return v==JSONObject.NULL?null:v;
    }
    private static String texto(JSONObject o,String k,int max,boolean vacio,boolean nulo) throws JSONException {
        if(nulo && !o.has(k))return null;
        Object v=campo(o,k);
        if(v==null && nulo)return null;
        if(!(v instanceof String))throw new IllegalArgumentException("Campo de texto inválido: "+k);
        String s=(String)v;
        if(s.length()>max || (!vacio && s.trim().isEmpty()) || s.indexOf('\0')>=0)
            throw new IllegalArgumentException("Texto inválido: "+k);
        if(!vacio && (!s.equals(s.trim()) || s.codePoints().anyMatch(Character::isISOControl)))
            throw new IllegalArgumentException("Identificador o nombre inválido: "+k);
        return s;
    }
    private static String valor(JSONObject o,String k,String... permitidos) throws JSONException {
        String v=texto(o,k,40,true,false);
        if(!Arrays.asList(permitidos).contains(v))throw new IllegalArgumentException("Valor no compatible: "+k);
        return v;
    }
    private static long entero(JSONObject o,String k,long min,long max) throws JSONException {
        Object v=campo(o,k);
        if(!(v instanceof Integer) && !(v instanceof Long))throw new IllegalArgumentException("Centavos o versión no enteros: "+k);
        long n=((Number)v).longValue();
        if(n<min || n>max)throw new IllegalArgumentException("Importe o versión fuera de rango: "+k);
        return n;
    }
    private static String fecha(JSONObject o,String k,boolean permiteNula) throws JSONException {
        String s=texto(o,k,10,false,permiteNula);
        if(s==null)return null;
        if(!s.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))throw new IllegalArgumentException("Fecha civil inválida: "+k);
        try {LocalDate d=LocalDate.parse(s);if(d.getYear()<1)throw new IllegalArgumentException();}
        catch(RuntimeException err){throw new IllegalArgumentException("Fecha civil inválida: "+k);}
        return s;
    }
    private static boolean booleano(JSONObject o,String k) throws JSONException {
        Object v=campo(o,k);if(!(v instanceof Boolean))throw new IllegalArgumentException("Indicador inválido: "+k);
        return (Boolean)v;
    }
    private static void claves(JSONObject o,String... permitidas) {
        Set<String> conjunto=new HashSet<>(Arrays.asList(permitidas));
        Iterator<String> it=o.keys();while(it.hasNext())if(!conjunto.remove(it.next()))
            throw new IllegalArgumentException("Campos no compatibles; usa intercambio v1.");
        conjunto.remove("fechaSaldoInicial"); conjunto.remove("origenId"); conjunto.remove("destinoId");
        if(!conjunto.isEmpty())throw new IllegalArgumentException("Campos incompletos; usa intercambio v1.");
    }
    private static Map<String,Object> cuentaValidada(JSONObject c) throws JSONException {
            claves(c,"id","nombre","entidad","tipo","moneda","titular","uso","activa","saldoInicialCent","fechaSaldoInicial");
            Map<String,Object> m=mapa("id",texto(c,"id",150,false,false),"nombre",texto(c,"nombre",200,false,false),
                "entidad",texto(c,"entidad",150,true,false),"tipo",valor(c,"tipo","efectivo","bajo","ordinario","ahorros","corriente","sin_definir"),
                "moneda",valor(c,"moneda","COP"),"titular",texto(c,"titular",150,true,false),
                "uso",valor(c,"uso","personal","negocio","sin_clasificar"),"activa",booleano(c,"activa"),
                "saldoInicialCent",entero(c,"saldoInicialCent",-LIMITE,LIMITE),"fechaSaldoInicial",fecha(c,"fechaSaldoInicial",true));
        return m;
    }
    private static Map<String,Object> movimientoValidado(JSONObject v,Map<String,Map<String,Object>> porId) throws JSONException {
            claves(v,"id","tipo","estado","fecha","importeCent","origenId","destinoId","concepto","categoria","medio","contexto");
            Map<String,Object> m=mapa("id",texto(v,"id",150,false,false),
                "tipo",valor(v,"tipo","ingreso","gasto","transferencia"),"estado",valor(v,"estado","confirmado","pendiente","por_confirmar"),
                "fecha",fecha(v,"fecha",false),"importeCent",entero(v,"importeCent",1,LIMITE),
                "origenId",texto(v,"origenId",150,false,true),"destinoId",texto(v,"destinoId",150,false,true),
                "concepto",texto(v,"concepto",4096,true,false),"categoria",texto(v,"categoria",150,true,false),
                "medio",texto(v,"medio",150,true,false),"contexto",valor(v,"contexto","trabajo","personal",""));
            String tipo=s(m,"tipo"),a=s(m,"origenId"),b=s(m,"destinoId");
            if(("ingreso".equals(tipo)&&(a!=null||b==null)) || ("gasto".equals(tipo)&&(a==null||b!=null))
                || ("transferencia".equals(tipo)&&(a==null||b==null||a.equals(b))))
                throw new IllegalArgumentException("El intercambio requiere asignar cuentas a cada movimiento, incluso pendientes.");
            for(String cuenta:new String[]{a,b})if(cuenta!=null) {
                Map<String,Object> c=porId.get(cuenta);
                if(c==null)throw new IllegalArgumentException("Un movimiento tiene una cuenta inexistente.");
                String inicial=s(c,"fechaSaldoInicial");
                if(inicial!=null && s(m,"fecha").compareTo(inicial)<0)
                    throw new IllegalArgumentException("Hay movimientos anteriores al saldo inicial de su cuenta; el intercambio no puede garantizar el saldo.");
            }
        return m;
    }
    static void validarCuenta(Map<String,Object> c) throws JSONException {cuentaValidada(objeto(c));}
    static void validarMovimiento(Map<String,Object> m,Map<String,Map<String,Object>> cuentas) throws JSONException {
        movimientoValidado(objeto(m),cuentas);
    }
    static Documento leer(String json) throws JSONException {
        if(json==null || json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>MAX_BYTES)
            throw new IllegalArgumentException("El intercambio supera 16 MiB.");
        JSONObject o=new JSONObject(json); claves(o,"formato","version","cuentas","movimientos");
        if(!FORMATO.equals(texto(o,"formato",50,false,false)) || entero(o,"version",1,1)!=1)
            throw new IllegalArgumentException("Formato de intercambio no compatible.");
        JSONArray cs=o.getJSONArray("cuentas"),ms=o.getJSONArray("movimientos");
        if(cs.length()>5000 || ms.length()>100000)throw new IllegalArgumentException("Demasiados registros para una importación segura.");
        ArrayList<Map<String,Object>> cuentas=new ArrayList<>(),movs=new ArrayList<>();
        Map<String,Map<String,Object>> porId=new HashMap<>();
        HashSet<String> nombres=new HashSet<>(),idsMov=new HashSet<>();
        for(int i=0;i<cs.length();i++){
            JSONObject c=cs.getJSONObject(i);
            Map<String,Object> m=cuentaValidada(c);
            if(porId.put(s(m,"id"),m)!=null || !nombres.add(canonNombre(s(m,"nombre"))))
                throw new IllegalArgumentException("Hay cuentas duplicadas por ID o nombre.");
            cuentas.add(m);
        }
        for(int i=0;i<ms.length();i++){
            JSONObject v=ms.getJSONObject(i);
            Map<String,Object> m=movimientoValidado(v,porId);
            if(!idsMov.add(s(m,"id")))throw new IllegalArgumentException("Hay movimientos duplicados por ID.");
            movs.add(m);
        }
        return new Documento(cuentas,movs);
    }
    static String escribir(Documento d) throws JSONException {
        JSONObject raiz=new JSONObject();
        raiz.put("formato",FORMATO);raiz.put("version",1);
        raiz.put("cuentas",arreglo(d.cuentas));raiz.put("movimientos",arreglo(d.movimientos));
        String json=raiz.toString();
        leer(json); // nunca exportar un archivo que nuestro lector estricto rechazaría
        return json;
    }
    private static JSONObject objeto(Map<String,Object> m) throws JSONException {
        JSONObject o=new JSONObject();
        for(Map.Entry<String,Object> e:m.entrySet())o.put(e.getKey(),e.getValue()==null?JSONObject.NULL:e.getValue());
        return o;
    }
    private static JSONArray arreglo(List<Map<String,Object>> datos) throws JSONException {
        JSONArray a=new JSONArray();
        for(Map<String,Object> m:datos)a.put(objeto(m));
        return a;
    }
}
