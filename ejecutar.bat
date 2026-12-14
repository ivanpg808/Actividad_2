@echo off
REM Compila y ejecuta todo el proyecto en Windows (equivalente a "make run").
REM Uso:  ejecutar.bat                       -> experimentos completos
REM       ejecutar.bat resolver instances\n10.json --algo todos
chcp 65001 > nul
cd /d "%~dp0"
if not exist out mkdir out
echo Compilando...
javac -encoding UTF-8 -d out -sourcepath src src\Main.java
if errorlevel 1 (
  echo.
  echo ERROR de compilacion. Comprueba que tienes Java 17 o superior con:  java -version
  pause
  exit /b 1
)
echo Compilado correctamente.
if "%~1"=="" (
  java -Dfile.encoding=UTF-8 -cp out Main todo
) else (
  java -Dfile.encoding=UTF-8 -cp out Main %*
)
echo.
echo Terminado. Resultados en la carpeta "resultados".
pause
