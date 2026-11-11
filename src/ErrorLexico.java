/**
 * Representa un error léxico detectado durante el análisis.
 * El catálogo completo de códigos está en docs/TablaErrores.md.
 */
public class ErrorLexico {

    private final String codigo;
    private final int linea;
    private final int columna;
    private final String lexema;
    private final String descripcion;

    public ErrorLexico(String codigo, int linea, int columna, String lexema, String descripcion) {
        this.codigo = codigo;
        this.linea = linea;
        this.columna = columna;
        this.lexema = lexema;
        this.descripcion = descripcion;
    }

    public String getCodigo()      { return codigo; }
    public int getLinea()          { return linea; }
    public int getColumna()        { return columna; }
    public String getLexema()      { return lexema; }
    public String getDescripcion() { return descripcion; }

    /**
     * Devuelve el código y la descripción asociados a un tipo de token de error.
     * Si el tipo no es de error, devuelve null.
     */
    public static String[] describir(int tipoToken, String lexema) {
        switch (tipoToken) {
            case MisionEspacialConstants.ERR_CARACTER_INVALIDO:
                return new String[] {"E01", "Carácter no reconocido por el lenguaje"};
            case MisionEspacialConstants.ERR_CADENA_SIN_CERRAR:
                return new String[] {"E02", "Cadena sin comilla doble de cierre"};
            case MisionEspacialConstants.ERR_CHAR_MAL_FORMADO:
                if (lexema.length() < 2 || !lexema.endsWith("'"))
                    return new String[] {"E03", "Literal de carácter sin comilla simple de cierre"};
                if (lexema.equals("''"))
                    return new String[] {"E03", "Literal de carácter vacío"};
                return new String[] {"E03", "Literal de carácter con más de un símbolo"};
            case MisionEspacialConstants.ERR_COMENTARIO_SIN_CERRAR:
                return new String[] {"E04", "Comentario de bloque sin cerrar (falta */)"};
            case MisionEspacialConstants.ERR_IDENT_ACENTUADO:
                return new String[] {"E05", "Identificador con acento o eñe"};
            case MisionEspacialConstants.ERR_IDENT_INICIA_DIGITO:
                return new String[] {"E06", "Identificador que inicia con dígito"};
            case MisionEspacialConstants.ERR_DECIMAL_INCOMPLETO:
                return new String[] {"E07", "Número decimal incompleto (falta la parte decimal)"};
            case MisionEspacialConstants.ERR_IDENT_GUION_BAJO:
                return new String[] {"E08", "Identificador que inicia con guion bajo"};
            case MisionEspacialConstants.ERR_NUMERO_MAL_FORMADO:
                return new String[] {"E09", "Número decimal con letras pegadas"};
            default:
                return null;
        }
    }
}
