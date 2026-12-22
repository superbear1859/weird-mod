# Weird Mod — Server Hosting & Remote-Agent Auto-Deploy Plan

## Goals

1. **Vanilla Minecraft clients can join** — friends connect from normal Minecraft with **no manual mod installation**.
2. **Easy managed server hosting** — reliable, affordable, always online, no port forwarding or home computer left running.
3. **GitHub → Live Server auto-deploy** — a remote coding agent (or local commit) merges a change to `main` on `superbear1859/weird-mod`, and **GitHub Actions automatically builds, uploads, and restarts the server** in ~60 seconds.

---

## 1. Recommended Hosting Sites

To support **automatic GitHub Actions deployment** AND **Java 25 + Fabric 26.3**, the host MUST provide:
- **Custom `.jar` upload** (not locked to a fixed mod list)
- **Java 25** runtime selector (required by Minecraft 26.3)
- **Pterodactyl Client API** (`ptlc_...` key) and/or **SFTP** so GitHub Actions can upload new jars and restart the server automatically

### Top Recommendations

| Rank | Host | Approx. Cost (4 GB) | Best For | GitHub Auto-Deploy |
| :--- | :--- | :--- | :--- | :--- |
| **#1 (Best Value & Easiest)** | **[PebbleHost](https://pebblehost.com/)** (Budget or Premium) | ~$4–$9/mo | Small family/friends server (2–10 players), super easy panel | Native **Pterodactyl Client API + SFTP**, supports **Java 25**, **Fabric 26.3**, and **Bedrock Dedicated Server** |
| **#2 (Best Performance)** | **[Bloom.host](https://bloom.host/)** (Essentials 4 GB) | ~$8–$10/mo | High-chaos worlds (lots of Fire TNT, Hyper Creepers, Weird Golem mechs) | Native **Pterodactyl (DuckPanel) API + SFTP**, dedicated Ryzen threads, **Java 25 + Fabric 26.3** |
| **#3 (DIY Java + Bedrock on 1 Box)** | **[Hetzner Cloud](https://www.hetzner.com/cloud)** (4 GB VPS) | ~$5–$7/mo | Running **both** Java Fabric 26.3 AND Bedrock Dedicated Server on one machine using Docker (`itzg/minecraft-server` + `itzg/minecraft-bedrock-server`) | GitHub Actions deploys over **SSH + `docker compose restart`** |

> **Why not Aternos or Minehut?**
> - **Aternos** is free, but it does **not** allow custom `.jar` uploads from GitHub Actions or SFTP, and servers auto-sleep.
> - **Minehut** is geared toward Spigot/Paper plugins rather than custom Fabric 26.3 + Polymer jars.
>
> **Bottom-line pick:** Start with **PebbleHost (4 GB)** for the easiest setup under $5–$9/mo, or **Bloom.host (4 GB)** if you want extra CPU headroom for massive Fire TNT and mech battles. Both work out of the box with `.github/workflows/deploy-server.yml` in this repo!

---

## 2. Letting Vanilla Minecraft Players Connect

### Path A — Java Edition Vanilla Clients (`Fabric 26.3` + `Polymer 0.18.x+26.3`)

Right now, `java/` is a standard client+server Fabric 26.3 mod (modded clients required). To let **plain vanilla Java 26.3 players** connect with zero mods installed, we convert/add a **Server-Side Edition using [Polymer](https://modrinth.com/mod/polymer/versions)** (`0.18.x+26.3`):

1. **Polymer** translates custom items, blocks, and entities on the server into vanilla Minecraft packets so vanilla clients never get a "mismatched registry" disconnect.
2. **Polymer AutoHost** automatically builds and serves a **Server Resource Pack** containing Weird Mod's custom pixel-art textures when a player connects — vanilla friends click **"Yes"** once and see the custom textures!
3. **Server mod list** (installed once on the hosting panel in `/mods/`):
   - `fabric-api` (26.3)
   - `polymer-bundled` (`0.18.x+26.3`)
   - `weird-mod-*.jar` (auto-deployed by GitHub Actions on every push to `main`!)
   - *(Optional)* `lithium` / `ferritecore` for smoother explosions & entity AI.

#### Feature Mapping for Vanilla Java Clients

| Feature | Vanilla Server-Side Behavior (Polymer) |
| :--- | :--- |
| Pig Zombifier Wand, Unzombifing Wand, Sun & Moon Wand | **100% identical** — custom pixel-art item textures + server-side particles, lightning, and sky spin |
| Infinity Quake Sword (+ Cosmic Quake Beam) | **100% identical** — custom sword texture, 5x5 ground shockwave, half-health beam |
| Nerf Gun & Foam Darts | **100% identical** — custom texture, click-to-load ammo count in actionbar/item name, projectile darts |
| Warden Gloves & Blaze Gauntlets (+ Glass Particle Toggle) | **100% identical gameplay** — custom textures, charge-up particles + Sonic Boom / 3x Fire Charge burst (held in hand rather than custom 3D arm sleeves on vanilla clients) |
| Fire TNT & Fiery Gunpowder | **100% identical** — custom Polymer block/item textures + bouncing fireball storm |
| Weird Armor & 8-Glass Invisible Armor Toggle | **100% identical** — server-side armor effects + packet-level invisible armor toggle |
| `/weird-mod set <option> <value>` commands | **100% identical** — live tuning for all players without restarting |
| **Jetpack** | **Vanilla-adapted:** Server-side velocity flight triggered by Sneak/Jump or Elytra boost (no client flight mixin needed) |
| **Weird Golem Mech** | **Vanilla-adapted:** Polymer-disguised Iron Golem + Item Display visual parts; pilot rides and fires beams via right-click/sneak instead of middle-click |
| **Hyper Creeper** | **Vanilla-adapted:** Polymer-disguised Creeper / display-entity limbs with Nether lava swimming, 2-hit charge, and Fiery Gunpowder drops |
| **The Weird Guy** | **Vanilla-adapted:** Wearable **Weird Guy Mask** helmet item (custom resource-pack model) instead of replacing player body geometry |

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
│ Hosted Fabric 26.3 Server │  Live! Vanilla friends reconnect & play new update
└───────────────────────────┘
```

### One-Time Host Setup (5 Minutes)

1. **Create a Fabric 26.3 server** on **PebbleHost** (or **Bloom.host**):
   - Set **Java Version** to **Java 25**.
   - Set **Server Type** to **Fabric** for Minecraft **26.3**.
   - Upload **Fabric API (26.3)** (and **Polymer `0.18.x+26.3`** once Phase 2 is merged) into `/mods/`.
2. **Generate a Pterodactyl Client API Key:**
   - In the host panel, click your **Account Profile → API Credentials → Create New Key** (`ptlc_...`).
   - Copy your **Panel URL** (e.g., `https://panel.pebblehost.com` or `https://mc.bloom.host`) and your **Server ID** (the 8-character ID in `/server/<id>`).
3. **Add 3 Repository Secrets on GitHub** (`Settings → Secrets and variables → Actions`):
   - `PTERODACTYL_PANEL_URL` — e.g. `https://panel.pebblehost.com`
   - `PTERODACTYL_API_KEY` — your `ptlc_...` token
   - `PTERODACTYL_SERVER_ID` — your server's 8-character ID
   - *(Optional for Bedrock)* `BEDROCK_PTERODACTYL_SERVER_ID` — if you also host a Bedrock Dedicated Server on the same panel
4. **Test it:** Go to **GitHub → Actions → Deploy Server → Run workflow** (or merge any PR to `main`). Within ~60 seconds the server updates and restarts automatically!

---

## 4. Phased Implementation Roadmap

- **Phase 1 (Complete):** Combined `superbear1859/weird-mod` monorepo (`java/` + `bedrock/`), CI build workflow (`.github/workflows/build.yml`), and Pterodactyl auto-deploy workflow (`.github/workflows/deploy-server.yml`).
- **Phase 2 (Next — Vanilla Java Support):** Add **Polymer (`0.18.x+26.3`)** + **Polymer AutoHost** to `java/` (or a `java-server/` Polymer module) so plain vanilla Java 26.3 clients can join without installing any mods:
  - [ ] Add Polymer dependency + AutoHost resource pack setup in Gradle
  - [ ] Implement `PolymerItem` / `PolymerBlock` / `PolymerEntity` wrappers for all Weird Mod items, Fire TNT, Weird Golem, and Hyper Creeper
  - [ ] Add vanilla-friendly Jetpack flight controls and Weird Guy wearable mask
  - [ ] Verify local dedicated server boot (`./gradlew runServer`) and join from a 100% vanilla Minecraft 26.3 client
- **Phase 3 (Go Live):** Provision PebbleHost or Bloom.host (Fabric 26.3 + Java 25), add the 3 GitHub Secrets, and trigger `deploy-server.yml`.
- **Phase 4 (Remote Agent Workflow):** Point a remote agent at `superbear1859/weird-mod` — every merged feature automatically compiles, deploys, and restarts the server!
