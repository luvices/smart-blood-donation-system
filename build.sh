#!/bin/sh
set -e
mkdir -p out
find src -name "*.java" -print0 | xargs -0 javac -encoding UTF-8 -d out
echo "Kompilasi selesai."
echo "Konsol: java -cp out bloodbank.ui.ConsoleApp"
echo "Grafis: java -cp out bloodbank.ui.GuiApp"
