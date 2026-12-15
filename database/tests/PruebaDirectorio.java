package co.registro.movimientos;

import java.util.ArrayList;

public final class PruebaDirectorio {
    public static void main(String[] args) {
        ArrayList<Registro.Opcion> entidades = new ArrayList<>();
        for (int i = 0; i < 125; i++) entidades.add(new Registro.Opcion("1/" + i, "Entidad de prueba " + i));
        Registro.Opcion banco = new Registro.Opcion("1/999", "Banco de Bogotá S.A.");
        entidades.add(banco);
        CatalogoLocal.Directorio directorio = new CatalogoLocal.Directorio(entidades);

        if (directorio.total() != 126 || directorio.buscar("").size() != 126)
            throw new AssertionError("El directorio muestra todos los registros");
        if (directorio.buscar(" BOGOTA banco ").size() != 1 || directorio.buscar("bogotá").get(0) != banco)
            throw new AssertionError("La búsqueda ignora tildes y orden de palabras sin alterar la razón social");
        if (!"Banco de Bogotá S.A.".equals(directorio.buscar("banco s.a.").get(0).nombre))
            throw new AssertionError("Se conserva la razón social con tildes y puntuación");
        if (!directorio.buscar("Bogotá entidad de prueba").isEmpty())
            throw new AssertionError("Cada palabra de búsqueda debe coincidir en el mismo registro");
        System.out.println("Directorio correcto en búsquedas completas, por palabras y sin tildes");
    }
}
