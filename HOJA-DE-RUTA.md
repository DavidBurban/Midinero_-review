# Mi Dinero | Hoja de ruta de las 100 mejoras

Los números corresponden a la lista de ideas del proyecto. Cada grupo futuro
es una cola de trabajo por prioridad. Las entregas de un mismo ciclo pueden
escalonarse en actualizaciones pequeñas. El primer paquete se publica en
Review y se promueve a Estable tras verificarlo en Android.

| Ciclo | Paquetes de trabajo | Ideas |
|---|---|---|
| 1.4 | Registro rápido: atajos, calculadora, duplicar, fechas rápidas y registro consecutivo. | 2, 3, 6, 7, 8 |
| 1.4 | Avisos: compartir texto y ver hora de registro del aviso. | 15, 19 |
| 1.4 | Privacidad y confirmación: ocultar montos al consultar, bloqueo de capturas y respuesta háptica. | 73, 74, 89 |
| 1.4 | Carpeta semanal para SQLite. Disponible desde 1.2 y conservada en este paquete. | 92 |
| 1.5 | Registro rápido: widgets, plantillas, sugerencias locales y separadores al escribir. | 1, 4, 5, 83 |
| 1.5 | Bandeja y calidad de avisos: alias, sugerencias de duplicados, últimos dígitos, ignorados, cuotas, lote y campos detectados. | 11, 12, 13, 14, 16, 17, 18, 20 |
| 1.5 | Presupuestos básicos y cuentas: límites mensuales, presupuesto diario, gastos hormiga, alerta, comparativa, saldo inicial, arqueo, archivo y orden. | 21, 22, 23, 25, 29, 31, 32, 39, 40 |
| 1.5 | Recordatorios de compromisos y creación de gasto al confirmar pago. | 42, 44 |
| 1.5 | Búsqueda, filtros, ranking, papelera, salud de la base y mejoras de interfaz. | 61, 62, 64, 76, 78, 84, 85, 88 |
| 1.5 | Vista previa y lectura de respaldos, CSV filtrado, fusión explícita, permisos y novedades. | 94, 95, 96, 97, 99, 100 |
| 1.6 | Presupuesto avanzado, etiquetas y división de compras. | 24, 26, 27, 28, 30 |
| 1.6 | Tarjetas, bolsillos y 4×1000, después de validar el tratamiento fiscal. | 33, 34, 35, 36, 37, 38 |
| 1.6 | Deudas, calendario, recurrencias, dinero libre, división de cobros y cambios en compromisos. | 41, 43, 45, 46, 47, 48, 49, 50 |
| 1.6 | Metas, proyecciones, fondo de emergencia y liquidez. | 51, 52, 53, 56, 57, 59, 60 |
| 1.6 | Reportes diarios, anuales y de ahorro, protección de acceso, navegación y cierre mensual. | 63, 65, 66, 67, 68, 70, 71, 72, 80, 81, 82, 86, 87, 90 |
| 2.0 | Voz local, recibos, patrimonio histórico y en divisas, PDF y auditoría. | 9, 10, 54, 55, 58, 69, 77 |
| 2.0 | Portabilidad ampliada: cifrado, archivo anual, importación externa, retención optativa y catálogos. | 75, 79, 91, 93, 98 |

## Decisiones de arquitectura

- Mantener Java nativo, el repositorio SQLite local, COP y América/Bogotá.
  El lector de avisos y el motor fiscal quedan como componentes separados.
- La 1.4 no necesita cambios de esquema. Conserva application_id 0x4D4D3038,
  user_version 4 y las migraciones 001 a 004. El archivo Estable 1.3 queda
  como instantánea congelada. La compilación de este árbol es Review 1.4.
- Cuando una función requiera columnas o tablas, crear 005 en adelante
  como migraciones aditivas. Probar instalación limpia, actualización desde
  cada versión soportada, copia/restauración y conservación de snapshots.
  Un respaldo de esquema nuevo requiere una app que lo entienda. Mantener
  respaldos preactualización y CSV para consulta independiente.
- La fusión automática queda fuera de los primeros cambios de avisos.
  Usar candidatos y confirmación para evitar fusionar dos pagos iguales.
- Las alertas 4×1000 requieren reglas vigentes y acumulados fiables. El
  registro local puede omitir débitos externos al historial.
- La retención se diseñará con activación explícita y previsualización de
  los archivos que afectaría. Las copias semanales actuales se conservan.

## Prueba rápida de 1.4

1. Mantén presionado Mi Dinero Review y elige Nuevo gasto o Nuevo ingreso.
2. Introduce 12000 + 3500 y elige Ayer. Confirma que se previsualizan $15.500.
3. Marca Seguir anotando y verifica que aparezca el siguiente formulario.
4. En un gasto existente, toca Duplicar para hoy y comprueba que el original
   siga igual. Cancelar la copia no guarda otro movimiento.
5. Comparte un aviso de texto hacia Review. Revisa antes de guardar.
6. Prueba Ocultar montos y el bloqueo de capturas en Ajustes. El modo discreto
   enmascara importes que se consultan. La edición y las exportaciones
   conservan los valores. El bloqueo de capturas aplica a la app y sus diálogos.
