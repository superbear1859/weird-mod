# Weird Mod (Java + Bedrock)

A playful Minecraft mod and add-on by **superbear1859** featuring custom wands, cosmic weapons, wearable 3D gadgets, chaotic armor, transforming mobs, and giant mechs — built for both **Minecraft Java Edition (Fabric 26.4.1)** and **Minecraft Bedrock Edition (iPad, Switch, Windows, Realms & Dedicated Servers)**.

## Repository Layout

- [`java/`](java/) — **Minecraft Java Edition** (`26.4.1`, Fabric Loader, Fabric API, Java 25)
- [`bedrock/`](bedrock/) — **Minecraft Bedrock Edition** Add-On (`BP/`, `RP/`, `SP/`, zero Experimental toggles required)
- [`docs/SERVER_HOSTING_PLAN.md`](docs/SERVER_HOSTING_PLAN.md) — Server hosting recommendations, vanilla-client compatibility plan (Polymer + BDS), and automated GitHub Actions deployment for remote agents

## Highlights

- **Wands:** Pig Zombifier Wand, Unzombifing Wand (blue dust spray), and Sun & Moon Wand (fast sky spin)
- **Weapons & Gauntlets:** Infinity Quake Sword (ground slam shockwave + half-health Cosmic Quake Beam), Blue & Orange Nerf Gun with click-to-load Foam Darts and live LED ammo counter, wearable 3D Warden Gloves (piercing Sonic Boom), and wearable 3D Blaze Gauntlets (3x Fire Charge burst)
- **Gear & Gadgets:** Twin-Thruster Ultra-Speed Jetpack, Comic Doodle Weird Armor (chaotic powers), and 8-Glass Cloaking (right-click in inventory to toggle invisible armor or gauntlet charge particles)
- **Mobs & Mechs:** Copper-bulb **Weird Golem** (rideable mech with cockpit, iron-golem cracks, and copper repair), lava-swimming transforming **Hyper Creeper**, Fiery Gunpowder, and **Fire TNT**
- **Character:** **The Weird Guy** inspired by [weird-guy-comics](https://superbear1859.github.io/weird-guy-comics/)
- **Live Chat Tuning:** `/weird-mod set <option> <value>` (Java) and `/weirdmod` (Bedrock)

## Building Locally

### Java Edition (`java/`)
Requires **Java 25**.

```bash
cd java
./gradlew build --no-daemon
```

The compiled mod jar is output to `java/build/libs/`.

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
- How to connect **GitHub Actions** (`.github/workflows/deploy-server.yml`) so pushes from a remote agent automatically update and restart the live server

## License

CC0-1.0 (see [`java/LICENSE`](java/LICENSE)).
