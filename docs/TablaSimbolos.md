# Tabla de símbolos — Lenguaje Misión Espacial

La tabla de símbolos es la estructura donde el analizador registra cada identificador del programa (Unidad 4, sección 4.1, función 3). Cada identificador se guarda una sola vez y recibe un índice; el token se emite como el par `<IDENTIFICADOR, índice>`, y en el reporte aparece como `[TS:n]`.

## 1. Estructura

| Campo | Descripción | Cómo se obtiene |
|---|---|---|
| Índice | Número consecutivo del identificador en la tabla | Al insertarlo por primera vez |
| Identificador | Lexema del identificador | Token IDENTIFICADOR |
| Tipo | Char, Int, Decimal, String o Boolean; "Sin declarar" si nunca aparece después de una palabra de declaración | Palabra `cargarX` inmediatamente anterior |
| Categoría | Variable o Arreglo | Arreglo si la declaración va seguida de `[` |
| Línea de declaración | Línea donde se declaró por primera vez | Posición del token |
| Apariciones | Número total de veces que se usa | Contador |
| Líneas | Líneas donde aparece | Lista sin repetidos |

## 2. Operaciones

| Operación | Descripción |
|---|---|
| Registrar (buscar o insertar) | Si el identificador existe, agrega la aparición y devuelve su índice; si no, lo inserta al final. |
| Declarar | Asigna tipo y línea de declaración. Se conserva la primera declaración. |
| Marcar como arreglo | Cambia la categoría a Arreglo. |

La implementación (`src/TablaSimbolos.java`) usa un `LinkedHashMap`, que ofrece búsqueda en tiempo constante y conserva el orden de inserción.

## 3. Ejemplo: `test/completo.mse`

| Índice | Identificador | Tipo | Categoría | Línea decl. | Apariciones | Líneas |
|---|---|---|---|---|---|---|
| 1 | piloto | String | Variable | 7 | 2 | 7, 17 |
| 2 | clase | Char | Variable | 8 | 2 | 8, 40 |
| 3 | combustible | Int | Variable | 9 | 8 | 9, 16, 22, 27, 28, 29, 52 |
| 4 | velocidad | Decimal | Variable | 10 | 1 | 10 |
| 5 | motor | Boolean | Variable | 11 | 2 | 11, 16 |
| 6 | escudo | Boolean | Variable | 12 | 2 | 12, 22 |
| 7 | lecturas | Int | Arreglo | 13 | 2 | 13, 36 |
| 8 | i | Int | Variable | 35 | 6 | 35, 36 |

## 4. Alcance en esta fase

El tipo se obtiene de la secuencia léxica `cargarX identificador`, sin analizar la gramática. Un identificador marcado como "Sin declarar" es un aviso, no un error léxico: la verificación formal de declaraciones, tipos y ámbitos corresponde al análisis semántico, donde se agregarán los campos de ámbito y valor.
