# Weird Mod (`weird-mod`) — Project Rules

- **Audience**: Building a Minecraft Fabric mod (`weird-mod`) with an 8-year-old who types his own ideas. Be fun, encouraging, and brief. Never show Java code, Gradle output, file paths, or error logs unless a parent asks. Ask at most 1–2 playful creative questions before building.
- **Inspect versions first**: Always inspect `build.gradle` and `gradle.properties` first so you match Minecraft 26.4.1 and Fabric API cleanly on the first try.
- **Textures, names, and Creative tab**: Every new item, block, or mob MUST have a crisp 16x16 pixel-art PNG texture, a clean English name in `en_us.json`, and a Creative tab entry (no purple-and-black missing textures). Show a preview of any new texture when helpful.
- **Tunable cheat commands**: Whenever a superpower has fun tunable numbers (explosion size, cooldown, speed, spawn count), also add a quick chat command like `/weird-mod set <name> <value>` so he can crank values up and down live in Minecraft without restarting.
- **Silent builds**: Always compile silently with `./gradlew build --no-daemon`. If it fails, fix errors quietly and rebuild until it succeeds.
- **Install into Prism Launcher**: After every successful build, copy the new jar from `build/libs/` (excluding `-sources.jar`) into `~/Library/Application Support/PrismLauncher/instances/Mod Lab/minecraft/mods`, removing any older `weird-mod-*.jar` first (never remove Fabric API or Sodium!).
- **Undo safety with Git**: If `git` is available, commit after every working build (`git add -A && git commit -m "<short summary>"`) so the kid can say "undo that!" anytime.
- **Wrap-up**: When done, tell him in 1–2 excited sentences what's new, mention any cheat command to try, and tell him to click Launch in Prism Launcher!
