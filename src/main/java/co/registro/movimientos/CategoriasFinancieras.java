package co.registro.movimientos;

final class CategoriasFinancieras {
    private CategoriasFinancieras() {}

    static String sugerida(String texto, AsistenteMonai.Tipo tipo) {
        if (tipo == AsistenteMonai.Tipo.INGRESO) {
            if (contiene(texto, "adelanto de sueldo", "adelanto de salario", "anticipo de nomina", "adelanto de nomina"))
                return "adelanto_salario";
            if (contiene(texto, "me devolvieron lo que preste", "abono a lo que preste", "abono de un prestamo",
                    "abono del prestamo", "me pagaron el prestamo", "me devolvieron el prestamo")
                    || contiene(texto, "me devolvieron", "me abonaron") && contiene(texto, "lo que preste", "que preste"))
                return "prestamo_cobrado";
            if (contiene(texto, "me prestaron", "me dieron un prestamo", "desembolso de prestamo", "desembolso del prestamo",
                    "recibi un prestamo", "prestamo recibido", "me desembolsaron"))
                return "prestamo_recibido";
            if (contiene(texto, "rendimientos", "rendimiento de ahorros", "rendimiento de inversion"))
                return "rendimientos";
        } else if (tipo == AsistenteMonai.Tipo.GASTO) {
            if (contiene(texto, "descuento de adelanto de sueldo", "descuento del adelanto de sueldo",
                    "devolucion de adelanto de sueldo", "descuento de anticipo de nomina")
                    || contiene(texto, "me descontaron", "me cobraron", "devolvi")
                        && contiene(texto, "adelanto de sueldo", "adelanto de salario", "anticipo de nomina"))
                return "anticipo_salarial_devuelto";
            if (contiene(texto, "cobro de notificaciones", "cobro por notificaciones", "cargo por alertas",
                    "cobro por alertas", "cuota de notificaciones", "cobro de alertas", "cobro por avisos"))
                return "avisos_bancarios_cobro";
            if (contiene(texto, "cuota de manejo")) return "cuota_manejo";
            if (contiene(texto, "pague intereses", "intereses pagados", "me cobraron intereses")) return "intereses_pagados";
            if (contiene(texto, "le preste", "les preste", "dinero que preste", "prestamo que hice", "prestamo entregado"))
                return "prestamo_entregado";
            if (contiene(texto, "abono a prestamo", "abono al prestamo", "pague el prestamo",
                    "pague la cuota del prestamo", "pago de prestamo", "cuota de prestamo", "cuota del prestamo", "abono a deuda"))
                return "prestamo_pagado";
        }
        return null;
    }

    private static boolean contiene(String texto, String... frases) {
        for (String frase : frases) {
            if (Movimiento.coincideAlias(texto, frase)) return true;
        }
        return false;
    }
}
