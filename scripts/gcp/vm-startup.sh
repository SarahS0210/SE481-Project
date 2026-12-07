#!/bin/bash
# Startup script for the jenkins-server VM (Google Cloud runs it as root on every boot).
# First boot: installs Docker, clones the repo, builds and starts Jenkins. Later boots: Jenkins
# restarts by itself (restart: unless-stopped), so this script just makes sure it is up.
exec >>/var/log/jenkins-setup.log 2>&1
set -x
md() { curl -fs -H "Metadata-Flavor: Google" "http://metadata.google.internal/computeMetadata/v1/instance/attributes/$1"; }
BRANCH="$(md repo-branch || echo main)"
REPO_DIR=/opt/SE481-Project

if ! command -v docker >/dev/null; then
  apt-get update
  apt-get install -y docker.io docker-compose-v2 git
  systemctl enable --now docker
fi

if [ ! -d "$REPO_DIR" ]; then
  git clone --branch "$BRANCH" https://github.com/SarahS0210/SE481-Project.git "$REPO_DIR"
fi

cd "$REPO_DIR/jenkins"
DOCKER_GID="$(getent group docker | cut -d: -f3)" docker compose up -d --build
echo "Jenkins setup finished at $(date)"
