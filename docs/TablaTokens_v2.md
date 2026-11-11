# Tabla de tokens v2 — Lenguaje Misión Espacial

Los elementos marcados con **(nuevo)** se agregaron en la versión 2. Las equivalencias indican la estructura análoga en lenguajes como Java o C.

## 1. Palabras reservadas

| No. | Token | Lexema | Patrón | Función / Equivalente |
|---|---|---|---|---|
| 1 | DESPEGUE | despegue | La secuencia exacta `despegue` | Inicio del programa |
| 2 | ATERRIZAJE | aterrizaje | La secuencia exacta `aterrizaje` | Fin del programa |
| 3 | CARGAR_CHAR | cargarChar | La secuencia exacta `cargarChar`, con C mayúscula | Declaración de tipo carácter (`char`) |
| 4 | CARGAR_INT | cargarInt | La secuencia exacta `cargarInt`, con I mayúscula | Declaración de tipo entero (`int`) |
| 5 | CARGAR_DECIMAL **(nuevo)** | cargarDecimal | La secuencia exacta `cargarDecimal`, con D mayúscula | Declaración de tipo decimal (`double`) |
| 6 | CARGAR_STRING | cargarString | La secuencia exacta `cargarString`, con S mayúscula | Declaración de tipo cadena (`String`) |
| 7 | CARGAR_BOOLEAN | cargarBoolean | La secuencia exacta `cargarBoolean`, con B mayúscula | Declaración de tipo booleano (`boolean`) |
| 8 | RADAR | radar | La secuencia exacta `radar` | Condicional (`if`) |
| 9 | DESVIO | desvio | La secuencia exacta `desvio` | Alternativa del condicional (`else`) |
| 10 | ORBITAR | orbitar | La secuencia exacta `orbitar` | Ciclo condicional (`while`) |
| 11 | VUELTAS | vueltas | La secuencia exacta `vueltas` | Ciclo con contador (`for`) |
| 12 | FRECUENCIA | frecuencia | La secuencia exacta `frecuencia` | Selección múltiple (`switch`) |
| 13 | CANAL | canal | La secuencia exacta `canal` | Opción de la selección múltiple (`case`) |
| 14 | ESTATICA | estatica | La secuencia exacta `estatica` | Opción por defecto (`default`) |
| 15 | ABORTAR | abortar | La secuencia exacta `abortar` | Interrumpe un ciclo o una selección (`break`) |
| 16 | TRANSMITIR | transmitir | La secuencia exacta `transmitir` | Impresión en pantalla (`print`) |

## 2. Valores y operadores booleanos

| No. | Token | Lexema | Patrón | Función / Equivalente |
|---|---|---|---|---|
| 17 | VALOR_BOOLEANO | encendido, apagado | La secuencia exacta `encendido` o la secuencia exacta `apagado` | `true` / `false` |
| 18 | OP_ACOPLAR | acoplar | La secuencia exacta `acoplar` | Conjunción (`and`, `&&`) |
| 19 | OP_RESPALDO | respaldo | La secuencia exacta `respaldo` | Disyunción (`or`, `\|\|`) |
| 20 | OP_INVERTIR | invertir | La secuencia exacta `invertir` | Negación (`not`, `!`) |

## 3. Operadores aritméticos

| No. | Token | Lexema | Patrón | Función / Equivalente |
|---|---|---|---|---|
| 21 | OP_SUMA | + | El carácter `+` | Suma |
| 22 | OP_RESTA | - | El carácter `-` | Resta y signo negativo |
| 23 | OP_MULT | * | El carácter `*` | Multiplicación |
| 24 | OP_DIV | / | El carácter `/` | División |

## 4. Operadores de comparación y asignación

| No. | Token | Lexema | Patrón | Función / Equivalente |
|---|---|---|---|---|
| 25 | ASIGNACION | <- | El carácter `<` seguido inmediatamente del carácter `-` | Asignación (`=` en Java) |
| 26 | OP_MENOR_IGUAL **(nuevo)** | <= | El carácter `<` seguido inmediatamente del carácter `=` | Menor o igual que |
| 27 | OP_MAYOR_IGUAL **(nuevo)** | >= | El carácter `>` seguido inmediatamente del carácter `=` | Mayor o igual que |
| 28 | OP_DIFERENTE **(nuevo)** | <> | El carácter `<` seguido inmediatamente del carácter `>` | Diferente de (`!=` en Java) |
| 29 | OP_MAYOR | > | El carácter `>` | Mayor que |
| 30 | OP_MENOR | < | El carácter `<` | Menor que |
| 31 | OP_IGUAL | = | El carácter `=` | Igual a (`==` en Java) |

**Desambiguación:** por la regla del lexema más largo, `<-`, `<=` y `<>` se reconocen antes que `<`. En consecuencia, `x<-1` siempre es una asignación; para comparar con un número negativo se escribe `x < -1`, con espacio entre `<` y `-`.

## 5. Delimitadores

| No. | Token | Lexema | Patrón | Función / Equivalente |
|---|---|---|---|---|
| 32 | PUNTO_COMA | ; | El carácter `;` | Fin de instrucción y separador en `vueltas` |
| 33 | DOS_PUNTOS | : | El carácter `:` | Separador de `canal` y `estatica` |
| 34 | COMA **(nuevo)** | , | El carácter `,` | Separador de argumentos y de elementos de arreglo |
| 35 | PAR_ABRE | ( | El carácter `(` | Apertura de condición o agrupación |
| 36 | PAR_CIERRA | ) | El carácter `)` | Cierre de condición o agrupación |
| 37 | LLAVE_ABRE | { | El carácter `{` | Apertura de bloque |
| 38 | LLAVE_CIERRA | } | El carácter `}` | Cierre de bloque |
| 39 | CORCHETE_ABRE | [ | El carácter `[` | Apertura de arreglo o índice |
| 40 | CORCHETE_CIERRA | ] | El carácter `]` | Cierre de arreglo o índice |

## 6. Identificadores y literales

| No. | Token | Lexema | Patrón | Función / Equivalente |
|---|---|---|---|---|
| 41 | IDENTIFICADOR | combustible, piloto, motor, i | `letra (letra \| digito \| _)*`, que no coincida con una palabra reservada; `letra = [a-zA-Z]`, `digito = [0-9]` | Nombre de variable |
| 42 | NUM_ENTERO | 100, 3, 0 | `digito+` | Literal entero |
| 43 | NUM_DECIMAL **(nuevo)** | 27.5, 3.14, 0.5 | `digito+ "." digito+` (requiere parte entera: `.5` no es válido, se escribe `0.5`) | Literal decimal |
| 44 | LITERAL_CHAR | 'A', 'B' | Comilla simple, exactamente un carácter distinto de comilla simple y salto de línea, comilla simple | Literal de carácter |
| 45 | LITERAL_STRING | "Ana", "Listo para orbitar" | Comilla doble, cero o más caracteres distintos de comilla doble y salto de línea, comilla doble | Literal de cadena |

## 7. Elementos ignorados (no generan token) **(nuevo)**

| Elemento | Patrón | Ejemplo |
|---|---|---|
| Espacio, tabulador, salto de línea, retorno de carro, salto de página | `" "`, `\t`, `\n`, `\r`, `\f` | — |
| Comentario de línea | `"//"` seguido de cualquier carácter hasta el fin de línea | `// Declaraciones` |
| Comentario de bloque | `"/*"` seguido de cualquier secuencia que no contenga `*/`, seguido de `"*/"`. No se admiten comentarios anidados: el comentario termina en el primer `*/`. | `/* Módulo de navegación */` |

## 8. Reglas generales

| Regla | Descripción |
|---|---|
| Sensibilidad a mayúsculas | El lenguaje distingue mayúsculas y minúsculas: `Despegue` o `RADAR` son identificadores, no palabras reservadas. |
| Prioridad | Ante lexemas de igual longitud, las palabras reservadas tienen prioridad sobre `IDENTIFICADOR`. |
| Lexema más largo | El analizador siempre consume la secuencia válida más larga posible. |
| Acentos y eñe | Solo se permiten dentro de literales de cadena y de carácter, y en comentarios. |
| Secuencias de escape | No se admiten (`'\n'`, `"\""`). |
| Extensión de archivo | Los programas fuente usan la extensión `.mse`. |
