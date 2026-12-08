# Snake Remake delivery image.
# Jenkins builds snakegame/target/snakegame.jar with Maven first, then runs "docker build".
#
# The game is a desktop (Swing) app, so the container runs it on a virtual
# display (Xvfb) and streams that display to the browser with noVNC:
#   docker run -d -p 6080:6080 -v snake-data:/data <user>/snake-game:latest
#   then open http://localhost:6080
FROM eclipse-temurin:17-jre-jammy

# Xvfb = virtual screen, x11vnc + noVNC/websockify = view it in a browser,
# libx* + fonts = what Java's AWT/Swing needs to draw a window.
RUN apt-get update \
 && apt-get install -y --no-install-recommends \
      xvfb x11vnc novnc websockify \
      libxext6 libxrender1 libxtst6 libxi6 fontconfig fonts-dejavu-core \
 && rm -rf /var/lib/apt/lists/* \
 && printf '<meta http-equiv="refresh" content="0; url=vnc.html?autoconnect=true&resize=scale">' \
      > /usr/share/novnc/index.html

WORKDIR /app
COPY snakegame/target/snakegame.jar /app/snake-game.jar
COPY docker/start.sh /app/start.sh
RUN chmod +x /app/start.sh

# High score file (written with Gson) goes here; mount a volume to keep it.
ENV SNAKE_DATA_DIR=/data
VOLUME ["/data"]

EXPOSE 6080
ENTRYPOINT ["/app/start.sh"]
