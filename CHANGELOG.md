# Historial de Mi Dinero

## Review 1.7.30 · código 49

### Añadido

- Asistente de configuración inicial de ocho etapas con indicador de progreso: bienvenida,
  conectividad, detección de avisos, ajustes restringidos de Android, dictado, estilo visual,
  privacidad y copias, y resumen. Las elecciones se guardan solo al pulsar «Finalizar».
- La bienvenida y la etapa de avisos explican que Mi Dinero no accede a la cuenta bancaria ni al
  dinero, no ve el saldo del banco y depende de las notificaciones: si una llega con error o no llega,
  el movimiento no aparece en Mi Dinero aunque sí esté en el banco.
- Guía de ajustes restringidos para APK (Android 13 o posterior) con el modelo y la versión del teléfono,
  botones para abrir la información de la app y el acceso a notificaciones, y estado del permiso al volver.
  Diferencia ajustes restringidos de Google Play Protect.
- **Ajustes → Asistente de configuración** permite volver a verlo sin borrar datos.

### Modificado / Mejorado

- Sin conexión queda como opción predeterminada del asistente.
- Los usuarios que ya configuraron Review no repiten el asistente.
- El aviso de detección y la elección de conexión de la primera apertura pasan al asistente.

### Pendiente de la lista 1.7.30

- Modelo de voz en español incluido en el APK (Vosk o Whisper), centralizar solicitudes de red,
  TRM, salario mínimo, auxilio de transporte e inflación, ampliar el catálogo de entidades,
  copias cifradas con contraseña, biometría y rotación automática de temas.
- Rutas específicas por marca de teléfono: sin verificar en equipos reales, no se incluyen.
- Esta versión no se ha compilado ni probado en un teléfono.

## Review 1.7.25 · código 48

### Añadido

- Elección de uso con conexión o sin conexión al abrir Review y en Ajustes.
- Con conexión, búsqueda de versiones nuevas y consulta de la UVT oficial.
  **Buscar ahora** comprueba ambas fuentes a petición de la persona.

### Modificado / Mejorado

- SQLite 19 incorpora una tabla para las UVT oficiales consultadas. La
  comprobación conserva las vigencias cerradas, los cálculos históricos
  y la prioridad de los valores configurados manualmente.
- El canal de versiones y la DIAN se consultan por separado. Si falla una
  consulta, la otra puede completarse y el registro sigue disponible.

### Eliminado / Reemplazado

- La opción de abrir el canal desde Ajustes se reemplaza por un control
  de conexión. En modo sin conexión quedan desactivadas las consultas.

## Review 1.7.24 · código 47

### Añadido

- Catálogo de categorías de ingresos y gastos, organizado por grupos, con
  búsqueda por nombre o grupo en los cuatro temas.
- Adelantos de sueldo y sus devoluciones, rendimientos, salario, cobros de
  notificaciones bancarias y cuatro categorías para préstamos y abonos.

### Modificado / Mejorado

- La migración SQLite 18 conserva los nombres e identificadores de las
  categorías anteriores y agrega solo las categorías necesarias.
- Los avisos y el asistente sugieren categorías para frases explícitas,
  como «Le presté 50 mil» o «Me adelantaron el sueldo».

## Review 1.7.23 · código 46

### Añadido

- Dictado sin conexión opcional en el formulario rápido y el asistente.
  Requiere Android 12 o posterior con motor local. Prioriza el español de
  Colombia y usa otro modelo local de español cuando está instalado y
  el sistema permite consultar sus idiomas.
- El dictado llena el campo editable para revisar el texto antes de enviar.
  Está apagado de fábrica. El permiso del micrófono se pide al pulsarlo.
- Configuración inicial de Review con Efectivo como única cuenta y elección
  opcional del banco o billetera. La lectura requiere aceptación en la app
  y el permiso de notificaciones de Android.

### Modificado / Mejorado

- La sesión de dictado se cierra al salir de la pantalla o al pasar a otra
  aplicación. La base SQLite conserva la versión 17 y los registros de
  instalaciones anteriores.
- Review reserva los avisos automáticos para las entidades con cuentas
  activas y deja las sugerencias por revisar. Las importaciones manuales
  siguen disponibles.
- Review funciona sin permiso de Internet. Las actualizaciones se consultan
  desde el navegador por iniciativa del usuario.

## Review 1.7.22 · código 45

### Añadido

- Listas locales para seleccionar movimientos de distintos meses, organizarlos
  y consultar ingresos y gastos confirmados por moneda.
- CSV con los movimientos de una sola lista y respaldo SQLite 17 con las
  relaciones entre listas y movimientos.

### Modificado / Mejorado

- Al fusionar duplicados, el registro conservado reúne las listas de ambos.
  Eliminar una lista conserva los movimientos y sus importes en Actividad.

## Review 1.7.21 · código 44

### Añadido

- Presupuestos semanales (lunes a domingo), quincenales (1–15 y 16–fin de mes),
  mensuales y anuales. Los límites recurrentes pueden llevar el saldo positivo
  al siguiente periodo.
- Navegación entre fechas y avisos por categoría y periodo al confirmar gastos.
  Las reglas nuevas quedan en SQLite 16 y se llevan en los respaldos.

### Modificado / Mejorado

- Los límites mensuales existentes se conservan como límites de un solo mes y
  prevalecen ese mes. Se pueden convertir en recurrentes al editarlos. Los
  widgets y el cálculo mensual del disponible consultan el presupuesto mensual.
- Cada cadencia controla los mismos gastos por separado. Solo cuentan gastos
  confirmados en COP. Las transferencias, las conciliaciones y los movimientos
  eliminados quedan fuera del cálculo.

## Review 1.7.20 · código 43

### Añadido

- Cuatro apariencias en Review: Clásica Verde, Azul Liquid Glass, Verde Liquid
  Glass y Roja Liquid Glass. La elección anterior de Verde o Azul se conserva.
- Acceso directo a Presupuestos desde la barra inferior de los temas Liquid
  Glass, disponible junto con Inicio, Cuentas, Reportes y Ajustes.
- Reglas para ingresos y gastos recurrentes desde Herramientas o desde un
  movimiento. Se puede elegir frecuencia, fecha final, pausa y confirmación
  automática al vencimiento. Android revisa las reglas localmente.
- SQLite 15 guarda cada fecha generada una sola vez y admite respaldos previos.

### Modificado / Mejorado

- Píldoras, controles redondos y transiciones más suaves. El movimiento respeta
  la configuración de animaciones de Android.
- Las fechas atrasadas quedan pendientes. Se omiten las fechas de meses
  cerrados y se conservan las etiquetas del movimiento de origen en cada nuevo
  registro. Las recurrencias se registran en Mi Dinero. Los pagos se hacen en
  la entidad financiera.

## Review 1.7.15 · código 41

### Añadido

- Etiquetas reutilizables en el detalle del movimiento, administración desde
  Herramientas, búsqueda por nombre y filtro exacto con `#`.
- Importación y exportación de etiquetas por CSV. Los respaldos SQLite 14
  conservan sus relaciones y migran los datos anteriores.

## Review 1.7.14 · código 40

### Añadido

- Importación CSV con selección de columnas, vista previa y asignación opcional
  de una cuenta existente. Los movimientos repetidos y los meses cerrados
  conservan sus registros.
- Cuatro widgets de Android para balance, gastos por categoría, presupuesto y
  límites. Consultan los datos locales y aplican los ajustes de privacidad visual.

## Review 1.7.13 · código 39

### Añadido

- **Apoya este proyecto** muestra los aportes voluntarios por llave Bre-B de dale! y cuenta de ahorros Bancolombia, con logotipos oficiales y confirmación visual al copiar.
- Visor y guardado de los bytes originales del QR cuando se incluye `IMG_0553.png`.

## Review 1.7.12 · código 38

### Añadido

- Aportes voluntarios de monto libre por Bre-B en **Ajustes → Apoyar el proyecto**. La app muestra la llave de dale! del autor y permite copiarla para usarla en la entidad financiera.

## Review 1.7.11 · código 37

### Añadido

- Barra de navegación flotante en Inicio, Cuentas, Reportes y Ajustes del modo azul.
- Directorio SFC en pantalla completa, con búsqueda por palabras, tildes opcionales y todos los resultados.
- La información de la app muestra versión, código de compilación y paquete instalados.

### Modificado / Mejorado

- El acabado de cristal se dibuja como fondo de la fila del asistente. La portada conserva un área de desplazamiento visible y las sugerencias se muestran junto al balance.
- El cambio entre Verde y Azul aplica la apariencia en la misma actividad. La elección se guarda en la preferencia ya existente.
- El proceso de releases verifica y publica cada canal por separado. Review sube a 1.7.11 y Estable conserva su numeración 1.7.10.

### Eliminado / Reemplazado

- El diálogo de directorio con un máximo de 60 resultados se reemplazó por una lista de pantalla completa con filas reutilizables.

## Estable y Review 1.7.10 · código 36

### Añadido
- Titular opcional en cuentas y marca visible en su detalle. Cupos estimados de 350 UVT y 65 UVT independientes por titular.
- Migración SQLite 13 que conserva las filas existentes y registra el titular de cada débito confirmado para mantener su consumo histórico.
- Opción de compartir CSV mediante el selector de Android, junto con SQLite y PDF.

### Modificado / Mejorado
- Estable se consolida sobre la base compartida de Review y conserva su paquete. Ambas ediciones mantienen sus propios datos, ajustes y canales.
- Se mantienen las apariencias Clásica Verde y Azul Liquid Glass, el registro rápido local, el normalizador bancario y las vigencias UVT 2026 y 2027.
- La comprobación opcional de actualizaciones se hace al abrir la app. Permite saltar una versión, consultar solo Estable en Review o deshabilitar la comprobación.

### Eliminado / Reemplazado
- La comprobación periódica en segundo plano se reemplazó por la consulta al abrir la app.
- El análisis de recibos con IA externa se reemplazó por la lectura local de imágenes y texto.

## Review 1.7.9 · cierre de la serie 1.7 · código 35

### Añadido
- Equivalencias fonéticas y ortográficas para entidades colombianas. Ejemplos de registro con «15k en neki» y «30 mil por dabiplata».
- Chips de cuentas existentes cuando el registro rápido no identifica una sola cuenta.
- Catálogo agrupado, selector guiado de productos, control de cupo de crédito y acceso a la marca de 350 UVT desde la cuenta.

### Modificado / Mejorado
- Las compras con tarjeta de crédito quedan fuera de la estimación GMF. El producto y su vigencia se consideran en las sugerencias de cuenta.
- La edición de entidad y producto se ofrece para cuentas sin actividad. En las cuentas con historial se conserva la edición de naturaleza por vigencia.
- La comprobación silenciosa respeta el intervalo de seis horas y el ajuste de actualizaciones automáticas. Se preservan Estable 1.4, SQLite 12 y las vigencias UVT.

### Eliminado / Reemplazado
- El alta personalizada redirige las grafías conocidas a la entidad real. Las frases ambiguas dejan la cuenta sin asignar en la tarjeta de confirmación.

El siguiente ciclo documentado es [Review 2.0.0](HOJA-DE-RUTA.md).

## Review 1.7.8 · código 33

### Añadido
- Vigencia UVT 2027 de $55.673 COP según el proyecto DIAN del 25 de noviembre de 2026. Migración SQLite 12 para instalar o actualizar Review.

### Modificado / Mejorado
- La simulación usa el valor por fecha del movimiento. Para 2026 mantiene $52.374 COP y los valores configurados por año conservan prioridad.

### Eliminado / Reemplazado
- La vigencia 2027 tiene su propia referencia en lugar de reutilizar la de 2026 cuando falta un valor personalizado.

## Review 1.7.6 · código 32

### Añadido
- Búsqueda por motivo, comercio, cuenta y categoría con periodos rápidos y rango personalizado.
- Calendario completo en registro manual y confirmaciones, exportación mensual en PDF y selector nativo de Android para guardar o compartir PDF y SQLite.
- Fecha final inclusiva para compromisos mensuales recurrentes.

### Modificado / Mejorado
- El filtro espera 250 ms para actualizar solo la lista de resultados.
- Avisos de presupuesto al 80 % y al 100 % por categoría y mes. Aumentar el tope permite avisar de nuevo.
- Registro y consultas locales mediante teclado. Las consultas de actualización automáticas quedan como opción de Ajustes.

### Eliminado / Reemplazado
- Se retiró el micrófono y su permiso. La barra azul usa el envío del teclado y conserva recibos y registro manual.

## Review 1.7.5 · código 31

### Añadido
- Selector de experiencia al iniciar y en Ajustes, con opción para recordar. Ambas apariencias abren las mismas cuentas y movimientos.
- Experiencia azul con cristal zafiro, halos, barra flotante, chips, gestos sobre movimientos, animación de cifras y anillo interactivo en Reportes.
- Confirmación de varios movimientos en un guardado atómico y alcancías con objetivos, fechas y sugerencias de ahorro.
- Migración SQLite 11 aditiva y workflow de compilación, pruebas, firma y publicación.
- Fuente HTTPS por defecto y comprobación al abrir con intervalo de seis horas.

### Modificado / Mejorado
- La experiencia verde conserva la navegación familiar. El registro interpreta texto en ambas experiencias y reaprovecha cuentas y categorías de confirmaciones anteriores.
- El canal público se diseña como un repositorio de distribución separado del código privado.

### Eliminado / Reemplazado
- La URL de ejemplo de Review se reemplazó por el nombre reservado para el canal público.

## Review 1.7.0 · código 30

### Añadido
- Registro rápido en lenguaje natural, consultas locales, disponible diario, dictado según Android y OCR en español para imágenes o la primera página de un PDF.
- Análisis externo opcional de comprobantes con clave personal protegida por Android Keystore.

### Modificado / Mejorado
- El asistente reutiliza cuentas, alias y categorías previas. Continúa usando SQLite 10.

### Eliminado / Reemplazado
- Sin retiros de funciones documentados.

## Review 1.6.3

### Añadido
- Directorio SFC, perfil de mayor de edad, reglas por entidad y conversión de la naturaleza de cuentas con vigencia.

### Modificado / Mejorado
- Estimación de 65 o 350 UVT y alerta de 85 % en cuentas ordinarias. SQLite 10.

### Eliminado / Reemplazado
- Sin retiros de funciones documentados.

## Review 1.6.2

### Añadido
- Naturaleza de cuentas, topes de bajo monto, cupo mensual y proyección al guardar.

### Modificado / Mejorado
- Se separaron las estimaciones de 65 y 350 UVT y se añadió SQLite 9.

### Eliminado / Reemplazado
- Se dejó de aplicar el mismo criterio de exención a productos de bajo monto y ordinarios.

## Review 1.6.1

### Añadido
- Prioridad, límite de cuenta, conciliación, arqueo, referencias, historial por cuenta, cierre mensual y comparación de comercios.

### Modificado / Mejorado
- Los ajustes de conciliación afectan el saldo y quedan fuera de presupuestos y GMF. SQLite 8.

### Eliminado / Reemplazado
- Sin retiros de funciones documentados.

## Review 1.6.0

### Añadido
- Favoritas, registro rápido, saldos de apertura, bolsillos y consulta del avance de 350 UVT.

### Modificado / Mejorado
- Mejores sugerencias de cuenta y totales por moneda. SQLite 7.

### Eliminado / Reemplazado
- Sin retiros de funciones documentados.

## Review 1.5.9

### Añadido
- Consignación desde efectivo y registro separado de comisiones.

### Modificado / Mejorado
- Las recargas a cuentas propias se reflejan como traslados.

### Eliminado / Reemplazado
- Sin retiros de funciones documentados.

## Review 1.5.8

### Añadido
- Catálogo de entidades, monedas, selector fiscal de cuentas y UVT por año.

### Modificado / Mejorado
- CSV con moneda e importe original y SQLite 6.

### Eliminado / Reemplazado
- Los totales de moneda única dieron paso a totales por moneda.

## Review 1.5.7

### Añadido
- Portada con desglose de ingresos, gastos y categorías, y registro desde el botón central.

### Modificado / Mejorado
- El registro empieza con monto, tipo y fecha en una pantalla propia.

### Eliminado / Reemplazado
- Se reorganizaron los accesos de la portada anterior.

## Review 1.5.6

### Añadido
- Pantalla de Herramientas, distribución de gastos y reporte mensual accesible desde Inicio.

### Modificado / Mejorado
- El acceso de registro queda visible durante el desplazamiento y el modo discreto oculta el desglose.

### Eliminado / Reemplazado
- Sin retiros de funciones documentados.

## Review 1.5.5.2

### Añadido
- Pantallas de lectura para ajustes, detalles, movimientos y compromisos.

### Modificado / Mejorado
- Navegación con flecha y Atrás de Android.

### Eliminado / Reemplazado
- Esas fichas dejaron de mostrarse como ventanas superpuestas.

## Review 1.5.5.1

### Añadido
- Barra inferior con Inicio, Fondos, Reportes y Ajustes, y transición de opacidad.

### Modificado / Mejorado
- El selector mensual y los controles de privacidad se acercaron al balance.

### Eliminado / Reemplazado
- Se reorganizaron los accesos de la portada anterior.

## Review 1.5

### Añadido
- Alias de avisos, sugerencias y fusión de duplicados, presupuestos y vista previa de restauración.

### Modificado / Mejorado
- Superficies de cristal adaptadas al tema de Android. SQLite 5 admite el respaldo de SQLite 4.

### Eliminado / Reemplazado
- La restauración directa dio paso a una vista previa con confirmación.

## Estable 1.4 · código 16

### Añadido
- Atajos del ícono, calculadora, fechas rápidas, duplicación, registro continuo, avisos compartidos y controles de privacidad visual.

### Modificado / Mejorado
- La edición Estable se conserva en una instantánea propia con SQLite 4.

### Eliminado / Reemplazado
- Sin retiros de funciones documentados.
