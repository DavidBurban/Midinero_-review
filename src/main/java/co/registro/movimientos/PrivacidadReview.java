package co.registro.movimientos;

/** Informaciones de privacidad de la edición independiente, consistentes con sus flujos reales. */
final class PrivacidadReview {
    static final int REVISION_AVISOS = 2;
    static final int REVISION_POLITICA = 3;
    static final String ENCABEZADO =
        "Política de privacidad de Mi Dinero Review, revisión 3 (27 de diciembre de 2026). "
        + "Desarrollador: Cristian David Burbano Sevillano. Esta política explica el manejo de información de la edición independiente. "
        + "Leerla no autoriza permisos ni el uso de servicios opcionales; cada autorización se solicita de forma separada.";
    static final String AVISOS =
        "Si lo autorizas, Android concede acceso al título y texto de notificaciones de otras aplicaciones, incluso mientras Mi Dinero no está abierta. "
        + "Mi Dinero examina avisos de bancos registrados y posibles avisos financieros recibidos por SMS o Gmail. "
        + "El texto se analiza en el dispositivo; se descartan los avisos no reconocidos y códigos de verificación detectados. "
        + "De las transacciones compatibles se guardan localmente datos como importe, entidad, fecha, comercio reconocido y una clave para evitar duplicados, como movimientos pendientes de revisar. "
        + "No se envía la notificación ni el movimiento a nuestros servidores. No se solicitan claves bancarias ni se realizan transferencias. "
        + "Es opcional: puedes rechazarlo o desactivarlo después en Ajustes de Mi Dinero y en Android; el registro manual sigue funcionando.";
    static final String RED =
        "Sin conexión: el registro manual, las detecciones de avisos autorizadas y el dictado con modelo previamente instalado funcionan localmente; no se consultan los indicadores oficiales. "
        + "Con conexión: puedes solicitar consultas HTTPS a DIAN, DANE y datos.gov.co; estas fuentes reciben la petición y pueden conocer tu dirección IP, no tus movimientos. "
        + "La edición independiente no consulta actualizaciones de otras ramas. El modo no controla el tráfico de otras aplicaciones.";
    static final String VOZ_LOCAL =
        "Modelo español Vosk: descarga opcional de aproximadamente 39 MB desde alphacephei.com cuando pulsas Descargar y autorizas; el proveedor puede conocer tu dirección IP. "
        + "Mi Dinero comprueba el tamaño y SHA-256 del archivo. El modelo instalado reconoce el audio dentro del teléfono sin necesitar internet y no lo envía desde ese motor. "
        + "Solo se usa el micrófono al dictar y el texto reconocido se propone para revisión. Puedes registrar todo a mano.";
    static final String VOZ_ANDROID =
        "El reconocimiento de Android es otra opción, requiere conexión activada y autorización aparte. Se prioriza el motor del dispositivo si está disponible; "
        + "si no, el proveedor del sistema puede recibir audio o transcripciones, incluso datos financieros que menciones. "
        + "Su tratamiento depende del proveedor y sus políticas; Mi Dinero no controla esa transmisión. Puedes cambiar a Vosk o desactivar el dictado.";
    static final String RESPALDOS =
        "Tus registros se guardan en el teléfono; no hay inicio de sesión ni sincronización financiera con Mi Dinero. "
        + "Un respaldo MDC exportado se cifra con contraseña. El CSV no tiene ese cifrado. El JSON opcional de intercambio Android–Apple tampoco; el JSON puede incluir nombres de titulares, cuentas, montos y conceptos. Solo tú decides dónde guardarlos o compartirlos; "
        + "el proveedor de almacenamiento o aplicación que elijas puede usar internet. Eliminar datos de la aplicación desde Android o desinstalarla borra sus datos locales; "
        + "las copias que exportaste se deben eliminar por separado si deseas borrarlas. Antes de borrar, comprueba si necesitas conservar una copia.";
    static final String NEGOCIO =
        "Si registras comprobantes internos de negocio, se guardan localmente los nombres de clientes que escribas, productos o servicios, cantidades, importes y sus vínculos de ingreso e inventario. "
        + "No se solicitan documentos de identidad ni claves; no introduzcas información innecesaria. Se incluyen en el respaldo local cifrado. "
        + "No se envían automáticamente; si compartes un comprobante, tú eliges la aplicación y el destinatario.";
    private PrivacidadReview() {}
    static boolean consentimientoVigente(boolean aceptado, int revision) {
        return aceptado && revision == REVISION_AVISOS;
    }
}
