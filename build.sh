#!/bin/sh
# Usage: ./build.sh JDK21_BIN PAPER_SERVER_DIR VANE_JARS_DIR
# PAPER_SERVER_DIR is a Paper 1.21.4 (build 232) folder that has been started once: it needs libraries/ and versions/.
# On Linux and macOS run it with PATHSEP=: in front. The result is out/mounts-fenix-1.0.0.jar.
set -e
cd "$(dirname "$0")"
rm -rf out
mkdir -p out/classes
CP="$(find "$2/libraries" "$2/versions" "$3" -name '*.jar' | tr '\n' "${PATHSEP:-;}")"
"$1/javac" -proc:none -encoding UTF-8 --release 21 -Xlint:all,-classfile,-path -cp "$CP" -d out/classes src/fenix/mounts/*.java
cp resources/* out/classes/
# Tells Paper that the server classes are used by their real names.
printf 'paperweight-mappings-namespace: mojang\n' > out/manifest.txt
"$1/jar" cfm out/mounts-fenix-1.0.0.jar out/manifest.txt -C out/classes . src
