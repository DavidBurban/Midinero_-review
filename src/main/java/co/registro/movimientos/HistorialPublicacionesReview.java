package co.registro.movimientos;

import java.util.List;

/** Catálogo local: solo Releases firmados y publicados confirmados al preparar esta compilación. */
final class HistorialPublicacionesReview {
    static final String AVISO = "Historial local de publicaciones verificadas al preparar esta versión. La compilación instalada aparece arriba; una versión no listada aún no tiene fecha de publicación confirmada aquí. Se prevén actualizaciones semanales, sin garantía de fecha. No consulta internet.";
    static final class Entrada {
        final String version, fecha, novedades;
        final int codigo;
        Entrada(String version, int codigo, String fecha, String novedades) {
            this.version=version; this.codigo=codigo; this.fecha=fecha; this.novedades=novedades;
        }
    }
    static final List<Entrada> PUBLICADAS = List.of(
        new Entrada("1.7.75.5",89,"27/12/2026","Vista previa de saldo local y saldo reconstruible en exportación compatible, con diferencia exacta."),
        new Entrada("1.7.74.5",87,"27/12/2026","Intercambio de cuentas y movimientos COP compatibles con Apple; vista previa y protección contra duplicados."),
        new Entrada("1.7.74",86,"27/12/2026","Cobros parciales y abonos a comprobantes; un ingreso por cobro confirmado o vínculo con uno existente."),
        new Entrada("1.7.72.5",83,"27/12/2026","Privacidad explícita, permisos opcionales separados y controles locales de voz y avisos bancarios.")
    );
    private HistorialPublicacionesReview() {}
}
