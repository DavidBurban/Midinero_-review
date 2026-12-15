package co.registro.movimientos;

import co.registro.movimientos.fiscal.NaturalezaCuenta;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

final class EntidadFinanciera {
    enum Perfil { AHORROS, ORDINARIO, BAJO, BANCARIO, EFECTIVO, PERSONALIZADA }

    final String id;
    final String nombre;
    final Perfil perfil;
    final String color;
    final String icono;
    final boolean restringirMenor;

    EntidadFinanciera(String id, String nombre, Perfil perfil, String color, String icono, boolean restringirMenor) {
        this.id = id;
        this.nombre = nombre;
        this.perfil = perfil;
        this.color = color;
        this.icono = icono;
        this.restringirMenor = restringirMenor;
    }

    List<NaturalezaCuenta> permitidas(boolean esMayorDeEdad) {
        if (perfil == Perfil.EFECTIVO) return Collections.emptyList();
        if (perfil == Perfil.BAJO || (!esMayorDeEdad && restringirMenor))
            return Collections.singletonList(NaturalezaCuenta.DEPOSITO_BAJO_MONTO);
        switch (perfil) {
            case AHORROS: return Arrays.asList(NaturalezaCuenta.DEPOSITO_BAJO_MONTO, NaturalezaCuenta.CUENTA_AHORROS);
            case ORDINARIO: return Arrays.asList(NaturalezaCuenta.DEPOSITO_BAJO_MONTO, NaturalezaCuenta.DEPOSITO_ORDINARIO);
            case BANCARIO: return Arrays.asList(NaturalezaCuenta.CUENTA_AHORROS, NaturalezaCuenta.CUENTA_CORRIENTE);
            default: return Arrays.asList(NaturalezaCuenta.values());
        }
    }

    NaturalezaCuenta destinoMigracion(boolean esMayorDeEdad) {
        if (!esMayorDeEdad) return null;
        if (perfil == Perfil.AHORROS) return NaturalezaCuenta.CUENTA_AHORROS;
        if (perfil == Perfil.ORDINARIO) return NaturalezaCuenta.DEPOSITO_ORDINARIO;
        return null;
    }

    @Override public String toString() { return icono + "  " + nombre; }
}
