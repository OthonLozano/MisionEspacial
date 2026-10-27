import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tabla de símbolos de la fase léxica (Unidad 4, función 3).
 * Registra cada identificador una sola vez y devuelve su índice,
 * que funciona como el "puntero" del token <IDENTIFICADOR, índice>.
 * En la fase semántica se le agregarán el tipo y el ámbito.
 */
public class TablaSimbolos {

    /** Entrada de la tabla: un identificador y dónde aparece. */
    public static class Simbolo {
        private final int indice;
        private final String nombre;
        private final int lineaInicial;
        private final int columnaInicial;
        private final List<Integer> lineas = new ArrayList<>();

        Simbolo(int indice, String nombre, int linea, int columna) {
            this.indice = indice;
            this.nombre = nombre;
            this.lineaInicial = linea;
            this.columnaInicial = columna;
        }

        public int getIndice()          { return indice; }
        public String getNombre()       { return nombre; }
        public int getLineaInicial()    { return lineaInicial; }
        public int getColumnaInicial()  { return columnaInicial; }
        public int getApariciones()     { return lineas.size(); }
        public List<Integer> getLineas(){ return lineas; }
    }

    private final Map<String, Simbolo> simbolos = new LinkedHashMap<>();

    /**
     * Consulta el identificador; si no existe lo inserta.
     * @return índice del identificador en la tabla
     */
    public int registrar(String nombre, int linea, int columna) {
        Simbolo s = simbolos.get(nombre);
        if (s == null) {
            s = new Simbolo(simbolos.size() + 1, nombre, linea, columna);
            simbolos.put(nombre, s);
        }
        s.getLineas().add(linea);
        return s.getIndice();
    }

    public List<Simbolo> getSimbolos() {
        return new ArrayList<>(simbolos.values());
    }

    public int tamanio() {
        return simbolos.size();
    }
}
