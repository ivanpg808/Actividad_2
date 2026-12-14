#!/usr/bin/env bash
# Compila y ejecuta todo el proyecto en Linux/macOS (equivalente a "make run").
# Uso:  ./ejecutar.sh                                 -> experimentos completos
#       ./ejecutar.sh resolver instances/n10.json --algo todos
set -e
cd "$(dirname "$0")"
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name '*.java')
if [ $# -eq 0 ]; then java -cp out Main todo; else java -cp out Main "$@"; fi
