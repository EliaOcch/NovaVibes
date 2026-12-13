#!/usr/bin/env bash
set -euo pipefail

APP_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$APP_DIR"

JAR_PATH="$APP_DIR/MyStrow.jar"
if [ ! -f "$JAR_PATH" ] && [ -f "$APP_DIR/dist/MyStrow.jar" ]; then
  JAR_PATH="$APP_DIR/dist/MyStrow.jar"
fi

if [ ! -f "$JAR_PATH" ]; then
  osascript -e 'display dialog "Impossibile trovare MyStrow.jar nella cartella di MyStrow." buttons {"OK"} with icon stop with title "MyStrow"'
  exit 1
fi

CP="$JAR_PATH"
if [ -d "$APP_DIR/lib" ] && compgen -G "$APP_DIR/lib/*.jar" >/dev/null; then
  for j in "$APP_DIR/lib"/*.jar; do
    CP="$CP:$j"
  done
  exec java -XstartOnFirstThread -cp "$CP" mystrow.MyStrow
fi

exec java -XstartOnFirstThread -jar "$JAR_PATH"