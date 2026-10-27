#!/usr/bin/env bash
# Ejecuta el analizador léxico. Uso: ./run.sh test/completo.mse
cd "$(dirname "$0")"
java -Dstdout.encoding=UTF-8 -cp build/classes AnalizadorLexico "$@"
