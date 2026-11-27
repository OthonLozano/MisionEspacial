import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Gramática libre de contexto LL(1) del lenguaje Misión Espacial (ver docs/Gramatica.md).
 *
 * Las producciones se escriben como texto, igual que en el documento, y al crear el objeto
 * se convierten en datos. A partir de ellas se calculan los símbolos anulables y los
 * conjuntos PRIMEROS y SIGUIENTES, que después usa la matriz predictiva.
 *
 * Convención: los no terminales empiezan con mayúscula; los terminales son las palabras y
 * símbolos del lenguaje y las clases de token id, entero, decimal, caracter, cadena y booleano.
 */
public final class Gramatica {

    public static final String EPSILON = "ε";
    public static final String FIN = "$";

    /** Gramática LL(1) final: 38 no terminales, 81 producciones (numeradas en orden). */
    static final String TEXTO = """
        Programa      -> despegue Instrucciones aterrizaje
        Instrucciones -> Instruccion Instrucciones | ε
        Instruccion   -> Declaracion | Asignacion | Salida | Condicional | CicloOrbitar | CicloVueltas | Seleccion | Abortar
        Declaracion   -> Tipo id DeclResto
        DeclResto     -> [ entero ] InicArreglo ; | InicSimple ;
        InicArreglo   -> <- [ ListaExpr ] | ε
        InicSimple    -> <- Expresion | ε
        Tipo          -> cargarInt | cargarDecimal | cargarChar | cargarString | cargarBoolean
        ListaExpr     -> Expresion MasExpr
        MasExpr       -> , Expresion MasExpr | ε
        Asignacion    -> id Indice <- Expresion ;
        Indice        -> [ Expresion ] | ε
        Salida        -> transmitir ( ListaExpr ) ;
        Condicional   -> radar ( Expresion ) Bloque Desvio
        Desvio        -> desvio Bloque | ε
        CicloOrbitar  -> orbitar ( Expresion ) Bloque
        CicloVueltas  -> vueltas ( InicioVueltas ; Expresion ; id <- Expresion ) Bloque
        InicioVueltas -> Tipo id <- Expresion | id <- Expresion
        Seleccion     -> frecuencia ( Expresion ) { Caso MasCasos Defecto }
        Caso          -> canal ValorCanal : Instrucciones
        MasCasos      -> Caso MasCasos | ε
        Defecto       -> estatica : Instrucciones | ε
        ValorCanal    -> entero | caracter | cadena
        Abortar       -> abortar ;
        Bloque        -> { Instrucciones }
        Expresion     -> Conjuncion ExpresionP
        ExpresionP    -> respaldo Conjuncion ExpresionP | ε
        Conjuncion    -> Relacion ConjuncionP
        ConjuncionP   -> acoplar Relacion ConjuncionP | ε
        Relacion      -> Aritmetica RelacionP
        RelacionP     -> OpRel Aritmetica | ε
        OpRel         -> = | <> | < | > | <= | >=
        Aritmetica    -> Termino AritmeticaP
        AritmeticaP   -> + Termino AritmeticaP | - Termino AritmeticaP | ε
        Termino       -> Factor TerminoP
        TerminoP      -> * Factor TerminoP | / Factor TerminoP | ε
        Factor        -> invertir Factor | - Factor | Primario
        Primario      -> entero | decimal | caracter | cadena | booleano | id Indice | ( Expresion )
        """;

    /** Una producción A → X1 X2 ... Xn. Si la parte derecha está vacía, la producción es A → ε. */
    public static final class Produccion {
        private final int numero;
        private final String izquierda;
        private final List<String> derecha;

        Produccion(int numero, String izquierda, List<String> derecha) {
            this.numero = numero;
            this.izquierda = izquierda;
            this.derecha = Collections.unmodifiableList(derecha);
        }

        public int getNumero()            { return numero; }
        public String getIzquierda()      { return izquierda; }
        public List<String> getDerecha()  { return derecha; }
        public boolean esEpsilon()        { return derecha.isEmpty(); }

        public String parteDerecha() {
            return derecha.isEmpty() ? EPSILON : String.join(" ", derecha);
        }

        @Override
        public String toString() {
            return izquierda + " → " + parteDerecha();
        }
    }

    private final List<Produccion> producciones = new ArrayList<>();
    private final List<String> noTerminales = new ArrayList<>();
    private final List<String> terminales;                       // ordenados como los tokens del .jj, $ al final
    private final Set<String> anulables = new LinkedHashSet<>();
    private final Map<String, Set<String>> primeros = new LinkedHashMap<>();
    private final Map<String, Set<String>> siguientes = new LinkedHashMap<>();

    public Gramatica() {
        leer(TEXTO);
        terminales = ordenarTerminales();
        calcularAnulables();
        calcularPrimeros();
        calcularSiguientes();
    }

    // ------------------------------------------------------------------
    // Lectura de las producciones
    // ------------------------------------------------------------------
    private void leer(String texto) {
        int numero = 1;
        for (String linea : texto.strip().split("\n")) {
            String[] partes = linea.split("->");
            String izquierda = partes[0].trim();
            if (!noTerminales.contains(izquierda)) {
                noTerminales.add(izquierda);
            }
            for (String alternativa : partes[1].split("\\|")) {
                List<String> derecha = new ArrayList<>();
                for (String simbolo : alternativa.trim().split("\\s+")) {
                    if (!simbolo.equals(EPSILON)) {
                        derecha.add(simbolo);
                    }
                }
                producciones.add(new Produccion(numero++, izquierda, derecha));
            }
        }
    }

    /** Terminales en el orden en que se definen los tokens en MisionEspacial.jj, con $ al final. */
    private List<String> ordenarTerminales() {
        Set<String> usados = new LinkedHashSet<>();
        for (Produccion p : producciones) {
            for (String s : p.getDerecha()) {
                if (!esNoTerminal(s)) {
                    usados.add(s);
                }
            }
        }
        for (String t : usados) {
            if (!TOKEN_DE_TERMINAL.containsKey(t)) {
                throw new IllegalStateException("El terminal '" + t + "' de la gramática no corresponde a ningún token.");
            }
        }
        List<String> orden = new ArrayList<>(usados);
        orden.sort((a, b) -> Integer.compare(TOKEN_DE_TERMINAL.get(a), TOKEN_DE_TERMINAL.get(b)));
        orden.add(FIN);
        return Collections.unmodifiableList(orden);
    }

    // ------------------------------------------------------------------
    // Anulables, PRIMEROS y SIGUIENTES (algoritmos de punto fijo)
    // ------------------------------------------------------------------

    /** A es anulable si tiene una producción cuya parte derecha completa puede derivar ε. */
    private void calcularAnulables() {
        boolean cambio = true;
        while (cambio) {
            cambio = false;
            for (Produccion p : producciones) {
                if (!anulables.contains(p.getIzquierda()) && anulables.containsAll(p.getDerecha())) {
                    anulables.add(p.getIzquierda());
                    cambio = true;
                }
            }
        }
    }

    /**
     * PRIMEROS(A): para cada producción A → X1 ... Xn se agrega PRIMEROS(X1); si X1 es anulable,
     * también PRIMEROS(X2), y así sucesivamente. Se repite hasta que ningún conjunto cambie.
     */
    private void calcularPrimeros() {
        for (String a : noTerminales) {
            primeros.put(a, new LinkedHashSet<>());
        }
        boolean cambio = true;
        while (cambio) {
            cambio = false;
            for (Produccion p : producciones) {
                Set<String> nuevos = primerosDe(p.getDerecha());
                if (primeros.get(p.getIzquierda()).addAll(nuevos)) {
                    cambio = true;
                }
            }
        }
    }

    /**
     * SIGUIENTES(B): $ para el símbolo inicial; para cada A → α B β se agrega PRIMEROS(β) sin ε,
     * y si β puede derivar ε (o no existe) se agrega SIGUIENTES(A).
     */
    private void calcularSiguientes() {
        for (String a : noTerminales) {
            siguientes.put(a, new LinkedHashSet<>());
        }
        siguientes.get(getInicial()).add(FIN);
        boolean cambio = true;
        while (cambio) {
            cambio = false;
            for (Produccion p : producciones) {
                List<String> der = p.getDerecha();
                for (int i = 0; i < der.size(); i++) {
                    String b = der.get(i);
                    if (!esNoTerminal(b)) {
                        continue;
                    }
                    Set<String> beta = primerosDe(der.subList(i + 1, der.size()));
                    Set<String> nuevos = new LinkedHashSet<>(beta);
                    nuevos.remove(EPSILON);
                    if (beta.contains(EPSILON)) {
                        nuevos.addAll(siguientes.get(p.getIzquierda()));
                    }
                    if (siguientes.get(b).addAll(nuevos)) {
                        cambio = true;
                    }
                }
            }
        }
    }

    /** PRIMEROS de una secuencia de símbolos. Contiene ε si toda la secuencia puede derivar ε. */
    public Set<String> primerosDe(List<String> secuencia) {
        Set<String> resultado = new LinkedHashSet<>();
        for (String s : secuencia) {
            if (!esNoTerminal(s)) {
                resultado.add(s);
                return resultado;
            }
            for (String x : primeros.get(s)) {
                if (!x.equals(EPSILON)) {
                    resultado.add(x);
                }
            }
            if (!anulables.contains(s)) {
                return resultado;
            }
        }
        resultado.add(EPSILON);
        return resultado;
    }

    // ------------------------------------------------------------------
    // Consultas
    // ------------------------------------------------------------------
    public List<Produccion> getProducciones()       { return Collections.unmodifiableList(producciones); }
    public Produccion getProduccion(int numero)     { return producciones.get(numero - 1); }
    public List<String> getNoTerminales()           { return Collections.unmodifiableList(noTerminales); }
    public List<String> getTerminales()             { return terminales; }
    public String getInicial()                      { return noTerminales.get(0); }
    public boolean esNoTerminal(String simbolo)     { return !simbolo.isEmpty() && Character.isUpperCase(simbolo.charAt(0)); }
    public boolean esAnulable(String noTerminal)    { return anulables.contains(noTerminal); }

    /** PRIMEROS(A); incluye ε si A es anulable. */
    public Set<String> primeros(String noTerminal) {
        Set<String> r = new LinkedHashSet<>(primeros.get(noTerminal));
        if (anulables.contains(noTerminal)) {
            r.add(EPSILON);
        }
        return r;
    }

    public Set<String> siguientes(String noTerminal) {
        return Collections.unmodifiableSet(siguientes.get(noTerminal));
    }

    // ------------------------------------------------------------------
    // Relación entre los terminales de la gramática y los tokens de JavaCC
    // ------------------------------------------------------------------

    /** Clases de token que en la gramática se escriben con un nombre corto. */
    private static final Map<String, String> CLASES = Map.of(
            "IDENTIFICADOR", "id",
            "NUM_ENTERO", "entero",
            "NUM_DECIMAL", "decimal",
            "LITERAL_CHAR", "caracter",
            "LITERAL_STRING", "cadena",
            "VALOR_BOOLEANO", "booleano",
            "EOF", FIN);

    private static final Map<String, Integer> TOKEN_DE_TERMINAL = new HashMap<>();
    private static final Map<Integer, String> TERMINAL_DE_TOKEN = new HashMap<>();
    private static final Map<String, String> NOMBRE_TOKEN = new HashMap<>();

    static {
        for (java.lang.reflect.Field campo : MisionEspacialConstants.class.getFields()) {
            if (campo.getType() != int.class || campo.getName().equals("DEFAULT")) {
                continue;
            }
            try {
                int tipo = campo.getInt(null);
                String imagen = MisionEspacialConstants.tokenImage[tipo];
                String terminal = CLASES.get(campo.getName());
                if (terminal == null && imagen.startsWith("\"") && !campo.getName().startsWith("ERR_")) {
                    terminal = imagen.substring(1, imagen.length() - 1);   // "despegue" -> despegue
                }
                if (terminal != null) {
                    TOKEN_DE_TERMINAL.put(terminal, tipo);
                    TERMINAL_DE_TOKEN.put(tipo, terminal);
                    NOMBRE_TOKEN.put(terminal, campo.getName());
                }
            } catch (IllegalAccessException ignorada) {
                // No ocurre: los campos de la interfaz generada son públicos.
            }
        }
    }

    /** Terminal de la gramática que corresponde a un tipo de token, o null si no participa (errores). */
    public static String terminalDeToken(int tipoToken) {
        return TERMINAL_DE_TOKEN.get(tipoToken);
    }

    /** Nombre del token de JavaCC para un terminal: ; -> PUNTO_COMA, id -> IDENTIFICADOR. */
    public static String nombreToken(String terminal) {
        return NOMBRE_TOKEN.getOrDefault(terminal, terminal);
    }
}
