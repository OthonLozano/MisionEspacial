import java.awt.GraphicsEnvironment;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Programa principal del analizador léxico del lenguaje Misión Espacial.
 *
 * Uso:
 *   java -cp build/classes AnalizadorLexico test/completo.mse
 *   java -cp build/classes AnalizadorLexico          (abre un cuadro de diálogo)
 *
 * Salida: tabla de tokens, tabla de símbolos, tabla de errores léxicos y resumen.
 * El análisis no se detiene ante un error: lo registra y continúa (Unidad 4, 4.4).
 */
public class AnalizadorLexico {

    public static final String EXTENSION = ".mse";
    private static final int ANCHO_LEXEMA = 28;

    /** Token válido reconocido, con su posición. */
    static class TokenValido {
        final int kind;
        final String tipo;
        final String categoria;
        final String lexema;
        final int linea;
        final int columna;
        final Integer indiceSimbolo;

        TokenValido(int kind, String tipo, String categoria, String lexema, int linea, int columna,
                    Integer indiceSimbolo) {
            this.kind = kind;
            this.tipo = tipo;
            this.categoria = categoria;
            this.lexema = lexema;
            this.linea = linea;
            this.columna = columna;
            this.indiceSimbolo = indiceSimbolo;
        }
    }

    private final List<TokenValido> tokens = new ArrayList<>();
    private final List<ErrorLexico> errores = new ArrayList<>();
    private final TablaSimbolos tablaSimbolos = new TablaSimbolos();

    // ------------------------------------------------------------------
    // Punto de entrada
    // ------------------------------------------------------------------
    public static void main(String[] args) {
        File archivo = (args.length > 0) ? new File(args[0]) : seleccionarArchivo();
        if (archivo == null) {
            System.out.println("No se seleccionó ningún archivo.");
            System.out.println("Uso: java -cp build/classes AnalizadorLexico <archivo" + EXTENSION + ">");
            System.exit(1);
        }

        String problema = validarArchivo(archivo);
        if (problema != null) {
            System.out.println("ERROR: " + problema);
            System.exit(1);
        }

        AnalizadorLexico analizador = new AnalizadorLexico();
        try {
            analizador.analizar(archivo);
        } catch (IOException e) {
            System.out.println("ERROR: no fue posible leer el archivo: " + e.getMessage());
            System.exit(1);
        }
        analizador.imprimirReporte(archivo);
        System.exit(analizador.errores.isEmpty() ? 0 : 2);
    }

    /** Abre un cuadro de diálogo para elegir el archivo fuente. */
    static File seleccionarArchivo() {
        if (GraphicsEnvironment.isHeadless()) {
            return null;
        }
        JFileChooser selector = new JFileChooser(new File("test"));
        selector.setDialogTitle("Seleccione un archivo fuente de Misión Espacial");
        selector.setFileFilter(new FileNameExtensionFilter("Archivos Misión Espacial (*" + EXTENSION + ")", "mse"));
        return (selector.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) ? selector.getSelectedFile() : null;
    }

    /** Verifica existencia, permisos y extensión. Devuelve null si todo es correcto. */
    static String validarArchivo(File archivo) {
        if (!archivo.exists())                 return "el archivo no existe: " + archivo.getPath();
        if (!archivo.isFile())                 return "la ruta no corresponde a un archivo: " + archivo.getPath();
        if (!archivo.canRead())                return "no hay permisos de lectura: " + archivo.getPath();
        if (!archivo.getName().toLowerCase().endsWith(EXTENSION))
            return "extensión no válida. Se esperaba un archivo " + EXTENSION;
        return null;
    }

    // ------------------------------------------------------------------
    // Análisis
    // ------------------------------------------------------------------
    public void analizar(File archivo) throws IOException {
        try (Reader lector = new BufferedReader(
                new InputStreamReader(Files.newInputStream(archivo.toPath()), StandardCharsets.UTF_8))) {

            SimpleCharStream flujo = new SimpleCharStream(lector);
            flujo.setTabSize(4);
            MisionEspacialTokenManager lexer = new MisionEspacialTokenManager(flujo);

            String tipoPendiente = null;        // tipo leído en cargarX, espera un identificador
            String recienDeclarado = null;      // identificador recién declarado (para detectar arreglos)

            while (true) {
                Token t;
                try {
                    t = lexer.getNextToken();
                } catch (Throwable fallo) {
                    // Red de seguridad: no debería ocurrir gracias a ERR_CARACTER_INVALIDO.
                    errores.add(new ErrorLexico("E00", 0, 0, "", "Error interno del analizador: " + fallo.getMessage()));
                    break;
                }

                if (t.kind == MisionEspacialConstants.EOF) {
                    break;
                }

                String[] error = ErrorLexico.describir(t.kind, t.image);
                if (error != null) {
                    errores.add(new ErrorLexico(error[0], t.beginLine, t.beginColumn, t.image, error[1]));
                    continue;
                }

                Integer indice = null;
                if (recienDeclarado != null && t.kind == MisionEspacialConstants.CORCHETE_ABRE) {
                    tablaSimbolos.marcarComoArreglo(recienDeclarado);
                }
                recienDeclarado = null;

                if (t.kind == MisionEspacialConstants.IDENTIFICADOR) {
                    indice = tablaSimbolos.registrar(t.image, t.beginLine, t.beginColumn);
                    if (tipoPendiente != null) {
                        tablaSimbolos.declarar(t.image, tipoPendiente, t.beginLine);
                        recienDeclarado = t.image;
                    }
                }
                tipoPendiente = tipoDeclarado(t.kind);
                tokens.add(new TokenValido(t.kind, nombreToken(t.kind), categoria(t.kind), t.image,
                                           t.beginLine, t.beginColumn, indice));
            }
        }
    }

    /** Tipo de dato asociado a una palabra de declaración, o null si no lo es. */
    private static String tipoDeclarado(int tipo) {
        switch (tipo) {
            case MisionEspacialConstants.CARGAR_CHAR:    return "Char";
            case MisionEspacialConstants.CARGAR_INT:     return "Int";
            case MisionEspacialConstants.CARGAR_DECIMAL: return "Decimal";
            case MisionEspacialConstants.CARGAR_STRING:  return "String";
            case MisionEspacialConstants.CARGAR_BOOLEAN: return "Boolean";
            default:                                     return null;
        }
    }

    /** Nombres de los tokens (DESPEGUE, ASIGNACION, ...) obtenidos de las constantes de JavaCC. */
    private static final java.util.Map<Integer, String> NOMBRES = new java.util.HashMap<>();
    static {
        for (java.lang.reflect.Field campo : MisionEspacialConstants.class.getFields()) {
            if (campo.getType() == int.class && !campo.getName().equals("DEFAULT")) {
                try {
                    NOMBRES.put(campo.getInt(null), campo.getName());
                } catch (IllegalAccessException ignorada) {
                    // No ocurre: los campos de la interfaz son públicos.
                }
            }
        }
    }

    private static String nombreToken(int tipo) {
        return NOMBRES.getOrDefault(tipo, MisionEspacialConstants.tokenImage[tipo]);
    }

    /** Categoría del token para la tabla de salida. */
    private static String categoria(int tipo) {
        switch (tipo) {
            case MisionEspacialConstants.DESPEGUE:
            case MisionEspacialConstants.ATERRIZAJE:
            case MisionEspacialConstants.CARGAR_CHAR:
            case MisionEspacialConstants.CARGAR_INT:
            case MisionEspacialConstants.CARGAR_DECIMAL:
            case MisionEspacialConstants.CARGAR_STRING:
            case MisionEspacialConstants.CARGAR_BOOLEAN:
            case MisionEspacialConstants.RADAR:
            case MisionEspacialConstants.DESVIO:
            case MisionEspacialConstants.ORBITAR:
            case MisionEspacialConstants.VUELTAS:
            case MisionEspacialConstants.FRECUENCIA:
            case MisionEspacialConstants.CANAL:
            case MisionEspacialConstants.ESTATICA:
            case MisionEspacialConstants.ABORTAR:
            case MisionEspacialConstants.TRANSMITIR:
                return "Palabra reservada";
            case MisionEspacialConstants.VALOR_BOOLEANO:
                return "Valor booleano";
            case MisionEspacialConstants.OP_ACOPLAR:
            case MisionEspacialConstants.OP_RESPALDO:
            case MisionEspacialConstants.OP_INVERTIR:
                return "Operador booleano";
            case MisionEspacialConstants.OP_SUMA:
            case MisionEspacialConstants.OP_RESTA:
            case MisionEspacialConstants.OP_MULT:
            case MisionEspacialConstants.OP_DIV:
                return "Operador aritmético";
            case MisionEspacialConstants.OP_MAYOR:
            case MisionEspacialConstants.OP_MENOR:
            case MisionEspacialConstants.OP_IGUAL:
            case MisionEspacialConstants.OP_MAYOR_IGUAL:
            case MisionEspacialConstants.OP_MENOR_IGUAL:
            case MisionEspacialConstants.OP_DIFERENTE:
                return "Operador de comparación";
            case MisionEspacialConstants.ASIGNACION:
                return "Asignación";
            case MisionEspacialConstants.IDENTIFICADOR:
                return "Identificador";
            case MisionEspacialConstants.NUM_ENTERO:
            case MisionEspacialConstants.NUM_DECIMAL:
            case MisionEspacialConstants.LITERAL_CHAR:
            case MisionEspacialConstants.LITERAL_STRING:
                return "Literal";
            default:
                return "Delimitador";
        }
    }

    // ------------------------------------------------------------------
    // Resultados (los usa también el programa principal Compilador)
    // ------------------------------------------------------------------
    List<TokenValido> getTokens()           { return tokens; }
    List<ErrorLexico> getErrores()          { return errores; }
    TablaSimbolos getTablaSimbolos()        { return tablaSimbolos; }

    // ------------------------------------------------------------------
    // Reporte
    // ------------------------------------------------------------------
    static void imprimirEncabezado(String titulo, File archivo) {
        String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        linea('=');
        System.out.println(" " + titulo);
        System.out.println(" Archivo: " + archivo.getName() + "    Fecha: " + fecha);
        linea('=');
    }

    private void imprimirReporte(File archivo) {
        imprimirEncabezado("ANALIZADOR LÉXICO - LENGUAJE MISIÓN ESPACIAL", archivo);
        imprimirTablas();
        imprimirErrores();
        imprimirResumen();
    }

    /**
     * Tabla de tokens y tabla de símbolos. Los errores no van aquí: el programa Compilador los
     * reúne con los sintácticos en una sola tabla de errores.
     */
    void imprimirTablas() {
        // 1. Tabla de tokens
        System.out.println();
        System.out.println(" TABLA DE TOKENS");
        linea('-');
        System.out.printf(" %-5s %-6s %-5s %-24s %-" + ANCHO_LEXEMA + "s %s%n",
                "No.", "Línea", "Col.", "Token", "Lexema", "Categoría");
        linea('-');
        int n = 1;
        for (TokenValido t : tokens) {
            String lexema = recortar(t.lexema);
            if (t.indiceSimbolo != null) {
                lexema = recortar(t.lexema + " [TS:" + t.indiceSimbolo + "]");
            }
            System.out.printf(" %-5d %-6d %-5d %-24s %-" + ANCHO_LEXEMA + "s %s%n",
                    n++, t.linea, t.columna, t.tipo, lexema, t.categoria);
        }
        if (tokens.isEmpty()) System.out.println(" (sin tokens válidos)");

        // 2. Tabla de símbolos
        System.out.println();
        System.out.println(" TABLA DE SÍMBOLOS (identificadores)");
        linea('-');
        System.out.printf(" %-7s %-20s %-13s %-10s %-12s %-12s %s%n",
                "Índice", "Identificador", "Tipo", "Categoría", "Lín. decl.", "Apariciones", "Líneas");
        linea('-');
        for (TablaSimbolos.Simbolo s : tablaSimbolos.getSimbolos()) {
            String lineas = s.getLineas().stream().distinct().map(String::valueOf).collect(Collectors.joining(", "));
            System.out.printf(" %-7d %-20s %-13s %-10s %-12s %-12d %s%n",
                    s.getIndice(), recortar(s.getNombre()), s.getTipo(), s.getCategoria(),
                    s.getLineaDeclaracion(), s.getApariciones(), lineas);
        }
        if (tablaSimbolos.tamanio() == 0) System.out.println(" (sin identificadores)");
    }

    /** Tabla de errores del analizador léxico cuando se ejecuta solo (Unidad 4). */
    private void imprimirErrores() {
        System.out.println();
        System.out.println(" TABLA DE ERRORES LÉXICOS");
        linea('-');
        if (errores.isEmpty()) {
            System.out.println(" No se encontraron errores léxicos.");
        } else {
            System.out.printf(" %-5s %-7s %-6s %-5s %-" + ANCHO_LEXEMA + "s %s%n",
                    "No.", "Código", "Línea", "Col.", "Lexema", "Descripción");
            linea('-');
            int e = 1;
            for (ErrorLexico err : errores) {
                System.out.printf(" %-5d %-7s %-6d %-5d %-" + ANCHO_LEXEMA + "s %s%n",
                        e++, err.getCodigo(), err.getLinea(), err.getColumna(),
                        recortar(err.getLexema()), err.getDescripcion());
            }
        }
    }

    private void imprimirResumen() {
        System.out.println();
        linea('=');
        System.out.println(" RESUMEN");
        linea('-');
        System.out.printf(" %-32s %d%n", "Tokens válidos:", tokens.size());
        System.out.printf(" %-32s %d%n", "Identificadores distintos:", tablaSimbolos.tamanio());
        System.out.printf(" %-32s %d%n", "Identificadores sin declarar:", tablaSimbolos.noDeclarados());
        System.out.printf(" %-32s %d%n", "Errores léxicos:", errores.size());
        linea('-');
        if (errores.isEmpty()) {
            System.out.println(" RESULTADO: el archivo es léxicamente correcto.");
        } else {
            System.out.println(" RESULTADO: el archivo contiene " + errores.size()
                    + (errores.size() == 1 ? " error léxico." : " errores léxicos."));
        }
        linea('=');
    }

    /** Escapa saltos de línea y recorta lexemas largos para que la tabla no se deforme. */
    static String recortar(String texto) {
        String limpio = texto.replace("\r", "").replace("\n", "\\n").replace("\t", "\\t");
        return (limpio.length() > ANCHO_LEXEMA) ? limpio.substring(0, ANCHO_LEXEMA - 3) + "..." : limpio;
    }

    static void linea(char c) {
        System.out.println(String.valueOf(c).repeat(110));
    }
}
