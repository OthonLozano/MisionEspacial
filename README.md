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
| Diseño: tablas de tokens, errores y símbolos | 4 | En revisión (v2) |
| Analizador léxico (JavaCC) | 4 | Funcional |
| Analizador sintáctico (gramática y parser) | 5 | Pendiente |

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
│   ├── MisionEspacial.jj     Especificación léxica (y sintáctica en la Unidad 5)
│   ├── AnalizadorLexico.java Programa principal y reportes
│   ├── ErrorLexico.java      Catálogo de errores léxicos
│   └── TablaSimbolos.java    Tabla de símbolos de identificadores
├── test/
│   ├── basico.mse            Programa mínimo
│   ├── completo.mse          Usa todos los componentes léxicos
│   ├── mision_marte.mse      Programa de demostración del manual de usuario
│   └── errores.mse           Un caso de cada error léxico (E01 a E09)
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

El programa muestra cuatro secciones: tabla de tokens, tabla de símbolos, tabla de errores léxicos y resumen.

## Flujo de trabajo del equipo

| Regla | Detalle |
|---|---|
| Rama principal | `main` siempre debe compilar. No se hace commit directo a `main`. |
| Ramas de trabajo | Una rama por tarea: `lexico/comentarios`, `docs/manual`, `pruebas/errores`, etc. |
| Integración | Pull request revisado y aprobado por otro integrante. |
| Antes de subir | Ejecutar `build` y los tres archivos de `test/` sin errores inesperados. |
| Mensajes de commit | En español e imperativo: `Agrega token OP_DIFERENTE`, `Corrige patrón de LITERAL_CHAR`. |
| Tareas | Registradas como *Issues* con responsable asignado. |
