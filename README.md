# Lenguaje Misión Espacial

Lenguaje de programación con temática de misión espacial, desarrollado para la Experiencia Educativa **Lenguajes Formales y Compiladores** (Dra. Primavera Argüelles Lucho), Ingeniería Informática, Universidad Veracruzana.

| Integrante | Matrícula |
|---|---|
| Raúl Hernández Huerta | S21020227 |
| Luis Gerardo León Salamanca | S22002209 |
| Brayan Emanuel Vázquez Peña | S22002205 |
| Othon Lozano Vidal | S22019632 |

## Estado del proyecto

| Fase | Unidad | Estado |
|---|---|---|
| Diseño: tablas de tokens, errores y símbolos | 4 | Entregado |
| Analizador léxico (JavaCC) | 4 | Funcional |
| Gramática LL(1), matriz predictiva y Forma Normal de Chomsky | 5 | Funcional |
| Analizador sintáctico LL(1), árbol de derivación y errores | 5 | Funcional |

## Requisitos

| Requisito | Detalle |
|---|---|
| Java JDK | Versión 21 recomendada (mínimo 17; con la 21 los acentos se muestran correctamente en la consola de Windows). Verificar con `java -version` y `javac -version`. |
| JavaCC | Incluido en `lib/javacc.jar` (versión 7.0.13). No requiere instalación. |

## Estructura

```
MisionEspacial/
├── lib/javacc.jar            Generador JavaCC
├── src/
│   ├── MisionEspacial.jj          Especificación léxica (JavaCC)
│   ├── AnalizadorLexico.java      Fase léxica: tokens, símbolos y errores léxicos
│   ├── ErrorLexico.java           Catálogo de errores léxicos (E01 a E09)
│   ├── TablaSimbolos.java         Tabla de símbolos de identificadores
│   ├── Gramatica.java             Gramática LL(1), PRIMEROS y SIGUIENTES
│   ├── MatrizPredictiva.java      Matriz predictiva M[A, a] y detección de conflictos
│   ├── AnalizadorSintactico.java  Parser LL(1) con pila y recuperación en modo pánico
│   ├── NodoArbol.java             Árbol de derivación (texto y Graphviz)
│   ├── ErrorSintactico.java       Catálogo de errores sintácticos (S01 a S05)
│   ├── FormaNormalChomsky.java    Conversión a Forma Normal de Chomsky
│   └── Compilador.java            Programa principal (fase léxica + sintáctica)
├── test/
│   ├── basico.mse            Programa mínimo
│   ├── completo.mse          Usa todos los componentes léxicos
│   ├── mision_marte.mse      Programa de demostración del manual de usuario
│   ├── errores.mse           Un caso de cada error léxico (E01 a E09)
│   ├── errores_sintacticos.mse  Errores sintácticos S01, S02, S03 y S05
│   ├── fin_inesperado.mse    Error sintáctico S04 (el archivo termina antes de tiempo)
│   └── demo/                 Programas cortos para la demostración en vivo (hola.mse y 1 a 6)
├── docs/
│   ├── TablaTokens_v2.md     Tokens, lexemas, patrones y equivalencias
│   ├── TablaErrores.md       Catálogo de errores y estrategia de recuperación
│   ├── TablaSimbolos.md      Estructura y ejemplo de la tabla de símbolos
│   └── Gramatica.md          Gramática LL(1), PRIMEROS/SIGUIENTES y derivaciones (Unidad 5)
├── build.sh / build.bat      Genera y compila
└── run.sh / run.bat          Ejecuta el analizador
```

La carpeta `build/` se crea al compilar y no se sube al repositorio.

## Compilación y ejecución

**Windows**

```
build.bat
run.bat test\completo.mse
```

**Linux / macOS**

```
./build.sh
./run.sh test/completo.mse
```

Si se ejecuta `run` sin argumentos, se abre un cuadro de diálogo para seleccionar el archivo `.mse`. Para guardar el reporte en un archivo: `run.bat test\errores.mse > reporte.txt`.

El reporte tiene dos fases. La fase léxica muestra la tabla de tokens y la tabla de símbolos. La fase sintáctica muestra el árbol de derivación. Después viene una sola tabla de errores con los errores léxicos (E01 a E09) y sintácticos (S01 a S05) juntos, ordenados por línea y columna, con una columna que indica el tipo de cada error. Al final hay un resumen.

| Opción | Muestra |
|---|---|
| `--derivacion` | La derivación por la izquierda paso a paso (junto con el archivo). |
| `--traza` | La traza del análisis LL(1): pila, entrada y acción de cada paso (junto con el archivo). |
| `--dot arbol.dot` | Exporta el árbol de derivación para Graphviz (junto con el archivo). |
| `--gramatica` | Gramática numerada, PRIMEROS, SIGUIENTES y verificación LL(1). |
| `--matriz` | Matriz predictiva completa. |
| `--fnc` | Gramática en Forma Normal de Chomsky. |

Códigos de salida: 0 correcto, 1 problema con el archivo, 2 errores léxicos, 3 errores sintácticos. La gramática y su explicación están en `docs/Gramatica.md`.

## Flujo de trabajo del equipo

| Regla | Detalle |
|---|---|
| Rama principal | `main` siempre debe compilar. No se hace commit directo a `main`. |
| Ramas de trabajo | Una rama por tarea: `lexico/comentarios`, `docs/manual`, `pruebas/errores`, etc. |
| Integración | Pull request revisado y aprobado por otro integrante. |
| Antes de subir | Ejecutar `build` y todos los archivos de `test/` sin errores inesperados. |
| Mensajes de commit | En español e imperativo: `Agrega token OP_DIFERENTE`, `Corrige patrón de LITERAL_CHAR`. |
| Tareas | Registradas como *Issues* con responsable asignado. |
