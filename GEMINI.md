# Weird Mod Monorepo — Agent Rules

This repository contains both editions of **Weird Mod** (`superbear1859`):

- **Java Edition (Fabric 26.4.1):** Follow [`java/GEMINI.md`](java/GEMINI.md) when editing anything inside `java/`.
- **Bedrock Edition (Add-On):** Follow [`bedrock/GEMINI.md`](bedrock/GEMINI.md) when editing anything inside `bedrock/`.
- **Server Hosting & Vanilla-Client Roadmap:** See [`docs/SERVER_HOSTING_PLAN.md`](docs/SERVER_HOSTING_PLAN.md) for the Polymer server-side vanilla-client plan and automated GitHub Actions deployment workflow.
- **On-Demand Server Power, Cloud DNS & Auto-Shutdown:** See [`AGENTS.md`](AGENTS.md) for operating the GCP VM (`server-power.yml`), delegated Cloud DNS updates, and the idle auto-shutdown monitor.

## Shared Repository Rules

- **Git identity:** Always commit as `superbear1859 <275353669+superbear1859@users.noreply.github.com>`.
- **Privacy:** Never commit personal names, personal emails, local home directory paths, debug logs, or `.mcaddon` binaries.
- **CI readiness:** Keep `java/` building cleanly with `./gradlew build --no-daemon` (Java 25) and `bedrock/` passing JSON and `node --check BP/scripts/main.js` validation so GitHub Actions (`.github/workflows/build.yml`) stays green.
