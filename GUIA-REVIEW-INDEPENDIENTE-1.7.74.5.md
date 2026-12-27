# Intercambio de cuentas y movimientos Android ↔ Apple (v1)

Review 1.7.74.5 · compilación 87 · mismo identificador independiente: co.registro.movimientos.prueba.independiente.

El JSON de intercambio v1 no está cifrado ni es un respaldo completo. Solo se permite el intercambio de cuentas COP compatibles (efectivo, ahorros, corriente, depósitos bajo/ordinario o sin definir) y movimientos con cuentas asignadas. Monedas distintas, tarjetas de crédito, tipos incompatibles, movimientos sin cuenta o anteriores al saldo inicial impiden exportar/importar para evitar omisiones silenciosas. No confundir fecha civil con hora exacta. No incluye fotos, vínculos de negocio, datos fiscales, deudas, presupuestos, compromisos, ni historial de eliminados. Conserva tu MDC cifrado.

La importación Android presenta vista previa, confirma únicamente registros nuevos, omite duplicados exactamente iguales y cancela toda la operación si hay conflictos o cierres contables. No reemplaza cuentas ni movimientos. Sin prueba de instalación física en esta compilación; fixture sintético compartido en database/tests/fixtures/intercambio-v1.json.

Java 17 y SDK API 35, Gradle wrapper 8.9:
`./gradlew -PpruebasIndependientes=true assembleReviewRelease lintReviewRelease`
