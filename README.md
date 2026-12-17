# Mi Dinero

Proyecto Android en Java, SDK 35 y Android 10 o posterior. La base conserva
`mi-dinero.sqlite` y `application_id = 0x4D4D3038`. Review 1.7.32 usa
SQLite 20 y admite respaldos de versiones anteriores. La edición Estable 1.7.10
distribuida usa SQLite 13.
Estable migra desde SQLite 4 y Review desde SQLite 12. En una primera
apertura desde 0.7.1 se importa el registro anterior una sola vez.

La base de la fase 2 se reconstruyó desde el historial de desarrollo y el
texto adjunto. El icono vectorial reconstruido sustituye al PNG que ya no
estaba en el entorno. Los tres archivos de la 1.0 se integraron desde ese
texto. La restauración se valida antes de hacer un reemplazo atómico y se
coordina con los accesos al repositorio de la app.

## Compilar y probar

JDK 17 y Android SDK 35. Para compilar Review en Windows, sigue la
[guía paso a paso](GUIA-COMPILAR-WINDOWS.md). La APK de actualización debe
usar la misma clave que la aplicación Review instalada; la clave se entrega
por separado y nunca va dentro del ZIP de código.

Las pruebas de escritorio se ejecutan con:
python -m unittest discover -s database/tests -v

Para probar el analizador y el motor Java de forma independiente:
javac -d build/pruebas src/main/java/co/registro/movimientos/Movimiento.java src/main/java/co/registro/movimientos/Patrimonio.java src/main/java/co/registro/movimientos/fiscal/CalculadoraGmf.java database/tests/PruebaJava.java
java -cp build/pruebas co.registro.movimientos.PruebaJava

## Instalaciones

- MiDinero-1.0-sin-firma.apk tiene el identificador original
  co.registro.movimientos. Se puede firmar con la clave anterior para actualizar.
- MiDinero-1.0-prueba.apk tiene el identificador co.registro.movimientos.prueba
  y una firma de prueba distinta. Se instala junto a la app anterior y usa
  su propia base de datos. Usa solo movimientos ficticios en esta instalación.

## Verificación en el teléfono

1. Instala Mi Dinero (prueba) sin desinstalar tu Mi Dinero de siempre.
2. Crea un ingreso, un gasto y un borrador. Cambia de mes en la portada.
3. Abre el borrador, toca Completar y revisa que entre al Balance del mes.
4. Registra una transferencia de $100.000 con comisión de $400. Solo la
   comisión debe aumentar los gastos.
5. Abre Reportes y revisa las barras por categoría.
6. En Ajustes, guarda un respaldo SQLite y exporta un CSV. Usa el respaldo
   en la app de prueba para comprobar la restauración. Restaurar reemplaza
   los datos de esa instalación.

## Mis fondos (1.0.1)

Desde la portada o Ajustes, abre **Mis fondos** y anota el dinero personal y
los ahorros que tienes hoy. La sección de negocio aparece al marcar
**También manejo dinero de un negocio**. Si la desactivas, el saldo de negocio
queda guardado pero se omite del total visible hasta que lo actives de nuevo.
Los fondos anotados no se suman al balance mensual de movimientos. Se guardan
en SQLite y viajan en su respaldo completo.

## Compromisos (1.1)

Desde la portada puedes anotar un plan mensual sin fecha final o un
compromiso de cuotas fijas. Para un plan de 12 cuotas de $10.000 que empieza
en noviembre de 2026, el total es $120.000 y la última cuota cae en octubre
de 2027. Indica cuántas cuotas pagaste o marca cada una al pagar. Esto
actualiza el seguimiento del compromiso. Si quieres incluir el pago en
el balance del mes, regístralo como gasto en Actividad.

## Código abierto y apoyo

El código original de Mi Dinero se distribuye con licencia MIT.
En Review, abre **Ajustes → Apoya este proyecto**. Puedes aportar un monto
libre por Bre-B con la llave `@CDBS192` de dale! o transferir a la cuenta de
ahorros Bancolombia `07787614315`. En tu entidad, verifica que el destinatario
sea Cristian David Burbano Sevillano y elige el monto del aporte.

El visor y la opción de guardar el QR se habilitan al incorporar el PNG
original en `src/review/assets/donaciones/IMG_0553.png`. Guardar el QR copia el
archivo incluido íntegro al destino que elijas en el selector de Android.
Los logotipos proceden de los sitios oficiales de las entidades.
[dale!](https://www.dale.com.co/sites/default/files/Logo.svg) · [Bancolombia](https://www.bancolombia.com/wcm/connect/a67af2d6-c768-4f4f-a33b-fd58074f7ce9/logo-bancolombia-black.svg?MOD=AJPERES)

## Copia semanal (1.2)

En **Ajustes → Respaldo y portabilidad → Copia semanal automática**, elige
una carpeta local, por ejemplo una carpeta nueva en Documentos. Android
programará la primera copia y luego un trabajo semanal cuya hora puede variar.
La pantalla muestra la última copia y si el último intento falló. Usa
**Hacer copia ahora** antes de cambiar de versión. Las copias terminadas
tienen extensión .sqlite, incluyen todos los datos y no se borran al desactivar
la función. Los archivos se guardan en la carpeta elegida, fuera de los datos
privados de la instalación. Evita compartir copias que contengan tus datos.

La versión SQLite se mantiene en 4. Las ediciones 1.0, 1.0.1, 1.1 y 1.2
usan el mismo esquema. Una edición anterior puede abrir el respaldo con
**Restaurar respaldo SQLite**, aunque solo mostrará las funciones que trae.
La edición 0.7.1 no incluye el restaurador. El CSV sigue disponible para
consultar movimientos fuera de la app. Bajar de versión sobre el mismo
paquete depende del instalador y de la firma. Conserva una copia verificada
fuera de la app antes de cambiar de instalación.

## Ediciones independientes y actualizaciones (1.3)

Gradle tiene dos variantes, `estable` y `review`. Con JDK 17 y SDK 35,
`./gradlew assembleEstableRelease assembleReviewRelease` compila ambas.
Mi Dinero usa `co.registro.movimientos`. Mi Dinero Review conserva
`co.registro.movimientos.prueba` para actualizar la edición de prueba ya
instalada. Android mantiene una base, configuración y permisos por paquete.

En Review 1.7.32 se elige si usar la app con internet en la primera apertura.
La elección se cambia en **Ajustes → Conexión y actualizaciones**. Con conexión,
la app busca versiones al abrir, como máximo cada seis horas, y consulta la UVT
oficial una vez al día. También puedes pulsar **Buscar ahora**. Sin conexión,
se suspenden ambas consultas automáticas. Los datos financieros, el registro,
la lectura local de recibos y la creación de respaldos siguen disponibles en
ambos modos. La elección de conexión de Review es independiente de Estable.
En Estable se conserva **Ajustes → Actualizaciones**.

Publica el APK de cada edición con su firma histórica y después el JSON
correspondiente en el canal HTTPS público. Para actualizar Estable sobre
una instalación anterior se requiere su clave original. La instantánea 1.4
se conserva en `src/estable/congelado/` para comprobar la migración.

## Versiones actuales por canal

| Canal | Paquete | Versión | Código Android |
|---|---|---:|---:|
| Estable | `co.registro.movimientos` | 1.7.10 | 36 |
| Review | `co.registro.movimientos.prueba` | 1.7.32 | 52 |

Desde el detalle de una cuenta, usa **Titular de la cuenta** para distinguir
una cuenta propia de la de otra persona. Usa la misma etiqueta para las cuentas
del mismo titular. Si dejas el titular sin nombre, la cuenta tendrá su propio
cupo. La marca de 350 UVT y el acumulado de 65 UVT se calculan por titular.
El tope operativo de 210,50 UVT se mantiene por cuenta. Los débitos confirmados
conservan el titular con el que fueron registrados. El GMF es una estimación
sobre los movimientos anotados y usa la UVT vigente en la fecha del débito.

En **Respaldo y portabilidad**, guarda o comparte SQLite y CSV. El PDF mensual
se genera desde **Reportes**. Para enviarlos a Google Drive, selecciónalo en
el menú de Android. La subida la gestiona Drive cuando hay conexión.

## Cambios desde Estable 1.4

| Versiones | Cambios principales |
|---|---|
| 1.4 | Atajos del ícono, calculadora, fechas rápidas, duplicar, compartir avisos y controles de privacidad visual. |
| 1.5 a 1.5.9 | Presupuestos, fusión de avisos duplicados, navegación dedicada para Ajustes y Detalles, catálogo bancario, monedas y consignaciones desde efectivo. |
| 1.6 a 1.6.3 | Cuentas favoritas, saldos de apertura, bolsillos, conciliación, historial por cuenta y cálculo por naturaleza de cuenta. |
| 1.7.0 a 1.7.6 | Asistente local, lectura de recibos, apariencias Verde y Azul, alcancías, buscador por fechas y reportes PDF. Se retiró el micrófono en 1.7.6. |
| 1.7.8 y 1.7.9 | UVT 2027 por vigencia, normalización de nombres como «neki» y «dabiplata» y control de cupo de tarjetas. |
| 1.7.10 | Cupos de 4×1000 por titular, promoción del código compartido a Estable, migración SQLite 13 y envío de CSV con el menú de Android. |
| 1.7.11 Review | Portada azul corregida, navegación flotante en las cuatro secciones principales, cambio de apariencia en la misma actividad y directorio SFC a pantalla completa. |
| 1.7.12 Review | Donaciones voluntarias por llave Bre-B desde Ajustes. |
| 1.7.13 Review | Pantalla de apoyo con Dale! y Bancolombia, datos copiables y visor y guardado de QR al incorporar el PNG original. |
| 1.7.14 Review | Importación CSV con vista previa y cuatro widgets en Android. |
| 1.7.15 Review | Etiquetas de movimientos, administración, búsqueda y transporte mediante CSV y SQLite. |
| 1.7.20 Review | Cuatro apariencias, acceso directo a Presupuestos y recurrencias locales. |
| 1.7.21 Review | Presupuestos semanales, quincenales, mensuales y anuales con arrastre opcional. |
| 1.7.22 Review | Listas locales de movimientos con totales por moneda y CSV propio. |
| 1.7.23 Review | Configuración inicial, consentimiento para detectar avisos y dictado local opcional. |
| 1.7.24 Review | Catálogo de categorías por tipo de movimiento, grupos y búsqueda. |
| 1.7.25 Review | Selección de conexión, consulta de versiones y UVT oficial por vigencia. |

Consulta las versiones individuales en [CHANGELOG.md](CHANGELOG.md) y las
causas de la corrección de Review en [el informe de 1.7.11](INFORME-REVIEW-1.7.11.md).

## Traer movimientos y consultar desde la pantalla de inicio

En Review puedes traer un CSV de otra app desde **Ajustes → Respaldo y
exportación → Importar movimientos CSV**. La vista previa permite escoger
columnas y revisar las primeras filas. El CSV agrega movimientos a tu base.
Para trasladar cuentas, presupuestos y ajustes de Mi Dinero usa el respaldo
SQLite. Clásica y Azul muestran los mismos registros.

En el inicio de Android, mantén pulsado un espacio libre y abre **Widgets**
para añadir **Balance del mes**, **Gastos por categoría**, **Presupuesto del
mes** o **Límites por categoría**. Usan datos del mes en COP y respetan
**Ocultar montos** y **Bloquear capturas**.

En el detalle de un movimiento, toca **Añadir etiquetas** e ingresa nombres
como `viaje, reembolsable`. En Actividad, escribe `#viaje` para buscar una
etiqueta exacta. En **Herramientas → Etiquetas** puedes crear, renombrar y
eliminar etiquetas. El CSV incluye la columna `etiquetas` y las copias SQLite
guardan sus relaciones con los movimientos.

[Comparación de funciones con MonAi](PARIDAD-MONAI.md)

## Apariencia y directorio en Review

En **Ajustes → Apariencia y experiencia**, elige Clásica Verde o Liquid Glass Azul.
**Recordar mi elección** guarda la preferencia para el próximo arranque. Ambas
apariencias abren las mismas cuentas y movimientos. En Azul, la barra de navegación
flotante acompaña Inicio, Cuentas, Reportes y Ajustes. La portada mantiene el asistente,
la lectura de recibos y el registro manual al alcance del pulgar.

En **Ajustes → Directorio de entidades vigiladas**, busca por palabras de la razón
social, con o sin tildes. La lista abarca el directorio SFC incluido en la base local
y conserva la escritura original de cada entidad.

## Publicar Review en GitHub

1. Abre [New release](https://github.com/DavidBurban/Midinero_-review/releases/new) en el repositorio del proyecto.
2. Usa una etiqueta para la versión que publiques y titula la entrega con su número. Copia las notas desde el changelog.
3. Adjunta APK y ZIP como **Release assets** debajo de las notas; no pegues el APK en el editor de texto de GitHub.
4. Selecciona **Pre-release** y publica. La audiencia del repositorio privado determina quién puede descargar los archivos.

Comprueba la instalación en **Ajustes → Detalles de la app**. Review 1.7.32
debe mostrar compilación 52 y el paquete `co.registro.movimientos.prueba`.
Actualiza sobre la Review anterior con el APK firmado para conservar sus datos.
Estable 1.7.10 usa la compilación 36 y el paquete `co.registro.movimientos`.

El dictado offline de Review es opcional. En la bienvenida o en Ajustes, toca
**Descargar modelo de voz en español** (aprox. 39 MB) con internet. Al terminar,
la transcripción se procesa localmente y puede usarse en modo avión. Si omites
la descarga, el registro manual sigue disponible y la APK ocupa menos espacio.

Los avisos automáticos de nuevas versiones requieren que el índice de Review
esté disponible públicamente por HTTPS. La consulta de la UVT usa la DIAN
directamente y funciona de forma independiente.
[Repositorio de distribución](https://github.com/DavidBurban/MiDinero-actualizaciones)
En el workflow de GitHub selecciona el canal que vas a publicar. El flujo
verifica los metadatos y la firma del APK y comprueba la descarga pública antes
de actualizar el índice HTTPS de esa edición. Estable requiere su clave
histórica y la validación de la migración antes de distribuirla.

## Review 1.5

- La portada tiene superficies de cristal, tema claro u oscuro según Android,
  y barras transparentes. Android 12 o posterior puede aplicar desenfoque.
- En **Ajustes → Reglas de avisos**, configura palabras que sugieran cuenta
  y categoría. El aviso queda pendiente hasta que confirmes los datos.
- En **Revisar avisos**, compara posibles duplicados o confirma cuenta y
  categoría. Se sugieren avisos del mismo banco y día recibidos por canales
  distintos dentro de 20 minutos, con una diferencia de hasta el 1 % y un
  máximo de $500 COP. Al fusionar, eliges el registro que conservarás.
- En **Presupuestos**, fija un límite por categoría para el mes seleccionado.
  El avance solo usa gastos confirmados, incluidas comisiones registradas.
- Antes de restaurar una copia se muestran las fechas y cantidades y se
  revisa el esquema, la integridad y las llaves foráneas. La versión Review
  1.5 abre copias de esquema 4 y 5. Estable 1.4 requiere una copia del esquema 4.
- Estable conserva la instantánea 1.4 en `src/estable/congelado/`. Review
  compila `src/main/` y las migraciones de `database/migrations/`.
  Se pueden compilar por separado con `assembleEstableRelease` y
  `assembleReviewRelease`. Guarda una copia de esquema 4 si piensas volver
  a una instalación anterior.

Para probar 1.5 en Android, guarda una copia desde Review 1.4 y actualiza
sobre esa instalación. Comprueba tus movimientos, cambia el tema del
sistema, pega un aviso ficticio con una palabra de tus reglas, configura
un presupuesto pequeño y guarda un gasto que lo supere. Abre **Restaurar
respaldo**, selecciona la copia 1.4 y cancela en la vista previa para
comprobar que tus datos actuales siguen ahí.

## Portada de Review 1.5.5.1

La portada pone el balance y **Añadir movimiento** en primer plano. El
selector de mes y el icono para ocultar montos quedan dentro de la tarjeta
del balance. **Importar aviso**, **Revisar avisos**, **Presupuestos** y
**Compromisos** comparten un panel con espacios entre los accesos.

**Inicio**, **Fondos**, **Reportes** y **Ajustes** se abren desde la barra
inferior. La barra tiene su propio espacio fuera del contenido desplazable.
Los accesos se redistribuyen en pantallas estrechas o con texto grande.
Los cambios de mes y filtros usan una transición de opacidad sin animar
las posiciones de las filas. Se mantiene el esquema SQLite 5.

## Pantallas de lectura de Review 1.5.5.2

Ajustes, Detalles de la app y las fichas de movimientos y compromisos
se abren a pantalla completa. La flecha superior y Atrás de Android
regresan a la pantalla anterior. Las confirmaciones y formularios usan
una superficie opaca en ambos temas.

## Review 1.5.6

El botón **Añadir movimiento** queda visible al recorrer la actividad.
**Herramientas** reúne los avisos pendientes, los presupuestos y los
compromisos. El inicio muestra una distribución por categoría cuando
hay gastos confirmados y permite abrir el reporte mensual a pantalla
completa. El modo discreto también oculta esa distribución.

## Review 1.5.7

Inicio muestra el balance en grande, tarjetas separadas de ingresos y gastos,
y columnas de gasto por categoría. La barra inferior integra el botón **+**.
El registro desde ese botón abre el monto, el tipo y la fecha en una pantalla
propia y continúa con el flujo existente de cuentas y motivo.
Los accesos de importación y herramientas están junto a la marca.

## Review 1.5.8

En **Ajustes → Cuentas y categorías → Añadir cuenta**, elige la entidad y
el producto. **Otra entidad** permite registrar un banco o una billetera
propia. El catálogo incluye los 31 establecimientos bancarios del
listado de la SFC y entidades adicionales. La persona indica el producto
que tiene con la entidad. El listado se consultó el 13 de diciembre de 2026.

Una cuenta puede usar COP u otro código de 3 a 8 caracteres. Inicio y
Reportes muestran un saldo por moneda. Los presupuestos se calculan en
COP y los traslados requieren cuentas de la misma moneda. Cada importe
admite hasta dos decimales. El CSV incluye moneda e importe original.

En **4×1000 y UVT**, marca las cuentas a las que la entidad aplica el
beneficio de 350 UVT. La selección rige desde el día en que se guarda.
El simulador estima el impuesto con los retiros previos del mes que
compartan ese tope. Confirma con tu entidad qué retiros y productos
aplican y valida el criterio de exceso con un contador antes de publicar.

La Resolución DIAN 000238 de 2025 fijó la UVT de 2026 en $52.374 COP.
Al comenzar 2027 se habilita el registro de la UVT de ese año con la
referencia de la resolución correspondiente. Si el valor anual sigue
pendiente, el resultado queda **Por confirmar**. Los cálculos ya
guardados conservan su UVT y su tope.

SQLite 6 usa el mismo identificador de aplicación. Puedes importar
respaldos de esquemas 4 y 5 en esta edición. Un respaldo SQLite 6
requiere una edición que admita ese esquema.

- [Entidades vigiladas de la Superintendencia Financiera](https://www.datos.gov.co/Hacienda-y-Cr-dito-P-blico/Entidades-vigiladas-por-la-Superfinanciera/sr9n-792w)
- [Resolución DIAN 000238 de 2025](https://normograma.dian.gov.co/dian/compilacion/docs/resolucion_dian_0238_2025.htm)
- [Estatuto Tributario, artículos 879 y 881-1](https://normograma.dian.gov.co/dian/compilacion/docs/estatuto_tributario.htm)

## Review 1.5.9

Usa **+ → Consignar efectivo** para registrar una recarga en tiendas o
corresponsales. Escribe el monto acreditado y elige la billetera de efectivo
y la cuenta que recibió la recarga. Puedes anotar el punto, por ejemplo OXXO.
La consignación queda como un traslado propio. Si registras una comisión,
solo la comisión se suma a tus gastos.

## Review 1.6.0

- En **Cuentas**, abre una billetera y toca **Fijar como favorita**. Puedes
  fijar cinco. **+ → Guardar rápido** usa monto, categoría y cuenta, con la
  última cuenta de ese tipo o la primera favorita como sugerencia. En
  **Registro con detalles** puedes añadir motivo y registrar comisiones.
- En **Cuentas → Saldo de apertura**, anota lo que tenías al comienzo del
  día elegido. El saldo registrado suma movimientos confirmados desde
  entonces. Inicio suma saldos por moneda e incluye cuentas archivadas.
  **Fondos anotados manualmente** sigue disponible desde Cuentas.
- Para pasar dinero a otra cuenta, usa **+ → Transferencia** o
  **Consignar efectivo**. Una comisión registrada es un gasto independiente.
  Los bolsillos apartan parte del saldo y muestran cuánto queda libre.
- En **Ajustes → Cuentas y categorías → 4×1000 y UVT**, consulta el avance
  de 350 UVT en cuentas marcadas. El acumulado toma los débitos confirmados
  registrados durante la vigencia de la marca. Puedes usar el valor que
  indique tu entidad en el simulador. El impuesto mostrado es una estimación.
- Review usa SQLite 7 y puede restaurar copias de esquemas 4, 5 y 6.
  Conserva una copia de la versión anterior si piensas volver a ella.

## Review 1.6.1

- Abre **Cuentas** y toca una cuenta. En **Prioridad y límite** puedes
  marcarla como secundaria, moverla dentro de su grupo y definir un saldo
  máximo orientativo. En una instalación nueva puedes activar **Efectivo**
  desde **Cuentas archivadas**. En una actualización se conserva su estado.
- En **Conciliar saldo**, escribe el saldo que muestra tu entidad y confirma
  el ajuste. La diferencia queda en el historial de la cuenta y fuera de los
  totales del mes, los presupuestos y el GMF. Si identificas una comisión
  concreta, anótala como gasto bancario para conservar su categoría.
- Usa **Retirar a efectivo** o **Consignar desde efectivo**. Los dos lados
  se actualizan al confirmar. En el formulario detallado puedes anotar una
  referencia e indicar si el movimiento todavía está pendiente. En una
  billetera COP puedes contar billetes y monedas y conciliar el total.
- **Ver historial** muestra los movimientos, flujos y saldo diario de la
  cuenta. Incluye CSV por cuenta y mes. En **Reportes** se puede cerrar o
  reabrir un mes terminado. Los pendientes deben resolverse antes del cierre.
- **Ajustes → Probar un aviso** analiza un texto de ejemplo sin guardarlo.
  Se sugieren nombres de comercios conocidos y se reconoce el medio de pago
  cuando viene en el texto. En la bandeja de avisos puedes ajustar la fecha
  y clasificar un aviso de Uber, DiDi o Rappi según corresponda.
  **Reportes → Comparar comercios** compara dos meses con los gastos
  confirmados que tienen un comercio reconocido.
- Review usa SQLite 8 y abre copias de los esquemas 4 a 7. Conserva la copia
  anterior a la actualización si necesitas volver a la versión previa.

## Review 1.6.2

- En **Cuentas**, al crear una cuenta en COP o abrir **Naturaleza de la cuenta**,
  elige depósito de bajo monto o depósito ordinario / cuenta de ahorros. Nequi
  y DaviPlata sugieren bajo monto al crearlos. El catálogo anterior se conserva
  y la migración infiere el tipo solo si el producto anterior lo identifica.
  Los cambios en cuentas existentes rigen desde la fecha de edición.
- El límite operativo de bajo monto se estima con **210,50 UVT** para el saldo
  y para los débitos del mes calendario. A $52.374 por UVT equivale a
  **$11.024.727 COP**. La alerta se activa al superar el 82 % en cualquiera
  de los dos, incluida la proyección al guardar un movimiento. Las salidas
  confirmadas del depósito incluyen comisiones registradas y excluyen los
  ajustes de conciliación. El registro muestra cuánto queda de cada cupo.
  Las alertas son informativas y la entidad determina las restricciones.
- En **Ajustes → Cuentas y categorías → 4×1000 y UVT**, puedes elegir una
  cuenta ordinaria para estimar el beneficio local de 350 UVT. Las demás
  ordinarias se simulan al 4×1000 sobre el débito íntegro. Si una copia
  anterior tiene varias marcas ordinarias, las conserva y pide elegir una.
  Los depósitos de bajo monto se simulan aparte con 65 UVT y 4×1000 sobre
  el excedente. La app guarda una estimación fiscal. El movimiento de
  impuesto efectivamente cobrado se registra por separado al verlo en el banco.
- El parámetro de UVT es anual y editable. Usa $52.374 COP como valor de
  referencia cuando falta el oficial para el año. Cambiarlo conserva los
  snapshots históricos. SQLite 9 admite importación de copias SQLite 4 a 8.
- El límite operativo corresponde al régimen de depósitos de bajo monto
  del Decreto 2555 de 2010. Para el beneficio de 65 UVT, el Estatuto
  Tributario, art. 879, numeral 25 y parágrafo 4, establece condiciones de
  titularidad y un depósito beneficiado por entidad. La cuenta ordinaria
  marcada es un criterio de estimación local. El art. 881-1 prevé el
  beneficio sin necesidad de marcar una sola cuenta con el sistema de
  información aplicable. Corrobora con tu entidad cómo se ejecuta en cada
  producto. [Estatuto Tributario en el normograma DIAN](https://normograma.dian.gov.co/dian/compilacion/docs/estatuto_tributario.htm).

## Review 1.6.3

- **Ajustes → Perfil del usuario** guarda de forma local si el titular
  declara ser mayor de edad. Empieza activado. En las billeteras con
  la restricción configurada, un perfil menor solo puede guardar la
  naturaleza de depósito de bajo monto. Cambiar de perfil conserva los
  registros y las clasificaciones anteriores.
- El **Directorio de entidades vigiladas** contiene 456 registros de
  la SFC consultados el 14 de diciembre de 2026. El alta de cuenta muestra
  las marcas solicitadas con su icono, color y opciones de producto, y
  conserva «Otra entidad personalizada». La razón social del directorio
  no acredita disponibilidad de un producto. Las marcas de productos
  pueden conservarse para registrar cuentas históricas.
- Una cuenta migrable permite confirmar el cambio de depósito de bajo
  monto a ahorros u ordinario si el titular ya lo hizo con su entidad.
  Mi Dinero conserva el ID de cuenta, sus movimientos, saldo y alias de
  avisos. Guarda una vigencia nueva sin tocar los cálculos históricos.
- Se distinguen bajo monto, ordinario, ahorros y corriente. Bajo monto
  mantiene la alerta de 210,50 UVT y su estimación separada de 65 UVT.
  El selector de una cuenta marcada para estimar 350 UVT admite ordinario,
  ahorros y corriente y avisa al alcanzar el 85 %. Para corriente, verifica
  cualquier exención con la entidad. Las reglas de Mi Dinero son
  estimaciones y no ejecutan cambios ni cobros en el banco.
- Review usa SQLite 10 y admite respaldos de 4 a 9. Estable sigue en 1.4.

[Directorio de entidades vigiladas de la SFC](https://www.datos.gov.co/d/sr9n-792w)

## Review 1.7.0

- Escribe «15k almuerzo en Nequi» en la portada. Revisa el monto, la cuenta,
  el motivo, la categoría y la fecha antes de guardar. Reconoce gastos,
  ingresos, traslados propios y sumas con `+`. Usa el catálogo de cuentas,
  los alias de avisos y movimientos confirmados recientes para sugerir datos.
- El botón de micrófono requiere un reconocedor local de Android con español.
  Desde Android 12 usa el reconocedor en el dispositivo. En Android 10 y 11
  requiere abrirlo con el teléfono desconectado y con el idioma ya instalado.
- El disponible diario usa saldos confirmados en cuentas activas, reserva
  bolsillos y compromisos pendientes hasta fin de mes y aplica el presupuesto
  restante cuando existe. Reparte el importe entre los días restantes,
  incluyendo hoy. Los gastos hormiga se miden en COP hasta $10.000 por compra.
- Comparte texto, una imagen o un PDF hacia Mi Dinero Review. El OCR en español
  viene incluido y lee la primera página de los PDF. Confirma el resultado
  antes de registrarlo.
- El análisis con Gemini se habilita con una clave personal en Ajustes y pide
  confirmación por cada comprobante. Solo envía la imagen seleccionada y puede
  consumir el cupo de esa clave. La clave queda cifrada con Android Keystore.
- La base de Review conserva el esquema 10. El identificador de paquete y el
  flujo de actualización de Review siguen siendo los de la compilación 1.6.3.

## Review 1.7.5

- Elige Clásica Verde o Nueva Azul desde la apertura y desde Ajustes. El modo de interfaz se guarda aparte de los datos.
- Escribe «15k almuerzo y 4k café en Nequi» y revisa ambos movimientos antes de guardarlos en una sola operación.
- Abre Reportes para filtrar por un segmento del anillo. Crea alcancías desde el acceso rápido, Ajustes o Herramientas. El dinero apartado es un seguimiento manual.
- Los atajos, la calculadora, las fechas rápidas, la duplicación, el registro continuo, el texto compartido, la privacidad, los alias, la fusión, los presupuestos, la restauración con vista previa, CSV, compromisos, patrimonio y 4×1000 usan las mismas rutas en ambas vistas.
- SQLite 11 añade las alcancías. La distribución firma Review con su certificado histórico. Actions usa `REVIEW_KEYSTORE_BASE64`, `REVIEW_STORE_PASSWORD`, `REVIEW_KEY_ALIAS` y `REVIEW_KEY_PASSWORD`; para publicar requiere `REVIEW_RELEASE_TOKEN` con escritura en el canal público inicializado en `main`.
- El endpoint previsto es `https://raw.githubusercontent.com/DavidBurban/MiDinero-actualizaciones/main/review.json`. El canal público debe existir para que responda.
- [Historial de cambios y compatibilidad](CHANGELOG.md)

## Review 1.7.6

- Usa el teclado de la barra flotante para registrar, consultar y confirmar lotes sin conexión.
- En Movimientos puedes buscar por motivo, comercio, cuenta o categoría y elegir un periodo. El calendario completo acompaña Hoy, Ayer y Antier.
- En Reportes puedes guardar un PDF mensual o enviarlo mediante el selector de Android. Ajustes ofrece la misma opción para la copia SQLite. Los archivos se generan en el teléfono. Si eliges Drive, la app destinataria necesita conexión para completar su subida.
- Las alertas de 80 % y 100 % se registran por categoría y mes actual. Solo un aumento del límite habilita avisos nuevos para esa categoría y mes.
- Los compromisos mensuales admiten un número de cuotas o una fecha final inclusiva. El último cobro posible depende del día de la primera cuota.
- Las comprobaciones automáticas en red se activan desde Actualizaciones. El micrófono se retiró de Review.

## Review 1.7.8

La migración SQLite 12 añade la UVT de referencia del proyecto DIAN del
25 de noviembre de 2026, $55.673 COP, con vigencia operativa del 1 de
enero de 2027 al 1 de enero de 2028 excluido. El valor de $52.374 COP
continúa para 2026 y los ajustes personalizados por año conservan su
prioridad. El valor de referencia procede de un proyecto de resolución.

## Review 1.7.9 · cierre de la serie 1.7

- Escribe «15k en neki» o «30 mil por dabiplata». El registro, los avisos y la búsqueda reconocen las equivalencias del catálogo. Si la cuenta queda sin asignar, elige una de tus cuentas con los chips.
- El alta ordena el catálogo local por bancos, neobancos y billeteras, cooperativas, efectivo y otras entidades. Para cuentas con historial, cambia la naturaleza desde el detalle para conservar la fecha del cambio. Las cuentas sin actividad permiten editar entidad y producto.
- Los depósitos de bajo monto conservan la estimación de 65 UVT y el aviso de 210,50 UVT. La marca de 350 UVT se ofrece en los productos en COP que la admiten. Es una estimación local.
- Las compras con tarjeta de crédito no generan una estimación GMF. El cupo usado se calcula con la deuda registrada y el disponible con el cupo que configures en la cuenta.
- SQLite 12, las vigencias UVT y Estable 1.4 se conservan. Review usa el código 35 para permitir instalar el cierre encima de la compilación 34.


## Continuar el proyecto en otro entorno

El documento [Continuidad de Mi Dinero](CONTINUIDAD.md) recoge los puntos de
entrada, las pruebas, la compatibilidad de datos y el estado de la comparación
funcional con MonAi. Abre la raíz del ZIP en Android Studio o clona el
repositorio y abre la carpeta que contiene `settings.gradle`.


## Configuración inicial y lectura de avisos en Review

Una instalación nueva empieza con **Efectivo · Billetera física**. Cada persona
puede usar solo Efectivo o elegir un banco del catálogo. Actualizar una
instalación existente conserva las cuentas, los movimientos y los presupuestos.

La detección está apagada al instalar o al actualizar por primera vez a
Review 1.7.23. Para habilitarla se necesita aceptar en Mi Dinero y en el
menú de acceso a notificaciones de Android. Los avisos de entidades con
cuentas activas se guardan como sugerencias por revisar. El control está en
**Ajustes → Detección de avisos bancarios**.

La conexión en Review es opcional. Se usa para consultar el índice de
versiones y la UVT publicada. Los datos financieros quedan en el teléfono.
La persona elige cuándo guardar o compartir un respaldo o archivo exportado.

La actualización de UVT comprueba que el artículo del Normograma y la
resolución enlazada coincidan en valor y año. Solo se incorporan vigencias
del año en curso o el siguiente. El valor configurado manualmente tiene
prioridad y los registros fiscales históricos conservan sus cálculos.
[Normograma de la DIAN](https://normograma.dian.gov.co/dian/compilacion/docs/resolucion_dian_0227_2025.htm#1.2.1)


## Categorías por entrada y salida

En Review 1.7.24, toca **Categoría** al registrar un movimiento para buscar
por nombre o grupo. Los préstamos se distinguen entre dinero recibido,
dinero prestado, abonos pagados y abonos recibidos. Los adelantos de sueldo
tienen su propia categoría. Las categorías ya guardadas y las personalizadas
se pueden seguir usando.

La organización por grupos toma como referencia la ayuda pública de
[Actual Budget](https://actualbudget.org/docs/budgeting/categories/). Los
nombres y ejemplos se adaptan al uso en Colombia.
