/**
 * Error sintáctico detectado por el analizador LL(1).
 *
 * Catálogo (ver Manual Técnico):
 *   S01  Falta un símbolo esperado        se esperaba un terminal y llegó otro; se supone que faltaba
 *   S02  Símbolo inesperado               el token no puede ir en esa posición; se descarta
 *   S03  Construcción incompleta          falta una parte obligatoria (expresión, tipo, bloque...)
 *   S04  Fin de archivo inesperado        el archivo terminó antes de completar el programa
 *   S05  Código después de aterrizaje     hay tokens después del fin del programa
 */
public class ErrorSintactico {

    public static final String FALTA_SIMBOLO = "S01";
    public static final String SIMBOLO_INESPERADO = "S02";
    public static final String CONSTRUCCION_INCOMPLETA = "S03";
    public static final String FIN_INESPERADO = "S04";
    public static final String CODIGO_DESPUES_DEL_FIN = "S05";

    /** Códigos y nombres en el orden del catálogo, para documentación y reportes. */
    public static final String[][] CATALOGO = {
        {FALTA_SIMBOLO, "Falta un símbolo esperado"},
        {SIMBOLO_INESPERADO, "Símbolo inesperado"},
        {CONSTRUCCION_INCOMPLETA, "Construcción incompleta"},
        {FIN_INESPERADO, "Fin de archivo inesperado"},
        {CODIGO_DESPUES_DEL_FIN, "Código después de aterrizaje"},
    };

    private final String codigo;
    private final int linea;
    private final int columna;
    private final String encontrado;
    private final String descripcion;

    public ErrorSintactico(String codigo, int linea, int columna, String encontrado, String descripcion) {
        this.codigo = codigo;
        this.linea = linea;
        this.columna = columna;
        this.encontrado = encontrado;
        this.descripcion = descripcion;
    }

    public String getCodigo()      { return codigo; }
    public int getLinea()          { return linea; }
    public int getColumna()        { return columna; }
    public String getEncontrado()  { return encontrado; }
    public String getDescripcion() { return descripcion; }
}
