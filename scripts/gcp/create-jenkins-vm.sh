#!/bin/bash
set -euo pipefail

PROJECT="$(gcloud config get-value project 2>/dev/null)"
ZONE="${ZONE:-us-west1-b}"
REGION="${ZONE%-*}"
BRANCH="${BRANCH:-main}"
HERE="$(cd "$(dirname "$0")" && pwd)"

echo "Project: $PROJECT  Zone: $ZONE  Branch: $BRANCH"
gcloud services enable compute.googleapis.com

gcloud compute addresses describe jenkins-ip --region="$REGION" >/dev/null 2>&1 \
  || gcloud compute addresses create jenkins-ip --region="$REGION"
IP="$(gcloud compute addresses describe jenkins-ip --region="$REGION" --format='value(address)')"

gcloud compute firewall-rules describe allow-jenkins-8080 >/dev/null 2>&1 \
  || gcloud compute firewall-rules create allow-jenkins-8080 \
       --allow=tcp:8080 --target-tags=jenkins --source-ranges=0.0.0.0/0 \
       --description="Jenkins web UI and GitHub webhook"

gcloud compute instances create jenkins-server \
  --zone="$ZONE" \
  --machine-type=e2-medium \
  --image-family=ubuntu-2404-lts-amd64 --image-project=ubuntu-os-cloud \
  --boot-disk-size=30GB \
  --tags=jenkins \
  --address="$IP" \
  --metadata=repo-branch="$BRANCH" \
  --metadata-from-file=startup-script="$HERE/vm-startup.sh"

cat <<MSG

Done. The VM is installing Docker and building Jenkins; this takes about 5-10 minutes.
  Jenkins URL:      http://$IP:8080
  GitHub webhook:   http://$IP:8080/github-webhook/
  Unlock password:  gcloud compute ssh jenkins-server --zone $ZONE --command "sudo docker exec jenkins cat /var/jenkins_home/secrets/initialAdminPassword"
  Watch progress:   gcloud compute ssh jenkins-server --zone $ZONE --command "sudo tail -f /var/log/jenkins-setup.log"
  Stop to save credit:   gcloud compute instances stop jenkins-server --zone $ZONE
MSG
