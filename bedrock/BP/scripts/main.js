import {
  ButtonState,
  CommandPermissionLevel,
  CustomCommandParamType,
  CustomCommandStatus,
  Difficulty,
  EntityComponentTypes,
  EntityDamageCause,
  EquipmentSlot,
  GameMode,
  InputButton,
  ItemStack,
  MolangVariableMap,
  Player,
  system,
  world,
} from "@minecraft/server";

// ---------------------------------------------------------------------------
// Live Tunable Configuration (mirrors Java WandConfig)
// ---------------------------------------------------------------------------
const CONFIG_DEFS = {
  range: { default: 32.0, min: 4.0, max: 128.0, isInt: false, color: "§a", label: "Wand beam range", unit: " blocks" },
  cooldown: { default: 10, min: 0, max: 200, isInt: true, color: "§a", label: "Wand cooldown", unit: " ticks" },
  radius: { default: 0.0, min: 0.0, max: 32.0, isInt: false, color: "§a", label: "Wand splash radius", unit: " blocks" },
  sparkles: { default: 35, min: 5, max: 200, isInt: true, color: "§a", label: "Wand sparkles", unit: "" },
  dust_range: { default: 16.0, min: 4.0, max: 64.0, isInt: false, color: "§b", label: "Blue dust spray range", unit: " blocks" },
  dust_width: { default: 2.8, min: 0.8, max: 16.0, isInt: false, color: "§b", label: "Blue dust spray width", unit: " blocks" },
  dust_cooldown: { default: 6, min: 0, max: 200, isInt: true, color: "§b", label: "Unzombifing Wand cooldown", unit: " ticks" },
  quake_size: { default: 5.0, min: 3.0, max: 25.0, isInt: false, color: "§d", label: "Infinity Quake shockwave size", unit: " blocks" },
  quake_cooldown: { default: 16, min: 0, max: 200, isInt: true, color: "§d", label: "Infinity Quake Sword cooldown", unit: " ticks" },
  quake_beam_range: { default: 40.0, min: 8.0, max: 128.0, isInt: false, color: "§d", label: "Infinity Quake beam range", unit: " blocks" },
  weird_cooldown: { default: 20, min: 0, max: 200, isInt: true, color: "§6", label: "Weird Armor cooldown", unit: " ticks" },
  weird_power: { default: 1.0, min: 0.5, max: 5.0, isInt: false, color: "§6", label: "Weird Armor power", unit: "x" },
  golem_power: { default: 1.0, min: 0.5, max: 5.0, isInt: false, color: "§6", label: "Weird Golem chaos power", unit: "x" },
  golem_speed: { default: 1.0, min: 0.5, max: 3.0, isInt: false, color: "§6", label: "Weird Golem speed", unit: "x" },
  golem_health: { default: 120.0, min: 20.0, max: 1000.0, isInt: false, color: "§6", label: "Weird Golem max health", unit: "" },
  golem_laser_cooldown: { default: 0, min: 0, max: 100, isInt: true, color: "§6", label: "Weird Golem laser cooldown", unit: " ticks" },
  golem_laser_range: { default: 128.0, min: 16.0, max: 256.0, isInt: false, color: "§6", label: "Weird Golem laser range", unit: " blocks" },
  nerf_cooldown: { default: 3, min: 1, max: 40, isInt: true, color: "§b", label: "Nerf Gun rapid-fire cooldown", unit: " ticks" },
  nerf_speed: { default: 2.6, min: 0.5, max: 6.0, isInt: false, color: "§b", label: "Nerf Gun dart speed", unit: "" },
  nerf_damage: { default: 4.0, min: 0.0, max: 100.0, isInt: false, color: "§6", label: "Nerf Gun dart damage", unit: "" },
  nerf_knockback: { default: 0.7, min: 0.0, max: 5.0, isInt: false, color: "§6", label: "Nerf Gun foam knockback", unit: "x" },
  nerf_ammo_max: { default: 0, min: 0, max: 9999, isInt: true, color: "§b", label: "Nerf Gun max darts (0 = infinite)", unit: "" },
  stamp_scale: { default: 1, min: 1, max: 4, isInt: true, color: "§6", label: "Nerf Gun stamp size", unit: "x" },
  hyper_charge_hits: { default: 2, min: 1, max: 20, isInt: true, color: "§c", label: "Hyper Creeper charge hits", unit: "" },
  hyper_power: { default: 4.0, min: 1.0, max: 12.0, isInt: false, color: "§c", label: "Hyper Creeper boom power", unit: "" },
  hyper_speed: { default: 1.0, min: 0.5, max: 3.0, isInt: false, color: "§c", label: "Hyper Creeper speed", unit: "x" },
  hyper_damage: { default: 7.0, min: 1.0, max: 50.0, isInt: false, color: "§c", label: "Hyper Creeper damage", unit: "" },
  hyper_health: { default: 80.0, min: 10.0, max: 500.0, isInt: false, color: "§c", label: "Hyper Creeper max health", unit: "" },
  warden_damage: { default: 24.0, min: 2.0, max: 200.0, isInt: false, color: "§3", label: "Warden Gloves damage", unit: "" },
  warden_range: { default: 32.0, min: 8.0, max: 128.0, isInt: false, color: "§3", label: "Warden Gloves range", unit: " blocks" },
  warden_charge_ticks: { default: 24, min: 1, max: 100, isInt: true, color: "§3", label: "Warden Gloves charge time", unit: " ticks" },
  warden_cooldown: { default: 25, min: 0, max: 200, isInt: true, color: "§3", label: "Warden Gloves cooldown", unit: " ticks" },
  warden_knockback: { default: 2.5, min: 0.0, max: 10.0, isInt: false, color: "§3", label: "Warden Gloves knockback", unit: "x" },
  jetpack_speed: { default: 2.6, min: 0.5, max: 8.0, isInt: false, color: "§6", label: "Jetpack speed", unit: "" },
  jetpack_turbo: { default: 1.8, min: 1.0, max: 4.0, isInt: false, color: "§b", label: "Jetpack turbo boost", unit: "x" },
  jetpack_climb: { default: 0.95, min: 0.2, max: 4.0, isInt: false, color: "§6", label: "Jetpack climb speed", unit: "" },
  jetpack_turbo_delay: { default: 14, min: 0, max: 100, isInt: true, color: "§b", label: "Jetpack auto-turbo delay", unit: " ticks" },
  sky_spin_ticks: { default: 40, min: 1, max: 200, isInt: true, color: "§6", label: "Sun & Moon spin time", unit: " ticks" },
  sun_blast_radius: { default: 18.0, min: 0.0, max: 64.0, isInt: false, color: "§6", label: "Sun blast radius", unit: " blocks" },
  night_vision_seconds: { default: 60, min: 0, max: 600, isInt: true, color: "§b", label: "Moon Night Vision", unit: "s" },
  time_wand_cooldown: { default: 20, min: 0, max: 200, isInt: true, color: "§d", label: "Sun & Moon Wand cooldown", unit: " ticks" },
  fire_tnt_power: { default: 5.5, min: 1.0, max: 16.0, isInt: false, color: "§c", label: "Fire TNT boom power", unit: "" },
  fire_tnt_fireballs: { default: 12, min: 0, max: 40, isInt: true, color: "§6", label: "Fire TNT fireballs", unit: "" },
  fire_tnt_fuse: { default: 80, min: 5, max: 200, isInt: true, color: "§c", label: "Fire TNT fuse time", unit: " ticks" },
  blaze_burst_count: { default: 3, min: 1, max: 20, isInt: true, color: "§6", label: "Blaze Gauntlets volley count", unit: "" },
  blaze_speed: { default: 1.6, min: 0.5, max: 5.0, isInt: false, color: "§6", label: "Blaze Gauntlets fireball speed", unit: "" },
  blaze_charge_ticks: { default: 24, min: 1, max: 100, isInt: true, color: "§6", label: "Blaze Gauntlets charge time", unit: " ticks" },
  blaze_cooldown: { default: 16, min: 0, max: 200, isInt: true, color: "§6", label: "Blaze Gauntlets cooldown", unit: " ticks" },
  knockback_stick_power: { default: 10000, min: 1, max: 100000, isInt: true, color: "§b", label: "Knockback Stick power", unit: "" },
};

const SETTING_KEYS = Object.keys(CONFIG_DEFS);
let configLoaded = false;
const configCache = {};

function clamp(v, min, max) {
  return Math.max(min, Math.min(max, v));
}

function ensureConfigLoaded() {
  if (configLoaded) return;
  configLoaded = true;
  for (const key of SETTING_KEYS) {
    const def = CONFIG_DEFS[key];
    let val = def.default;
    try {
      const saved = world.getDynamicProperty(`weird_mod:cfg_${key}`);
      if (typeof saved === "number" && Number.isFinite(saved)) {
        val = clamp(def.isInt ? Math.round(saved) : saved, def.min, def.max);
      }
    } catch {
      val = def.default;
    }
    configCache[key] = val;
  }
}

function getConfig(key) {
  ensureConfigLoaded();
  return configCache[key] ?? CONFIG_DEFS[key].default;
}

function setConfig(key, rawValue) {
  ensureConfigLoaded();
  const def = CONFIG_DEFS[key];
  const val = clamp(def.isInt ? Math.round(rawValue) : Math.round(rawValue * 100) / 100, def.min, def.max);
  configCache[key] = val;
  system.run(() => {
    try {
      world.setDynamicProperty(`weird_mod:cfg_${key}`, val);
    } catch {}
  });
  return val;
}

function resetConfig() {
  ensureConfigLoaded();
  for (const key of SETTING_KEYS) {
    configCache[key] = CONFIG_DEFS[key].default;
  }
  system.run(() => {
    for (const key of SETTING_KEYS) {
      try {
        world.setDynamicProperty(`weird_mod:cfg_${key}`, CONFIG_DEFS[key].default);
      } catch {}
    }
  });
}

// ---------------------------------------------------------------------------
// Constants & Shared Helpers
// ---------------------------------------------------------------------------
const WEIRD_ARMOR_IDS = new Set([
  "weird_mod:weird_helmet",
  "weird_mod:weird_chestplate",
  "weird_mod:weird_leggings",
  "weird_mod:weird_boots",
  "weird_mod:invisible_weird_helmet",
  "weird_mod:invisible_weird_chestplate",
  "weird_mod:invisible_weird_leggings",
  "weird_mod:invisible_weird_boots",
  "weird_mod:weird_guy_head",
]);

const COPPER_BULB_IDS = new Set([
  "minecraft:copper_bulb",
  "minecraft:exposed_copper_bulb",
  "minecraft:weathered_copper_bulb",
  "minecraft:oxidized_copper_bulb",
  "minecraft:waxed_copper_bulb",
  "minecraft:waxed_exposed_copper_bulb",
  "minecraft:waxed_weathered_copper_bulb",
  "minecraft:waxed_oxidized_copper_bulb",
]);

const WEIRD_GOLEM_HEAD_IDS = new Set([
  "minecraft:carved_pumpkin",
  "minecraft:lit_pumpkin",
  "minecraft:pumpkin",
]);

// [bodyDir, armDir]: head = H, center = H + bodyDir, base = H + 2*bodyDir,
// arm1 = center + armDir, arm2 = center - armDir
const WEIRD_GOLEM_ORIENTATIONS = [
  // Upright (checked first)
  [{ x: 0, y: -1, z: 0 }, { x: 1, y: 0, z: 0 }],
  [{ x: 0, y: -1, z: 0 }, { x: 0, y: 0, z: 1 }],
  // Upside-down
  [{ x: 0, y: 1, z: 0 }, { x: 1, y: 0, z: 0 }],
  [{ x: 0, y: 1, z: 0 }, { x: 0, y: 0, z: 1 }],
  // Lying flat on the ground
  [{ x: 1, y: 0, z: 0 }, { x: 0, y: 0, z: 1 }],
  [{ x: -1, y: 0, z: 0 }, { x: 0, y: 0, z: 1 }],
  [{ x: 0, y: 0, z: 1 }, { x: 1, y: 0, z: 0 }],
  [{ x: 0, y: 0, z: -1 }, { x: 1, y: 0, z: 0 }],
  // Sideways on a wall (arms vertical)
  [{ x: 1, y: 0, z: 0 }, { x: 0, y: 1, z: 0 }],
  [{ x: -1, y: 0, z: 0 }, { x: 0, y: 1, z: 0 }],
  [{ x: 0, y: 0, z: 1 }, { x: 0, y: 1, z: 0 }],
  [{ x: 0, y: 0, z: -1 }, { x: 0, y: 1, z: 0 }],
];

// Deduplicated relative offsets from any Copper Bulb to candidate head positions
const COPPER_BULB_TO_HEAD_OFFSETS = (() => {
  const seen = new Set();
  const out = [];
  const add = (x, y, z) => {
    const key = `${x},${y},${z}`;
    if (!seen.has(key)) {
      seen.add(key);
      out.push({ x, y, z });
    }
  };
  for (const [body, arm] of WEIRD_GOLEM_ORIENTATIONS) {
    add(-body.x, -body.y, -body.z);
    add(-2 * body.x, -2 * body.y, -2 * body.z);
    add(-body.x - arm.x, -body.y - arm.y, -body.z - arm.z);
    add(-body.x + arm.x, -body.y + arm.y, -body.z + arm.z);
  }
  return out;
})();

const MONSTER_TYPE_IDS = new Set([
  "minecraft:blaze",
  "minecraft:bogged",
  "minecraft:breeze",
  "minecraft:cave_spider",
  "minecraft:creaking",
  "minecraft:creeper",
  "minecraft:drowned",
  "minecraft:elder_guardian",
  "minecraft:ender_dragon",
  "minecraft:enderman",
  "minecraft:endermite",
  "minecraft:evocation_illager",
  "minecraft:ghast",
  "minecraft:guardian",
  "minecraft:hoglin",
  "minecraft:husk",
  "minecraft:magma_cube",
  "minecraft:phantom",
  "minecraft:piglin",
  "minecraft:piglin_brute",
  "minecraft:pillager",
  "minecraft:ravager",
  "minecraft:shulker",
  "minecraft:silverfish",
  "minecraft:skeleton",
  "minecraft:slime",
  "minecraft:spider",
  "minecraft:stray",
  "minecraft:vex",
  "minecraft:vindicator",
  "minecraft:warden",
  "minecraft:witch",
  "minecraft:wither",
  "minecraft:wither_skeleton",
  "minecraft:zoglin",
  "minecraft:zombie",
  "minecraft:zombie_pigman",
  "minecraft:zombie_villager",
  "minecraft:zombie_villager_v2",
]);

const RAINBOW_COLORS = [
  { r: 1.0, g: 0.23, b: 0.55 },
  { r: 1.0, g: 0.88, b: 0.21 },
  { r: 0.29, g: 0.9, b: 0.29 },
  { r: 0.16, g: 0.78, b: 1.0 },
  { r: 0.72, g: 0.3, b: 1.0 },
];

const NON_COMBAT_TYPES = [
  "minecraft:item",
  "minecraft:xp_orb",
  "weird_mod:nerf_dart",
  "minecraft:arrow",
  "minecraft:falling_block",
];
const MECH_RAY_EXCLUDE = [...NON_COMBAT_TYPES, "weird_mod:weird_golem"];

const playerCooldowns = new Map();
const playerArmorStates = new Map();
const activeSprays = [];
const activeSlams = [];
const lastQuakeTick = new Map();
const activeRapidShooters = new Map();
const lastNerfShotTick = new Map();
const pendingGunSync = new Map();
const lastDartReloadTick = new Map();
const lastStampTick = new Map();
const lastStampUndo = new Map();
const activeDarts = new Map();
const activeLaserPilots = new Map();
const lastLaserShotTick = new Map();
const golemStates = new Map();
const knownGolems = new Map();
let lastGolemReconcileTick = -9999;
let nextGolemStagger = 0;
let lastDartHitSoundTick = -9999;
const activeWardenChargers = new Map();
const activeBlazeChargers = new Map();
const CLOAK_TOGGLE_MAP = {
  "weird_mod:weird_helmet": { next: "weird_mod:invisible_weird_helmet", cloaked: true, label: "Weird Helmet" },
  "weird_mod:invisible_weird_helmet": { next: "weird_mod:weird_helmet", cloaked: false, label: "Weird Helmet" },
  "weird_mod:weird_chestplate": { next: "weird_mod:invisible_weird_chestplate", cloaked: true, label: "Weird Chestplate" },
  "weird_mod:invisible_weird_chestplate": { next: "weird_mod:weird_chestplate", cloaked: false, label: "Weird Chestplate" },
  "weird_mod:weird_leggings": { next: "weird_mod:invisible_weird_leggings", cloaked: true, label: "Weird Leggings" },
  "weird_mod:invisible_weird_leggings": { next: "weird_mod:weird_leggings", cloaked: false, label: "Weird Leggings" },
  "weird_mod:weird_boots": { next: "weird_mod:invisible_weird_boots", cloaked: true, label: "Weird Boots" },
  "weird_mod:invisible_weird_boots": { next: "weird_mod:weird_boots", cloaked: false, label: "Weird Boots" },
  "weird_mod:jetpack": { next: "weird_mod:invisible_jetpack", cloaked: true, label: "Jetpack" },
  "weird_mod:invisible_jetpack": { next: "weird_mod:jetpack", cloaked: false, label: "Jetpack" },
  "weird_mod:warden_gloves": { next: "weird_mod:cloaked_warden_gloves", cloaked: true, label: "Warden Gloves charge particles" },
  "weird_mod:cloaked_warden_gloves": { next: "weird_mod:warden_gloves", cloaked: false, label: "Warden Gloves charge particles" },
  "weird_mod:blaze_gauntlets": { next: "weird_mod:cloaked_blaze_gauntlets", cloaked: true, label: "Blaze Gauntlets charge particles" },
  "weird_mod:cloaked_blaze_gauntlets": { next: "weird_mod:blaze_gauntlets", cloaked: false, label: "Blaze Gauntlets charge particles" },
};
const jetpackStates = new Map();
const hyperStates = new Map();
let activeSkySpin = null;
const activePrimedFireTnts = [];
const activeFireTntFireballs = [];
const knownHyperCreepers = new Map();
let lastHyperReconcileTick = -9999;

const dustVarsCache = new Map();
const colorBurstVarsCache = new Map();
const sparkBurstVarsCache = new Map();

function isValidEntity(entity) {
  return Boolean(entity && entity.isValid);
}

function getPlayerCooldown(playerId, key) {
  const map = playerCooldowns.get(playerId);
  if (!map) return false;
  return (map.get(key) ?? 0) > system.currentTick;
}

function setPlayerCooldown(playerId, key, ticks) {
  if (ticks <= 0) return;
  let map = playerCooldowns.get(playerId);
  if (!map) {
    map = new Map();
    playerCooldowns.set(playerId, map);
  }
  map.set(key, system.currentTick + ticks);
}

function addVec(a, b) {
  return { x: a.x + b.x, y: a.y + b.y, z: a.z + b.z };
}

function subVec(a, b) {
  return { x: a.x - b.x, y: a.y - b.y, z: a.z - b.z };
}

function scaleVec(v, s) {
  return { x: v.x * s, y: v.y * s, z: v.z * s };
}

function lerpVec(a, b, t) {
  return {
    x: a.x + (b.x - a.x) * t,
    y: a.y + (b.y - a.y) * t,
    z: a.z + (b.z - a.z) * t,
  };
}

function vecLenSq(v) {
  return v.x * v.x + v.y * v.y + v.z * v.z;
}

function normalizeVec(v) {
  const len = Math.sqrt(vecLenSq(v));
  if (len < 1e-5) return { x: 0, y: 0, z: 1 };
  return { x: v.x / len, y: v.y / len, z: v.z / len };
}

function horizontalDir(cx, cz, tx, tz) {
  const dx = tx - cx;
  const dz = tz - cz;
  const len = Math.hypot(dx, dz);
  if (len < 1e-4) return { x: 0, z: 1 };
  return { x: dx / len, z: dz / len };
}

function distSqPointToSegment(p, a, b) {
  const ab = subVec(b, a);
  const lenSq = vecLenSq(ab);
  if (lenSq < 1e-8) return vecLenSq(subVec(p, a));
  const ap = subVec(p, a);
  const proj = clamp((ap.x * ab.x + ap.y * ab.y + ap.z * ab.z) / lenSq, 0, 1);
  const closest = addVec(a, scaleVec(ab, proj));
  return vecLenSq(subVec(p, closest));
}

function randJitter(spread) {
  return (Math.random() - 0.5) * 2.0 * spread;
}

function safePlaySound(dimension, soundId, location, options) {
  try {
    dimension.playSound(soundId, location, options);
  } catch {}
}

function safeSpawnParticle(dimension, particleId, location, molang) {
  try {
    if (molang) {
      dimension.spawnParticle(particleId, location, molang);
    } else {
      dimension.spawnParticle(particleId, location);
    }
  } catch {}
}

function getDustVars(r, g, b, size) {
  const key = `${r}_${g}_${b}_${size}`;
  let vars = dustVarsCache.get(key);
  if (!vars) {
    if (dustVarsCache.size > 256) dustVarsCache.clear();
    vars = new MolangVariableMap();
    vars.setFloat("variable.r", r);
    vars.setFloat("variable.g", g);
    vars.setFloat("variable.b", b);
    vars.setFloat("variable.size", size);
    dustVarsCache.set(key, vars);
  }
  return vars;
}

function spawnColorDust(dimension, pos, r, g, b, size = 0.16, count = 1, sx = 0, sy = 0, sz = 0) {
  const vars = getDustVars(r, g, b, size);
  for (let i = 0; i < count; i++) {
    const p =
      sx === 0 && sy === 0 && sz === 0
        ? pos
        : { x: pos.x + randJitter(sx), y: pos.y + randJitter(sy), z: pos.z + randJitter(sz) };
    safeSpawnParticle(dimension, "weird_mod:color_dust", p, vars);
  }
}

function spawnColorBurst(dimension, pos, r, g, b, size = 0.2, count = 10, radius = 0.6) {
  const c = Math.max(1, Math.round(count));
  const rad = Math.max(0.05, Math.round(radius * 20) / 20);
  const key = `${r}_${g}_${b}_${size}_${c}_${rad}`;
  let vars = colorBurstVarsCache.get(key);
  if (!vars) {
    if (colorBurstVarsCache.size > 256) colorBurstVarsCache.clear();
    vars = new MolangVariableMap();
    vars.setFloat("variable.r", r);
    vars.setFloat("variable.g", g);
    vars.setFloat("variable.b", b);
    vars.setFloat("variable.size", size);
    vars.setFloat("variable.count", c);
    vars.setFloat("variable.radius", rad);
    colorBurstVarsCache.set(key, vars);
  }
  safeSpawnParticle(dimension, "weird_mod:color_burst", pos, vars);
}

function spawnSparkBurst(dimension, pos, count = 8, radius = 0.5) {
  const c = Math.max(1, Math.round(count));
  const rad = Math.max(0.05, Math.round(radius * 20) / 20);
  const key = `${c}_${rad}`;
  let vars = sparkBurstVarsCache.get(key);
  if (!vars) {
    if (sparkBurstVarsCache.size > 256) sparkBurstVarsCache.clear();
    vars = new MolangVariableMap();
    vars.setFloat("variable.count", c);
    vars.setFloat("variable.radius", rad);
    sparkBurstVarsCache.set(key, vars);
  }
  safeSpawnParticle(dimension, "weird_mod:spark_burst", pos, vars);
}

function spawnParticleBurst(dimension, particleId, center, count, sx, sy, sz) {
  for (let i = 0; i < count; i++) {
    safeSpawnParticle(dimension, particleId, {
      x: center.x + randJitter(sx),
      y: center.y + randJitter(sy),
      z: center.z + randJitter(sz),
    });
  }
}

function applySafeKnockback(entity, dirX, dirZ, horizontalStrength, verticalStrength) {
  if (!isValidEntity(entity)) return;
  try {
    entity.applyKnockback({ x: dirX * horizontalStrength, z: dirZ * horizontalStrength }, verticalStrength);
  } catch {}
}

function getMainHandItem(player) {
  try {
    const eq = player.getComponent(EntityComponentTypes.Equippable);
    return eq?.getEquipment(EquipmentSlot.Mainhand);
  } catch {
    return undefined;
  }
}

function isHostileMob(entity) {
  if (!isValidEntity(entity)) return false;
  if (MONSTER_TYPE_IDS.has(entity.typeId)) return true;
  try {
    const fam = entity.getComponent(EntityComponentTypes.TypeFamily);
    return Boolean(fam && fam.hasTypeFamily("monster"));
  } catch {
    return false;
  }
}

function getRidingGolem(player) {
  try {
    const riding = player.getComponent(EntityComponentTypes.Riding);
    const mount = riding?.entityRidingOn;
    if (isValidEntity(mount) && mount.typeId === "weird_mod:weird_golem") {
      return mount;
    }
  } catch {}
  return undefined;
}

function getGolemPilot(golem) {
  try {
    const rideable = golem.getComponent(EntityComponentTypes.Rideable);
    const riders = rideable?.getRiders();
    if (riders && riders.length > 0 && riders[0] instanceof Player && isValidEntity(riders[0])) {
      return riders[0];
    }
  } catch {}
  return undefined;
}

// ---------------------------------------------------------------------------
// Pig Zombifier Wand
// ---------------------------------------------------------------------------
function spawnZapBeam(dimension, start, end) {
  const delta = subVec(end, start);
  const dist = Math.sqrt(vecLenSq(delta));
  if (dist < 0.01) return;
  const steps = Math.min(24, Math.max(6, Math.ceil(dist / 1.1)));
  for (let i = 0; i <= steps; i++) {
    const t = i / steps;
    const pt = lerpVec(start, end, t);
    spawnColorDust(dimension, pt, 0.4, 1.0, 0.2, 0.22, 1, 0.03, 0.03, 0.03);
    if (i % 4 === 0) {
      safeSpawnParticle(dimension, "weird_mod:electric_spark", pt);
    }
  }
}

function spawnVisualLightningBolt(dimension, targetPos) {
  const topY = targetPos.y + 14;
  const px = targetPos.x;
  const pz = targetPos.z;
  for (let i = 0; i <= 8; i++) {
    const t = i / 8;
    const py = topY + (targetPos.y - topY) * t;
    const jx = i === 8 ? targetPos.x : px + (Math.random() - 0.5) * 0.6;
    const jz = i === 8 ? targetPos.z : pz + (Math.random() - 0.5) * 0.6;
    spawnColorDust(dimension, { x: jx, y: py, z: jz }, 0.85, 1.0, 0.45, 0.32, 1);
    if (i % 3 === 0) {
      safeSpawnParticle(dimension, "weird_mod:electric_spark", { x: jx, y: py, z: jz });
    }
  }
}

function zombifyPigs(dimension, player, pigs) {
  if (world.getDifficulty() === Difficulty.Peaceful) {
    for (const pig of pigs) {
      if (!isValidEntity(pig)) continue;
      spawnParticleBurst(
        dimension,
        "minecraft:basic_smoke_particle",
        { x: pig.location.x, y: pig.location.y + 0.5, z: pig.location.z },
        8,
        0.3,
        0.3,
        0.3
      );
    }
    safePlaySound(dimension, "random.fizz", player.location, { volume: 0.7, pitch: 1.0 });
    player.onScreenDisplay.setActionBar("§eSwitch off Peaceful mode so Zombified Piglins can appear!");
    return;
  }

  const sparkles = getConfig("sparkles");
  for (let i = 0; i < pigs.length; i++) {
    const pig = pigs[i];
    if (!isValidEntity(pig)) continue;
    const pigPos = { ...pig.location };
    const midPos = { x: pigPos.x, y: pigPos.y + 0.5, z: pigPos.z };
    const isBaby = pig.getComponent(EntityComponentTypes.IsBaby) !== undefined;
    const nameTag = pig.nameTag;

    try {
      pig.remove();
      const piglin = dimension.spawnEntity("minecraft:zombie_pigman", pigPos);
      if (isBaby) {
        try {
          piglin.triggerEvent("minecraft:entity_born");
        } catch {}
      }
      if (nameTag) {
        piglin.nameTag = nameTag;
      }
      if (i < 3) {
        spawnVisualLightningBolt(dimension, pigPos);
      }
      if (i === 0) {
        safePlaySound(dimension, "ambient.weather.thunder", pigPos, { volume: 0.8, pitch: 1.35 });
        safePlaySound(dimension, "mob.zombiepig.zpigangry", midPos, { volume: 0.9, pitch: 1.05 });
      }
      spawnColorBurst(dimension, midPos, 0.22, 1.0, 0.08, 0.24, Math.min(80, sparkles), 0.65);
      spawnSparkBurst(dimension, midPos, Math.min(40, Math.max(6, Math.floor(sparkles / 3))), 0.6);
      spawnParticleBurst(
        dimension,
        "minecraft:villager_happy",
        midPos,
        Math.min(8, Math.max(4, Math.floor(sparkles / 8))),
        0.6,
        0.7,
        0.6
      );
    } catch {}
  }
}

function castPigZombifier(player, impactPos, directPig) {
  if (!isValidEntity(player)) return;
  if (getPlayerCooldown(player.id, "pig_zombifier")) return;

  const dim = player.dimension;
  const eye = player.getHeadLocation();
  const look = player.getViewDirection();
  const beamStart = addVec(addVec(eye, scaleVec(look, 0.8)), { x: 0, y: -0.2, z: 0 });
  spawnZapBeam(dim, beamStart, impactPos);

  safePlaySound(dim, "mob.evocation_illager.cast_spell", player.location, { volume: 0.6, pitch: 1.4 });
  safePlaySound(dim, "chime.amethyst_block", player.location, { volume: 0.6, pitch: 1.6 });

  const targets = [];
  const seen = new Set();
  if (isValidEntity(directPig)) {
    targets.push(directPig);
    seen.add(directPig.id);
  }
  const radius = getConfig("radius");
  if (radius > 0) {
    for (const nearby of dim.getEntities({ type: "minecraft:pig", location: impactPos, maxDistance: radius })) {
      if (isValidEntity(nearby) && !seen.has(nearby.id)) {
        targets.push(nearby);
        seen.add(nearby.id);
      }
    }
  }

  if (targets.length > 0) {
    zombifyPigs(dim, player, targets);
  } else {
    spawnColorBurst(dim, impactPos, 0.22, 1.0, 0.08, 0.2, 8, 0.3);
    spawnSparkBurst(dim, impactPos, 8, 0.3);
  }

  setPlayerCooldown(player.id, "pig_zombifier", getConfig("cooldown"));
}

function handlePigZombifierUse(player) {
  if (!isValidEntity(player) || getPlayerCooldown(player.id, "pig_zombifier")) return;
  const dim = player.dimension;
  const eye = player.getHeadLocation();
  const look = player.getViewDirection();
  const range = getConfig("range");
  const maxEnd = addVec(eye, scaleVec(look, range));
  const blockHit = dim.getBlockFromRay(eye, look, {
    maxDistance: range,
    includePassableBlocks: false,
    includeLiquidBlocks: false,
  });
  const endPos = blockHit ? addVec(blockHit.block.location, blockHit.faceLocation) : maxEnd;
  const actualDist = Math.sqrt(vecLenSq(subVec(endPos, eye)));

  let closestPig = null;
  let bestDistSq = Infinity;
  for (const pig of dim.getEntities({ type: "minecraft:pig", location: eye, maxDistance: actualDist + 2.0 })) {
    if (!isValidEntity(pig)) continue;
    const center = { x: pig.location.x, y: pig.location.y + 0.45, z: pig.location.z };
    if (distSqPointToSegment(center, eye, endPos) <= 1.25 * 1.25) {
      const dSq = vecLenSq(subVec(center, eye));
      if (dSq < bestDistSq) {
        bestDistSq = dSq;
        closestPig = pig;
      }
    }
  }

  const impactPos = closestPig
    ? { x: closestPig.location.x, y: closestPig.location.y + 0.45, z: closestPig.location.z }
    : endPos;
  castPigZombifier(player, impactPos, closestPig);
}

// ---------------------------------------------------------------------------
// Unzombifing Wand & Blue Dust Spray
// ---------------------------------------------------------------------------
const SPRAY_TICKS = 8;

function cureZombifiedPiglin(dimension, piglin) {
  if (!isValidEntity(piglin)) return false;
  const pos = { ...piglin.location };
  const midPos = { x: pos.x, y: pos.y + 0.9, z: pos.z };
  const isBaby = piglin.getComponent(EntityComponentTypes.IsBaby) !== undefined;
  const nameTag = piglin.nameTag;

  try {
    piglin.remove();
    const pig = dimension.spawnEntity("minecraft:pig", pos);
    if (isBaby) {
      try {
        pig.triggerEvent("minecraft:entity_born");
      } catch {}
    }
    if (nameTag) {
      pig.nameTag = nameTag;
    }
    spawnParticleBurst(dimension, "minecraft:heart_particle", { x: pos.x, y: midPos.y + 0.35, z: pos.z }, 4, 0.5, 0.4, 0.5);
    spawnColorBurst(dimension, midPos, 0.13, 0.6, 1.0, 0.22, 12, 0.6);
    spawnColorBurst(dimension, midPos, 0.4, 0.93, 1.0, 0.2, 10, 0.6);
    safePlaySound(dimension, "mob.pig.say", midPos, { volume: 0.9, pitch: 1.05 });
    safePlaySound(dimension, "random.orb", midPos, { volume: 0.75, pitch: 1.35 });
    return true;
  } catch {
    return false;
  }
}

function stepSpray(spray) {
  const dim = spray.dimension;
  const prevFrac = spray.age / SPRAY_TICKS;
  const nextFrac = (spray.age + 1) / SPRAY_TICKS;
  const midFrac = (prevFrac + nextFrac) * 0.5;
  const prevDist = spray.range * prevFrac;
  const nextDist = spray.range * nextFrac;
  const radius = 0.9 + (spray.maxWidth - 0.9) * midFrac;
  const spread = Math.min(3.0, radius * 0.55);

  const midDist = (prevDist + nextDist) * 0.5;
  const pt = addVec(spray.origin, scaleVec(spray.direction, midDist));
  spawnColorBurst(dim, pt, 0.13, 0.6, 1.0, 0.24, 8, spread);
  spawnColorBurst(dim, pt, 0.4, 0.93, 1.0, 0.2, 6, spread);
  spawnParticleBurst(dim, "minecraft:snowflake_particle", pt, 2, spread * 0.7, spread * 0.5, spread * 0.7);

  const backDist = Math.max(0, prevDist - 1.5);
  const segStart = addVec(spray.origin, scaleVec(spray.direction, backDist));
  const segEnd = addVec(spray.origin, scaleVec(spray.direction, nextDist));
  const segMid = lerpVec(segStart, segEnd, 0.5);
  const halfLen = Math.sqrt(vecLenSq(subVec(segEnd, segStart))) * 0.5;
  const hitRadius = radius + 0.65;
  const hitRadiusSq = hitRadius * hitRadius;

  for (const piglin of dim.getEntities({
    type: "minecraft:zombie_pigman",
    location: segMid,
    maxDistance: halfLen + hitRadius + 1.5,
  })) {
    if (!isValidEntity(piglin)) continue;
    const center = { x: piglin.location.x, y: piglin.location.y + 0.95, z: piglin.location.z };
    if (distSqPointToSegment(center, segStart, segEnd) <= hitRadiusSq) {
      cureZombifiedPiglin(dim, piglin);
    }
  }

  spray.age++;
}

function triggerBlueDustSpray(player) {
  if (!isValidEntity(player) || getPlayerCooldown(player.id, "unzombifier")) return;
  const dim = player.dimension;
  const eye = player.getHeadLocation();
  const look = normalizeVec(player.getViewDirection());
  const origin = addVec(addVec(eye, scaleVec(look, 0.9)), { x: 0, y: -0.2, z: 0 });
  const maxRange = getConfig("dust_range");
  const maxWidth = getConfig("dust_width");

  const blockHit = dim.getBlockFromRay(eye, look, {
    maxDistance: maxRange,
    includePassableBlocks: false,
    includeLiquidBlocks: false,
  });
  const endPos = blockHit ? addVec(blockHit.block.location, blockHit.faceLocation) : addVec(eye, scaleVec(look, maxRange));
  const actualRange = Math.max(1.5, Math.sqrt(vecLenSq(subVec(endPos, origin))));

  safePlaySound(dim, "wind_charge.throw", player.location, { volume: 0.65, pitch: 1.45 });
  safePlaySound(dim, "chime.amethyst_block", player.location, { volume: 0.7, pitch: 1.5 });

  const spray = { dimension: dim, origin, direction: look, range: actualRange, maxWidth, age: 0 };
  stepSpray(spray);
  if (spray.age < SPRAY_TICKS) {
    if (activeSprays.length >= 12) activeSprays.shift();
    activeSprays.push(spray);
  }

  setPlayerCooldown(player.id, "unzombifier", getConfig("dust_cooldown"));
}

// ---------------------------------------------------------------------------
// Infinity Quake Sword & Cosmic Shockwave
// ---------------------------------------------------------------------------
const QUAKE_WINDUP_TICKS = 5;
const QUAKE_WAVE_TICKS = 6;

function spawnDownwardArcSlice(slam) {
  const startHigh = addVec(slam.originPos, { x: 0, y: 1.3, z: 0 });
  const t0 = slam.age / QUAKE_WINDUP_TICKS;
  const t1 = (slam.age + 1) / QUAKE_WINDUP_TICKS;

  for (let sub = 0; sub < 2; sub++) {
    const t = t0 + (t1 - t0) * ((sub + 0.5) / 2.0);
    const lift = Math.sin(t * Math.PI) * 1.15;
    const pt = addVec(lerpVec(startHigh, slam.impactPos, t), { x: 0, y: lift, z: 0 });
    spawnColorDust(slam.dimension, pt, 0.66, 0.2, 1.0, 0.26, 1, 0.08, 0.08, 0.08);
    spawnColorDust(slam.dimension, pt, 0.13, 0.8, 1.0, 0.24, 1, 0.08, 0.08, 0.08);
    if (sub === 0) {
      safeSpawnParticle(slam.dimension, "minecraft:endrod", pt);
    }
  }
}

function executeGroundImpact(slam) {
  const dim = slam.dimension;
  const impact = slam.impactPos;
  safePlaySound(dim, "mob.warden.sonic_boom", impact, { volume: 1.4, pitch: 1.15 });
  safePlaySound(dim, "mace.heavy_smash_ground", impact, { volume: 1.2, pitch: 0.9 });
  safeSpawnParticle(dim, "minecraft:sonic_explosion", { x: impact.x, y: impact.y + 0.6, z: impact.z });
  safeSpawnParticle(dim, "minecraft:wind_explosion_emitter", { x: impact.x, y: impact.y + 0.4, z: impact.z });

  const half = slam.size * 0.5;
  const searchRadius = Math.hypot(half, half) + 2.5;
  const attacker = isValidEntity(slam.attacker) ? slam.attacker : undefined;

  let hitCount = 0;
  for (const target of dim.getEntities({
    location: impact,
    maxDistance: searchRadius,
    excludeTypes: NON_COMBAT_TYPES,
  })) {
    if (!isValidEntity(target) || target.id === slam.attackerId) continue;
    if (target instanceof Player) {
      const gm = target.getGameMode();
      if (gm === GameMode.Creative || gm === GameMode.Spectator) continue;
    }
    const dx = Math.abs(target.location.x - impact.x);
    const dz = Math.abs(target.location.z - impact.z);
    const dy = target.location.y - impact.y;
    if (dx > half || dz > half || dy < -2.5 || dy > 4.0) continue;
    if (target.getComponent(EntityComponentTypes.Health) === undefined) continue;

    const midPos = { x: target.location.x, y: target.location.y + 0.9, z: target.location.z };
    try {
      const opts = isValidEntity(attacker)
        ? { cause: EntityDamageCause.sonicBoom, damagingEntity: attacker }
        : { cause: EntityDamageCause.sonicBoom };
      target.applyDamage(1_000_000, opts);
      if (isValidEntity(target)) {
        const hp = target.getComponent(EntityComponentTypes.Health);
        if (hp && hp.currentValue > 0) {
          target.kill();
        }
      }
    } catch {}

    if (hitCount < 4) {
      safeSpawnParticle(dim, "minecraft:sonic_explosion", midPos);
    }
    spawnColorBurst(dim, midPos, 0.66, 0.2, 1.0, 0.24, 8, 0.5);
    spawnColorBurst(dim, midPos, 0.13, 0.8, 1.0, 0.22, 8, 0.5);
    hitCount++;
  }
}

function spawnCosmicRingStep(slam, waveStep) {
  const dim = slam.dimension;
  const impact = slam.impactPos;
  const frac = (waveStep + 1) / QUAKE_WAVE_TICKS;
  const ringRadius = Math.max(0.6, slam.size * 0.5 * frac);
  const y = impact.y + 0.22;
  const points = Math.min(18, Math.max(10, Math.round(ringRadius * 3.5)));

  for (let i = 0; i < points; i++) {
    const angle = (2.0 * Math.PI * i) / points;
    const cos = Math.cos(angle);
    const sin = Math.sin(angle);
    const maxAbs = Math.max(Math.abs(cos), Math.abs(sin));
    const sqX = cos / maxAbs;
    const sqZ = sin / maxAbs;
    const px = impact.x + (cos * 0.45 + sqX * 0.55) * ringRadius;
    const pz = impact.z + (sin * 0.45 + sqZ * 0.55) * ringRadius;

    if (i % 3 === 0) {
      spawnColorDust(dim, { x: px, y, z: pz }, 0.66, 0.2, 1.0, 0.26, 1, 0.1, 0.12, 0.1);
    } else if (i % 3 === 1) {
      spawnColorDust(dim, { x: px, y, z: pz }, 0.13, 0.8, 1.0, 0.26, 1, 0.1, 0.12, 0.1);
    } else {
      spawnColorDust(dim, { x: px, y, z: pz }, 0.4, 0.0, 1.0, 0.26, 1, 0.1, 0.12, 0.1);
    }
    if (i % 4 === 0) {
      safeSpawnParticle(dim, "minecraft:endrod", { x: px, y: y + 0.15, z: pz });
    }
  }

  if (waveStep === 2) {
    const d = ringRadius * 0.85;
    safeSpawnParticle(dim, "minecraft:sonic_explosion", { x: impact.x + d, y: y + 0.45, z: impact.z });
    safeSpawnParticle(dim, "minecraft:sonic_explosion", { x: impact.x - d, y: y + 0.45, z: impact.z });
    safeSpawnParticle(dim, "minecraft:sonic_explosion", { x: impact.x, y: y + 0.45, z: impact.z + d });
    safeSpawnParticle(dim, "minecraft:sonic_explosion", { x: impact.x, y: y + 0.45, z: impact.z - d });
  }
}

function stepQuakeSlam(slam) {
  if (slam.age < QUAKE_WINDUP_TICKS) {
    spawnDownwardArcSlice(slam);
  } else {
    if (slam.age === QUAKE_WINDUP_TICKS) {
      executeGroundImpact(slam);
    }
    spawnCosmicRingStep(slam, slam.age - QUAKE_WINDUP_TICKS);
  }
  slam.age++;
}

function triggerQuakeSlam(player) {
  if (!isValidEntity(player)) return;
  if (player.getGameMode() === GameMode.Spectator) return;
  if (lastQuakeTick.get(player.id) === system.currentTick) return;
  if (getPlayerCooldown(player.id, "quake_sword")) return;

  lastQuakeTick.set(player.id, system.currentTick);
  const dim = player.dimension;
  const look = player.getViewDirection();
  let hx = look.x;
  let hz = look.z;
  const hLen = Math.hypot(hx, hz);
  if (hLen < 1e-3) {
    hx = 0;
    hz = 1;
  } else {
    hx /= hLen;
    hz /= hLen;
  }

  const targetX = player.location.x + hx * 2.2;
  const targetZ = player.location.z + hz * 2.2;
  const scanTop = { x: targetX, y: player.location.y + 2.0, z: targetZ };
  const groundHit = dim.getBlockFromRay(scanTop, { x: 0, y: -1, z: 0 }, {
    maxDistance: 8.0,
    includePassableBlocks: false,
    includeLiquidBlocks: false,
  });
  const impactY = groundHit ? groundHit.block.location.y + groundHit.faceLocation.y : player.location.y;

  safePlaySound(dim, "item.trident.throw", player.location, { volume: 0.9, pitch: 0.65 });
  safePlaySound(dim, "item.mace.smash_air", player.location, { volume: 0.75, pitch: 0.8 });

  setPlayerCooldown(player.id, "quake_sword", getConfig("quake_cooldown"));

  const slam = {
    dimension: dim,
    attacker: player,
    attackerId: player.id,
    originPos: player.getHeadLocation(),
    impactPos: { x: targetX, y: impactY, z: targetZ },
    size: getConfig("quake_size"),
    age: 0,
  };
  stepQuakeSlam(slam);
  if (slam.age < QUAKE_WINDUP_TICKS + QUAKE_WAVE_TICKS) {
    if (activeSlams.length >= 10) activeSlams.shift();
    activeSlams.push(slam);
  }
}

function getOrthoBasis(dir) {
  const ref = Math.abs(dir.y) > 0.9 ? { x: 1, y: 0, z: 0 } : { x: 0, y: 1, z: 0 };
  const rx = dir.y * ref.z - dir.z * ref.y;
  const ry = dir.z * ref.x - dir.x * ref.z;
  const rz = dir.x * ref.y - dir.y * ref.x;
  const right = normalizeVec({ x: rx, y: ry, z: rz });
  const ux = right.y * dir.z - right.z * dir.y;
  const uy = right.z * dir.x - right.x * dir.z;
  const uz = right.x * dir.y - right.y * dir.x;
  const up = normalizeVec({ x: ux, y: uy, z: uz });
  return { right, up };
}

function obliterateQuakeTarget(dim, target, attacker) {
  const midPos = { x: target.location.x, y: target.location.y + 0.9, z: target.location.z };
  try {
    const opts = isValidEntity(attacker)
      ? { cause: EntityDamageCause.sonicBoom, damagingEntity: attacker }
      : { cause: EntityDamageCause.sonicBoom };
    target.applyDamage(1_000_000, opts);
    if (isValidEntity(target)) {
      const hp = target.getComponent(EntityComponentTypes.Health);
      if (hp && hp.currentValue > 0) {
        target.kill();
      }
    }
  } catch {}
  safeSpawnParticle(dim, "minecraft:sonic_explosion", midPos);
  spawnColorBurst(dim, midPos, 0.66, 0.2, 1.0, 0.24, 6, 0.5);
  spawnColorBurst(dim, midPos, 0.13, 0.8, 1.0, 0.22, 6, 0.5);
}

function triggerQuakeBeam(player) {
  if (!isValidEntity(player) || !(player instanceof Player)) return;
  if (player.getGameMode() === GameMode.Spectator) return;
  if (lastQuakeTick.get(player.id) === system.currentTick) return;
  if (getPlayerCooldown(player.id, "quake_sword")) return;

  const hp = player.getComponent(EntityComponentTypes.Health);
  if (hp && hp.currentValue < hp.effectiveMax * 0.5) {
    lastQuakeTick.set(player.id, system.currentTick);
    safePlaySound(player.dimension, "chime.amethyst_block", player.location, { volume: 0.7, pitch: 0.55 });
    player.onScreenDisplay.setActionBar("§cNeed at least half health to shoot the Cosmic Quake Beam!");
    return;
  }

  lastQuakeTick.set(player.id, system.currentTick);
  const dim = player.dimension;
  const eye = player.getHeadLocation();
  const dir = normalizeVec(player.getViewDirection());
  const maxRange = getConfig("quake_beam_range");

  const blockHit = dim.getBlockFromRay(eye, dir, {
    maxDistance: maxRange,
    includePassableBlocks: false,
    includeLiquidBlocks: false,
  });
  let clipEnd = blockHit
    ? {
        x: blockHit.block.location.x + blockHit.faceLocation.x,
        y: blockHit.block.location.y + blockHit.faceLocation.y,
        z: blockHit.block.location.z + blockHit.faceLocation.z,
      }
    : addVec(eye, scaleVec(dir, maxRange));

  const clipDist = Math.sqrt(vecLenSq(subVec(clipEnd, eye)));
  let closestTarget = null;
  let closestDist = clipDist;
  const midSearch = addVec(eye, scaleVec(dir, clipDist * 0.5));
  const candidates = dim.getEntities({
    location: midSearch,
    maxDistance: clipDist * 0.5 + 2.5,
    excludeTypes: NON_COMBAT_TYPES,
  });
  for (const t of candidates) {
    if (!isValidEntity(t) || t.id === player.id) continue;
    if (t instanceof Player) {
      const gm = t.getGameMode();
      if (gm === GameMode.Creative || gm === GameMode.Spectator) continue;
    }
    if (t.getComponent(EntityComponentTypes.Health) === undefined) continue;
    const center = { x: t.location.x, y: t.location.y + 0.9, z: t.location.z };
    if (distSqPointToSegment(center, eye, clipEnd) <= 1.25 * 1.25) {
      const d = Math.sqrt(vecLenSq(subVec(center, eye)));
      if (d < closestDist) {
        closestDist = d;
        closestTarget = t;
      }
    }
  }

  const impactPos = closestTarget
    ? { x: closestTarget.location.x, y: closestTarget.location.y + 0.9, z: closestTarget.location.z }
    : clipEnd;

  // Swirling Cosmic Quake Beam particles (capped for crisp iPad performance)
  const handStart = addVec(addVec(eye, scaleVec(dir, 0.85)), { x: 0, y: -0.2, z: 0 });
  const delta = subVec(impactPos, handStart);
  const dist = Math.sqrt(vecLenSq(delta));
  if (dist > 0.1) {
    const { right, up } = getOrthoBasis(dir);
    const steps = Math.min(48, Math.max(8, Math.round(dist / 0.9)));
    let nextRing = 7.0;
    for (let i = 0; i <= steps; i++) {
      const frac = i / steps;
      const d = dist * frac;
      const pt = addVec(handStart, scaleVec(delta, frac));
      const theta = i * 0.85;
      const swirl = addVec(scaleVec(right, Math.cos(theta) * 0.28), scaleVec(up, Math.sin(theta) * 0.28));
      spawnColorDust(dim, addVec(pt, swirl), 0.66, 0.2, 1.0, 0.22, 1);
      spawnColorDust(dim, subVec(pt, swirl), 0.13, 0.8, 1.0, 0.22, 1);
      if (i % 2 === 0) {
        safeSpawnParticle(dim, "minecraft:endrod", pt);
      }
      if (d >= nextRing) {
        safeSpawnParticle(dim, "minecraft:sonic_explosion", pt);
        nextRing += 7.0;
      }
    }
  }

  safePlaySound(dim, "mob.warden.sonic_boom", player.location, { volume: 1.1, pitch: 1.35 });
  safePlaySound(dim, "beacon.activate", player.location, { volume: 0.75, pitch: 1.6 });

  for (const t of candidates) {
    if (!isValidEntity(t) || t.id === player.id) continue;
    if (t instanceof Player) {
      const gm = t.getGameMode();
      if (gm === GameMode.Creative || gm === GameMode.Spectator) continue;
    }
    if (t.getComponent(EntityComponentTypes.Health) === undefined) continue;
    const center = { x: t.location.x, y: t.location.y + 0.9, z: t.location.z };
    if (distSqPointToSegment(center, eye, impactPos) <= 1.2 * 1.2) {
      obliterateQuakeTarget(dim, t, player);
    }
  }

  const beamShockwave = {
    dimension: dim,
    attacker: player,
    attackerId: player.id,
    originPos: eye,
    impactPos,
    size: getConfig("quake_size"),
    age: QUAKE_WINDUP_TICKS,
  };
  stepQuakeSlam(beamShockwave);
  if (beamShockwave.age < QUAKE_WINDUP_TICKS + QUAKE_WAVE_TICKS) {
    if (activeSlams.length >= 10) activeSlams.shift();
    activeSlams.push(beamShockwave);
  }
  setPlayerCooldown(player.id, "quake_sword", getConfig("quake_cooldown"));
}

// ---------------------------------------------------------------------------
// Weird Armor Superpowers (6 Comic Chaos Events)
// ---------------------------------------------------------------------------
function countEquippedWeirdArmor(player) {
  try {
    const eq = player.getComponent(EntityComponentTypes.Equippable);
    if (!eq) return 0;
    let count = 0;
    for (const slot of [EquipmentSlot.Head, EquipmentSlot.Chest, EquipmentSlot.Legs, EquipmentSlot.Feet]) {
      const item = eq.getEquipment(slot);
      if (item && WEIRD_ARMOR_IDS.has(item.typeId)) {
        count++;
      }
    }
    return count;
  } catch {
    return 0;
  }
}

function getNearbyArmorTargets(player, radius) {
  const list = [];
  for (const e of player.dimension.getEntities({
    location: player.location,
    maxDistance: radius + 1.5,
    excludeTypes: NON_COMBAT_TYPES,
  })) {
    if (!isValidEntity(e) || e.id === player.id) continue;
    if (e instanceof Player && e.getGameMode() === GameMode.Spectator) continue;
    if (e.getComponent(EntityComponentTypes.Health) === undefined) continue;
    if (Math.abs(e.location.y - player.location.y) <= 4.0) {
      list.push(e);
    }
  }
  return list;
}

function spawnRainbowRing(dim, cx, cy, cz, count, radius) {
  const capped = Math.min(12, count);
  for (let i = 0; i < capped; i++) {
    const angle = (Math.PI * 2 * i) / capped;
    const c = RAINBOW_COLORS[i % RAINBOW_COLORS.length];
    spawnColorDust(
      dim,
      { x: cx + Math.cos(angle) * radius, y: cy, z: cz + Math.sin(angle) * radius },
      c.r,
      c.g,
      c.b,
      0.24,
      1,
      0.15,
      0.25,
      0.15
    );
  }
}

function fireWeirdArmorEvent(player, pieces, eventIndex) {
  const dim = player.dimension;
  const power = getConfig("weird_power") * (0.7 + 0.3 * pieces);
  const radius = clamp(5.0 * Math.sqrt(power), 3.0, 20.0);
  const pos = player.location;
  let caption = "";

  switch (eventIndex) {
    case 0: {
      safePlaySound(dim, "mob.panda.sneeze", pos, { volume: 1.0, pitch: 1.0 });
      safePlaySound(dim, "mob.slime.big", pos, { volume: 0.8, pitch: 1.25 });
      spawnParticleBurst(dim, "minecraft:basic_smoke_particle", { x: pos.x, y: pos.y + 1.3, z: pos.z }, 6, 1.0, 0.4, 1.0);
      spawnColorBurst(dim, { x: pos.x, y: pos.y + 1.0, z: pos.z }, 0.4, 1.0, 0.27, 0.24, 14, 1.2);
      spawnRainbowRing(dim, pos.x, pos.y + 1.0, pos.z, 12, 1.0);
      for (const t of getNearbyArmorTargets(player, radius)) {
        const d = horizontalDir(pos.x, pos.z, t.location.x, t.location.z);
        applySafeKnockback(t, d.x, d.z, 1.15 * power, Math.min(0.75 * power, 1.8));
      }
      caption = "§a§l*ACHOO!!* Weird Sneeze Shockwave!";
      break;
    }
    case 1: {
      safePlaySound(dim, "mob.slime.jump", pos, { volume: 1.0, pitch: 1.15 });
      safePlaySound(dim, "firework.twinkle", pos, { volume: 0.85, pitch: 1.35 });
      spawnRainbowRing(dim, pos.x, pos.y + 0.8, pos.z, 12, 1.4);
      spawnParticleBurst(dim, "minecraft:heart_particle", { x: pos.x, y: pos.y + 1.4, z: pos.z }, 6, 0.8, 0.5, 0.8);
      try {
        player.applyKnockback({ x: 0, z: 0 }, Math.min(0.62 * Math.sqrt(power), 1.35));
        player.addEffect("slow_falling", 50, { amplifier: 0, showParticles: false });
      } catch {}
      for (const t of getNearbyArmorTargets(player, radius)) {
        applySafeKnockback(t, 0, 0, 0, Math.min(0.55 * power, 1.4));
      }
      caption = "§d§l*BOING!!* Rainbow Confetti Bounce!";
      break;
    }
    case 2: {
      safePlaySound(dim, "bubble.pop", pos, { volume: 1.0, pitch: 1.2 });
      safePlaySound(dim, "mob.allay.ambient", pos, { volume: 0.9, pitch: 1.3 });
      for (let i = 0; i < 10; i++) {
        const a = (Math.PI * 2 * i) / 10;
        spawnColorDust(
          dim,
          { x: pos.x + Math.cos(a) * 1.6, y: pos.y + 0.9 + (i % 3) * 0.25, z: pos.z + Math.sin(a) * 1.6 },
          0.33,
          0.93,
          1.0,
          0.24,
          1,
          0.15,
          0.15,
          0.15
        );
      }
      spawnColorBurst(dim, { x: pos.x, y: pos.y + 1.0, z: pos.z }, 0.33, 0.93, 1.0, 0.24, 12, 1.4);
      try {
        player.addEffect("slow_falling", 70, { amplifier: 0, showParticles: false });
        player.addEffect("jump_boost", 70, { amplifier: 1, showParticles: false });
      } catch {}
      const levAmp = Math.min(3, 1 + Math.floor(power * 0.5));
      for (const t of getNearbyArmorTargets(player, radius)) {
        try {
          t.addEffect("levitation", 40, { amplifier: levAmp, showParticles: true });
        } catch {}
        spawnColorBurst(dim, { x: t.location.x, y: t.location.y + 1.0, z: t.location.z }, 0.33, 0.93, 1.0, 0.22, 8, 0.5);
      }
      caption = "§b§l*ZOING!!* Anti-Gravity Bubble Float!";
      break;
    }
    case 3: {
      safePlaySound(dim, "mob.goat.screaming.ambient", pos, { volume: 0.7, pitch: 1.55 });
      safePlaySound(dim, "mob.frog.ambient", pos, { volume: 0.9, pitch: 1.4 });
      spawnSparkBurst(dim, { x: pos.x, y: pos.y + 0.8, z: pos.z }, 16, 1.0);
      spawnColorBurst(dim, { x: pos.x, y: pos.y + 0.8, z: pos.z }, 1.0, 0.88, 0.21, 0.24, 12, 1.0);
      spawnColorBurst(dim, { x: pos.x, y: pos.y + 0.8, z: pos.z }, 0.16, 0.78, 1.0, 0.24, 12, 1.0);
      const speedAmp = Math.min(5, 2 + Math.floor(power));
      const jumpAmp = Math.min(3, 1 + Math.floor(power * 0.5));
      try {
        player.addEffect("speed", 70, { amplifier: speedAmp, showParticles: false });
        player.addEffect("jump_boost", 70, { amplifier: jumpAmp, showParticles: false });
      } catch {}
      for (const t of getNearbyArmorTargets(player, radius)) {
        const d = horizontalDir(pos.x, pos.z, t.location.x, t.location.z);
        applySafeKnockback(t, d.x, d.z, 0.7 * power, Math.min(0.35 * power, 1.0));
      }
      caption = "§e§l*ZOOM!!* Turbo Comic Zoomies!";
      break;
    }
    case 4: {
      safePlaySound(dim, "mob.slime.big", pos, { volume: 1.0, pitch: 0.85 });
      safePlaySound(dim, "mob.slime.jump", pos, { volume: 0.95, pitch: 1.35 });
      spawnParticleBurst(dim, "minecraft:villager_happy", { x: pos.x, y: pos.y + 1.0, z: pos.z }, 6, 1.6, 0.6, 1.6);
      for (let i = 0; i < 10; i++) {
        const a = (Math.PI * 2 * i) / 10;
        spawnColorDust(
          dim,
          { x: pos.x + Math.cos(a) * 2.1, y: pos.y + 0.4, z: pos.z + Math.sin(a) * 2.1 },
          0.29,
          0.9,
          0.29,
          0.24,
          1,
          0.15,
          0.1,
          0.15
        );
      }
      spawnColorBurst(dim, { x: pos.x, y: pos.y + 0.6, z: pos.z }, 0.29, 0.9, 0.29, 0.24, 10, 1.6);
      try {
        player.addEffect("slow_falling", 40, { amplifier: 0, showParticles: false });
      } catch {}
      for (const t of getNearbyArmorTargets(player, radius)) {
        const d = horizontalDir(pos.x, pos.z, t.location.x, t.location.z);
        applySafeKnockback(t, d.x, d.z, 0.35 * power, Math.min(1.05 * power, 2.2));
      }
      caption = "§a§l*SPROING!!* Slime Trampoline Blast!";
      break;
    }
    default: {
      safePlaySound(dim, "mob.chicken.plop", pos, { volume: 1.0, pitch: 1.4 });
      safePlaySound(dim, "mob.parrot.idle", pos, { volume: 0.95, pitch: 1.2 });
      spawnParticleBurst(dim, "minecraft:heart_particle", { x: pos.x, y: pos.y + 1.3, z: pos.z }, 5, 1.4, 0.6, 1.4);
      spawnParticleBurst(dim, "minecraft:villager_happy", { x: pos.x, y: pos.y + 1.3, z: pos.z }, 5, 1.4, 0.6, 1.4);
      spawnRainbowRing(dim, pos.x, pos.y + 0.9, pos.z, 12, 1.7);
      for (const t of getNearbyArmorTargets(player, radius)) {
        const d = horizontalDir(pos.x, pos.z, t.location.x, t.location.z);
        const swirlX = -d.z * 0.9 + d.x * 0.5;
        const swirlZ = d.x * 0.9 + d.z * 0.5;
        applySafeKnockback(t, swirlX, swirlZ, power, Math.min(0.65 * power, 1.5));
        const c = RAINBOW_COLORS[Math.floor(Math.random() * RAINBOW_COLORS.length)];
        spawnColorBurst(dim, { x: t.location.x, y: t.location.y + 0.8, z: t.location.z }, c.r, c.g, c.b, 0.22, 8, 0.6);
      }
      caption = "§6§l*KA-POOF!!* Silly Sticker Tornado!";
      break;
    }
  }

  if (pieces === 4) {
    spawnRainbowRing(dim, pos.x, pos.y + 1.0, pos.z, 10, 1.3);
    caption += " [MEGA WEIRD!]";
  }
  player.onScreenDisplay.setActionBar(caption);
}

function syncArmorBaselines(player, state, dimId) {
  const curY = player.location.y;
  state.dimId = dimId;
  state.wasSneaking = player.isSneaking;
  state.wasOnGround = player.isOnGround;
  state.wasSprinting = player.isSprinting;
  state.wasInWater = player.isInWater;
  state.wasSwimming = player.isSwimming;
  state.wasRiding = player.getComponent(EntityComponentTypes.Riding) !== undefined;
  state.wasGliding = player.isGliding;
  state.lastY = curY;
  state.peakYInAir = curY;
  state.airTicks = 0;
  state.hurtPending = false;
}

function tickWeirdArmorPlayer(player, dimId) {
  let state = playerArmorStates.get(player.id);
  const tick = system.currentTick;
  if (!state || state.dimId !== dimId) {
    state = {
      dimId,
      weirdArmorCount: countEquippedWeirdArmor(player),
      nextArmorCheckTick: tick + 10,
      lastTriggerTick: -99999,
      lastEventIndex: -1,
    };
    syncArmorBaselines(player, state, dimId);
    playerArmorStates.set(player.id, state);
    return;
  }

  if (state.weirdArmorCount === 0) {
    state.hurtPending = false;
    if (tick < state.nextArmorCheckTick) return;
    const count = countEquippedWeirdArmor(player);
    state.weirdArmorCount = count;
    state.nextArmorCheckTick = tick + 10;
    if (count > 0) {
      syncArmorBaselines(player, state, dimId);
    }
    return;
  }

  if (tick >= state.nextArmorCheckTick) {
    state.weirdArmorCount = countEquippedWeirdArmor(player);
    state.nextArmorCheckTick = tick + 10;
    if (state.weirdArmorCount === 0) {
      state.hurtPending = false;
      return;
    }
  }

  if (player.getGameMode() === GameMode.Spectator) {
    state.hurtPending = false;
    return;
  }

  const curY = player.location.y;
  const dy = curY - state.lastY;
  const onGround = player.isOnGround;
  const isSneaking = player.isSneaking;
  const isSprinting = player.isSprinting;
  const isInWater = player.isInWater;
  const isSwimming = player.isSwimming;
  const isRiding =
    tick % 3 === 0 ? player.getComponent(EntityComponentTypes.Riding) !== undefined : state.wasRiding;
  const isGliding = player.isGliding;

  if (!onGround) {
    state.airTicks++;
    state.peakYInAir = Math.max(state.peakYInAir, curY);
  }

  const triggered =
    (isSneaking && !state.wasSneaking) ||
    (!onGround && state.wasOnGround && dy > 0.08 && !isInWater && !isRiding && !isGliding) ||
    (isSprinting && !state.wasSprinting) ||
    (isInWater && !state.wasInWater) ||
    (isSwimming && !state.wasSwimming) ||
    (onGround && !state.wasOnGround && state.airTicks >= 10 && state.peakYInAir - curY >= 1.5) ||
    state.hurtPending ||
    (isRiding && !state.wasRiding) ||
    (isGliding && !state.wasGliding);

  state.hurtPending = false;
  if (triggered && tick - state.lastTriggerTick >= getConfig("weird_cooldown")) {
    const pieces = countEquippedWeirdArmor(player);
    state.weirdArmorCount = pieces;
    state.nextArmorCheckTick = tick + 10;
    if (pieces > 0) {
      state.lastTriggerTick = tick;
      let idx = Math.floor(Math.random() * 6);
      if (idx === state.lastEventIndex) {
        idx = (idx + 1 + Math.floor(Math.random() * 5)) % 6;
      }
      state.lastEventIndex = idx;
      fireWeirdArmorEvent(player, pieces, idx);
    }
  }

  state.wasSneaking = isSneaking;
  state.wasOnGround = onGround;
  state.wasSprinting = isSprinting;
  state.wasInWater = isInWater;
  state.wasSwimming = isSwimming;
  state.wasRiding = isRiding;
  state.wasGliding = isGliding;
  state.lastY = curY;
  if (onGround) {
    state.airTicks = 0;
    state.peakYInAir = curY;
  }
}

// ---------------------------------------------------------------------------
// Nerf Gun & Foam Darts
// ---------------------------------------------------------------------------
const NERF_AMMO_PROP = "weird_mod:nerf_ammo";
const MAX_ICON_AMMO = 99;

function isNerfGunTypeId(typeId) {
  return typeof typeId === "string" && (typeId === "weird_mod:nerf_gun" || typeId.startsWith("weird_mod:nerf_gun_"));
}

function isNerfGunItem(itemStack) {
  return Boolean(itemStack && isNerfGunTypeId(itemStack.typeId));
}

function getNerfGunTypeIdForAmmo(ammo) {
  if (ammo <= 0) return "weird_mod:nerf_gun";
  if (ammo <= MAX_ICON_AMMO) return `weird_mod:nerf_gun_${ammo}`;
  return "weird_mod:nerf_gun_plus";
}

function getNerfGunAmmo(itemStack) {
  if (!isNerfGunItem(itemStack)) return 0;
  try {
    const prop = itemStack.getDynamicProperty(NERF_AMMO_PROP);
    if (typeof prop === "number" && Number.isFinite(prop)) {
      return Math.max(0, Math.floor(prop));
    }
  } catch {}
  const id = itemStack.typeId;
  if (id === "weird_mod:nerf_gun") return 0;
  if (id === "weird_mod:nerf_gun_plus") return 100;
  const parsed = Number.parseInt(id.slice("weird_mod:nerf_gun_".length), 10);
  return Number.isFinite(parsed) && parsed > 0 ? parsed : 0;
}

function createNerfGunStack(ammo) {
  const n = Math.max(0, Math.floor(ammo));
  const stack = new ItemStack(getNerfGunTypeIdForAmmo(n), 1);
  try {
    stack.setDynamicProperty(NERF_AMMO_PROP, n);
  } catch {}
  stack.nameTag = n > 0 ? `§r§bNerf Gun §e[${n}]` : "§r§bNerf Gun §7[0]";
  try {
    stack.setLore(
      n > 0
        ? [`§7Loaded Foam Darts: §e${n}`, "§8Right-click a Foam Dart to load (+1, sneak +10)"]
        : ["§7Loaded Foam Darts: §c0", "§8Right-click a Foam Dart to load (+1, sneak +10)"]
    );
  } catch {}
  return stack;
}

function flushPendingGunAmmo(player) {
  if (!isValidEntity(player) || !(player instanceof Player)) return false;
  const pending = pendingGunSync.get(player.id);
  if (!pending) return false;
  pendingGunSync.delete(player.id);
  try {
    const inv = player.getComponent(EntityComponentTypes.Inventory)?.container;
    if (!inv) return false;
    const slotItem = inv.getItem(pending.slotIndex);
    if (!isNerfGunItem(slotItem)) return false;
    inv.setItem(pending.slotIndex, createNerfGunStack(pending.ammo));
    return true;
  } catch {
    return false;
  }
}

function getEffectiveHeldGunAmmo(player) {
  const pending = pendingGunSync.get(player.id);
  if (pending) {
    if (pending.slotIndex === player.selectedSlotIndex) {
      return pending.ammo;
    }
    flushPendingGunAmmo(player);
  }
  return getNerfGunAmmo(getMainHandItem(player));
}

function tickPendingGunSync() {
  if (pendingGunSync.size === 0) return;
  for (const [playerId, pending] of pendingGunSync.entries()) {
    const player = pending.player;
    if (!isValidEntity(player) || !(player instanceof Player)) {
      pendingGunSync.delete(playerId);
      continue;
    }
    if (
      player.selectedSlotIndex !== pending.slotIndex ||
      (!activeRapidShooters.has(playerId) && system.currentTick - pending.lastShotTick >= 2)
    ) {
      flushPendingGunAmmo(player);
    }
  }
}

function consumeLoadedDart(player) {
  const held = getMainHandItem(player);
  if (!isNerfGunItem(held)) return { ok: false, ammo: 0 };
  const cur = getEffectiveHeldGunAmmo(player);
  if (cur <= 0) return { ok: false, ammo: 0 };
  const next = cur - 1;
  pendingGunSync.set(player.id, {
    player,
    slotIndex: player.selectedSlotIndex,
    ammo: next,
    lastShotTick: system.currentTick,
  });
  if (next === 0) {
    flushPendingGunAmmo(player);
  }
  return { ok: true, ammo: next };
}

function notifyOutOfDarts(player) {
  safePlaySound(player.dimension, "random.click", player.location, { volume: 0.8, pitch: 1.35 });
  player.onScreenDisplay.setActionBar("§6Nerf Gun empty (0)! Right-click a Foam Dart to load!");
}

function fireSingleDart(player, rapidFire) {
  if (!isValidEntity(player)) return false;
  const shot = consumeLoadedDart(player);
  if (!shot.ok) {
    notifyOutOfDarts(player);
    return false;
  }

  const dim = player.dimension;
  const eye = player.getHeadLocation();
  const look = normalizeVec(player.getViewDirection());
  const horizLen = Math.hypot(look.x, look.z);
  const rightVec = horizLen > 1e-4
    ? { x: -look.z / horizLen, y: 0, z: look.x / horizLen }
    : { x: 1, y: 0, z: 0 };
  const spawnPos = {
    x: eye.x + look.x * 1.05 + rightVec.x * 0.28,
    y: eye.y + look.y * 1.05 - 0.32,
    z: eye.z + look.z * 1.05 + rightVec.z * 0.28,
  };
  const aimPoint = addVec(eye, scaleVec(look, 20.0));
  const aimDir = normalizeVec({
    x: aimPoint.x - spawnPos.x,
    y: aimPoint.y - spawnPos.y,
    z: aimPoint.z - spawnPos.z,
  });
  const speed = getConfig("nerf_speed");
  const spread = rapidFire ? 0.025 : 0.008;
  const vel = scaleVec(
    normalizeVec({
      x: aimDir.x + randJitter(spread),
      y: aimDir.y + randJitter(spread),
      z: aimDir.z + randJitter(spread),
    }),
    speed
  );

  try {
    if (activeDarts.size >= 60) {
      const oldest = activeDarts.entries().next().value;
      if (oldest) {
        const [oldId, oldInfo] = oldest;
        activeDarts.delete(oldId);
        try {
          if (isValidEntity(oldInfo.entity)) oldInfo.entity.remove();
        } catch {}
      }
    }
    const dart = dim.spawnEntity("weird_mod:nerf_dart", spawnPos);
    const dartYaw = Math.atan2(-vel.x, vel.z) * (180 / Math.PI);
    const dartPitch = -Math.atan2(vel.y, Math.hypot(vel.x, vel.z)) * (180 / Math.PI);
    try {
      dart.setRotation({ x: dartPitch, y: dartYaw });
    } catch {}
    const proj = dart.getComponent(EntityComponentTypes.Projectile);
    if (proj) {
      proj.owner = player;
      proj.shoot(vel, { uncertainty: 0 });
    }
    const survivalPickup = player.getGameMode() !== GameMode.Creative;
    activeDarts.set(dart.id, {
      entity: dart,
      spawnTick: system.currentTick,
      inGroundTick: -1,
      survivalPickup,
    });
  } catch {}

  const pitchJitter = Math.random() * 0.15;
  if (!rapidFire || system.currentTick % 2 === 0) {
    safePlaySound(dim, "tile.piston.out", player.location, { volume: 0.42, pitch: 1.85 + pitchJitter });
  }
  safePlaySound(dim, "wind_charge.throw", player.location, { volume: 0.65, pitch: 1.55 + pitchJitter });
  safePlaySound(dim, "bubble.pop", player.location, { volume: 0.55, pitch: 1.6 });

  if (!rapidFire || system.currentTick % 2 === 0) {
    spawnColorBurst(dim, spawnPos, 1.0, 0.42, 0.0, 0.05, 1, 0.06);
  }
  player.onScreenDisplay.setActionBar(
    shot.ammo > 0
      ? `§bNerf Gun: §e${shot.ammo} §7dart${shot.ammo === 1 ? "" : "s"}`
      : "§cNerf Gun: §40 §7(Empty! Right-click a Foam Dart!)"
  );
  return true;
}

function triggerNerfUse(player, startHold = false) {
  if (!isValidEntity(player)) return;
  let shotOk = true;
  if (lastNerfShotTick.get(player.id) !== system.currentTick) {
    lastNerfShotTick.set(player.id, system.currentTick);
    shotOk = fireSingleDart(player, false);
  } else {
    shotOk = activeRapidShooters.has(player.id) || getEffectiveHeldGunAmmo(player) > 0;
  }
  if (startHold && shotOk && getEffectiveHeldGunAmmo(player) > 0 && !activeRapidShooters.has(player.id)) {
    activeRapidShooters.set(player.id, { player, startTick: system.currentTick, lastFireTick: system.currentTick });
  }
}

function handleNerfDartReload(player) {
  if (!isValidEntity(player) || !(player instanceof Player)) return;
  if (lastDartReloadTick.get(player.id) === system.currentTick) return;
  lastDartReloadTick.set(player.id, system.currentTick);

  flushPendingGunAmmo(player);

  const inv = player.getComponent(EntityComponentTypes.Inventory)?.container;
  const eq = player.getComponent(EntityComponentTypes.Equippable);
  const maxCap = getConfig("nerf_ammo_max");

  let targetSlotKind = null;
  let targetSlotIndex = -1;
  let targetItem = null;
  let fallbackKind = null;
  let fallbackIndex = -1;
  let fallbackItem = null;

  const tryCandidate = (kind, idx, item) => {
    if (!isNerfGunItem(item)) return false;
    const cur = getNerfGunAmmo(item);
    if (!fallbackItem) {
      fallbackKind = kind;
      fallbackIndex = idx;
      fallbackItem = item;
    }
    if (maxCap <= 0 || cur < maxCap) {
      targetSlotKind = kind;
      targetSlotIndex = idx;
      targetItem = item;
      return true;
    }
    return false;
  };

  try {
    const offItem = eq?.getEquipment(EquipmentSlot.Offhand);
    if (!tryCandidate("offhand", -1, offItem) && inv) {
      for (let i = 0; i < inv.size; i++) {
        if (tryCandidate("inv", i, inv.getItem(i))) break;
      }
    }
  } catch {}

  if (!targetItem && fallbackItem) {
    targetSlotKind = fallbackKind;
    targetSlotIndex = fallbackIndex;
    targetItem = fallbackItem;
  }

  if (!targetItem) {
    safePlaySound(player.dimension, "random.click", player.location, { volume: 0.7, pitch: 1.1 });
    player.onScreenDisplay.setActionBar("§6Carry a Nerf Gun to load Foam Darts into it!");
    return;
  }

  const curAmmo = getNerfGunAmmo(targetItem);
  if (maxCap > 0 && curAmmo >= maxCap) {
    safePlaySound(player.dimension, "random.click", player.location, { volume: 0.7, pitch: 1.3 });
    player.onScreenDisplay.setActionBar(`§eNerf Gun is full! (§6${curAmmo}/${maxCap}§e)`);
    return;
  }

  const wantLoad = player.isSneaking ? 10 : 1;
  let loadCount = maxCap > 0 ? Math.min(wantLoad, maxCap - curAmmo) : wantLoad;
  if (player.getGameMode() !== GameMode.Creative) {
    if (!inv) return;
    const dartSlot = player.selectedSlotIndex;
    const heldDart = inv.getItem(dartSlot);
    if (heldDart && heldDart.typeId === "weird_mod:nerf_dart") {
      loadCount = Math.min(loadCount, heldDart.amount);
      if (loadCount <= 0) return;
      if (heldDart.amount > loadCount) {
        heldDart.amount -= loadCount;
        inv.setItem(dartSlot, heldDart);
      } else {
        inv.setItem(dartSlot, undefined);
      }
    } else {
      const offDartSlot = eq?.getEquipmentSlot(EquipmentSlot.Offhand);
      const offDart = offDartSlot?.getItem();
      if (!offDart || offDart.typeId !== "weird_mod:nerf_dart") return;
      loadCount = Math.min(loadCount, offDart.amount);
      if (loadCount <= 0) return;
      if (offDart.amount > loadCount) {
        offDart.amount -= loadCount;
        offDartSlot.setItem(offDart);
      } else {
        offDartSlot.setItem(undefined);
      }
    }
  }

  const newAmmo = curAmmo + loadCount;
  const updatedGun = createNerfGunStack(newAmmo);
  try {
    if (targetSlotKind === "offhand") {
      eq?.getEquipmentSlot(EquipmentSlot.Offhand)?.setItem(updatedGun);
    } else if (inv && targetSlotIndex >= 0) {
      inv.setItem(targetSlotIndex, updatedGun);
    }
  } catch {}

  const dim = player.dimension;
  safePlaySound(dim, "random.click", player.location, { volume: 0.75, pitch: 1.55 });
  safePlaySound(dim, "armor.equip_iron", player.location, { volume: 0.35, pitch: 1.85 });
  const eye = player.getHeadLocation();
  const look = normalizeVec(player.getViewDirection());
  spawnColorBurst(dim, addVec(eye, scaleVec(look, 0.9)), 1.0, 0.55, 0.05, 0.05, 1, 0.06);
  const capSuffix = maxCap > 0 ? ` §7/ §e${maxCap}` : "";
  player.onScreenDisplay.setActionBar(
    `§a+${loadCount} Dart${loadCount === 1 ? "" : "s"} loaded! §bNerf Gun: §e${newAmmo}${capSuffix}`
  );
}

function tickRapidShooters() {
  for (const [playerId, state] of activeRapidShooters.entries()) {
    const player = state.player;
    if (!isValidEntity(player) || !(player instanceof Player)) {
      activeRapidShooters.delete(playerId);
      pendingGunSync.delete(playerId);
      continue;
    }
    const held = getMainHandItem(player);
    if (!isNerfGunItem(held)) {
      activeRapidShooters.delete(playerId);
      flushPendingGunAmmo(player);
      continue;
    }
    const interval = Math.max(1, getConfig("nerf_cooldown"));
    const startDelay = Math.max(4, interval);
    const heldTicks = system.currentTick - state.startTick;
    if (heldTicks >= startDelay && system.currentTick - state.lastFireTick >= interval) {
      state.lastFireTick = system.currentTick;
      if (!fireSingleDart(player, true)) {
        activeRapidShooters.delete(playerId);
        flushPendingGunAmmo(player);
      }
    }
  }
}

// ---------------------------------------------------------------------------
// Nerf Gun Block Stamp
// ---------------------------------------------------------------------------
const NERF_STAMP_GRID = [
  "......KKKKKK....",
  ".....KHOOOOHK...",
  ".KKKKKKKKKKKKKK.",
  "KHOHBBBBBBBLLLLK",
  "KOOOBBBWWWWBBBBK",
  "KOOOBBBYYYYBBBBK",
  "KRRRDDDDDDDDDDDK",
  ".KKKOOHKKBBDDKK.",
  "...KOOHKBGKDDK..",
  "...KROK.K.GKDK..",
  "...KKKK.K..KDBK.",
  "...........KDOK.",
  "...........KKKK.",
];

const NERF_STAMP_PALETTE = {
  K: "minecraft:black_concrete",
  D: "minecraft:blue_concrete",
  B: "minecraft:light_blue_concrete",
  L: "minecraft:light_blue_wool",
  G: "minecraft:light_gray_concrete",
  R: "minecraft:orange_terracotta",
  O: "minecraft:orange_concrete",
  H: "minecraft:honeycomb_block",
  Y: "minecraft:yellow_concrete",
  W: "minecraft:white_concrete",
};

function getCardinalAxes(player) {
  const look = player.getViewDirection();
  let fx = 0;
  let fz = 0;
  if (Math.abs(look.x) >= Math.abs(look.z)) {
    fx = look.x >= 0 ? 1 : -1;
  } else {
    fz = look.z >= 0 ? 1 : -1;
  }
  return { fx, fz, rx: -fz, rz: fx };
}

function stampNerfGun(player, anchorBlockPos, standing) {
  if (!isValidEntity(player) || !(player instanceof Player)) return;
  if (lastStampTick.get(player.id) === system.currentTick) return;
  lastStampTick.set(player.id, system.currentTick);

  const scale = clamp(Math.round(getConfig("stamp_scale")), 1, 4);
  const { fx, fz, rx, rz } = getCardinalAxes(player);

  let anchor;
  if (anchorBlockPos) {
    anchor = {
      x: Math.floor(anchorBlockPos.x),
      y: Math.floor(anchorBlockPos.y),
      z: Math.floor(anchorBlockPos.z),
    };
  } else {
    const loc = player.location;
    const dist = standing ? 3 : 2;
    anchor = {
      x: Math.floor(loc.x) + fx * dist,
      y: Math.floor(loc.y) - 1,
      z: Math.floor(loc.z) + fz * dist,
    };
  }

  const dim = player.dimension;
  const minY = dim.heightRange?.min ?? -64;
  const maxY = (dim.heightRange?.max ?? 320) - 1;
  const height = NERF_STAMP_GRID.length;
  const undoEntries = [];

  for (let r = 0; r < height; r++) {
    const row = NERF_STAMP_GRID[r];
    for (let c = 0; c < row.length; c++) {
      const ch = row[c];
      if (ch === ".") continue;
      const blockId = NERF_STAMP_PALETTE[ch];
      if (!blockId) continue;

      for (let sy = 0; sy < scale; sy++) {
        for (let sx = 0; sx < scale; sx++) {
          const u = (c - 7) * scale + sx;
          const v = (height - 1 - r) * scale + (scale - 1 - sy);
          const bx = standing ? anchor.x + rx * u : anchor.x + rx * u + fx * v;
          const by = standing ? anchor.y + 1 + v : anchor.y;
          const bz = standing ? anchor.z + rz * u : anchor.z + rz * u + fz * v;
          if (by < minY || by > maxY) continue;
          try {
            const blk = dim.getBlock({ x: bx, y: by, z: bz });
            if (blk) {
              undoEntries.push({ x: bx, y: by, z: bz, perm: blk.permutation });
              blk.setType(blockId);
            }
          } catch {}
        }
      }
    }
  }

  if (undoEntries.length > 0) {
    lastStampUndo.set(player.id, { dimId: dim.id, entries: undoEntries });
  }

  safePlaySound(dim, "block.copper_bulb.turn_on", player.location, { volume: 1.0, pitch: 1.2 });
  safePlaySound(dim, "random.anvil_land", player.location, { volume: 0.3, pitch: 1.65 });
  safePlaySound(dim, "random.levelup", player.location, { volume: 0.45, pitch: 1.35 });

  const vCenter = Math.floor((height * scale) / 2);
  const sparkCenter = standing
    ? { x: anchor.x + 0.5, y: Math.min(maxY, anchor.y + 1 + vCenter), z: anchor.z + 0.5 }
    : { x: anchor.x + fx * vCenter + 0.5, y: anchor.y + 1.2, z: anchor.z + fz * vCenter + 0.5 };
  spawnColorBurst(dim, sparkCenter, 1.0, 0.45, 0.06, 0.18, 12, Math.max(1.2, scale * 1.4));
  spawnColorBurst(dim, sparkCenter, 0.12, 0.53, 1.0, 0.18, 12, Math.max(1.2, scale * 1.4));

  player.onScreenDisplay.setActionBar(
    standing
      ? `§6Stamped a STANDING Nerf Gun (${scale}x)! §7Type /weirdmod undo to remove`
      : `§bStamped a Nerf Gun on the ground (${scale}x)! §7Sneak to stamp standing up, or /weirdmod undo`
  );
}

function handleNerfStampUse(player, clickedBlockPos = null) {
  if (!isValidEntity(player) || !(player instanceof Player)) return;
  let anchor = clickedBlockPos;
  if (!anchor) {
    try {
      const hit = player.getBlockFromViewDirection({ maxDistance: 32 });
      if (hit?.block) anchor = hit.block.location;
    } catch {}
  }
  stampNerfGun(player, anchor, Boolean(player.isSneaking));
}

function undoLastNerfStamp(player) {
  if (!isValidEntity(player) || !(player instanceof Player)) return;
  const saved = lastStampUndo.get(player.id);
  if (!saved || saved.entries.length === 0) {
    safePlaySound(player.dimension, "random.click", player.location, { volume: 0.7, pitch: 1.1 });
    player.onScreenDisplay.setActionBar("§7Nothing to undo yet!");
    return;
  }
  lastStampUndo.delete(player.id);
  try {
    const dim = world.getDimension(saved.dimId);
    for (let i = saved.entries.length - 1; i >= 0; i--) {
      const e = saved.entries[i];
      try {
        dim.getBlock({ x: e.x, y: e.y, z: e.z })?.setPermutation(e.perm);
      } catch {}
    }
  } catch {}
  safePlaySound(player.dimension, "item.book.page_turn", player.location, { volume: 0.9, pitch: 1.2 });
  player.onScreenDisplay.setActionBar("§eUndid your last Nerf Gun stamp!");
}

function tickActiveDarts(onlinePlayerInfos) {
  if (activeDarts.size === 0) return;
  const doTrail = system.currentTick % 6 === 0;
  const doPickupScan = system.currentTick % 4 === 0 && onlinePlayerInfos.length > 0;
  const useBlueTrail = system.currentTick % 12 === 0;

  for (const [dartId, info] of activeDarts.entries()) {
    const dart = info.entity;
    if (!isValidEntity(dart)) {
      activeDarts.delete(dartId);
      continue;
    }
    if (info.inGroundTick < 0) {
      if (doTrail && system.currentTick - info.spawnTick >= 4) {
        if (useBlueTrail) {
          spawnColorDust(dart.dimension, dart.location, 0.12, 0.53, 1.0, 0.045, 1);
        } else {
          spawnColorDust(dart.dimension, dart.location, 1.0, 0.42, 0.0, 0.045, 1);
        }
      }
      if (system.currentTick - info.spawnTick > 600) {
        try {
          dart.remove();
        } catch {}
        activeDarts.delete(dartId);
      }
      continue;
    }

    if (!info.survivalPickup && system.currentTick - info.inGroundTick >= 200) {
      try {
        dart.remove();
      } catch {}
      activeDarts.delete(dartId);
      continue;
    }

    if (info.survivalPickup && doPickupScan) {
      const dartLoc = dart.location;
      const dartDim = dart.dimension;
      const dartDimId = dartDim.id;
      for (const pInfo of onlinePlayerInfos) {
        if (pInfo.dimId !== dartDimId || pInfo.gameMode === GameMode.Spectator) continue;
        const dx = pInfo.location.x - dartLoc.x;
        const dy = pInfo.location.y - dartLoc.y;
        const dz = pInfo.location.z - dartLoc.z;
        if (dx * dx + dy * dy + dz * dz > 1.96) continue;
        const player = pInfo.player;
        if (pInfo.gameMode === GameMode.Creative) {
          try {
            dart.remove();
          } catch {}
          activeDarts.delete(dartId);
          break;
        }
        try {
          const inv = player.getComponent(EntityComponentTypes.Inventory)?.container;
          if (inv) {
            const remainder = inv.addItem(new ItemStack("weird_mod:nerf_dart", 1));
            if (!remainder) {
              safePlaySound(dartDim, "random.pop", dartLoc, { volume: 0.4, pitch: 1.6 });
              dart.remove();
              activeDarts.delete(dartId);
              break;
            }
          }
        } catch {}
      }
    }
  }
}

// ---------------------------------------------------------------------------
// Weird Golem: Summon, Chaos AI, Repair, & Mech Mode
// ---------------------------------------------------------------------------
function getGolemState(golem) {
  let state = golemStates.get(golem.id);
  if (!state) {
    const stagger = nextGolemStagger++;
    state = {
      excitedTicks: 0,
      animType: 0,
      chaosCooldown: 20,
      lastChaosType: 0,
      lastLaserSoundTick: -9999,
      lastPilotPunchTick: -9999,
      lastFollowToggleTick: -9999,
      lastCombatTick: -9999,
      lastExcited: null,
      lastAnimType: null,
      lastHasPilot: null,
      lastCrackiness: null,
      lastSpeedApplied: null,
      nextEnemyScanTick: system.currentTick + (stagger % 10),
      nextSlowCheckTick: system.currentTick + (stagger % 4),
    };
    golemStates.set(golem.id, state);
  }
  return state;
}

function setGolemPropIfChanged(golem, state, stateField, propName, value) {
  if (state[stateField] === value) return;
  try {
    golem.setProperty(propName, value);
    state[stateField] = value;
  } catch {}
}

function updateGolemCrackiness(golem, state, hp) {
  if (!hp) return;
  const frac = hp.effectiveMax > 0 ? hp.currentValue / hp.effectiveMax : 1.0;
  const crack = frac >= 0.75 ? 0 : frac >= 0.5 ? 1 : frac >= 0.25 ? 2 : 3;
  setGolemPropIfChanged(golem, state, "lastCrackiness", "weird_mod:crackiness", crack);
}

function setGolemExcited(golem, ticks, animType) {
  const state = getGolemState(golem);
  state.excitedTicks = ticks;
  state.animType = animType;
  setGolemPropIfChanged(golem, state, "lastExcited", "weird_mod:excited", ticks > 0 ? 1 : 0);
  setGolemPropIfChanged(golem, state, "lastAnimType", "weird_mod:anim_type", animType);
}

function performGolemSneezeYeet(golem, primaryTarget, power) {
  const dim = golem.dimension;
  const pos = golem.location;
  safePlaySound(dim, "mob.panda.sneeze", pos, { volume: 1.2, pitch: 0.9 });
  safePlaySound(dim, "block.copper_bulb.turn_on", pos, { volume: 0.9, pitch: 1.15 });
  safePlaySound(dim, "mob.irongolem.throw", pos, { volume: 0.85, pitch: 1.2 });

  spawnParticleBurst(dim, "minecraft:basic_smoke_particle", { x: pos.x, y: pos.y + 1.5, z: pos.z }, 6, 1.2, 0.5, 1.2);
  spawnColorBurst(dim, { x: pos.x, y: pos.y + 1.2, z: pos.z }, 0.4, 1.0, 0.27, 0.24, 12, 1.2);
  spawnRainbowRing(dim, pos.x, pos.y + 0.6, pos.z, 10, 2.0);

  const radius = clamp(4.5 * Math.sqrt(power), 3.0, 14.0);
  const damage = 14.0 * power;
  const hit = new Set();
  const candidates = dim.getEntities({ location: pos, maxDistance: radius + 1.0, families: ["monster"] });
  if (isValidEntity(primaryTarget)) candidates.push(primaryTarget);

  for (const e of candidates) {
    if (!isValidEntity(e) || hit.has(e.id) || e.id === golem.id) continue;
    if (e instanceof Player || e.typeId === "weird_mod:weird_golem") continue;
    if (!isHostileMob(e) && (!isValidEntity(primaryTarget) || e.id !== primaryTarget.id)) continue;
    hit.add(e.id);
    try {
      e.applyDamage(damage, { cause: EntityDamageCause.entityAttack, damagingEntity: golem });
    } catch {}
    const d = horizontalDir(pos.x, pos.z, e.location.x, e.location.z);
    applySafeKnockback(e, d.x, d.z, 1.4 * power, Math.min(1.25 * power, 2.5));
  }
}

function performGolemCopperLaser(golem, primaryTarget, power) {
  if (!isValidEntity(primaryTarget)) return;
  const dim = golem.dimension;
  const start = { x: golem.location.x, y: golem.location.y + 1.35, z: golem.location.z };
  const targetPos = { x: primaryTarget.location.x, y: primaryTarget.location.y + 0.9, z: primaryTarget.location.z };

  safePlaySound(dim, "block.copper_bulb.turn_on", start, { volume: 1.1, pitch: 1.25 });
  safePlaySound(dim, "ambient.weather.thunder", start, { volume: 0.55, pitch: 1.45 });

  for (let i = 0; i <= 10; i++) {
    const pt = lerpVec(start, targetPos, i / 10);
    if (i % 2 === 0) {
      spawnColorDust(dim, pt, 0.16, 0.91, 1.0, 0.24, 1, 0.08, 0.08, 0.08);
    } else {
      spawnColorDust(dim, pt, 1.0, 0.8, 0.2, 0.24, 1, 0.08, 0.08, 0.08);
    }
    if (i % 5 === 0) {
      safeSpawnParticle(dim, "weird_mod:electric_spark", pt);
    }
  }
  spawnSparkBurst(dim, targetPos, 12, 0.55);

  try {
    primaryTarget.applyDamage(12.0 * power, { cause: EntityDamageCause.entityAttack, damagingEntity: golem });
  } catch {}
  const d = horizontalDir(start.x, start.z, targetPos.x, targetPos.z);
  applySafeKnockback(primaryTarget, d.x, d.z, 0.9 * power, Math.min(0.45 * power, 1.2));
}

function performGolemBubbleFloat(golem, primaryTarget, power) {
  const dim = golem.dimension;
  const pos = golem.location;
  safePlaySound(dim, "bubble.pop", pos, { volume: 1.15, pitch: 1.15 });
  safePlaySound(dim, "mob.irongolem.walk", pos, { volume: 0.9, pitch: 1.15 });
  safePlaySound(dim, "mob.allay.ambient", pos, { volume: 0.95, pitch: 1.3 });

  applySafeKnockback(golem, 0, 0, 0, 0.42);
  spawnColorBurst(dim, { x: pos.x, y: pos.y + 1.0, z: pos.z }, 0.33, 0.93, 1.0, 0.24, 14, 1.5);
  spawnParticleBurst(dim, "minecraft:heart_particle", { x: pos.x, y: pos.y + 2.3, z: pos.z }, 4, 0.6, 0.4, 0.6);

  const radius = clamp(6.0 * Math.sqrt(power), 4.0, 16.0);
  const damage = 10.0 * power;
  const hit = new Set();
  const candidates = dim.getEntities({ location: pos, maxDistance: radius + 1.0, families: ["monster"] });
  if (isValidEntity(primaryTarget)) candidates.push(primaryTarget);

  for (const e of candidates) {
    if (!isValidEntity(e) || hit.has(e.id) || e.id === golem.id) continue;
    if (e instanceof Player || e.typeId === "weird_mod:weird_golem") continue;
    if (!isHostileMob(e) && (!isValidEntity(primaryTarget) || e.id !== primaryTarget.id)) continue;
    hit.add(e.id);
    try {
      e.applyDamage(damage, { cause: EntityDamageCause.entityAttack, damagingEntity: golem });
      e.addEffect("levitation", 55, { amplifier: 2, showParticles: true });
    } catch {}
    spawnColorBurst(dim, { x: e.location.x, y: e.location.y + 0.9, z: e.location.z }, 0.33, 0.93, 1.0, 0.22, 6, 0.5);
  }
}

function executeGolemChaosAttack(golem, target, type) {
  const state = getGolemState(golem);
  state.lastCombatTick = system.currentTick;
  state.lastChaosType = type;
  setGolemExcited(golem, 28, type);
  const power = getConfig("golem_power");
  if (type === 1) {
    performGolemSneezeYeet(golem, target, power);
  } else if (type === 2) {
    performGolemCopperLaser(golem, target, power);
  } else {
    performGolemBubbleFloat(golem, target, power);
  }
}

function fireMechLaser(pilot, golem, drawTrail = true) {
  if (!isValidEntity(pilot) || !isValidEntity(golem)) return;
  if (getPlayerCooldown(pilot.id, "golem_laser")) return;

  const dim = pilot.dimension;
  const eye = pilot.getHeadLocation();
  const look = normalizeVec(pilot.getViewDirection());
  const maxRange = getConfig("golem_laser_range");
  const blockHit = dim.getBlockFromRay(eye, look, {
    maxDistance: maxRange,
    includePassableBlocks: false,
    includeLiquidBlocks: false,
  });
  const blockEnd = blockHit ? addVec(blockHit.block.location, blockHit.faceLocation) : addVec(eye, scaleVec(look, maxRange));
  const blockDistSq = vecLenSq(subVec(blockEnd, eye));
  const blockDist = Math.sqrt(blockDistSq);

  let directTarget = null;
  let beamEnd = blockEnd;
  let bestEntityDistSq = blockDistSq;
  for (const hit of dim.getEntitiesFromRay(eye, look, {
    maxDistance: Math.min(maxRange, blockDist + 0.5),
    excludeTypes: MECH_RAY_EXCLUDE,
  })) {
    const e = hit.entity;
    if (!isValidEntity(e) || e.id === pilot.id || e.id === golem.id || e.typeId === "weird_mod:weird_golem") continue;
    if (e instanceof Player && e.getGameMode() === GameMode.Spectator) continue;
    if (e.getComponent(EntityComponentTypes.Health) === undefined) continue;
    const dSq = hit.distance * hit.distance;
    if (dSq <= bestEntityDistSq) {
      bestEntityDistSq = dSq;
      directTarget = e;
      beamEnd = addVec(eye, scaleVec(look, hit.distance));
    }
  }

  setGolemExcited(golem, 18, 2);
  const gState = getGolemState(golem);
  if (system.currentTick - gState.lastLaserSoundTick >= 4) {
    gState.lastLaserSoundTick = system.currentTick;
    safePlaySound(dim, "block.copper_bulb.turn_on", golem.location, { volume: 1.0, pitch: 1.3 });
    safePlaySound(dim, "ambient.weather.thunder", golem.location, { volume: 0.45, pitch: 1.5 });
  }

  const beamStart = { x: golem.location.x, y: golem.location.y + 1.4, z: golem.location.z };
  if (drawTrail) {
    const dist = Math.sqrt(vecLenSq(subVec(beamEnd, beamStart)));
    const steps = clamp(Math.floor(dist / 1.5), 6, 18);
    for (let i = 0; i <= steps; i++) {
      const pt = lerpVec(beamStart, beamEnd, i / steps);
      if (i % 2 === 0) {
        spawnColorDust(dim, pt, 0.16, 0.91, 1.0, 0.26, 1, 0.06, 0.06, 0.06);
      } else {
        spawnColorDust(dim, pt, 1.0, 0.8, 0.2, 0.26, 1, 0.06, 0.06, 0.06);
      }
      if (i % 5 === 0) {
        safeSpawnParticle(dim, "weird_mod:electric_spark", pt);
      }
    }
  }

  spawnSparkBurst(dim, beamEnd, 12, 0.55);
  spawnColorBurst(dim, beamEnd, 0.16, 0.91, 1.0, 0.24, 6, 0.45);
  spawnColorBurst(dim, beamEnd, 1.0, 0.8, 0.2, 0.24, 6, 0.45);

  const power = getConfig("golem_power");
  const damage = 14.0 * power;
  const splash = clamp(2.4 * Math.sqrt(power), 1.8, 8.0);
  const targets = [];
  const seen = new Set();
  for (const e of dim.getEntities({ location: beamEnd, maxDistance: splash, excludeTypes: MECH_RAY_EXCLUDE })) {
    if (!isValidEntity(e) || e.id === pilot.id || e.id === golem.id || e.typeId === "weird_mod:weird_golem") continue;
    if (e instanceof Player && e.getGameMode() === GameMode.Spectator) continue;
    if (e.getComponent(EntityComponentTypes.Health) === undefined) continue;
    seen.add(e.id);
    targets.push(e);
  }
  if (isValidEntity(directTarget) && !seen.has(directTarget.id)) {
    targets.push(directTarget);
  }

  for (const t of targets) {
    try {
      t.applyDamage(damage, { cause: EntityDamageCause.entityAttack, damagingEntity: pilot });
    } catch {}
    const d = horizontalDir(beamStart.x, beamStart.z, t.location.x, t.location.z);
    applySafeKnockback(t, d.x, d.z, 1.0 * power, Math.min(0.65 * power, 1.6));
  }

  setPlayerCooldown(pilot.id, "golem_laser", getConfig("golem_laser_cooldown"));
}

function triggerMechLaserUse(player, startHold = false) {
  if (!isValidEntity(player)) return;
  const golem = getRidingGolem(player);
  if (!golem) {
    player.onScreenDisplay.setActionBar("§6Hop inside a Weird Golem to fire Copper Laser Beams!");
    return;
  }
  if (lastLaserShotTick.get(player.id) !== system.currentTick) {
    lastLaserShotTick.set(player.id, system.currentTick);
    fireMechLaser(player, golem, true);
  }
  if (startHold && !activeLaserPilots.has(player.id)) {
    activeLaserPilots.set(player.id, { player, lastFireTick: system.currentTick, pulseCount: 0 });
  }
}

function tickMechLasers() {
  for (const [playerId, state] of activeLaserPilots.entries()) {
    const player = state.player;
    if (!isValidEntity(player) || !(player instanceof Player)) {
      activeLaserPilots.delete(playerId);
      continue;
    }
    const golem = getRidingGolem(player);
    const held = getMainHandItem(player);
    if (!golem || !held || held.typeId !== "weird_mod:mech_laser_remote") {
      activeLaserPilots.delete(playerId);
      continue;
    }
    const cd = Math.max(2, getConfig("golem_laser_cooldown"));
    if (system.currentTick - state.lastFireTick >= cd) {
      state.lastFireTick = system.currentTick;
      state.pulseCount = (state.pulseCount ?? 0) + 1;
      const drawTrail = cd >= 4 || state.pulseCount % 2 === 0;
      fireMechLaser(player, golem, drawTrail);
    }
  }
}

function performMechPunch(pilot, golem, directTarget) {
  if (!isValidEntity(pilot) || !isValidEntity(golem)) return;
  const gState = getGolemState(golem);
  if (system.currentTick - gState.lastPilotPunchTick < 8) return;
  gState.lastPilotPunchTick = system.currentTick;

  setGolemExcited(golem, 12, 4);
  const dim = golem.dimension;
  safePlaySound(dim, "mob.irongolem.throw", golem.location, { volume: 1.0, pitch: 1.05 });

  let target =
    isValidEntity(directTarget) &&
    directTarget.id !== golem.id &&
    directTarget.id !== pilot.id &&
    directTarget.typeId !== "weird_mod:weird_golem" &&
    directTarget.getComponent(EntityComponentTypes.Health) !== undefined
      ? directTarget
      : undefined;

  if (!target) {
    const eye = pilot.getHeadLocation();
    const look = normalizeVec(pilot.getViewDirection());
    for (const hit of dim.getEntitiesFromRay(eye, look, { maxDistance: 5.5, excludeTypes: MECH_RAY_EXCLUDE })) {
      const e = hit.entity;
      if (!isValidEntity(e) || e.id === golem.id || e.id === pilot.id || e.typeId === "weird_mod:weird_golem") continue;
      if (e instanceof Player && e.getGameMode() === GameMode.Spectator) continue;
      if (e.getComponent(EntityComponentTypes.Health) === undefined) continue;
      target = e;
      break;
    }
  }
  if (!target) return;

  const power = getConfig("golem_power");
  const damage = 14.0 * power;
  try {
    target.applyDamage(damage, { cause: EntityDamageCause.entityAttack, damagingEntity: pilot });
  } catch {}
  const d = horizontalDir(golem.location.x, golem.location.z, target.location.x, target.location.z);
  applySafeKnockback(target, d.x, d.z, 1.1 * power, Math.min(0.85 * power, 1.8));
  safePlaySound(dim, "block.copper_bulb.turn_on", target.location, { volume: 1.0, pitch: 0.9 });
  const ty = target.location.y + 0.9;
  spawnSparkBurst(dim, { x: target.location.x, y: ty, z: target.location.z }, 12, 0.45);
  spawnColorBurst(dim, { x: target.location.x, y: ty, z: target.location.z }, 1.0, 0.8, 0.2, 0.22, 8, 0.4);
}

function tickWeirdGolems(activeDimensions) {
  if (activeDimensions && system.currentTick - lastGolemReconcileTick >= 120) {
    lastGolemReconcileTick = system.currentTick;
    for (const dim of activeDimensions.values()) {
      try {
        for (const g of dim.getEntities({ type: "weird_mod:weird_golem" })) {
          if (isValidEntity(g)) {
            knownGolems.set(g.id, g);
          }
        }
      } catch {}
    }
  }

  if (knownGolems.size === 0) return;
  const golemSpeedMult = getConfig("golem_speed");
  const desiredSpeed = 0.30 * golemSpeedMult;

  for (const [golemId, golem] of knownGolems.entries()) {
    if (!isValidEntity(golem)) {
      knownGolems.delete(golemId);
      golemStates.delete(golemId);
      continue;
    }
    const state = getGolemState(golem);

    // Update animation countdown
    if (state.excitedTicks > 0) {
      state.excitedTicks--;
      if (state.excitedTicks === 0) {
        state.animType = 0;
        setGolemPropIfChanged(golem, state, "lastExcited", "weird_mod:excited", 0);
        setGolemPropIfChanged(golem, state, "lastAnimType", "weird_mod:anim_type", 0);
      }
    }

    if (state.chaosCooldown > 0) state.chaosCooldown--;

    // Throttled pilot, speed, and crackiness sync (every 4 ticks)
    if (system.currentTick >= state.nextSlowCheckTick) {
      state.nextSlowCheckTick = system.currentTick + 4;
      const pilot = getGolemPilot(golem);
      setGolemPropIfChanged(golem, state, "lastHasPilot", "weird_mod:has_pilot", Boolean(pilot));

      if (state.lastSpeedApplied !== desiredSpeed) {
        try {
          const mov = golem.getComponent(EntityComponentTypes.Movement);
          if (mov) {
            if (Math.abs(mov.currentValue - desiredSpeed) > 1e-4) {
              mov.setCurrentValue(desiredSpeed);
            }
            state.lastSpeedApplied = desiredSpeed;
          }
        } catch {}
      }

      const hp = golem.getComponent(EntityComponentTypes.Health);
      if (hp) {
        updateGolemCrackiness(golem, state, hp);
      }
    }

    if (state.lastHasPilot) continue;

    const dim = golem.dimension;

    // Autonomous chaos attack against nearby hostile mobs (throttled scan every 10 ticks)
    if (state.chaosCooldown <= 0 && system.currentTick >= state.nextEnemyScanTick) {
      state.nextEnemyScanTick = system.currentTick + 10;
      let nearestEnemy = null;
      let nearestDistSq = 18 * 18;
      for (const e of dim.getEntities({ location: golem.location, maxDistance: 18, families: ["monster"] })) {
        if (!isValidEntity(e) || e.typeId === "weird_mod:weird_golem") continue;
        const dSq = vecLenSq(subVec(e.location, golem.location));
        if (dSq < nearestDistSq) {
          nearestDistSq = dSq;
          nearestEnemy = e;
        }
      }
      if (nearestEnemy) {
        let chosen;
        if (nearestDistSq > 8 * 8) {
          chosen = 2; // laser
        } else if (nearestDistSq > 3.5 * 3.5) {
          chosen = Math.random() < 0.5 ? 2 : 3;
        } else {
          chosen = 1 + Math.floor(Math.random() * 3);
          if (chosen === state.lastChaosType) chosen = (chosen % 3) + 1;
        }
        state.chaosCooldown = 45;
        executeGolemChaosAttack(golem, nearestEnemy, chosen);
      }
    }
  }
}

function safeGetBlock(dim, pos) {
  try {
    return dim.getBlock(pos);
  } catch {
    return undefined;
  }
}

const CARDINAL_TO_YAW = {
  south: 0,
  west: 90,
  north: 180,
  east: -90,
};

function getPumpkinDirection(block) {
  try {
    const perm = block.permutation;
    const cardinal = perm.getState("minecraft:cardinal_direction");
    if (typeof cardinal === "string" && cardinal in CARDINAL_TO_YAW) {
      return cardinal;
    }
    const legacy = perm.getState("direction");
    if (legacy === 0) return "south";
    if (legacy === 1) return "west";
    if (legacy === 2) return "north";
    if (legacy === 3) return "east";
  } catch {}
  return undefined;
}

function computeWeirdGolemYaw(body, arm, centerPos, pumpkinDir, player) {
  const px = isValidEntity(player) ? player.location.x : undefined;
  const pz = isValidEntity(player) ? player.location.z : undefined;
  const cx = centerPos.x + 0.5;
  const cz = centerPos.z + 0.5;

  // Arms along East-West (X) -> golem chest faces South (0) or North (180)
  if (arm.x !== 0) {
    if (pumpkinDir === "south") return 0;
    if (pumpkinDir === "north") return 180;
    if (pz !== undefined) return pz >= cz ? 0 : 180;
    return body.z > 0 ? 180 : 0;
  }

  // Arms along North-South (Z) -> golem chest faces East (-90) or West (90)
  if (arm.z !== 0) {
    if (pumpkinDir === "east") return -90;
    if (pumpkinDir === "west") return 90;
    if (px !== undefined) return px >= cx ? -90 : 90;
    return body.x > 0 ? 90 : -90;
  }

  // Sideways on a wall (arms vertical)
  if (pumpkinDir && pumpkinDir in CARDINAL_TO_YAW) {
    return CARDINAL_TO_YAW[pumpkinDir];
  }
  if (px !== undefined && pz !== undefined) {
    const dx = px - cx;
    const dz = pz - cz;
    if (Math.abs(dx) >= Math.abs(dz)) return dx >= 0 ? -90 : 90;
    return dz >= 0 ? 0 : 180;
  }
  if (body.x !== 0) return body.x > 0 ? 90 : -90;
  return body.z > 0 ? 180 : 0;
}

function trySummonWeirdGolem(block, player) {
  if (!block || !WEIRD_GOLEM_HEAD_IDS.has(block.typeId)) return false;
  const dim = block.dimension;
  const { x, y, z } = block.location;
  const pumpkinDir = getPumpkinDirection(block);

  for (const [body, arm] of WEIRD_GOLEM_ORIENTATIONS) {
    const centerPos = { x: x + body.x, y: y + body.y, z: z + body.z };
    const center = safeGetBlock(dim, centerPos);
    if (!center || !COPPER_BULB_IDS.has(center.typeId)) continue;

    const basePos = { x: x + body.x * 2, y: y + body.y * 2, z: z + body.z * 2 };
    const base = safeGetBlock(dim, basePos);
    if (!base || !COPPER_BULB_IDS.has(base.typeId)) continue;

    const arm1Pos = { x: centerPos.x + arm.x, y: centerPos.y + arm.y, z: centerPos.z + arm.z };
    const arm2Pos = { x: centerPos.x - arm.x, y: centerPos.y - arm.y, z: centerPos.z - arm.z };
    const arm1 = safeGetBlock(dim, arm1Pos);
    const arm2 = safeGetBlock(dim, arm2Pos);
    if (!arm1 || !arm2) continue;
    if (!COPPER_BULB_IDS.has(arm1.typeId) || !COPPER_BULB_IDS.has(arm2.typeId)) continue;

    try {
      const yaw = computeWeirdGolemYaw(body, arm, centerPos, pumpkinDir, player);

      block.setType("minecraft:air");
      center.setType("minecraft:air");
      base.setType("minecraft:air");
      arm1.setType("minecraft:air");
      arm2.setType("minecraft:air");

      const minY = Math.min(y, centerPos.y, basePos.y, arm1Pos.y, arm2Pos.y);
      const spawnPos = { x: centerPos.x + 0.5, y: minY + 0.05, z: centerPos.z + 0.5 };
      const spawned = dim.spawnEntity("weird_mod:weird_golem", spawnPos);
      if (isValidEntity(spawned)) {
        try {
          spawned.teleport(spawnPos, { rotation: { x: 0, y: yaw } });
          spawned.setRotation({ x: 0, y: yaw });
        } catch {}
        knownGolems.set(spawned.id, spawned);
      }
      safePlaySound(dim, "block.copper_bulb.turn_on", spawnPos, { volume: 1.0, pitch: 1.2 });
      safePlaySound(dim, "random.levelup", spawnPos, { volume: 0.9, pitch: 1.1 });
      spawnSparkBurst(dim, { x: spawnPos.x, y: spawnPos.y + 1.3, z: spawnPos.z }, 20, 0.8);
      spawnParticleBurst(dim, "minecraft:villager_happy", { x: spawnPos.x, y: spawnPos.y + 1.5, z: spawnPos.z }, 6, 0.6, 0.7, 0.6);
      spawnParticleBurst(dim, "minecraft:totem_particle", { x: spawnPos.x, y: spawnPos.y + 1.3, z: spawnPos.z }, 5, 0.5, 0.6, 0.5);
      return true;
    } catch {}
    return false;
  }
  return false;
}

function trySummonWeirdGolemNearCopperBulb(bulbBlock, player) {
  if (!bulbBlock || !COPPER_BULB_IDS.has(bulbBlock.typeId)) return false;
  const dim = bulbBlock.dimension;
  const { x, y, z } = bulbBlock.location;
  for (const off of COPPER_BULB_TO_HEAD_OFFSETS) {
    const candidate = safeGetBlock(dim, { x: x + off.x, y: y + off.y, z: z + off.z });
    if (candidate && WEIRD_GOLEM_HEAD_IDS.has(candidate.typeId)) {
      if (trySummonWeirdGolem(candidate, player)) return true;
    }
  }
  return false;
}

function ensurePilotHasLaserRemote(player) {
  try {
    const inv = player.getComponent(EntityComponentTypes.Inventory)?.container;
    if (!inv) return;
    for (let i = 0; i < inv.size; i++) {
      const it = inv.getItem(i);
      if (it && it.typeId === "weird_mod:mech_laser_remote") return;
    }
    const eq = player.getComponent(EntityComponentTypes.Equippable);
    if (eq?.getEquipment(EquipmentSlot.Offhand)?.typeId === "weird_mod:mech_laser_remote") return;
    inv.addItem(new ItemStack("weird_mod:mech_laser_remote", 1));
  } catch {}
}

// ---------------------------------------------------------------------------
// Warden Gloves (Charge-Up Piercing Sonic Boom)
// ---------------------------------------------------------------------------
function isWardenGlovesId(typeId) {
  return typeId === "weird_mod:warden_gloves" || typeId === "weird_mod:cloaked_warden_gloves";
}

function isBlazeGauntletsId(typeId) {
  return typeId === "weird_mod:blaze_gauntlets" || typeId === "weird_mod:cloaked_blaze_gauntlets";
}

function isHoldingWardenGloves(player) {
  const held = getMainHandItem(player);
  if (isWardenGlovesId(held?.typeId)) return true;
  try {
    const eq = player.getComponent(EntityComponentTypes.Equippable);
    return isWardenGlovesId(eq?.getEquipment(EquipmentSlot.Offhand)?.typeId);
  } catch {
    return false;
  }
}

function hasCloakedWardenGloves(player) {
  const held = getMainHandItem(player);
  if (held?.typeId === "weird_mod:cloaked_warden_gloves") return true;
  if (held?.typeId === "weird_mod:warden_gloves") return false;
  try {
    const eq = player.getComponent(EntityComponentTypes.Equippable);
    return eq?.getEquipment(EquipmentSlot.Offhand)?.typeId === "weird_mod:cloaked_warden_gloves";
  } catch {
    return false;
  }
}

function fireWardenSonicBoom(player, powerScale) {
  if (!isValidEntity(player) || !(player instanceof Player)) return;
  const dim = player.dimension;
  const ridingGolem = getRidingGolem(player);
  const start = addVec(player.getHeadLocation(), { x: 0, y: -0.25, z: 0 });
  const dir = normalizeVec(player.getViewDirection());
  const range = getConfig("warden_range") * (0.55 + 0.45 * powerScale);
  const end = addVec(start, scaleVec(dir, range));
  const { right, up } = getOrthoBasis(dir);

  const boomSteps = Math.min(36, Math.max(4, Math.ceil(range / 1.8)));
  for (let i = 1; i <= boomSteps; i++) {
    const d = Math.min(range, (i / boomSteps) * range);
    const p = addVec(start, scaleVec(dir, d));
    safeSpawnParticle(dim, "minecraft:sonic_explosion", p);
    const theta = i * 0.85;
    const swirl = addVec(scaleVec(right, Math.cos(theta) * 0.45), scaleVec(up, Math.sin(theta) * 0.45));
    spawnColorDust(dim, addVec(p, swirl), 0.15, 1.0, 0.95, 0.22, 1);
    spawnColorDust(dim, subVec(p, swirl), 0.05, 0.6, 0.65, 0.2, 1);
    if (i % 2 === 0) {
      spawnColorDust(dim, p, 0.08, 0.95, 0.92, 0.24, 1, 0.12, 0.12, 0.12);
    }
  }

  safePlaySound(dim, "mob.warden.sonic_boom", player.location, { volume: 1.6, pitch: 0.95 + 0.15 * powerScale });
  safePlaySound(dim, "mob.warden.roar", player.location, { volume: 0.4, pitch: 1.25 });

  const damage = getConfig("warden_damage") * powerScale;
  const kb = getConfig("warden_knockback") * (0.6 + 0.4 * powerScale);
  const mid = addVec(start, scaleVec(dir, range * 0.5));
  let hits = 0;

  for (const t of dim.getEntities({
    location: mid,
    maxDistance: range * 0.5 + 2.5,
    excludeTypes: NON_COMBAT_TYPES,
  })) {
    if (!isValidEntity(t) || t.id === player.id) continue;
    if (ridingGolem && t.id === ridingGolem.id) continue;
    if (t instanceof Player) {
      const gm = t.getGameMode();
      if (gm === GameMode.Creative || gm === GameMode.Spectator) continue;
    }
    if (t.getComponent(EntityComponentTypes.Health) === undefined) continue;
    const center = { x: t.location.x, y: t.location.y + 0.9, z: t.location.z };
    if (distSqPointToSegment(center, start, end) <= 1.75 * 1.75) {
      try {
        t.applyDamage(damage, { cause: EntityDamageCause.sonicBoom, damagingEntity: player });
      } catch {
        try {
          t.applyDamage(damage, { cause: EntityDamageCause.override, damagingEntity: player });
        } catch {}
      }
      applySafeKnockback(t, dir.x, dir.z, kb, Math.min(0.9, 0.45 * Math.min(2.0, kb * 0.5)));
      spawnColorBurst(dim, center, 0.12, 1.0, 0.92, 0.22, 6, 0.4);
      spawnSparkBurst(dim, center, 5, 0.35);
      hits++;
    }
  }

  // Gentle sonic recoil
  if (!ridingGolem) {
    applySafeKnockback(player, -dir.x, -dir.z, 0.25, 0.08);
  }
  player.onScreenDisplay.setActionBar(hits > 0 ? `§bSONIC BOOM! Hit ${hits}!` : "§bSONIC BOOM!");
  setPlayerCooldown(player.id, "warden_gloves", getConfig("warden_cooldown"));
}

function startWardenCharge(player) {
  if (!isValidEntity(player) || !(player instanceof Player)) return;
  if (player.getGameMode() === GameMode.Spectator) return;
  if (getPlayerCooldown(player.id, "warden_gloves")) return;

  const chargeTicks = Math.max(1, getConfig("warden_charge_ticks"));
  if (chargeTicks <= 1) {
    fireWardenSonicBoom(player, 1.0);
    return;
  }
  if (activeWardenChargers.has(player.id)) return;
  activeWardenChargers.set(player.id, { player, startTick: system.currentTick });
  safePlaySound(player.dimension, "mob.warden.sonic_charge", player.location, { volume: 1.0, pitch: 1.25 });
  safePlaySound(player.dimension, "mob.warden.heartbeat", player.location, { volume: 0.8, pitch: 1.2 });
}

function releaseWardenCharge(player) {
  if (!isValidEntity(player) || !(player instanceof Player)) return;
  const state = activeWardenChargers.get(player.id);
  if (!state) return;
  activeWardenChargers.delete(player.id);
  if (getPlayerCooldown(player.id, "warden_gloves")) return;

  const chargeTicks = Math.max(1, getConfig("warden_charge_ticks"));
  const elapsed = system.currentTick - state.startTick;
  if (elapsed >= Math.max(1, Math.floor(chargeTicks / 2))) {
    fireWardenSonicBoom(player, Math.min(1.0, elapsed / chargeTicks));
  } else {
    player.onScreenDisplay.setActionBar("§3Hold use to charge the Warden Sonic Boom!");
  }
}

function tickWardenChargers() {
  if (activeWardenChargers.size === 0) return;
  for (const [playerId, state] of activeWardenChargers.entries()) {
    const player = state.player;
    if (!isValidEntity(player) || !(player instanceof Player) || !isHoldingWardenGloves(player)) {
      activeWardenChargers.delete(playerId);
      continue;
    }
    const chargeTicks = Math.max(1, getConfig("warden_charge_ticks"));
    const elapsed = system.currentTick - state.startTick;
    const frac = Math.min(1.0, elapsed / chargeTicks);
    const dim = player.dimension;
    if (!hasCloakedWardenGloves(player)) {
      const dir = normalizeVec(player.getViewDirection());
      const center = addVec(addVec(player.getHeadLocation(), scaleVec(dir, 0.85)), { x: 0, y: -0.25, z: 0 });
      const { right, up } = getOrthoBasis(dir);
      const orbitR = 1.1 - 0.78 * frac;
      const ang = elapsed * 0.65;
      for (let i = 0; i < 2; i++) {
        const th = ang + i * Math.PI;
        const p = addVec(center, addVec(scaleVec(right, Math.cos(th) * orbitR), scaleVec(up, Math.sin(th) * orbitR)));
        if (i === 0) {
          spawnColorDust(dim, p, 0.15, 1.0, 0.95, 0.2, 1);
        } else {
          spawnColorDust(dim, p, 0.05, 0.6, 0.65, 0.18, 1);
        }
        if (elapsed % 2 === 0) {
          spawnColorDust(dim, p, 0.12, 1.0, 0.92, 0.18, 1);
        }
      }
      if (elapsed % 3 === 0) {
        spawnColorBurst(dim, center, 0.15, 1.0, 0.95, 0.18, 3, 0.2);
      }
    }
    if (elapsed > 0 && elapsed % 6 === 0) {
      safePlaySound(dim, "mob.warden.heartbeat", player.location, { volume: 0.7, pitch: 1.0 + 0.55 * frac });
    }
    const filled = Math.round(frac * 8);
    player.onScreenDisplay.setActionBar(`§bSonic Boom [${"█".repeat(filled)}${"░".repeat(8 - filled)}]`);
    if (elapsed >= chargeTicks) {
      activeWardenChargers.delete(playerId);
      fireWardenSonicBoom(player, 1.0);
    }
  }
}

// ---------------------------------------------------------------------------
// Blaze Gauntlets (Charge-Up 3x Fire Charge Volley)
// ---------------------------------------------------------------------------
const BLAZE_BURST_GAP_TICKS = 4;

function isHoldingBlazeGauntlets(player) {
  const held = getMainHandItem(player);
  if (isBlazeGauntletsId(held?.typeId)) return true;
  try {
    const eq = player.getComponent(EntityComponentTypes.Equippable);
    return isBlazeGauntletsId(eq?.getEquipment(EquipmentSlot.Offhand)?.typeId);
  } catch {
    return false;
  }
}

function hasCloakedBlazeGauntlets(player) {
  const held = getMainHandItem(player);
  if (held?.typeId === "weird_mod:cloaked_blaze_gauntlets") return true;
  if (held?.typeId === "weird_mod:blaze_gauntlets") return false;
  try {
    const eq = player.getComponent(EntityComponentTypes.Equippable);
    return eq?.getEquipment(EquipmentSlot.Offhand)?.typeId === "weird_mod:cloaked_blaze_gauntlets";
  } catch {
    return false;
  }
}

function fireBlazeVolleyShot(player, shotIndex, burstCount) {
  if (!isValidEntity(player) || !(player instanceof Player)) return;
  const dim = player.dimension;
  const dir = normalizeVec(player.getViewDirection());
  const { right, up } = getOrthoBasis(dir);
  const side = shotIndex % 2 === 0 ? 0.30 : -0.30;
  const forwardDist = getRidingGolem(player) ? 1.35 : 0.85;
  const eye = player.getHeadLocation();
  const muzzle = addVec(
    addVec(addVec(eye, scaleVec(dir, forwardDist)), scaleVec(right, side)),
    { x: 0, y: -0.18, z: 0 }
  );
  const targetPoint = addVec(eye, scaleVec(dir, 24.0));
  let shotDir = normalizeVec(subVec(targetPoint, muzzle));
  if (burstCount > 3) {
    const spreadX = (Math.random() - 0.5) * 0.055;
    const spreadY = (Math.random() - 0.5) * 0.04;
    shotDir = normalizeVec(addVec(addVec(shotDir, scaleVec(right, spreadX)), scaleVec(up, spreadY)));
  }

  const speed = getConfig("blaze_speed");
  try {
    const fb = dim.spawnEntity("minecraft:small_fireball", muzzle);
    const proj = fb.getComponent(EntityComponentTypes.Projectile);
    if (proj) {
      proj.owner = player;
      proj.shoot(scaleVec(shotDir, speed), { uncertainty: 0 });
    }
  } catch {}

  safeSpawnParticle(dim, "minecraft:basic_flame_particle", muzzle);
  spawnColorBurst(dim, muzzle, 1.0, 0.35, 0.0, 0.2, 4, 0.16);
  safePlaySound(dim, "mob.blaze.shoot", player.location, { volume: 0.95, pitch: 1.05 + 0.08 * (shotIndex % 3) });
  player.onScreenDisplay.setActionBar(`§6🔥 BLAZE VOLLEY! (${shotIndex + 1}/${burstCount})`);
}

function startBlazeCharge(player) {
  if (!isValidEntity(player) || !(player instanceof Player)) return;
  if (player.getGameMode() === GameMode.Spectator) return;
  if (getPlayerCooldown(player.id, "blaze_gauntlets")) return;

  if (activeBlazeChargers.has(player.id)) return;
  activeBlazeChargers.set(player.id, { player, startTick: system.currentTick, shotsFired: 0 });
  safePlaySound(player.dimension, "mob.blaze.ambient", player.location, { volume: 0.75, pitch: 1.25 });
  safePlaySound(player.dimension, "fire.fire", player.location, { volume: 0.65, pitch: 1.35 });
}

function releaseBlazeCharge(player) {
  if (!isValidEntity(player) || !(player instanceof Player)) return;
  const state = activeBlazeChargers.get(player.id);
  if (!state) return;
  activeBlazeChargers.delete(player.id);

  if (state.shotsFired > 0) {
    if (!getPlayerCooldown(player.id, "blaze_gauntlets")) {
      setPlayerCooldown(player.id, "blaze_gauntlets", getConfig("blaze_cooldown"));
    }
  } else {
    player.onScreenDisplay.setActionBar(`§6Hold use to blast ${getConfig("blaze_burst_count")} Fire Charges!`);
  }
}

function tickBlazeChargers() {
  if (activeBlazeChargers.size === 0) return;
  for (const [playerId, state] of activeBlazeChargers.entries()) {
    const player = state.player;
    if (!isValidEntity(player) || !(player instanceof Player) || !isHoldingBlazeGauntlets(player)) {
      if (state.shotsFired > 0 && isValidEntity(player)) {
        setPlayerCooldown(player.id, "blaze_gauntlets", getConfig("blaze_cooldown"));
      }
      activeBlazeChargers.delete(playerId);
      continue;
    }

    const chargeTicks = Math.max(1, getConfig("blaze_charge_ticks"));
    const burstCount = Math.max(1, getConfig("blaze_burst_count"));
    const elapsed = system.currentTick - state.startTick;
    const dim = player.dimension;

    if (elapsed < chargeTicks) {
      const frac = Math.min(1.0, elapsed / chargeTicks);
      if (!hasCloakedBlazeGauntlets(player)) {
        const dir = normalizeVec(player.getViewDirection());
        const center = addVec(addVec(player.getHeadLocation(), scaleVec(dir, 0.85)), { x: 0, y: -0.2, z: 0 });
        const { right, up } = getOrthoBasis(dir);
        const orbitR = 0.72 - 0.35 * frac;
        const ang = elapsed * 0.9;
        for (let i = 0; i < 2; i++) {
          const th = ang + i * Math.PI;
          const p = addVec(center, addVec(scaleVec(right, Math.cos(th) * orbitR), scaleVec(up, Math.sin(th) * orbitR)));
          if (i === 0) {
            spawnColorDust(dim, p, 1.0, 0.35, 0.0, 0.22, 1);
          } else {
            spawnColorDust(dim, p, 1.0, 0.86, 0.37, 0.2, 1);
          }
          safeSpawnParticle(dim, "minecraft:basic_flame_particle", p);
        }
        if (elapsed % 2 === 0) {
          safeSpawnParticle(dim, "minecraft:basic_smoke_particle", center);
        }
      }
      if (elapsed > 0 && elapsed % 6 === 0) {
        safePlaySound(dim, "fire.fire", player.location, { volume: 0.55, pitch: 1.0 + 0.55 * frac });
      }
      const filled = Math.round(frac * 8);
      player.onScreenDisplay.setActionBar(`§6🔥 Heating Blaze Volley [${"█".repeat(filled)}${"░".repeat(8 - filled)}]`);
      continue;
    }

    const burstOffset = elapsed - chargeTicks;
    if (burstOffset % BLAZE_BURST_GAP_TICKS !== 0) continue;

    const shotIndex = Math.floor(burstOffset / BLAZE_BURST_GAP_TICKS);
    if (shotIndex < burstCount) {
      fireBlazeVolleyShot(player, shotIndex, burstCount);
      state.shotsFired = shotIndex + 1;
    }
    if (shotIndex + 1 >= burstCount) {
      activeBlazeChargers.delete(playerId);
      setPlayerCooldown(player.id, "blaze_gauntlets", getConfig("blaze_cooldown"));
    }
  }
}

// ---------------------------------------------------------------------------
// Jetpack (Ultra-Speed Twin-Thruster Flight + Level Hyper-Turbo)
// ---------------------------------------------------------------------------
function isWearingJetpack(player) {
  try {
    const eq = player.getComponent(EntityComponentTypes.Equippable);
    const id = eq?.getEquipment(EquipmentSlot.Chest)?.typeId;
    return id === "weird_mod:jetpack" || id === "weird_mod:invisible_jetpack";
  } catch {
    return false;
  }
}

function spawnJetpackMachRing(dim, player, dir) {
  const center = subVec(addVec(player.location, { x: 0, y: 0.9, z: 0 }), scaleVec(dir, 0.8));
  const { right, up } = getOrthoBasis(dir);
  const points = 10;
  const r = 1.0;
  for (let i = 0; i < points; i++) {
    const a = (Math.PI * 2 * i) / points;
    const p = addVec(center, addVec(scaleVec(right, Math.cos(a) * r), scaleVec(up, Math.sin(a) * r)));
    safeSpawnParticle(dim, "minecraft:basic_smoke_particle", p);
    spawnColorDust(dim, p, 0.17, 0.93, 1.0, 0.22, 1);
  }
}

function tickJetpackPlayer(player) {
  if (!isValidEntity(player) || player.getGameMode() === GameMode.Spectator) {
    jetpackStates.delete(player.id);
    return;
  }
  if (!isWearingJetpack(player) || getRidingGolem(player)) {
    jetpackStates.delete(player.id);
    return;
  }

  let state = jetpackStates.get(player.id);
  if (!state) {
    state = {
      wasThrusting: false,
      wasTurbo: false,
      wasJumpPressed: false,
      lastJumpTapTick: -999,
      turboLatched: false,
      forwardAirTicks: 0,
      idleAirTicks: 0,
      groundTicks: 0,
      activeTicks: 0,
      lastPos: player.location,
    };
    jetpackStates.set(player.id, state);
  }

  let jumpPressed = false;
  let moveX = 0;
  let moveY = 0;
  try {
    jumpPressed = player.inputInfo.getButtonState(InputButton.Jump) === ButtonState.Pressed;
    const mv = player.inputInfo.getMovementVector();
    moveX = mv.x;
    moveY = mv.y;
  } catch {}

  const tick = system.currentTick;
  const hasMove = Math.abs(moveX) > 0.05 || Math.abs(moveY) > 0.05;
  const movingForward = moveY > 0.25;
  const isSneaking = Boolean(player.isSneaking);
  const onGround = Boolean(player.isOnGround);
  const isCreativeFly = Boolean(player.isFlying);
  const isSprinting = Boolean(player.isSprinting);
  const turboDelay = Math.max(0, getConfig("jetpack_turbo_delay"));

  if (onGround) {
    state.groundTicks += 1;
  } else {
    state.groundTicks = 0;
  }

  // Track how long player holds Forward while airborne (Bedrock cannot read the Sprint key in mid-air/Creative flight!)
  if (!onGround && !isSneaking && movingForward) {
    state.forwardAirTicks += 1;
  } else if (isSneaking || state.groundTicks >= 4 || !hasMove) {
    state.forwardAirTicks = 0;
  }

  // Double-tap Jump in the air (Survival only — in Creative, double-tap Jump turns off Creative flying!)
  const jumpJustPressed = jumpPressed && !state.wasJumpPressed;
  state.wasJumpPressed = jumpPressed;
  let justLatchedTurbo = false;
  if (jumpJustPressed) {
    if (!onGround && !isCreativeFly && tick - state.lastJumpTapTick <= 14) {
      if (!state.turboLatched) {
        state.turboLatched = true;
        justLatchedTurbo = true;
      }
      state.idleAirTicks = 0;
      state.lastJumpTapTick = -999;
    } else {
      state.lastJumpTapTick = tick;
    }
  }

  // Auto-Afterburner: engages reliably after holding Forward for jetpack_turbo_delay ticks (default 0.7s, 0 = instant!),
  // OR immediately when sprint-jumping off the ground.
  if (
    (isSprinting && (hasMove || jumpPressed || !onGround)) ||
    (!onGround && !isSneaking && movingForward && state.forwardAirTicks >= turboDelay)
  ) {
    if (!state.turboLatched) justLatchedTurbo = true;
    state.turboLatched = true;
    state.idleAirTicks = 0;
    state.groundTicks = 0;
  } else if (isSneaking || (state.groundTicks >= 4 && !isSprinting)) {
    state.turboLatched = false;
    state.idleAirTicks = 0;
    state.forwardAirTicks = 0;
  } else if (!hasMove && !jumpPressed) {
    state.idleAirTicks += 1;
    if (state.idleAirTicks > 12) {
      state.turboLatched = false;
      state.forwardAirTicks = 0;
    }
  } else {
    state.idleAirTicks = 0;
  }

  if (justLatchedTurbo) {
    safePlaySound(player.dimension, "wind_charge.burst", player.location, { volume: 0.75, pitch: 1.5 });
  }

  const wantTurbo = (isSprinting || state.turboLatched) && (hasMove || jumpPressed || !onGround);
  const look = normalizeVec(player.getViewDirection());
  const hLen = Math.hypot(look.x, look.z);
  const fwd = hLen > 1e-4 ? { x: look.x / hLen, z: look.z / hLen } : { x: 0, z: 1 };
  const right = { x: -fwd.z, z: fwd.x };

  let dirX = fwd.x * moveY - right.x * moveX;
  let dirZ = fwd.z * moveY - right.z * moveX;
  const dirLen = Math.hypot(dirX, dirZ);
  if (dirLen > 1e-4) {
    dirX /= dirLen;
    dirZ /= dirLen;
  } else {
    dirX = fwd.x;
    dirZ = fwd.z;
  }

  const baseSpeed = getConfig("jetpack_speed");
  const turboMult = wantTurbo ? getConfig("jetpack_turbo") : 1.0;
  const climbSpeed = getConfig("jetpack_climb");
  const vel = player.getVelocity();

  let thrusting = false;
  if (isCreativeFly) {
    if (hasMove || jumpPressed || isSneaking || state.turboLatched) {
      thrusting = true;
      if (wantTurbo && hasMove) {
        const hTarget = Math.min(2.8, baseSpeed * 0.44 * turboMult);
        const dvx = dirX * hTarget - vel.x;
        const dvz = dirZ * hTarget - vel.z;
        const vy = jumpPressed ? Math.min(1.0, climbSpeed * 0.48) : (isSneaking ? -0.45 : 0.0);
        try {
          player.applyKnockback({ x: dvx * 0.9, z: dvz * 0.9 }, vy);
        } catch {}
      }
    }
  } else if (jumpPressed) {
    thrusting = true;
    const hTarget = hasMove ? Math.min(2.8, baseSpeed * 0.46 * turboMult) : 0;
    let yTarget;
    if (!hasMove) {
      yTarget = Math.min(1.4, climbSpeed * 0.56 * (wantTurbo ? 1.35 : 1.0));
    } else if (look.y > 0.12) {
      yTarget = Math.min(1.35, Math.max(0.24, look.y * baseSpeed * 0.48 * turboMult));
    } else {
      yTarget = 0.16;
    }
    const desiredVx = dirX * hTarget;
    const desiredVz = dirZ * hTarget;
    const dvx = desiredVx - vel.x;
    const dvz = desiredVz - vel.z;
    const dvLen = Math.hypot(dvx, dvz);
    try {
      player.applyKnockback({ x: dvLen > 1e-4 ? dvx * 0.85 : 0, z: dvLen > 1e-4 ? dvz * 0.85 : 0 }, Math.max(0.08, yTarget));
    } catch {}
  } else if (!onGround && !isSneaking && wantTurbo && hasMove) {
    // Level HYPER-TURBO cruise: cancels gravity so turbo never drops altitude!
    thrusting = true;
    const hTarget = Math.min(2.8, baseSpeed * 0.46 * turboMult);
    const dvx = dirX * hTarget - vel.x;
    const dvz = dirZ * hTarget - vel.z;
    try {
      player.applyKnockback({ x: dvx * 0.88, z: dvz * 0.88 }, Math.max(0.06, 0.085 - vel.y * 0.4));
    } catch {}
  } else if (!onGround && !isSneaking) {
    // Smooth zero-fall-damage hover landing
    if (vel.y < -0.15) {
      try {
        player.addEffect("slow_falling", 12, { amplifier: 0, showParticles: false });
      } catch {}
    }
  }

  const turbo = thrusting && wantTurbo;
  const now = player.location;
  const blocksPerSec = Math.round(Math.sqrt(vecLenSq(subVec(now, state.lastPos))) * 20);
  state.lastPos = now;

  if (thrusting) {
    const dim = player.dimension;
    const yawRad = (player.getRotation().y * Math.PI) / 180;
    const backX = Math.sin(yawRad) * 0.32;
    const backZ = -Math.cos(yawRad) * 0.32;
    const sideX = Math.cos(yawRad) * 0.22;
    const sideZ = Math.sin(yawRad) * 0.22;
    const ny = now.y + 0.78;
    const lPos = { x: now.x + backX + sideX, y: ny, z: now.z + backZ + sideZ };
    const rPos = { x: now.x + backX - sideX, y: ny, z: now.z + backZ - sideZ };

    if (turbo) {
      safeSpawnParticle(dim, "minecraft:blue_flame_particle", lPos);
      safeSpawnParticle(dim, "minecraft:blue_flame_particle", rPos);
      safeSpawnParticle(dim, "weird_mod:electric_spark", lPos);
      safeSpawnParticle(dim, "weird_mod:electric_spark", rPos);
      spawnColorDust(dim, lPos, 0.17, 0.93, 1.0, 0.2, 1);
      spawnColorDust(dim, rPos, 0.17, 0.93, 1.0, 0.2, 1);
      if (state.activeTicks % 6 === 0) {
        spawnJetpackMachRing(dim, player, look);
      }
    } else if (state.activeTicks % 2 === 0) {
      safeSpawnParticle(dim, "minecraft:basic_flame_particle", lPos);
      safeSpawnParticle(dim, "minecraft:basic_flame_particle", rPos);
      safeSpawnParticle(dim, "minecraft:basic_smoke_particle", { x: lPos.x, y: ny - 0.1, z: lPos.z });
      safeSpawnParticle(dim, "minecraft:basic_smoke_particle", { x: rPos.x, y: ny - 0.1, z: rPos.z });
    }

    if (!state.wasThrusting) {
      safePlaySound(dim, "firework.launch", now, { volume: 0.65, pitch: 1.25 });
    }
    if (turbo && !state.wasTurbo && !justLatchedTurbo) {
      safePlaySound(dim, "wind_charge.burst", now, { volume: 0.75, pitch: 1.45 });
    }
    if (state.activeTicks % 6 === 0) {
      safePlaySound(dim, "mob.blaze.ambient", now, { volume: turbo ? 0.35 : 0.22, pitch: turbo ? 1.75 : 1.35 });
    }
    if (state.activeTicks % 2 === 0 || justLatchedTurbo) {
      if (turbo) {
        player.onScreenDisplay.setActionBar(`§b§l⚡ ULTRA TURBO  ${blocksPerSec} bl/s!! ⚡`);
      } else if (turboDelay > 0 && state.forwardAirTicks > 0) {
        const filled = Math.min(6, Math.round((state.forwardAirTicks / turboDelay) * 6));
        player.onScreenDisplay.setActionBar(
          `§6JETPACK  ${blocksPerSec} bl/s  §b[TURBO ${"█".repeat(filled)}${"░".repeat(6 - filled)}]`
        );
      } else {
        player.onScreenDisplay.setActionBar(
          `§6JETPACK  ${blocksPerSec} bl/s  §7[Hold Forward for TURBO]`
        );
      }
    }
    state.activeTicks++;
  } else {
    state.activeTicks = 0;
  }
  state.wasThrusting = thrusting;
  state.wasTurbo = turbo;
}

// ---------------------------------------------------------------------------
// Sun & Moon Wand (Smooth Day/Night Sky Spin + Sunlight Blast / Night Vision)
// ---------------------------------------------------------------------------
function handleSunMoonWandUse(player) {
  if (!isValidEntity(player) || !(player instanceof Player)) return;
  if (getPlayerCooldown(player.id, "sun_moon_wand")) return;

  const dim = player.dimension;
  if (dim.id !== "minecraft:overworld") {
    safePlaySound(dim, "chime.amethyst_block", player.location, { volume: 0.7, pitch: 0.7 });
    player.onScreenDisplay.setActionBar("§eTake the Sun & Moon Wand to the Overworld to spin the sky!");
    return;
  }

  let timeOfDay = 0;
  try {
    timeOfDay = ((world.getTimeOfDay() % 24000) + 24000) % 24000;
  } catch {}

  let toNight;
  if (activeSkySpin) {
    toNight = !activeSkySpin.toNight;
  } else {
    const currentlyDay = timeOfDay < 12500 || timeOfDay >= 23500;
    toNight = currentlyDay;
  }

  const targetMod = toNight ? 14000 : 1000;
  let forwardDelta = ((targetMod - timeOfDay) % 24000 + 24000) % 24000;
  if (forwardDelta < 600) {
    forwardDelta += 24000;
  }

  const durationTicks = Math.max(1, getConfig("sky_spin_ticks"));
  activeSkySpin = {
    casterId: player.id,
    startTime: timeOfDay,
    forwardDelta,
    totalTicks: durationTicks,
    toNight,
    elapsed: 0,
  };

  safePlaySound(dim, "block.enchanting_table.use", player.location, { volume: 0.85, pitch: toNight ? 0.9 : 1.25 });
  safePlaySound(dim, "chime.amethyst_block", player.location, { volume: 0.8, pitch: toNight ? 0.95 : 1.35 });
  player.onScreenDisplay.setActionBar(
    toNight ? "§dTurning Day into Night..." : "§6Turning Night into Day..."
  );

  const cd = getConfig("time_wand_cooldown");
  if (cd > 0) setPlayerCooldown(player.id, "sun_moon_wand", cd);

  if (durationTicks === 1) {
    const spin = activeSkySpin;
    activeSkySpin = null;
    stepSkySpin(spin);
  }
}

function triggerSunrise(caster) {
  const dim = caster.dimension;
  const cx = caster.location.x;
  const cy = caster.location.y + 1.0;
  const cz = caster.location.z;

  safePlaySound(dim, "beacon.activate", caster.location, { volume: 0.9, pitch: 1.25 });
  safePlaySound(dim, "block.bell.hit", caster.location, { volume: 0.75, pitch: 1.35 });

  for (let i = 0; i < 16; i++) {
    const angle = (Math.PI * 2 * i) / 16;
    const rx = cx + Math.cos(angle) * 2.4;
    const rz = cz + Math.sin(angle) * 2.4;
    const pt = { x: rx, y: cy, z: rz };
    safeSpawnParticle(dim, "minecraft:endrod", pt);
    safeSpawnParticle(dim, "minecraft:basic_flame_particle", pt);
    if (i % 2 === 0) {
      spawnColorDust(dim, { x: rx, y: cy + 0.2, z: rz }, 1.0, 0.85, 0.23, 0.26, 1, 0.15, 0.15, 0.15);
    } else {
      spawnColorDust(dim, { x: rx, y: cy + 0.2, z: rz }, 1.0, 0.62, 0.11, 0.26, 1, 0.15, 0.15, 0.15);
    }
  }

  let blasted = 0;
  const radius = getConfig("sun_blast_radius");
  if (radius > 0) {
    try {
      for (const mob of dim.getEntities({
        location: caster.location,
        maxDistance: radius,
        excludeTypes: NON_COMBAT_TYPES,
      })) {
        if (!isValidEntity(mob) || mob instanceof Player) continue;
        const tf = mob.getComponent(EntityComponentTypes.TypeFamily);
        const isUndead = tf && (tf.hasTypeFamily("undead") || tf.hasTypeFamily("phantom"));
        if (!isUndead) continue;
        try {
          mob.setOnFire(8, true);
          mob.applyDamage(6, { cause: EntityDamageCause.fire, damagingEntity: caster });
        } catch {}
        const my = mob.location.y + 0.9;
        spawnParticleBurst(dim, "minecraft:basic_flame_particle", { x: mob.location.x, y: my, z: mob.location.z }, 5, 0.3, 0.4, 0.3);
        safeSpawnParticle(dim, "minecraft:endrod", { x: mob.location.x, y: my + 0.3, z: mob.location.z });
        blasted++;
      }
    } catch {}
  }

  caster.onScreenDisplay.setActionBar(
    blasted > 0 ? `§6☀ SUNRISE! Sunlight blasted ${blasted} undead!` : "§6☀ SUNRISE!"
  );
}

function triggerMoonrise(caster) {
  const dim = caster.dimension;
  const cx = caster.location.x;
  const cy = caster.location.y + 1.0;
  const cz = caster.location.z;

  safePlaySound(dim, "beacon.deactivate", caster.location, { volume: 0.85, pitch: 1.15 });
  safePlaySound(dim, "chime.amethyst_block", caster.location, { volume: 1.0, pitch: 1.3 });

  for (let i = 0; i < 16; i++) {
    const angle = (Math.PI * 2 * i) / 16;
    const rx = cx + Math.cos(angle) * 2.4;
    const rz = cz + Math.sin(angle) * 2.4;
    const pt = { x: rx, y: cy, z: rz };
    safeSpawnParticle(dim, "minecraft:endrod", pt);
    if (i % 2 === 0) {
      spawnColorDust(dim, { x: rx, y: cy + 0.2, z: rz }, 0.42, 0.48, 1.0, 0.26, 1, 0.15, 0.15, 0.15);
    } else {
      spawnColorDust(dim, { x: rx, y: cy + 0.2, z: rz }, 0.76, 0.53, 1.0, 0.26, 1, 0.15, 0.15, 0.15);
    }
  }

  const seconds = getConfig("night_vision_seconds");
  if (seconds > 0) {
    for (const p of world.getAllPlayers()) {
      if (!isValidEntity(p) || p.dimension.id !== dim.id) continue;
      if (vecLenSq(subVec(p.location, caster.location)) <= 16 * 16) {
        try {
          p.addEffect("night_vision", seconds * 20, { amplifier: 0, showParticles: true });
        } catch {}
      }
    }
  }

  caster.onScreenDisplay.setActionBar(
    seconds > 0 ? "§b🌙 MOONRISE! Night Vision activated!" : "§b🌙 MOONRISE!"
  );
}

function stepSkySpin(spin) {
  spin.elapsed += 1;
  const u = Math.min(1.0, spin.elapsed / spin.totalTicks);
  const eased = u * u * (3.0 - 2.0 * u);
  const complete = spin.elapsed >= spin.totalTicks;
  const rawTime = complete
    ? spin.startTime + spin.forwardDelta
    : spin.startTime + Math.round(spin.forwardDelta * eased);
  try {
    world.setTimeOfDay(((rawTime % 24000) + 24000) % 24000);
  } catch {}

  const caster = world.getAllPlayers().find((p) => isValidEntity(p) && p.id === spin.casterId);
  if (caster && caster.dimension.id === "minecraft:overworld") {
    const dim = caster.dimension;
    const angle = spin.elapsed * 0.55;
    const height = 0.3 + 2.1 * u;
    for (let arm = 0; arm < 2; arm++) {
      const th = angle + arm * Math.PI;
      const pt = {
        x: caster.location.x + Math.cos(th) * 1.15,
        y: caster.location.y + height,
        z: caster.location.z + Math.sin(th) * 1.15,
      };
      if (spin.toNight) {
        spawnColorDust(dim, pt, 0.42, 0.48, 1.0, 0.24, 1);
        spawnColorDust(dim, pt, 0.76, 0.53, 1.0, 0.2, 1);
      } else {
        spawnColorDust(dim, pt, 1.0, 0.85, 0.23, 0.24, 1);
        spawnColorDust(dim, pt, 1.0, 0.62, 0.11, 0.2, 1);
      }
      if (arm === 0) {
        safeSpawnParticle(dim, "minecraft:endrod", pt);
      }
    }
    if (!complete && spin.elapsed % 8 === 0) {
      safePlaySound(dim, "chime.amethyst_block", caster.location, { volume: 0.65, pitch: 0.85 + 0.85 * u });
    }
    if (complete) {
      if (spin.toNight) triggerMoonrise(caster);
      else triggerSunrise(caster);
    }
  }
  return complete;
}

function tickSkySpins() {
  if (!activeSkySpin) return;
  if (stepSkySpin(activeSkySpin)) {
    activeSkySpin = null;
  }
}

// ---------------------------------------------------------------------------
// Fire TNT & Bouncing Fireball Storm
// ---------------------------------------------------------------------------
function primeFireTnt(dim, blockLoc, owner, fuseOverride) {
  const spawnPos = { x: blockLoc.x + 0.5, y: blockLoc.y + 0.01, z: blockLoc.z + 0.5 };
  let ent = null;
  try {
    ent = dim.spawnEntity("weird_mod:primed_fire_tnt", spawnPos);
  } catch {
    return;
  }
  const fuse = fuseOverride ?? getConfig("fire_tnt_fuse");
  const ang = Math.random() * Math.PI * 2;
  try {
    ent.applyImpulse({ x: -Math.sin(ang) * 0.02, y: 0.2, z: -Math.cos(ang) * 0.02 });
  } catch {}
  safePlaySound(dim, "random.fuse", spawnPos, { volume: 1.0, pitch: 1.0 });
  activePrimedFireTnts.push({
    entity: ent,
    dim,
    owner: isValidEntity(owner) ? owner : undefined,
    fuse,
    maxFuse: fuse,
    lastPos: spawnPos,
    age: 0,
  });
}

function explodeFireTnt(entry) {
  const dim = entry.dim;
  const pos = isValidEntity(entry.entity) ? entry.entity.location : entry.lastPos;
  if (isValidEntity(entry.entity)) {
    try {
      entry.entity.remove();
    } catch {}
  }

  const power = getConfig("fire_tnt_power");
  try {
    dim.createExplosion({ x: pos.x, y: pos.y + 0.0625, z: pos.z }, power, {
      causesFire: true,
      breaksBlocks: true,
      source: isValidEntity(entry.owner) ? entry.owner : undefined,
    });
  } catch {}

  const fireRadius = power * 1.8;
  try {
    for (const mob of dim.getEntities({
      location: pos,
      maxDistance: fireRadius,
      excludeTypes: NON_COMBAT_TYPES,
    })) {
      if (!isValidEntity(mob)) continue;
      try {
        mob.setOnFire(6, true);
      } catch {}
    }
  } catch {}

  const count = Math.min(40, Math.max(0, getConfig("fire_tnt_fireballs")));
  for (let i = 0; i < count; i++) {
    const baseAngle = (Math.PI * 2 * i) / Math.max(1, count);
    const angle = baseAngle + (Math.random() - 0.5) * 0.35;
    const hSpeed = 0.28 + Math.random() * 0.4;
    const vy = 0.42 + Math.random() * 0.36;
    const startPos = { x: pos.x, y: pos.y + 0.65, z: pos.z };
    let fb = null;
    try {
      fb = dim.spawnEntity("weird_mod:fire_tnt_fireball", startPos);
    } catch {}
    if (fb) {
      activeFireTntFireballs.push({
        entity: fb,
        dim,
        ownerId: isValidEntity(entry.owner) ? entry.owner.id : "",
        pos: startPos,
        vel: { x: Math.cos(angle) * hSpeed, y: vy, z: Math.sin(angle) * hSpeed },
        bouncesLeft: 2,
        age: 0,
      });
    }
  }

  spawnParticleBurst(dim, "minecraft:basic_flame_particle", { x: pos.x, y: pos.y + 0.6, z: pos.z }, 24, power * 0.45, 0.9, power * 0.45);
  spawnParticleBurst(dim, "minecraft:lava_particle", { x: pos.x, y: pos.y + 0.6, z: pos.z }, 14, power * 0.35, 0.7, power * 0.35);
  spawnParticleBurst(dim, "minecraft:basic_smoke_particle", { x: pos.x, y: pos.y + 0.9, z: pos.z }, 12, power * 0.4, 0.8, power * 0.4);
  safePlaySound(dim, "mob.blaze.shoot", pos, { volume: 1.4, pitch: 0.65 });
}

function tickPrimedFireTnts() {
  for (let i = activePrimedFireTnts.length - 1; i >= 0; i--) {
    const entry = activePrimedFireTnts[i];
    if (isValidEntity(entry.entity)) {
      entry.lastPos = entry.entity.location;
      const shouldFlash = entry.fuse <= 20 ? entry.age % 4 < 2 : entry.age % 10 < 5;
      try {
        entry.entity.setProperty("weird_mod:flash", shouldFlash);
      } catch {}
    }
    entry.fuse -= 1;
    entry.age += 1;

    if (entry.fuse <= 0) {
      activePrimedFireTnts.splice(i, 1);
      explodeFireTnt(entry);
    } else if (entry.age % 2 === 0) {
      const p = entry.lastPos;
      safeSpawnParticle(entry.dim, "minecraft:basic_flame_particle", {
        x: p.x + randJitter(0.2),
        y: p.y + 1.05,
        z: p.z + randJitter(0.2),
      });
      safeSpawnParticle(entry.dim, "minecraft:basic_smoke_particle", {
        x: p.x,
        y: p.y + 1.05,
        z: p.z,
      });
      if (entry.age % 4 === 0) {
        safeSpawnParticle(entry.dim, "minecraft:lava_particle", { x: p.x, y: p.y + 1.05, z: p.z });
      }
    }
  }
}

function tryPlaceFireAt(dim, loc) {
  try {
    const b = dim.getBlock({ x: Math.floor(loc.x), y: Math.floor(loc.y), z: Math.floor(loc.z) });
    if (b && b.isAir) {
      b.setType("minecraft:fire");
    }
  } catch {}
}

function tickFireTntFireballs() {
  for (let i = activeFireTntFireballs.length - 1; i >= 0; i--) {
    const fb = activeFireTntFireballs[i];
    fb.age += 1;
    if (!isValidEntity(fb.entity) || fb.age > 120) {
      if (isValidEntity(fb.entity)) {
        try {
          fb.entity.remove();
        } catch {}
      }
      activeFireTntFireballs.splice(i, 1);
      continue;
    }

    fb.vel.y -= 0.045;
    const stepLen = Math.hypot(fb.vel.x, fb.vel.y, fb.vel.z);
    const dir = stepLen > 1e-4 ? { x: fb.vel.x / stepLen, y: fb.vel.y / stepLen, z: fb.vel.z / stepLen } : { x: 0, y: -1, z: 0 };
    const nextPos = { x: fb.pos.x + fb.vel.x, y: fb.pos.y + fb.vel.y, z: fb.pos.z + fb.vel.z };

    // Entity hit check
    let hitEntity = false;
    try {
      for (const victim of fb.dim.getEntities({
        location: nextPos,
        maxDistance: 0.9,
        excludeTypes: NON_COMBAT_TYPES,
      })) {
        if (!isValidEntity(victim) || victim.id === fb.ownerId) continue;
        if (victim.typeId === "weird_mod:primed_fire_tnt" || victim.typeId === "weird_mod:fire_tnt_fireball") continue;
        if (victim.getComponent(EntityComponentTypes.Health) === undefined) continue;
        try {
          victim.setOnFire(5, true);
          victim.applyDamage(6, { cause: EntityDamageCause.fire });
        } catch {}
        const my = victim.location.y + 0.9;
        spawnParticleBurst(fb.dim, "minecraft:basic_flame_particle", { x: victim.location.x, y: my, z: victim.location.z }, 8, 0.3, 0.35, 0.3);
        spawnParticleBurst(fb.dim, "minecraft:lava_particle", { x: victim.location.x, y: my, z: victim.location.z }, 4, 0.2, 0.25, 0.2);
        hitEntity = true;
        break;
      }
    } catch {}
    if (hitEntity) {
      try {
        fb.entity.remove();
      } catch {}
      activeFireTntFireballs.splice(i, 1);
      continue;
    }

    // Block collision & bounce check
    let blockHit = null;
    try {
      if (stepLen > 0.01) {
        blockHit = fb.dim.getBlockFromRay(fb.pos, dir, {
          maxDistance: stepLen + 0.22,
          includePassableBlocks: false,
          includeLiquidBlocks: false,
        });
      }
    } catch {}

    if (blockHit) {
      const hitLoc = {
        x: blockHit.block.location.x + blockHit.faceLocation.x,
        y: blockHit.block.location.y + blockHit.faceLocation.y,
        z: blockHit.block.location.z + blockHit.faceLocation.z,
      };
      const face = blockHit.face;
      let nx = 0, ny = 0, nz = 0;
      if (face === "Up") ny = 1;
      else if (face === "Down") ny = -1;
      else if (face === "East") nx = 1;
      else if (face === "West") nx = -1;
      else if (face === "South") nz = 1;
      else if (face === "North") nz = -1;

      tryPlaceFireAt(fb.dim, { x: hitLoc.x + nx * 0.4, y: hitLoc.y + ny * 0.4, z: hitLoc.z + nz * 0.4 });

      if (fb.bouncesLeft > 0) {
        fb.bouncesLeft -= 1;
        if (nx !== 0) fb.vel.x = -fb.vel.x;
        if (ny !== 0) fb.vel.y = -fb.vel.y;
        if (nz !== 0) fb.vel.z = -fb.vel.z;
        fb.vel.x *= 0.65;
        fb.vel.y *= 0.65;
        fb.vel.z *= 0.65;
        if (ny === 1) fb.vel.y = Math.max(fb.vel.y, 0.36);
        fb.pos = { x: hitLoc.x + nx * 0.22, y: hitLoc.y + ny * 0.22, z: hitLoc.z + nz * 0.22 };
        try {
          fb.entity.teleport(fb.pos);
        } catch {}
        safePlaySound(fb.dim, "mob.ghast.fireball", hitLoc, { volume: 0.45, pitch: 1.35 });
        spawnParticleBurst(fb.dim, "minecraft:basic_flame_particle", hitLoc, 6, 0.2, 0.2, 0.2);
        spawnParticleBurst(fb.dim, "minecraft:lava_particle", hitLoc, 3, 0.15, 0.15, 0.15);
      } else {
        try {
          fb.dim.createExplosion(hitLoc, 1.4, { causesFire: true, breaksBlocks: true });
        } catch {}
        spawnParticleBurst(fb.dim, "minecraft:basic_flame_particle", hitLoc, 10, 0.3, 0.3, 0.3);
        spawnParticleBurst(fb.dim, "minecraft:lava_particle", hitLoc, 5, 0.2, 0.2, 0.2);
        try {
          fb.entity.remove();
        } catch {}
        activeFireTntFireballs.splice(i, 1);
      }
      continue;
    }

    fb.pos = nextPos;
    try {
      fb.entity.teleport(fb.pos);
    } catch {}
    if (fb.age % 2 === 0) {
      safeSpawnParticle(fb.dim, "minecraft:basic_flame_particle", fb.pos);
      safeSpawnParticle(fb.dim, "minecraft:basic_smoke_particle", fb.pos);
    }
    if (fb.age % 4 === 0) {
      safeSpawnParticle(fb.dim, "minecraft:lava_particle", fb.pos);
    }
  }
}

// ---------------------------------------------------------------------------
// Hyper Creeper (Transforming Orange-Red Nether Lava-Swimming Swordsman)
// ---------------------------------------------------------------------------
function getHyperState(creeper) {
  let st = hyperStates.get(creeper.id);
  if (!st) {
    st = {
      spawnTick: system.currentTick,
      hasInitialTransformed: false,
      armsOut: false,
      stanceSwitchTick: system.currentTick + 140 + Math.floor(Math.random() * 120),
      blocking: false,
      blockUntilTick: -1,
      blockCooldownUntilTick: -1,
      chargeHits: 0,
      charged: false,
      inLava: false,
      ignited: false,
      swellStartTick: -1,
      swingUntilTick: -1,
      exploded: false,
    };
    hyperStates.set(creeper.id, st);
  }
  return st;
}

function setHyperProp(creeper, key, val) {
  try {
    creeper.setProperty(key, val);
  } catch {}
}

function explodeHyperCreeper(creeper, st) {
  if (!isValidEntity(creeper) || st.exploded) return;
  st.exploded = true;
  const dim = creeper.dimension;
  const pos = creeper.location;
  const radius = getConfig("hyper_power");
  try {
    dim.createExplosion(pos, radius, { causesFire: true, breaksBlocks: true, source: creeper });
  } catch {}
  try {
    for (const e of dim.getEntities({ location: pos, maxDistance: radius * 1.6, excludeTypes: NON_COMBAT_TYPES })) {
      if (isValidEntity(e) && e.id !== creeper.id && e.getComponent(EntityComponentTypes.Health) !== undefined) {
        try {
          e.setOnFire(4, true);
        } catch {}
      }
    }
  } catch {}
  spawnParticleBurst(dim, "minecraft:basic_flame_particle", { x: pos.x, y: pos.y + 0.8, z: pos.z }, 16, radius * 0.4, 0.7, radius * 0.4);
  spawnParticleBurst(dim, "minecraft:lava_particle", { x: pos.x, y: pos.y + 0.8, z: pos.z }, 8, radius * 0.3, 0.5, radius * 0.3);
  safePlaySound(dim, "mob.blaze.shoot", pos, { volume: 1.2, pitch: 0.7 });
  knownHyperCreepers.delete(creeper.id);
  hyperStates.delete(creeper.id);
  try {
    creeper.remove();
  } catch {}
}

function isEntityInLava(dim, loc) {
  try {
    const b0 = dim.getBlock({ x: Math.floor(loc.x), y: Math.floor(loc.y + 0.1), z: Math.floor(loc.z) });
    if (b0?.typeId?.includes("lava")) return true;
    const b1 = dim.getBlock({ x: Math.floor(loc.x), y: Math.floor(loc.y - 0.15), z: Math.floor(loc.z) });
    return Boolean(b1?.typeId?.includes("lava"));
  } catch {
    return false;
  }
}

function tickHyperCreepers(onlinePlayerInfos, activeDimensions) {
  const tick = system.currentTick;
  if (activeDimensions && tick - lastHyperReconcileTick >= 120) {
    lastHyperReconcileTick = tick;
    for (const dim of activeDimensions.values()) {
      try {
        for (const hc of dim.getEntities({ type: "weird_mod:hyper_creeper" })) {
          if (isValidEntity(hc)) knownHyperCreepers.set(hc.id, hc);
        }
      } catch {}
    }
  }
  if (knownHyperCreepers.size === 0) return;

  const chargeTarget = getConfig("hyper_charge_hits");
  const hyperHealth = getConfig("hyper_health");
  const hyperSpeed = getConfig("hyper_speed");

  for (const [id, hc] of knownHyperCreepers.entries()) {
    if (!isValidEntity(hc)) {
      knownHyperCreepers.delete(id);
      hyperStates.delete(id);
      continue;
    }
    const st = getHyperState(hc);
    if (st.exploded) continue;

    const dim = hc.dimension;
    const pos = hc.location;

    // Live health scaling only when freshly spawned
    if (tick - st.spawnTick === 1) {
      const hp = hc.getComponent(EntityComponentTypes.Health);
      if (hp && Math.abs(hp.effectiveMax - hyperHealth) > 1.0) {
        try {
          hp.setCurrentValue(Math.min(hp.effectiveMax, hyperHealth));
        } catch {}
      }
    }

    // Swell & ignite explosion timer
    if (st.ignited) {
      if (tick - st.swellStartTick >= 30) {
        explodeHyperCreeper(hc, st);
        continue;
      }
      if (tick % 4 === 0) {
        spawnParticleBurst(dim, "minecraft:basic_smoke_particle", { x: pos.x, y: pos.y + 1.5, z: pos.z }, 2, 0.3, 0.2, 0.3);
      }
    }

    // Reset sword swing flag after slash finishes
    if (st.swingUntilTick > 0 && tick >= st.swingUntilTick) {
      st.swingUntilTick = -1;
      setHyperProp(hc, "weird_mod:swinging", 0);
    }

    // Reset blocking after timer ends
    if (st.blocking && tick >= st.blockUntilTick) {
      st.blocking = false;
      st.blockCooldownUntilTick = tick + 35 + Math.floor(Math.random() * 20);
      setHyperProp(hc, "weird_mod:blocking", false);
    }

    // Nearest player check (throttled every 8 ticks)
    let nearestDistSq = Infinity;
    let nearestPlayer = null;
    if (tick % 8 === 0 && onlinePlayerInfos.length > 0) {
      const dimId = dim.id;
      for (const pInfo of onlinePlayerInfos) {
        if (pInfo.dimId !== dimId) continue;
        const d2 = (pInfo.location.x - pos.x) ** 2 + (pInfo.location.z - pos.z) ** 2;
        if (d2 < nearestDistSq) {
          nearestDistSq = d2;
          nearestPlayer = pInfo.player;
        }
      }

      // Initial transform after 24 ticks or spotting player
      if (!st.hasInitialTransformed && !st.armsOut) {
        if (tick - st.spawnTick >= 24 || nearestDistSq <= 16 * 16) {
          st.armsOut = true;
          st.hasInitialTransformed = true;
          st.stanceSwitchTick = tick + 140 + Math.floor(Math.random() * 120);
          setHyperProp(hc, "weird_mod:arms_out", true);
          safePlaySound(dim, "tile.piston.out", pos, { volume: 0.9, pitch: 1.2 });
          spawnParticleBurst(dim, "minecraft:basic_flame_particle", { x: pos.x, y: pos.y + 0.9, z: pos.z }, 5, 0.4, 0.25, 0.4);
        }
      } else if (st.hasInitialTransformed && !st.ignited) {
        if (!st.armsOut && (st.charged || nearestDistSq <= 5.5 * 5.5)) {
          st.armsOut = true;
          st.stanceSwitchTick = tick + 140 + Math.floor(Math.random() * 100);
          setHyperProp(hc, "weird_mod:arms_out", true);
          safePlaySound(dim, "tile.piston.out", pos, { volume: 0.85, pitch: 1.2 });
        } else if (st.armsOut && !st.charged && tick >= st.stanceSwitchTick && nearestDistSq >= 8.5 * 8.5) {
          st.armsOut = false;
          st.blocking = false;
          st.stanceSwitchTick = tick + 100 + Math.floor(Math.random() * 100);
          setHyperProp(hc, "weird_mod:arms_out", false);
          setHyperProp(hc, "weird_mod:blocking", false);
          safePlaySound(dim, "tile.piston.in", pos, { volume: 0.75, pitch: 1.15 });
        } else if (st.armsOut && !st.charged && !st.blocking && tick >= st.blockCooldownUntilTick && nearestDistSq >= 2.8 * 2.8 && nearestDistSq <= 12 * 12) {
          if (Math.random() < 0.08) {
            st.blocking = true;
            st.blockUntilTick = tick + 24 + Math.floor(Math.random() * 16);
            setHyperProp(hc, "weird_mod:blocking", true);
          }
        }
      }
    }

    // Charge check & aura
    if (!st.charged && st.chargeHits >= chargeTarget) {
      st.charged = true;
      setHyperProp(hc, "weird_mod:charged", true);
      safePlaySound(dim, "random.fuse", pos, { volume: 1.0, pitch: 0.85 });
      safePlaySound(dim, "mob.blaze.ambient", pos, { volume: 1.0, pitch: 1.35 });
    }
    if (st.charged && tick % 4 === 0) {
      spawnParticleBurst(dim, "minecraft:basic_flame_particle", { x: pos.x, y: pos.y + 1.0, z: pos.z }, 2, 0.35, 0.4, 0.35);
      if (hyperSpeed > 1.0) {
        try {
          hc.addEffect("speed", 12, { amplifier: Math.min(3, Math.floor((hyperSpeed - 0.8) * 1.6)), showParticles: false });
        } catch {}
      }
    } else if (st.chargeHits === 1 && tick % 8 === 0) {
      safeSpawnParticle(dim, "minecraft:basic_flame_particle", { x: pos.x + randJitter(0.35), y: pos.y + 1.1, z: pos.z + randJitter(0.35) });
    }

    // Lava swimming buoyancy & splashes
    if (tick % 4 === 0) {
      const inLava = isEntityInLava(dim, pos);
      if (inLava !== st.inLava) {
        st.inLava = inLava;
        setHyperProp(hc, "weird_mod:in_lava", inLava);
      }
      if (inLava) {
        const dx = nearestPlayer && nearestDistSq <= 24 * 24 ? nearestPlayer.location.x - pos.x : hc.getViewDirection().x;
        const dz = nearestPlayer && nearestDistSq <= 24 * 24 ? nearestPlayer.location.z - pos.z : hc.getViewDirection().z;
        const dLen = Math.hypot(dx, dz) || 1;
        applySafeKnockback(hc, dx / dLen, dz / dLen, 0.14 * hyperSpeed, 0.12);
        safeSpawnParticle(dim, "minecraft:lava_particle", { x: pos.x + randJitter(0.35), y: pos.y + 0.55, z: pos.z + randJitter(0.35) });
      }
    }
  }
}

function toggleCloakHeldItem(player) {
  if (!isValidEntity(player) || !(player instanceof Player)) return;
  try {
    const eq = player.getComponent(EntityComponentTypes.Equippable);
    const slot = eq?.getEquipmentSlot(EquipmentSlot.Mainhand);
    const held = slot?.getItem();
    if (!held) {
      player.sendMessage("§eHold Weird Armor, a Jetpack, Warden Gloves, or Blaze Gauntlets to toggle Glass Cloak!");
      return;
    }
    const mapping = CLOAK_TOGGLE_MAP[held.typeId];
    if (!mapping) {
      player.sendMessage("§eHold Weird Armor, a Jetpack, Warden Gloves, or Blaze Gauntlets to toggle Glass Cloak!");
      return;
    }
    const replacement = new ItemStack(mapping.next, held.amount);
    if (held.nameTag) replacement.nameTag = held.nameTag;
    const oldDur = held.getComponent(EntityComponentTypes.Durability);
    const newDur = replacement.getComponent(EntityComponentTypes.Durability);
    if (oldDur && newDur) {
      newDur.damage = Math.min(newDur.maxDurability, oldDur.damage);
    }
    slot.setItem(replacement);
    safePlaySound(player.dimension, "block.amethyst_block.chime", player.location, { volume: 0.9, pitch: mapping.cloaked ? 1.35 : 0.95 });
    player.sendMessage(mapping.cloaked ? `§bGlass Cloak ON: ${mapping.label} hidden!` : `§aGlass Cloak OFF: ${mapping.label} visible!`);
  } catch {}
}

// ---------------------------------------------------------------------------
// Startup Registration: Custom Commands & Custom Item Components V2
// ---------------------------------------------------------------------------
system.beforeEvents.startup.subscribe((init) => {
  const cmdReg = init.customCommandRegistry;
  cmdReg.registerEnum("weird_mod:action", ["set", "status", "reset", "stamp", "undo", "cloak"]);
  cmdReg.registerEnum("weird_mod:setting", SETTING_KEYS);

  cmdReg.registerCommand(
    {
      name: "weird_mod:weirdmod",
      description: "Tune Weird Mod superpowers live or inspect settings.",
      permissionLevel: CommandPermissionLevel.Any,
      cheatsRequired: false,
      mandatoryParameters: [{ name: "weird_mod:action", type: CustomCommandParamType.Enum }],
      optionalParameters: [
        { name: "weird_mod:setting", type: CustomCommandParamType.Enum },
        { name: "value", type: CustomCommandParamType.Float },
      ],
    },
    (origin, action, setting, value) => {
      const player = origin.sourceEntity instanceof Player ? origin.sourceEntity : undefined;

      if (action === "status") {
        const parts = SETTING_KEYS.map((k) => `${k}: ${getConfig(k)}${CONFIG_DEFS[k].unit}`);
        const msg = `§bWeird Mod settings -> ${parts.join(", ")}`;
        if (player) {
          system.run(() => player.sendMessage(msg));
          return { status: CustomCommandStatus.Success };
        }
        return { status: CustomCommandStatus.Success, message: msg };
      }

      if (action === "reset") {
        resetConfig();
        const msg = "§eReset all Weird Mod settings to defaults!";
        if (player) {
          system.run(() => player.sendMessage(msg));
          return { status: CustomCommandStatus.Success };
        }
        return { status: CustomCommandStatus.Success, message: msg };
      }

      if (action === "set") {
        if (!setting || !CONFIG_DEFS[setting]) {
          return {
            status: CustomCommandStatus.Failure,
            message: `Pick a setting: ${SETTING_KEYS.join(", ")}`,
          };
        }
        if (typeof value !== "number" || !Number.isFinite(value)) {
          const def = CONFIG_DEFS[setting];
          return {
            status: CustomCommandStatus.Failure,
            message: `Please enter a number for ${setting} (${def.min} to ${def.max})!`,
          };
        }
        const saved = setConfig(setting, value);
        const def = CONFIG_DEFS[setting];
        const msg = `${def.color}${def.label} set to ${saved}${def.unit}!`;
        if (player) {
          system.run(() => player.sendMessage(msg));
          return { status: CustomCommandStatus.Success };
        }
        return { status: CustomCommandStatus.Success, message: msg };
      }

      if (action === "stamp") {
        if (!player) {
          return { status: CustomCommandStatus.Failure, message: "Only players can stamp a Nerf Gun!" };
        }
        system.run(() => stampNerfGun(player, null, Boolean(player.isSneaking)));
        return { status: CustomCommandStatus.Success };
      }

      if (action === "undo") {
        if (!player) {
          return { status: CustomCommandStatus.Failure, message: "Only players can undo a stamp!" };
        }
        system.run(() => undoLastNerfStamp(player));
        return { status: CustomCommandStatus.Success };
      }

      if (action === "cloak") {
        if (!player) {
          return { status: CustomCommandStatus.Failure, message: "Only players can toggle Glass Cloak!" };
        }
        system.run(() => toggleCloakHeldItem(player));
        return { status: CustomCommandStatus.Success };
      }

      return { status: CustomCommandStatus.Failure, message: "Usage: /weirdmod <set|status|reset|stamp|undo|cloak>" };
    }
  );

  const items = init.itemComponentRegistry;
  items.registerCustomComponent("weird_mod:pig_zombifier", {
    onUse(event) {
      if (event.source instanceof Player) {
        handlePigZombifierUse(event.source);
      }
    },
  });

  items.registerCustomComponent("weird_mod:unzombifier", {
    onUse(event) {
      if (event.source instanceof Player) {
        triggerBlueDustSpray(event.source);
      }
    },
  });

  items.registerCustomComponent("weird_mod:quake_sword", {
    onUse(event) {
      if (event.source instanceof Player) {
        triggerQuakeBeam(event.source);
      }
    },
    onHitEntity(event) {
      if (event.attackingEntity instanceof Player) {
        triggerQuakeSlam(event.attackingEntity);
      }
    },
  });

  items.registerCustomComponent("weird_mod:warden_gloves_use", {
    onUse(event) {
      if (event.source instanceof Player) {
        startWardenCharge(event.source);
      }
    },
  });

  items.registerCustomComponent("weird_mod:blaze_gauntlets_use", {
    onUse(event) {
      if (event.source instanceof Player) {
        startBlazeCharge(event.source);
      }
    },
  });

  items.registerCustomComponent("weird_mod:sun_moon_wand_use", {
    onUse(event) {
      if (event.source instanceof Player) {
        handleSunMoonWandUse(event.source);
      }
    },
  });

  const blocks = init.blockComponentRegistry;
  blocks.registerCustomComponent("weird_mod:fire_tnt_block", {
    onPlayerInteract(event) {
      const { player, block, dimension } = event;
      if (!(player instanceof Player) || !isValidEntity(player)) return;
      const held = getMainHandItem(player);
      const id = held?.typeId;
      if (id !== "minecraft:flint_and_steel" && id !== "minecraft:fire_charge") return;
      const loc = { x: block.location.x, y: block.location.y, z: block.location.z };
      try {
        block.setType("minecraft:air");
      } catch {}
      primeFireTnt(dimension, loc, player);
      if (player.getGameMode() !== GameMode.Creative) {
        const eq = player.getComponent(EntityComponentTypes.Equippable);
        const slot = eq?.getEquipmentSlot(EquipmentSlot.Mainhand);
        const cur = slot?.getItem();
        if (cur && cur.typeId === id) {
          if (id === "minecraft:fire_charge") {
            if (cur.amount > 1) {
              cur.amount -= 1;
              slot.setItem(cur);
            } else {
              slot.setItem(undefined);
            }
          } else if (id === "minecraft:flint_and_steel") {
            const dur = cur.getComponent(EntityComponentTypes.Durability);
            if (dur) {
              if (dur.damage + 1 >= dur.maxDurability) {
                slot.setItem(undefined);
              } else {
                dur.damage += 1;
                slot.setItem(cur);
              }
            }
          }
        }
      }
    },
  });

  items.registerCustomComponent("weird_mod:nerf_gun_use", {
    onUse(event) {
      if (event.source instanceof Player) {
        triggerNerfUse(event.source, false);
      }
    },
  });

  items.registerCustomComponent("weird_mod:nerf_dart_reload", {
    onUse(event) {
      if (event.source instanceof Player) {
        handleNerfDartReload(event.source);
      }
    },
  });

  items.registerCustomComponent("weird_mod:mech_laser_use", {
    onUse(event) {
      if (event.source instanceof Player) {
        triggerMechLaserUse(event.source, false);
      }
    },
  });

  items.registerCustomComponent("weird_mod:nerf_stamp_use", {
    onUseOn(event) {
      if (event.source instanceof Player) {
        handleNerfStampUse(event.source, event.block?.location ?? null);
      }
    },
    onUse(event) {
      if (event.source instanceof Player) {
        handleNerfStampUse(event.source, null);
      }
    },
  });
});

// ---------------------------------------------------------------------------
// World Event Listeners
// ---------------------------------------------------------------------------
world.beforeEvents.playerInteractWithEntity.subscribe((event) => {
  const { player, target, itemStack } = event;
  if (!isValidEntity(player) || !isValidEntity(target)) return;

  if (itemStack?.typeId === "weird_mod:pig_zombifier_wand" && target.typeId === "minecraft:pig") {
    event.cancel = true;
    const impact = { x: target.location.x, y: target.location.y + 0.45, z: target.location.z };
    system.run(() => castPigZombifier(player, impact, target));
    return;
  }

  if (itemStack?.typeId === "weird_mod:unzombifing_wand" && target.typeId === "minecraft:zombie_pigman") {
    event.cancel = true;
    system.run(() => {
      if (!getPlayerCooldown(player.id, "unzombifier")) {
        triggerBlueDustSpray(player);
        cureZombifiedPiglin(player.dimension, target);
      }
    });
    return;
  }

  if (target.typeId === "weird_mod:hyper_creeper") {
    if (itemStack?.typeId === "minecraft:flint_and_steel" || itemStack?.typeId === "minecraft:fire_charge") {
      event.cancel = true;
      system.run(() => {
        if (!isValidEntity(target)) return;
        const st = getHyperState(target);
        if (!st.ignited) {
          st.ignited = true;
          st.swellStartTick = system.currentTick;
          st.blocking = false;
          setHyperProp(target, "weird_mod:swelling", true);
          setHyperProp(target, "weird_mod:blocking", false);
          safePlaySound(target.dimension, "random.fuse", target.location, { volume: 1.0, pitch: 0.6 });
        }
      });
      return;
    }
    if (!itemStack) {
      event.cancel = true;
      system.run(() => {
        if (!isValidEntity(target)) return;
        const st = getHyperState(target);
        if (!st.charged && !st.ignited) {
          st.armsOut = !st.armsOut;
          st.hasInitialTransformed = true;
          st.stanceSwitchTick = system.currentTick + 180 + Math.floor(Math.random() * 120);
          setHyperProp(target, "weird_mod:arms_out", st.armsOut);
          if (!st.armsOut) {
            st.blocking = false;
            setHyperProp(target, "weird_mod:blocking", false);
          }
          safePlaySound(target.dimension, st.armsOut ? "tile.piston.out" : "tile.piston.in", target.location, { volume: 0.9, pitch: 1.15 });
        }
      });
      return;
    }
  }

  if (target.typeId === "weird_mod:weird_golem") {
    if (itemStack?.typeId === "minecraft:copper_ingot") {
      const hp = target.getComponent(EntityComponentTypes.Health);
      if (hp && hp.currentValue < hp.effectiveMax) {
        event.cancel = true;
        system.run(() => {
          if (!isValidEntity(target) || !isValidEntity(player)) return;
          const h = target.getComponent(EntityComponentTypes.Health);
          if (!h || h.currentValue >= h.effectiveMax) return;
          const heal = Math.max(25, h.effectiveMax * 0.25);
          h.setCurrentValue(Math.min(h.effectiveMax, h.currentValue + heal));
          if (player.getGameMode() !== GameMode.Creative) {
            const eq = player.getComponent(EntityComponentTypes.Equippable);
            const slot = eq?.getEquipmentSlot(EquipmentSlot.Mainhand);
            const cur = slot?.getItem();
            if (cur && cur.typeId === "minecraft:copper_ingot") {
              if (cur.amount > 1) {
                cur.amount -= 1;
                slot.setItem(cur);
              } else {
                slot.setItem(undefined);
              }
            }
          }
          safePlaySound(target.dimension, "mob.irongolem.repair", target.location, { volume: 1.0, pitch: 1.0 });
          spawnParticleBurst(target.dimension, "minecraft:heart_particle", { x: target.location.x, y: target.location.y + 1.8, z: target.location.z }, 5, 0.5, 0.4, 0.5);
          spawnParticleBurst(target.dimension, "minecraft:villager_happy", { x: target.location.x, y: target.location.y + 1.3, z: target.location.z }, 6, 0.6, 0.5, 0.6);
          updateGolemCrackiness(target, getGolemState(target), h);
          setGolemExcited(target, 20, 3);
        });
      }
      return;
    }

    if (itemStack && COPPER_BULB_IDS.has(itemStack.typeId) && getRidingGolem(player)?.id !== target.id) {
      event.cancel = true;
      system.run(() => {
        if (!isValidEntity(target) || !isValidEntity(player)) return;
        const state = getGolemState(target);
        if (system.currentTick - state.lastFollowToggleTick < 5) return;
        state.lastFollowToggleTick = system.currentTick;
        let currentlyFollowing = false;
        try {
          currentlyFollowing = Boolean(target.getProperty("weird_mod:follow_mode"));
        } catch {}
        const nextFollow = !currentlyFollowing;
        try {
          target.triggerEvent(nextFollow ? "weird_mod:enable_follow" : "weird_mod:disable_follow");
        } catch {}
        const dim = target.dimension;
        const loc = target.location;
        safePlaySound(dim, nextFollow ? "block.copper_bulb.turn_on" : "block.copper_bulb.turn_off", loc, {
          volume: 1.0,
          pitch: nextFollow ? 1.25 : 0.95,
        });
        spawnParticleBurst(
          dim,
          nextFollow ? "minecraft:heart_particle" : "minecraft:basic_smoke_particle",
          { x: loc.x, y: loc.y + 2.0, z: loc.z },
          6,
          0.45,
          0.35,
          0.45
        );
        spawnSparkBurst(dim, { x: loc.x, y: loc.y + 1.4, z: loc.z }, 10, 0.5);
        if (nextFollow) {
          setGolemExcited(target, 18, 3);
        }
        player.onScreenDisplay.setActionBar(
          nextFollow ? "§b§lWeird Golem: FOLLOW MODE ON!" : "§6§lWeird Golem: PATROL MODE (Follow OFF)"
        );
      });
      return;
    }

    if (player.isSneaking && !itemStack) {
      event.cancel = true;
      system.run(() => {
        if (!isValidEntity(target)) return;
        safePlaySound(target.dimension, "mob.panda.sneeze", target.location, { volume: 0.85, pitch: 1.45 });
        applySafeKnockback(target, 0, 0, 0, 0.32);
        spawnParticleBurst(target.dimension, "minecraft:heart_particle", { x: target.location.x, y: target.location.y + 2.1, z: target.location.z }, 6, 0.4, 0.3, 0.4);
        setGolemExcited(target, 20, 3);
      });
      return;
    }

    // Mounting Mech Mode (let rideable proceed!)
    if (!getGolemPilot(target)) {
      system.runTimeout(() => {
        if (!isValidEntity(player) || !isValidEntity(target)) return;
        if (getRidingGolem(player)?.id === target.id) {
          safePlaySound(target.dimension, "block.copper_bulb.turn_on", target.location, { volume: 1.0, pitch: 1.15 });
          ensurePilotHasLaserRemote(player);
          player.onScreenDisplay.setActionBar("§6§lMECH MODE! Use Golem Laser Remote for INFINITE BEAMS, empty hand to PUNCH!");
        }
      }, 2);
    }
  }
});

world.afterEvents.itemStartUse.subscribe((event) => {
  const { source, itemStack } = event;
  if (!(source instanceof Player) || !isValidEntity(source)) return;
  if (isNerfGunItem(itemStack)) {
    triggerNerfUse(source, true);
  } else if (itemStack.typeId === "weird_mod:mech_laser_remote") {
    triggerMechLaserUse(source, true);
  } else if (isWardenGlovesId(itemStack.typeId)) {
    startWardenCharge(source);
  } else if (isBlazeGauntletsId(itemStack.typeId)) {
    startBlazeCharge(source);
  }
});

function stopHeldItemLoops(player) {
  if (player instanceof Player) {
    activeRapidShooters.delete(player.id);
    activeLaserPilots.delete(player.id);
    flushPendingGunAmmo(player);
    releaseWardenCharge(player);
    releaseBlazeCharge(player);
  }
}

world.afterEvents.itemReleaseUse.subscribe((event) => stopHeldItemLoops(event.source));
world.afterEvents.itemStopUse.subscribe((event) => stopHeldItemLoops(event.source));

world.afterEvents.entityHitBlock.subscribe((event) => {
  const attacker = event.damagingEntity;
  if (!(attacker instanceof Player) || !isValidEntity(attacker)) return;
  const held = getMainHandItem(attacker);
  if (held?.typeId === "weird_mod:infinity_quake_sword") {
    triggerQuakeSlam(attacker);
    return;
  }
  if (!held) {
    const golem = getRidingGolem(attacker);
    if (golem) {
      performMechPunch(attacker, golem, undefined);
    }
  }
});

const knockbackStickFlights = new Map();

function launchKnockbackStickTarget(attacker, target) {
  if (!isValidEntity(attacker) || !isValidEntity(target)) return;

  let dirX = 0;
  let dirZ = 0;
  try {
    const view = attacker.getViewDirection();
    dirX = view.x;
    dirZ = view.z;
  } catch {}

  let horizLen = Math.hypot(dirX, dirZ);
  if (horizLen < 1e-4) {
    dirX = target.location.x - attacker.location.x;
    dirZ = target.location.z - attacker.location.z;
    horizLen = Math.hypot(dirX, dirZ);
  }
  if (horizLen < 1e-4) {
    dirX = 1;
    dirZ = 0;
  } else {
    dirX /= horizLen;
    dirZ /= horizLen;
  }

  const power = getConfig("knockback_stick_power");
  const scale = Math.log10(Math.max(1, power) + 1);
  const launchStrength = Math.min(7.5, 0.8 + scale * 1.15);
  const dim = target.dimension;
  const center = { x: target.location.x, y: target.location.y + 0.9, z: target.location.z };

  applySafeKnockback(target, dirX, dirZ, launchStrength, 0.42);

  safePlaySound(dim, "wind_charge.burst", center, { volume: 1.0, pitch: 1.25 });
  safePlaySound(dim, "mob.breeze.shoot", center, { volume: 1.0, pitch: 1.15 });
  spawnColorBurst(dim, center, 0.45, 0.88, 1.0, 0.24, 14, 0.75);
  spawnColorBurst(dim, center, 0.92, 0.98, 1.0, 0.18, 10, 0.55);

  if (power >= 20) {
    const totalTicks = Math.min(55, Math.max(4, Math.round(scale * 7.5)));
    knockbackStickFlights.set(target.id, {
      entity: target,
      isPlayer: target instanceof Player,
      dirX,
      dirZ,
      baseStrength: Math.min(5.5, 0.9 + scale * 0.95),
      totalTicks,
      ticksLeft: totalTicks,
      lastX: target.location.x,
      lastZ: target.location.z,
    });
  }
}

function tickKnockbackStickFlights() {
  if (knockbackStickFlights.size === 0) return;
  for (const [id, flight] of knockbackStickFlights.entries()) {
    const entity = flight.entity;
    if (!isValidEntity(entity)) {
      knockbackStickFlights.delete(id);
      continue;
    }
    const loc = entity.location;
    const elapsed = flight.totalTicks - flight.ticksLeft;
    const graceTicks = flight.isPlayer ? 6 : 2;
    const moved = Math.hypot(loc.x - flight.lastX, loc.z - flight.lastZ);
    // If the flying mob/player smacks into a solid wall, stop flight with a wind poof
    if (elapsed >= graceTicks && moved < 0.15) {
      spawnColorBurst(entity.dimension, { x: loc.x, y: loc.y + 0.8, z: loc.z }, 0.85, 0.97, 1.0, 0.18, 8, 0.45);
      knockbackStickFlights.delete(id);
      continue;
    }
    flight.lastX = loc.x;
    flight.lastZ = loc.z;

    const progress = elapsed / flight.totalTicks;
    const strength = flight.baseStrength * (1 - 0.38 * progress);
    applySafeKnockback(entity, flight.dirX, flight.dirZ, strength, flight.isPlayer ? 0.14 : 0.08);

    const trailPos = { x: loc.x, y: loc.y + 0.8, z: loc.z };
    spawnColorDust(entity.dimension, trailPos, 0.9, 0.98, 1.0, 0.18, 2, 0.22, 0.15, 0.22);
    if (flight.ticksLeft % 2 === 0) {
      spawnColorDust(entity.dimension, trailPos, 0.45, 0.88, 1.0, 0.2, 1, 0.25, 0.18, 0.25);
    }

    flight.ticksLeft -= 1;
    if (flight.ticksLeft <= 0) {
      knockbackStickFlights.delete(id);
    }
  }
}

world.afterEvents.entityHitEntity.subscribe((event) => {
  const { damagingEntity, hitEntity } = event;
  if (!isValidEntity(damagingEntity)) return;

  if (damagingEntity.typeId === "weird_mod:hyper_creeper" && isValidEntity(hitEntity)) {
    const st = getHyperState(damagingEntity);
    st.blocking = false;
    st.swingUntilTick = system.currentTick + 13;
    setHyperProp(damagingEntity, "weird_mod:blocking", false);
    setHyperProp(damagingEntity, "weird_mod:swinging", 1);
    const dim = damagingEntity.dimension;
    const hPos = { x: hitEntity.location.x, y: hitEntity.location.y + 0.9, z: hitEntity.location.z };
    safePlaySound(dim, "mob.blaze.shoot", damagingEntity.location, { volume: 0.45, pitch: 1.45 });
    spawnParticleBurst(dim, "minecraft:basic_flame_particle", hPos, 6, 0.4, 0.25, 0.4);
    try {
      hitEntity.setOnFire(3, true);
    } catch {}
    const extraDmg = getConfig("hyper_damage") - 7.0;
    if (extraDmg > 0.2) {
      try {
        hitEntity.applyDamage(extraDmg, { cause: EntityDamageCause.entityAttack, damagingEntity });
      } catch {}
    }

    const reqHits = getConfig("hyper_charge_hits");
    if (st.charged || st.chargeHits >= reqHits) {
      explodeHyperCreeper(damagingEntity, st);
    } else {
      st.chargeHits += 1;
      if (st.chargeHits >= reqHits) {
        st.charged = true;
        setHyperProp(damagingEntity, "weird_mod:charged", true);
        safePlaySound(dim, "random.fuse", damagingEntity.location, { volume: 1.0, pitch: 0.85 });
        safePlaySound(dim, "mob.blaze.ambient", damagingEntity.location, { volume: 1.0, pitch: 1.35 });
        spawnParticleBurst(dim, "minecraft:basic_flame_particle", { x: damagingEntity.location.x, y: damagingEntity.location.y + 1.0, z: damagingEntity.location.z }, 10, 0.45, 0.45, 0.45);
      } else {
        safePlaySound(dim, "mob.blaze.ambient", damagingEntity.location, { volume: 0.85, pitch: 0.85 + 0.25 * st.chargeHits });
      }
    }
    return;
  }

  if (damagingEntity.typeId === "weird_mod:weird_golem" && isValidEntity(hitEntity)) {
    const state = getGolemState(damagingEntity);
    state.chaosCooldown = Math.max(state.chaosCooldown, 24);
    let chosen = 1 + Math.floor(Math.random() * 3);
    if (chosen === state.lastChaosType) chosen = (chosen % 3) + 1;
    executeGolemChaosAttack(damagingEntity, hitEntity, chosen);
    return;
  }

  if (damagingEntity instanceof Player) {
    const held = getMainHandItem(damagingEntity);
    if (held?.typeId === "weird_mod:knockback_stick" && isValidEntity(hitEntity)) {
      launchKnockbackStickTarget(damagingEntity, hitEntity);
      return;
    }
    const golem = getRidingGolem(damagingEntity);
    if (golem && !held) {
      if (isValidEntity(hitEntity) && hitEntity.id === golem.id) {
        const hp = golem.getComponent(EntityComponentTypes.Health);
        if (hp) hp.setCurrentValue(Math.min(hp.effectiveMax, hp.currentValue + 2));
        performMechPunch(damagingEntity, golem, undefined);
      } else {
        performMechPunch(damagingEntity, golem, hitEntity);
      }
    }
  }
});

world.afterEvents.entitySpawn.subscribe((event) => {
  const e = event.entity;
  if (!isValidEntity(e)) return;
  if (e.typeId === "weird_mod:weird_golem") {
    knownGolems.set(e.id, e);
  } else if (e.typeId === "weird_mod:hyper_creeper") {
    knownHyperCreepers.set(e.id, e);
  }
});

world.afterEvents.entityLoad.subscribe((event) => {
  const e = event.entity;
  if (!isValidEntity(e)) return;
  if (e.typeId === "weird_mod:weird_golem") {
    knownGolems.set(e.id, e);
  } else if (e.typeId === "weird_mod:hyper_creeper") {
    knownHyperCreepers.set(e.id, e);
  }
});

world.afterEvents.entityHurt.subscribe((event) => {
  const { hurtEntity, damage, damageSource } = event;
  if (!isValidEntity(hurtEntity)) return;

  if (hurtEntity.typeId === "weird_mod:hyper_creeper") {
    const st = getHyperState(hurtEntity);
    if (st.blocking && damageSource.cause !== EntityDamageCause.sonicBoom && damageSource.cause !== EntityDamageCause.void) {
      safePlaySound(hurtEntity.dimension, "item.shield.block", hurtEntity.location, { volume: 1.0, pitch: 1.0 });
      spawnParticleBurst(hurtEntity.dimension, "minecraft:basic_flame_particle", { x: hurtEntity.location.x, y: hurtEntity.location.y + 1.0, z: hurtEntity.location.z }, 6, 0.25, 0.25, 0.25);
      const hp = hurtEntity.getComponent(EntityComponentTypes.Health);
      if (hp && damage > 0 && hp.currentValue > 0) {
        try {
          hp.setCurrentValue(Math.min(hp.effectiveMax, hp.currentValue + damage));
        } catch {}
      }
      if (isValidEntity(damageSource.damagingEntity)) {
        const ddx = damageSource.damagingEntity.location.x - hurtEntity.location.x;
        const ddz = damageSource.damagingEntity.location.z - hurtEntity.location.z;
        const dLen = Math.hypot(ddx, ddz) || 1;
        applySafeKnockback(damageSource.damagingEntity, ddx / dLen, ddz / dLen, 0.42, 0.15);
      }
    } else if (st.armsOut && !st.charged && !st.ignited && !st.blocking && system.currentTick >= st.blockCooldownUntilTick) {
      st.blocking = true;
      st.blockUntilTick = system.currentTick + 28;
      setHyperProp(hurtEntity, "weird_mod:blocking", true);
    }
    return;
  }

  if (hurtEntity.typeId === "weird_mod:weird_golem") {
    const state = getGolemState(hurtEntity);
    const hp = hurtEntity.getComponent(EntityComponentTypes.Health);
    if (hp) {
      const pilot = getGolemPilot(hurtEntity);
      if (pilot && damageSource.damagingEntity?.id === pilot.id && damage > 0 && hp.currentValue > 0) {
        try {
          hp.setCurrentValue(Math.min(hp.effectiveMax, hp.currentValue + damage));
        } catch {}
        updateGolemCrackiness(hurtEntity, state, hp);
        return;
      }
      const targetMaxHealth = getConfig("golem_health");
      if (Math.abs(targetMaxHealth - 120) > 0.5 && damage > 0 && hp.currentValue > 0) {
        if (targetMaxHealth > 120) {
          const refund = damage * (1 - 120 / targetMaxHealth);
          hp.setCurrentValue(Math.min(hp.effectiveMax, hp.currentValue + refund));
        } else {
          const extra = damage * (120 / targetMaxHealth - 1);
          hp.setCurrentValue(Math.max(0, hp.currentValue - extra));
        }
      }
      updateGolemCrackiness(hurtEntity, state, hp);
    }
    return;
  }

  if (!(hurtEntity instanceof Player)) return;

  const armState = playerArmorStates.get(hurtEntity.id);
  if (armState) armState.hurtPending = true;

  const golem = getRidingGolem(hurtEntity);
  if (
    golem &&
    damageSource.cause !== EntityDamageCause.void &&
    damageSource.damagingEntity?.id !== hurtEntity.id &&
    damage > 0
  ) {
    try {
      const pHp = hurtEntity.getComponent(EntityComponentTypes.Health);
      if (pHp) {
        pHp.setCurrentValue(Math.min(pHp.effectiveMax, pHp.currentValue + damage));
      }
      golem.applyDamage(damage, {
        cause: damageSource.cause,
        damagingEntity: damageSource.damagingEntity,
      });
    } catch {}
  }
});

world.afterEvents.projectileHitEntity.subscribe((event) => {
  const { projectile, hitVector } = event;
  if (!isValidEntity(projectile) || projectile.typeId !== "weird_mod:nerf_dart") return;

  const target = event.getEntityHit()?.entity;
  const shooter = event.source;
  activeDarts.delete(projectile.id);

  if (isValidEntity(target) && target.getComponent(EntityComponentTypes.Health) !== undefined) {
    const dmg = getConfig("nerf_damage");
    const kb = getConfig("nerf_knockback");
    try {
      if (dmg > 0) {
        target.applyDamage(dmg, {
          cause: EntityDamageCause.override,
          damagingEntity: isValidEntity(shooter) ? shooter : undefined,
        });
      }
    } catch {}

    if (kb > 0) {
      const hLen = Math.hypot(hitVector.x, hitVector.z);
      if (hLen > 1e-4) {
        applySafeKnockback(target, hitVector.x / hLen, hitVector.z / hLen, kb, Math.min(0.28 * kb, 0.85));
      }
    }

    const ty = target.location.y + 0.9;
    if (system.currentTick - lastDartHitSoundTick >= 2) {
      lastDartHitSoundTick = system.currentTick;
      safePlaySound(target.dimension, "bubble.pop", target.location, { volume: 0.9, pitch: 1.25 });
      safePlaySound(target.dimension, "mob.slime.small", target.location, { volume: 0.7, pitch: 1.45 });
    }
    spawnColorBurst(target.dimension, { x: target.location.x, y: ty, z: target.location.z }, 0.12, 0.53, 1.0, 0.09, 3, 0.25);
    spawnColorBurst(target.dimension, { x: target.location.x, y: ty, z: target.location.z }, 1.0, 0.42, 0.0, 0.09, 3, 0.25);
  }

  try {
    projectile.remove();
  } catch {}
});

world.afterEvents.projectileHitBlock.subscribe((event) => {
  const { projectile, location } = event;
  if (isValidEntity(projectile) && projectile.typeId === "weird_mod:nerf_dart") {
    const info = activeDarts.get(projectile.id);
    if (info && info.inGroundTick < 0) {
      info.inGroundTick = system.currentTick;
    }
    spawnColorBurst(projectile.dimension, location, 1.0, 0.42, 0.0, 0.06, 2, 0.1);
    spawnColorBurst(projectile.dimension, location, 0.12, 0.53, 1.0, 0.06, 1, 0.1);
    return;
  }

  // Flaming arrows / fireballs ignite Fire TNT!
  const hitBlock = event.getBlockHit()?.block;
  if (hitBlock && hitBlock.typeId === "weird_mod:fire_tnt") {
    let isFlaming = false;
    try {
      const pType = projectile?.typeId ?? "";
      if (pType === "minecraft:small_fireball" || pType === "minecraft:fireball") {
        isFlaming = true;
      } else if (isValidEntity(projectile) && projectile.getComponent(EntityComponentTypes.OnFire)) {
        isFlaming = true;
      }
    } catch {}
    if (isFlaming) {
      const dim = hitBlock.dimension;
      const loc = { x: hitBlock.location.x, y: hitBlock.location.y, z: hitBlock.location.z };
      const owner = isValidEntity(event.source) ? event.source : undefined;
      try {
        hitBlock.setType("minecraft:air");
      } catch {}
      primeFireTnt(dim, loc, owner);
    }
  }
});

world.afterEvents.playerPlaceBlock.subscribe((event) => {
  const typeId = event.block.typeId;
  if (WEIRD_GOLEM_HEAD_IDS.has(typeId)) {
    trySummonWeirdGolem(event.block, event.player);
    return;
  }
  if (COPPER_BULB_IDS.has(typeId)) {
    trySummonWeirdGolemNearCopperBulb(event.block, event.player);
    return;
  }
  if (typeId === "weird_mod:fire_tnt") {
    try {
      if ((event.block.getRedstonePower?.() ?? 0) > 0) {
        const loc = { x: event.block.location.x, y: event.block.location.y, z: event.block.location.z };
        event.block.setType("minecraft:air");
        primeFireTnt(event.block.dimension, loc, event.player);
      }
    } catch {}
  }
});

world.afterEvents.playerInteractWithBlock.subscribe((event) => {
  const block = event.block;
  if (!block) return;
  const typeId = block.typeId;
  const itemId = event.itemStack?.typeId;
  if (WEIRD_GOLEM_HEAD_IDS.has(typeId) || COPPER_BULB_IDS.has(typeId) || itemId === "minecraft:shears") {
    const dim = block.dimension;
    const loc = { x: block.location.x, y: block.location.y, z: block.location.z };
    const player = event.player;
    system.run(() => {
      const b = safeGetBlock(dim, loc);
      if (!b) return;
      if (WEIRD_GOLEM_HEAD_IDS.has(b.typeId)) {
        trySummonWeirdGolem(b, player);
      } else if (COPPER_BULB_IDS.has(b.typeId)) {
        trySummonWeirdGolemNearCopperBulb(b, player);
      }
    });
  }
});

// Chain-reaction Fire TNT explosions!
world.beforeEvents.explosion.subscribe((event) => {
  const impacted = event.getImpactedBlocks();
  const toPrime = [];
  const keep = [];
  for (const b of impacted) {
    if (b.typeId === "weird_mod:fire_tnt") {
      toPrime.push({ dim: event.dimension, loc: { x: b.location.x, y: b.location.y, z: b.location.z } });
    } else {
      keep.push(b);
    }
  }
  if (toPrime.length > 0) {
    event.setImpactedBlocks(keep);
    system.run(() => {
      const base = getConfig("fire_tnt_fuse");
      for (const t of toPrime) {
        try {
          const blk = t.dim.getBlock(t.loc);
          if (blk && blk.typeId === "weird_mod:fire_tnt") {
            blk.setType("minecraft:air");
            const shortFuse = Math.max(5, Math.min(28, Math.floor(base / 4))) + Math.floor(Math.random() * Math.max(1, Math.floor(base / 8)));
            primeFireTnt(t.dim, t.loc, undefined, shortFuse);
          }
        } catch {}
      }
    });
  }
});

function igniteAdjacentFireTnt(block, source) {
  if (!block) return;
  const dim = block.dimension;
  const { x, y, z } = block.location;
  const offsets = [
    [1, 0, 0], [-1, 0, 0],
    [0, 1, 0], [0, -1, 0],
    [0, 0, 1], [0, 0, -1],
  ];
  for (const [dx, dy, dz] of offsets) {
    try {
      const n = dim.getBlock({ x: x + dx, y: y + dy, z: z + dz });
      if (n && n.typeId === "weird_mod:fire_tnt") {
        const loc = { x: n.location.x, y: n.location.y, z: n.location.z };
        n.setType("minecraft:air");
        primeFireTnt(dim, loc, source instanceof Player ? source : undefined);
      }
    } catch {}
  }
}

world.afterEvents.leverAction.subscribe((event) => {
  if (event.isPowered) igniteAdjacentFireTnt(event.block, event.player);
});
world.afterEvents.buttonPush.subscribe((event) => {
  igniteAdjacentFireTnt(event.block, event.source);
});
world.afterEvents.pressurePlatePush.subscribe((event) => {
  igniteAdjacentFireTnt(event.block, event.source);
});

// Hyper Creeper drops 2-4 Fiery Gunpowder on death!
world.afterEvents.entityDie.subscribe((event) => {
  const dead = event.deadEntity;
  if (!dead || dead.typeId !== "weird_mod:hyper_creeper") return;
  try {
    const dim = dead.dimension;
    const pos = dead.location;
    const count = 2 + Math.floor(Math.random() * 3);
    dim.spawnItem(new ItemStack("weird_mod:fiery_gunpowder", count), {
      x: pos.x,
      y: pos.y + 0.5,
      z: pos.z,
    });
  } catch {}
});

// ---------------------------------------------------------------------------
// Main Tick Loop
// ---------------------------------------------------------------------------
system.runInterval(() => {
  const tick = system.currentTick;

  // Tick active Blue Dust Sprays
  for (let i = activeSprays.length - 1; i >= 0; i--) {
    stepSpray(activeSprays[i]);
    if (activeSprays[i].age >= SPRAY_TICKS) {
      activeSprays.splice(i, 1);
    }
  }

  // Tick active Infinity Quake Slams
  for (let i = activeSlams.length - 1; i >= 0; i--) {
    stepQuakeSlam(activeSlams[i]);
    if (activeSlams[i].age >= QUAKE_WINDUP_TICKS + QUAKE_WAVE_TICKS) {
      activeSlams.splice(i, 1);
    }
  }

  const needPlayerLocs =
    (activeDarts.size > 0 && tick % 4 === 0) ||
    (knownHyperCreepers.size > 0 && tick % 8 === 0);
  const needActiveDims = tick - lastGolemReconcileTick >= 120 || tick - lastHyperReconcileTick >= 120;
  const doCleanup = tick % 100 === 0;

  const onlineIds = doCleanup ? new Set() : null;
  const onlinePlayerInfos = [];
  const activeDimensions = needActiveDims ? new Map() : null;

  for (const player of world.getAllPlayers()) {
    if (!isValidEntity(player)) continue;
    const dim = player.dimension;
    const dimId = dim.id;
    if (onlineIds) onlineIds.add(player.id);
    if (needPlayerLocs) {
      onlinePlayerInfos.push({
        player,
        id: player.id,
        dimId,
        location: player.location,
        gameMode: player.getGameMode(),
      });
    }
    if (activeDimensions && !activeDimensions.has(dimId)) {
      activeDimensions.set(dimId, dim);
    }
    tickWeirdArmorPlayer(player, dimId);
    tickJetpackPlayer(player);
  }

  // Clean up disconnected players & untracked golem states
  if (onlineIds) {
    for (const id of playerArmorStates.keys()) {
      if (!onlineIds.has(id)) playerArmorStates.delete(id);
    }
    for (const id of playerCooldowns.keys()) {
      if (!onlineIds.has(id)) playerCooldowns.delete(id);
    }
    for (const id of lastQuakeTick.keys()) {
      if (!onlineIds.has(id)) lastQuakeTick.delete(id);
    }
    for (const id of lastNerfShotTick.keys()) {
      if (!onlineIds.has(id)) lastNerfShotTick.delete(id);
    }
    for (const id of lastDartReloadTick.keys()) {
      if (!onlineIds.has(id)) lastDartReloadTick.delete(id);
    }
    for (const id of lastStampTick.keys()) {
      if (!onlineIds.has(id)) lastStampTick.delete(id);
    }
    for (const id of lastStampUndo.keys()) {
      if (!onlineIds.has(id)) lastStampUndo.delete(id);
    }
    for (const id of pendingGunSync.keys()) {
      if (!onlineIds.has(id)) pendingGunSync.delete(id);
    }
    for (const id of lastLaserShotTick.keys()) {
      if (!onlineIds.has(id)) lastLaserShotTick.delete(id);
    }
    for (const id of golemStates.keys()) {
      if (!knownGolems.has(id)) golemStates.delete(id);
    }
    for (const id of jetpackStates.keys()) {
      if (!onlineIds.has(id)) jetpackStates.delete(id);
    }
    for (const id of activeWardenChargers.keys()) {
      if (!onlineIds.has(id)) activeWardenChargers.delete(id);
    }
    for (const id of activeBlazeChargers.keys()) {
      if (!onlineIds.has(id)) activeBlazeChargers.delete(id);
    }
    for (const id of hyperStates.keys()) {
      if (!knownHyperCreepers.has(id)) hyperStates.delete(id);
    }
  }

  tickRapidShooters();
  tickPendingGunSync();
  tickWardenChargers();
  tickBlazeChargers();
  tickSkySpins();
  tickPrimedFireTnts();
  tickFireTntFireballs();
  tickMechLasers();
  tickKnockbackStickFlights();
  tickActiveDarts(onlinePlayerInfos);
  tickWeirdGolems(activeDimensions);
  tickHyperCreepers(onlinePlayerInfos, activeDimensions);
}, 1);
