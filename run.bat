@echo off
REM Ejecuta el analizador lexico. Uso: run.bat test\completo.mse
cd /d "%~dp0"
chcp 65001 > nul
java -Dstdout.encoding=UTF-8 -cp build\classes AnalizadorLexico %*
