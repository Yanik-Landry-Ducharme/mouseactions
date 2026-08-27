#!/usr/bin/env bash
# Double-click on macOS, or run in a terminal on Linux.
cd "$(dirname "$0")" || exit 1

echo
echo "=========================================================="
echo "   Mouse Actions - one-click builder (macOS / Linux)"
echo "=========================================================="
echo

open_url() { command -v open >/dev/null 2>&1 && open "$1" || (command -v xdg-open >/dev/null 2>&1 && xdg-open "$1"); }
pause() { read -n 1 -s -r -p "Press any key to close..."; echo; }

if ! command -v java >/dev/null 2>&1; then
    echo "Java isn't installed. Install Java 21 (Eclipse Temurin):"
    echo "   https://adoptium.net/temurin/releases/?version=21&package=jdk"
    open_url "https://adoptium.net/temurin/releases/?version=21&package=jdk"
    pause; exit 1
fi

RAW=$(java -version 2>&1 | head -1 | sed -E 's/.*version "([^"]+)".*/\1/')
MAJ=$(echo "$RAW" | cut -d. -f1); [ "$MAJ" = "1" ] && MAJ=$(echo "$RAW" | cut -d. -f2)
echo "Found Java $RAW (major $MAJ)."
if [ "${MAJ:-0}" -lt 21 ]; then
    echo "Too old - need Java 21. Get it here:"
    echo "   https://adoptium.net/temurin/releases/?version=21&package=jdk"
    open_url "https://adoptium.net/temurin/releases/?version=21&package=jdk"
    pause; exit 1
fi

echo
echo "Building... first run downloads Minecraft + Fabric (~3-5 min)."
echo
chmod +x ./gradlew 2>/dev/null
if ! ./gradlew --no-daemon build; then
    echo; echo "Build failed - scroll up for the error (or send it to me)."; pause; exit 1
fi

JAR=$(ls build/libs/mouseactions-*.jar 2>/dev/null | grep -v sources | head -1)
if [ -z "$JAR" ]; then echo "Couldn't find the built jar."; pause; exit 1; fi
cp "$JAR" "./mouseactions-1.0.0.jar"

echo
echo "=========================================================="
echo "   DONE!  ->  $(pwd)/mouseactions-1.0.0.jar"
echo "   Drop it into your Fabric 1.21.11 'mods' folder,"
echo "   along with Fabric API."
echo "=========================================================="
open_url "$(pwd)"
pause
