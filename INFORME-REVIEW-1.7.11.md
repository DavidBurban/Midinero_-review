# Informe de correcciones de Mi Dinero Review 1.7.11

## Pantalla azul y navegación

El problema estaba en la medida de la barra del asistente. Desde Android 12 se
agregaba una vista decorativa de alto completo dentro de un contenedor que debía
ajustarse a sus controles. Ese elemento podía dar a la barra toda la altura
disponible, reducir la zona desplazable a cero y dejar las pestañas fuera de la
pantalla. La captura inicial mostraba los accesos del asistente arriba y el
fondo de la barra ocupando casi todo el teléfono.

La fila del asistente se mide por sus controles. La transparencia y el reflejo
se dibujan en su fondo. El balance y las sugerencias están en el área desplazable.
La barra flotante tiene cuatro destinos accesibles en la pantalla principal y
en las pantallas raíz de Cuentas, Reportes y Ajustes. El asistente acepta envío
desde la tecla del teclado o el botón visible. La lectura de recibos y el
registro manual siguen en esa fila.

La animación de los halos se detiene al salir de la pantalla visible o al
llevar la app a segundo plano. Se reutiliza la misma actividad al cambiar de
apariencia, conservando el texto rápido y la posición registrada en Inicio y
Ajustes. Los dos estilos usan los mismos repositorios y el mismo esquema local.

## Directorio SFC

El diálogo anterior limitaba la vista a 280 dp y la consulta a 60 resultados.
La pantalla nueva utiliza una lista de filas reutilizables, con búsqueda y
contador fijos. Carga una vez las razones sociales al abrir el directorio y
normaliza una copia de cada nombre para buscar por palabras con o sin tilde.
Los textos visibles provienen directamente de los registros SFC existentes.
La acción **Registrar una cuenta** conserva la selección de entidad.

## Compilación y entrega

| Edición | Versión | Código | Paquete |
| --- | --- | ---: | --- |
| Review | 1.7.11 | 37 | `co.registro.movimientos.prueba` |
| Estable | 1.7.10 | 36 | `co.registro.movimientos` |

**Detalles de la app** toma la versión y el código del paquete instalado. Si
Android muestra 1.7.9, esa es la versión que el dispositivo está ejecutando.
El APK de Review 1.7.11 está firmado con el mismo certificado que Review 1.7.10.
La prueba de actualización local comprobó un volcado de SQLite 13 idéntico
antes y después de la instalación y verificó su integridad. No se añadieron
migraciones ni dependencias de ejecución.

El flujo de GitHub Releases valida el paquete, la versión, el código y el
certificado del APK. Se puede publicar Review por separado. Cada índice se
actualiza después de comparar el APK descargable con el archivo firmado.
La fuente pública configurada para Review devolvió HTTP 404 durante esta
revisión. Estable debe pasar la verificación de su clave histórica antes de
publicar un instalable que actualice instalaciones existentes.

Si GitHub muestra **File type .apk not supported**, adjunta el APK desde
**Attach binaries by dropping them here or selecting them**, debajo del editor
de notas en **Releases → New release**.

## Pruebas

- Compilación local de las variantes Review y Estable. Verificación de alineación
  y firma del APK de Review desde el SDK mínimo.
- Aprobadas las 31 pruebas SQLite y las 12 suites de escritorio Java, incluida
  la prueba nueva de búsqueda del directorio.
- Instalación de Review 1.7.11 encima de 1.7.10, apertura de ambas apariencias
  y navegación de la portada azul en el emulador Android 10. El volcado de
  SQLite se comparó sin cambios.
- La imagen de Android 13 no estuvo disponible para una prueba visual directa.
