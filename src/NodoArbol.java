import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Nodo del árbol de derivación que construye el analizador sintáctico.
 *
 * - Un nodo interno es un no terminal; guarda el número de la producción que se le aplicó
 *   y tiene un hijo por cada símbolo de la parte derecha de esa producción.
 * - Una hoja es un terminal (con el lexema real del programa) o ε.
 *
 * Al leer las hojas de izquierda a derecha se obtiene exactamente el programa analizado.
 */
public final class NodoArbol {

    private final String simbolo;
    private final boolean terminal;
    private final List<NodoArbol> hijos = new ArrayList<>();
    private int produccion;            // 0 si aún no se expande o es hoja
    private String lexema;             // solo terminales
    private int linea;

    public NodoArbol(String simbolo, boolean terminal) {
        this.simbolo = simbolo;
        this.terminal = terminal;
    }

    public String getSimbolo()          { return simbolo; }
    public boolean esTerminal()         { return terminal; }
    public List<NodoArbol> getHijos()   { return Collections.unmodifiableList(hijos); }
    public int getProduccion()          { return produccion; }

    void agregarHijo(NodoArbol hijo)    { hijos.add(hijo); }
    void setProduccion(int numero)      { this.produccion = numero; }

    void asignarToken(String lexema, int linea) {
        this.lexema = lexema;
        this.linea = linea;
    }

    public int contarNodos() {
        int n = 1;
        for (NodoArbol h : hijos) {
            n += h.contarNodos();
        }
        return n;
    }

    public int altura() {
        int max = 0;
        for (NodoArbol h : hijos) {
            max = Math.max(max, h.altura());
        }
        return max + 1;
    }

    /** Texto de un nodo: "Salida [30]", "transmitir", id "piloto", ε. */
    private String etiqueta() {
        if (simbolo.equals(Gramatica.EPSILON)) {
            return Gramatica.EPSILON;
        }
        if (!terminal) {
            return produccion > 0 ? simbolo + " [" + produccion + "]" : simbolo;
        }
        if (lexema == null || lexema.equals(simbolo)) {
            return simbolo;
        }
        return simbolo + " " + lexema + "  (línea " + linea + ")";
    }

    /** Árbol en texto con ramas ├── y └──. */
    public String comoTexto() {
        StringBuilder sb = new StringBuilder();
        sb.append(' ').append(etiqueta()).append('\n');
        for (int i = 0; i < hijos.size(); i++) {
            hijos.get(i).comoTexto(sb, " ", i == hijos.size() - 1);
        }
        return sb.toString();
    }

    private void comoTexto(StringBuilder sb, String prefijo, boolean ultimo) {
        sb.append(prefijo).append(ultimo ? "└── " : "├── ").append(etiqueta()).append('\n');
        String prefijoHijos = prefijo + (ultimo ? "    " : "│   ");
        for (int i = 0; i < hijos.size(); i++) {
            hijos.get(i).comoTexto(sb, prefijoHijos, i == hijos.size() - 1);
        }
    }

    /** Árbol en formato DOT de Graphviz, para dibujarlo: dot -Tpng arbol.dot -o arbol.png */
    public String comoDot() {
        StringBuilder sb = new StringBuilder();
        sb.append("digraph ArbolDerivacion {\n");
        sb.append("  node [fontname=\"Helvetica\", fontsize=11];\n");
        sb.append("  edge [arrowhead=none];\n");
        comoDot(sb, new int[] {0});
        sb.append("}\n");
        return sb.toString();
    }

    private int comoDot(StringBuilder sb, int[] contador) {
        int id = contador[0]++;
        String texto;
        String estilo;
        if (simbolo.equals(Gramatica.EPSILON)) {
            texto = Gramatica.EPSILON;
            estilo = "shape=plaintext, fontcolor=\"#888888\"";
        } else if (terminal) {
            texto = (lexema == null || lexema.equals(simbolo)) ? escaparDot(simbolo)
                    : escaparDot(simbolo) + "\\n" + escaparDot(lexema);
            estilo = "shape=box, style=\"rounded,filled\", fillcolor=\"#E2F0D9\", color=\"#548235\"";
        } else {
            texto = escaparDot(produccion > 0 ? simbolo + " [" + produccion + "]" : simbolo);
            estilo = "shape=ellipse, style=filled, fillcolor=\"#DDEBF7\", color=\"#1F4E79\"";
        }
        sb.append("  n").append(id).append(" [label=\"").append(texto).append("\", ")
          .append(estilo).append("];\n");
        for (NodoArbol h : hijos) {
            int idHijo = h.comoDot(sb, contador);
            sb.append("  n").append(id).append(" -> n").append(idHijo).append(";\n");
        }
        return id;
    }

    private static String escaparDot(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
