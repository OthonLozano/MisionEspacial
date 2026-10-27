@echo off
REM Genera el analizador con JavaCC y compila todo en build\classes
cd /d "%~dp0"
if exist build rmdir /s /q build
mkdir build\generado
mkdir build\classes
java -cp lib\javacc.jar javacc -OUTPUT_DIRECTORY=build\generado src\MisionEspacial.jj || goto :error
javac -encoding UTF-8 -d build\classes src\*.java build\generado\*.java || goto :error
echo Compilacion terminada. Ejecute: run.bat test\completo.mse
goto :eof
:error
echo Ocurrio un error durante la compilacion.
exit /b 1
