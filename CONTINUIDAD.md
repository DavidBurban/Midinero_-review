# Continuidad de Mi Dinero Review 1.7.30

Mi Dinero es una app Android de finanzas personales en Java. Registra de dónde
sale y adónde entra el dinero y conserva el motivo de cada movimiento. Los
datos financieros se guardan en el teléfono.

## Abrir y compilar

- Abrir en Android Studio la raíz con `settings.gradle`. Usar JDK 17 y el SDK de
  Android 35 para compilar. La app funciona desde Android 10 (API 29).
- Es un proyecto de un módulo con las fuentes en `src/main`. Usa Android Views,
  SQLiteOpenHelper y APIs nativas. En `build.gradle` se definen las variantes.
- Review 1.7.30, código 49, paquete `co.registro.movimientos.prueba`. La
  configuración de Estable conserva 1.7.10, código 36 y paquete
  `co.registro.movimientos`. Son dos instalaciones independientes.
- Para compilar Review sin firmar en Windows ejecutar
  `gradlew.bat assembleReviewRelease`. En Linux ejecutar
  `bash gradlew assembleReviewRelease`. El APK de Gradle aparece en
  `build/outputs/apk/review/release/`.
- Firmar con la clave histórica del canal para instalar encima de una versión
  existente. La clave privada queda fuera del repositorio y del ZIP. La huella
  esperada de Review está en `.github/workflows/android.yml`.
- El índice de distribución de Review está en `distribucion/review.json`.
  **Ajustes → Conexión y actualizaciones** permite cambiar la elección inicial.
  Sin una elección explícita, las consultas de red están desactivadas.

## Código y flujos

| Archivo | Responsabilidad |
| --- | --- |
| `AsistenteInicial.java` | Asistente de configuración inicial de ocho etapas (1.7.30). |
| `Inicio.java` | Navegación, registro manual y rápido, cuentas, actividad, presupuestos, reportes y ajustes. |
| `ExperienciaVisual.java` | Los cuatro modos de Review y la lectura de la antigua preferencia booleana. |
| `EstiloCristal.java`, `FondoLiquidoDrawable.java`, `AnimacionesIos.java` | Colores, superficies, halos y transiciones de Android. |
| `Registro.java`, `BaseLocal.java`, `database/migrations/` | Operaciones SQLite, estado de movimientos, catálogo y migraciones aditivas. |
| `Recurrencia.java`, `RecurrenciasAutomaticas.java` | Fechas de repetición y revisión local al abrir y con JobScheduler en Review. |
| `AsistenteMonai.java`, `NormalizadorEntidades.java` | Interpretación local, propuestas de movimientos y normalización bancaria. |
| `DictadoLocal.java` | Reconocimiento de voz opcional por Android para Review. Solo usa el motor en el dispositivo. |
| `Avisos.java`, `ConsentimientoAvisos.java`, `Movimiento.java` | Lectura por consentimiento, filtro por entidades activas y análisis de avisos. |
| `CatalogoLocal.java`, `PoliticaCuentas.java`, `fiscal/CalculadoraGmf.java` | Entidades, naturalezas de cuenta, vigencias, UVT y estimación del 4×1000. |
| `Respaldo.java`, `RespaldoSemanal.java`, `ImportacionCsv.java` | Respaldos, exportaciones y entrada de movimientos desde CSV. |
| `Actualizaciones.java`, `UvtDian.java`, `distribucion/` | Consultas HTTPS opcionales para versiones y UVT, con límites de frecuencia y verificación de publicación oficial. El registro y el asistente operan localmente. |
| `PARIDAD-MONAI.md` | Funciones verificables de la referencia, equivalencias en Mi Dinero y brechas. |
| `CHANGELOG.md` | Historial de versiones. |

## Conservar los datos

- Para actualizar una instalación de Review, abrir la APK firmada de Review
  encima de la versión anterior. Android necesita el mismo paquete, el mismo
  certificado y un código de compilación igual o mayor.
- Los cuatro temas usan el mismo SQLite. La preferencia `tema` se guarda en
  `experiencia`, junto con `recordar_modo_interfaz`. Si `tema` falta, se usa
  `modo_azul` para recuperar la selección anterior.
- Review 1.7.25 migra a SQLite 19. La migración 014 añade etiquetas, la 015
  incorpora recurrencias, la 016 añade presupuestos por periodo y la 017 añade
  listas y sus vínculos a movimientos. La 018 amplía el catálogo de categorías.
  La 019 añade `uvt_dian_local` para conservar las resoluciones oficiales
  consultadas. Los movimientos anteriores quedan en sus tablas originales. Los respaldos
  SQLite antiguos se previsualizan y migran.
- Para mantener Estable y Review en el mismo teléfono, instalar los dos
  paquetes. Para trasladar los movimientos de la referencia, usar un CSV
  exportado por la app de origen si está disponible. En Review seleccionar
  **Ajustes → Respaldo y exportación → Importar movimientos CSV** y verificar
  la vista previa. El formato real de exportación de MonAi sigue por verificar.
- Mantener un respaldo propio antes de actualizar. Una versión anterior de
  Mi Dinero puede rechazar un SQLite creado por una versión más reciente. Para
  mover transacciones por CSV, confirmar antes qué campos admite la app de
  destino.

## Pruebas y pendientes

- Ejecutar `python -m unittest discover -s database/tests -v`. El flujo de CI
  compila ambas variantes y ejecuta también los programas Java `Prueba*.java`.
- En el teléfono probar **Ajustes → Apariencia y experiencia**, marcar
  **Recordar mi elección** y volver a abrir. Desde Inicio, tocar Reportes,
  Presupuestos y Cuentas sucesivamente. Probar también el formulario manual y
  la importación con datos de ejemplo.
- Para recurrencias, abrir **Herramientas → Recurrencias**. Abrir varias veces
  el mismo día y comprobar que solo aparece un registro por fecha. Las
  recurrencias no realizan pagos.
- En **Presupuestos**, cambiar la frecuencia y pasar al periodo siguiente.
  Crear un límite con arrastre y registrar un gasto en COP. El sobrante positivo
  debe aparecer en el siguiente periodo. Un límite anterior de un solo mes
  prevalece en ese mes y corta el arrastre. Los límites de cadencias diferentes
  se calculan por separado.
- En **Herramientas → Listas de movimientos**, crear una lista y seleccionar
  movimientos existentes de varios meses. Los totales se separan por moneda.
  Compartir el CSV de una lista incluye solo sus movimientos. El respaldo
  SQLite mantiene la colección y sus vínculos. Sigue pendiente confirmar el
  formato de un CSV real de MonAi. Consultar la matriz de paridad antes de programar
  una función ya existente.


## Probar el dictado en el teléfono

1. En un dispositivo con Android 12 o posterior y reconocimiento de voz en el
   dispositivo, abrir **Ajustes → Dictado sin conexión** y activar el micrófono.
2. Volver a Inicio o abrir el asistente. La primera pulsación solicita el
   permiso de Android. Tras concederlo, volver a pulsar el micrófono para
   dictar. Si el motor necesita el idioma, instalar español en los ajustes de
   reconocimiento de voz de Android.
3. Dictar «15 mil de almuerzo en Nequi». El texto queda en el campo de entrada.
   Revisar el texto, pulsar **Enviar** y después confirmar el movimiento.
4. Con modo avión, probar que el dictado funciona con un modelo de español ya
   instalado. El asistente por teclado está disponible desde Android 10.


## Verificar la privacidad de avisos

- En una instalación limpia, comprobar Efectivo como única cuenta. Elegir
  una entidad o seguir solo con Efectivo. La entidad se crea al guardar su
  cuenta en el formulario.
- En **Ajustes → Detección de avisos bancarios**, verificar que la lectura
  requiera la aceptación de la app y el permiso de Android. Al desactivarla,
  el servicio deja de procesar nuevos avisos. El permiso del sistema se puede
  retirar en los ajustes de Android.
- Review procesa borradores de bancos con cuenta activa. En SMS y Gmail
  exige que el mensaje identifique la entidad emisora. Las cuentas y los
  avisos ya guardados quedan en su base original.
