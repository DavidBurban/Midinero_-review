# Pedidos agrupados internos — Review 1.7.76/c90

En Herramientas de negocio → Comprobantes internos → Pedidos de varios
productos y servicios. Permite agrupar 2–20 líneas entregadas/prestadas en un
pedido COP a nombre de un cliente. Conserva los comprobantes individuales
anteriores.

1. Escribe únicamente el nombre del comprador.
2. Añade productos de lotes con existencias y/o servicios prestados. Define
   cantidad y precio unitario exactos. Un mismo lote o servicio no se añade
   dos veces: combina cantidades del mismo concepto. Puedes quitar una línea
   del borrador antes de confirmar.
3. Revisa el total y el modo de cobro: pendiente, abono parcial o pago completo.
   Si el ingreso ya existe, vincula el movimiento de hoy que coincide en importe
   y cuenta activa COP no crediticia; no se duplica.
4. Confirma el pedido completo. Un solo registro de venta, y un único ingreso
   por pago realmente recibido (o vínculo existente). Todos los productos
   descuentan las unidades de su lote dentro de la misma transacción; los
   servicios no alteran inventario. Cualquier error revierte todo el pedido.
5. Consulta las líneas, saldo por cobrar e historial. Los abonos posteriores
   no vuelven a descontar inventario. El pedido conserva sus datos originales;
   si un cobro vinculado ya no coincide con importe, fecha, cuenta o estado
   confirmados, se marca no vigente y se bloquea otro ingreso hasta revisarlo.
6. Compartir texto abre el selector de Android tras tu confirmación. Contiene
   datos de cliente, líneas y montos; elige personalmente el destinatario.

No ejecuta transferencias, cobros bancarios ni genera factura electrónica
DIAN o impuestos. No representa un comprobante bancario. No almacenes números
de documento, claves ni datos innecesarios. No emite PDF ni implementa
devolución/anulación/reversión automática en esta versión. Si la app se cierra
al confirmar, verifica el historial antes de crear un nuevo pedido.

Migration SQLite nueva 039 (versión de esquema 36): tablas aditivas,
cabecera/líneas históricas, operaciones idempotentes y reconciliación con
importe/fecha/cuenta original. Preserva datos y tablas anteriores; el MDC
cifrado completo incluye estas tablas. El intercambio JSON móvil v1 no lleva
pedidos ni relaciones comerciales: solo cuentas/movimientos compatibles.

Pruebas sintéticas sin datos reales: pedido mixto y cobro único, pendiente,
abonos existentes/nuevos, duplicación de operación, total exacto, stock
insuficiente en la segunda línea (rollback de todo), sobrepago, historial
inmutable, comprobación de importe/fecha/cuenta original y migración anterior.
