package weird.modid.item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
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
