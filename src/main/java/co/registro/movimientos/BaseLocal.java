package co.registro.movimientos;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

final class BaseLocal extends SQLiteOpenHelper {
    private static final String[] MIGRACIONES = {
        "001_inicial.sql", "002_catalogo.sql", "003_vigencias.sql", "004_android.sql",
        "005_v15_presupuestos_reglas.sql", "006_catalogo_monedas_gmf.sql",
        "007_cuentas_rapidas.sql", "008_gestion_cuentas.sql", "009_naturaleza_cuentas_gmf.sql",
        "010_entidades_perfil_gmf.sql", "011_alcancias.sql", "012_uvt_2027.sql", "013_titularidad_gmf.sql", "014_etiquetas.sql", "015_recurrencias.sql", "016_periodos_presupuesto.sql", "017_listas_movimientos.sql",
        "018_catalogo_categorias.sql", "019_uvt_dian_local.sql", "020_datos_publicos.sql", "021_organizacion_movimientos.sql", "022_detalle_financiero.sql", "023_trazabilidad_review.sql", "024_auditoria.sql", "025_tanda_calidad.sql", "026_tanda_credito.sql", "027_seguimiento_local.sql", "028_negocio_revision.sql", "029_operacion_local.sql", "032_tanda_analitica.sql", "034_fichas_tarjeta.sql", "035_ciclos_tarjeta.sql", "036_comprobantes_negocio.sql", "037_abonos_comprobantes.sql", "038_intercambio_cuentas_meta.sql", "039_pedidos_agrupados.sql", "040_perfil_cuentas.sql"
    };
    static final int VERSION = MIGRACIONES.length;
    static int version(Context contexto) { return CanalApp.esPruebas(contexto) ? VERSION : 21; }
    static final int APPLICATION_ID = 0x4D4D3038;
    private final Context contexto;

    BaseLocal(Context contexto) {
        super(contexto, "mi-dinero.sqlite", null, version(contexto));
        this.contexto = contexto;
    }

    @Override public void onConfigure(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        if (CanalApp.esReview(contexto)) {
            // Las cuentas de ejemplo de la migración 004 se descartan solo al crear una base nueva.
            aplicar(contexto, db, 0, 4);
            db.delete("cuentas", null, null);
            aplicar(contexto, db, 4, version(contexto));
            Registro.asegurarCatalogoEfectivo(db, true);
            db.execSQL("INSERT INTO preferencias(clave,valor) VALUES ('configuracion_inicial_review','cuentas')");
        } else {
            aplicar(contexto, db, 0, version(contexto));
        }
        db.execSQL("PRAGMA application_id=" + APPLICATION_ID);
    }

    @Override public void onUpgrade(SQLiteDatabase db, int anterior, int nueva) {
        aplicar(contexto, db, anterior, nueva);
    }

    static void aplicar(Context contexto, SQLiteDatabase db, int anterior, int nueva) {
        if (anterior < 0 || anterior > nueva || nueva > VERSION) {
            throw new IllegalArgumentException("Versión SQLite incompatible");
        }
        for (int i = anterior; i < nueva; i++) {
            if ("013_titularidad_gmf.sql".equals(MIGRACIONES[i])) agregarNombreTitular(db);
            if ("021_organizacion_movimientos.sql".equals(MIGRACIONES[i])) agregarContextoPersonal(db);
            ejecutar(contexto, db, MIGRACIONES[i]);
        }
    }

    private static void agregarNombreTitular(SQLiteDatabase db) {
        try (Cursor columnas = db.rawQuery("PRAGMA table_info(cuentas)", null)) {
            while (columnas.moveToNext()) if ("nombre_titular".equals(columnas.getString(1))) return;
        }
        db.execSQL("ALTER TABLE cuentas ADD COLUMN nombre_titular TEXT NOT NULL DEFAULT ''");
    }

    private static void agregarContextoPersonal(SQLiteDatabase db) {
        try (Cursor columnas = db.rawQuery("PRAGMA table_info(movimientos)", null)) {
            while (columnas.moveToNext()) if ("contexto_personal".equals(columnas.getString(1))) return;
        }
        db.execSQL("ALTER TABLE movimientos ADD COLUMN contexto_personal TEXT NOT NULL DEFAULT '' "
            + "CHECK (contexto_personal IN ('','trabajo','personal'))");
    }

    private static void ejecutar(Context contexto, SQLiteDatabase db, String archivo) {
        try (BufferedReader lector = new BufferedReader(new InputStreamReader(
                contexto.getAssets().open(archivo), StandardCharsets.UTF_8))) {
            StringBuilder sentencia = new StringBuilder();
            boolean disparador = false;
            for (String linea; (linea = lector.readLine()) != null;) {
                String parte = linea.trim();
                if (parte.isEmpty() || parte.startsWith("--")) continue;
                if (sentencia.length() == 0) disparador = parte.startsWith("CREATE TRIGGER ");
                sentencia.append(parte).append('\n');
                if (disparador ? parte.endsWith("END;") : parte.endsWith(";")) {
                    db.execSQL(sentencia.toString());
                    sentencia.setLength(0);
                }
            }
            if (sentencia.length() != 0) throw new IllegalStateException("SQL incompleto: " + archivo);
        } catch (IOException error) {
            throw new IllegalStateException("No se pudo abrir " + archivo, error);
        }
    }
}
