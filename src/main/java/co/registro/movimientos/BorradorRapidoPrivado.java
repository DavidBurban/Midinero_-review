package co.registro.movimientos;

import android.content.Context;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Un único borrador local opcional; nunca participa en la base ni en sus copias. */
final class BorradorRapidoPrivado {
    private final AtomicFile archivo;

    BorradorRapidoPrivado(Context contexto) {
        archivo = new AtomicFile(new File(contexto.getNoBackupFilesDir(), "editor_rapido_review_v1"));
    }

    AccesoRegistroReview.BorradorLocal leer() {
        try {
            if (archivo.getBaseFile().length() > 512) { descartar(); return null; }
            AccesoRegistroReview.BorradorLocal borrador = AccesoRegistroReview.BorradorLocal.leer(
                new String(archivo.readFully(), StandardCharsets.UTF_8), System.currentTimeMillis());
            if (borrador == null) descartar();
            return borrador;
        } catch (IOException e) {
            return null;
        }
    }

    boolean guardar(AccesoRegistroReview.BorradorLocal borrador) {
        FileOutputStream salida = null;
        try {
            salida = archivo.startWrite();
            salida.write(borrador.serializar().getBytes(StandardCharsets.UTF_8));
            archivo.finishWrite(salida);
            return true;
        } catch (IOException e) {
            if (salida != null) archivo.failWrite(salida);
            return false;
        }
    }

    void descartar() { archivo.delete(); }
}
