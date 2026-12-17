package co.registro.movimientos;

import android.content.Context;
import java.io.IOException;
import java.util.function.BooleanSupplier;

final class VozEmpaquetada {
    private VozEmpaquetada() {}

    static String escuchar(Context contexto, BooleanSupplier detener, Runnable listo) throws IOException {
        throw new IOException("El modelo de voz está disponible en Review.");
    }
}
