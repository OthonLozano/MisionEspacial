import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Matriz predictiva M[A, a] del analizador LL(1).
 *
 * Para cada producción A → α:
 *   1. Se coloca la producción en M[A, a] para cada terminal a de PRIMEROS(α).
 *   2. Si α puede derivar ε, también se coloca en M[A, b] para cada b de SIGUIENTES(A).
 * Si una celda recibe dos producciones distintas hay un conflicto y la gramática no es LL(1).
 * Las celdas vacías significan error sintáctico.
 */
public final class MatrizPredictiva {

    private final Gramatica gramatica;
    private final Map<String, Map<String, Gramatica.Produccion>> celdas = new LinkedHashMap<>();
    private final List<String> conflictos = new ArrayList<>();

    public MatrizPredictiva(Gramatica gramatica) {
        this.gramatica = gramatica;
        for (String a : gramatica.getNoTerminales()) {
            celdas.put(a, new LinkedHashMap<>());
        }
        for (Gramatica.Produccion p : gramatica.getProducciones()) {
            Set<String> primerosAlfa = gramatica.primerosDe(p.getDerecha());
            for (String a : primerosAlfa) {
                if (!a.equals(Gramatica.EPSILON)) {
                    colocar(p, a);
                }
            }
            if (primerosAlfa.contains(Gramatica.EPSILON)) {
                for (String b : gramatica.siguientes(p.getIzquierda())) {
                    colocar(p, b);
                }
            }
        }
    }

    private void colocar(Gramatica.Produccion p, String terminal) {
        Map<String, Gramatica.Produccion> fila = celdas.get(p.getIzquierda());
        Gramatica.Produccion anterior = fila.get(terminal);
        if (anterior != null && anterior != p) {
            conflictos.add("M[" + p.getIzquierda() + ", " + terminal + "]: producciones "
                    + anterior.getNumero() + " y " + p.getNumero());
            return;
        }
        fila.put(terminal, p);
    }

    /** Producción que indica la matriz, o null si la celda está vacía (error). */
    public Gramatica.Produccion obtener(String noTerminal, String terminal) {
        return celdas.get(noTerminal).get(terminal);
    }

    /** Terminales con celda llena en la fila de A: son los tokens que A puede aceptar. */
    public Set<String> esperados(String noTerminal) {
        return Collections.unmodifiableSet(celdas.get(noTerminal).keySet());
    }

    public List<String> getConflictos() { return Collections.unmodifiableList(conflictos); }
    public boolean esLL1()              { return conflictos.isEmpty(); }

    public int celdasLlenas() {
        int n = 0;
        for (Map<String, Gramatica.Produccion> fila : celdas.values()) {
            n += fila.size();
        }
        return n;
    }

    /**
     * Imprime la matriz completa. Como tiene 45 columnas, se divide en bloques de columnas;
     * cada celda contiene el número de la producción y las celdas vacías se muestran con un punto.
     */
    public void imprimir(PrintStream salida) {
        List<String> noTerm = gramatica.getNoTerminales();
        List<String> term = gramatica.getTerminales();
        int anchoFila = 14;
        int columnasPorBloque = 8;
        salida.printf(" MATRIZ PREDICTIVA M[A, a]: %d filas (no terminales) x %d columnas (terminales)%n",
                noTerm.size(), term.size());
        salida.println(" Cada celda contiene el número de la producción a aplicar; '.' = celda vacía (error sintáctico).");
        for (int inicio = 0; inicio < term.size(); inicio += columnasPorBloque) {
            List<String> bloque = term.subList(inicio, Math.min(inicio + columnasPorBloque, term.size()));
            StringBuilder encabezado = new StringBuilder(String.format(" %-" + anchoFila + "s", "A \\ a"));
            for (String t : bloque) {
                encabezado.append(String.format("%-11s", abreviar(t)));
            }
            salida.println();
            salida.println(encabezado);
            salida.println(" " + "-".repeat(anchoFila + 11 * bloque.size()));
            for (String a : noTerm) {
                StringBuilder fila = new StringBuilder(String.format(" %-" + anchoFila + "s", a));
                for (String t : bloque) {
                    Gramatica.Produccion p = obtener(a, t);
                    fila.append(String.format("%-11s", p == null ? "." : String.valueOf(p.getNumero())));
                }
                salida.println(fila);
            }
        }
        salida.println();
        salida.printf(" Celdas con producción: %d de %d.  Conflictos: %d%s%n", celdasLlenas(),
                noTerm.size() * term.size(), conflictos.size(),
                conflictos.isEmpty() ? " (la gramática es LL(1))." : ".");
        for (String c : conflictos) {
            salida.println("   " + c);
        }
    }

    /** Las palabras de más de 10 caracteres se abrevian para que la columna no se deforme. */
    private static String abreviar(String terminal) {
        switch (terminal) {
            case "cargarDecimal": return "cargarDec";
            case "cargarString":  return "cargarStr";
            case "cargarBoolean": return "cargarBool";
            default:              return terminal;
        }
    }
}
