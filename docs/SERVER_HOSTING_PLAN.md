# Weird Mod — Server Hosting & Remote-Agent Auto-Deploy Plan

## Goals

1. **Vanilla Minecraft clients can join** — friends connect from normal Minecraft with **no manual mod installation**.
2. **Easy managed server hosting** — reliable, affordable, always online, no port forwarding or home computer left running.
3. **GitHub → Live Server auto-deploy** — a remote coding agent (or local commit) merges a change to `main` on `superbear1859/weird-mod`, and **GitHub Actions automatically builds, uploads, and restarts the server** in ~60 seconds.

---

## 1. Recommended Hosting Sites

To support **automatic GitHub Actions deployment** AND **Java 25 + Fabric 26.4.1**, the host MUST provide:
- **Custom `.jar` upload** (not locked to a fixed mod list)
- **Java 25** runtime selector (required by Minecraft 26.4.1)
- **Pterodactyl Client API** (`ptlc_...` key) and/or **SFTP** so GitHub Actions can upload new jars and restart the server automatically

### Top Recommendations

| Rank | Host | Approx. Cost (4 GB) | Best For | GitHub Auto-Deploy |
| :--- | :--- | :--- | :--- | :--- |
| **#1 (Best Value & Easiest)** | **[PebbleHost](https://pebblehost.com/)** (Budget or Premium) | ~$4–$9/mo | Small family/friends server (2–10 players), super easy panel | Native **Pterodactyl Client API + SFTP**, supports **Java 25**, **Fabric 26.4.1**, and **Bedrock Dedicated Server** |
| **#2 (Best Performance)** | **[Bloom.host](https://bloom.host/)** (Essentials 4 GB) | ~$8–$10/mo | High-chaos worlds (lots of Fire TNT, Hyper Creepers, Weird Golem mechs) | Native **Pterodactyl (DuckPanel) API + SFTP**, dedicated Ryzen threads, **Java 25 + Fabric 26.4.1** |
| **#3 (DIY Java + Bedrock on 1 Box)** | **[Hetzner Cloud](https://www.hetzner.com/cloud)** (4 GB VPS) | ~$5–$7/mo | Running **both** Java Fabric 26.4.1 AND Bedrock Dedicated Server on one machine using Docker (`itzg/minecraft-server` + `itzg/minecraft-bedrock-server`) | GitHub Actions deploys over **SSH + `docker compose restart`** |

> **Why not Aternos or Minehut?**
> - **Aternos** is free, but it does **not** allow custom `.jar` uploads from GitHub Actions or SFTP, and servers auto-sleep.
> - **Minehut** is geared toward Spigot/Paper plugins rather than custom Fabric 26.4.1 + Polymer jars.
>
> **Bottom-line pick:** Start with **PebbleHost (4 GB)** for the easiest setup under $5–$9/mo, or **Bloom.host (4 GB)** if you want extra CPU headroom for massive Fire TNT and mech battles. Both work out of the box with `.github/workflows/deploy-server.yml` in this repo!

---

## 2. Letting Vanilla Minecraft Players Connect

### Path A — Java Edition Vanilla Clients (`Fabric 26.4.1` + `Polymer 0.19.1+26.4.1`)

`java/` now includes full **Polymer (`0.19.1+26.4.1`)** + **Polymer AutoHost** support bundled directly inside `weird-mod-*.jar` (Jar-in-Jar), while automatically preserving native modded 3D rendering and controls in local singleplayer (`Mod Lab` / Prism Launcher):

1. **Polymer** translates all custom items, `Fire TNT`, entities, and recipes on the server into vanilla Minecraft 26.4.1 packets so plain vanilla Java clients never hit a registry-mismatch disconnect.
2. **Polymer AutoHost** automatically builds and serves a **Server Resource Pack** over the main Minecraft server port (zero-config on fresh dedicated servers via `config/polymer/auto-host.json`) — vanilla friends click **"Yes"** once and see all custom pixel-art textures, 3D models, armor layers, and Nerf Gun live ammo screens!
3. **Server mod list** (installed once on the hosting panel in `/mods/`):
   - `fabric-api` (26.4.1)
   - `weird-mod-*.jar` (bundles `polymer-bundled` `0.19.1+26.4.1` inside via Jar-in-Jar and auto-deploys via GitHub Actions on every push to `main`!)
   - *(Optional)* `lithium` / `ferritecore` for smoother explosions & entity AI.

#### Feature Mapping for Vanilla Java Clients

| Feature | Vanilla Server-Side Behavior (Polymer) |
| :--- | :--- |
| Pig Zombifier Wand, Unzombifing Wand, Sun & Moon Wand | **100% identical** — custom pixel-art item textures + server-side particles, lightning, and sky spin |
| Infinity Quake Sword (+ Cosmic Quake Beam) | **100% identical** — custom sword texture, 5x5 ground shockwave, half-health beam |
| Nerf Gun & Foam Darts | **100% identical** — custom texture with 0–99+ live LED ammo screen via `custom_model_data`, hold-right-click rapid fire, projectile darts + foam dust trails |
| Warden Gloves & Blaze Gauntlets (+ Glass Particle Toggle) | **100% identical gameplay** — custom textures, hold-right-click bow-pose charging + Sonic Boom / 3x Fire Charge burst |
| Fire TNT & Fiery Gunpowder | **100% identical** — custom Polymer textured block (`PolymerTexturedBlock`), primed Fire TNT block display, and bouncing fireball storm |
| Weird Armor & 8-Glass Invisible Armor Toggle | **100% identical** — custom Weird Armor layers + packet-level invisible armor (`weird-mod:invisible` equipment asset) & Glass Cloak lore on both Weird and vanilla armor |
| `/weird-mod set <option> <value>`, **Weird Mod Catalog**, `/weird`, `/items` & `/polymer creative` | **100% identical** — live tuning for all players, auto-given right-click **Weird Mod Catalog** + clickable `[Open Weird Mod Items]` chat button on Creative join, plus `/weird`, `/items`, and `/polymer creative` |
| **Jetpack** | **Vanilla-adapted:** Server-driven flight physics via `ServerPlayer.getLastClientInput()` (**Hold SPACE** to fly, **Hold CTRL** for HYPER-TURBO, smooth hover-brake landing) + twin-thruster chestplate armor texture |
| **Weird Golem Mech** | **Vanilla-adapted:** Polymer-disguised Iron Golem + Virtual Entity Copper Bulb shoulders, Lightning Rod antenna, and reactive Weird Guy face; server-authoritative **WASD + Space** driving, **Hold CTRL / press F / right-click** for infinite Copper Laser beams, and empty-hand left-click mech punch |
| **Hyper Creeper** | **Vanilla-adapted:** Polymer-disguised Creeper + Virtual Entity magma crest, pop-out glowing fire sword & shield, Nether lava swimming, 2-hit charge aura, and Fiery Gunpowder drops |
| **The Weird Guy** | **Vanilla-adapted:** Craftable & wearable 3D **Weird Guy Mask** (`weird-mod:weird_guy_mask`, or `/weird-mod mask`) — right-click to wear, sneak + right-click to toggle Resting / Excited expression |

> **Note about MCreator mods:** MCreator mods require every player to install the mod locally and cannot be joined by vanilla clients. Keeping the server strictly **Fabric + Polymer** ensures vanilla friends can always join.

### Path B — Bedrock Edition Vanilla Clients (Works Today!)

If your friends play on **iPad, iPhone, Windows Bedrock, or consoles**, **Bedrock Dedicated Server (BDS)** natively supports `bedrock/BP` and `bedrock/RP`:
- Vanilla Bedrock clients **automatically download** the Behavior Pack and Resource Pack the moment they join — zero mods and zero Experimental toggles!
- PebbleHost, Bloom.host, and Docker (`itzg/minecraft-bedrock-server`) all host Bedrock Dedicated Server cleanly.

---

## 3. Remote-Agent → GitHub → Live Server CI/CD Pipeline

```
┌───────────────────────────┐
│   Remote Coding Agent     │  Edits java/ or bedrock/ on a branch & opens PR
└─────────────┬─────────────┘
              ▼
┌───────────────────────────┐
│  GitHub Actions: build.yml│  Compiles Java 25 jar + validates Bedrock JSON/JS
└─────────────┬─────────────┘
              ▼  (Merge to main)
┌───────────────────────────┐
│ GitHub Actions:           │  1. Builds weird-mod-<version>.jar
│ deploy-server.yml         │  2. Deletes old weird-mod-*.jar via Pterodactyl API
│                           │  3. Uploads new jar to /mods/
│                           │  4. Sends server RESTART signal
└─────────────┬─────────────┘
              ▼  (~60 seconds)
┌───────────────────────────┐
│ Hosted Fabric 26.4.1 Server │  Live! Vanilla friends reconnect & play new update
└───────────────────────────┘
```

### One-Time Host Setup (5 Minutes)

1. **Create a Fabric 26.4.1 server** on **PebbleHost** (or **Bloom.host**):
   - Set **Java Version** to **Java 25**.
   - Set **Server Type** to **Fabric** for Minecraft **26.4.1**.
   - Upload **Fabric API (26.4.1)** into `/mods/` (`polymer-bundled` is already Jar-in-Jar inside `weird-mod-*.jar`, and `config/polymer/auto-host.json` auto-enables on first dedicated server boot!).
2. **Generate a Pterodactyl Client API Key:**
   - In the host panel, click your **Account Profile → API Credentials → Create New Key** (`ptlc_...`).
   - Copy your **Panel URL** (e.g., `https://panel.pebblehost.com` or `https://mc.bloom.host`) and your **Server ID** (the 8-character ID in `/server/<id>`).
3. **Add 3 Repository Secrets on GitHub** (`Settings → Secrets and variables → Actions`):
   - `PTERODACTYL_PANEL_URL` — e.g. `https://panel.pebblehost.com`
   - `PTERODACTYL_API_KEY` — your `ptlc_...` token
   - `PTERODACTYL_SERVER_ID` — your server's 8-character ID
   - *(Optional for Bedrock)* `BEDROCK_PTERODACTYL_SERVER_ID` — if you also host a Bedrock Dedicated Server on the same panel
4. **Test it:** Go to **GitHub → Actions → Deploy Server → Run workflow** (or merge any PR to `main`). Within ~60 seconds the server updates and restarts automatically!

### Alternative: Temporary Google Cloud (GCP) Setup (Keyless WIF + IAP, Port 22 Closed)

For short-term hosting (a few days to a week, billed per second with pause/resume):

1. Open **Google Cloud Shell** and run [`server/gcp/setup-java.sh`](../server/gcp/setup-java.sh):
   ```bash
   git clone https://github.com/superbear1859/weird-mod.git
   cd weird-mod
   bash server/gcp/setup-java.sh
   ```
   This provisions a Workload Identity Pool locked to `superbear1859/weird-mod` (`main`), blocks public port `22` (IAP-only SSH), opens TCP `25565` (Minecraft + Polymer AutoHost), creates a Standard-Tier ephemeral-IP VM with OS Login and no attached GCP service account, and starts Docker (`itzg/minecraft-server:java25`, Fabric 26.4.1, Fabric API, allowlist + `allow-flight` enabled).
2. Add the 5 printed GitHub Actions Secrets (`GCP_WIF_PROVIDER`, `GCP_SERVICE_ACCOUNT`, `GCP_PROJECT_ID`, `GCP_ZONE`, `GCP_VM_NAME`) and trigger **Deploy to Hosted Minecraft Server** — the `deploy-java-gcp` job builds the jar and deploys over IAP automatically (and skips gracefully if the VM is stopped).
3. When finished, run `bash server/gcp/teardown-java.sh` to delete all billable resources.

---

## 4. Phased Implementation Roadmap

- **Phase 1 (Complete):** Combined `superbear1859/weird-mod` monorepo (`java/` + `bedrock/`), CI build workflow (`.github/workflows/build.yml`), and Pterodactyl auto-deploy workflow (`.github/workflows/deploy-server.yml`).
- **Phase 2 (Complete — Vanilla Java Support):** Added **Polymer (`0.19.1+26.4.1`)** + **Polymer AutoHost** directly into `java/` (Jar-in-Jar) while preserving native modded singleplayer rendering/controls:
  - [x] Add Polymer dependency + AutoHost resource pack setup in Gradle
  - [x] Implement `PolymerItem` / `PolymerBlock` / `PolymerEntity` wrappers for all Weird Mod items, Fire TNT, Weird Golem, and Hyper Creeper
  - [x] Add vanilla-friendly Jetpack flight controls, Weird Golem Mech controls, and Weird Guy wearable 3D mask
  - [x] Verify local dedicated server boot (`./gradlew runServer`), AutoHost resource pack generation, and zero non-Polymer registry leaks *(join live from a vanilla 26.4.1 client once hosted in Phase 3)*
- **Phase 3 (Next — Go Live):** Provision a Java 25 + Fabric 26.4.1 host, add the 3 GitHub Secrets, and trigger `deploy-server.yml`.
- **Phase 4 (Remote Agent Workflow):** Point a remote agent at `superbear1859/weird-mod` — every merged feature automatically compiles, deploys, and restarts the server!
