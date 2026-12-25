# Weird Mod (`superbear1859`) — Agent Guide

This guide explains how the **Weird Mod** monorepo, automated builds/releases, and on-demand GCP Minecraft server (Java + Bedrock) operate so any agent working on `superbear1859/weird-mod` can safely develop, deploy, and manage the server.

## 1. Repository Layout & Edition Rules

- **`java/`** — Minecraft **Java Edition** (Fabric 26.4.1 + Polymer). Hybrid server-side vanilla client + optional modded client support. Follow [`java/GEMINI.md`](java/GEMINI.md) when editing Java code.
- **`bedrock/`** — Minecraft **Bedrock Edition** Add-On (`BP/`, `RP/`, `SP/`, zero Experimental toggles). Follow [`bedrock/GEMINI.md`](bedrock/GEMINI.md) when editing Bedrock files.
- **`server/gcp/`** — GCP Compute Engine scripts:
  - [`server/gcp/setup-java.sh`](server/gcp/setup-java.sh) — Idempotent VM, firewall (IAP-only SSH, deny-by-default egress), WIF, and Docker setup.
  - [`server/gcp/weird-mod-idle-shutdown.py`](server/gcp/weird-mod-idle-shutdown.py) — Idle auto-shutdown monitor for both Java and Bedrock containers.
  - [`server/gcp/teardown-java.sh`](server/gcp/teardown-java.sh) — Deletes billable GCP VM/firewall resources.
- **`.github/workflows/build.yml`** — Builds Java + Bedrock, publishes the `latest` GitHub Release (`weird-mod-*.jar` + `WeirdMod.mcaddon`), and auto-deploys to GCP over WIF + IAP when the VM is `RUNNING`.
- **`.github/workflows/server-power.yml`** — One-click on-demand VM start/stop, Cloud DNS `A` record sync (`30s` TTL), and idle auto-shutdown timer management.
- **`docs/SERVER_HOSTING_PLAN.md`** — Architecture and Polymer server-side vanilla-client roadmap.

## 2. On-Demand GCP Server, Cloud DNS & Idle Auto-Shutdown

To minimize GCP billing, the server VM (`e2-standard-2`) uses a free **ephemeral IPv4** and stays **stopped (`TERMINATED`)** when nobody is playing. It runs three Docker Compose stacks (all with `restart: unless-stopped`):
- **`weird-mod-java`** (`/opt/weird-mod/docker-compose.yml`) — Fabric Java Edition server on TCP `25565`.
- **`weird-mod-bedrock`** (`/opt/weird-mod-bedrock/docker-compose.yml`) — Bedrock Dedicated Server on TCP/UDP `19132`. Because Bedrock 26.70+ (NetherNet) requires `SERVER_PUBLIC_IP` / `server-public-ip` to match the VM's current public IPv4 (otherwise clients hit Error `Door`), [`server-power.yml`](.github/workflows/server-power.yml) automatically updates `SERVER_PUBLIC_IP` and recreates only `weird-mod-bedrock` whenever the ephemeral IP changes (`start` and `sync-dns`).
- **`weird-mod-broadcaster`** (`/opt/weird-mod-broadcaster/docker-compose.yml`, `ghcr.io/mcxboxbroadcast/standalone:latest`) — MCXboxBroadcast friend-list broadcaster for Nintendo Switch / consoles. Configured with `remote-address: auto` and `remote-port: auto` (relays locally to `127.0.0.1:19132`), so it automatically works across ephemeral IP changes without config edits or re-authentication.

### How DNS Stays Automatic
- A dedicated subdomain is delegated via `NS` records to a **Google Cloud DNS** managed zone.
- Every time the VM starts via [`server-power.yml`](.github/workflows/server-power.yml), the workflow reads the VM's newly assigned ephemeral IP, updates the Cloud DNS `A` record with a **30-second TTL**, and syncs `SERVER_PUBLIC_IP` in `/opt/weird-mod-bedrock/docker-compose.yml`.
- Players (Java, Bedrock, and Nintendo Switch via MCXboxBroadcast or BedrockConnect) always connect seamlessly — never using a raw IP.
- The DNS zone name and hostname live strictly in GitHub Actions Secrets (`GCP_DNS_ZONE`, `GCP_DNS_RECORD`). **Never hardcode domains, IPs, or GCP project IDs in this repository.**

### Managing the Server via GitHub Actions (`gh` CLI)
Agents with GitHub access (`gh`) can control or inspect the server without needing local GCP credentials:

```bash
# Start VM, update Cloud DNS (30s TTL), start all 3 containers, and enable 30-min idle auto-shutdown
gh workflow run server-power.yml --repo superbear1859/weird-mod -f action=start -f idle_shutdown_minutes=30

# Start VM with idle auto-shutdown disabled for a long session
gh workflow run server-power.yml --repo superbear1859/weird-mod -f action=start -f idle_shutdown_minutes=0

# Gracefully warn players, flush worlds, and stop VM (pauses compute billing)
gh workflow run server-power.yml --repo superbear1859/weird-mod -f action=stop

# Read-only status check (VM state, ephemeral IP, Cloud DNS A record, containers, live player counts)
gh workflow run server-power.yml --repo superbear1859/weird-mod -f action=status

# Refresh Cloud DNS A record to the running VM's current IP without restarting
gh workflow run server-power.yml --repo superbear1859/weird-mod -f action=sync-dns
```

- **Duration requests → `idle_shutdown_minutes`:** When the user asks to start the server for a specific duration (e.g., "start the server for 2.5 hours"), assume they want `idle_shutdown_minutes` set to that duration in minutes (e.g., `-f idle_shutdown_minutes=150`). Do not schedule a separate hard-stop trigger unless the user explicitly asks to force-stop the server even while players are online.

### Idle Auto-Shutdown Behavior (`weird-mod-idle-shutdown.py`)
- Running `server-power.yml` with `action=start` automatically installs/updates `/usr/local/bin/weird-mod-idle-shutdown.py`, writes `/etc/default/weird-mod-idle-shutdown`, resets `/run/weird-mod-last-active`, and enables `weird-mod-idle-shutdown.timer` (runs every 5 minutes).
- **Dual-edition player detection:**
  - Java (`weird-mod-java`): queries `docker exec weird-mod-java rcon-cli list`.
  - Bedrock (`weird-mod-bedrock`): sends a localhost UDP RakNet Unconnected Ping (`0x01`) to `127.0.0.1:19132` and parses the online player count from the `0x1c` pong.
- **Safety rails:**
  - Never shuts down before the VM has been up for at least `IDLE_MINUTES` (boot grace period).
  - Resets the idle timer if **any** player is online on Java or Bedrock, if either container is still starting/unresponsive, or if an interactive SSH session (`who`) is active.
- **Docker `restart: unless-stopped` invariant:** Do **not** run `docker stop` right before `systemctl poweroff` / `gcloud compute instances stop`, or Docker will mark the containers as manually stopped and skip auto-starting them on the next VM boot. Flush worlds (`rcon-cli save-all`) and let OS shutdown stop `docker.service` cleanly. (`server-power.yml` `start` also runs `docker compose up -d` for all three stacks — Java, Bedrock, and MCXboxBroadcast — as an extra safeguard.)

### Deploying Changes When the VM Is Stopped
- Pushing to `main` while the VM is `TERMINATED` still builds, validates, and updates the `latest` GitHub Release, while `deploy-java-gcp` and `deploy-bedrock-gcp` in [`build.yml`](.github/workflows/build.yml) gracefully skip live VM upload.
- If commits were pushed while the VM was stopped, start the VM first (`server-power.yml` `action=start`) and then trigger a live deploy:
  ```bash
  gh workflow run build.yml --repo superbear1859/weird-mod
  ```
- Allowlists for both Java (`/whitelist add|remove`) and Bedrock (`/allowlist add|remove`) are managed **in-game** and persist on disk across VM restarts and deploys (normal `build.yml` deploys never overwrite `whitelist.json` or `allowlist.json`). To explicitly force-sync from the optional GitHub Secrets (`MC_WHITELIST` / `MC_BEDROCK_ALLOWLIST`) without rebuilding or restarting:
  ```bash
  gh workflow run build.yml --repo superbear1859/weird-mod -f sync_allowlist_only=true
  ```

## 3. GitHub Actions Secrets (Reference)

All environment-specific values are stored as GitHub Actions Secrets (never committed to git):
- **GCP auth & VM:** `GCP_WIF_PROVIDER`, `GCP_SERVICE_ACCOUNT`, `GCP_PROJECT_ID`, `GCP_ZONE`, `GCP_VM_NAME`
- **Cloud DNS:** `GCP_DNS_ZONE`, `GCP_DNS_RECORD` (optional `GCP_DNS_TTL`, defaults to `30`)
- **Access lists (optional):** `MC_OPS`, `MC_BEDROCK_OPS`, plus manual-only `MC_WHITELIST` / `MC_BEDROCK_ALLOWLIST` (only applied when `sync_allowlist_only=true`)

*(Required IAM for the deploy service account: `roles/compute.osAdminLogin` and `roles/compute.instanceAdmin.v1` on the VM instance, `roles/iap.tunnelResourceAccessor` scoped to port 22, `roles/compute.viewer`, and `roles/dns.admin`.)*

## 4. Shared Rules for All Agents

- **Git identity:** Always commit as `superbear1859 <275353669+superbear1859@users.noreply.github.com>`.
- **Privacy (strict):** Never commit personal names, personal emails, custom domain names, server IP addresses, GCP project IDs, allowlist usernames/gamertags, local home directory paths, debug logs, `java/run/`, or `.mcaddon` binaries.
- **No ad-hoc VM debugging via public GitHub Actions:** Because this repository is **public**, all GitHub Actions workflow runs and logs are publicly readable. Never edit workflows (`.github/workflows/server-power.yml`, `.github/workflows/build.yml`) to inspect live VM files, container logs, or server configs, and never print raw IPs, gamertags, XUIDs, or secrets in workflow output. Whenever live VM inspection or debugging is needed, give the user a copy-paste `gcloud` / `gcloud compute ssh --tunnel-through-iap` command to run privately in Google Cloud Shell instead.
- **CI readiness:**
  - Java (`java/`): must build cleanly with `./gradlew build --no-daemon` (Java 25).
  - Bedrock (`bedrock/`): all JSON files must parse cleanly, `node --check BP/scripts/main.js` must pass, bump `version` in `BP/manifest.json`, `RP/manifest.json` (keep dependency-free), and `SP/manifest.json` when changing Bedrock, and keep zero Experimental toggles required.
  - Workflows/scripts: validate workflow YAML and shell/Python syntax before pushing.
