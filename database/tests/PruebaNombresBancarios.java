package co.registro.movimientos;

import java.time.LocalDate;
import java.util.Objects;

public final class PruebaNombresBancarios {
    private static int casos;

    public static void main(String[] args) {
        igual("nequi", NombresBancarios.clave("Neki"));
        igual("nequi", NombresBancarios.clave("NÉKY"));
        igual("nequi", NombresBancarios.clave("Nequi de Bancolombia"));
        igual("bancolombia", NombresBancarios.clave("Banco de Colombia"));
        igual("bancolombia a la mano", NombresBancarios.clave("Banco Colombia A La Mano"));
        igual("bbva", NombresBancarios.clave("Be Be Uve A"));
        igual("daviplata", NombresBancarios.clave("Davi-Plata"));
        igual("davivienda", NombresBancarios.clave("Davi Vivienda"));
        igual("neki y compania", NombresBancarios.clave("Neki y Compañía"));
        igual("nu colombia", NombresBancarios.clave("Nu Bank"));
        igual("lulo bank", NombresBancarios.clave("Banco Lulo"));
        igual("uala", NombresBancarios.clave("Ualá · Bancar Tecnología CO"));
        igual("compraste por $19.500,50\ncuenta de ahorros nequi", NombresBancarios.menciones(
            Movimiento.normalizar("Compraste por $19.500,50\nCuenta de ahorros Neki")));
        igual("mercanequi, nekito, mi_neki_2027", NombresBancarios.menciones("mercanequi, nekito, mi_neki_2027"));
        igual("bancolombia a la mano: y banco de bogota", NombresBancarios.menciones("banco colombia a la mano: y banco bogota"));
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
        igual(NombresBancarios.Producto.AHORROS, NombresBancarios.Producto.detectar("desde nequi cuenta de ahorros"));
        igual(NombresBancarios.Producto.BAJO_MONTO, NombresBancarios.Producto.detectar("deposito de bajo monto nequi"));
        igual(NombresBancarios.Producto.CREDITO, NombresBancarios.Producto.detectar("tarjeta de credito bbva"));
        igual(NombresBancarios.Producto.PREPAGO, NombresBancarios.Producto.detectar("tarjeta prepagada"));
        igual(null, NombresBancarios.Producto.detectar("comida corriente en bogota"));
        igual("", Movimiento.comercio("Rappi Pei: pagaste $5.000"));
        AsistenteMonai.Interpretacion orden = AsistenteMonai.interpretar("Transferí 25k desde Neki a Davi Plata",
            LocalDate.of(2027, 1, 1));
        igual("nequi", NombresBancarios.menciones(orden.origen));
        igual("daviplata", NombresBancarios.menciones(orden.destino));
        System.out.println(casos + " comprobaciones de nombres bancarios, límites de palabra y productos");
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
