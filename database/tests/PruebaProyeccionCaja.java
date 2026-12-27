package co.registro.movimientos;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PruebaProyeccionCaja {
    private static LocalDate fecha(String valor) { return LocalDate.parse(valor); }
    private static void eq(long a, long b) {
        if (a != b) throw new AssertionError("Esperaba " + a + ", recibí " + b);
    }
    private static Recurrencia regla(String id, String cuenta, long monto, String tipo, String inicio,
                                    String ultima, long siguiente, boolean activa) {
        return new Recurrencia(id,null,id,tipo,cuenta,null,monto,"COP",Recurrencia.Frecuencia.MENSUAL,
            fecha(inicio),ultima == null ? null : fecha(ultima),siguiente,activa,false,0);
    }
    private static ProyeccionCaja.Dia dia(ProyeccionCaja.Plan p, String f) {
        return p.dias.stream().filter(d -> d.fecha.equals(fecha(f))).findFirst().orElseThrow(AssertionError::new);
    }

    public static void main(String[] args) {
        LocalDate hoy = fecha("2027-02-27"), fin = fecha("2027-03-28");
        List<Compromiso> cuotas = Arrays.asList(
            new Compromiso("modem","Cuota fin de mes",25_000_00,fecha("2027-01-31"),3,1),
            new Compromiso("pagado","Pagado",50_000_00,fecha("2027-02-28"),1,1),
            new Compromiso("atraso","Plan con saldo vencido",10_000_00,fecha("2027-01-15"),3,1),
            new Compromiso("limite","Limitado",1_000_00,fecha("2027-02-28"),0,1,fecha("2027-03-05")));
        List<Recurrencia> reglas = Arrays.asList(
            regla("sueldo","caja",400_000_00,"ingreso","2027-01-03",null,2,true),
            regla("pendiente",null,15_000_00,"gasto","2027-03-10",null,0,true),
            regla("credito","tarjeta",99_999_00,"gasto","2027-03-01",null,0,true),
            regla("pausada","caja",99_999_00,"gasto","2027-03-01",null,0,false),
            regla("terminada","caja",99_999_00,"gasto","2027-03-01","2027-03-01",1,true),
            regla("pagada-vinculada","caja",10_000_00,"gasto","2027-03-21",null,0,true));
        Map<String,Set<LocalDate>> conocidas = Map.of(
            "pendiente",Set.of(fecha("2027-03-10")),
            "pagada-vinculada",Set.of(fecha("2027-03-21")));
        List<ProyeccionCaja.Apunte> yaRegistrado = Arrays.asList(
            new ProyeccionCaja.Apunte(fecha("2027-02-26"),8_000_00,true,"Confirmado incluido en base"),
            new ProyeccionCaja.Apunte(fecha("2027-02-26"),-1_000_00,false,"Borrador vencido"),
            new ProyeccionCaja.Apunte(fecha("2027-03-03"),50_000_00,true,"Saldo confirmado futuro"),
            new ProyeccionCaja.Apunte(fecha("2027-03-10"),-15_000_00,false,"Borrador enlazado"),
            new ProyeccionCaja.Apunte(fecha("2027-03-21"),-10_000_00,true,"Recurrente confirmado"));
        ProyeccionCaja.Plan plan = ProyeccionCaja.calcular(hoy,fin,100_000_00,
            cuotas,reglas,new HashSet<>(Set.of("tarjeta")),conocidas,yaRegistrado);
        eq(100_000_00,plan.inicial);
        eq(-11_000_00,dia(plan,"2027-02-27").previsto); // cuota vencida y borrador vencido
        eq(-25_000_00,dia(plan,"2027-02-28").previsto); // Febrero ajusta día 31; no suma pagadas
        eq(50_000_00,dia(plan,"2027-03-03").confirmado);
        eq(400_000_00,dia(plan,"2027-03-03").previsto);
        eq(-15_000_00,dia(plan,"2027-03-10").previsto); // no duplica el borrador
        eq(-10_000_00,dia(plan,"2027-03-15").previsto);
        eq(-10_000_00,dia(plan,"2027-03-21").confirmado);
        eq(0,dia(plan,"2027-03-21").previsto); // confirmado por vínculo, no pronosticado otra vez
        eq(479_000_00,plan.finalEstimado);
        eq(6,plan.dias.size());
        eq(37,ProyeccionCaja.calcular(hoy,hoy,37,Collections.emptyList(),Collections.emptyList(),
            Collections.emptySet(),Collections.emptyMap(),Collections.emptyList()).finalEstimado);
        System.out.println("Proyección de caja: cuotas pagadas y vencidas, recurrencias enlazadas, saldos confirmados, cierre y horizonte: OK");
    }
}
