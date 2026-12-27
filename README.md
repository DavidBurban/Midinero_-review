# Mi Dinero Review

Aplicación Android de registro y planificación financiera personal y de negocios, para Android 10 o posterior. Esta edición **Review es una versión de pruebas**; la edición Estable utiliza un identificador y una firma independientes.

## Descarga actual

| Versión | Compilación | Estado |
|---|---:|---|
| **[1.7.75.5 Review](https://github.com/DavidBurban/Midinero_-review/releases/tag/v1.7.75.5-review)** | 89 | **APK firmada disponible (última)** |
| [1.7.74.5 Review](https://github.com/DavidBurban/Midinero_-review/releases/tag/v1.7.74.5-review) | 87 | APK firmada, versión anterior |
| [1.7.74 Review](https://github.com/DavidBurban/Midinero_-review/releases/tag/v1.7.74-review) | 86 | APK firmada, versión anterior |
| [1.7.72.5 Review](https://github.com/DavidBurban/Midinero_-review/releases/tag/v1.7.72.5-review) | 83 | APK firmada, versión anterior |

**[Descargar APK firmada 1.7.75.5](https://github.com/DavidBurban/Midinero_-review/releases/download/v1.7.75.5-review/Mi.Dinero.Review.1.7.75.5.-.FIRMADA.apk)**

Si ya tienes Review 1.7.71.5 (81) u otra versión compatible firmada con el mismo certificado, realiza primero un respaldo MDC y luego instala la APK como actualización, sin desinstalar ni borrar tus datos. No utilices la APK Review para actualizar Estable. Identificador Review: `co.registro.movimientos.prueba.independiente`.

## Novedades de Review

- Privacidad: explicación de permisos, datos y modo de conexión.
- Calculadora de comisiones, descuentos, costo, margen y precio objetivo.
- Comprobantes internos de venta de productos o servicios; cobros completos y parciales, vinculación con movimientos existentes y registro de ingresos sin duplicados.
- **En 1.7.74.5:** intercambio Android ↔ Apple de cuentas compatibles en COP y movimientos, con vista previa, detección de duplicados y rechazo de conflictos. No es respaldo completo: no incluye tarjetas de crédito ni USD. El JSON no está cifrado. No es facturación electrónica fiscal ni conexión bancaria.

- **En 1.7.75.5 (89):** exportación selectiva de cuentas compatibles con recuento de exclusiones, transferencias completas o excluidas, y comparación de saldos locales y reconstruidos en el archivo; movimientos pendientes y futuros no alteran el saldo confirmado. No es verificación bancaria ni respaldo completo.

## Código y verificación

- [Código de 1.7.75.5 (89)](https://github.com/DavidBurban/Midinero_-review/tree/review/1.7.75.5-independiente)
- [Código de 1.7.74 (86)](https://github.com/DavidBurban/Midinero_-review/tree/review/1.7.74-independiente)
- [Código de 1.7.74.5 (87)](https://github.com/DavidBurban/Midinero_-review/tree/review/1.7.74.5-independiente)
- [Código de 1.7.72.5 (83)](https://github.com/DavidBurban/Midinero_-review/tree/review/1.7.72.5-independiente)

La rama `main` mantiene el historial anterior y esta portada. Consulta la rama de la versión específica para compilar su código con JDK 17 y SDK 35. No se incluyen llaves de firma. La APK 86 pasó compilación y lint, 133 pruebas Python, 44 programas Java, verificación de firma e integridad; no se ha probado la instalación física. La versión 87 pasó 136 pruebas Python, 45 Java y una transferencia de ida y vuelta con datos ficticios; su firma e integridad también se verificaron. La versión 89 pasó 141 pruebas Python, 48 programas Java y compilación/lint sin errores, incluyendo ida y vuelta selectiva Java↔Swift; firma original y contenido verificados. No se afirma compatibilidad completa con Google Play: quedan requisitos de bibliotecas nativas y SDK.

Consulta [todos los lanzamientos](https://github.com/DavidBurban/Midinero_-review/releases). El [README histórico](https://github.com/DavidBurban/Midinero_-review/blob/ecc9d6bc38c4c8a2849b26ae1894c48cd188b3f9/README.md) conserva documentación de versiones anteriores. Licencia MIT.
