#!/usr/bin/env bash
# Ejecuta el analizador léxico y sintáctico. Uso: ./run.sh test/completo.mse  (opciones: --gramatica --matriz --fnc --derivacion --dot)
cd "$(dirname "$0")"
java -Dstdout.encoding=UTF-8 -cp build/classes Compilador "$@"
