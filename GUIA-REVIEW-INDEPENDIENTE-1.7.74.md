# Mi Dinero Review — edición independiente de pruebas

Versión: 1.7.74 · código 86 · paquete co.registro.movimientos.prueba.independiente.
No reemplaza el paquete Estable ni el Review antiguo; conserva el identificador de la edición independiente instalada.

Compila con Java 17, Gradle wrapper 8.9, Android SDK API 35 y Build Tools 34 o compatible (validado en la Mac con Build Tools 36).
`./gradlew -PpruebasIndependientes=true assembleReviewRelease lintReviewRelease`

No contiene una llave de firma. Los APK de esta edición requieren el certificado histórico para actualizar una instalación previa. Las pruebas locales no equivalen a probar un dispositivo real ni a revisión Google Play.
Los comprobantes de venta y servicio son documentos internos; no emiten factura electrónica DIAN, no verifican pagos con bancos y no transfieren dinero. El ingreso se registra solo tras confirmación de quien usa la app.
