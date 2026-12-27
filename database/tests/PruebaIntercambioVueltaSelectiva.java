package co.registro.movimientos;
import java.nio.file.*;
import java.util.*;
import static co.registro.movimientos.IntercambioFormato.*;

/** Fixtures sintéticas emitidas por el modelo Java Android88 y el modelo Swift Apple87 reales. */
public final class PruebaIntercambioVueltaSelectiva {
    public static void main(String[] args)throws Exception{
        Path fixture=Path.of("database/tests/fixtures");
        Documento a=leer(Files.readString(fixture.resolve("intercambio-selectivo-android-v1.json")));
        Documento b=leer(Files.readString(fixture.resolve("intercambio-selectivo-apple-v1.json")));
        if(!a.cuentas.equals(b.cuentas)||!a.movimientos.equals(b.movimientos))
            throw new AssertionError("Android → Swift → Android debe conservar todos los campos v1, incluso nulos omitidos");
        long saldo=n(b.cuentas.get(0),"saldoInicialCent");
        int pendientes=0;
        for(Map<String,Object> m:b.movimientos) {
            if("confirmado".equals(s(m,"estado")))saldo-=n(m,"importeCent");
            else if("por_confirmar".equals(s(m,"estado"))&&n(m,"importeCent")==1250)pendientes++;
        }
        if(b.cuentas.size()!=1||b.movimientos.size()!=2||saldo!=95000||pendientes!=1)
            throw new AssertionError("Subconjunto o saldo confirmado no conservado");
        System.out.println("Android Java → Apple Swift → Android Java, selección: cuenta1/mov2, saldo 95000¢, importe pendiente 1250¢ excluido: OK.");
    }
}
