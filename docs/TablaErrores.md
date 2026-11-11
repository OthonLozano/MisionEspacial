# Tabla de errores léxicos — Lenguaje Misión Espacial

Un error léxico ocurre cuando el analizador encuentra una secuencia de caracteres que no coincide con ningún patrón válido del lenguaje (Unidad 4, sección 4.4). El analizador registra cada error con su línea y columna, descarta el lexema erróneo y continúa, de modo que reporta todos los errores en una sola ejecución.

## 1. Catálogo de errores

| Código | Error | Token de error | Ejemplo | Mensaje del analizador | Recuperación |
|---|---|---|---|---|---|
| E01 | Carácter no reconocido | ERR_CARACTER_INVALIDO | `cargarInt bono <- 1000$;` | Carácter no reconocido por el lenguaje | Descarta el carácter y continúa con el siguiente. |
| E02 | Cadena sin cerrar | ERR_CADENA_SIN_CERRAR | `"Hola tripulación;` | Cadena sin comilla doble de cierre | Descarta desde la comilla hasta el fin de la línea. |
| E03 | Literal de carácter mal formado | ERR_CHAR_MAL_FORMADO | `'AB'`, `''`, `'A` | Literal de carácter con más de un símbolo / vacío / sin comilla simple de cierre | Descarta el literal (si no está cerrado, hasta el fin de la línea). |
| E04 | Comentario de bloque sin cerrar | ERR_COMENTARIO_SIN_CERRAR | `/* comentario...` (sin `*/`) | Comentario de bloque sin cerrar (falta */) | Descarta hasta el fin del archivo. |
| E05 | Identificador con acento o eñe | ERR_IDENT_ACENTUADO | `desvío`, `añoLuz` | Identificador con acento o eñe | Descarta la palabra completa. |
| E06 | Identificador que inicia con dígito | ERR_IDENT_INICIA_DIGITO | `3motores` | Identificador que inicia con dígito | Descarta la palabra completa. |
| E07 | Número decimal incompleto | ERR_DECIMAL_INCOMPLETO | `3.` | Número decimal incompleto (falta la parte decimal) | Descarta el número con el punto. |
| E08 | Identificador que inicia con guion bajo | ERR_IDENT_GUION_BAJO | `_motor` | Identificador que inicia con guion bajo | Descarta la palabra completa. |
| E09 | Número decimal con letras pegadas | ERR_NUMERO_MAL_FORMADO | `3.5kg`, `3.abc` | Número decimal con letras pegadas | Descarta el número junto con las letras. |

## 2. Estrategia de recuperación

Se aplica una variante del **modo pánico** (Unidad 4, sección 4.4):

| Paso | Acción |
|---|---|
| 1 | Reportar el error con código, línea, columna y lexema. |
| 2 | Descartar el lexema erróneo completo, en lugar de abortar el análisis. |
| 3 | Reanudar el análisis normal en el siguiente carácter. Para cadenas y caracteres sin cerrar, el punto de sincronización es el fin de línea; para comentarios sin cerrar, el fin del archivo. |

Para que los errores E02 a E09 se reconozcan como un solo lexema (y no como varios fragmentos), se definen como tokens de error en `MisionEspacial.jj`, colocados **después** de los tokens válidos. Así, ante un empate de longitud, siempre gana el token válido; el token de error solo se elige cuando es más largo. El token E01 (`~[]`, cualquier carácter) es siempre la última regla.

## 3. Errores que NO son léxicos

Estos casos son lexemas válidos colocados en un orden incorrecto. El analizador léxico los acepta y los detectará el analizador sintáctico (Unidad 5).

| Ejemplo | Tokens que genera el analizador léxico | Fase que detecta el error |
|---|---|---|
| `cargarInt <- 5;` | CARGAR_INT, ASIGNACION, NUM_ENTERO, PUNTO_COMA | Sintáctica: falta el identificador |
| `radar combustible > 5 {` | RADAR, IDENTIFICADOR, OP_MAYOR, NUM_ENTERO, LLAVE_ABRE | Sintáctica: faltan los paréntesis |
| `transmitir("Hola")` | TRANSMITIR, PAR_ABRE, LITERAL_STRING, PAR_CIERRA | Sintáctica: falta el punto y coma |
| `Despegue` | IDENTIFICADOR | Sintáctica: el programa debe iniciar con `despegue` |
| `x == y` | IDENTIFICADOR, OP_IGUAL, OP_IGUAL, IDENTIFICADOR | Sintáctica: dos operadores seguidos (la igualdad es `=`) |
| `3.14.16` | NUM_DECIMAL, E01 (`.`), NUM_ENTERO | Léxica para el `.` suelto; el resto lo rechaza la sintáctica |
| `cargarInt x <- "texto";` | CARGAR_INT, IDENTIFICADOR, ASIGNACION, LITERAL_STRING, PUNTO_COMA | Semántica: tipos incompatibles |

## 4. Formato del reporte de errores

El programa `AnalizadorLexico` imprime la tabla de errores con las siguientes columnas:

| Columna | Contenido |
|---|---|
| No. | Número consecutivo del error |
| Código | Código del catálogo (E01–E09) |
| Línea | Línea donde inicia el lexema erróneo |
| Col. | Columna donde inicia el lexema erróneo |
| Lexema | Texto encontrado (recortado si es muy largo) |
| Descripción | Mensaje del catálogo |

Al final se muestra el resumen: número de tokens válidos, identificadores distintos, errores léxicos y el resultado del análisis.
