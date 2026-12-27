package co.registro.movimientos;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class CorreccionLiteral {
    private static final Pattern NOMBRE=Pattern.compile("[\\p{L}]{2,}(?: [\\p{L}]+){0,4}");
    private static final Pattern TIPO=Pattern.compile("\\b(?:hoy|ayer|manana|mil|millon|millones|cop|usd|eur|pesos|euros|"
        +"dolares|lucas?|barras?|palos?|cero|un|una|uno|dos|tres|cuatro|cinco|seis|siete|ocho|nueve|diez|"
        +"once|doce|trece|catorce|quince|dieciseis|diecisiete|dieciocho|diecinueve|veinte|veinti\\w+|"
        +"treinta|cuarenta|cincuenta|sesenta|setenta|ochenta|noventa|cien|ciento|[a-z]+cientos|"
        +"gaste|gasta|pague|compre|ingreso|gasto|pase|recibi|transferi|traslade|desde|hacia)\\b");
    private CorreccionLiteral() {}
    static String nombre(String entrada) {
        String s=entrada.trim().replaceAll("\\s+"," ");
        if (s.length()>45||!NOMBRE.matcher(s).matches()||TIPO.matcher(Movimiento.normalizar(s)).find())
            throw new IllegalArgumentException("Usa un nombre breve sin fechas, cantidades ni verbos de pago.");
        return s;
    }
    static boolean conflicto(String original, Map<String,String> reglas) {
        String prueba=" "+Movimiento.normalizar(original)+" ";
        for (String regla:reglas.keySet()) {
            String existente=" "+Movimiento.normalizar(regla)+" ";
            if (prueba.contains(existente)||existente.contains(prueba)) return true;
        }
        return false;
    }
    static String proponer(String frase,Map<String,String> reglas,LocalDate hoy) {
        if(frase==null||frase.length()>500||reglas.isEmpty()||reglas.size()>20) return null;
        String alternativa=null;
        for (Map.Entry<String,String> regla:reglas.entrySet()) {
            Pattern p=Pattern.compile("(?iu)(\\b(?:en|para)\\s+)("+Pattern.quote(regla.getKey())+")(?=\\s*[.!]?\\s*$)");
            Matcher m=p.matcher(frase);
            if (!m.find()) continue;
            if (alternativa!=null) return null;
            alternativa=frase.substring(0,m.start(2))+regla.getValue()+frase.substring(m.end(2));
        }
        if(alternativa==null||alternativa.equals(frase)) return null;
        AsistenteMonai.Interpretacion a=AsistenteMonai.interpretar(frase,hoy), b=AsistenteMonai.interpretar(alternativa,hoy);
        if (a==null||b==null||a.tipo==AsistenteMonai.Tipo.TRANSFERENCIA||a.tipo!=b.tipo||a.montoCent!=b.montoCent
                ||!a.fecha.equals(b.fecha)||!Objects.equals(a.origen,b.origen)||!Objects.equals(a.destino,b.destino)) return null;
        return alternativa;
    }
}
