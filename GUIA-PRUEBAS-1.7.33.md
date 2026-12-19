# Mi Dinero Pruebas 1.7.33 (53)

Versión candidata, sin firma ni publicación. No reemplaza Mi Dinero Review ni Estable.

- **Cuadrar saldo**: en **Cuentas y bolsillos → cuenta → Cuadrar saldo**, pega o escribe un saldo y pulsa **Comparar**. La vista usa el saldo registrado al comparar, muestra el último historial confirmado y no crea ni corrige movimientos. Para crédito se compara el cupo usado, no el disponible.
- **Apartados de ingresos**: abre un ingreso confirmado con cuenta y elige **Apartar de este ingreso**. Puedes editar/liberar un apartado virtual por ingreso. No afecta saldos, reportes, presupuestos ni bolsillos. No permite apartar transferencias, exceder el ingreso o cambiar un ingreso de forma incompatible con el apartado. La cuenta muestra enlaces a sus apartados vigentes.
- **Trabajo o Personal**: etiqueta opcional desde el detalle del movimiento. En **Actividad** filtra por Trabajo, Personal o Sin etiqueta. No se asigna automáticamente al importar. Las etiquetas y los apartados se conservan en la copia completa SQLite; el CSV sigue intercambiando solo movimientos.

Compilar edición independiente (Android 10+):

```sh
./gradlew assembleReviewRelease -PpruebasIndependientes=true
python3 -m unittest discover -s database/tests
```

Comprobar que el APK sea de `co.registro.movimientos.prueba.independiente`, que la versión sea 1.7.33 código 53 y no incluya el modelo de voz. La firma de Pruebas se hace separadamente con su llave existente. No usar la llave para Review ni Estable.

Prueba de teléfono pendiente: agregar cuenta y un ingreso ficticio, cuadrar 480.000 contra 500.000 sin alterar movimientos, crear un apartado parcial, trasladar a otra cuenta sin crear un nuevo ingreso, aplicar y quitar etiquetas, exportar y restaurar una copia completa ficticia. No usar como primer ensayo una copia real.
