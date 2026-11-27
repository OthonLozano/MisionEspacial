@echo off
REM Ejecuta el analizador lexico y sintactico. Uso: run.bat test\completo.mse  (opciones: --gramatica --matriz --fnc --derivacion --dot)
cd /d "%~dp0"
chcp 65001 > nul
java -Dstdout.encoding=UTF-8 -cp build\classes Compilador %*
