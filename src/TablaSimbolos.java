import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tabla de símbolos de la fase léxica (Unidad 4, función 3).
 * Registra cada identificador una sola vez y devuelve su índice,
 * que funciona como el "puntero" del token <IDENTIFICADOR, índice>.
 * Además registra el tipo y la categoría cuando el identificador aparece
 * inmediatamente después de una palabra de declaración (cargarInt, etc.).
 * En la fase semántica se le agregarán el ámbito y la verificación de tipos.
 */
public class TablaSimbolos {

    /** Entrada de la tabla: un identificador y dónde aparece. */
    public static class Simbolo {
        private final int indice;
        private final String nombre;
        private final int lineaInicial;
        private final int columnaInicial;
        private final List<Integer> lineas = new ArrayList<>();
        private String tipo = null;          // null = sin declarar
        private String categoria = "Variable";
        private int lineaDeclaracion = 0;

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
        public String getTipo()         { return tipo == null ? "Sin declarar" : tipo; }
        public String getCategoria()    { return tipo == null ? "-" : categoria; }
        public String getLineaDeclaracion() { return lineaDeclaracion == 0 ? "-" : String.valueOf(lineaDeclaracion); }
        public boolean estaDeclarado()  { return tipo != null; }

        void declarar(String tipo, int linea) {
            if (this.tipo == null) {        // se conserva la primera declaración
                this.tipo = tipo;
                this.lineaDeclaracion = linea;
            }
        }

        void marcarComoArreglo() {
            this.categoria = "Arreglo";
        }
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

    /** Asigna tipo y línea de declaración a un identificador ya registrado. */
    public void declarar(String nombre, String tipo, int linea) {
        Simbolo s = simbolos.get(nombre);
        if (s != null) s.declarar(tipo, linea);
    }

    /** Marca el identificador como arreglo (declaración seguida de corchete). */
    public void marcarComoArreglo(String nombre) {
        Simbolo s = simbolos.get(nombre);
        if (s != null) s.marcarComoArreglo();
    }

    public int noDeclarados() {
        int n = 0;
        for (Simbolo s : simbolos.values()) if (!s.estaDeclarado()) n++;
        return n;
    }

    public List<Simbolo> getSimbolos() {
        return new ArrayList<>(simbolos.values());
    }

    public int tamanio() {
        return simbolos.size();
    }
}
