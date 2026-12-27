package co.registro.movimientos;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;

final class RefrescoOpcional<K> {
    private final Map<K, LinkedHashSet<Integer>> ids = new LinkedHashMap<>();

    void agregar(K tipo, int[] nuevos) {
        LinkedHashSet<Integer> vistos = ids.computeIfAbsent(tipo, ignorado -> new LinkedHashSet<>());
        for (int id : nuevos) vistos.add(id);
    }

    Map<K, int[]> tomar() {
        Map<K, int[]> resultado = new LinkedHashMap<>();
        for (Map.Entry<K, LinkedHashSet<Integer>> entrada : ids.entrySet())
            resultado.put(entrada.getKey(), entrada.getValue().stream().mapToInt(Integer::intValue).toArray());
        ids.clear();
        return resultado;
    }
}
