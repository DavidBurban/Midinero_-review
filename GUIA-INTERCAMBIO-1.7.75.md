# Intercambio Android ↔ Apple — Review 1.7.75 (compilación 88)

La edición independiente mantiene el formato **MiDineroIntercambio v1**, JSON
con cuentas COP no crediticias y movimientos con cuentas asignadas. No requiere
cambiar el formato que Apple 0.1.0/85 ya lee. La novedad es elegir un subconjunto
cuando también existen cuentas de crédito, dólares u otras cuentas incompatibles.

1. Guarda un respaldo completo MDC cifrado antes de migrar.
2. En Android abre Ajustes → Respaldo y exportación → Intercambio Android ↔
   Apple (cuentas y movimientos) → Exportar JSON.
3. Selecciona las cuentas compatibles. La vista previa enumera todas las cuentas
   incluidas y excluidas, conteos exactos de movimientos y razones de omisión.
4. Si el resultado es parcial, léelo antes de aceptar **Guardar JSON parcial**.
   El archivo se guarda en una ubicación que tú eliges y se identifica como
   parcial. Si cambian los datos entre vista previa y guardado, se cancela para
   que vuelvas a revisar. Si Android recrea la pantalla, se debe repetir la
   vista previa. No se persiste el JSON en preferencias.
5. En Apple versión compatible, importa el JSON y revisa los nuevos registros,
   idénticos y conflictos antes de aplicar. El formato distingue estados
   confirmados y pendientes, cuenta/titular, fecha civil e importe exacto.
   Importar de nuevo un ID idéntico no debe duplicarlo. Un mismo nombre de cuenta
   con diferente ID requiere resolución manual; no se fusiona automáticamente.

**Advertencias importantes:**
- El JSON no está cifrado; puede tener nombres de titulares, conceptos y montos.
  Compártelo exclusivamente con un destino bajo tu control.
- Se excluye la transferencia completa cuando una cuenta queda fuera o algún
  registro del grupo falla. Si hay una comisión vinculada, también se excluye
  con la transferencia en lugar de dejar un gasto huérfano. En grupos
  compatibles se exportan los respectivos movimientos, no el vínculo avanzado.
- El subconjunto puede producir saldos distintos en el destino; no se fabrica
  un saldo de compensación. Los saldos iniciales originales se conservan.
- No representa tarjetas de crédito, moneda distinta a COP, fotos, compromisos,
  presupuestos, deudas, exenciones, eliminados, vínculos contables avanzados ni
  hora exacta. No es un respaldo completo ni sincronización automática.
- El selector y la vista previa son de solo lectura. No se elimina, reemplaza ni
  muda ningún dato en el teléfono de origen.

Validación sintética: fixture con dos cuentas COP y 12 filas activas (incluye
USD, crédito, pendientes y comisiones relacionadas), dos registros eliminados,
casos de cuenta faltante, fecha anterior a saldo inicial, comisión huérfana,
cambio durante vista previa y selección parcial. El caso efectivo solamente
conserva 1 cuenta, 1 gasto confirmado y 1 gasto por confirmar, saldo inicial
100000 centavos y saldo confirmado resultante 95000, sin inventar ajustes.
Se valida la consulta SQL real con una base de prueba y el contrato estricto v1.
No se accedió, importó ni eliminó información financiera real durante las pruebas.

Verificación de compilación final: 139 pruebas Python/SQLite y 47 programas
Java; Gradle 52 tareas, lint 0 errores/136 avisos. El archivo seleccionado del
modelo Java se decodificó, importó y reexportó desde el modelo Swift Apple87;
el lector Java final comparó todos los campos v1 de ambas fixtures exactamente,
incluidos los nulos omitidos por Swift. Las dos fixtures son ficticias y están
en database/tests/fixtures. No se probó una importación en dispositivos físicos.
