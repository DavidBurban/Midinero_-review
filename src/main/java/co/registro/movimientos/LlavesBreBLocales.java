package co.registro.movimientos;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Map;
import javax.crypto.KeyGenerator;
import javax.crypto.Mac;
import javax.crypto.SecretKey;

final class LlavesBreBLocales {
    private static final String PREF = "breb_vinculos_locales_v1";
    private static final String ALIAS = "mi_dinero_breb_local_v1";
    private static final String HMAC = "HmacSHA256";
    private static final String DIGITOS = "0123456789abcdef";
    static final int MAXIMO = 30;
    private LlavesBreBLocales() {}

    static final class Vinculo {
        final String token;
        final String cuenta;
        final String mascara;
        Vinculo(String token, String cuenta, String mascara) {
            this.token = token;
            this.cuenta = cuenta;
            this.mascara = mascara;
        }
    }

    private static SharedPreferences local(Context contexto) {
        return contexto.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    private static String token(String llave, boolean crear) {
        try {
            KeyStore almacen = KeyStore.getInstance("AndroidKeyStore");
            almacen.load(null);
            if (!almacen.containsAlias(ALIAS)) {
                if (!crear) return null;
                KeyGenerator generador = KeyGenerator.getInstance(HMAC, "AndroidKeyStore");
                generador.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_SIGN).build());
                generador.generateKey();
            }
            SecretKey clave = (SecretKey) almacen.getKey(ALIAS, null);
            Mac mac = Mac.getInstance(HMAC);
            mac.init(clave);
            byte[] huella = mac.doFinal(llave.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(64);
            for (byte b : huella) {
                hex.append(DIGITOS.charAt((b & 255) >> 4)).append(DIGITOS.charAt(b & 15));
            }
            return hex.toString();
        } catch (Exception error) {
            return null;
        }
    }

    private static Vinculo interpretar(String token, Object entrada) {
        if (!(entrada instanceof String) || !token.matches("[0-9a-f]{64}")) return null;
        String valor = (String) entrada;
        int sep = valor.indexOf('\n');
        if (sep < 1 || !valor.substring(sep + 1).matches("[a-z0-9]{2}")) return null;
        return new Vinculo(token, valor.substring(0, sep), "•••" + valor.substring(sep + 1));
    }

    static synchronized ArrayList<Vinculo> listar(Context contexto) {
        ArrayList<Vinculo> salida = new ArrayList<>();
        for (Map.Entry<String, ?> dato : local(contexto).getAll().entrySet()) {
            Vinculo vinculo = interpretar(dato.getKey(), dato.getValue());
            if (vinculo != null) salida.add(vinculo);
        }
        salida.sort(Comparator.comparing((Vinculo v) -> v.mascara).thenComparing(v -> v.cuenta));
        return salida;
    }

    static synchronized Vinculo buscar(Context contexto, String llaveNormalizada) {
        if (llaveNormalizada == null) return null;
        SharedPreferences datos = local(contexto);
        if (datos.getAll().isEmpty()) return null;
        String id = token(llaveNormalizada, false);
        return id == null ? null : interpretar(id, datos.getString(id, null));
    }

    enum Resultado { GUARDADO, LLAVE_INVALIDA, YA_VINCULADA, LIMITE, NO_DISPONIBLE }

    static synchronized Resultado guardar(Context contexto, String entrada, String cuenta) {
        String llave = BreBComprobante.normalizarLlave(entrada);
        if (llave == null) return Resultado.LLAVE_INVALIDA;
        if (cuenta == null || cuenta.isEmpty() || cuenta.contains("\n")) return Resultado.NO_DISPONIBLE;
        String identificador = token(llave, true);
        if (identificador == null) return Resultado.NO_DISPONIBLE;
        SharedPreferences datos = local(contexto);
        Vinculo previo = interpretar(identificador, datos.getString(identificador, null));
        if (previo != null) return previo.cuenta.equals(cuenta) ? Resultado.GUARDADO : Resultado.YA_VINCULADA;
        if (datos.getAll().size() >= MAXIMO) return Resultado.LIMITE;
        // Store a generic mask when the normalized key ends in punctuation.
        String fin = llave.length() < 5 ? "xx" : llave.substring(llave.length() - 2).toLowerCase(java.util.Locale.ROOT);
        if (!fin.matches("[a-z0-9]{2}")) fin = "xx";
        datos.edit().putString(identificador, cuenta + "\n" + fin).apply();
        return Resultado.GUARDADO;
    }

    static synchronized void eliminar(Context contexto, Vinculo vinculo) {
        local(contexto).edit().remove(vinculo.token).apply();
    }
}
