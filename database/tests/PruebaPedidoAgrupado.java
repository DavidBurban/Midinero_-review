package co.registro.movimientos;
import java.util.*;
public final class PruebaPedidoAgrupado {
    static void exige(boolean b){if(!b)throw new AssertionError();}
    static void rechaza(Runnable r){try{r.run();throw new AssertionError("Debió rechazar");}catch(IllegalArgumentException esperado){}}
    public static void main(String[] args){
        var producto=new PedidoAgrupado.Linea(1L,"Producto ficticio",2,1000);
        var servicio=new PedidoAgrupado.Linea(null,"Servicio ficticio",1,1500);
        var lineas=List.of(producto,servicio);
        exige(PedidoAgrupado.total(lineas,true)==3500);
        exige(!PedidoAgrupado.soloServicios(lineas));exige(PedidoAgrupado.soloServicios(List.of(servicio)));
        rechaza(()->PedidoAgrupado.total(List.of(producto),true));
        rechaza(()->PedidoAgrupado.total(List.of(producto,new PedidoAgrupado.Linea(1L,"Otro",1,5)),true));
        rechaza(()->PedidoAgrupado.total(List.of(servicio,new PedidoAgrupado.Linea(null,"SERVICIO FICTICIO",1,5)),true));
        rechaza(()->PedidoAgrupado.total(List.of(new PedidoAgrupado.Linea(null,"A",1,99_999_999_999_999L),servicio),true));
        rechaza(()->new PedidoAgrupado.Linea(-1L,"Producto",1,1));
        rechaza(()->new PedidoAgrupado.Linea(null,"Servicio",0,1));
        ArrayList<PedidoAgrupado.Linea> demasiadas=new ArrayList<>();
        for(int i=1;i<22;i++)demasiadas.add(new PedidoAgrupado.Linea((long)i,"Equipo "+i,1,1));
        rechaza(()->PedidoAgrupado.total(demasiadas,true));
        String h=PedidoAgrupado.huella("Cliente ficticio",lineas,1000,"nuevo","cuenta",null);
        exige(h.length()==64&&h.equals(PedidoAgrupado.huella("Cliente ficticio",lineas,1000,"nuevo","cuenta",null)));
        exige(!h.equals(PedidoAgrupado.huella("Cliente ficticio",lineas,1001,"nuevo","cuenta",null)));
        exige(!h.equals(PedidoAgrupado.huella("Cliente ficticio",List.of(servicio,producto),1000,"nuevo","cuenta",null)));
        exige(!h.equals(PedidoAgrupado.huella("Otro cliente",lineas,1000,"nuevo","cuenta",null)));
        System.out.println("Pedido agrupado: suma exacta, 2–20 líneas, producto/servicio, duplicados, huella por payload y límites: OK.");
    }
}
