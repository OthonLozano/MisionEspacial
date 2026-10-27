#!/usr/bin/env bash
# Genera el analizador con JavaCC y compila todo en build/classes
set -e
cd "$(dirname "$0")"
rm -rf build
mkdir -p build/generado build/classes
java -cp lib/javacc.jar javacc -OUTPUT_DIRECTORY=build/generado src/MisionEspacial.jj
javac -encoding UTF-8 -d build/classes src/*.java build/generado/*.java
echo "Compilación terminada. Ejecute: ./run.sh test/completo.mse"
