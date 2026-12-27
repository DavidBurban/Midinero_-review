package co.registro.movimientos;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.concurrent.TimeUnit;

final class IdentidadFecha {
    private static final ZoneId BOGOTA=ZoneId.of("America/Bogota");
    private static final long TOLERANCIA=TimeUnit.MINUTES.toMillis(15);
    private static final long MAX_DESCONECTADO=TimeUnit.DAYS.toMillis(7);
    final long reloj, monotono, arranque;
    final boolean pausado;
    IdentidadFecha(long reloj,long monotono,long arranque,boolean pausado) {
        this.reloj=reloj; this.monotono=monotono; this.arranque=arranque; this.pausado=pausado;
    }
    static LocalDate dia(long ms) { return Instant.ofEpochMilli(ms).atZone(BOGOTA).toLocalDate(); }
    static boolean requiereConfirmacion(IdentidadFecha antes, IdentidadFecha ahora) {
        if (ahora.reloj < 0 || ahora.monotono < 0) return true;
        if (antes == null) return false;
        if (antes.pausado || ahora.reloj < antes.reloj || dia(ahora.reloj).isBefore(dia(antes.reloj))) return true;
        long diferencia=ahora.reloj-antes.reloj;
        boolean mismo=ahora.monotono>=antes.monotono
            && (antes.arranque<0 || ahora.arranque<0 || antes.arranque==ahora.arranque);
        if (!mismo) return diferencia>MAX_DESCONECTADO;
        long esperado=ahora.monotono-antes.monotono;
        if (Math.abs(diferencia-esperado)>TOLERANCIA) return true;
        long previsto=antes.reloj+esperado;
        // Una discrepancia de fecha no depende de la zona horaria elegida por el teléfono.
        return !dia(previsto).equals(dia(ahora.reloj)) && Math.abs(diferencia-esperado)>1000L;
    }
    static IdentidadFecha leer(String texto) {
        if (texto==null||texto.isEmpty()) return null;
        String[] partes=texto.split(":");
        if (partes.length!=4) throw new IllegalArgumentException();
        return new IdentidadFecha(Long.parseLong(partes[0]),Long.parseLong(partes[1]),Long.parseLong(partes[2]),
            "1".equals(partes[3]));
    }
    String guardar(boolean pausa) { return reloj+":"+monotono+":"+arranque+":"+(pausa?1:0); }
}
