import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Programa principal del lenguaje Misión Espacial: fase léxica (Unidad 4) y fase sintáctica (Unidad 5).
 *
 * Uso:
 *   run.sh programa.mse                      análisis léxico + sintáctico y árbol de derivación
 *   run.sh programa.mse --derivacion         además, la derivación por la izquierda paso a paso
 *   run.sh programa.mse --dot arbol.dot      además, exporta el árbol para Graphviz
 *   run.sh programa.mse --traza              además, la traza de la pila paso a paso
 *   run.sh --gramatica                       gramática numerada, PRIMEROS y SIGUIENTES
 *   run.sh --matriz                          matriz predictiva LL(1)
 *   run.sh --fnc                             gramática en Forma Normal de Chomsky
 *   run.sh                                   abre un cuadro de diálogo para elegir el archivo
 *
 * Códigos de salida: 0 correcto, 1 problema con el archivo, 2 errores léxicos, 3 errores sintácticos.
 */
public class Compilador {

    public static void main(String[] args) {
        boolean verGramatica = false;
        boolean verMatriz = false;
        boolean verFnc = false;
        boolean verDerivacion = false;
        boolean verTraza = false;
        String rutaDot = null;
        String rutaPrograma = null;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--gramatica":  verGramatica = true; break;
                case "--matriz":     verMatriz = true; break;
                case "--fnc":        verFnc = true; break;
                case "--derivacion": verDerivacion = true; break;
                case "--traza":      verTraza = true; break;
                case "--dot":
                    if (i + 1 >= args.length) {
                        System.out.println("ERROR: falta el nombre del archivo después de --dot.");
                        System.exit(1);
                    }
                    rutaDot = args[++i];
                    break;
                case "--ayuda":
                case "-h":
                    imprimirAyuda();
                    return;
                default:
                    if (args[i].startsWith("--")) {
                        System.out.println("ERROR: opción desconocida " + args[i]);
                        imprimirAyuda();
                        System.exit(1);
                    }
                    rutaPrograma = args[i];
            }
        }

        Gramatica gramatica = new Gramatica();
        MatrizPredictiva matriz = new MatrizPredictiva(gramatica);
        if (!matriz.esLL1()) {
            System.out.println("ERROR: la gramática tiene conflictos y no es LL(1): " + matriz.getConflictos());
            System.exit(1);
        }

        boolean soloInformacion = verGramatica || verMatriz || verFnc;
        if (verGramatica) imprimirGramatica(gramatica, matriz);
        if (verMatriz)    { AnalizadorLexico.linea('='); matriz.imprimir(System.out); AnalizadorLexico.linea('='); }
        if (verFnc)       { AnalizadorLexico.linea('='); new FormaNormalChomsky(gramatica).imprimir(System.out); AnalizadorLexico.linea('='); }
        if (soloInformacion && rutaPrograma == null) {
            return;
        }

        File archivo = (rutaPrograma != null) ? new File(rutaPrograma) : AnalizadorLexico.seleccionarArchivo();
        if (archivo == null) {
            System.out.println("No se seleccionó ningún archivo.");
            imprimirAyuda();
            System.exit(1);
        }
        String problema = AnalizadorLexico.validarArchivo(archivo);
        if (problema != null) {
            System.out.println("ERROR: " + problema);
            System.exit(1);
        }

        // Fase 1: análisis léxico
        AnalizadorLexico lexico = new AnalizadorLexico();
        try {
            lexico.analizar(archivo);
        } catch (IOException e) {
            System.out.println("ERROR: no fue posible leer el archivo: " + e.getMessage());
            System.exit(1);
        }

        // Fase 2: análisis sintáctico con los tokens válidos
        List<AnalizadorSintactico.Entrada> entrada = new ArrayList<>();
        for (AnalizadorLexico.TokenValido t : lexico.getTokens()) {
            entrada.add(new AnalizadorSintactico.Entrada(Gramatica.terminalDeToken(t.kind), t.lexema, t.linea, t.columna));
        }
        AnalizadorSintactico sintactico = new AnalizadorSintactico(gramatica, matriz, entrada);
        if (verTraza) {
            sintactico.activarTraza();
        }
        sintactico.analizar();

        imprimirReporte(archivo, lexico, sintactico, verDerivacion, verTraza);

        if (rutaDot != null && sintactico.esCorrecto()) {
            try {
                Files.writeString(Path.of(rutaDot), sintactico.getArbol().comoDot(), StandardCharsets.UTF_8);
                System.out.println(" Árbol exportado a " + rutaDot + "  (dibujar con: dot -Tpng " + rutaDot + " -o arbol.png)");
            } catch (IOException e) {
                System.out.println(" ERROR: no fue posible escribir " + rutaDot + ": " + e.getMessage());
            }
        }

        if (!lexico.getErrores().isEmpty()) System.exit(2);
        if (!sintactico.esCorrecto())       System.exit(3);
        System.exit(0);
    }

    // ------------------------------------------------------------------
    // Reporte del análisis
    // ------------------------------------------------------------------
    private static void imprimirReporte(File archivo, AnalizadorLexico lexico, AnalizadorSintactico sintactico,
                                        boolean verDerivacion, boolean verTraza) {
        AnalizadorLexico.imprimirEncabezado("ANALIZADOR LÉXICO Y SINTÁCTICO - LENGUAJE MISIÓN ESPACIAL", archivo);

        System.out.println();
        System.out.println(" ******** FASE 1: ANÁLISIS LÉXICO ********");
        lexico.imprimirTablas();

        System.out.println();
        System.out.println(" ******** FASE 2: ANÁLISIS SINTÁCTICO (LL(1) con matriz predictiva) ********");
        if (!lexico.getErrores().isEmpty()) {
            System.out.println(" Nota: los tokens con error léxico no se envían al analizador sintáctico.");
        }

        System.out.println();
        System.out.println(" ÁRBOL DE DERIVACIÓN  (no terminal [número de producción]; hojas: terminales y ε)");
        AnalizadorLexico.linea('-');
        if (sintactico.esCorrecto()) {
            System.out.print(sintactico.getArbol().comoTexto());
        } else {
            System.out.println(" No se muestra el árbol porque el programa tiene errores sintácticos.");
        }

        if (verDerivacion) {
            System.out.println();
            System.out.println(" DERIVACIÓN POR LA IZQUIERDA  ((n) = producción aplicada)");
            AnalizadorLexico.linea('-');
            if (sintactico.esCorrecto()) {
                List<String> formas = sintactico.formasSentenciales();
                System.out.println("     " + formas.get(0));
                for (int i = 1; i < formas.size(); i++) {
                    System.out.println("  ⇒ " + formas.get(i));
                }
            } else {
                System.out.println(" No se muestra la derivación porque el programa tiene errores sintácticos.");
            }
        }

        if (verTraza) {
            imprimirTraza(sintactico.getTraza());
        }

        imprimirTablaErrores(lexico.getErrores(), sintactico.getErrores());

        int lexicos = lexico.getErrores().size();
        int sintacticos = sintactico.getErrores().size();
        System.out.println();
        AnalizadorLexico.linea('=');
        System.out.println(" RESUMEN");
        AnalizadorLexico.linea('-');
        System.out.printf(" %-34s %d%n", "Tokens válidos:", lexico.getTokens().size());
        System.out.printf(" %-34s %d%n", "Identificadores distintos:", lexico.getTablaSimbolos().tamanio());
        System.out.printf(" %-34s %d%n", "Identificadores sin declarar:", lexico.getTablaSimbolos().noDeclarados());
        System.out.printf(" %-34s %d%n", "Errores léxicos:", lexicos);
        System.out.printf(" %-34s %d%n", "Producciones aplicadas:", sintactico.getDerivacion().size());
        if (sintactico.esCorrecto()) {
            System.out.printf(" %-34s %d nodos, altura %d%n", "Árbol de derivación:",
                    sintactico.getArbol().contarNodos(), sintactico.getArbol().altura());
        }
        System.out.printf(" %-34s %d%n", "Errores sintácticos:", sintacticos);
        AnalizadorLexico.linea('-');
        if (lexicos == 0 && sintacticos == 0) {
            System.out.println(" RESULTADO: el programa es léxica y sintácticamente correcto.");
        } else {
            System.out.println(" RESULTADO: el programa contiene " + plural(lexicos, "error léxico", "errores léxicos")
                    + " y " + plural(sintacticos, "error sintáctico", "errores sintácticos") + ".");
        }
        AnalizadorLexico.linea('=');
    }

    /** Un renglón de la tabla de errores, venga del analizador léxico o del sintáctico. */
    private record FilaError(String tipo, String codigo, int linea, int columna, String encontrado, String descripcion) { }

    /**
     * Una sola tabla con los errores léxicos (E01–E09) y sintácticos (S01–S05), en el orden
     * en que aparecen en el archivo: por línea y, dentro de la línea, por columna.
     */
    private static void imprimirTablaErrores(List<ErrorLexico> lexicos, List<ErrorSintactico> sintacticos) {
        List<FilaError> filas = new ArrayList<>();
        for (ErrorLexico e : lexicos) {
            filas.add(new FilaError("Léxico", e.getCodigo(), e.getLinea(), e.getColumna(), e.getLexema(), e.getDescripcion()));
        }
        for (ErrorSintactico e : sintacticos) {
            filas.add(new FilaError("Sintáctico", e.getCodigo(), e.getLinea(), e.getColumna(), e.getEncontrado(), e.getDescripcion()));
        }
        filas.sort(Comparator.comparingInt(FilaError::linea).thenComparingInt(FilaError::columna));

        System.out.println();
        System.out.println(" TABLA DE ERRORES  (léxicos E01–E09 y sintácticos S01–S05, en orden de aparición)");
        AnalizadorLexico.linea('-');
        if (filas.isEmpty()) {
            System.out.println(" No se encontraron errores.");
            return;
        }
        System.out.printf(" %-5s %-11s %-7s %-6s %-5s %-20s %s%n",
                "No.", "Tipo", "Código", "Línea", "Col.", "Encontrado", "Descripción");
        AnalizadorLexico.linea('-');
        int n = 1;
        for (FilaError f : filas) {
            String encontrado = AnalizadorLexico.recortar(f.encontrado());
            if (encontrado.length() > 20) {
                encontrado = encontrado.substring(0, 17) + "...";
            }
            System.out.printf(" %-5d %-11s %-7s %-6d %-5d %-20s %s%n",
                    n++, f.tipo(), f.codigo(), f.linea(), f.columna(), encontrado, f.descripcion());
        }
    }

    /** Traza del algoritmo: pila (cima a la derecha), entrada restante y acción de cada paso. */
    private static void imprimirTraza(List<String[]> traza) {
        System.out.println();
        System.out.println(" TRAZA DEL ANÁLISIS LL(1)  (pila con la cima a la derecha; entrada termina en $)");
        AnalizadorLexico.linea('-');
        System.out.printf(" %-5s %-42s %-26s %s%n", "Paso", "Pila", "Entrada", "Acción");
        AnalizadorLexico.linea('-');
        int n = 1;
        for (String[] fila : traza) {
            String pila = fila[0].length() > 42 ? "..." + fila[0].substring(fila[0].length() - 39) : fila[0];
            String ent = fila[1].length() > 26 ? fila[1].substring(0, 23) + "..." : fila[1];
            System.out.printf(" %-5d %-42s %-26s %s%n", n++, pila, ent, fila[2]);
        }
    }

    private static String plural(int n, String singular, String varios) {
        return n + " " + (n == 1 ? singular : varios);
    }

    // ------------------------------------------------------------------
    // Información de la gramática
    // ------------------------------------------------------------------
    private static void imprimirGramatica(Gramatica g, MatrizPredictiva m) {
        AnalizadorLexico.linea('=');
        System.out.printf(" GRAMÁTICA LL(1): %d no terminales, %d terminales (incluye $), %d producciones%n",
                g.getNoTerminales().size(), g.getTerminales().size(), g.getProducciones().size());
        AnalizadorLexico.linea('-');
        String anterior = "";
        for (Gramatica.Produccion p : g.getProducciones()) {
            boolean nuevo = !p.getIzquierda().equals(anterior);
            System.out.printf(" %3d  %-14s %s %s%n", p.getNumero(), nuevo ? p.getIzquierda() : "",
                    nuevo ? "→" : "|", p.parteDerecha());
            anterior = p.getIzquierda();
        }
        System.out.println();
        System.out.println(" PRIMEROS Y SIGUIENTES");
        AnalizadorLexico.linea('-');
        for (String a : g.getNoTerminales()) {
            System.out.printf(" %-14s PRIMEROS   = { %s }%n", a, String.join(", ", g.primeros(a)));
            System.out.printf(" %-14s SIGUIENTES = { %s }%n", "", String.join(", ", g.siguientes(a)));
        }
        AnalizadorLexico.linea('-');
        System.out.println(m.esLL1()
                ? " Verificación: la matriz predictiva no tiene conflictos; la gramática es LL(1)."
                : " Verificación: conflictos " + m.getConflictos());
        AnalizadorLexico.linea('=');
    }

    private static void imprimirAyuda() {
        System.out.println("Uso:");
        System.out.println("  run programa.mse [--derivacion] [--traza] [--dot arbol.dot]   analiza un programa");
        System.out.println("  run --gramatica | --matriz | --fnc                  muestra la gramática, la matriz o la FNC");
    }
}
