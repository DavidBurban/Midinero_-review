package co.registro.movimientos;

import java.util.function.ToDoubleFunction;

final class RotuloVidrio {
    private RotuloVidrio() {}
    static String ajustar(String completo,float libre,ToDoubleFunction<String> medir){
        String preferido="Presupuestos".equals(completo)?"Planes":completo;
        String breve;
        switch(completo){
            case "Presupuestos":breve="Plan";break;
            case "Cuentas":breve="Ctas.";break;
            case "Reportes":breve="Info";break;
            case "Ajustes":breve="Más";break;
            case "Inicio":breve="Ini.";break;
            default:breve=completo;break;
        }
        if(medir.applyAsDouble(preferido)<=libre)return preferido;
        if(medir.applyAsDouble(breve)<=libre)return breve;
        return "";
    }
}
