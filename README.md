# Weird Mod (Java + Bedrock)

A playful Minecraft mod and add-on by **superbear1859** featuring custom wands, cosmic weapons, wearable 3D gadgets, chaotic armor, transforming mobs, and giant mechs — built for both **Minecraft Java Edition (Fabric 26.4.1)** and **Minecraft Bedrock Edition (iPad, Switch, Windows, Realms & Dedicated Servers)**.

## Downloads

Every update to `main` automatically publishes fresh builds to the **[Latest Release](https://github.com/superbear1859/weird-mod/releases/latest)**:

- **Java Edition (Universal Client & Server `.jar`):** [`weird-mod-1.0.0.jar`](https://github.com/superbear1859/weird-mod/releases/latest/download/weird-mod-1.0.0.jar)
- **Bedrock Edition Add-On:** [`WeirdMod.mcaddon`](https://github.com/superbear1859/weird-mod/releases/latest/download/WeirdMod.mcaddon)

---

## How to Play & Install

### Option 1: Join a Weird Mod Java Server with Zero Setup (100% Vanilla Client)

Thanks to bundled **Polymer** server-side support, friends do **not** need to install any mods to join a Weird Mod multiplayer server:

1. Open the official **Minecraft Launcher** and launch plain **Minecraft 26.4.1**.
2. Go to **Multiplayer → Add Server**, enter the server address, and make sure **Server Resource Packs** is set to **Prompt** or **Enabled**.
3. Join the server and click **Yes** when prompted to download the Weird Mod resource pack.

### Option 2: Install the Java Client Mod (Full Native Visuals in Multiplayer & Singleplayer)

Installing the universal `.jar` on your client is **optional** for multiplayer and **required** for singleplayer. On a Weird Mod multiplayer server, players who install the client mod automatically get full native client rendering (**3D Weird Guy inside the `E` inventory screen**, native Weird Golem cockpit & middle-click laser beam, native Jetpack flight physics & FOV boost, native dual 3D gauntlets) while vanilla friends can still play on the exact same server at the same time.

> **Version safety:** The server verifies a registry fingerprint during login. If your client `.jar` is ever out of date (or another mod changes registry IDs), the server safely falls back to Polymer mode instead of kicking or crashing you.

#### Using the Official Minecraft Launcher
1. **Install Fabric Loader for Minecraft 26.4.1:**
   - Download and run the [Fabric Installer](https://fabricmc.net/use/installer/).
   - Choose Minecraft Version **`26.4.1`** and Loader **`0.20.1`** (or newer), keep **Create profile** checked, and click **Install**.
2. **Download the two required `.jar` files:**
   - **Fabric API** for Minecraft `26.4.1` (`0.170.0+26.4.1` or newer) from [Modrinth](https://modrinth.com/mod/fabric-api) or [CurseForge](https://www.curseforge.com/minecraft/mc-mods/fabric-api).
   - **Weird Mod:** [`weird-mod-1.0.0.jar`](https://github.com/superbear1859/weird-mod/releases/latest/download/weird-mod-1.0.0.jar) *(Polymer is already bundled inside — do not install Polymer separately).*
3. **Copy both `.jar` files into your Minecraft `mods` folder** (create the `mods` folder if it doesn't exist yet):
   - **Windows:** Press `Win + R`, enter `%appdata%\.minecraft\mods`, and press Enter.
   - **macOS:** In Finder press `Cmd + Shift + G`, enter `~/Library/Application Support/minecraft/mods`, and press Enter.
   - **Linux:** `~/.minecraft/mods`
4. **Launch Minecraft:**
   - Open the official **Minecraft Launcher**, pick the **`fabric-loader-26.4.1`** profile from the dropdown next to Play, and click **Play**.
5. **Updating later:**
   - Whenever a new version is pushed, re-download [`weird-mod-1.0.0.jar`](https://github.com/superbear1859/weird-mod/releases/latest/download/weird-mod-1.0.0.jar) and replace the old `weird-mod-*.jar` in your `mods` folder.

#### Using Modrinth App or Prism Launcher
1. Create a new **Minecraft `26.4.1`** instance with **Fabric** (`>=0.20.1`).
2. Add **Fabric API** from Modrinth inside the launcher.
3. Open the instance's `mods` folder and drop in [`weird-mod-1.0.0.jar`](https://github.com/superbear1859/weird-mod/releases/latest/download/weird-mod-1.0.0.jar).
4. Click **Play**.

### Option 3: Install on Minecraft Bedrock Edition (iPad, iOS, Android, Windows)
1. Download [`WeirdMod.mcaddon`](https://github.com/superbear1859/weird-mod/releases/latest/download/WeirdMod.mcaddon).
2. Tap or double-click the `.mcaddon` file to import it directly into Minecraft Bedrock.
3. Create or edit a world and activate **Weird Mod** in both **Behavior Packs** and **Resource Packs** (zero Experimental toggles required).

---

## Repository Layout

- [`java/`](java/) — **Minecraft Java Edition** (`26.4.1`, Fabric Loader, Fabric API, Java 25)
- [`bedrock/`](bedrock/) — **Minecraft Bedrock Edition** Add-On (`BP/`, `RP/`, `SP/`, zero Experimental toggles required)
- [`docs/SERVER_HOSTING_PLAN.md`](docs/SERVER_HOSTING_PLAN.md) — Server hosting recommendations, vanilla-client compatibility plan (Polymer + BDS), and automated GitHub Actions deployment for remote agents

## Highlights

- **Wands:** Pig Zombifier Wand, Unzombifing Wand (blue dust spray), and Sun & Moon Wand (fast sky spin)
- **Weapons & Gauntlets:** Infinity Quake Sword (ground slam shockwave + half-health Cosmic Quake Beam), Blue & Orange Nerf Gun with click-to-load Foam Darts and live LED ammo counter, wearable 3D Warden Gloves (piercing Sonic Boom), and wearable 3D Blaze Gauntlets (3x Fire Charge burst)
- **Gear & Gadgets:** Twin-Thruster Ultra-Speed Jetpack, Comic Doodle Weird Armor (chaotic powers), and 8-Glass Cloaking (right-click in inventory to toggle invisible armor or gauntlet charge particles)
- **Mobs & Mechs:** Copper-bulb **Weird Golem** (rideable mech with cockpit, iron-golem cracks, and copper repair), lava-swimming transforming **Hyper Creeper**, Fiery Gunpowder, and **Fire TNT**
- **Character:** **The Weird Guy** inspired by [weird-guy-comics](https://superbear1859.github.io/weird-guy-comics/) (`/weird-mod skin weird-guy|normal`, `/weird-mod face auto|resting|excited`)
- **Live Chat Tuning:** `/weird-mod set <option> <value>` (Java) and `/weirdmod` (Bedrock)

## Building Locally

### Java Edition (`java/`)
Requires **Java 25**.

```bash
cd java
./gradlew build --no-daemon
```

The compiled universal mod jar is output to `java/build/libs/`.

### Bedrock Edition (`bedrock/`)
Validate JSON/JS and package into a `.mcaddon`:

```bash
cd bedrock
node --check BP/scripts/main.js
zip -r -X WeirdMod.mcaddon BP RP SP -x "*.DS_Store"
```

## Server Hosting & Remote-Agent Auto-Deploy

See [`docs/SERVER_HOSTING_PLAN.md`](docs/SERVER_HOSTING_PLAN.md) for:
- Recommended hosting providers with **Java 25 + Fabric 26.4.1 + API auto-deploy**
- How to let **plain vanilla Minecraft players** connect without installing mods
- How to connect **GitHub Actions** (`.github/workflows/build.yml`) so pushes from a remote agent automatically update and restart the live server

## License

CC0-1.0 (see [`java/LICENSE`](java/LICENSE)).
