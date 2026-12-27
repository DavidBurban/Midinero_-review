# Antes de migrar: ¿qué saldo reconstruye el archivo?

Review 1.7.75.5/c89 amplía la selección de portabilidad Android ↔ Apple
existente en 1.7.75, sin cambiar el JSON v1 ni escribir datos en las cuentas.

En Ajustes → Respaldo y exportación → Intercambio Android ↔ Apple → Exportar JSON
→ elige cuentas COP → Vista previa. Para cada cuenta seleccionada se muestra:
- **Saldo local registrado**: total de Mi Dinero Android calculado con la misma
  consulta de cuentas y el mismo corte civil de Colombia; no consulta un banco.
- **Saldo reconstruido solo con el archivo**: suma/resta exacta en centavos
  de los movimientos confirmados hasta el corte y saldo inicial en vigor.
- **Diferencia archivo − origen**: cuánto difieren. No es cobro, transferencia ni
  ajuste/compensación; si un movimiento se omitió, la diferencia puede ser real.
- Conteos de movimientos pendientes que no suman y confirmados posteriores
  al corte que se incluyen en el archivo pero no en el saldo de ese día.

Ejemplo ficticio: saldo registrado 1.150,00 COP, saldo reconstruido 950,00 COP,
diferencia −200,00 COP porque se excluyó un traslado al no estar seleccionadas
ambas cuentas. Un pendiente de 12,50 COP permanece pendiente. No se añade un
ingreso artificial de 200 COP ni se modifica el saldo inicial original.
Si no se puede obtener el saldo local, aparece «no disponible», no cero.

Los saldos de iPhone pueden diferir si ya existen registros, la fecha civil o el
inicio de cuenta es distinto. El cálculo del archivo solo corresponde al
subconjunto revisado. Si cambian datos, saldo local o corte antes de guardar,
se invalida la vista previa. La app verifica el límite del lector Apple v1
(5.000 cuentas / 50.000 movimientos por archivo), 16 MiB por el límite más estricto
de Android y suma absoluta segura de 64 bits; nunca recorta silenciosamente.
Apple también puede rechazar una importación si sus registros existentes
superan juntos el límite de su base. No se exportan las tarjetas de crédito,
USD, otros módulos, saldos compensatorios ni información añadida por esta vista.

Se mantiene el MDC cifrado completo como respaldo. El JSON no está cifrado.
No se ha usado información financiera real para las pruebas.

Validado: 141 pruebas Python/SQLite sintéticas y 48 programas Java, build
Gradle 52 tareas y lint 0 errores/136 advertencias. El DEX compilado contiene
la nueva comparación de saldos y control de límite. No se instaló ni probó con
datos financieros reales en un dispositivo físico.
