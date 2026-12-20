@echo off
rem Abre la consola de H2 sobre una base de datos vacia, despues de ejecutar los ficheros del
rem taller que se le indiquen, para seguir escribiendo sentencias SQL a mano, una tras otra.
rem
rem   consola                                          pregunta que ficheros cargar
rem   consola 1-centro-tablas.sql                      las tablas del centro
rem   consola 1-centro-tablas.sql 2-centro-datos.sql   las tablas y los datos del lunes
rem
rem Dentro: cada sentencia termina en ";". SHOW TABLES; lista las tablas. exit sale.
setlocal
cd /d "%~dp0"
set CLASE=es.uib.prgava.tema4.taller2.ConsolaTaller
set "ARGS=%*"

where mvn >nul 2>nul
if %errorlevel%==0 (
    call mvn -q compile exec:java "-Dexec.mainClass=%CLASE%" "-Dexec.args=%ARGS%"
    goto :eof
)

rem Sin Maven: usa lo que ya compilo IntelliJ y el H2 que descargo en el repositorio local.
set "H2="
for /f "delims=" %%f in ('dir /b /s "%USERPROFILE%\.m2\repository\com\h2database\h2\h2-*.jar" 2^>nul ^| findstr /v sources') do set "H2=%%f"
if not exist target\classes goto :falta
if not defined H2 goto :falta
java -cp "target\classes;%H2%" %CLASE% %ARGS%
goto :eof

:falta
echo No hay mvn, y tampoco target\classes o el jar de H2 en .m2.
echo Compila antes el proyecto desde IntelliJ, o instala Maven.
exit /b 1
