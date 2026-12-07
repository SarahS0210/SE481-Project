# Jenkins CI server for the Snake Remake case study.
# Adds what the pipeline needs on top of the official image:
#   docker CLI (build/push images through the host's Docker),
#   Xvfb + X libraries (run the Swing GUI tests with no monitor),
#   and the Jenkins plugins used by the Jenkinsfile.
FROM jenkins/jenkins:lts-jdk17

USER root
RUN apt-get update \
 && apt-get install -y --no-install-recommends \
      ca-certificates curl gnupg xvfb xauth \
      libxext6 libxrender1 libxtst6 libxi6 fontconfig fonts-dejavu-core \
 && install -m 0755 -d /etc/apt/keyrings \
 && curl -fsSL https://download.docker.com/linux/debian/gpg -o /etc/apt/keyrings/docker.asc \
 && chmod a+r /etc/apt/keyrings/docker.asc \
 && echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/debian $(. /etc/os-release && echo $VERSION_CODENAME) stable" \
      > /etc/apt/sources.list.d/docker.list \
 && apt-get update \
 && apt-get install -y --no-install-recommends docker-ce-cli \
 && rm -rf /var/lib/apt/lists/*
USER jenkins

COPY plugins.txt /usr/share/jenkins/ref/plugins.txt
RUN jenkins-plugin-cli --plugin-file /usr/share/jenkins/ref/plugins.txt
