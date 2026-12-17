import {
  CommandPermissionLevel,
  CustomCommandParamType,
  CustomCommandStatus,
  Difficulty,
  EntityComponentTypes,
  EntityDamageCause,
  EquipmentSlot,
  GameMode,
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
  safePlaySound(dim, "mob.slime.big", pos, { volume: 0.9, pitch: 1.15 });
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
  safePlaySound(dim, "mob.slime.jump", pos, { volume: 0.9, pitch: 1.25 });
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

function tickWeirdGolems(onlinePlayerInfos, activeDimensions) {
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

    // Gentle Follow Nearby Player when idle (every 8 ticks using cached onlinePlayerInfos)
    if (
      system.currentTick % 8 === 0 &&
      system.currentTick - state.lastCombatTick > 40 &&
      onlinePlayerInfos.length > 0 &&
      golem.isOnGround
    ) {
      const gDimId = dim.id;
      const gLoc = golem.location;
      let nearestLoc = null;
      let bestDistSq = 24 * 24;
      for (const pInfo of onlinePlayerInfos) {
        if (pInfo.dimId !== gDimId || pInfo.gameMode === GameMode.Spectator) continue;
        const dx = pInfo.location.x - gLoc.x;
        const dy = pInfo.location.y - gLoc.y;
        const dz = pInfo.location.z - gLoc.z;
        const dSq = dx * dx + dy * dy + dz * dz;
        if (dSq < bestDistSq) {
          bestDistSq = dSq;
          nearestLoc = pInfo.location;
        }
      }
      if (nearestLoc && bestDistSq > 5.5 * 5.5) {
        const d = horizontalDir(gLoc.x, gLoc.z, nearestLoc.x, nearestLoc.z);
        applySafeKnockback(golem, d.x, d.z, 0.25 * golemSpeedMult, 0);
      }
    }
  }
}

function trySummonWeirdGolem(block) {
  const dim = block.dimension;
  const { x, y, z } = block.location;
  const center = dim.getBlock({ x, y: y - 1, z });
  const base = dim.getBlock({ x, y: y - 2, z });
  if (!center || !base || !COPPER_BULB_IDS.has(center.typeId) || !COPPER_BULB_IDS.has(base.typeId)) return;

  const orientations = [
    [
      { x: x - 1, y: y - 1, z },
      { x: x + 1, y: y - 1, z },
      { x: x - 1, y, z },
      { x: x + 1, y, z },
      { x: x - 1, y: y - 2, z },
      { x: x + 1, y: y - 2, z },
    ],
    [
      { x, y: y - 1, z: z - 1 },
      { x, y: y - 1, z: z + 1 },
      { x, y, z: z - 1 },
      { x, y, z: z + 1 },
      { x, y: y - 2, z: z - 1 },
      { x, y: y - 2, z: z + 1 },
    ],
  ];

  for (const [arm1Pos, arm2Pos, air1, air2, air3, air4] of orientations) {
    const arm1 = dim.getBlock(arm1Pos);
    const arm2 = dim.getBlock(arm2Pos);
    const a1 = dim.getBlock(air1);
    const a2 = dim.getBlock(air2);
    const a3 = dim.getBlock(air3);
    const a4 = dim.getBlock(air4);
    if (!arm1 || !arm2 || !a1 || !a2 || !a3 || !a4) continue;
    if (!COPPER_BULB_IDS.has(arm1.typeId) || !COPPER_BULB_IDS.has(arm2.typeId)) continue;
    if (!a1.isAir || !a2.isAir || !a3.isAir || !a4.isAir) continue;

    try {
      block.setType("minecraft:air");
      center.setType("minecraft:air");
      base.setType("minecraft:air");
      arm1.setType("minecraft:air");
      arm2.setType("minecraft:air");

      const spawnPos = { x: x + 0.5, y: y - 1.95, z: z + 0.5 };
      const spawned = dim.spawnEntity("weird_mod:weird_golem", spawnPos);
      if (isValidEntity(spawned)) {
        knownGolems.set(spawned.id, spawned);
      }
      safePlaySound(dim, "block.copper_bulb.turn_on", spawnPos, { volume: 1.0, pitch: 1.2 });
      safePlaySound(dim, "random.levelup", spawnPos, { volume: 0.9, pitch: 1.1 });
      spawnSparkBurst(dim, { x: spawnPos.x, y: spawnPos.y + 1.3, z: spawnPos.z }, 20, 0.8);
      spawnParticleBurst(dim, "minecraft:villager_happy", { x: spawnPos.x, y: spawnPos.y + 1.5, z: spawnPos.z }, 6, 0.6, 0.7, 0.6);
      spawnParticleBurst(dim, "minecraft:totem_particle", { x: spawnPos.x, y: spawnPos.y + 1.3, z: spawnPos.z }, 5, 0.5, 0.6, 0.5);
    } catch {}
    return;
  }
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
// Startup Registration: Custom Commands & Custom Item Components V2
// ---------------------------------------------------------------------------
system.beforeEvents.startup.subscribe((init) => {
  const cmdReg = init.customCommandRegistry;
  cmdReg.registerEnum("weird_mod:action", ["set", "status", "reset", "stamp", "undo"]);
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

      return { status: CustomCommandStatus.Failure, message: "Usage: /weirdmod <set|status|reset|stamp|undo>" };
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
        triggerQuakeSlam(event.source);
      }
    },
    onHitEntity(event) {
      if (event.attackingEntity instanceof Player) {
        triggerQuakeSlam(event.attackingEntity);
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
  }
});

function stopHeldItemLoops(player) {
  if (player instanceof Player) {
    activeRapidShooters.delete(player.id);
    activeLaserPilots.delete(player.id);
    flushPendingGunAmmo(player);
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

world.afterEvents.entityHitEntity.subscribe((event) => {
  const { damagingEntity, hitEntity } = event;
  if (!isValidEntity(damagingEntity)) return;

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
  if (isValidEntity(e) && e.typeId === "weird_mod:weird_golem") {
    knownGolems.set(e.id, e);
  }
});

world.afterEvents.entityLoad.subscribe((event) => {
  const e = event.entity;
  if (isValidEntity(e) && e.typeId === "weird_mod:weird_golem") {
    knownGolems.set(e.id, e);
  }
});

world.afterEvents.entityHurt.subscribe((event) => {
  const { hurtEntity, damage, damageSource } = event;
  if (!isValidEntity(hurtEntity)) return;

  if (hurtEntity.typeId === "weird_mod:weird_golem") {
    const state = getGolemState(hurtEntity);
    const hp = hurtEntity.getComponent(EntityComponentTypes.Health);
    if (hp) {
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
  if (!isValidEntity(projectile) || projectile.typeId !== "weird_mod:nerf_dart") return;

  const info = activeDarts.get(projectile.id);
  if (info && info.inGroundTick < 0) {
    info.inGroundTick = system.currentTick;
  }
  spawnColorBurst(projectile.dimension, location, 1.0, 0.42, 0.0, 0.06, 2, 0.1);
  spawnColorBurst(projectile.dimension, location, 0.12, 0.53, 1.0, 0.06, 1, 0.1);
});

world.afterEvents.playerPlaceBlock.subscribe((event) => {
  const typeId = event.block.typeId;
  if (typeId === "minecraft:carved_pumpkin" || typeId === "minecraft:lit_pumpkin") {
    trySummonWeirdGolem(event.block);
  }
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

  const needPlayerLocs = (activeDarts.size > 0 && tick % 4 === 0) || (knownGolems.size > 0 && tick % 8 === 0);
  const needActiveDims = tick - lastGolemReconcileTick >= 120;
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
  }

  tickRapidShooters();
  tickPendingGunSync();
  tickMechLasers();
  tickActiveDarts(onlinePlayerInfos);
  tickWeirdGolems(onlinePlayerInfos, activeDimensions);
}, 1);
