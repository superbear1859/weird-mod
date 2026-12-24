package weird.modid;

/**
 * Runtime-tunable configuration values for wands and swords.
 */
public final class WandConfig {
	public static final double DEFAULT_RANGE = 32.0;
	public static final double MIN_RANGE = 4.0;
	public static final double MAX_RANGE = 128.0;

	public static final int DEFAULT_COOLDOWN = 10;
	public static final int MIN_COOLDOWN = 0;
	public static final int MAX_COOLDOWN = 200;

	public static final double DEFAULT_RADIUS = 0.0;
	public static final double MIN_RADIUS = 0.0;
	public static final double MAX_RADIUS = 32.0;

	public static final int DEFAULT_SPARKLES = 35;
	public static final int MIN_SPARKLES = 5;
	public static final int MAX_SPARKLES = 200;

	public static final double DEFAULT_DUST_RANGE = 16.0;
	public static final double MIN_DUST_RANGE = 4.0;
	public static final double MAX_DUST_RANGE = 64.0;

	public static final double DEFAULT_DUST_WIDTH = 2.8;
	public static final double MIN_DUST_WIDTH = 0.8;
	public static final double MAX_DUST_WIDTH = 16.0;

	public static final int DEFAULT_DUST_COOLDOWN = 6;
	public static final int MIN_DUST_COOLDOWN = 0;
	public static final int MAX_DUST_COOLDOWN = 200;

	public static final double DEFAULT_QUAKE_SIZE = 5.0;
	public static final double MIN_QUAKE_SIZE = 3.0;
	public static final double MAX_QUAKE_SIZE = 25.0;

	public static final int DEFAULT_QUAKE_COOLDOWN = 16;
	public static final int MIN_QUAKE_COOLDOWN = 0;
	public static final int MAX_QUAKE_COOLDOWN = 200;

	public static final double DEFAULT_QUAKE_BEAM_RANGE = 40.0;
	public static final double MIN_QUAKE_BEAM_RANGE = 8.0;
	public static final double MAX_QUAKE_BEAM_RANGE = 128.0;

	public static final int DEFAULT_WEIRD_COOLDOWN = 20;
	public static final int MIN_WEIRD_COOLDOWN = 0;
	public static final int MAX_WEIRD_COOLDOWN = 200;

	public static final double DEFAULT_WEIRD_POWER = 1.0;
	public static final double MIN_WEIRD_POWER = 0.5;
	public static final double MAX_WEIRD_POWER = 5.0;

	public static final double DEFAULT_GOLEM_POWER = 1.0;
	public static final double MIN_GOLEM_POWER = 0.5;
	public static final double MAX_GOLEM_POWER = 5.0;

	public static final double DEFAULT_GOLEM_SPEED = 1.0;
	public static final double MIN_GOLEM_SPEED = 0.5;
	public static final double MAX_GOLEM_SPEED = 3.0;

	public static final double DEFAULT_GOLEM_HEALTH = 120.0;
	public static final double MIN_GOLEM_HEALTH = 20.0;
	public static final double MAX_GOLEM_HEALTH = 1000.0;

	public static final int DEFAULT_GOLEM_LASER_COOLDOWN = 0;
	public static final int MIN_GOLEM_LASER_COOLDOWN = 0;
	public static final int MAX_GOLEM_LASER_COOLDOWN = 100;

	public static final double DEFAULT_GOLEM_LASER_RANGE = 128.0;
	public static final double MIN_GOLEM_LASER_RANGE = 16.0;
	public static final double MAX_GOLEM_LASER_RANGE = 256.0;

	public static final int DEFAULT_NERF_COOLDOWN = 3;
	public static final int MIN_NERF_COOLDOWN = 1;
	public static final int MAX_NERF_COOLDOWN = 40;

	public static final double DEFAULT_NERF_SPEED = 2.6;
	public static final double MIN_NERF_SPEED = 0.5;
	public static final double MAX_NERF_SPEED = 6.0;

	public static final double DEFAULT_NERF_DAMAGE = 4.0;
	public static final double MIN_NERF_DAMAGE = 0.0;
	public static final double MAX_NERF_DAMAGE = 100.0;

	public static final double DEFAULT_NERF_KNOCKBACK = 0.7;
	public static final double MIN_NERF_KNOCKBACK = 0.0;
	public static final double MAX_NERF_KNOCKBACK = 5.0;

	public static final int DEFAULT_NERF_AMMO_MAX = 0;
	public static final int MIN_NERF_AMMO_MAX = 0;
	public static final int MAX_NERF_AMMO_MAX = 9999;

	public static final int DEFAULT_HYPER_CHARGE_HITS = 2;
	public static final int MIN_HYPER_CHARGE_HITS = 1;
	public static final int MAX_HYPER_CHARGE_HITS = 20;

	public static final double DEFAULT_HYPER_POWER = 4.0;
	public static final double MIN_HYPER_POWER = 1.0;
	public static final double MAX_HYPER_POWER = 12.0;

	public static final double DEFAULT_HYPER_SPEED = 1.0;
	public static final double MIN_HYPER_SPEED = 0.5;
	public static final double MAX_HYPER_SPEED = 3.0;

	public static final double DEFAULT_HYPER_DAMAGE = 7.0;
	public static final double MIN_HYPER_DAMAGE = 1.0;
	public static final double MAX_HYPER_DAMAGE = 50.0;

	public static final double DEFAULT_HYPER_HEALTH = 80.0;
	public static final double MIN_HYPER_HEALTH = 10.0;
	public static final double MAX_HYPER_HEALTH = 500.0;

	public static final int DEFAULT_SKY_SPIN_TICKS = 40;
	public static final int MIN_SKY_SPIN_TICKS = 1;
	public static final int MAX_SKY_SPIN_TICKS = 200;

	public static final double DEFAULT_SUN_BLAST_RADIUS = 18.0;
	public static final double MIN_SUN_BLAST_RADIUS = 0.0;
	public static final double MAX_SUN_BLAST_RADIUS = 64.0;

	public static final int DEFAULT_NIGHT_VISION_SECONDS = 60;
	public static final int MIN_NIGHT_VISION_SECONDS = 0;
	public static final int MAX_NIGHT_VISION_SECONDS = 600;

	public static final int DEFAULT_TIME_WAND_COOLDOWN = 20;
	public static final int MIN_TIME_WAND_COOLDOWN = 0;
	public static final int MAX_TIME_WAND_COOLDOWN = 200;

	public static final double DEFAULT_FIRE_TNT_POWER = 5.5;
	public static final double MIN_FIRE_TNT_POWER = 1.0;
	public static final double MAX_FIRE_TNT_POWER = 16.0;

	public static final int DEFAULT_FIRE_TNT_FIREBALLS = 12;
	public static final int MIN_FIRE_TNT_FIREBALLS = 0;
	public static final int MAX_FIRE_TNT_FIREBALLS = 40;

	public static final int DEFAULT_FIRE_TNT_FUSE = 80;
	public static final int MIN_FIRE_TNT_FUSE = 5;
	public static final int MAX_FIRE_TNT_FUSE = 200;

	public static final double DEFAULT_WARDEN_DAMAGE = 24.0;
	public static final double MIN_WARDEN_DAMAGE = 2.0;
	public static final double MAX_WARDEN_DAMAGE = 200.0;

	public static final double DEFAULT_WARDEN_RANGE = 32.0;
	public static final double MIN_WARDEN_RANGE = 8.0;
	public static final double MAX_WARDEN_RANGE = 128.0;

	public static final int DEFAULT_WARDEN_CHARGE_TICKS = 24;
	public static final int MIN_WARDEN_CHARGE_TICKS = 1;
	public static final int MAX_WARDEN_CHARGE_TICKS = 100;

	public static final int DEFAULT_WARDEN_COOLDOWN = 25;
	public static final int MIN_WARDEN_COOLDOWN = 0;
	public static final int MAX_WARDEN_COOLDOWN = 200;

	public static final double DEFAULT_WARDEN_KNOCKBACK = 2.5;
	public static final double MIN_WARDEN_KNOCKBACK = 0.0;
	public static final double MAX_WARDEN_KNOCKBACK = 10.0;

	public static final double DEFAULT_JETPACK_SPEED = 2.6;
	public static final double MIN_JETPACK_SPEED = 0.5;
	public static final double MAX_JETPACK_SPEED = 8.0;

	public static final double DEFAULT_JETPACK_TURBO = 1.8;
	public static final double MIN_JETPACK_TURBO = 1.0;
	public static final double MAX_JETPACK_TURBO = 4.0;

	public static final double DEFAULT_JETPACK_CLIMB = 0.95;
	public static final double MIN_JETPACK_CLIMB = 0.2;
	public static final double MAX_JETPACK_CLIMB = 4.0;

	public static final int DEFAULT_BLAZE_BURST_COUNT = 3;
	public static final int MIN_BLAZE_BURST_COUNT = 1;
	public static final int MAX_BLAZE_BURST_COUNT = 20;

	public static final double DEFAULT_BLAZE_SPEED = 1.6;
	public static final double MIN_BLAZE_SPEED = 0.5;
	public static final double MAX_BLAZE_SPEED = 5.0;

	public static final int DEFAULT_BLAZE_CHARGE_TICKS = 24;
	public static final int MIN_BLAZE_CHARGE_TICKS = 1;
	public static final int MAX_BLAZE_CHARGE_TICKS = 100;

	public static final int DEFAULT_BLAZE_COOLDOWN = 16;
	public static final int MIN_BLAZE_COOLDOWN = 0;
	public static final int MAX_BLAZE_COOLDOWN = 200;

	public static final int DEFAULT_KNOCKBACK_STICK_POWER = 10000;
	public static final int MIN_KNOCKBACK_STICK_POWER = 1;
	public static final int MAX_KNOCKBACK_STICK_POWER = 100000;

	private static volatile double range = DEFAULT_RANGE;
	private static volatile int cooldown = DEFAULT_COOLDOWN;
	private static volatile double radius = DEFAULT_RADIUS;
	private static volatile int sparkles = DEFAULT_SPARKLES;

	private static volatile double dustRange = DEFAULT_DUST_RANGE;
	private static volatile double dustWidth = DEFAULT_DUST_WIDTH;
	private static volatile int dustCooldown = DEFAULT_DUST_COOLDOWN;

	private static volatile double quakeSize = DEFAULT_QUAKE_SIZE;
	private static volatile int quakeCooldown = DEFAULT_QUAKE_COOLDOWN;
	private static volatile double quakeBeamRange = DEFAULT_QUAKE_BEAM_RANGE;

	private static volatile int weirdCooldown = DEFAULT_WEIRD_COOLDOWN;
	private static volatile double weirdPower = DEFAULT_WEIRD_POWER;

	private static volatile double golemPower = DEFAULT_GOLEM_POWER;
	private static volatile double golemSpeed = DEFAULT_GOLEM_SPEED;
	private static volatile double golemHealth = DEFAULT_GOLEM_HEALTH;
	private static volatile int golemLaserCooldown = DEFAULT_GOLEM_LASER_COOLDOWN;
	private static volatile double golemLaserRange = DEFAULT_GOLEM_LASER_RANGE;

	private static volatile int nerfCooldown = DEFAULT_NERF_COOLDOWN;
	private static volatile double nerfSpeed = DEFAULT_NERF_SPEED;
	private static volatile double nerfDamage = DEFAULT_NERF_DAMAGE;
	private static volatile double nerfKnockback = DEFAULT_NERF_KNOCKBACK;
	private static volatile int nerfAmmoMax = DEFAULT_NERF_AMMO_MAX;

	private static volatile int hyperChargeHits = DEFAULT_HYPER_CHARGE_HITS;
	private static volatile double hyperPower = DEFAULT_HYPER_POWER;
	private static volatile double hyperSpeed = DEFAULT_HYPER_SPEED;
	private static volatile double hyperDamage = DEFAULT_HYPER_DAMAGE;
	private static volatile double hyperHealth = DEFAULT_HYPER_HEALTH;

	private static volatile int skySpinTicks = DEFAULT_SKY_SPIN_TICKS;
	private static volatile double sunBlastRadius = DEFAULT_SUN_BLAST_RADIUS;
	private static volatile int nightVisionSeconds = DEFAULT_NIGHT_VISION_SECONDS;
	private static volatile int timeWandCooldown = DEFAULT_TIME_WAND_COOLDOWN;

	private static volatile double fireTntPower = DEFAULT_FIRE_TNT_POWER;
	private static volatile int fireTntFireballs = DEFAULT_FIRE_TNT_FIREBALLS;
	private static volatile int fireTntFuse = DEFAULT_FIRE_TNT_FUSE;

	private static volatile double wardenDamage = DEFAULT_WARDEN_DAMAGE;
	private static volatile double wardenRange = DEFAULT_WARDEN_RANGE;
	private static volatile int wardenChargeTicks = DEFAULT_WARDEN_CHARGE_TICKS;
	private static volatile int wardenCooldown = DEFAULT_WARDEN_COOLDOWN;
	private static volatile double wardenKnockback = DEFAULT_WARDEN_KNOCKBACK;

	private static volatile double jetpackSpeed = DEFAULT_JETPACK_SPEED;
	private static volatile double jetpackTurbo = DEFAULT_JETPACK_TURBO;
	private static volatile double jetpackClimb = DEFAULT_JETPACK_CLIMB;

	private static volatile int blazeBurstCount = DEFAULT_BLAZE_BURST_COUNT;
	private static volatile double blazeSpeed = DEFAULT_BLAZE_SPEED;
	private static volatile int blazeChargeTicks = DEFAULT_BLAZE_CHARGE_TICKS;
	private static volatile int blazeCooldown = DEFAULT_BLAZE_COOLDOWN;

	private static volatile int knockbackStickPower = DEFAULT_KNOCKBACK_STICK_POWER;

	private WandConfig() {
	}

	public static double getRange() {
		return range;
	}

	public static double setRange(double value) {
		range = Math.clamp(value, MIN_RANGE, MAX_RANGE);
		return range;
	}

	public static int getCooldown() {
		return cooldown;
	}

	public static int setCooldown(int value) {
		cooldown = Math.clamp(value, MIN_COOLDOWN, MAX_COOLDOWN);
		return cooldown;
	}

	public static double getRadius() {
		return radius;
	}

	public static double setRadius(double value) {
		radius = Math.clamp(value, MIN_RADIUS, MAX_RADIUS);
		return radius;
	}

	public static int getSparkles() {
		return sparkles;
	}

	public static int setSparkles(int value) {
		sparkles = Math.clamp(value, MIN_SPARKLES, MAX_SPARKLES);
		return sparkles;
	}

	public static double getDustRange() {
		return dustRange;
	}

	public static double setDustRange(double value) {
		dustRange = Math.clamp(value, MIN_DUST_RANGE, MAX_DUST_RANGE);
		return dustRange;
	}

	public static double getDustWidth() {
		return dustWidth;
	}

	public static double setDustWidth(double value) {
		dustWidth = Math.clamp(value, MIN_DUST_WIDTH, MAX_DUST_WIDTH);
		return dustWidth;
	}

	public static int getDustCooldown() {
		return dustCooldown;
	}

	public static int setDustCooldown(int value) {
		dustCooldown = Math.clamp(value, MIN_DUST_COOLDOWN, MAX_DUST_COOLDOWN);
		return dustCooldown;
	}

	public static double getQuakeSize() {
		return quakeSize;
	}

	public static double setQuakeSize(double value) {
		quakeSize = Math.clamp(value, MIN_QUAKE_SIZE, MAX_QUAKE_SIZE);
		return quakeSize;
	}

	public static int getQuakeCooldown() {
		return quakeCooldown;
	}

	public static int setQuakeCooldown(int value) {
		quakeCooldown = Math.clamp(value, MIN_QUAKE_COOLDOWN, MAX_QUAKE_COOLDOWN);
		return quakeCooldown;
	}

	public static double getQuakeBeamRange() {
		return quakeBeamRange;
	}

	public static double setQuakeBeamRange(double value) {
		quakeBeamRange = Math.clamp(value, MIN_QUAKE_BEAM_RANGE, MAX_QUAKE_BEAM_RANGE);
		return quakeBeamRange;
	}

	public static int getWeirdCooldown() {
		return weirdCooldown;
	}

	public static int setWeirdCooldown(int value) {
		weirdCooldown = Math.clamp(value, MIN_WEIRD_COOLDOWN, MAX_WEIRD_COOLDOWN);
		return weirdCooldown;
	}

	public static double getWeirdPower() {
		return weirdPower;
	}

	public static double setWeirdPower(double value) {
		weirdPower = Math.clamp(value, MIN_WEIRD_POWER, MAX_WEIRD_POWER);
		return weirdPower;
	}

	public static double getGolemPower() {
		return golemPower;
	}

	public static double setGolemPower(double value) {
		golemPower = Math.clamp(value, MIN_GOLEM_POWER, MAX_GOLEM_POWER);
		return golemPower;
	}

	public static double getGolemSpeed() {
		return golemSpeed;
	}

	public static double setGolemSpeed(double value) {
		golemSpeed = Math.clamp(value, MIN_GOLEM_SPEED, MAX_GOLEM_SPEED);
		return golemSpeed;
	}

	public static double getGolemHealth() {
		return golemHealth;
	}

	public static double setGolemHealth(double value) {
		golemHealth = Math.clamp(value, MIN_GOLEM_HEALTH, MAX_GOLEM_HEALTH);
		return golemHealth;
	}

	public static int getGolemLaserCooldown() {
		return golemLaserCooldown;
	}

	public static int setGolemLaserCooldown(int value) {
		golemLaserCooldown = Math.clamp(value, MIN_GOLEM_LASER_COOLDOWN, MAX_GOLEM_LASER_COOLDOWN);
		return golemLaserCooldown;
	}

	public static double getGolemLaserRange() {
		return golemLaserRange;
	}

	public static double setGolemLaserRange(double value) {
		golemLaserRange = Math.clamp(value, MIN_GOLEM_LASER_RANGE, MAX_GOLEM_LASER_RANGE);
		return golemLaserRange;
	}

	public static int getNerfCooldown() {
		return nerfCooldown;
	}

	public static int setNerfCooldown(int value) {
		nerfCooldown = Math.clamp(value, MIN_NERF_COOLDOWN, MAX_NERF_COOLDOWN);
		return nerfCooldown;
	}

	public static double getNerfSpeed() {
		return nerfSpeed;
	}

	public static double setNerfSpeed(double value) {
		nerfSpeed = Math.clamp(value, MIN_NERF_SPEED, MAX_NERF_SPEED);
		return nerfSpeed;
	}

	public static double getNerfDamage() {
		return nerfDamage;
	}

	public static double setNerfDamage(double value) {
		nerfDamage = Math.clamp(value, MIN_NERF_DAMAGE, MAX_NERF_DAMAGE);
		return nerfDamage;
	}

	public static double getNerfKnockback() {
		return nerfKnockback;
	}

	public static double setNerfKnockback(double value) {
		nerfKnockback = Math.clamp(value, MIN_NERF_KNOCKBACK, MAX_NERF_KNOCKBACK);
		return nerfKnockback;
	}

	public static int getNerfAmmoMax() {
		return nerfAmmoMax;
	}

	public static int setNerfAmmoMax(int value) {
		nerfAmmoMax = Math.clamp(value, MIN_NERF_AMMO_MAX, MAX_NERF_AMMO_MAX);
		return nerfAmmoMax;
	}

	public static int getHyperChargeHits() {
		return hyperChargeHits;
	}

	public static int setHyperChargeHits(int value) {
		hyperChargeHits = Math.clamp(value, MIN_HYPER_CHARGE_HITS, MAX_HYPER_CHARGE_HITS);
		return hyperChargeHits;
	}

	public static double getHyperPower() {
		return hyperPower;
	}

	public static double setHyperPower(double value) {
		hyperPower = Math.clamp(value, MIN_HYPER_POWER, MAX_HYPER_POWER);
		return hyperPower;
	}

	public static double getHyperSpeed() {
		return hyperSpeed;
	}

	public static double setHyperSpeed(double value) {
		hyperSpeed = Math.clamp(value, MIN_HYPER_SPEED, MAX_HYPER_SPEED);
		return hyperSpeed;
	}

	public static double getHyperDamage() {
		return hyperDamage;
	}

	public static double setHyperDamage(double value) {
		hyperDamage = Math.clamp(value, MIN_HYPER_DAMAGE, MAX_HYPER_DAMAGE);
		return hyperDamage;
	}

	public static double getHyperHealth() {
		return hyperHealth;
	}

	public static double setHyperHealth(double value) {
		hyperHealth = Math.clamp(value, MIN_HYPER_HEALTH, MAX_HYPER_HEALTH);
		return hyperHealth;
	}

	public static int getSkySpinTicks() {
		return skySpinTicks;
	}

	public static int setSkySpinTicks(int value) {
		skySpinTicks = Math.clamp(value, MIN_SKY_SPIN_TICKS, MAX_SKY_SPIN_TICKS);
		return skySpinTicks;
	}

	public static double getSunBlastRadius() {
		return sunBlastRadius;
	}

	public static double setSunBlastRadius(double value) {
		sunBlastRadius = Math.clamp(value, MIN_SUN_BLAST_RADIUS, MAX_SUN_BLAST_RADIUS);
		return sunBlastRadius;
	}

	public static int getNightVisionSeconds() {
		return nightVisionSeconds;
	}

	public static int setNightVisionSeconds(int value) {
		nightVisionSeconds = Math.clamp(value, MIN_NIGHT_VISION_SECONDS, MAX_NIGHT_VISION_SECONDS);
		return nightVisionSeconds;
	}

	public static int getTimeWandCooldown() {
		return timeWandCooldown;
	}

	public static int setTimeWandCooldown(int value) {
		timeWandCooldown = Math.clamp(value, MIN_TIME_WAND_COOLDOWN, MAX_TIME_WAND_COOLDOWN);
		return timeWandCooldown;
	}

	public static double getFireTntPower() {
		return fireTntPower;
	}

	public static double setFireTntPower(double value) {
		fireTntPower = Math.clamp(value, MIN_FIRE_TNT_POWER, MAX_FIRE_TNT_POWER);
		return fireTntPower;
	}

	public static int getFireTntFireballs() {
		return fireTntFireballs;
	}

	public static int setFireTntFireballs(int value) {
		fireTntFireballs = Math.clamp(value, MIN_FIRE_TNT_FIREBALLS, MAX_FIRE_TNT_FIREBALLS);
		return fireTntFireballs;
	}

	public static int getFireTntFuse() {
		return fireTntFuse;
	}

	public static int setFireTntFuse(int value) {
		fireTntFuse = Math.clamp(value, MIN_FIRE_TNT_FUSE, MAX_FIRE_TNT_FUSE);
		return fireTntFuse;
	}

	public static double getWardenDamage() {
		return wardenDamage;
	}

	public static double setWardenDamage(double value) {
		wardenDamage = Math.clamp(value, MIN_WARDEN_DAMAGE, MAX_WARDEN_DAMAGE);
		return wardenDamage;
	}

	public static double getWardenRange() {
		return wardenRange;
	}

	public static double setWardenRange(double value) {
		wardenRange = Math.clamp(value, MIN_WARDEN_RANGE, MAX_WARDEN_RANGE);
		return wardenRange;
	}

	public static int getWardenChargeTicks() {
		return wardenChargeTicks;
	}

	public static int setWardenChargeTicks(int value) {
		wardenChargeTicks = Math.clamp(value, MIN_WARDEN_CHARGE_TICKS, MAX_WARDEN_CHARGE_TICKS);
		return wardenChargeTicks;
	}

	public static int getWardenCooldown() {
		return wardenCooldown;
	}

	public static int setWardenCooldown(int value) {
		wardenCooldown = Math.clamp(value, MIN_WARDEN_COOLDOWN, MAX_WARDEN_COOLDOWN);
		return wardenCooldown;
	}

	public static double getWardenKnockback() {
		return wardenKnockback;
	}

	public static double setWardenKnockback(double value) {
		wardenKnockback = Math.clamp(value, MIN_WARDEN_KNOCKBACK, MAX_WARDEN_KNOCKBACK);
		return wardenKnockback;
	}

	public static double getJetpackSpeed() {
		return jetpackSpeed;
	}

	public static double setJetpackSpeed(double value) {
		jetpackSpeed = Math.clamp(value, MIN_JETPACK_SPEED, MAX_JETPACK_SPEED);
		return jetpackSpeed;
	}

	public static double getJetpackTurbo() {
		return jetpackTurbo;
	}

	public static double setJetpackTurbo(double value) {
		jetpackTurbo = Math.clamp(value, MIN_JETPACK_TURBO, MAX_JETPACK_TURBO);
		return jetpackTurbo;
	}

	public static double getJetpackClimb() {
		return jetpackClimb;
	}

	public static double setJetpackClimb(double value) {
		jetpackClimb = Math.clamp(value, MIN_JETPACK_CLIMB, MAX_JETPACK_CLIMB);
		return jetpackClimb;
	}

	public static int getBlazeBurstCount() {
		return blazeBurstCount;
	}

	public static int setBlazeBurstCount(int value) {
		blazeBurstCount = Math.clamp(value, MIN_BLAZE_BURST_COUNT, MAX_BLAZE_BURST_COUNT);
		return blazeBurstCount;
	}

	public static double getBlazeSpeed() {
		return blazeSpeed;
	}

	public static double setBlazeSpeed(double value) {
		blazeSpeed = Math.clamp(value, MIN_BLAZE_SPEED, MAX_BLAZE_SPEED);
		return blazeSpeed;
	}

	public static int getBlazeChargeTicks() {
		return blazeChargeTicks;
	}

	public static int setBlazeChargeTicks(int value) {
		blazeChargeTicks = Math.clamp(value, MIN_BLAZE_CHARGE_TICKS, MAX_BLAZE_CHARGE_TICKS);
		return blazeChargeTicks;
	}

	public static int getBlazeCooldown() {
		return blazeCooldown;
	}

	public static int setBlazeCooldown(int value) {
		blazeCooldown = Math.clamp(value, MIN_BLAZE_COOLDOWN, MAX_BLAZE_COOLDOWN);
		return blazeCooldown;
	}

	public static int getKnockbackStickPower() {
		return knockbackStickPower;
	}

	public static int setKnockbackStickPower(int value) {
		knockbackStickPower = Math.clamp(value, MIN_KNOCKBACK_STICK_POWER, MAX_KNOCKBACK_STICK_POWER);
		return knockbackStickPower;
	}

	public static void reset() {
		range = DEFAULT_RANGE;
		cooldown = DEFAULT_COOLDOWN;
		radius = DEFAULT_RADIUS;
		sparkles = DEFAULT_SPARKLES;
		dustRange = DEFAULT_DUST_RANGE;
		dustWidth = DEFAULT_DUST_WIDTH;
		dustCooldown = DEFAULT_DUST_COOLDOWN;
		quakeSize = DEFAULT_QUAKE_SIZE;
		quakeCooldown = DEFAULT_QUAKE_COOLDOWN;
		quakeBeamRange = DEFAULT_QUAKE_BEAM_RANGE;
		weirdCooldown = DEFAULT_WEIRD_COOLDOWN;
		weirdPower = DEFAULT_WEIRD_POWER;
		golemPower = DEFAULT_GOLEM_POWER;
		golemSpeed = DEFAULT_GOLEM_SPEED;
		golemHealth = DEFAULT_GOLEM_HEALTH;
		golemLaserCooldown = DEFAULT_GOLEM_LASER_COOLDOWN;
		golemLaserRange = DEFAULT_GOLEM_LASER_RANGE;
		nerfCooldown = DEFAULT_NERF_COOLDOWN;
		nerfSpeed = DEFAULT_NERF_SPEED;
		nerfDamage = DEFAULT_NERF_DAMAGE;
		nerfKnockback = DEFAULT_NERF_KNOCKBACK;
		nerfAmmoMax = DEFAULT_NERF_AMMO_MAX;
		hyperChargeHits = DEFAULT_HYPER_CHARGE_HITS;
		hyperPower = DEFAULT_HYPER_POWER;
		hyperSpeed = DEFAULT_HYPER_SPEED;
		hyperDamage = DEFAULT_HYPER_DAMAGE;
		hyperHealth = DEFAULT_HYPER_HEALTH;
		skySpinTicks = DEFAULT_SKY_SPIN_TICKS;
		sunBlastRadius = DEFAULT_SUN_BLAST_RADIUS;
		nightVisionSeconds = DEFAULT_NIGHT_VISION_SECONDS;
		timeWandCooldown = DEFAULT_TIME_WAND_COOLDOWN;
		fireTntPower = DEFAULT_FIRE_TNT_POWER;
		fireTntFireballs = DEFAULT_FIRE_TNT_FIREBALLS;
		fireTntFuse = DEFAULT_FIRE_TNT_FUSE;
		wardenDamage = DEFAULT_WARDEN_DAMAGE;
		wardenRange = DEFAULT_WARDEN_RANGE;
		wardenChargeTicks = DEFAULT_WARDEN_CHARGE_TICKS;
		wardenCooldown = DEFAULT_WARDEN_COOLDOWN;
		wardenKnockback = DEFAULT_WARDEN_KNOCKBACK;
		jetpackSpeed = DEFAULT_JETPACK_SPEED;
		jetpackTurbo = DEFAULT_JETPACK_TURBO;
		jetpackClimb = DEFAULT_JETPACK_CLIMB;
		blazeBurstCount = DEFAULT_BLAZE_BURST_COUNT;
		blazeSpeed = DEFAULT_BLAZE_SPEED;
		blazeChargeTicks = DEFAULT_BLAZE_CHARGE_TICKS;
		blazeCooldown = DEFAULT_BLAZE_COOLDOWN;
		knockbackStickPower = DEFAULT_KNOCKBACK_STICK_POWER;
	}
}
