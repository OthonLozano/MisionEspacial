# Tabla de errores — Lenguaje Misión Espacial

El compilador reporta en **una sola tabla** los errores de las dos fases: los errores léxicos (E01 a E09), que detecta el analizador léxico (Unidad 4), y los errores sintácticos (S01 a S05), que detecta el analizador sintáctico LL(1) (Unidad 5). Cada error se registra con su línea y columna y el análisis continúa, de modo que todos los errores aparecen en una sola ejecución.

- Un **error léxico** ocurre cuando una secuencia de caracteres no coincide con ningún patrón válido del lenguaje.
- Un **error sintáctico** ocurre cuando los tokens son válidos pero aparecen en un orden que la gramática no permite.

## 1. Catálogo de errores

| Código | Tipo | Error | Lo detecta | Ejemplo | Mensaje del compilador | Recuperación |
|---|---|---|---|---|---|---|
| E01 | Léxico | Carácter no reconocido | ERR_CARACTER_INVALIDO | `cargarInt bono <- 1000$;` | Carácter no reconocido por el lenguaje | Descarta el carácter y continúa con el siguiente. |
| E02 | Léxico | Cadena sin cerrar | ERR_CADENA_SIN_CERRAR | `"Hola tripulación;` | Cadena sin comilla doble de cierre | Descarta desde la comilla hasta el fin de la línea. |
| E03 | Léxico | Literal de carácter mal formado | ERR_CHAR_MAL_FORMADO | `'AB'`, `''`, `'A` | Literal de carácter con más de un símbolo / vacío / sin comilla simple de cierre | Descarta el literal (si no está cerrado, hasta el fin de la línea). |
| E04 | Léxico | Comentario de bloque sin cerrar | ERR_COMENTARIO_SIN_CERRAR | `/* comentario...` (sin `*/`) | Comentario de bloque sin cerrar (falta */) | Descarta hasta el fin del archivo. |
| E05 | Léxico | Identificador con acento o eñe | ERR_IDENT_ACENTUADO | `desvío`, `añoLuz` | Identificador con acento o eñe | Descarta la palabra completa. |
| E06 | Léxico | Identificador que inicia con dígito | ERR_IDENT_INICIA_DIGITO | `3motores` | Identificador que inicia con dígito | Descarta la palabra completa. |
| E07 | Léxico | Número decimal incompleto | ERR_DECIMAL_INCOMPLETO | `3.` | Número decimal incompleto (falta la parte decimal) | Descarta el número con el punto. |
| E08 | Léxico | Identificador que inicia con guion bajo | ERR_IDENT_GUION_BAJO | `_motor` | Identificador que inicia con guion bajo | Descarta la palabra completa. |
| E09 | Léxico | Número decimal con letras pegadas | ERR_NUMERO_MAL_FORMADO | `3.5kg`, `3.abc` | Número decimal con letras pegadas | Descarta el número junto con las letras. |
| S01 | Sintáctico | Falta un símbolo | Terminal en la cima que no coincide | `cargarInt combustible <- 100` sin `;` | Se esperaba ';' después de '100'. | Nivel de frase: supone que el símbolo faltaba y lo saca de la pila. |
| S02 | Sintáctico | Símbolo inesperado | Terminal que sobra o celda vacía de la matriz | `x <- 3 + * 2;`, `a < b < c` | '*' no se esperaba aquí; se descarta. | Nivel de frase (borra el token) o modo pánico (descarta tokens hasta uno de sincronización). |
| S03 | Sintáctico | Construcción incompleta | Celda vacía de un no terminal obligatorio | `transmitir();` | Falta al menos un valor después de '('. | Saca de la pila el no terminal que falta y continúa. |
| S04 | Sintáctico | Fin de archivo inesperado | Fin del archivo con la pila sin vaciar | falta `}` o `aterrizaje` | El archivo terminó antes de tiempo: se esperaba '}'. | Informa el error y termina el análisis. |
| S05 | Sintáctico | Código después de `aterrizaje` | Tokens después de vaciar la pila | `aterrizaje transmitir("x");` | Hay código después de 'aterrizaje': se ignora a partir de aquí. | Informa el error e ignora el resto del archivo. |

## 2. Estrategia de recuperación

**Errores léxicos.** Se aplica una variante del **modo pánico** (Unidad 4, sección 4.4):

| Paso | Acción |
|---|---|
| 1 | Reportar el error con código, línea, columna y lexema. |
| 2 | Descartar el lexema erróneo completo, en lugar de abortar el análisis. |
| 3 | Reanudar el análisis normal en el siguiente carácter. Para cadenas y caracteres sin cerrar, el punto de sincronización es el fin de línea; para comentarios sin cerrar, el fin del archivo. |

Para que los errores E02 a E09 se reconozcan como un solo lexema (y no como varios fragmentos), se definen como tokens de error en `MisionEspacial.jj`, colocados **después** de los tokens válidos. Así, ante un empate de longitud, siempre gana el token válido; el token de error solo se elige cuando es más largo. El token E01 (`~[]`, cualquier carácter) es siempre la última regla.

**Errores sintácticos.** Se combinan la recuperación a **nivel de frase**, cuando la cima de la pila es un terminal que no coincide, y el **modo pánico**, cuando la celda de la matriz está vacía. El conjunto de sincronización es SIGUIENTES(A) ∪ inicios de instrucción ∪ { `;` `{` `}` `)` `]` `aterrizaje` `$` }. Para evitar errores en cascada, no se reporta un error nuevo hasta aceptar al menos un token desde el anterior. El detalle está en `docs/Gramatica.md`, sección 11.2.

Los tokens con error léxico no se envían al analizador sintáctico, así que un error léxico suele provocar también un error sintáctico en la misma instrucción. Por ejemplo, en `cargarInt añoLuz <- 9;` se reporta E05 por `añoLuz` y S01 porque la declaración queda sin identificador.

## 3. Errores que NO son léxicos

Estos casos son lexemas válidos colocados en un orden incorrecto. El analizador léxico los acepta y los detecta el analizador sintáctico (o los detectaría un analizador semántico).

| Ejemplo | Tokens que genera el analizador léxico | Error que se reporta |
|---|---|---|
| `cargarInt <- 5;` | CARGAR_INT, ASIGNACION, NUM_ENTERO, PUNTO_COMA | S01: falta el identificador |
| `radar combustible > 5 {` | RADAR, IDENTIFICADOR, OP_MAYOR, NUM_ENTERO, LLAVE_ABRE | S01: faltan los paréntesis |
| `transmitir("Hola")` | TRANSMITIR, PAR_ABRE, LITERAL_STRING, PAR_CIERRA | S01: falta el punto y coma |
| `Despegue` | IDENTIFICADOR | S01: el programa debe iniciar con `despegue` |
| `x == y` | IDENTIFICADOR, OP_IGUAL, OP_IGUAL, IDENTIFICADOR | S03: falta una expresión después del primer `=` (la igualdad es un solo `=`) |
| `3.14.16` | NUM_DECIMAL, E01 (`.`), NUM_ENTERO | E01 por el `.` suelto y S02 por el `16` que sobra |
| `cargarInt x <- "texto";` | CARGAR_INT, IDENTIFICADOR, ASIGNACION, LITERAL_STRING, PUNTO_COMA | Ninguno: es un error semántico (tipos incompatibles), fuera del alcance |

## 4. Formato de la tabla de errores

El programa `Compilador` imprime una sola tabla con los errores léxicos y sintácticos juntos, ordenados por línea y, dentro de la línea, por columna:

| Columna | Contenido |
|---|---|
| No. | Número consecutivo del error |
| Tipo | Léxico o Sintáctico |
| Código | Código del catálogo (E01–E09 o S01–S05) |
| Línea | Línea donde se detectó el error |
| Col. | Columna donde se detectó el error |
| Encontrado | Lexema erróneo o token encontrado (recortado si es muy largo) |
| Descripción | Mensaje del catálogo |

Ejemplo con `test/demo/3_errores_lexicos.mse`:

```
 TABLA DE ERRORES  (léxicos E01–E09 y sintácticos S01–S05, en orden de aparición)
 No.   Tipo        Código  Línea  Col.  Encontrado           Descripción
 1     Sintáctico  S01     2      14    <-                   Se esperaba un identificador después de 'cargarInt'.
 2     Léxico      E05     2      15    añoLuz               Identificador con acento o eñe
 3     Sintáctico  S03     3      26    ;                    Falta una expresión (valor, variable u operación) después de '<-'.
 4     Léxico      E09     3      27    3.5kg                Número decimal con letras pegadas
```

Al final se muestra el resumen: tokens válidos, identificadores, errores léxicos, producciones aplicadas, errores sintácticos y el resultado del análisis. Si el programa `AnalizadorLexico` se ejecuta solo (Unidad 4), imprime únicamente los errores léxicos, porque no hay fase sintáctica.
