package co.registro.movimientos;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONObject;

final class PreferenciasCorreccion {
    private final SharedPreferences p;
    PreferenciasCorreccion(Context c) { p=c.getSharedPreferences("correccion_literal",Context.MODE_PRIVATE); }
    boolean activa() { return p.getBoolean("activa",false); }
    void activar(boolean activa) { p.edit().putBoolean("activa",activa).apply(); }
    boolean tieneDeshacer() { return p.contains("anterior"); }
    Map<String,String> reglas() {
        Map<String,String> resultado=new LinkedHashMap<>();
        try {
            JSONObject datos=new JSONObject(p.getString("reglas","{}"));
            if(datos.length()>20) return resultado;
            Iterator<String> claves=datos.keys();
            while(claves.hasNext()) {
                String k=claves.next();
                resultado.put(CorreccionLiteral.nombre(k),CorreccionLiteral.nombre(datos.getString(k)));
            }
        } catch (org.json.JSONException|IllegalArgumentException ex) { resultado.clear(); }
        return resultado;
    }
    void guardar(Map<String,String> reglas) {
        p.edit().putString("anterior",p.getString("reglas","{}")).putString("reglas",new JSONObject(reglas).toString()).apply();
    }
    void deshacer() {
        if(tieneDeshacer()) p.edit().putString("reglas",p.getString("anterior","{}")).remove("anterior").apply();
    }
}
