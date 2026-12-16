package co.registro.movimientos;

import java.time.LocalDate;
import java.util.Objects;

public final class PruebaCategoriasFinancieras {
    public static void main(String[] args) {
        prueba("Le presté 50 mil a mi hermano", AsistenteMonai.Tipo.GASTO, "prestamo_entregado");
        prueba("Me prestaron 300 mil", AsistenteMonai.Tipo.INGRESO, "prestamo_recibido");
        prueba("Pagué la cuota del préstamo por 30 mil", AsistenteMonai.Tipo.GASTO, "prestamo_pagado");
        prueba("Me devolvieron 50 mil de lo que presté", AsistenteMonai.Tipo.INGRESO, "prestamo_cobrado");
        prueba("Me dieron 200 mil de adelanto de sueldo", AsistenteMonai.Tipo.INGRESO, "adelanto_salario");
        prueba("Me descontaron 50 mil del adelanto de sueldo", AsistenteMonai.Tipo.GASTO, "anticipo_salarial_devuelto");
        prueba("12 mil de rendimientos en Nu", AsistenteMonai.Tipo.INGRESO, "rendimientos");
        prueba("Me cobraron 3 mil por cobro de notificaciones bancarias", AsistenteMonai.Tipo.GASTO, "avisos_bancarios_cobro");
        prueba("Préstamo 100 mil", AsistenteMonai.Tipo.GASTO, null);
    }

    private static void prueba(String texto, AsistenteMonai.Tipo tipo, String categoria) {
        AsistenteMonai.Interpretacion lectura = AsistenteMonai.interpretar(texto, LocalDate.of(2026, 12, 16));
        String normal = Movimiento.normalizarAlias(texto);
        if (lectura == null || lectura.tipo != tipo || !Objects.equals(categoria, CategoriasFinancieras.sugerida(normal, tipo))) {
            throw new AssertionError("Clasificación incorrecta: " + texto);
        }
    }
}
