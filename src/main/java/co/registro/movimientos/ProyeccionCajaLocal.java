package co.registro.movimientos;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Solo consultas. Persiste exclusivamente lo que el usuario registra en las pantallas existentes. */
final class ProyeccionCajaLocal {
    private ProyeccionCajaLocal() {}

    static ProyeccionCaja.Plan leer(Context contexto, LocalDate hoy, LocalDate hasta) {
        synchronized (Registro.class) {
            return leerEstable(contexto, hoy, hasta);
        }
    }

    private static ProyeccionCaja.Plan leerEstable(Context contexto, LocalDate hoy, LocalDate hasta) {
        final String moneda = CatalogoLocal.COP;
        Set<String> noLiquidas = new HashSet<>();
        Set<String> liquidas = new HashSet<>();
        long saldo = 0;
        for (CuentasLocales.Saldo c : CuentasLocales.saldos(contexto, hoy)) {
            if (!c.activa || c.credito || !moneda.equals(c.moneda)) noLiquidas.add(c.id);
            else {
                liquidas.add(c.id);
                saldo = Math.addExact(saldo, Math.subtractExact(c.total, c.reservado));
            }
        }
        SQLiteDatabase db = Registro.db(contexto);
        Map<String, Set<LocalDate>> ocurrencias = new HashMap<>();
        ArrayList<ProyeccionCaja.Apunte> apuntes = new ArrayList<>();
        // Las reglas desactivadas no aportan nuevos pronósticos, ni borradores no confirmados.
        try (Cursor c = db.rawQuery("SELECT o.recurrencia_id,o.fecha,m.fecha,m.monto_cent,m.tipo,m.estado,"
                + "m.eliminado_ms,m.cuenta_origen_id,m.cuenta_destino_id,m.motivo,COALESCE(mm.moneda,'COP') "
                + "FROM ocurrencias_recurrentes o JOIN recurrencias r ON r.id=o.recurrencia_id "
                + "JOIN movimientos m ON m.id=o.movimiento_id LEFT JOIN monedas_movimientos mm ON mm.movimiento_id=m.id WHERE r.activa=1 AND r.moneda=? AND (o.fecha<=? OR m.fecha<=?) "
                + "ORDER BY m.fecha,o.recurrencia_id", new String[]{moneda,hasta.toString(),hasta.toString()})) {
            while (c.moveToNext()) {
                ocurrencias.computeIfAbsent(c.getString(0), id -> new HashSet<>()).add(LocalDate.parse(c.getString(1)));
                if (!c.isNull(6) || "completo".equals(c.getString(5))) continue;
                LocalDate fecha = LocalDate.parse(c.getString(2));
                if (fecha.isAfter(hasta)) continue;
                boolean ingreso = "ingreso".equals(c.getString(4));
                if (!ingreso && !"gasto".equals(c.getString(4))) continue;
                String cuenta = c.getString(ingreso ? 8 : 7);
                if (cuenta != null && !liquidas.contains(cuenta)) continue;
                if (!moneda.equals(c.getString(10))) continue;
                String nombre = c.getString(9);
                apuntes.add(new ProyeccionCaja.Apunte(fecha, ingreso ? c.getLong(3) : -c.getLong(3), false,
                    (nombre == null || nombre.isEmpty() ? "Recurrente" : nombre)
                        + (fecha.isBefore(hoy) ? " · Pendiente vencido" : " · Pendiente de confirmar")));
            }
        }
        // Un origen explícitamente vinculado ya ocurrió: no duplicar su misma fecha.
        try (Cursor c = db.rawQuery("SELECT r.id,m.fecha FROM recurrencias r JOIN movimientos m ON m.id=r.origen_id "
                + "WHERE r.activa=1 AND r.moneda=? AND m.eliminado_ms IS NULL AND m.estado='completo' AND m.fecha BETWEEN ? AND ?",
                new String[]{moneda,hoy.toString(),hasta.toString()})) {
            while (c.moveToNext()) ocurrencias.computeIfAbsent(c.getString(0), id -> new HashSet<>()).add(LocalDate.parse(c.getString(1)));
        }
        // Para fechas futuras se aplica la misma vista que usa el saldo de cada cuenta, con el mismo desembolso/apertura.
        long saldoAnterior = saldo;
        ArrayList<LocalDate> fechas = new ArrayList<>();
        String[] rango = {hoy.toString(),hasta.toString(),hoy.toString(),hasta.toString()};
        try (Cursor c = db.rawQuery("SELECT fecha FROM apuntes_de_cuenta WHERE fecha>? AND fecha<=? "
                + "UNION SELECT fecha FROM cuentas_saldo_inicial WHERE fecha>? AND fecha<=? ORDER BY fecha", rango)) {
            while (c.moveToNext()) fechas.add(LocalDate.parse(c.getString(0)));
        }
        for (LocalDate dia : fechas) {
            long saldoDia = 0;
            for (CuentasLocales.Saldo c : CuentasLocales.saldos(contexto, dia)) {
                if (liquidas.contains(c.id)) saldoDia = Math.addExact(saldoDia, Math.subtractExact(c.total, c.reservado));
            }
            if (saldoDia != saldoAnterior)
                apuntes.add(new ProyeccionCaja.Apunte(dia, Math.subtractExact(saldoDia,saldoAnterior),
                    true, "Cambio confirmado registrado para esa fecha"));
            saldoAnterior = saldoDia;
        }
        return ProyeccionCaja.calcular(hoy, hasta, saldo, CanalApp.esPruebas(contexto)
                ? Registro.compromisosEnMoneda(contexto,moneda) : Registro.compromisos(contexto),
            Registro.recurrencias(contexto).stream().filter(r -> moneda.equals(r.moneda)).collect(java.util.stream.Collectors.toList()),
            noLiquidas, ocurrencias, apuntes);
    }
}
