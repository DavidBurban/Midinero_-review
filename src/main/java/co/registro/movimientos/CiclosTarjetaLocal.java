package co.registro.movimientos;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Objects;

final class CiclosTarjetaLocal {
    private static final String TABLA="tarjeta_ciclo";
    static final String PREFIJO="ciclo-tarjeta/";
    private static final String CONSULTA="SELECT c.id,c.ficha_id,f.nombre,f.moneda,c.fecha_corte,c.fecha_limite,"
        +"c.pago_cent,c.estado,c.manual_id FROM tarjeta_ciclo c JOIN ficha_tarjeta f ON f.id=c.ficha_id";
    private CiclosTarjetaLocal() {}
    static boolean disponible(Context c) {
        if(!CanalApp.esPruebas(c)) return false;
        try(Cursor r=Registro.db(c).rawQuery("SELECT 1 FROM sqlite_master WHERE name=? AND type='table'",new String[]{TABLA})){
            return r.moveToFirst();
        }
    }
    private static CicloPagoTarjeta ciclo(Cursor r) {
        return new CicloPagoTarjeta(r.getString(0),r.getString(1),r.getString(2),r.getString(3),
            r.isNull(4)?null:LocalDate.parse(r.getString(4)),r.isNull(5)?null:LocalDate.parse(r.getString(5)),
            r.isNull(6)?null:r.getLong(6),r.getString(7),r.getString(8));
    }
    private static CicloPagoTarjeta buscar(SQLiteDatabase db,String id) {
        try(Cursor r=db.rawQuery(CONSULTA+" WHERE c.id=?",new String[]{id})){return r.moveToFirst()?ciclo(r):null;}
    }
    static ArrayList<CicloPagoTarjeta> listar(Context c,String tarjeta) {
        ArrayList<CicloPagoTarjeta> lista=new ArrayList<>();
        try(Cursor r=Registro.db(c).rawQuery(CONSULTA+" WHERE c.ficha_id=? ORDER BY c.fecha_corte DESC,c.id",
                new String[]{tarjeta})) {
            while(r.moveToNext())lista.add(ciclo(r));
        }
        return lista;
    }
    static boolean tieneCiclos(Context c,String tarjeta) {
        if(!disponible(c))return false;
        try(Cursor r=Registro.db(c).rawQuery("SELECT 1 FROM tarjeta_ciclo WHERE ficha_id=? LIMIT 1",new String[]{tarjeta})){
            return r.moveToFirst();
        }
    }
    static CicloPagoTarjeta poner(Context c,CicloPagoTarjeta previo,CicloPagoTarjeta nuevo) {
        synchronized(Registro.class) {
            SQLiteDatabase db=Registro.db(c);
            db.beginTransaction();
            CicloPagoTarjeta resultado;
            try {
                ContentValues v=new ContentValues();
                v.put("fecha_corte",nuevo.corte==null?null:nuevo.corte.toString());
                v.put("fecha_limite",nuevo.limite==null?null:nuevo.limite.toString());
                v.put("pago_cent",nuevo.pagoCent);
                if(previo==null) {
                    v.put("id",nuevo.id);v.put("ficha_id",nuevo.fichaId);v.put("estado","borrador");
                    db.insertOrThrow(TABLA,null,v);
                } else {
                    CicloPagoTarjeta actual=esperado(db,previo);
                    if(!actual.editable()||("pendiente".equals(actual.estado)
                        &&(!nuevo.tieneDatos()||!actual.corte.equals(nuevo.corte))))
                        throw new IllegalArgumentException("Un compromiso vigente conserva su corte y necesita fecha y monto positivos.");
                    if(db.update(TABLA,v,"id=?",new String[]{actual.id})!=1) throw new IllegalStateException("Ciclo no disponible.");
                }
                resultado=buscar(db,nuevo.id);
                db.setTransactionSuccessful();
            } finally {db.endTransaction();}
            Registro.notificarCambios(c);
            return resultado;
        }
    }
    private static CicloPagoTarjeta esperado(SQLiteDatabase db,CicloPagoTarjeta anterior) {
        CicloPagoTarjeta actual=buscar(db,anterior.id);
        if(actual==null||!actual.estado.equals(anterior.estado)||!Objects.equals(actual.corte,anterior.corte)
                ||!Objects.equals(actual.limite,anterior.limite)||!Objects.equals(actual.pagoCent,anterior.pagoCent)
                ||!Objects.equals(actual.manualId,anterior.manualId))
            throw new IllegalArgumentException("Este ciclo cambió. Vuelve a abrirlo antes de confirmar.");
        return actual;
    }

    static void activar(Context c,CicloPagoTarjeta previo,String manual) {
        synchronized(Registro.class) {
            SQLiteDatabase db=Registro.db(c);
            db.beginTransaction();
            try {
                CicloPagoTarjeta actual=buscar(db,previo.id);
                // Una repetición idéntica de la confirmación no crea otra obligación.
                if(actual!=null&&(("pendiente".equals(actual.estado)&&manual==null)
                        ||("vinculado".equals(actual.estado)&&Objects.equals(actual.manualId,manual)))) return;
                actual=esperado(db,previo);
                if(!"borrador".equals(actual.estado)||!actual.tieneDatos())
                    throw new IllegalArgumentException("Indica el corte, la fecha límite y el pago positivo que quieres comprometer.");
                ContentValues v=new ContentValues();
                if(manual==null) v.put("estado","pendiente");
                else {
                    boolean disponible=false;
                    for(Compromiso candidato:Registro.compromisos(c)) {
                        if(candidato.id.equals(manual)&&CicloPagoTarjeta.coincideManual(candidato,actual)){
                            disponible=true;break;
                        }
                    }
                    if(!disponible) throw new IllegalArgumentException("Ese compromiso cambió o ya está vinculado.");
                    v.put("estado","vinculado");v.put("manual_id",manual);
                }
                if(db.update(TABLA,v,"id=? AND estado='borrador'",new String[]{actual.id})!=1)
                    throw new IllegalStateException("Ciclo no disponible.");
                db.setTransactionSuccessful();
            } finally {db.endTransaction();}
            Registro.notificarCambios(c);
        }
    }
    static void quitarBorrador(Context c,String id) {
        synchronized(Registro.class) {
            Registro.db(c).delete(TABLA,"id=? AND estado='borrador'",new String[]{id});
        }
    }
    static void agregar(Context c,ArrayList<Compromiso> lista) {
        if(!disponible(c))return;
        HashMap<String,CicloPagoTarjeta> vinculados=new HashMap<>();
        try(Cursor r=Registro.db(c).rawQuery(CONSULTA+" WHERE c.estado<>'borrador' ORDER BY c.fecha_limite,c.id",null)) {
            while(r.moveToNext()) {
                CicloPagoTarjeta p=ciclo(r);
                if(p.manualId!=null)vinculados.put(p.manualId,p);
                else {
                    Compromiso convertido=p.comoCompromiso();
                    if(convertido!=null)lista.add(convertido);
                }
            }
        }
        for(int i=0;i<lista.size();i++){
            Compromiso actual=lista.get(i);
            CicloPagoTarjeta p=vinculados.get(actual.id);
            if(p!=null)lista.set(i,actual.asociarTarjeta(p.moneda,p.corte));
        }
    }
    static Compromiso asociado(Context c,CicloPagoTarjeta ciclo) {
        String id=ciclo.manualId==null?PREFIJO+ciclo.id:ciclo.manualId;
        for(Compromiso x:Registro.compromisos(c))if(x.id.equals(id))return x;
        return null;
    }
    static boolean gestionado(Context c,String id) {
        if(!disponible(c))return false;
        if(id.startsWith(PREFIJO))return true;
        try(Cursor r=Registro.db(c).rawQuery("SELECT 1 FROM tarjeta_ciclo WHERE manual_id=?",new String[]{id})){
            return r.moveToFirst();
        }
    }
    static void validarMarcacion(Compromiso anterior,Compromiso propuesto) {
        if(anterior==null||anterior.terminado()||!anterior.esTarjeta()||propuesto.pagadas!=1||anterior.pagadas!=0
                ||propuesto.cuotaCent!=anterior.cuotaCent||propuesto.cuotas!=1
                ||!propuesto.primera.equals(anterior.primera)||!propuesto.nombre.equals(anterior.nombre)
                ||!Objects.equals(propuesto.limite,anterior.limite)
                ||!Objects.equals(propuesto.corteTarjeta,anterior.corteTarjeta)||!propuesto.moneda.equals(anterior.moneda))
            throw new IllegalArgumentException("El compromiso de tarjeta solo permite marcar el pago informado.");
    }
    static void marcarPropio(Context c,String compromiso) {
        ContentValues v=new ContentValues();v.put("estado","pagado");
        if(Registro.db(c).update(TABLA,v,"id=? AND estado='pendiente'",
                new String[]{compromiso.substring(PREFIJO.length())})!=1) throw new IllegalArgumentException("El ciclo ya cambió.");
        Registro.notificarCambios(c);
    }
}
