package co.registro.movimientos;

import java.time.LocalDate;
import java.util.Objects;

public final class PruebaNombresBancarios {
    private static int casos;

    public static void main(String[] args) {
        String[][] equivalencias = {
            {"nequi", "neki bancolombia"}, {"daviplata", "dabiplata", "david plata"},
            {"bancolombia", "bancolobia"}, {"davivienda", "da vivienda", "davienda"},
            {"banco de bogota", "bogotá", "bdb"}, {"nu colombia", "cajita nu"},
            {"lulo bank", "lulobank", "luloban"}, {"uala", "wala"},
            {"rappipay", "rappi", "rapi pay"}, {"bbva", "bva", "banco bbva"},
            {"scotiabank colpatria", "scotiabank", "colpatria"},
            {"banco caja social", "caja social", "bcs"}, {"banco agrario", "agrario"},
            {"itau", "itaú"}, {"banco falabella", "falabella"}, {"banco pichincha", "pichincha"},
            {"banco av villas", "avvillas", "villas"}, {"banco de occidente", "occidente"},
            {"banco popular", "popular"}, {"efectivo", "cash", "billete", "bolsillo"}
        };
        for (String[] grupo : equivalencias) {
            for (int i = 1; i < grupo.length; i++) {
                igual(grupo[0], NormalizadorEntidades.clave(grupo[i]));
                igual("desde " + grupo[0], NormalizadorEntidades.menciones(Movimiento.normalizar("desde " + grupo[i])));
            }
        }
        frase("15k en neki", "15k en nequi", 1_500_000L);
        frase("30 mil por dabiplata", "30 mil por daviplata", 3_000_000L);
        igual("banco de bogota", NormalizadorEntidades.menciones("banco de bogota"));
        igual("nequi", NormalizadorEntidades.clave("Neki"));
        igual("nequi", NormalizadorEntidades.clave("NÉKY"));
        igual("nequi", NormalizadorEntidades.clave("Nequi de Bancolombia"));
        igual("bancolombia", NormalizadorEntidades.clave("Banco de Colombia"));
        igual("bancolombia a la mano", NormalizadorEntidades.clave("Banco Colombia A La Mano"));
        igual("bbva", NormalizadorEntidades.clave("Be Be Uve A"));
        igual("daviplata", NormalizadorEntidades.clave("Davi-Plata"));
        igual("davivienda", NormalizadorEntidades.clave("Davi Vivienda"));
        igual("neki y compania", NormalizadorEntidades.clave("Neki y Compañía"));
        igual("nu colombia", NormalizadorEntidades.clave("Nu Bank"));
        igual("lulo bank", NormalizadorEntidades.clave("Banco Lulo"));
        igual("uala", NormalizadorEntidades.clave("Ualá · Bancar Tecnología CO"));
        igual("compraste por $19.500,50\ncuenta de ahorros nequi", NormalizadorEntidades.menciones(
            Movimiento.normalizar("Compraste por $19.500,50\nCuenta de ahorros Neki")));
        igual("mercanequi, nekito, mi_neki_2027", NormalizadorEntidades.menciones("mercanequi, nekito, mi_neki_2027"));
        igual("bancolombia a la mano: y banco de bogota", NormalizadorEntidades.menciones("banco colombia a la mano: y banco bogota"));
        movimiento("Neki: pagaste $20.000 en la tienda", "", "Nequi", "");
        movimiento("Neky\nRecibiste $22.000 a tu cuenta Neki desde Davi Plata.", "", "Nequi", "DaviPlata");
        movimiento("Be Be Uve A: pagaste $12.000 con tu tarjeta de crédito", "", "BBVA", "");
        movimiento("Recibiste $55.000 en tu cuenta de Banco Colombia", "", "Bancolombia", "");
        movimiento("Recibiste $55.000 en tu cuenta de Banco Colombia a la mano", "", "Bancolombia A la Mano", "");
        movimiento("Pagaste $12.000 en una tienda", "Neki", "Nequi", "");
        movimiento("Pagaste $20.000", "Mercado del Valle", "Mercado del Valle", "");
        igual("", Movimiento.bancoDePaquete("com.tienda.neki"));
        igual("Nequi", Movimiento.bancoDePaquete("com.bank.nequi"));
        igual(null, Movimiento.leer("Neki: compra rechazada por $12.000", ""));
        igual(null, Movimiento.leer("Nekito: pagaste $12.000", ""));
        igual(NormalizadorEntidades.Producto.AHORROS, NormalizadorEntidades.Producto.detectar("desde nequi cuenta de ahorros"));
        igual(NormalizadorEntidades.Producto.BAJO_MONTO, NormalizadorEntidades.Producto.detectar("deposito de bajo monto nequi"));
        igual(NormalizadorEntidades.Producto.CREDITO, NormalizadorEntidades.Producto.detectar("tarjeta de credito bbva"));
        igual(NormalizadorEntidades.Producto.PREPAGO, NormalizadorEntidades.Producto.detectar("tarjeta prepagada"));
        igual(null, NormalizadorEntidades.Producto.detectar("comida corriente en bogota"));
        igual("", Movimiento.comercio("Rappi Pei: pagaste $5.000"));
        AsistenteMonai.Interpretacion orden = AsistenteMonai.interpretar("Transferí 25k desde Neki a Davi Plata",
            LocalDate.of(2027, 1, 1));
        igual("nequi", NormalizadorEntidades.menciones(orden.origen));
        igual("daviplata", NormalizadorEntidades.menciones(orden.destino));
        System.out.println(casos + " comprobaciones de nombres bancarios, límites de palabra y productos");
    }

    private static void frase(String entrada, String normalizada, long centavos) {
        igual(normalizada, NormalizadorEntidades.menciones(Movimiento.normalizar(entrada)));
        AsistenteMonai.Interpretacion orden = AsistenteMonai.interpretar(entrada, LocalDate.of(2027, 1, 1));
        igual(centavos, orden.montoCent);
    }

    private static void movimiento(String texto, String emisor, String banco, String origen) {
        Movimiento m = Movimiento.leer(texto, emisor);
        if (m == null) throw new AssertionError(texto);
        igual(banco, m.banco);
        igual(origen, m.bancoOrigen);
    }

    private static void igual(Object esperado, Object actual) {
        if (!Objects.equals(esperado, actual)) throw new AssertionError(esperado + " != " + actual);
        casos++;
    }
}
