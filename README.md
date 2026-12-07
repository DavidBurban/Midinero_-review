# Mi Dinero 1.0

Proyecto Android en Java, SDK 35 y Android 10 o posterior. La base conserva
mi-dinero.sqlite, user_version 4 y application_id 0x4D4D3038. En una primera
apertura desde 0.7.1 se importa el registro anterior una sola vez.

La base de la fase 2 se reconstruyó desde el historial de desarrollo y el
texto adjunto. El icono vectorial reconstruido sustituye al PNG que ya no
estaba en el entorno. Los tres archivos de la 1.0 se integraron desde ese
texto. La restauración se valida antes de hacer un reemplazo atómico y se
coordina con los accesos al repositorio de la app.

## Compilar y probar

JDK 17 y Android SDK 35. Ejecutar ./gradlew assembleDebug o, en Windows,
gradlew.bat assembleDebug. El APK de actualización debe usar la misma
clave que el APK antiguo. La clave original no forma parte de este ZIP.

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
El apartado Apoyar el proyecto es voluntario. Para habilitarlo, configura
en src/main/res/values/apoyo.xml una página HTTPS de aportes de monto libre
que pertenezca al proyecto. Los pagos se realizan en esa página externa.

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

En **Ajustes → Actualizaciones**, cada edición acepta su fuente HTTPS
directa y comprueba que el canal y paquete coincidan. Cuando hay conexión
se programa una consulta diaria. **Buscar ahora** permite probarla sin
esperar. En Android 13 se necesita el permiso de notificaciones para los
avisos. El aviso abre la página de descarga para que decidas si instalas.

Los JSON de `distribucion/` son ejemplos. Para activarlos, cambia las páginas
por enlaces reales, publica los JSON en URLs HTTPS públicas que devuelvan
200 sin redirección y configura la URL correspondiente en cada app.
Publica primero el APK firmado y después actualiza el número de versión
del JSON. La firma de Review es distinta a la histórica de Estable.
Para actualizar Estable sobre una instalación anterior se requiere su
clave original. Sin fuentes publicadas la app sigue funcionando localmente.

## Versiones actuales por canal

| Canal | Nombre de la app | Versión | Código Android |
|---|---|---|---:|
| Estable | Mi Dinero | 1.3 | 14 |
| Review | Mi Dinero Review | 1.3.5 Preview | 15 |

La compilación Estable 1.3 se conserva como referencia. Review 1.3.5
actualiza Review 1.3 mediante la misma identidad de aplicación y firma.
Los ejemplos de fuentes HTTPS conservan la versión de su propio canal.
