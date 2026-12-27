package co.registro.movimientos;

final class SoporteSeguroDatos {
    private SoporteSeguroDatos() {}
    static String espacio(long bytes) {
        if(bytes<0) return "no disponible";
        if(bytes<100L*1024*1024) return "menos de 100 MiB";
        if(bytes<1024L*1024*1024) return "100 MiB a menos de 1 GiB";
        return "1 GiB o más";
    }
    static String diagnostico(String version,long compilacion,int api,long bytesLibres,int esquema,
            boolean sql,boolean voz,boolean correccion,boolean reloj) {
        String segura=version!=null&&version.matches("[0-9][0-9.A-Za-z-]{0,31}")?version:"no disponible";
        return "Mi Dinero · Diagnóstico local\nVersión: "+segura+" ("+compilacion+")\nAndroid API: "+api
            +"\nEspacio libre: "+espacio(bytesLibres)+"\nEsquema local: "+esquema
            +"\nCopia SQLite: "+estado(sql)+"\nDictado local: "+estado(voz)
            +"\nCorrecciones locales: "+estado(correccion)+"\nBloqueo por cambio de reloj: "+estado(reloj);
    }
    static String muestra(int caso) {
        switch(caso) {
            case 0: return "{\"laboratorio\":\"Mi Dinero — ejemplo ficticio\",\"caso\":\"migracion\",\"moneda\":\"COP\","
                +"\"cuentas\":[{\"id\":\"ejemplo-a\",\"etiqueta\":\"Billetera ficticia\",\"titular\":\"Persona ficticia A\"},"
                +"{\"id\":\"ejemplo-b\",\"etiqueta\":\"Banco ficticio\",\"titular\":\"Persona ficticia B\"}],"
                +"\"movimientos\":[{\"id\":\"ejemplo-1\",\"cuenta\":\"ejemplo-b\",\"fecha\":\"2001-01-02\","
                +"\"monto_cent\":210000,\"estado\":\"completo\"}],\"resultado_esperado\":\"conservar cuenta, titular y estado\"}";
            case 1: return "{\"laboratorio\":\"Mi Dinero — ejemplo ficticio\",\"caso\":\"recurrencia\","
                +"\"regla\":{\"id\":\"ejemplo-r\",\"frecuencia\":\"MENSUAL\",\"fecha\":\"2001-01-31\"},"
                +"\"actualizacion_fecha\":[\"2001-02-28\",\"2001-02-27\",\"2001-02-28\"],"
                +"\"resultado_esperado\":\"una ocurrencia por regla y fecha; conservar los movimientos anteriores\"}";
            case 2: return "{\"laboratorio\":\"Mi Dinero — ejemplo ficticio\",\"caso\":\"asistente\","
                +"\"texto\":\"Gasté quince mil pesos en Té Ficticio\",\"monto_cent_esperado\":1500000,\"moneda\":\"COP\","
                +"\"resultado_esperado\":\"vista previa editable sin guardar\"}";
            default: throw new IllegalArgumentException();
        }
    }
    private static String estado(boolean si) { return si?"sí":"no"; }
}
