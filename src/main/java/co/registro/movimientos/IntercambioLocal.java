package co.registro.movimientos;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.time.LocalDate;
import java.util.*;
import org.json.JSONException;
import static co.registro.movimientos.IntercambioFormato.*;

/** Merge aditivo. No reemplaza ni elimina datos existentes ni aplica importes al banco. */
final class IntercambioLocal {
    private IntercambioLocal(){}
    static final class Vista {
        final Documento doc;
        final int cuentasNuevas,cuentasIguales,movimientosNuevos,movimientosIguales;
        Vista(Documento d,int cn,int ci,int mn,int mi){
            doc=d;cuentasNuevas=cn;cuentasIguales=ci;movimientosNuevos=mn;movimientosIguales=mi;
        }
        boolean mismaCantidad(Vista v) {
            return cuentasNuevas==v.cuentasNuevas && cuentasIguales==v.cuentasIguales
                && movimientosNuevos==v.movimientosNuevos && movimientosIguales==v.movimientosIguales;
        }
    }
    private static final class Actuales {
        final Map<String,Map<String,Object>> cuentas=new LinkedHashMap<>(), movs=new LinkedHashMap<>();
        final Set<String> incompatiblesCuenta=new HashSet<>(), incompatiblesMov=new HashSet<>(), nombres=new HashSet<>();
        int movsNoExportables,eliminados;
        final List<IntercambioSeleccion.Cuenta> catalogo=new ArrayList<>();
        final List<IntercambioSeleccion.Fila> filas=new ArrayList<>();
    }
    private static String tipoCuenta(String banco,String producto) {
        if("efectivo".equals(banco))return "efectivo";
        switch(canonNombre(producto)){
            case "ahorros":case "cuenta de ahorros":return "ahorros";
            case "corriente":case "cuenta corriente":return "corriente";
            case "depósito de bajo monto":case "deposito de bajo monto":return "bajo";
            case "depósito ordinario":case "deposito ordinario":return "ordinario";
            case "sin definir":return "sin_definir";
            default:return null;
        }
    }
    private static String z(Cursor q,int i){return q.isNull(i)?"":q.getString(i);}
    private static Actuales actuales(SQLiteDatabase db) { return actuales(db,true); }
    private static Actuales actuales(SQLiteDatabase db,boolean incluirMovimientos) {
        Actuales a=new Actuales();
        try(Cursor q=db.rawQuery("SELECT c.id,c.nombre,b.id,b.nombre,t.nombre,COALESCE(mc.moneda,'COP'),c.nombre_titular,"
                +"(c.activa=1 AND t.activo=1 AND b.activo=1),COALESCE(si.monto_cent,0),si.fecha,"
                +"x.nombre,x.entidad,x.tipo,x.uso,x.alias_local,x.entidad_local,x.tipo_local,x.saldo_local_cent,x.fecha_local,x.fecha_portable "
                +"FROM cuentas c JOIN tipos_cuenta t ON c.tipo_id=t.id JOIN bancos b ON t.banco_id=b.id "
                +"LEFT JOIN monedas_cuentas mc ON mc.cuenta_id=c.id LEFT JOIN cuentas_saldo_inicial si ON si.cuenta_id=c.id "
                +"LEFT JOIN intercambio_cuentas_meta x ON x.cuenta_id=c.id ORDER BY c.id",null)){
            while(q.moveToNext()){
                String id=q.getString(0),alias=q.getString(1),entidad=q.getString(3),producto=q.getString(4),tipo=tipoCuenta(q.getString(2),producto);
                String nombre=entidad+" · "+producto+("Principal".equals(alias)?"":" · "+alias);
                String uso=q.isNull(13)?"sin_clasificar":q.getString(13),fecha=q.getString(9);
                if(!q.isNull(10)&&alias.equals(q.getString(14))&&entidad.equals(q.getString(15))&&producto.equals(q.getString(16))){
                    nombre=q.getString(10);entidad=q.getString(11);tipo=q.getString(12);
                }
                if(!q.isNull(10) && q.getLong(8)==q.getLong(17) && Objects.equals(fecha,q.getString(18)))fecha=q.getString(19);
                a.nombres.add(canonNombre(nombre));
                String moneda=q.getString(5);
                String motivo=CatalogoLocal.esCredito(db,id)?"Tarjeta o cuenta de crédito":
                    !"COP".equals(moneda)?"Moneda "+moneda+" no compatible":
                    tipo==null?"Tipo de cuenta no compatible":null;
                if(motivo!=null){
                    a.catalogo.add(IntercambioSeleccion.Cuenta.incompatible(id,nombre,moneda,motivo));
                    a.incompatiblesCuenta.add(id);continue;
                }
                Map<String,Object> cuenta=mapa("id",id,"nombre",nombre,"entidad",entidad,"tipo",tipo,
                    "moneda","COP","titular",z(q,6),"uso",uso,"activa",q.getInt(7)!=0,
                    "saldoInicialCent",q.getLong(8),"fechaSaldoInicial",fecha);
                a.catalogo.add(IntercambioSeleccion.Cuenta.validar(cuenta));
                a.cuentas.put(id,cuenta);
            }
        }
        if(!incluirMovimientos)return a;
        try(Cursor q=db.rawQuery("SELECT m.id,m.tipo,m.estado,m.fecha,m.monto_cent,m.cuenta_origen_id,m.cuenta_destino_id,"
                +"m.motivo,cat.nombre,m.medio_legacy,m.contexto_personal,COALESCE(mm.moneda,'COP'),m.eliminado_ms,m.transferencia_id "
                +"FROM movimientos m LEFT JOIN categorias cat ON cat.id=m.categoria_id "
                +"LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=m.id ORDER BY m.id",null)){
            while(q.moveToNext()){
                String id=q.getString(0);
                if(!q.isNull(12)){a.incompatiblesMov.add(id);a.eliminados++;continue;}
                String estado=q.getString(2);
                Map<String,Object> movimiento=mapa("id",id,"tipo",q.getString(1),
                    "estado","completo".equals(estado)?"confirmado":"parcial".equals(estado)?"pendiente":estado,
                    "fecha",q.getString(3),"importeCent",q.getLong(4),"origenId",q.getString(5),"destinoId",q.getString(6),
                    "concepto",z(q,7),"categoria",z(q,8),"medio",z(q,9),"contexto",z(q,10));
                String moneda=q.getString(11);
                a.filas.add(new IntercambioSeleccion.Fila(movimiento,moneda,q.getString(13)));
                if(!"COP".equals(moneda)){a.incompatiblesMov.add(id);a.movsNoExportables++;continue;}
                a.movs.put(id,movimiento);
            }
        }
        return a;
    }
    static String exportar(Context c) throws JSONException {
        synchronized(Registro.class){
            Actuales a=actuales(Registro.db(c));
            if(!a.incompatiblesCuenta.isEmpty() || a.movsNoExportables>0)
                throw new IllegalArgumentException("Hay cuentas o movimientos de tipo/moneda incompatible. No se omitirán datos: usa tu respaldo completo MDC y espera soporte para tarjetas, divisas u otros tipos.");
            return escribir(new Documento(new ArrayList<>(a.cuentas.values()),new ArrayList<>(a.movs.values())));
        }
    }
    static List<IntercambioSeleccion.Cuenta> catalogoExportacion(Context c) {
        synchronized(Registro.class){
            return Collections.unmodifiableList(new ArrayList<>(actuales(Registro.db(c),false).catalogo));
        }
    }
    static IntercambioSeleccion.Plan prepararExportacion(Context c,Set<String> seleccion) throws JSONException {
        synchronized(Registro.class){
            SQLiteDatabase db=Registro.db(c);
            LocalDate corte=LocalDate.now(Registro.BOGOTA);
            Actuales a=actuales(db);
            IntercambioSeleccion.Plan p=IntercambioSeleccion.preparar(a.catalogo,a.filas,a.eliminados,seleccion);
            Map<String,Long> locales=new LinkedHashMap<>();
            try {
                for(CuentasLocales.Saldo saldo:CuentasLocales.saldos(db,corte))
                    if(seleccion.contains(saldo.id)&&"COP".equals(saldo.moneda)&&!saldo.credito)
                        locales.put(saldo.id,saldo.total);
            }catch(android.database.sqlite.SQLiteException ex){
                // Si no se puede calcular el saldo local (p.ej. SUM fuera de rango),
                // la comparación lo dice explícitamente; no adivina ni convierte.
                locales.clear();
            }
            return p.conSaldos(locales,corte);
        }
    }
    static Vista previsualizar(Context c,Documento doc) {
        synchronized(Registro.class){return plan(actuales(Registro.db(c)),doc);}
    }
    private static Vista plan(Actuales a,Documento d){
        int cn=0,ci=0,mn=0,mi=0;
        for(Map<String,Object> c:d.cuentas){
            String id=s(c,"id"),nombre=canonNombre(s(c,"nombre"));
            Map<String,Object> v=a.cuentas.get(id);
            if(a.incompatiblesCuenta.contains(id) || v!=null&&!v.equals(c))
                throw new IllegalArgumentException("Una cuenta con el mismo ID tiene datos distintos. No se importará nada.");
            if(v!=null)ci++;
            else {
                if(a.nombres.contains(nombre))
                    throw new IllegalArgumentException("Ya hay una cuenta con el mismo nombre y otro ID. No se combinará automáticamente.");
                cn++;
            }
        }
        for(Map<String,Object> m:d.movimientos){
            String id=s(m,"id");
            Map<String,Object> v=a.movs.get(id);
            if(a.incompatiblesMov.contains(id) || v!=null&&!v.equals(m))
                throw new IllegalArgumentException("Un movimiento con el mismo ID es distinto, no compatible o se eliminó antes. No se importará nada.");
            if(v!=null)mi++;else mn++;
        }
        return new Vista(d,cn,ci,mn,mi);
    }
    static Vista aplicar(Context c,Vista previa) {
        if(!CanalApp.esPruebas(c))throw new IllegalStateException("Intercambio no disponible en esta edición.");
        Vista actual;
        synchronized(Registro.class) {
            SQLiteDatabase db=Registro.db(c);db.beginTransaction();
            try{
                Actuales a=actuales(db);actual=plan(a,previa.doc);
                if(!actual.mismaCantidad(previa))throw new IllegalArgumentException("Los datos cambiaron desde la vista previa. Abre el archivo otra vez.");
                for(Map<String,Object> cuenta:previa.doc.cuentas)if(!a.cuentas.containsKey(s(cuenta,"id")))insertarCuenta(db,cuenta);
                for(Map<String,Object> mov:previa.doc.movimientos)if(!a.movs.containsKey(s(mov,"id")))insertarMovimiento(db,mov);
                db.setTransactionSuccessful();
            }finally{db.endTransaction();}
        }
        if(actual.cuentasNuevas+actual.movimientosNuevos>0)Registro.notificarCambios(c);
        return actual;
    }
    private static String buscarBanco(SQLiteDatabase db,String entidad){
        try(Cursor q=db.rawQuery("SELECT id,activo FROM bancos WHERE nombre=? COLLATE NOCASE ORDER BY id",new String[]{entidad})){
            if(q.moveToFirst()){String id=q.getString(0);int activo=q.getInt(1);
                if(q.moveToNext()||activo==0)throw new IllegalArgumentException("La entidad local es ambigua o inactiva.");
                return id;}
        }
        String id="int_b_"+ComprobanteVenta.huella(entidad).substring(0,32);
        ContentValues v=new ContentValues();v.put("id",id);v.put("nombre",entidad);db.insertOrThrow("bancos",null,v);return id;
    }
    private static String buscarTipo(SQLiteDatabase db,String banco,String tipo){
        try(Cursor q=db.rawQuery("SELECT id,activo FROM tipos_cuenta WHERE banco_id=? AND nombre=? COLLATE NOCASE",new String[]{banco,tipo})){
            if(q.moveToFirst()){String id=q.getString(0);int activo=q.getInt(1);
                if(q.moveToNext()||activo==0)throw new IllegalArgumentException("El producto local es ambiguo o inactivo.");
                return id;}
        }
        String id="int_t_"+ComprobanteVenta.huella(banco,tipo).substring(0,32);
        ContentValues v=new ContentValues();v.put("id",id);v.put("banco_id",banco);v.put("nombre",tipo);
        db.insertOrThrow("tipos_cuenta",null,v);return id;
    }
    private static String producto(String tipo){
        switch(tipo){case "efectivo":return "Billetera física";case "bajo":return "Depósito de bajo monto";
            case "ordinario":return "Depósito ordinario";case "ahorros":return "Ahorros";case "corriente":return "Corriente";
            default:return "Sin definir";}
    }
    private static void insertarCuenta(SQLiteDatabase db,Map<String,Object> c){
        String id=s(c,"id"),tipo=s(c,"tipo"),nombre=s(c,"nombre"),entidad=s(c,"entidad");
        String entidadLocal="efectivo".equals(tipo)?"Efectivo":entidad.trim().isEmpty()?"Importado":entidad;
        String tipoLocal=producto(tipo),banco=buscarBanco(db,entidadLocal),idTipo=buscarTipo(db,banco,tipoLocal);
        try(Cursor q=db.rawQuery("SELECT b.nombre,t.nombre FROM tipos_cuenta t JOIN bancos b ON b.id=t.banco_id WHERE t.id=?",new String[]{idTipo})){
            if(!q.moveToFirst())throw new IllegalStateException("No se pudo verificar el catálogo local.");
            entidadLocal=q.getString(0);tipoLocal=q.getString(1);
        }
        ContentValues v=new ContentValues();v.put("id",id);v.put("tipo_id",idTipo);v.put("nombre",nombre);
        v.put("activa",b(c,"activa")?1:0);v.put("nombre_titular",s(c,"titular"));db.insertOrThrow("cuentas",null,v);
        long saldo=n(c,"saldoInicialCent");String fecha=s(c,"fechaSaldoInicial"),fechaLocal=fecha;
        if(saldo!=0 && fechaLocal==null)fechaLocal="0001-01-01";
        if(fechaLocal!=null){ContentValues si=new ContentValues();si.put("cuenta_id",id);
            si.put("fecha",fechaLocal);si.put("monto_cent",saldo);db.insertOrThrow("cuentas_saldo_inicial",null,si);}
        // El titular se conserva como nombre anotado; no se inventa una elección de exención GMF.
        ContentValues meta=new ContentValues();meta.put("cuenta_id",id);meta.put("nombre",nombre);meta.put("entidad",entidad);
        meta.put("tipo",tipo);meta.put("uso",s(c,"uso"));meta.put("alias_local",nombre);meta.put("entidad_local",entidadLocal);
        meta.put("tipo_local",tipoLocal);meta.put("saldo_local_cent",saldo);meta.put("fecha_local",fechaLocal);meta.put("fecha_portable",fecha);
        db.insertOrThrow("intercambio_cuentas_meta",null,meta);
    }
    private static String categoria(SQLiteDatabase db,String nombre){
        if(nombre.isEmpty())return null;
        try(Cursor q=db.rawQuery("SELECT id FROM categorias WHERE nombre=?",new String[]{nombre})){
            if(q.moveToFirst())return q.getString(0);}
        String id="int_cat_"+ComprobanteVenta.huella(nombre).substring(0,32);
        ContentValues v=new ContentValues();v.put("id",id);v.put("nombre",nombre);db.insertOrThrow("categorias",null,v);return id;
    }
    private static void insertarMovimiento(SQLiteDatabase db,Map<String,Object> m){
        ContentValues v=new ContentValues();v.put("id",s(m,"id"));v.put("tipo",s(m,"tipo"));v.put("fecha",s(m,"fecha"));
        v.put("registrado_ms",LocalDate.parse(s(m,"fecha")).atStartOfDay(Registro.BOGOTA).toInstant().toEpochMilli());
        v.put("monto_cent",n(m,"importeCent"));v.put("cuenta_origen_id",s(m,"origenId"));v.put("cuenta_destino_id",s(m,"destinoId"));
        v.put("categoria_id",categoria(db,s(m,"categoria")));v.put("motivo",s(m,"concepto"));
        String estado=s(m,"estado");v.put("estado","confirmado".equals(estado)?"completo":"pendiente".equals(estado)?"parcial":estado);
        v.put("medio_legacy",s(m,"medio"));v.put("canal_legacy","Intercambio");v.put("contexto_personal",s(m,"contexto"));
        db.insertOrThrow("movimientos",null,v);
    }
}
