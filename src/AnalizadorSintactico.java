import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Analizador sintáctico LL(1) predictivo, dirigido por la matriz M[A, a].
 *
 *   L: lee la entrada de izquierda a derecha.
 *   L: construye una derivación por la izquierda (descendente, de la raíz a las hojas).
 *  (1): decide cada paso con un solo token de anticipación.
 *
 * Algoritmo (pila inicial: $ Programa):
 *   - Si la cima X es terminal e igual al token actual: se saca X y se avanza.
 *   - Si X es no terminal: se consulta M[X, token]. Si tiene la producción X → Y1...Yn,
 *     se saca X y se meten Yn...Y1 (Y1 queda en la cima). Es un paso de la derivación.
 *   - Si X es $ y el token es $: el programa es sintácticamente correcto.
 *   - En cualquier otro caso hay un error y se aplica la recuperación en modo pánico.
 *
 * Al expandir cada no terminal se crean sus hijos en el árbol de derivación, por lo que el
 * árbol queda construido al terminar el análisis.
 */
public class AnalizadorSintactico {

    /** Token que recibe el analizador: terminal de la gramática, lexema y posición. */
    public static final class Entrada {
        final String terminal;
        final String lexema;
        final int linea;
        final int columna;

        public Entrada(String terminal, String lexema, int linea, int columna) {
            this.terminal = terminal;
            this.lexema = lexema;
            this.linea = linea;
            this.columna = columna;
        }
    }

    /** Elemento de la pila: el símbolo de la gramática y su nodo en el árbol. */
    private static final class Elemento {
        final String simbolo;
        final NodoArbol nodo;

        Elemento(String simbolo, NodoArbol nodo) {
            this.simbolo = simbolo;
            this.nodo = nodo;
        }
    }

    private final Gramatica gramatica;
    private final MatrizPredictiva matriz;
    private final List<Entrada> entrada;
    private final List<ErrorSintactico> errores = new ArrayList<>();
    private final List<Integer> derivacion = new ArrayList<>();
    private final Set<String> sincronizacion;
    private NodoArbol raiz;
    private int pos;
    private int tokenUltimoError = -1;
    private int aciertosDesdeError = 1;   // tokens aceptados desde el último error reportado
    private List<String[]> traza;         // null si no se pidió la traza
    private String accion;                // descripción del último paso, para la traza

    public AnalizadorSintactico(Gramatica gramatica, MatrizPredictiva matriz, List<Entrada> tokens) {
        this.gramatica = gramatica;
        this.matriz = matriz;
        this.entrada = new ArrayList<>(tokens);
        Entrada ultimo = tokens.isEmpty() ? null : tokens.get(tokens.size() - 1);
        this.entrada.add(ultimo == null
                ? new Entrada(Gramatica.FIN, "fin de archivo", 1, 1)
                : new Entrada(Gramatica.FIN, "fin de archivo", ultimo.linea, ultimo.columna + ultimo.lexema.length()));

        // Tokens de sincronización comunes: los que inician una instrucción, los delimitadores
        // que cierran o separan estructuras y la palabra que cierra el programa.
        Set<String> sinc = new LinkedHashSet<>(gramatica.primeros("Instruccion"));
        sinc.addAll(List.of(";", "{", "}", ")", "]", "aterrizaje", Gramatica.FIN));
        this.sincronizacion = Collections.unmodifiableSet(sinc);
    }

    // ------------------------------------------------------------------
    // Algoritmo LL(1) con pila
    // ------------------------------------------------------------------
    /** Activa el registro de la traza (pila, entrada y acción de cada paso). */
    public void activarTraza() {
        traza = new ArrayList<>();
    }

    public void analizar() {
        Deque<Elemento> pila = new ArrayDeque<>();
        raiz = new NodoArbol(gramatica.getInicial(), false);
        pila.push(new Elemento(Gramatica.FIN, null));
        pila.push(new Elemento(gramatica.getInicial(), raiz));
        pos = 0;

        boolean seguir = true;
        while (seguir) {
            String pilaAntes = (traza == null) ? null : textoPila(pila);
            String entradaAntes = (traza == null) ? null : textoEntrada();
            seguir = paso(pila);
            if (traza != null) {
                traza.add(new String[] {pilaAntes, entradaAntes, accion});
            }
        }
    }

    /** Un paso del algoritmo. Devuelve false cuando el análisis termina. */
    private boolean paso(Deque<Elemento> pila) {
        Elemento cima = pila.peek();
        Entrada actual = entrada.get(pos);
        String x = cima.simbolo;
        String a = actual.terminal;

        // Fondo de la pila: el programa terminó.
        if (x.equals(Gramatica.FIN)) {
            if (a.equals(Gramatica.FIN)) {
                accion = "Aceptar";
            } else {
                reportar(ErrorSintactico.CODIGO_DESPUES_DEL_FIN, actual,
                        "Hay código después de 'aterrizaje': se ignora a partir de aquí.");
                accion = "Error S05: código después de aterrizaje";
            }
            return false;
        }

        // Cima terminal: debe coincidir con el token actual.
        if (!gramatica.esNoTerminal(x)) {
            if (x.equals(a)) {
                cima.nodo.asignarToken(actual.lexema, actual.linea);
                pila.pop();
                pos++;
                aciertosDesdeError++;
                accion = "Coincide " + x;
                return true;
            }
            return recuperarTerminal(pila, x, actual);
        }

        // Cima no terminal: se consulta la matriz predictiva.
        Gramatica.Produccion p = matriz.obtener(x, a);
        if (p != null) {
            expandir(pila, p);
            accion = "M[" + x + ", " + a + "] = " + p.getNumero() + ": " + p;
        } else {
            recuperarNoTerminal(pila, x, actual);
        }
        return true;
    }

    /** Reemplaza la cima X por la parte derecha de X → Y1...Yn y crea los hijos en el árbol. */
    private void expandir(Deque<Elemento> pila, Gramatica.Produccion p) {
        Elemento cima = pila.pop();
        cima.nodo.setProduccion(p.getNumero());
        derivacion.add(p.getNumero());
        if (p.esEpsilon()) {
            cima.nodo.agregarHijo(new NodoArbol(Gramatica.EPSILON, true));
            return;
        }
        List<Elemento> hijos = new ArrayList<>();
        for (String simbolo : p.getDerecha()) {
            NodoArbol hijo = new NodoArbol(simbolo, !gramatica.esNoTerminal(simbolo));
            cima.nodo.agregarHijo(hijo);
            hijos.add(new Elemento(simbolo, hijo));
        }
        for (int i = hijos.size() - 1; i >= 0; i--) {
            pila.push(hijos.get(i));
        }
    }

    // ------------------------------------------------------------------
    // Recuperación de errores (modo pánico)
    // ------------------------------------------------------------------

    /**
     * La cima es el terminal x pero llegó otro token. Devuelve false si el análisis debe terminar.
     *   - Si el archivo ya terminó: S04 y se detiene el análisis.
     *   - Si el token siguiente es justamente x, el token actual sobra: S02 y se descarta.
     *   - Si no, se supone que x faltaba: S01 y se saca x de la pila sin avanzar.
     */
    private boolean recuperarTerminal(Deque<Elemento> pila, String x, Entrada actual) {
        if (actual.terminal.equals(Gramatica.FIN)) {
            reportar(ErrorSintactico.FIN_INESPERADO, actual,
                    "El archivo terminó antes de tiempo: se esperaba " + describirTerminal(x) + ".");
            accion = "Error S04: fin de archivo, se esperaba '" + x + "'";
            return false;
        }
        Entrada siguiente = entrada.get(pos + 1);
        if (siguiente.terminal.equals(x)) {
            reportar(ErrorSintactico.SIMBOLO_INESPERADO, actual,
                    "'" + actual.lexema + "' no se esperaba aquí; se descarta.");
            accion = "Error S02: sobra '" + actual.lexema + "', se descarta";
            pos++;
            return true;
        }
        reportarFaltante(x, actual);
        accion = "Error S01: falta '" + x + "', se saca de la pila";
        pila.pop();
        return true;
    }

    /**
     * La cima es el no terminal x y la celda M[x, token] está vacía.
     *   - Si el token es de sincronización (SIGUIENTES(x), inicio de instrucción o ; { } ) ] aterrizaje $),
     *     se saca x de la pila. Si x podía derivar ε no se reporta nada todavía: el error se
     *     detecta con más precisión en el siguiente terminal. Si x era obligatorio: S03.
     *   - Si no, modo pánico: se reporta S02 una sola vez y se descartan tokens hasta encontrar
     *     uno con el que x pueda continuar o uno de sincronización.
     *   - En la lista de instrucciones (Instrucciones) solo sincronizan sus SIGUIENTES: un token
     *     que sobra entre instrucciones se descarta hasta el inicio de la siguiente instrucción.
     */
    private void recuperarNoTerminal(Deque<Elemento> pila, String x, Entrada actual) {
        if (x.equals(gramatica.getInicial()) && !actual.terminal.equals(Gramatica.FIN)) {
            // Falta 'despegue': se expande Programa de todos modos para analizar el resto del archivo;
            // el terminal 'despegue' no coincidirá y se reportará como faltante (S01).
            expandir(pila, gramatica.getProduccion(1));
            accion = "M[" + x + ", " + actual.terminal + "] vacía: se expande la producción 1 de todos modos";
            return;
        }
        boolean listaInstrucciones = x.equals("Instrucciones");
        boolean sincroniza = gramatica.siguientes(x).contains(actual.terminal)
                || actual.terminal.equals(Gramatica.FIN)
                || (!listaInstrucciones && sincronizacion.contains(actual.terminal));
        if (sincroniza) {
            if (!gramatica.esAnulable(x)) {
                if (actual.terminal.equals(Gramatica.FIN)) {
                    reportar(ErrorSintactico.FIN_INESPERADO, actual,
                            "El archivo terminó antes de tiempo: falta " + describirNoTerminal(x) + ".");
                } else if (pos > 0 && debeReportar(ErrorSintactico.CONSTRUCCION_INCOMPLETA)) {
                    // Se reporta donde falta: justo después del token anterior.
                    Entrada anterior = entrada.get(pos - 1);
                    errores.add(new ErrorSintactico(ErrorSintactico.CONSTRUCCION_INCOMPLETA, anterior.linea,
                            anterior.columna + anterior.lexema.length(), actual.lexema,
                            "Falta " + describirNoTerminal(x) + " después de '" + anterior.lexema + "'."));
                }
            }
            accion = "M[" + x + ", " + actual.terminal + "] vacía; '" + actual.terminal + "' sincroniza: se saca " + x
                    + (gramatica.esAnulable(x) ? "" : " (S03)");
            pila.pop();
        } else {
            reportar(ErrorSintactico.SIMBOLO_INESPERADO, actual, mensajeInesperado(x, actual));
            int desde = pos;
            Set<String> continuar = new LinkedHashSet<>(matriz.esperados(x));
            continuar.addAll(gramatica.siguientes(x));
            if (!listaInstrucciones) {
                continuar.addAll(sincronizacion);
            }
            do {
                pos++;
            } while (!continuar.contains(entrada.get(pos).terminal) && !entrada.get(pos).terminal.equals(Gramatica.FIN));
            accion = "M[" + x + ", " + actual.terminal + "] vacía: S02, se descartan " + (pos - desde) + " token(s)";
        }
    }

    private String mensajeInesperado(String x, Entrada actual) {
        boolean comparacion = gramatica.primeros("OpRel").contains(actual.terminal);
        if (comparacion && (x.equals("ConjuncionP") || x.equals("ExpresionP"))) {
            return "'" + actual.lexema + "': no se pueden encadenar comparaciones; use acoplar "
                    + "(por ejemplo: a < b acoplar b < c).";
        }
        String esperados = describirEsperados(x);
        return "'" + actual.lexema + "' no se esperaba aquí; se descarta"
                + (esperados == null ? "." : ". Se esperaba " + esperados + ".");
    }

    /** S01 se reporta en la posición del token anterior: ahí es donde falta el símbolo. */
    private void reportarFaltante(String x, Entrada actual) {
        if (pos == 0) {
            reportar(ErrorSintactico.FALTA_SIMBOLO, actual,
                    "Se esperaba " + describirTerminal(x) + " al inicio del programa.");
            return;
        }
        Entrada anterior = entrada.get(pos - 1);
        if (!debeReportar(ErrorSintactico.FALTA_SIMBOLO)) {
            return;
        }
        errores.add(new ErrorSintactico(ErrorSintactico.FALTA_SIMBOLO, anterior.linea,
                anterior.columna + anterior.lexema.length(), actual.lexema, "Se esperaba " + describirTerminal(x) + " después de '" + anterior.lexema + "'."));
    }

    /** Registra el error, salvo que sea una consecuencia del error anterior (ver debeReportar). */
    private void reportar(String codigo, Entrada token, String descripcion) {
        if (debeReportar(codigo)) {
            errores.add(new ErrorSintactico(codigo, token.linea, token.columna, token.lexema, descripcion));
        }
    }

    /**
     * Evita errores en cascada: no se reporta un segundo error en el mismo token, ni un error nuevo
     * si desde el anterior no se ha aceptado ningún token (salvo el fin de archivo, que siempre se informa).
     */
    private boolean debeReportar(String codigo) {
        boolean esFin = codigo.equals(ErrorSintactico.FIN_INESPERADO) || codigo.equals(ErrorSintactico.CODIGO_DESPUES_DEL_FIN);
        if (pos == tokenUltimoError || (aciertosDesdeError == 0 && !esFin)) {
            return false;
        }
        tokenUltimoError = pos;
        aciertosDesdeError = 0;
        return true;
    }

    // ------------------------------------------------------------------
    // Mensajes en términos del programador
    // ------------------------------------------------------------------
    private static final Map<String, String> TERMINALES_LEGIBLES = Map.of(
            "id", "un identificador",
            "entero", "un número entero",
            "decimal", "un número decimal",
            "caracter", "un carácter entre comillas simples",
            "cadena", "una cadena entre comillas dobles",
            "booleano", "encendido o apagado",
            Gramatica.FIN, "el fin del archivo");

    static String describirTerminal(String t) {
        return TERMINALES_LEGIBLES.getOrDefault(t, "'" + t + "'");
    }

    private static final Map<String, String> NO_TERMINALES_LEGIBLES = Map.ofEntries(
            Map.entry("Programa", "'despegue' al inicio del programa"),
            Map.entry("Instruccion", "una instrucción"),
            Map.entry("Declaracion", "una declaración"),
            Map.entry("DeclResto", "'<-', '[' o ';' en la declaración"),
            Map.entry("Tipo", "un tipo de dato (cargarInt, cargarDecimal, cargarChar, cargarString o cargarBoolean)"),
            Map.entry("ListaExpr", "al menos un valor"),
            Map.entry("InicioVueltas", "la inicialización del contador de vueltas"),
            Map.entry("Caso", "al menos un 'canal'"),
            Map.entry("ValorCanal", "el valor del canal (entero, carácter o cadena)"),
            Map.entry("Bloque", "un bloque entre llaves { }"),
            Map.entry("OpRel", "un operador de comparación"));

    private static String describirNoTerminal(String a) {
        return NO_TERMINALES_LEGIBLES.getOrDefault(a, "una expresión (valor, variable u operación)");
    }

    private static final Set<String> INICIO_EXPRESION =
            Set.of("Expresion", "Conjuncion", "Relacion", "Aritmetica", "Termino", "Factor", "Primario");

    /** Lo que se esperaba en lugar del token: una lista corta, una construcción o null si no es claro. */
    private String describirEsperados(String x) {
        Set<String> esperados = matriz.esperados(x);
        if (esperados.size() <= 4) {
            List<String> lista = esperados.stream().map(AnalizadorSintactico::describirTerminal)
                    .collect(Collectors.toList());
            String ultimo = lista.remove(lista.size() - 1);
            return lista.isEmpty() ? ultimo : String.join(", ", lista) + " o " + ultimo;
        }
        if (NO_TERMINALES_LEGIBLES.containsKey(x) || INICIO_EXPRESION.contains(x)) {
            return describirNoTerminal(x);
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Resultados
    // ------------------------------------------------------------------
    public List<ErrorSintactico> getErrores()  { return Collections.unmodifiableList(errores); }
    public List<Integer> getDerivacion()       { return Collections.unmodifiableList(derivacion); }
    public NodoArbol getArbol()                { return raiz; }
    public boolean esCorrecto()                { return errores.isEmpty(); }
    public List<String[]> getTraza()           { return traza == null ? List.of() : Collections.unmodifiableList(traza); }

    /** Pila de abajo ($) hacia arriba (la cima queda a la derecha). */
    private static String textoPila(Deque<Elemento> pila) {
        List<String> simbolos = new ArrayList<>();
        pila.descendingIterator().forEachRemaining(e -> simbolos.add(e.simbolo));
        return String.join(" ", simbolos);
    }

    /** Tokens que faltan por leer, terminando en $. */
    private String textoEntrada() {
        List<String> resto = new ArrayList<>();
        for (int i = pos; i < entrada.size(); i++) {
            resto.add(entrada.get(i).terminal);
        }
        return String.join(" ", resto);
    }

    /**
     * Formas sentenciales de la derivación por la izquierda: en cada paso se reemplaza el
     * no terminal más a la izquierda por la parte derecha de la producción aplicada.
     */
    public List<String> formasSentenciales() {
        List<String> formas = new ArrayList<>();
        List<String> actual = new ArrayList<>(List.of(gramatica.getInicial()));
        formas.add(gramatica.getInicial());
        for (int numero : derivacion) {
            Gramatica.Produccion p = gramatica.getProduccion(numero);
            int i = 0;
            while (i < actual.size() && !gramatica.esNoTerminal(actual.get(i))) {
                i++;
            }
            if (i == actual.size() || !actual.get(i).equals(p.getIzquierda())) {
                break;  // solo ocurre si hubo errores: la derivación quedó incompleta
            }
            actual.remove(i);
            actual.addAll(i, p.getDerecha());
            formas.add("(" + numero + ") " + (actual.isEmpty() ? Gramatica.EPSILON : String.join(" ", actual)));
        }
        return formas;
    }
}
