package co.registro.movimientos;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

final class BaseLocal extends SQLiteOpenHelper {
    private static final String[] MIGRACIONES = {
        "001_inicial.sql", "002_catalogo.sql", "003_vigencias.sql", "004_android.sql"
    };
    private final Context contexto;

    BaseLocal(Context contexto) {
        super(contexto, "mi-dinero.sqlite", null, MIGRACIONES.length);
        this.contexto = contexto;
    }

    @Override public void onConfigure(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        onUpgrade(db, 0, MIGRACIONES.length);
        db.execSQL("PRAGMA application_id=1296904248");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int anterior, int nueva) {
        for (int i = anterior; i < nueva; i++) aplicar(db, MIGRACIONES[i]);
    }

    private void aplicar(SQLiteDatabase db, String archivo) {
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
