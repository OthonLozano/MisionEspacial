# Gramática del lenguaje Misión Espacial (Unidad 5, Fase 1)

Documento de trabajo del análisis sintáctico. Contiene la gramática original, la eliminación de ambigüedad, la transformación a LL(1), los conjuntos PRIMEROS y SIGUIENTES y dos derivaciones de ejemplo. Es la base del parser (Fase 2) y de los capítulos nuevos del Manual Técnico (Fase 3).

## 0. Decisiones

| Tema | Decisión |
|---|---|
| Tipo de analizador | **LL(1) predictivo con pila y matriz**, programado en Java. JavaCC se conserva solo como analizador léxico: el parser pide los tokens a `MisionEspacialTokenManager`. Se eligió así porque el parser que genera JavaCC es de descenso recursivo y no usa una matriz predictiva, que es uno de los componentes que se califican. |
| Recorrido | Descendente (de la raíz a las hojas), lectura de **izquierda** a derecha, derivación por la **izquierda**, **1** token de anticipación: LL(1). |
| Gramática de Chomsky | Se cubren los dos sentidos: la gramática se **clasifica** en la jerarquía de Chomsky (tipo 2, sección 7) y se **convierte a Forma Normal de Chomsky** con la clase `FormaNormalChomsky`. |
| Errores E02 a E09 | Se quedan como están en el analizador léxico (pendiente la respuesta de la Dra.). |
| Manual de Usuario | No cambia. Por eso la gramática debe aceptar todos sus ejemplos (sección 10). |

## 1. Notación y terminales

- Los **no terminales** empiezan con mayúscula: `Programa`, `Expresion`.
- Los **terminales** son las palabras y símbolos del lenguaje (`despegue`, `<-`, `;`) y seis clases de token escritas en minúscula.
- `ε` es la cadena vacía y `$` el fin de archivo.

| Terminal | Token de JavaCC | Ejemplo |
|---|---|---|
| `id` | IDENTIFICADOR | `combustible` |
| `entero` | NUM_ENTERO | `100` |
| `decimal` | NUM_DECIMAL | `27.5` |
| `caracter` | LITERAL_CHAR | `'A'` |
| `cadena` | LITERAL_STRING | `"Ana"` |
| `booleano` | VALOR_BOOLEANO | `encendido`, `apagado` |
| palabras y símbolos | el token del mismo nombre | `radar` → RADAR, `<-` → ASIGNACION |

La gramática usa los 45 tokens válidos del analizador léxico, ni uno más ni uno menos (verificado en la sección 9).

## 2. Inventario de construcciones (T4)

Tomado del Manual de Usuario y de `test/completo.mse`.

| Construcción | Forma | Ejemplo |
|---|---|---|
| Programa | `despegue` instrucciones `aterrizaje` | `despegue ... aterrizaje` |
| Declaración simple | tipo id [`<-` expresión] `;` | `cargarInt reserva;`  `cargarInt a <- 10;` |
| Declaración de arreglo | tipo id `[` entero `]` [`<-` `[` lista `]`] `;` | `cargarInt lecturas[3] <- [10, 20, 30];` |
| Asignación | id [`[` expresión `]`] `<-` expresión `;` | `combustible <- combustible - 25;` |
| Salida | `transmitir` `(` lista de expresiones `)` `;` | `transmitir("Piloto: ", piloto);` |
| Condicional | `radar` `(` expr `)` bloque [`desvio` bloque] | `radar (x >= 50) { ... } desvio { ... }` |
| Ciclo mientras | `orbitar` `(` expr `)` bloque | `orbitar (combustible > 0) { ... }` |
| Ciclo con contador | `vueltas` `(` inicio `;` expr `;` id `<-` expr `)` bloque | `vueltas (cargarInt i <- 1; i <= 3; i <- i + 1) { ... }` |
| Selección múltiple | `frecuencia` `(` expr `)` `{` uno o más `canal` [`estatica`] `}` | `canal 'A': ... abortar;` |
| Salida de ciclo | `abortar` `;` | `abortar;` |
| Bloque | `{` instrucciones `}` | |
| Expresiones | aritméticas, de comparación y booleanas, con paréntesis, `-` unario e `invertir` | `(a + b) / 2.0`, `listo acoplar invertir alerta` |

## 3. GLC original (T5)

Es la gramática que sale al escribir el lenguaje de forma natural. Describe bien el lenguaje, pero **no sirve para un analizador LL(1)** por tres razones: es ambigua, tiene recursión por la izquierda y tiene alternativas con el mismo prefijo.

```
Programa      → despegue Instrucciones aterrizaje
Instrucciones → Instrucciones Instruccion | ε
Instruccion   → Tipo id ;
              | Tipo id <- E ;
              | Tipo id [ entero ] ;
              | Tipo id [ entero ] <- [ Lista ] ;
              | id <- E ;
              | id [ E ] <- E ;
              | transmitir ( Lista ) ;
              | radar ( E ) Bloque
              | radar ( E ) Bloque desvio Bloque
              | orbitar ( E ) Bloque
              | vueltas ( Inicio ; E ; id <- E ) Bloque
              | frecuencia ( E ) { Casos Defecto }
              | abortar ;
Tipo          → cargarInt | cargarDecimal | cargarChar | cargarString | cargarBoolean
Lista         → Lista , E | E
Inicio        → Tipo id <- E | id <- E
Casos         → Casos Caso | Caso
Caso          → canal Valor : Instrucciones
Defecto       → estatica : Instrucciones | ε
Valor         → entero | caracter | cadena
Bloque        → { Instrucciones }
E             → E respaldo E | E acoplar E | E OpRel E
              | E + E | E - E | E * E | E / E
              | invertir E | - E | ( E )
              | id | id [ E ] | entero | decimal | caracter | cadena | booleano
OpRel         → = | <> | < | > | <= | >=
```

| Problema | Dónde | Por qué impide LL(1) |
|---|---|---|
| Ambigüedad | `E` | Una misma expresión tiene dos árboles distintos (sección 4). |
| Recursión por la izquierda | `Instrucciones`, `Lista`, `Casos`, `E` | El parser expandiría `E → E ...` sin consumir ningún token, en un ciclo infinito. |
| Prefijos comunes | `Instruccion` (cuatro alternativas con `Tipo id`, dos con `id`, dos con `radar`), `E` (`id` e `id [ E ]`) | Con un solo token de anticipación no se puede saber qué alternativa elegir. |

## 4. Eliminación de ambigüedad (T6)

### 4.1 Por qué la GLC original es ambigua

Una gramática es ambigua si una cadena tiene **dos derivaciones por la izquierda distintas** (o dos árboles). La expresión `a + b * c` (tokens `id + id * id`) tiene dos:

```
Derivación 1 (suma primero: (a + b) * c)      Derivación 2 (producto primero: a + (b * c))
E ⇒ E * E                                     E ⇒ E + E
  ⇒ E + E * E                                   ⇒ id + E
  ⇒ id + E * E                                  ⇒ id + E * E
  ⇒ id + id * E                                 ⇒ id + id * E
  ⇒ id + id * id                                ⇒ id + id * id
```

Lo mismo pasa con la asociatividad: `a - b - c` puede leerse como `(a - b) - c` o como `a - (b - c)`, y dan resultados distintos.

### 4.2 Precedencia y asociatividad elegidas

Se crea un no terminal por cada nivel de precedencia. Cada nivel solo puede contener expresiones del nivel siguiente, así que el operador de menor precedencia queda más cerca de la raíz del árbol y se evalúa al final.

| Nivel | Operadores | Asociatividad | No terminal |
|---|---|---|---|
| 1 (menor) | `respaldo` | izquierda | `E` |
| 2 | `acoplar` | izquierda | `C` |
| 3 | `=` `<>` `<` `>` `<=` `>=` | no asociativa (una comparación como máximo) | `R` |
| 4 | `+` `-` | izquierda | `A` |
| 5 | `*` `/` | izquierda | `T` |
| 6 | `invertir`, `-` unario | derecha (prefijos) | `F` |
| 7 (mayor) | literales, `id`, `id [ E ]`, `( E )` | | `P` |

```
E → E respaldo C | C
C → C acoplar R  | R
R → A OpRel A    | A
A → A + T | A - T | T
T → T * F | T / F | F
F → invertir F | - F | P
P → entero | decimal | caracter | cadena | booleano | id | id [ E ] | ( E )
```

> **★ PUNTO EN QUE LA GRAMÁTICA DEJA DE SER AMBIGUA.** Con esta estratificación cada expresión tiene un solo árbol. En `a + b * c`, `*` solo puede aparecer dentro de `T`, que está por debajo de `A`, así que el único árbol es `a + (b * c)`. En `a - b - c`, la recursión por la izquierda de `A → A - T` obliga a agrupar `(a - b) - c`. Los pasos de la sección 5 ya no cambian el lenguaje ni agregan ambigüedad: solo cambian la forma de la gramática para que un parser LL(1) pueda usarla.

Consecuencias que hay que conocer para la defensa:

- **Comparaciones:** `a < b < c` es un error sintáctico, porque `R` admite una sola comparación. Para encadenar comparaciones se usa `acoplar`: `a < b acoplar b < c`.
- **`invertir`** tiene la precedencia más alta, como `!` en Java: `invertir escudo respaldo x` significa `(invertir escudo) respaldo x`. Para negar una comparación se usan paréntesis: `invertir (a > b)`.
- **No hay "else colgante".** En otros lenguajes, `if (a) if (b) x; else y;` es ambiguo porque no se sabe a qué `if` pertenece el `else`. En Misión Espacial el bloque con llaves es obligatorio, así que cada `desvio` va justo después de la `}` de un `radar` concreto y solo puede pertenecer a ese.

## 5. Transformación a LL(1) (T7)

### 5.1 Eliminación de recursión por la izquierda

Regla general: `A → A α | β` se reemplaza por `A → β A'` y `A' → α A' | ε`. El lenguaje no cambia; la repetición pasa de la izquierda a la derecha.

| Antes | Después |
|---|---|
| `E → E respaldo C \| C` | `Expresion → Conjuncion ExpresionP`<br>`ExpresionP → respaldo Conjuncion ExpresionP \| ε` |
| `C → C acoplar R \| R` | `Conjuncion → Relacion ConjuncionP`<br>`ConjuncionP → acoplar Relacion ConjuncionP \| ε` |
| `A → A + T \| A - T \| T` | `Aritmetica → Termino AritmeticaP`<br>`AritmeticaP → + Termino AritmeticaP \| - Termino AritmeticaP \| ε` |
| `T → T * F \| T / F \| F` | `Termino → Factor TerminoP`<br>`TerminoP → * Factor TerminoP \| / Factor TerminoP \| ε` |
| `Instrucciones → Instrucciones Instruccion \| ε` | `Instrucciones → Instruccion Instrucciones \| ε` |
| `Lista → Lista , E \| E` | `ListaExpr → Expresion MasExpr`<br>`MasExpr → , Expresion MasExpr \| ε` |
| `Casos → Casos Caso \| Caso` | `Caso MasCasos` dentro de `Seleccion`<br>`MasCasos → Caso MasCasos \| ε` |

La asociatividad por la izquierda no se pierde: el analizador recorre `ExpresionP`, `AritmeticaP` y `TerminoP` de izquierda a derecha y el árbol sintáctico se arma en ese orden.

### 5.2 Factorización por la izquierda

Regla general: `A → α β1 | α β2` se reemplaza por `A → α A'` y `A' → β1 | β2`. Así la decisión se pospone hasta el token que realmente distingue las alternativas.

| Prefijo común | Antes | Después |
|---|---|---|
| `Tipo id` | cuatro alternativas de declaración | `Declaracion → Tipo id DeclResto`<br>`DeclResto → [ entero ] InicArreglo ; \| InicSimple ;`<br>`InicArreglo → <- [ ListaExpr ] \| ε`<br>`InicSimple → <- Expresion \| ε` |
| `id` | `id <- E ;` y `id [ E ] <- E ;` | `Asignacion → id Indice <- Expresion ;`<br>`Indice → [ Expresion ] \| ε` |
| `radar ( E ) Bloque` | con y sin `desvio` | `Condicional → radar ( Expresion ) Bloque Desvio`<br>`Desvio → desvio Bloque \| ε` |
| `A` | `R → A OpRel A \| A` | `Relacion → Aritmetica RelacionP`<br>`RelacionP → OpRel Aritmetica \| ε` |
| `id` | `P → id \| id [ E ]` | `Primario → id Indice` (reutiliza `Indice`) |

Además, cada alternativa de `Instruccion` recibió su propio no terminal (`Salida`, `CicloOrbitar`, etc.) para que el árbol sintáctico sea más fácil de leer.

## 6. Gramática LL(1) final

38 no terminales, 45 terminales y 81 producciones. La matriz predictiva tiene 38 filas y 46 columnas (los 45 terminales más `$`); el número de cada producción es el que aparece en sus celdas.

```
  1  Programa      → despegue Instrucciones aterrizaje
  2  Instrucciones → Instruccion Instrucciones
  3                | ε
  4  Instruccion   → Declaracion
  5                | Asignacion
  6                | Salida
  7                | Condicional
  8                | CicloOrbitar
  9                | CicloVueltas
 10                | Seleccion
 11                | Abortar
 12  Declaracion   → Tipo id DeclResto
 13  DeclResto     → [ entero ] InicArreglo ;
 14                | InicSimple ;
 15  InicArreglo   → <- [ ListaExpr ]
 16                | ε
 17  InicSimple    → <- Expresion
 18                | ε
 19  Tipo          → cargarInt
 20                | cargarDecimal
 21                | cargarChar
 22                | cargarString
 23                | cargarBoolean
 24  ListaExpr     → Expresion MasExpr
 25  MasExpr       → , Expresion MasExpr
 26                | ε
 27  Asignacion    → id Indice <- Expresion ;
 28  Indice        → [ Expresion ]
 29                | ε
 30  Salida        → transmitir ( ListaExpr ) ;
 31  Condicional   → radar ( Expresion ) Bloque Desvio
 32  Desvio        → desvio Bloque
 33                | ε
 34  CicloOrbitar  → orbitar ( Expresion ) Bloque
 35  CicloVueltas  → vueltas ( InicioVueltas ; Expresion ; id <- Expresion ) Bloque
 36  InicioVueltas → Tipo id <- Expresion
 37                | id <- Expresion
 38  Seleccion     → frecuencia ( Expresion ) { Caso MasCasos Defecto }
 39  Caso          → canal ValorCanal : Instrucciones
 40  MasCasos      → Caso MasCasos
 41                | ε
 42  Defecto       → estatica : Instrucciones
 43                | ε
 44  ValorCanal    → entero
 45                | caracter
 46                | cadena
 47  Abortar       → abortar ;
 48  Bloque        → { Instrucciones }
 49  Expresion     → Conjuncion ExpresionP
 50  ExpresionP    → respaldo Conjuncion ExpresionP
 51                | ε
 52  Conjuncion    → Relacion ConjuncionP
 53  ConjuncionP   → acoplar Relacion ConjuncionP
 54                | ε
 55  Relacion      → Aritmetica RelacionP
 56  RelacionP     → OpRel Aritmetica
 57                | ε
 58  OpRel         → =
 59                | <>
 60                | <
 61                | >
 62                | <=
 63                | >=
 64  Aritmetica    → Termino AritmeticaP
 65  AritmeticaP   → + Termino AritmeticaP
 66                | - Termino AritmeticaP
 67                | ε
 68  Termino       → Factor TerminoP
 69  TerminoP      → * Factor TerminoP
 70                | / Factor TerminoP
 71                | ε
 72  Factor        → invertir Factor
 73                | - Factor
 74                | Primario
 75  Primario      → entero
 76                | decimal
 77                | caracter
 78                | cadena
 79                | booleano
 80                | id Indice
 81                | ( Expresion )
```

Lo que la gramática **no** revisa, porque es análisis semántico (fuera de esta unidad): que una variable esté declarada antes de usarse, que los tipos coincidan, que `abortar` esté dentro de un ciclo o de una `frecuencia`, y que el tamaño de un arreglo coincida con su lista de valores.

## 7. Clasificación en la jerarquía de Chomsky

| Tipo | Forma de las producciones | ¿Aplica? |
|---|---|---|
| 0 (recursivamente enumerable) | sin restricción | Sí, como todas, pero es demasiado general. |
| 1 (sensible al contexto) | `αAβ → αγβ` | No se necesita contexto. |
| **2 (libre de contexto)** | **`A → γ`: un solo no terminal a la izquierda** | **Sí. Las 81 producciones tienen esta forma.** |
| 3 (regular) | `A → a B` o `A → a` | No. |

**Por qué no es regular (tipo 3):** el lenguaje necesita estructuras balanceadas anidadas sin límite: `{ }` dentro de `{ }`, `( )` dentro de `( )`. Reconocerlas exige contar cuántas se abrieron, y un autómata finito no tiene memoria para contar sin límite (lema de bombeo para lenguajes regulares). Por eso el análisis léxico usa expresiones regulares (tipo 3) y el sintáctico necesita una GLC (tipo 2) y un autómata de pila. En el parser LL(1), esa pila es literalmente la pila del algoritmo.

**Forma Normal de Chomsky (FNC):** toda producción queda como `A → B C` (dos no terminales) o `A → a` (un terminal). La genera la clase `FormaNormalChomsky` (`run.sh --fnc`) a partir de la gramática LL(1), que tampoco es ambigua, con los pasos del algoritmo en el orden visto en clase:
1. **START:** símbolo inicial nuevo `S0 → Programa`.
2. **Eliminar producciones ε:** si `B → A c` y `A → ε`, se agrega `B → c`.
3. **Eliminar producciones unitarias:** si `A → B` y `B → α`, se agrega `A → α`.
4. **TERM:** en las reglas de dos o más símbolos, cada terminal `a` se sustituye por `T_a`, con `T_a → a`.
5. **BIN:** `A → B C D` se parte en `A → B A_1` y `A_1 → C D`. Si dos reglas terminan igual, comparten el no terminal nuevo.

Al final se eliminan los no terminales que ya no se alcanzan desde `S0`. Resultado: **124 no terminales y 263 producciones**, y el programa verifica que todas cumplen la forma `A → B C` o `A → a`.

La FNC no se usa para analizar con LL(1). Es una forma teórica equivalente que sirve, por ejemplo, para el algoritmo CYK. Conviene decirlo así si la Dra. pregunta para qué sirve.

## 8. PRIMEROS y SIGUIENTES (T8)

### 8.1 Reglas

**PRIMEROS(α):** terminales con los que puede empezar algo derivado de α.
1. Si `a` es terminal, PRIMEROS(a) = {a}.
2. Para `A → X1 X2 … Xn`: se agrega PRIMEROS(X1) sin ε. Si X1 puede derivar ε, también se agrega PRIMEROS(X2), y así sucesivamente. Si todos pueden derivar ε, se agrega ε.

**SIGUIENTES(A):** terminales que pueden aparecer justo después de A.
1. `$` ∈ SIGUIENTES(Programa).
2. Para `B → α A β`: se agrega PRIMEROS(β) sin ε.
3. Para `B → α A`, o `B → α A β` con β ⇒* ε: se agrega SIGUIENTES(B).

### 8.2 Ejemplos resueltos a mano

**PRIMEROS de la cadena de expresiones** (de abajo hacia arriba):
- PRIMEROS(Primario) = { entero, decimal, caracter, cadena, booleano, id, ( }. Regla 2: cada alternativa empieza con un terminal.
- PRIMEROS(Factor) = { invertir, - } ∪ PRIMEROS(Primario) (producciones 72 a 74).
- PRIMEROS(Termino) = PRIMEROS(Factor), porque Factor no deriva ε (producción 68). Por la misma razón, PRIMEROS(Aritmetica) = PRIMEROS(Relacion) = PRIMEROS(Conjuncion) = PRIMEROS(Expresion) = PRIMEROS(Factor).
- PRIMEROS(TerminoP) = { *, /, ε } (producciones 69 a 71).

**SIGUIENTES(Instrucciones)**, revisando dónde aparece Instrucciones a la derecha:
- Prod. 1 `Programa → despegue Instrucciones aterrizaje` → aterrizaje.
- Prod. 48 `Bloque → { Instrucciones }` → }.
- Prod. 39 `Caso → canal ValorCanal : Instrucciones`. Está al final, así que se agrega SIGUIENTES(Caso). Por la prod. 38, `Caso MasCasos Defecto }`, eso es PRIMEROS(MasCasos) ∪ PRIMEROS(Defecto) ∪ { } } = { canal, estatica, } }.
- Prod. 42 `Defecto → estatica : Instrucciones` → SIGUIENTES(Defecto) = { } }.
- Prod. 2 `Instrucciones → Instruccion Instrucciones` no agrega nada nuevo.
- **Resultado:** SIGUIENTES(Instrucciones) = { aterrizaje, }, canal, estatica }.

**SIGUIENTES(Desvio)**, donde se ve que el `desvio` no causa conflicto:
- Prod. 31: Desvio está al final de Condicional, así que SIGUIENTES(Desvio) = SIGUIENTES(Condicional) = SIGUIENTES(Instruccion).
- Prod. 2: SIGUIENTES(Instruccion) = (PRIMEROS(Instrucciones) sin ε) ∪ SIGUIENTES(Instrucciones).
- **Resultado:** { abortar, cargarBoolean, cargarChar, cargarDecimal, cargarInt, cargarString, frecuencia, id, orbitar, radar, transmitir, vueltas, aterrizaje, }, canal, estatica }.
- `desvio` **no** está en ese conjunto. Por eso, en la matriz, la celda M[Desvio, desvio] solo tiene la producción 32, y la producción 33 (ε) va en las columnas de SIGUIENTES(Desvio).

**Cómo se llena la matriz** con estos conjuntos. Para cada producción `A → α`:
- en M[A, a] se pone el número de la producción, para cada `a` de PRIMEROS(α);
- si α ⇒* ε, también en M[A, b] para cada `b` de SIGUIENTES(A).

Si alguna celda recibe dos producciones, la gramática no es LL(1). Con esta gramática ninguna celda se repite.

### 8.3 Tabla completa (calculada y verificada por programa)

| No terminal | PRIMEROS | SIGUIENTES |
|---|---|---|
| Programa | despegue | $ |
| Instrucciones | abortar, cargarBoolean, cargarChar, cargarDecimal, cargarInt, cargarString, frecuencia, id, orbitar, radar, transmitir, vueltas, ε | aterrizaje, canal, estatica, } |
| Instruccion | abortar, cargarBoolean, cargarChar, cargarDecimal, cargarInt, cargarString, frecuencia, id, orbitar, radar, transmitir, vueltas | abortar, aterrizaje, canal, cargarBoolean, cargarChar, cargarDecimal, cargarInt, cargarString, estatica, frecuencia, id, orbitar, radar, transmitir, vueltas, } |
| Declaracion | cargarBoolean, cargarChar, cargarDecimal, cargarInt, cargarString | = SIGUIENTES(Instruccion) |
| DeclResto | ;, <-, [ | = SIGUIENTES(Instruccion) |
| InicArreglo | <-, ε | ; |
| InicSimple | <-, ε | ; |
| Tipo | cargarBoolean, cargarChar, cargarDecimal, cargarInt, cargarString | id |
| ListaExpr | (, -, booleano, cadena, caracter, decimal, entero, id, invertir | ), ] |
| MasExpr | `,`, ε | ), ] |
| Asignacion | id | = SIGUIENTES(Instruccion) |
| Indice | [, ε | ), *, +, `,`, -, /, ;, <, <-, <=, <>, =, >, >=, ], acoplar, respaldo |
| Salida | transmitir | = SIGUIENTES(Instruccion) |
| Condicional | radar | = SIGUIENTES(Instruccion) |
| Desvio | desvio, ε | = SIGUIENTES(Instruccion) |
| CicloOrbitar | orbitar | = SIGUIENTES(Instruccion) |
| CicloVueltas | vueltas | = SIGUIENTES(Instruccion) |
| InicioVueltas | cargarBoolean, cargarChar, cargarDecimal, cargarInt, cargarString, id | ; |
| Seleccion | frecuencia | = SIGUIENTES(Instruccion) |
| Caso | canal | canal, estatica, } |
| MasCasos | canal, ε | estatica, } |
| Defecto | estatica, ε | } |
| ValorCanal | cadena, caracter, entero | : |
| Abortar | abortar | = SIGUIENTES(Instruccion) |
| Bloque | { | SIGUIENTES(Instruccion) ∪ { desvio } |
| Expresion | (, -, booleano, cadena, caracter, decimal, entero, id, invertir | ), `,`, ;, ] |
| ExpresionP | respaldo, ε | ), `,`, ;, ] |
| Conjuncion | = PRIMEROS(Expresion) | ), `,`, ;, ], respaldo |
| ConjuncionP | acoplar, ε | ), `,`, ;, ], respaldo |
| Relacion | = PRIMEROS(Expresion) | ), `,`, ;, ], acoplar, respaldo |
| RelacionP | <, <=, <>, =, >, >=, ε | ), `,`, ;, ], acoplar, respaldo |
| OpRel | <, <=, <>, =, >, >= | = PRIMEROS(Expresion) |
| Aritmetica | = PRIMEROS(Expresion) | ), `,`, ;, <, <=, <>, =, >, >=, ], acoplar, respaldo |
| AritmeticaP | +, -, ε | ), `,`, ;, <, <=, <>, =, >, >=, ], acoplar, respaldo |
| Termino | = PRIMEROS(Expresion) | ), +, `,`, -, ;, <, <=, <>, =, >, >=, ], acoplar, respaldo |
| TerminoP | *, /, ε | ), +, `,`, -, ;, <, <=, <>, =, >, >=, ], acoplar, respaldo |
| Factor | = PRIMEROS(Expresion) | ), *, +, `,`, -, /, ;, <, <=, <>, =, >, >=, ], acoplar, respaldo |
| Primario | (, booleano, cadena, caracter, decimal, entero, id | ), *, +, `,`, -, /, ;, <, <=, <>, =, >, >=, ], acoplar, respaldo |

## 9. Derivaciones por la izquierda (T9)

En cada paso se reemplaza el no terminal **más a la izquierda**; el número entre paréntesis es la producción aplicada. Es exactamente el orden en que el parser LL(1) usa la matriz.

### 9.1 Programa completo: `01_primer_programa` del Manual de Usuario

Código: `despegue transmitir("Hola, tripulación"); aterrizaje` → tokens `despegue transmitir ( cadena ) ; aterrizaje`

```
     Programa
⇒(1)  despegue Instrucciones aterrizaje
⇒(2)  despegue Instruccion Instrucciones aterrizaje
⇒(6)  despegue Salida Instrucciones aterrizaje
⇒(30) despegue transmitir ( ListaExpr ) ; Instrucciones aterrizaje
⇒(24) despegue transmitir ( Expresion MasExpr ) ; Instrucciones aterrizaje
⇒(49) despegue transmitir ( Conjuncion ExpresionP MasExpr ) ; Instrucciones aterrizaje
⇒(52) despegue transmitir ( Relacion ConjuncionP ExpresionP MasExpr ) ; Instrucciones aterrizaje
⇒(55) despegue transmitir ( Aritmetica RelacionP ConjuncionP ExpresionP MasExpr ) ; Instrucciones aterrizaje
⇒(64) despegue transmitir ( Termino AritmeticaP RelacionP ConjuncionP ExpresionP MasExpr ) ; Instrucciones aterrizaje
⇒(68) despegue transmitir ( Factor TerminoP AritmeticaP RelacionP ConjuncionP ExpresionP MasExpr ) ; Instrucciones aterrizaje
⇒(74) despegue transmitir ( Primario TerminoP AritmeticaP RelacionP ConjuncionP ExpresionP MasExpr ) ; Instrucciones aterrizaje
⇒(78) despegue transmitir ( cadena TerminoP AritmeticaP RelacionP ConjuncionP ExpresionP MasExpr ) ; Instrucciones aterrizaje
⇒(71) despegue transmitir ( cadena AritmeticaP RelacionP ConjuncionP ExpresionP MasExpr ) ; Instrucciones aterrizaje
⇒(67) despegue transmitir ( cadena RelacionP ConjuncionP ExpresionP MasExpr ) ; Instrucciones aterrizaje
⇒(57) despegue transmitir ( cadena ConjuncionP ExpresionP MasExpr ) ; Instrucciones aterrizaje
⇒(54) despegue transmitir ( cadena ExpresionP MasExpr ) ; Instrucciones aterrizaje
⇒(51) despegue transmitir ( cadena MasExpr ) ; Instrucciones aterrizaje
⇒(26) despegue transmitir ( cadena ) ; Instrucciones aterrizaje
⇒(3)  despegue transmitir ( cadena ) ; aterrizaje
```

La cadena de `Conjuncion → Relacion → Aritmetica → Termino → Factor → Primario` es el precio de tener la precedencia en la gramática: incluso un literal solo pasa por todos los niveles, y los niveles que no se usan se cierran con ε.

### 9.2 Una instrucción: `cargarInt suma <- a + b;` (de `04_operadores`)

Tokens: `cargarInt id <- id + id ;`

```
     Instruccion
⇒(4)  Declaracion
⇒(12) Tipo id DeclResto
⇒(19) cargarInt id DeclResto
⇒(14) cargarInt id InicSimple ;
⇒(17) cargarInt id <- Expresion ;
⇒(49) cargarInt id <- Conjuncion ExpresionP ;
⇒(52) cargarInt id <- Relacion ConjuncionP ExpresionP ;
⇒(55) cargarInt id <- Aritmetica RelacionP ConjuncionP ExpresionP ;
⇒(64) cargarInt id <- Termino AritmeticaP RelacionP ConjuncionP ExpresionP ;
⇒(68) cargarInt id <- Factor TerminoP AritmeticaP RelacionP ConjuncionP ExpresionP ;
⇒(74) cargarInt id <- Primario TerminoP AritmeticaP RelacionP ConjuncionP ExpresionP ;
⇒(80) cargarInt id <- id Indice TerminoP AritmeticaP RelacionP ConjuncionP ExpresionP ;
⇒(29) cargarInt id <- id TerminoP AritmeticaP RelacionP ConjuncionP ExpresionP ;
⇒(71) cargarInt id <- id AritmeticaP RelacionP ConjuncionP ExpresionP ;
⇒(65) cargarInt id <- id + Termino AritmeticaP RelacionP ConjuncionP ExpresionP ;
⇒(68) cargarInt id <- id + Factor TerminoP AritmeticaP RelacionP ConjuncionP ExpresionP ;
⇒(74) cargarInt id <- id + Primario TerminoP AritmeticaP RelacionP ConjuncionP ExpresionP ;
⇒(80) cargarInt id <- id + id Indice TerminoP AritmeticaP RelacionP ConjuncionP ExpresionP ;
⇒(29) cargarInt id <- id + id TerminoP AritmeticaP RelacionP ConjuncionP ExpresionP ;
⇒(71) cargarInt id <- id + id AritmeticaP RelacionP ConjuncionP ExpresionP ;
⇒(67) cargarInt id <- id + id RelacionP ConjuncionP ExpresionP ;
⇒(57) cargarInt id <- id + id ConjuncionP ExpresionP ;
⇒(54) cargarInt id <- id + id ExpresionP ;
⇒(51) cargarInt id <- id + id ;
```

En el paso 4 se ve la factorización: después de `cargarInt id` el parser todavía no sabe si es una variable o un arreglo, y lo decide con el token siguiente. Como es `<-` y no `[`, la matriz da M[DeclResto, <-] = 14.

## 10. Validación

Resultados del programa (`./run.sh <archivo>`); el código de salida 0 significa que el archivo es correcto.

| Prueba | Resultado |
|---|---|
| Conflictos en la matriz predictiva (`--gramatica`, `--matriz`) | **0**: la gramática es LL(1). La matriz tiene 236 celdas con producción de 1748. |
| Tokens del léxico sin usar en la gramática | Ninguno. |
| 11 programas del Manual de Usuario (`01` a `11`) | **Aceptados** todos. |
| `test/basico.mse`, `test/completo.mse`, `test/mision_marte.mse` | **Aceptados** (100, 642 y 550 producciones aplicadas). |
| `test/errores_sintacticos.mse` | 7 errores, uno por línea: S01 (falta `;`, falta `(`), S02 (`*` sobrante, comparaciones encadenadas), S03 (`transmitir()` y `<- ;`) y S05. |
| `test/fin_inesperado.mse` | S04: se esperaba `}`. |
| `test/errores.mse` | 12 errores léxicos y 10 sintácticos: cada token eliminado por el léxico deja incompleta su instrucción. |
| Forma Normal de Chomsky (`--fnc`) | 124 no terminales y 263 producciones; todas cumplen `A → B C` o `A → a`. |

## 11. Implementación (Fase 2)

| Clase | Qué hace |
|---|---|
| `Gramatica` | Las 81 producciones como datos (mismo texto que la sección 6). Calcula anulables, PRIMEROS y SIGUIENTES por punto fijo y relaciona cada terminal con su token de JavaCC. |
| `MatrizPredictiva` | Construye M[A, a] con las reglas de la sección 8.2 y detecta conflictos. Si hubiera uno, el programa se detiene y avisa que la gramática no es LL(1). |
| `AnalizadorSintactico` | Algoritmo LL(1) con pila (`$ Programa` al inicio). Construye el árbol de derivación y guarda la secuencia de producciones aplicadas (la derivación por la izquierda). |
| `NodoArbol` | Nodo del árbol. Se imprime como texto o se exporta a Graphviz (`--dot`). |
| `ErrorSintactico` | Catálogo de errores S01 a S05. |
| `FormaNormalChomsky` | Conversión a FNC y verificación de su forma (sección 7). |
| `Compilador` | Programa principal: fase léxica, fase sintáctica y reporte. Lo ejecutan `run.sh` y `run.bat`. |

### 11.1 Errores sintácticos

| Código | Error | Cuándo ocurre | Ejemplo |
|---|---|---|---|
| S01 | Falta un símbolo esperado | En la cima hay un terminal y llega otro token. | `cargarInt x <- 5` sin `;` |
| S02 | Símbolo inesperado | El token no puede ir en esa posición y se descarta. | `x <- 3 + * 2;` |
| S03 | Construcción incompleta | Falta una parte obligatoria: una expresión, un valor, un tipo... | `transmitir();` |
| S04 | Fin de archivo inesperado | El archivo termina antes de completar el programa. | falta `aterrizaje` o `}` |
| S05 | Código después de `aterrizaje` | Hay tokens después del fin del programa. | `aterrizaje transmitir("x");` |

### 11.2 Recuperación en modo pánico

El analizador nunca se detiene en el primer error. Según lo que haya en la cima de la pila:

1. **Cima terminal distinta del token.** Si el token **siguiente** es el que se esperaba, el actual sobra y se descarta (S02). Si no, se supone que el terminal faltaba (S01) y se saca de la pila sin avanzar.
2. **Cima no terminal con celda vacía.** Si el token es de **sincronización** (SIGUIENTES del no terminal, el inicio de una instrucción o `; { } ) ] aterrizaje $`), se saca el no terminal de la pila. Si era obligatorio se reporta S03; si podía derivar ε, el error se reporta después, con más precisión, en el siguiente terminal.
3. **Si el token no sincroniza**, se reporta S02 una sola vez y se **descartan tokens** hasta encontrar uno con el que se pueda continuar. En la lista de instrucciones se descarta hasta el inicio de la siguiente instrucción.
4. **Para no generar errores en cascada**, no se reporta un error nuevo mientras no se haya aceptado al menos un token desde el anterior (el fin de archivo siempre se informa).

Los tokens con error léxico no llegan al parser, así que cada error léxico suele provocar también un error sintáctico. Por ejemplo, `cargarInt 3motores <- 3;` da E06 en el léxico y S01 ("se esperaba un identificador") en el sintáctico.

### 11.3 Uso

```
./run.sh test/completo.mse                    análisis léxico y sintáctico, con árbol de derivación
./run.sh test/basico.mse --derivacion         además, la derivación por la izquierda paso a paso
./run.sh test/basico.mse --traza              además, la traza de la pila paso a paso
./run.sh test/basico.mse --dot arbol.dot      además, exporta el árbol para Graphviz
./run.sh --gramatica                          gramática numerada, PRIMEROS, SIGUIENTES y verificación LL(1)
./run.sh --matriz                             matriz predictiva completa
./run.sh --fnc                                Forma Normal de Chomsky
```

Códigos de salida: 0 correcto, 1 problema con el archivo, 2 errores léxicos, 3 errores sintácticos (sin léxicos).
