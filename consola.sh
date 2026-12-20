#!/usr/bin/env bash
# Abre la consola de H2 sobre una base de datos vacía, después de ejecutar los ficheros del
# taller que se le indiquen, para seguir escribiendo sentencias SQL a mano, una tras otra.
#
#   ./consola.sh 1-centro-tablas.sql                      las tablas del centro
#   ./consola.sh 1-centro-tablas.sql 2-centro-datos.sql   las tablas y los datos del lunes
#   ./consola.sh                                          pregunta qué ficheros cargar
#
# Dentro: cada sentencia termina en ';'. SHOW TABLES; lista las tablas. exit sale.
set -e
cd "$(dirname "$0")"
CLASE=es.uib.prgava.tema4.taller2.ConsolaTaller
ARGS="$*"

if command -v mvn > /dev/null; then
    mvn -q compile exec:java -Dexec.mainClass="$CLASE" -Dexec.args="$ARGS"
else
    # Sin Maven: usa lo que ya compiló el IDE y el H2 que descargó en el repositorio local.
    H2=$(ls "$HOME"/.m2/repository/com/h2database/h2/*/h2-*.jar 2> /dev/null | grep -v sources | sort -V | tail -1)
    if [ ! -d target/classes ] || [ -z "$H2" ]; then
        echo "No hay mvn, y tampoco target/classes o el jar de H2 en ~/.m2."
        echo "Compila antes el proyecto desde el IDE, o instala Maven."
        exit 1
    fi
    java -cp "target/classes:$H2" "$CLASE" $ARGS
fi
