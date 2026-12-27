package co.registro.movimientos;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.math.BigInteger;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;

final class NegocioLocal {
    private NegocioLocal() {}

    static boolean disponible(Context c) {
        if (!CanalApp.esPruebas(c)) return false;
        try (Cursor q = Registro.db(c).rawQuery(
                "SELECT 1 FROM sqlite_master WHERE type='table' AND name='negocio_productos'", null)) {
            return q.moveToFirst();
        }
    }

    static final class Producto {
        final long id;
        final String nombre;
        Producto(long id, String nombre) { this.id=id; this.nombre=nombre; }
        @Override public String toString() { return nombre; }
    }

    static final class MovimientoNegocio {
        final String id, tipo, fecha, motivo;
        final long monto;
        MovimientoNegocio(Cursor q) {
            id=q.getString(0); tipo=q.getString(1); fecha=q.getString(2); motivo=q.getString(3); monto=q.getLong(4);
        }
    }

    static final class Vinculo {
        final String id, tipo, fecha, motivo;
        final long monto;
        final boolean vigente;
        Vinculo(Cursor q, boolean valido) {
            id=q.getString(0); tipo=q.getString(1); fecha=q.getString(2); motivo=q.getString(3); monto=q.getLong(4);
            vigente=valido;
        }
    }

    static final class Lote {
        final long id, costo, inicial, saldo;
        final String nota, fecha;
        Lote(Cursor q) {
            id=q.getLong(0); nota=q.getString(1); fecha=q.getString(2);
            costo=q.getLong(3); inicial=q.getLong(4); saldo=q.getLong(5);
        }
        BigInteger valor() { return BigInteger.valueOf(saldo).multiply(BigInteger.valueOf(costo)); }
    }

    static final class Salida {
        final String fecha;
        final long unidades;
        Salida(Cursor q) { fecha=q.getString(0); unidades=q.getLong(1); }
    }

    static final class Venta {
        final long id, total;
        final String referencia, fecha;
        Venta(Cursor q) { id=q.getLong(0); referencia=q.getString(1); fecha=q.getString(2); total=q.getLong(3); }
    }

    static final class Comprobante {
        final long ventaId, cantidad, precio, total;
        final String token, cliente, concepto, clase, fecha;
        Comprobante(Cursor q) {
            ventaId=q.getLong(0); token=q.getString(1); cliente=q.getString(2);
            concepto=q.getString(3); clase=q.getString(4); cantidad=q.getLong(5);
            precio=q.getLong(6); fecha=q.getString(7); total=q.getLong(8);
        }
        String codigo() { return token.substring(0,8).toUpperCase(java.util.Locale.ROOT); }
    }
    private static final String COMPROBANTES_SQL =
        "SELECT c.venta_id,c.token,c.cliente,c.concepto,c.clase,c.cantidad,c.precio_cent,v.fecha,v.total_cent "
        + "FROM negocio_comprobantes c JOIN negocio_ventas v ON v.id=c.venta_id";

    static boolean hayComprobantes(Context c) {
        if (!disponible(c)) return false;
        try (Cursor q=Registro.db(c).rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name='negocio_comprobantes'",null)) {
            return q.moveToFirst();
        }
    }

    static Comprobante comprobante(SQLiteDatabase db,String token) {
        try(Cursor q=db.rawQuery(COMPROBANTES_SQL+" WHERE c.token=?",new String[]{token})) {
            return q.moveToFirst()?new Comprobante(q):null;
        }
    }

    static Comprobante comprobanteVenta(SQLiteDatabase db,long ventaId) {
        try(Cursor q=db.rawQuery(COMPROBANTES_SQL+" WHERE c.venta_id=?",id(ventaId))) {
            return q.moveToFirst()?new Comprobante(q):null;
        }
    }

    static final class OperacionComprobante {
        final String tipo,huella,movimientoId;
        final Long ventaId;
        OperacionComprobante(Cursor q) {
            tipo=q.getString(0); huella=q.getString(1); ventaId=q.isNull(2)?null:q.getLong(2);
            movimientoId=q.getString(3);
        }
    }
    static OperacionComprobante operacionComprobante(SQLiteDatabase db,String token) {
        try(Cursor q=db.rawQuery("SELECT tipo,huella,venta_id,movimiento_id FROM negocio_operaciones_comprobante WHERE token=?",
                new String[]{token})) {
            return q.moveToFirst()?new OperacionComprobante(q):null;
        }
    }
    static void reservarOperacionComprobante(SQLiteDatabase db,String token,String tipo,String huella,long importe,String fecha) {
        ContentValues v=new ContentValues();v.put("token",token);v.put("tipo",tipo);v.put("huella",huella);
        v.put("importe_cent",importe);v.put("fecha",fecha);
        db.insertOrThrow("negocio_operaciones_comprobante",null,v);
    }
    static void finalizarOperacionComprobante(SQLiteDatabase db,String token,long ventaId,String movimientoId) {
        ContentValues v=new ContentValues();v.put("venta_id",ventaId);v.put("movimiento_id",movimientoId);
        if(db.update("negocio_operaciones_comprobante",v,"token=?",new String[]{token})!=1)
            throw new IllegalStateException("No se pudo confirmar la operación local.");
    }

    static ArrayList<Comprobante> comprobantes(Context c) {
        ArrayList<Comprobante> lista=new ArrayList<>();
        try(Cursor q=Registro.db(c).rawQuery(COMPROBANTES_SQL+" ORDER BY v.id DESC LIMIT 100",null)) {
            while(q.moveToNext()) lista.add(new Comprobante(q));
        }
        return lista;
    }

    static Venta venta(Context c,long idVenta) {
        try(Cursor q=Registro.db(c).rawQuery("SELECT id,referencia,fecha,total_cent FROM negocio_ventas WHERE id=?",id(idVenta))) {
            return q.moveToFirst()?new Venta(q):null;
        }
    }

    static final class Pedido {
        final long ventaId,total;
        final int cantidadLineas;
        final String token,cliente,fecha;
        Pedido(Cursor q){
            ventaId=q.getLong(0);token=q.getString(1);cliente=q.getString(2);
            cantidadLineas=q.getInt(3);fecha=q.getString(4);total=q.getLong(5);
        }
        String codigo(){return token.substring(0,8).toUpperCase(java.util.Locale.ROOT);}
    }
    private static final String PEDIDOS_SQL="SELECT p.venta_id,p.token,p.cliente,p.cantidad_lineas,v.fecha,v.total_cent "
        +"FROM negocio_pedidos p JOIN negocio_ventas v ON v.id=p.venta_id";
    static boolean hayPedidos(Context c){
        if(!hayComprobantes(c))return false;
        try(Cursor q=Registro.db(c).rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name='negocio_pedidos'",null)){
            return q.moveToFirst();
        }
    }
    static Pedido pedido(SQLiteDatabase db,String token){
        try(Cursor q=db.rawQuery(PEDIDOS_SQL+" WHERE p.token=?",new String[]{token})){
            return q.moveToFirst()?new Pedido(q):null;
        }
    }
    static Pedido pedidoVenta(SQLiteDatabase db,long ventaId){
        try(Cursor q=db.rawQuery(PEDIDOS_SQL+" WHERE p.venta_id=?",id(ventaId))){
            return q.moveToFirst()?new Pedido(q):null;
        }
    }
    static ArrayList<Pedido> pedidos(Context c){
        ArrayList<Pedido> resultado=new ArrayList<>();
        try(Cursor q=Registro.db(c).rawQuery(PEDIDOS_SQL+" ORDER BY v.id DESC LIMIT 100",null)){
            while(q.moveToNext())resultado.add(new Pedido(q));
        }
        return resultado;
    }
    static ArrayList<PedidoAgrupado.Linea> lineasPedido(Context c,Pedido pedido){
        ArrayList<PedidoAgrupado.Linea> resultado=new ArrayList<>();
        try(Cursor q=Registro.db(c).rawQuery("SELECT lote_id,concepto,cantidad,precio_cent FROM negocio_pedido_lineas "
                +"WHERE venta_id=? ORDER BY posicion",id(pedido.ventaId))){
            while(q.moveToNext())resultado.add(new PedidoAgrupado.Linea(q.isNull(0)?null:q.getLong(0),q.getString(1),q.getLong(2),q.getLong(3)));
        }
        return resultado;
    }
    static OperacionComprobante operacionPedido(SQLiteDatabase db,String token){
        try(Cursor q=db.rawQuery("SELECT tipo,huella,venta_id,movimiento_id FROM negocio_operaciones_pedido WHERE token=?",new String[]{token})){
            return q.moveToFirst()?new OperacionComprobante(q):null;
        }
    }
    static void reservarOperacionPedido(SQLiteDatabase db,String token,String tipo,String huella,long importe,String fecha,String cuenta){
        ContentValues v=new ContentValues();v.put("token",token);v.put("tipo",tipo);v.put("huella",huella);
        v.put("importe_cent",importe);v.put("fecha",fecha);v.put("cuenta_id",cuenta);
        db.insertOrThrow("negocio_operaciones_pedido",null,v);
    }
    static void finalizarOperacionPedido(SQLiteDatabase db,String token,long ventaId,String movimientoId){
        ContentValues v=new ContentValues();v.put("venta_id",ventaId);v.put("movimiento_id",movimientoId);
        if(db.update("negocio_operaciones_pedido",v,"token=?",new String[]{token})!=1)
            throw new IllegalStateException("No se pudo confirmar la operación del pedido.");
    }
    static final class CobroPedido {
        final ArrayList<Vinculo> vinculos;
        final BigInteger recibido;
        final int invalidados;
        CobroPedido(ArrayList<Vinculo> v){
            vinculos=v;BigInteger total=BigInteger.ZERO;int invalidos=0;
            for(Vinculo n:v)if(n.vigente)total=total.add(BigInteger.valueOf(n.monto));else invalidos++;
            recibido=total;invalidados=invalidos;
        }
    }
    static CobroPedido cobroPedido(Context c,Pedido p){
        SQLiteDatabase db=Registro.db(c);ArrayList<Vinculo> vinculos=new ArrayList<>();
        HashMap<String,Boolean> creditos=new HashMap<>();
        // Reconciliación conservadora: importe, fecha y cuenta deben seguir coincidiendo exactamente con la operación.
        try(Cursor q=db.rawQuery("SELECT m.id,m.tipo,m.fecha,m.motivo,n.cent,v.cuenta_destino_id,m.monto_cent,"
                +"o.fecha,o.importe_cent,o.cuenta_id FROM negocio_cobros n JOIN movimientos m ON m.id=n.movimiento_id "
                +"LEFT JOIN negocio_cobros_vigentes v ON v.venta_id=n.venta_id AND v.movimiento_id=n.movimiento_id "
                +"LEFT JOIN negocio_operaciones_pedido o ON o.venta_id=n.venta_id AND o.movimiento_id=n.movimiento_id "
                +"WHERE n.venta_id=? ORDER BY m.fecha DESC,m.id",id(p.ventaId))){
            while(q.moveToNext()){
                String cuenta=q.getString(5);
                boolean vigente=cuenta!=null&&!q.isNull(7)&&!q.isNull(8)&&!q.isNull(9)
                    &&q.getLong(4)==q.getLong(6)&&q.getLong(4)==q.getLong(8)
                    &&q.getString(2).equals(q.getString(7))&&cuenta.equals(q.getString(9))
                    &&q.getString(2).compareTo(dia())<=0&&!creditos.computeIfAbsent(cuenta,x->CatalogoLocal.esCredito(db,x));
                vinculos.add(new Vinculo(q,vigente));
            }
        }
        return new CobroPedido(vinculos);
    }

    static ArrayList<MovimientoNegocio> ingresosCoincidentes(SQLiteDatabase db,String cuenta,long total,String fecha) {
        ArrayList<MovimientoNegocio> lista=new ArrayList<>();
        try(Cursor q=db.rawQuery("SELECT m.id,m.tipo,m.fecha,m.motivo,m.monto_cent FROM negocio_mov_valido m "
                + "WHERE m.tipo='ingreso' AND m.cuenta_destino_id=? AND m.fecha=? AND m.monto_cent=? "
                + "AND NOT EXISTS(SELECT 1 FROM negocio_cobros n WHERE n.movimiento_id=m.id) "
                + "AND NOT EXISTS(SELECT 1 FROM negocio_comprobantes c WHERE c.movimiento_original_id=m.id) "
                + "AND NOT EXISTS(SELECT 1 FROM negocio_operaciones_comprobante o WHERE o.movimiento_id=m.id) "
                + "AND NOT EXISTS(SELECT 1 FROM negocio_operaciones_pedido o WHERE o.movimiento_id=m.id) "
                + "ORDER BY m.id LIMIT 100",new String[]{cuenta,fecha,Long.toString(total)})) {
            while(q.moveToNext()) lista.add(new MovimientoNegocio(q));
        }
        return lista;
    }

    static String dia() { return LocalDate.now(Registro.BOGOTA).toString(); }

    static ArrayList<Producto> productos(Context c) {
        ArrayList<Producto> resultado=new ArrayList<>();
        try (Cursor q=Registro.db(c).rawQuery("SELECT id,nombre FROM negocio_productos ORDER BY nombre",null)) {
            while(q.moveToNext()) resultado.add(new Producto(q.getLong(0),q.getString(1)));
        }
        return resultado;
    }

    static Producto crearProducto(Context c, String nombre) {
        ContentValues v=new ContentValues(); v.put("nombre",nombre.trim());
        long id=Registro.db(c).insertOrThrow("negocio_productos",null,v);
        return new Producto(id,nombre.trim());
    }

    static ArrayList<MovimientoNegocio> movimientos(Context c, Venta venta) {
        SQLiteDatabase db=Registro.db(c);
        ArrayList<MovimientoNegocio> resultado=new ArrayList<>();
        HashMap<String,Boolean> creditos=new HashMap<>();
        String filtro=venta==null ? "" : " AND tipo='ingreso' AND fecha>=? AND cuenta_destino_id IS NOT NULL";
        String[] args=venta==null ? new String[]{dia()} : new String[]{dia(),venta.fecha};
        try (Cursor q=db.rawQuery("SELECT id,tipo,fecha,motivo,monto_cent,cuenta_destino_id "
                + "FROM negocio_mov_valido WHERE fecha<=?" + filtro + " ORDER BY fecha DESC,id LIMIT 200",args)) {
            while(q.moveToNext()) {
                String cuenta=q.getString(5);
                if (venta==null || cuenta!=null && !creditos.computeIfAbsent(cuenta,id->CatalogoLocal.esCredito(db,id)))
                    resultado.add(new MovimientoNegocio(q));
            }
        }
        return resultado;
    }

    static ArrayList<Vinculo> margen(Context c, Producto producto) {
        ArrayList<Vinculo> resultado=new ArrayList<>();
        try (Cursor q=Registro.db(c).rawQuery("SELECT m.id,m.tipo,m.fecha,m.motivo,n.cent,v.movimiento_id IS NOT NULL "
            + "FROM negocio_margen n JOIN movimientos m ON m.id=n.movimiento_id "
            + "LEFT JOIN negocio_margen_vigente v ON v.producto_id=n.producto_id AND v.movimiento_id=n.movimiento_id "
            + "WHERE n.producto_id=? ORDER BY m.fecha DESC,m.id", id(producto.id))) {
            while (q.moveToNext()) resultado.add(new Vinculo(q,q.getInt(5)!=0 && q.getString(2).compareTo(dia())<=0));
        }
        return resultado;
    }

    static void asignarMargen(Context c, Producto producto, MovimientoNegocio movimiento, long cent) {
        ContentValues v=new ContentValues(); v.put("producto_id",producto.id);
        v.put("movimiento_id",movimiento.id); v.put("cent",cent);
        Registro.db(c).replaceOrThrow("negocio_margen",null,v);
    }

    static void quitarMargen(Context c, Producto producto, Vinculo vinculo) {
        Registro.db(c).delete("negocio_margen","producto_id=? AND movimiento_id=?",
            new String[]{Long.toString(producto.id),vinculo.id});
    }

    static ArrayList<Lote> lotes(Context c, Producto producto) {
        ArrayList<Lote> resultado=new ArrayList<>();
        try (Cursor q=Registro.db(c).rawQuery("SELECT l.id,l.nota,l.fecha,l.costo_unitario_cent,l.unidades,"
            + "l.unidades-COALESCE((SELECT SUM(s.unidades) FROM negocio_salidas s WHERE s.lote_id=l.id),0) "
            + "FROM negocio_lotes l WHERE l.producto_id=? ORDER BY l.fecha DESC,l.id DESC", id(producto.id))) {
            while (q.moveToNext()) resultado.add(new Lote(q));
        }
        return resultado;
    }

    static void crearLote(Context c, Producto producto, String nota, long cantidad, long costo) {
        ContentValues v=new ContentValues(); v.put("producto_id",producto.id);
        v.put("nota",nota.trim()); v.put("fecha",dia()); v.put("unidades",cantidad); v.put("costo_unitario_cent",costo);
        Registro.db(c).insertOrThrow("negocio_lotes",null,v);
    }

    static void sacarLote(Context c, Lote lote, long cantidad) {
        ContentValues v=new ContentValues(); v.put("lote_id",lote.id);
        v.put("fecha",dia()); v.put("unidades",cantidad);
        Registro.db(c).insertOrThrow("negocio_salidas",null,v);
    }

    static ArrayList<Salida> salidas(Context c, Lote lote) {
        ArrayList<Salida> resultado=new ArrayList<>();
        try (Cursor q=Registro.db(c).rawQuery("SELECT fecha,unidades FROM negocio_salidas "
            + "WHERE lote_id=? ORDER BY id DESC LIMIT 30", id(lote.id))) {
            while (q.moveToNext()) resultado.add(new Salida(q));
        }
        return resultado;
    }

    static ArrayList<Venta> ventas(Context c) {
        ArrayList<Venta> resultado=new ArrayList<>();
        try (Cursor q=Registro.db(c).rawQuery("SELECT id,referencia,fecha,total_cent FROM negocio_ventas "
            + "ORDER BY fecha DESC,id DESC",null)) {
            while (q.moveToNext()) resultado.add(new Venta(q));
        }
        return resultado;
    }

    static void crearVenta(Context c, String ref, LocalDate fecha, long total) {
        ContentValues v=new ContentValues(); v.put("referencia",ref.trim());
        v.put("fecha",fecha.toString()); v.put("total_cent",total);
        Registro.db(c).insertOrThrow("negocio_ventas",null,v);
    }

    static ArrayList<Vinculo> cobros(Context c, Venta venta) {
        SQLiteDatabase db=Registro.db(c);
        ArrayList<Vinculo> resultado=new ArrayList<>();
        HashMap<String,Boolean> creditos=new HashMap<>();
        try (Cursor q=db.rawQuery("SELECT m.id,m.tipo,m.fecha,m.motivo,n.cent,v.cuenta_destino_id "
            + "FROM negocio_cobros n JOIN movimientos m ON m.id=n.movimiento_id "
            + "LEFT JOIN negocio_cobros_vigentes v ON v.venta_id=n.venta_id AND v.movimiento_id=n.movimiento_id "
            + "WHERE n.venta_id=? ORDER BY m.fecha DESC,m.id", id(venta.id))) {
            while (q.moveToNext()) {
                String cuenta=q.getString(5);
                resultado.add(new Vinculo(q,cuenta!=null && q.getString(2).compareTo(dia())<=0
                    && !creditos.computeIfAbsent(cuenta,x->CatalogoLocal.esCredito(db,x))));
            }
        }
        return resultado;
    }

    static void vincularCobro(Context c, Venta venta, MovimientoNegocio movimiento, long cent) {
        SQLiteDatabase db=Registro.db(c);
        if(hayPedidos(c)&&pedidoVenta(db,venta.id)!=null)
            throw new IllegalArgumentException("Usa Registrar abono en el pedido agrupado.");
        db.beginTransaction();
        try {
            try (Cursor q=db.rawQuery("SELECT cuenta_destino_id FROM negocio_mov_valido WHERE id=? AND fecha<=? "
                    + "AND tipo='ingreso' AND cuenta_destino_id IS NOT NULL",new String[]{movimiento.id,dia()})) {
                if (!q.moveToFirst() || CatalogoLocal.esCredito(db,q.getString(0)))
                    throw new IllegalArgumentException("Selecciona un ingreso recibido en una cuenta o en caja.");
            }
            ContentValues v=new ContentValues(); v.put("venta_id",venta.id);
            v.put("movimiento_id",movimiento.id); v.put("cent",cent);
            db.replaceOrThrow("negocio_cobros",null,v);
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }

    static void quitarCobro(Context c, Venta venta, Vinculo vinculo) {
        if(hayPedidos(c)&&pedidoVenta(Registro.db(c),venta.id)!=null)
            throw new IllegalArgumentException("El cobro del pedido conserva su historial.");
        Registro.db(c).delete("negocio_cobros","venta_id=? AND movimiento_id=?",
            new String[]{Long.toString(venta.id),vinculo.id});
    }

    static final class Recorrido {
        final String fecha, nota;
        final long centesimasKm, tarifa;
        Recorrido(Cursor q) {
            fecha=q.getString(0); nota=q.getString(1); centesimasKm=q.getLong(2); tarifa=q.getLong(3);
        }
    }

    static void guardarRecorrido(Context c, String nota, long centKm, long tarifa) {
        ContentValues v=new ContentValues(); v.put("fecha",dia()); v.put("nota",nota.trim());
        v.put("distancia_cent_km",centKm); v.put("tarifa_cent_km",tarifa);
        Registro.db(c).insertOrThrow("negocio_recorridos",null,v);
    }

    static ArrayList<Recorrido> recorridos(Context c) {
        ArrayList<Recorrido> resultado=new ArrayList<>();
        try (Cursor q=Registro.db(c).rawQuery("SELECT fecha,nota,distancia_cent_km,tarifa_cent_km "
                + "FROM negocio_recorridos ORDER BY id DESC LIMIT 30",null)) {
            while(q.moveToNext()) resultado.add(new Recorrido(q));
        }
        return resultado;
    }

    private static String[] id(long id) { return new String[]{Long.toString(id)}; }
}
