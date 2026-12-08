#!/bin/sh
# Starts the Snake game inside the container.
#   Default:      virtual screen + noVNC, play at http://localhost:6080
#   MODE=x11:     draw on the host's X server instead (Linux, with DISPLAY
#                 and /tmp/.X11-unix passed in), no browser needed.
set -e
JAR=/app/snake-game.jar

if [ "$MODE" = "x11" ]; then
  echo "Running Snake on host display $DISPLAY"
  exec java -jar "$JAR"
fi

export DISPLAY=:99
# Screen is exactly the game window's size (500x500 board + 300 side panel).
Xvfb :99 -screen 0 800x500x24 -nolisten tcp &
for i in 1 2 3 4 5 6 7 8 9 10; do
  [ -e /tmp/.X11-unix/X99 ] && break
  sleep 0.5
done

x11vnc -display :99 -forever -shared -nopw -quiet -rfbport 5900 -bg
websockify --web /usr/share/novnc 6080 localhost:5900 >/dev/null 2>&1 &

echo "Snake Remake is running. Open http://localhost:6080 in a browser."
echo "Click the game, then press Enter to start. High score file: $SNAKE_DATA_DIR/highscore.json"
exec java -jar "$JAR"
