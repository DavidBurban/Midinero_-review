package co.registro.movimientos;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import static co.registro.movimientos.IntercambioFormato.*;

public final class PruebaIntercambioFormato {
    static void rechaza(String json) throws Exception {
        try {leer(json);throw new AssertionError("Formato inválido aceptado");}
        catch(IllegalArgumentException | JSONException ok){}
    }
    public static void main(String[] args) throws Exception {
        String json=Files.readString(Paths.get("database/tests/fixtures/intercambio-v1.json"));
        Documento d=leer(json), v=leer(escribir(d));
        if(!d.cuentas.equals(v.cuentas)||!d.movimientos.equals(v.movimientos))throw new AssertionError("No conserva registros exactos");
        Map<String,Long> saldo=new HashMap<>();
        for(Map<String,Object> c:d.cuentas)saldo.put(s(c,"id"),n(c,"saldoInicialCent"));
        for(Map<String,Object> m:d.movimientos)if("confirmado".equals(s(m,"estado"))) {
            String a=s(m,"origenId"),b=s(m,"destinoId");long x=n(m,"importeCent");
            if(a!=null)saldo.put(a,saldo.get(a)-x);if(b!=null)saldo.put(b,saldo.get(b)+x);
        }
        if(saldo.get("fixture-efectivo")!=115000 || saldo.get("fixture-ahorro")!=330000)
            throw new AssertionError("No conserva saldos confirmados");
        JSONObject o=new JSONObject(json);
        o.getJSONArray("cuentas").getJSONObject(0).remove("fechaSaldoInicial");
        o.getJSONArray("movimientos").getJSONObject(0).remove("origenId");
        if(!leer(o.toString()).cuentas.equals(d.cuentas)||!leer(o.toString()).movimientos.equals(d.movimientos))
            throw new AssertionError("Nulos omitidos Swift incompatibles");
        rechaza(json.replace("\"moneda\":\"COP\"","\"moneda\":\"USD\""));
        rechaza(json.replace("\"tipo\":\"ahorros\"","\"tipo\":\"credito\""));
        rechaza(json.replace("\"importeCent\":1250","\"importeCent\":1250.5"));
        rechaza(json.replace("\"fixture-pendiente\"","\"fixture-gasto\""));
        rechaza(json.replace("Ahorro prueba","Efectivo prueba"));
        rechaza(json.replace("\"origenId\":\"fixture-efectivo\"","\"origenId\":null"));
        rechaza(json.replace("2026-12-15","2026-11-30"));
        rechaza(json.replace("2026-12-18","2026-02-31"));
        rechaza(json.replace("\"version\":1","\"version\":2"));
        System.out.println("Intercambio v1 round-trip exacto: 2 cuentas, 4 movimientos, saldos 115000/330000, pendiente y titular conservados.");
    }
}
