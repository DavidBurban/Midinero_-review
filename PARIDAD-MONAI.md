# Paridad funcional de Mi Dinero con MonAi

Referencia inspeccionada: APK base de MonAi 1.10.0 (`app.getmonai.android`).
El manifiesto requiere Android 12L y APK adicionales de la tienda por
arquitectura y densidad. La comparación usa los flujos descritos en recursos y
subtítulos, los componentes declarados y las funciones verificables de Mi Dinero.
[MonAi en Google Play](https://play.google.com/store/apps/details?id=app.getmonai.android) · [Sitio oficial de MonAi](https://www.get-monai.app/)

## Continuidad para quien ya registra sus gastos

Mi Dinero Estable, Mi Dinero Review y MonAi tienen identificadores distintos.
Puedes tener las apps instaladas a la vez. Cada edición de Mi Dinero conserva su
base al instalar una actualización con su firma histórica. **Clásica** y
**Azul** abren la misma base de la edición elegida. Puedes cambiar de apariencia
en Ajustes.

- Si vienes de una Review anterior, instala la nueva Review como actualización.
- Si vienes de MonAi, exporta los movimientos a CSV y ábrelos en **Ajustes →
  Respaldo y exportación → Importar movimientos CSV**. Revisa las columnas, el
  formato de fecha y el sentido de los montos. Elige una cuenta existente para
  confirmar ingresos y gastos en la misma moneda o déjalos pendientes.
- Si cambias entre dos instalaciones de Mi Dinero, el respaldo SQLite es la
  opción que lleva cuentas, presupuestos y ajustes junto a los movimientos.
  La importación CSV agrega movimientos y categorías. La vista previa permite
  cancelar antes de aplicar cambios.

## Funciones observadas y estado

| Función | Mi Dinero Review |
|---|---|
| Registro rápido desde texto y formulario | Disponible con lenguaje local, varios movimientos por frase, cuentas, alias y categorías sugeridas. |
| Importación de avisos bancarios | Disponible con revisión, detección de duplicados y consentimiento explícito. Desde Review 1.7.23 solo se detectan avisos de las entidades con una cuenta activa. MonAi anuncia distintas automatizaciones según la plataforma. |
| Lectura de recibos | Mi Dinero admite texto y OCR local de imágenes o primera página de PDF. MonAi también anuncia el reenvío por correo. |
| Inicio con resumen y visualización por categorías | Disponible con balance, gastos, filtros y anillo de reportes. Review 1.7.24 separa el catálogo de ingresos y gastos y añade búsqueda por nombre o grupo. |
| Presupuesto por categoría y avisos de límite | Review 1.7.21 admite semanas, quincenas, meses y años por categoría, con avisos y arrastre opcional del saldo positivo en límites recurrentes. Los límites mensuales anteriores se conservan. |
| Consultas financieras | Consultas comunes en español y cálculos locales disponibles. Las preguntas abiertas sin patrones siguen pendientes. |
| Exportación e importación CSV | Exportación existente. Review 1.7.14 importa CSV con columnas configurables, vista previa, revisión de duplicados y protección de meses cerrados. La estructura exacta de un archivo exportado por MonAi se validará al recibir una muestra. |
| Widgets de resumen, categorías y presupuestos | Review 1.7.14 ofrece cuatro widgets que usan los datos de Mi Dinero en COP. Los de presupuestos usan el mes vigente. |
| Pagos repetitivos | Review 1.7.20 añade ingresos y gastos recurrentes con siete frecuencias, fecha final y pausa. La revisión se ejecuta localmente. Conserva los compromisos para el control independiente de cuotas. |
| Etiquetas y listas de movimientos | Review 1.7.15 añadió etiquetas. Review 1.7.22 añade listas locales con selección de movimientos existentes, totales por moneda y CSV por lista. |
| Divisas | Registro y saldos por moneda disponibles. Pendiente la conversión automática. |
| Dictado | Review 1.7.23 ofrece dictado opcional en Android 12 o posterior si el dispositivo tiene reconocimiento local e idioma español. El texto se puede revisar antes de enviarlo al asistente. El micrófono viene apagado y el teclado funciona desde Android 10. |
| Listas compartidas, WhatsApp, sincronización y Apple Pay | MonAi anuncia listas para parejas y grupos sincronizadas. Mi Dinero ofrece listas locales y permite compartir su CSV manualmente. WhatsApp y la sincronización requieren otro alcance. Apple Pay corresponde a la plataforma de Apple. |

## Importación de movimientos

El lector admite encabezados en español o inglés, separadores coma, punto y
coma o tabulación, campos entre comillas y archivos UTF-8. Permite elegir una
moneda de respaldo y el orden de día y mes en fechas con barras. Los CSV
propios conservan el identificador de movimiento. En archivos de terceros se
usa su identificador o el contenido de cada fila y su número de repetición
para evitar volver a registrar la misma exportación.

Los meses cerrados quedan protegidos. Los registros sin cuenta se pueden
completar en Actividad. Los movimientos importados conservan monto y moneda
y entran a los saldos al confirmarse. El CSV no aporta las reglas ni el
historial tributario necesarios para recrear un cálculo de GMF.
