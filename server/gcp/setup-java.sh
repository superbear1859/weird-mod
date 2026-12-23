#!/usr/bin/env bash
# Idempotent Google Cloud Shell setup script for Weird Mod (Java Edition, Fabric 26.4.1).
# Provisions:
#   - Workload Identity Pool + GitHub OIDC Provider (locked to superbear1859/weird-mod on main)
#   - Least-privilege deploy Service Account (no stored keys)
#   - Firewall rules: public port 22 DENIED, SSH allowed ONLY via Google IAP (35.235.240.0/20), TCP 25565 open
#   - Compute Engine VM (Ubuntu 24.04, Standard Network Tier, ephemeral IPv4, OS Login, no attached SA)
#   - Docker + itzg/minecraft-server:java25 (Fabric 26.4.1 + Fabric API + allowlist + allow-flight for Jetpack)
#
# Usage (in Google Cloud Shell):
#   bash setup-java.sh
#
# Optional environment overrides:
#   PROJECT_ID=... ZONE=us-central1-a VM_NAME=weird-mod-mc MACHINE_TYPE=e2-standard-2 \
#   MC_MEMORY=6G MC_WHITELIST="Player1,Player2" MC_OPS="Player1" MC_MODE=survival bash setup-java.sh

set -euo pipefail

# --- Configuration (defaults work smoothly in Cloud Shell) ---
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
MACHINE_TYPE="${MACHINE_TYPE:-e2-standard-2}"   # e2-standard-2 (8 GB) or e2-medium (4 GB)
if [[ -z "${MC_MEMORY:-}" ]]; then
  if [[ "$MACHINE_TYPE" == "e2-medium" ]]; then
    MC_MEMORY="3G"
  else
    MC_MEMORY="4G"
  fi
fi

GITHUB_REPO="${GITHUB_REPO:-superbear1859/weird-mod}"
POOL_ID="${POOL_ID:-github-pool}"
PROVIDER_ID="${PROVIDER_ID:-github-provider}"
SA_NAME="${SA_NAME:-weird-mod-deployer}"
VM_TAG="${VM_TAG:-weird-mod-mc}"

MC_VERSION="${MC_VERSION:-26.4.1}"
FABRIC_LOADER_VERSION="${FABRIC_LOADER_VERSION:-0.20.1}"
MC_MODE="${MC_MODE:-survival}"
MC_DIFFICULTY="${MC_DIFFICULTY:-normal}"

if [[ "${MC_WHITELIST+set}" != "set" ]]; then
  read -rp "Minecraft Java usernames to allowlist (comma-separated, or blank to add later): " MC_WHITELIST
fi
MC_WHITELIST="$(echo "${MC_WHITELIST:-}" | tr -d ' "\\'\''')"

if [[ "${MC_OPS+set}" != "set" ]]; then
  DEFAULT_OP="${MC_WHITELIST%%,*}"
  if [[ -n "$DEFAULT_OP" ]]; then
    read -rp "Minecraft Java operator (OP) username(s) [${DEFAULT_OP}]: " MC_OPS
    MC_OPS="${MC_OPS:-$DEFAULT_OP}"
  else
    read -rp "Minecraft Java operator (OP) username(s) (comma-separated, or blank): " MC_OPS
  fi
fi
MC_OPS="$(echo "${MC_OPS:-}" | tr -d ' "\\'\''')"

PROJECT_NUMBER="$(gcloud projects describe "$PROJECT_ID" --format='value(projectNumber)')"
SA_EMAIL="${SA_NAME}@${PROJECT_ID}.iam.gserviceaccount.com"

echo ""
echo "==> Weird Mod Java Server (GCP) Setup"
echo "    Project:      ${PROJECT_ID} (#${PROJECT_NUMBER})"
echo "    Zone / VM:    ${ZONE} / ${VM_NAME} (${MACHINE_TYPE}, ${MC_MEMORY} JVM heap)"
echo "    GitHub Repo:  ${GITHUB_REPO} (main branch only)"
echo "    Allowlist:    ${MC_WHITELIST:-<enabled, add players via rcon-cli>}"
echo "    Operators:    ${MC_OPS:-<none>}"
echo ""

# --- 1. Enable required GCP APIs ---
echo "[1/7] Enabling required GCP APIs..."
gcloud services enable \
  compute.googleapis.com \
  iam.googleapis.com \
  iamcredentials.googleapis.com \
  sts.googleapis.com \
  iap.googleapis.com \
  oslogin.googleapis.com \
  --project="$PROJECT_ID"

# --- 2. Workload Identity Pool + GitHub OIDC Provider ---
echo "[2/7] Configuring Workload Identity Pool (${POOL_ID}) & GitHub OIDC Provider (${PROVIDER_ID})..."
POOL_STATE="$(gcloud iam workload-identity-pools describe "$POOL_ID" \
  --project="$PROJECT_ID" \
  --location="global" \
  --format='value(state)' 2>/dev/null || true)"

if [[ "$POOL_STATE" == "DELETED" ]]; then
  gcloud iam workload-identity-pools undelete "$POOL_ID" \
    --project="$PROJECT_ID" \
    --location="global"
elif [[ -z "$POOL_STATE" ]]; then
  gcloud iam workload-identity-pools create "$POOL_ID" \
    --project="$PROJECT_ID" \
    --location="global" \
    --display-name="GitHub Actions Pool"
fi

PROVIDER_STATE="$(gcloud iam workload-identity-pools providers describe "$PROVIDER_ID" \
  --project="$PROJECT_ID" \
  --location="global" \
  --workload-identity-pool="$POOL_ID" \
  --format='value(state)' 2>/dev/null || true)"

ATTR_MAPPING="google.subject=assertion.sub,attribute.actor=assertion.actor,attribute.repository=assertion.repository,attribute.ref=assertion.ref"
ATTR_CONDITION="assertion.repository == '${GITHUB_REPO}' && assertion.ref == 'refs/heads/main'"

if [[ "$PROVIDER_STATE" == "DELETED" ]]; then
  gcloud iam workload-identity-pools providers undelete "$PROVIDER_ID" \
    --project="$PROJECT_ID" \
    --location="global" \
    --workload-identity-pool="$POOL_ID"
  PROVIDER_STATE="ACTIVE"
fi

if [[ "$PROVIDER_STATE" == "ACTIVE" ]]; then
  gcloud iam workload-identity-pools providers update-oidc "$PROVIDER_ID" \
    --project="$PROJECT_ID" \
    --location="global" \
    --workload-identity-pool="$POOL_ID" \
    --issuer-uri="https://token.actions.githubusercontent.com" \
    --attribute-mapping="$ATTR_MAPPING" \
    --attribute-condition="$ATTR_CONDITION"
else
  gcloud iam workload-identity-pools providers create-oidc "$PROVIDER_ID" \
    --project="$PROJECT_ID" \
    --location="global" \
    --workload-identity-pool="$POOL_ID" \
    --display-name="GitHub Actions OIDC" \
    --issuer-uri="https://token.actions.githubusercontent.com" \
    --attribute-mapping="$ATTR_MAPPING" \
    --attribute-condition="$ATTR_CONDITION"
fi

# --- 3. Deploy Service Account + WIF Impersonation Binding ---
echo "[3/7] Configuring deploy Service Account (${SA_EMAIL})..."
if ! gcloud iam service-accounts describe "$SA_EMAIL" --project="$PROJECT_ID" >/dev/null 2>&1; then
  gcloud iam service-accounts create "$SA_NAME" \
    --project="$PROJECT_ID" \
    --display-name="Weird Mod GitHub Deployer"
  sleep 5
fi

gcloud iam service-accounts add-iam-policy-binding "$SA_EMAIL" \
  --project="$PROJECT_ID" \
  --role="roles/iam.workloadIdentityUser" \
  --member="principalSet://iam.googleapis.com/projects/${PROJECT_NUMBER}/locations/global/workloadIdentityPools/${POOL_ID}/attribute.repository/${GITHUB_REPO}" \
  --quiet >/dev/null

# --- 4. Firewall Rules (Ingress: IAP SSH + TCP 25565 only; Egress: HTTPS 443 + Google DNS only) ---
echo "[4/7] Configuring VPC firewall rules (IAP-only SSH, TCP 25565, deny-by-default ingress & egress)..."
if ! gcloud compute firewall-rules describe allow-iap-ssh-weird-mod --project="$PROJECT_ID" >/dev/null 2>&1; then
  gcloud compute firewall-rules create allow-iap-ssh-weird-mod \
    --project="$PROJECT_ID" \
    --direction=INGRESS \
    --priority=900 \
    --network=default \
    --action=ALLOW \
    --rules=tcp:22 \
    --source-ranges="35.235.240.0/20" \
    --target-tags="$VM_TAG"
fi

if ! gcloud compute firewall-rules describe deny-public-ssh-weird-mod --project="$PROJECT_ID" >/dev/null 2>&1; then
  gcloud compute firewall-rules create deny-public-ssh-weird-mod \
    --project="$PROJECT_ID" \
    --direction=INGRESS \
    --priority=950 \
    --network=default \
    --action=DENY \
    --rules=tcp:22 \
    --source-ranges="0.0.0.0/0" \
    --target-tags="$VM_TAG"
fi

if ! gcloud compute firewall-rules describe allow-minecraft-java-weird-mod --project="$PROJECT_ID" >/dev/null 2>&1; then
  gcloud compute firewall-rules create allow-minecraft-java-weird-mod \
    --project="$PROJECT_ID" \
    --direction=INGRESS \
    --priority=1000 \
    --network=default \
    --action=ALLOW \
    --rules=tcp:25565 \
    --source-ranges="0.0.0.0/0" \
    --target-tags="$VM_TAG"
fi

if ! gcloud compute firewall-rules describe allow-minecraft-bedrock-weird-mod --project="$PROJECT_ID" >/dev/null 2>&1; then
  gcloud compute firewall-rules create allow-minecraft-bedrock-weird-mod \
    --project="$PROJECT_ID" \
    --direction=INGRESS \
    --priority=1000 \
    --network=default \
    --action=ALLOW \
    --rules=tcp:19132,udp:19132 \
    --source-ranges="0.0.0.0/0" \
    --target-tags="$VM_TAG"
fi

if ! gcloud compute firewall-rules describe deny-all-ingress-weird-mod --project="$PROJECT_ID" >/dev/null 2>&1; then
  gcloud compute firewall-rules create deny-all-ingress-weird-mod \
    --project="$PROJECT_ID" \
    --direction=INGRESS \
    --priority=1100 \
    --network=default \
    --action=DENY \
    --rules=all \
    --source-ranges="0.0.0.0/0" \
    --target-tags="$VM_TAG"
fi

if ! gcloud compute firewall-rules describe allow-https-egress-weird-mod --project="$PROJECT_ID" >/dev/null 2>&1; then
  gcloud compute firewall-rules create allow-https-egress-weird-mod \
    --project="$PROJECT_ID" \
    --direction=EGRESS \
    --priority=900 \
    --network=default \
    --action=ALLOW \
    --rules=tcp:443 \
    --destination-ranges="0.0.0.0/0" \
    --target-tags="$VM_TAG"
fi

if ! gcloud compute firewall-rules describe allow-dns-egress-weird-mod --project="$PROJECT_ID" >/dev/null 2>&1; then
  gcloud compute firewall-rules create allow-dns-egress-weird-mod \
    --project="$PROJECT_ID" \
    --direction=EGRESS \
    --priority=900 \
    --network=default \
    --action=ALLOW \
    --rules=udp:53,tcp:53 \
    --destination-ranges="8.8.8.8/32,8.8.4.4/32" \
    --target-tags="$VM_TAG"
fi

if ! gcloud compute firewall-rules describe deny-all-egress-weird-mod --project="$PROJECT_ID" >/dev/null 2>&1; then
  gcloud compute firewall-rules create deny-all-egress-weird-mod \
    --project="$PROJECT_ID" \
    --direction=EGRESS \
    --priority=1000 \
    --network=default \
    --action=DENY \
    --rules=all \
    --destination-ranges="0.0.0.0/0" \
    --target-tags="$VM_TAG"
fi

# --- 5. Create (or start) the Compute Engine VM ---
echo "[5/7] Provisioning VM (${VM_NAME})..."
VM_STATUS="$(gcloud compute instances describe "$VM_NAME" \
  --project="$PROJECT_ID" \
  --zone="$ZONE" \
  --format='value(status)' 2>/dev/null || true)"

if [[ -z "$VM_STATUS" ]]; then
  gcloud compute instances create "$VM_NAME" \
    --project="$PROJECT_ID" \
    --zone="$ZONE" \
    --machine-type="$MACHINE_TYPE" \
    --image-family="ubuntu-2404-lts-amd64" \
    --image-project="ubuntu-os-cloud" \
    --boot-disk-size="20GB" \
    --boot-disk-type="pd-balanced" \
    --network-tier="STANDARD" \
    --tags="$VM_TAG" \
    --no-service-account \
    --no-scopes \
    --metadata="enable-oslogin=TRUE"
elif [[ "$VM_STATUS" != "RUNNING" ]]; then
  echo "    VM exists with status ${VM_STATUS}; starting it..."
  gcloud compute instances start "$VM_NAME" \
    --project="$PROJECT_ID" \
    --zone="$ZONE"
fi

# --- 6. Grant least-privilege IAM roles to Deploy Service Account ---
echo "[6/7] Binding least-privilege IAM roles (OS Login on VM + IAP port 22 + read-only Compute)..."
gcloud compute instances add-iam-policy-binding "$VM_NAME" \
  --project="$PROJECT_ID" \
  --zone="$ZONE" \
  --member="serviceAccount:${SA_EMAIL}" \
  --role="roles/compute.osAdminLogin" \
  --quiet >/dev/null

gcloud projects add-iam-policy-binding "$PROJECT_ID" \
  --member="serviceAccount:${SA_EMAIL}" \
  --role="roles/iap.tunnelResourceAccessor" \
  --condition="expression=destination.port == 22,title=iap-ssh-only,description=Allow IAP TCP tunneling to SSH port 22 only" \
  --quiet >/dev/null

gcloud projects add-iam-policy-binding "$PROJECT_ID" \
  --member="serviceAccount:${SA_EMAIL}" \
  --role="roles/compute.viewer" \
  --condition=None \
  --quiet >/dev/null

# --- 7. Bootstrap Docker + Fabric 26.4.1 container over IAP SSH ---
echo "[7/7] Waiting for IAP SSH and bootstrapping Docker + Fabric ${MC_VERSION}..."
for i in $(seq 1 24); do
  if gcloud compute ssh "$VM_NAME" \
    --project="$PROJECT_ID" \
    --zone="$ZONE" \
    --tunnel-through-iap \
    --quiet \
    --command="true" >/dev/null 2>&1; then
    break
  fi
  if [[ "$i" -eq 24 ]]; then
    echo "ERROR: Timed out waiting for IAP SSH on ${VM_NAME}." >&2
    exit 1
  fi
  echo "    waiting for VM SSH via IAP (${i}/24)..."
  sleep 5
done

COMPOSE_TMP="$(mktemp)"
trap 'rm -f "$COMPOSE_TMP"' EXIT

cat > "$COMPOSE_TMP" <<EOF
services:
  minecraft:
    image: itzg/minecraft-server:java25
    container_name: weird-mod-java
    restart: unless-stopped
    tty: true
    stdin_open: true
    ports:
      - "25565:25565"
    environment:
      EULA: "TRUE"
      TYPE: "FABRIC"
      VERSION: "${MC_VERSION}"
      FABRIC_LOADER_VERSION: "${FABRIC_LOADER_VERSION}"
      MODRINTH_PROJECTS: "fabric-api,lithium,ferrite-core"
      MEMORY: "${MC_MEMORY}"
      USE_AIKAR_FLAGS: "true"
      ONLINE_MODE: "TRUE"
      ENABLE_WHITELIST: "TRUE"
      ENFORCE_WHITELIST: "TRUE"
      EXISTING_WHITELIST_FILE: "SKIP"
      EXISTING_OPS_FILE: "SKIP"
      ALLOW_FLIGHT: "TRUE"
      SPAWN_PROTECTION: "0"
      MODE: "${MC_MODE}"
      DIFFICULTY: "${MC_DIFFICULTY}"
      MOTD: "Weird Mod (Fabric ${MC_VERSION})"
EOF

if [[ -n "$MC_WHITELIST" ]]; then
  echo "      WHITELIST: \"${MC_WHITELIST}\"" >> "$COMPOSE_TMP"
fi
if [[ -n "$MC_OPS" ]]; then
  echo "      OPS: \"${MC_OPS}\"" >> "$COMPOSE_TMP"
fi

cat >> "$COMPOSE_TMP" <<'EOF'
    volumes:
      - ./data:/data
EOF

gcloud compute scp "$COMPOSE_TMP" "${VM_NAME}:/tmp/weird-mod-compose.yml" \
  --project="$PROJECT_ID" \
  --zone="$ZONE" \
  --tunnel-through-iap \
  --quiet

gcloud compute ssh "$VM_NAME" \
  --project="$PROJECT_ID" \
  --zone="$ZONE" \
  --tunnel-through-iap \
  --quiet \
  --command='
    set -euo pipefail
    if ! command -v docker >/dev/null 2>&1 || ! docker compose version >/dev/null 2>&1; then
      sudo apt-get -o DPkg::Lock::Timeout=120 update -qq
      sudo DEBIAN_FRONTEND=noninteractive apt-get -o DPkg::Lock::Timeout=120 install -y -qq docker.io docker-compose-v2
      sudo systemctl enable --now docker
    fi
    sudo mkdir -p /opt/weird-mod/data/mods
    sudo mv /tmp/weird-mod-compose.yml /opt/weird-mod/docker-compose.yml
    sudo chmod 644 /opt/weird-mod/docker-compose.yml
    sudo docker compose -f /opt/weird-mod/docker-compose.yml up -d
  '

WIF_PROVIDER_NAME="$(gcloud iam workload-identity-pools providers describe "$PROVIDER_ID" \
  --project="$PROJECT_ID" \
  --location="global" \
  --workload-identity-pool="$POOL_ID" \
  --format='value(name)')"

EXTERNAL_IP="$(gcloud compute instances describe "$VM_NAME" \
  --project="$PROJECT_ID" \
  --zone="$ZONE" \
  --format='get(networkInterfaces[0].accessConfigs[0].natIP)')"

cat <<EOF

========================================================================
Setup complete!
========================================================================

Minecraft Server Address (current ephemeral IP):
  ${EXTERNAL_IP}:25565

Add these 5 GitHub Actions Secrets on https://github.com/${GITHUB_REPO}/settings/secrets/actions :
  GCP_WIF_PROVIDER     = ${WIF_PROVIDER_NAME}
  GCP_SERVICE_ACCOUNT  = ${SA_EMAIL}
  GCP_PROJECT_ID       = ${PROJECT_ID}
  GCP_ZONE             = ${ZONE}
  GCP_VM_NAME          = ${VM_NAME}

Next steps:
  1. Add the 5 secrets above in GitHub.
  2. Run "Build & Deploy Weird Mod" in GitHub Actions (or push to main)
     to build and upload weird-mod-*.jar (with Polymer bundled) over IAP and restart the container.
  3. Join from plain vanilla Minecraft Java ${MC_VERSION} at ${EXTERNAL_IP}:25565
     and click "Yes" on the resource pack prompt (Polymer AutoHost serves textures over port 25565;
     use /polymer creative in-game for the Weird Mod creative menu).
  4. Watch server logs:
       gcloud compute ssh ${VM_NAME} --project=${PROJECT_ID} --zone=${ZONE} --tunnel-through-iap --command="sudo docker logs -f weird-mod-java"
  5. Add a friend to the allowlist anytime:
       gcloud compute ssh ${VM_NAME} --project=${PROJECT_ID} --zone=${ZONE} --tunnel-through-iap --command="sudo docker exec weird-mod-java rcon-cli whitelist add <JavaUsername>"
  6. Pause / resume billing when nobody is playing:
       gcloud compute instances stop ${VM_NAME} --project=${PROJECT_ID} --zone=${ZONE}
       gcloud compute instances start ${VM_NAME} --project=${PROJECT_ID} --zone=${ZONE}
  7. Get the new ephemeral IP after starting the VM:
       gcloud compute instances describe ${VM_NAME} --project=${PROJECT_ID} --zone=${ZONE} --format='get(networkInterfaces[0].accessConfigs[0].natIP)'
  8. When done hosting, tear down billable resources:
       bash server/gcp/teardown-java.sh
EOF
