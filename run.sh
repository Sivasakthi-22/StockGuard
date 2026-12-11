#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p out
javac -d out src/stockguard/*.java
java -cp out stockguard.Main
