#!/usr/bin/env bash
# Tear down billable GCP resources created by setup-java.sh.
# By default deletes the VM (and its boot disk) + firewall rules, keeping the free ($0) WIF pool & SA.
# Pass --all to also remove IAM bindings, Service Account, and Workload Identity Pool.
#
# Usage (in Google Cloud Shell):
#   bash teardown-java.sh
#   bash teardown-java.sh --all

set -euo pipefail

DELETE_ALL=false
if [[ "${1:-}" == "--all" ]]; then
  DELETE_ALL=true
fi

DETECTED_PROJECT="${DEVSHELL_PROJECT_ID:-$(gcloud config get-value project 2>/dev/null || true)}"
if [[ "$DETECTED_PROJECT" == "(unset)" ]]; then
  DETECTED_PROJECT=""
fi

PROJECT_ID="${PROJECT_ID:-$DETECTED_PROJECT}"
if [[ -z "$PROJECT_ID" ]]; then
  read -rp "GCP Project ID: " PROJECT_ID
fi
if [[ -z "$PROJECT_ID" ]]; then
  echo "ERROR: PROJECT_ID is required." >&2
  exit 1
fi

ZONE="${ZONE:-us-central1-a}"
VM_NAME="${VM_NAME:-weird-mod-mc}"
SA_NAME="${SA_NAME:-weird-mod-deployer}"
SA_EMAIL="${SA_NAME}@${PROJECT_ID}.iam.gserviceaccount.com"
POOL_ID="${POOL_ID:-github-pool}"

echo "==> Deleting VM ${VM_NAME} (and its boot disk) in ${ZONE}..."
if gcloud compute instances describe "$VM_NAME" --project="$PROJECT_ID" --zone="$ZONE" >/dev/null 2>&1; then
  gcloud compute instances delete "$VM_NAME" \
    --project="$PROJECT_ID" \
    --zone="$ZONE" \
    --quiet
else
  echo "    VM ${VM_NAME} already deleted."
fi

echo "==> Deleting Weird Mod firewall rules..."
for rule in \
  allow-iap-ssh-weird-mod \
  deny-public-ssh-weird-mod \
  allow-minecraft-java-weird-mod \
  allow-minecraft-bedrock-weird-mod \
  deny-all-ingress-weird-mod \
  allow-https-egress-weird-mod \
  allow-dns-egress-weird-mod \
  deny-all-egress-weird-mod; do
  if gcloud compute firewall-rules describe "$rule" --project="$PROJECT_ID" >/dev/null 2>&1; then
    gcloud compute firewall-rules delete "$rule" --project="$PROJECT_ID" --quiet
  fi
done

if [[ "$DELETE_ALL" == "true" ]]; then
  echo "==> Removing project IAM bindings, Service Account, and WIF pool (--all)..."
  gcloud projects remove-iam-policy-binding "$PROJECT_ID" \
    --member="serviceAccount:${SA_EMAIL}" \
    --role="roles/iap.tunnelResourceAccessor" \
    --condition="expression=destination.port == 22,title=iap-ssh-only,description=Allow IAP TCP tunneling to SSH port 22 only" \
    --quiet >/dev/null 2>&1 || true

  gcloud projects remove-iam-policy-binding "$PROJECT_ID" \
    --member="serviceAccount:${SA_EMAIL}" \
    --role="roles/compute.viewer" \
    --condition=None \
    --quiet >/dev/null 2>&1 || true

  if gcloud iam service-accounts describe "$SA_EMAIL" --project="$PROJECT_ID" >/dev/null 2>&1; then
    gcloud iam service-accounts delete "$SA_EMAIL" --project="$PROJECT_ID" --quiet
  fi

  if gcloud iam workload-identity-pools describe "$POOL_ID" --project="$PROJECT_ID" --location="global" >/dev/null 2>&1; then
    gcloud iam workload-identity-pools delete "$POOL_ID" --project="$PROJECT_ID" --location="global" --quiet
  fi
fi

echo "Done! Verify no disks remain:"
echo "  gcloud compute disks list --project=${PROJECT_ID}"
