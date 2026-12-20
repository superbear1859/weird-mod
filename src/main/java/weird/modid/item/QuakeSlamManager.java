package weird.modid.item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import weird.modid.WandConfig;

/**
 * Manages the Infinity Quake Sword's overhead-to-ground slam and expanding cosmic shockwave.
 */
public final class QuakeSlamManager {
	private static final DustParticleOptions COSMIC_PURPLE = new DustParticleOptions(0xA833FF, 1.85F);
	private static final DustParticleOptions COSMIC_BLUE = new DustParticleOptions(0x22CCFF, 1.75F);
	private static final DustParticleOptions COSMIC_VIOLET = new DustParticleOptions(0x6600FF, 1.55F);

	private static final int WINDUP_TICKS = 5;
	private static final int WAVE_TICKS = 6;
	private static final int MAX_ACTIVE_PER_LEVEL = 30;

	private static final Map<ResourceKey<Level>, List<PendingSlam>> ACTIVE_SLAMS = new HashMap<>();
	private static final Map<UUID, Long> LAST_TRIGGER_TICK = new HashMap<>();

	private QuakeSlamManager() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(QuakeSlamManager::tickLevel);
	}

	public static void triggerSlam(ServerPlayer player, ItemStack stack) {
		if (!player.isAlive() || player.isSpectator() || !stack.is(ModItems.INFINITY_QUAKE_SWORD)) {
			return;
		}
		if (player.getCooldowns().isOnCooldown(stack)) {
			return;
		}

		ServerLevel level = player.level();
		long gameTime = level.getGameTime();
		Long lastTick = LAST_TRIGGER_TICK.get(player.getUUID());
		if (lastTick != null && lastTick == gameTime) {
			return;
		}
		LAST_TRIGGER_TICK.put(player.getUUID(), gameTime);

		Vec3 look = player.getLookAngle();
		Vec3 horiz = new Vec3(look.x, 0.0, look.z);
		if (horiz.lengthSqr() < 1.0E-4) {
			horiz = new Vec3(0.0, 0.0, 1.0);
		} else {
			horiz = horiz.normalize();
		}

		double targetX = player.getX() + horiz.x * 2.2;
		double targetZ = player.getZ() + horiz.z * 2.2;
		Vec3 scanTop = new Vec3(targetX, player.getY() + 2.0, targetZ);
		Vec3 scanBottom = new Vec3(targetX, player.getY() - 6.0, targetZ);
		BlockHitResult groundHit = level.clip(
				new ClipContext(scanTop, scanBottom, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)
		);
		double impactY = groundHit.getType() != HitResult.Type.MISS ? groundHit.getLocation().y : player.getY();
		Vec3 impactPos = new Vec3(targetX, impactY, targetZ);

		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.PLAYER_ATTACK_SWEEP,
				SoundSource.PLAYERS,
				0.9F,
				0.65F
		);
		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.MACE_SMASH_AIR,
				SoundSource.PLAYERS,
				0.75F,
				0.8F
		);

		int cooldown = WandConfig.getQuakeCooldown();
		if (cooldown > 0) {
			player.getCooldowns().addCooldown(stack, cooldown);
		}

		PendingSlam slam = new PendingSlam(
				player.getUUID(),
				player.getEyePosition(),
				impactPos,
				WandConfig.getQuakeSize()
		);
		stepSlam(level, slam);

		if (slam.age < WINDUP_TICKS + WAVE_TICKS) {
			List<PendingSlam> slams = ACTIVE_SLAMS.computeIfAbsent(level.dimension(), k -> new ArrayList<>());
			if (slams.size() >= MAX_ACTIVE_PER_LEVEL) {
				slams.removeFirst();
			}
			slams.add(slam);
		}
	}

	public static boolean triggerBeam(ServerPlayer player, ItemStack stack) {
		if (!player.isAlive() || player.isSpectator() || !stack.is(ModItems.INFINITY_QUAKE_SWORD)) {
			return false;
		}
		if (player.getCooldowns().isOnCooldown(stack)) {
			return false;
		}

		ServerLevel level = player.level();
		if (player.getHealth() < player.getMaxHealth() * 0.5F) {
			level.playSound(
					null,
					player.getX(),
					player.getY(),
					player.getZ(),
					SoundEvents.AMETHYST_BLOCK_CHIME,
					SoundSource.PLAYERS,
					0.7F,
					0.55F
			);
			player.sendOverlayMessage(
					Component.literal("Need at least half health to shoot the Cosmic Quake Beam!")
							.withStyle(ChatFormatting.RED)
			);
			return false;
		}

		Vec3 eyePos = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		Vec3 dir = look.lengthSqr() > 1.0E-6 ? look.normalize() : new Vec3(0.0, 0.0, 1.0);
		double maxRange = WandConfig.getQuakeBeamRange();
		Vec3 maxEnd = eyePos.add(dir.scale(maxRange));

		BlockHitResult blockHit = level.clip(
				new ClipContext(eyePos, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)
		);
		Vec3 clipEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;

		LivingEntity hitTarget = findClosestTargetOnBeam(level, player, eyePos, clipEnd);
		Vec3 impactPos = hitTarget != null ? hitTarget.getBoundingBox().getCenter() : clipEnd;

		Vec3 handStart = eyePos.add(dir.scale(0.85)).add(0.0, -0.2, 0.0);
		spawnCosmicBeam(level, handStart, impactPos, dir);

		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.WARDEN_SONIC_BOOM,
				SoundSource.PLAYERS,
				1.1F,
				1.35F
		);
		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.BEACON_ACTIVATE,
				SoundSource.PLAYERS,
				0.75F,
				1.6F
		);

		DamageSource boomSource = level.damageSources().sonicBoom(player);
		AABB corridor = new AABB(eyePos, impactPos).inflate(1.25);
		List<LivingEntity> beamTargets = level.getEntitiesOfClass(LivingEntity.class, corridor, LivingEntity::isAlive);
		for (LivingEntity target : beamTargets) {
			if (target.getUUID().equals(player.getUUID())) {
				continue;
			}
			if (target instanceof Player otherPlayer && (otherPlayer.isCreative() || otherPlayer.isSpectator())) {
				continue;
			}
			Vec3 center = target.getBoundingBox().getCenter();
			if (distanceSqPointToSegment(center, eyePos, impactPos) <= 1.0) {
				obliterateTarget(level, target, boomSource);
			}
		}

		PendingSlam beamShockwave = new PendingSlam(
				player.getUUID(),
				eyePos,
				impactPos,
				WandConfig.getQuakeSize()
		);
		beamShockwave.age = WINDUP_TICKS;
		stepSlam(level, beamShockwave);
		if (beamShockwave.age < WINDUP_TICKS + WAVE_TICKS) {
			List<PendingSlam> slams = ACTIVE_SLAMS.computeIfAbsent(level.dimension(), k -> new ArrayList<>());
			if (slams.size() >= MAX_ACTIVE_PER_LEVEL) {
				slams.removeFirst();
			}
			slams.add(beamShockwave);
		}

		int cooldown = WandConfig.getQuakeCooldown();
		if (cooldown > 0) {
			player.getCooldowns().addCooldown(stack, cooldown);
		}
		return true;
	}

	private static LivingEntity findClosestTargetOnBeam(
			ServerLevel level,
			ServerPlayer attacker,
			Vec3 start,
			Vec3 end
	) {
		AABB searchBox = new AABB(start, end).inflate(1.0);
		List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, searchBox, LivingEntity::isAlive);

		LivingEntity closest = null;
		double bestDistSq = Double.MAX_VALUE;
		for (LivingEntity candidate : candidates) {
			if (candidate.getUUID().equals(attacker.getUUID())) {
				continue;
			}
			if (candidate instanceof Player otherPlayer && (otherPlayer.isCreative() || otherPlayer.isSpectator())) {
				continue;
			}
			AABB padded = candidate.getBoundingBox().inflate(0.65);
			double distSq;
			if (padded.contains(start)) {
				distSq = 0.0;
			} else {
				Optional<Vec3> hit = padded.clip(start, end);
				if (hit.isEmpty()) {
					continue;
				}
				distSq = start.distanceToSqr(hit.get());
			}
			if (distSq < bestDistSq) {
				bestDistSq = distSq;
				closest = candidate;
			}
		}
		return closest;
	}

	private static void spawnCosmicBeam(ServerLevel level, Vec3 start, Vec3 end, Vec3 dir) {
		Vec3 delta = end.subtract(start);
		double dist = delta.length();
		if (dist < 0.05) {
			return;
		}
		Vec3 ref = Math.abs(dir.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
		Vec3 right = dir.cross(ref).normalize();
		Vec3 up = right.cross(dir).normalize();

		int steps = Math.min(200, Math.max(8, (int) Math.ceil(dist / 0.45)));
		double nextRing = 5.0;
		for (int i = 0; i <= steps; i++) {
			double t = (double) i / steps;
			double d = dist * t;
			Vec3 point = start.add(delta.scale(t));
			double theta = i * 0.55;
			Vec3 offset = right.scale(Math.cos(theta) * 0.28).add(up.scale(Math.sin(theta) * 0.28));

			Vec3 s1 = point.add(offset);
			Vec3 s2 = point.subtract(offset);
			level.sendParticles(COSMIC_PURPLE, s1.x, s1.y, s1.z, 1, 0.04, 0.04, 0.04, 0.0);
			level.sendParticles(COSMIC_BLUE, s2.x, s2.y, s2.z, 1, 0.04, 0.04, 0.04, 0.0);
			level.sendParticles(ParticleTypes.END_ROD, point.x, point.y, point.z, 1, 0.03, 0.03, 0.03, 0.01);
			if (i % 2 == 0) {
				level.sendParticles(COSMIC_VIOLET, point.x, point.y, point.z, 1, 0.06, 0.06, 0.06, 0.0);
				level.sendParticles(ParticleTypes.REVERSE_PORTAL, point.x, point.y, point.z, 1, 0.08, 0.08, 0.08, 0.04);
			}
			if (d >= nextRing) {
				level.sendParticles(ParticleTypes.SONIC_BOOM, point.x, point.y, point.z, 1, 0.0, 0.0, 0.0, 0.0);
				nextRing += 5.0;
			}
		}
	}

	private static double distanceSqPointToSegment(Vec3 p, Vec3 a, Vec3 b) {
		Vec3 ab = b.subtract(a);
		double lenSq = ab.lengthSqr();
		if (lenSq < 1.0E-8) {
			return p.distanceToSqr(a);
		}
		double proj = Math.clamp(p.subtract(a).dot(ab) / lenSq, 0.0, 1.0);
		return p.distanceToSqr(a.add(ab.scale(proj)));
	}

	private static void obliterateTarget(ServerLevel level, LivingEntity target, DamageSource boomSource) {
		double midY = target.getY() + target.getBbHeight() * 0.5;
		target.setInvulnerableTime(0);
		target.hurtServer(level, boomSource, 1_000_000.0F);
		if (target.isAlive()) {
			target.setInvulnerableTime(0);
			target.hurtServer(level, level.damageSources().genericKill(), 1_000_000.0F);
		}
		if (target.isAlive()) {
			target.kill(level);
		}

		level.sendParticles(ParticleTypes.SONIC_BOOM, target.getX(), midY, target.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
		level.sendParticles(COSMIC_PURPLE, target.getX(), midY, target.getZ(), 14, 0.4, 0.5, 0.4, 0.08);
		level.sendParticles(COSMIC_BLUE, target.getX(), midY, target.getZ(), 14, 0.4, 0.5, 0.4, 0.08);
	}

	private static void tickLevel(ServerLevel level) {
		List<PendingSlam> slams = ACTIVE_SLAMS.get(level.dimension());
		if (slams == null || slams.isEmpty()) {
			return;
		}

		Iterator<PendingSlam> it = slams.iterator();
		while (it.hasNext()) {
			PendingSlam slam = it.next();
			stepSlam(level, slam);
			if (slam.age >= WINDUP_TICKS + WAVE_TICKS) {
				it.remove();
			}
		}
		if (slams.isEmpty()) {
			ACTIVE_SLAMS.remove(level.dimension());
		}
	}

	private static void stepSlam(ServerLevel level, PendingSlam slam) {
		if (slam.age < WINDUP_TICKS) {
			spawnDownwardArcSlice(level, slam);
		} else {
			if (slam.age == WINDUP_TICKS) {
				executeGroundImpact(level, slam);
			}
			spawnCosmicRingStep(level, slam, slam.age - WINDUP_TICKS);
		}
		slam.age++;
	}

	private static void spawnDownwardArcSlice(ServerLevel level, PendingSlam slam) {
		Vec3 startHigh = slam.originPos.add(0.0, 1.3, 0.0);
		double t0 = (double) slam.age / WINDUP_TICKS;
		double t1 = (double) (slam.age + 1) / WINDUP_TICKS;

		for (int sub = 0; sub < 3; sub++) {
			double t = t0 + (t1 - t0) * ((sub + 0.5) / 3.0);
			// Arch upward cleanly before crashing down into impactPos.
			double lift = Math.sin(t * Math.PI) * 1.15;
			Vec3 point = startHigh.lerp(slam.impactPos, t).add(0.0, lift, 0.0);
			level.sendParticles(COSMIC_PURPLE, point.x, point.y, point.z, 3, 0.08, 0.08, 0.08, 0.0);
			level.sendParticles(COSMIC_BLUE, point.x, point.y, point.z, 3, 0.08, 0.08, 0.08, 0.0);
			level.sendParticles(ParticleTypes.END_ROD, point.x, point.y, point.z, 1, 0.05, 0.05, 0.05, 0.01);
		}
	}

	private static void executeGroundImpact(ServerLevel level, PendingSlam slam) {
		Vec3 impact = slam.impactPos;
		level.playSound(
				null,
				impact.x,
				impact.y,
				impact.z,
				SoundEvents.WARDEN_SONIC_BOOM,
				SoundSource.PLAYERS,
				1.4F,
				1.15F
		);
		level.playSound(
				null,
				impact.x,
				impact.y,
				impact.z,
				SoundEvents.MACE_SMASH_GROUND_HEAVY,
				SoundSource.PLAYERS,
				1.2F,
				0.9F
		);

		level.sendParticles(ParticleTypes.SONIC_BOOM, impact.x, impact.y + 0.6, impact.z, 1, 0.0, 0.0, 0.0, 0.0);
		level.sendParticles(ParticleTypes.GUST, impact.x, impact.y + 0.4, impact.z, 4, 0.5, 0.2, 0.5, 0.05);
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, impact.x, impact.y + 0.5, impact.z, 25, 0.8, 0.4, 0.8, 0.2);

		double halfExtent = slam.size * 0.5;
		AABB box = new AABB(
				impact.x - halfExtent,
				impact.y - 2.0,
				impact.z - halfExtent,
				impact.x + halfExtent,
				impact.y + 3.5,
				impact.z + halfExtent
		);

		ServerPlayer attacker = level.getServer().getPlayerList().getPlayer(slam.attackerId);
		DamageSource boomSource = attacker != null
				? level.damageSources().sonicBoom(attacker)
				: level.damageSources().genericKill();

		List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive);
		for (LivingEntity target : targets) {
			if (target.getUUID().equals(slam.attackerId)) {
				continue;
			}
			if (target instanceof Player otherPlayer && (otherPlayer.isCreative() || otherPlayer.isSpectator())) {
				continue;
			}

			obliterateTarget(level, target, boomSource);
		}
	}

	private static void spawnCosmicRingStep(ServerLevel level, PendingSlam slam, int waveStep) {
		Vec3 impact = slam.impactPos;
		double frac = (double) (waveStep + 1) / WAVE_TICKS;
		double ringRadius = Math.max(0.6, (slam.size * 0.5) * frac);
		double y = impact.y + 0.18;

		int points = Math.min(64, Math.max(28, (int) Math.round(ringRadius * 14.0)));
		for (int i = 0; i < points; i++) {
			double angle = (2.0 * Math.PI * i) / points;
			double cos = Math.cos(angle);
			double sin = Math.sin(angle);
			// Blend circle and square perimeter so the 5x5 cosmic ring visibly fills the square blast!
			double maxAbs = Math.max(Math.abs(cos), Math.abs(sin));
			double sqX = cos / maxAbs;
			double sqZ = sin / maxAbs;
			double rx = (cos * 0.45 + sqX * 0.55) * ringRadius;
			double rz = (sin * 0.45 + sqZ * 0.55) * ringRadius;

			double px = impact.x + rx;
			double pz = impact.z + rz;

			DustParticleOptions dust = switch (i % 3) {
				case 0 -> COSMIC_PURPLE;
				case 1 -> COSMIC_BLUE;
				default -> COSMIC_VIOLET;
			};
			level.sendParticles(dust, px, y, pz, 2, 0.12, 0.14, 0.12, 0.02);

			if (i % 3 == 0) {
				level.sendParticles(ParticleTypes.END_ROD, px, y + 0.15, pz, 1, 0.08, 0.12, 0.08, 0.03);
			} else if (i % 3 == 1) {
				level.sendParticles(ParticleTypes.REVERSE_PORTAL, px, y + 0.12, pz, 2, 0.1, 0.12, 0.1, 0.05);
			} else {
				level.sendParticles(ParticleTypes.WITCH, px, y + 0.12, pz, 1, 0.1, 0.1, 0.1, 0.03);
			}
		}

		if (waveStep == 2) {
			double burstDist = ringRadius * 0.85;
			level.sendParticles(ParticleTypes.SONIC_BOOM, impact.x + burstDist, y + 0.45, impact.z, 1, 0.0, 0.0, 0.0, 0.0);
			level.sendParticles(ParticleTypes.SONIC_BOOM, impact.x - burstDist, y + 0.45, impact.z, 1, 0.0, 0.0, 0.0, 0.0);
			level.sendParticles(ParticleTypes.SONIC_BOOM, impact.x, y + 0.45, impact.z + burstDist, 1, 0.0, 0.0, 0.0, 0.0);
			level.sendParticles(ParticleTypes.SONIC_BOOM, impact.x, y + 0.45, impact.z - burstDist, 1, 0.0, 0.0, 0.0, 0.0);
		}
	}

	private static final class PendingSlam {
		final UUID attackerId;
		final Vec3 originPos;
		final Vec3 impactPos;
		final double size;
		int age;

		PendingSlam(UUID attackerId, Vec3 originPos, Vec3 impactPos, double size) {
			this.attackerId = attackerId;
			this.originPos = originPos;
			this.impactPos = impactPos;
			this.size = size;
		}
	}
}
