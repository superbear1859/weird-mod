package weird.modid.item;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import weird.modid.WandConfig;

/**
 * Sustains the flat baseball line-drive wind flight when a mob is smacked by the Knockback 10000 Stick.
 */
public final class KnockbackStickManager {
	private static final DustParticleOptions WIND_CYAN = new DustParticleOptions(0x73E0FF, 1.35F);
	private static final DustParticleOptions WIND_WHITE = new DustParticleOptions(0xE8FAFF, 1.15F);

	private static final Map<ResourceKey<Level>, Map<UUID, BaseballFlight>> ACTIVE_FLIGHTS = new HashMap<>();

	private KnockbackStickManager() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(KnockbackStickManager::tickLevel);
	}

	public static void launchTarget(LivingEntity attacker, LivingEntity target) {
		if (attacker == null || target == null || !target.isAlive() || !(target.level() instanceof ServerLevel level)) {
			return;
		}

		// Compute flat horizontal direction from the attacker's aim (fallback to attacker -> target vector)
		Vec3 look = attacker.getLookAngle();
		double dirX = look.x;
		double dirZ = look.z;
		double horizLen = Math.hypot(dirX, dirZ);
		if (horizLen < 1.0e-4) {
			dirX = target.getX() - attacker.getX();
			dirZ = target.getZ() - attacker.getZ();
			horizLen = Math.hypot(dirX, dirZ);
		}
		if (horizLen < 1.0e-4) {
			dirX = 1.0;
			dirZ = 0.0;
		} else {
			dirX /= horizLen;
			dirZ /= horizLen;
		}

		int power = WandConfig.getKnockbackStickPower();
		double scale = Math.log10(Math.max(1.0, power) + 1.0);
		double launchSpeed = Math.min(7.5, 0.75 + scale * 1.15);
		double initialLift = 0.28;

		// Instant baseball-bat line-drive launch
		target.setDeltaMovement(dirX * launchSpeed, initialLift, dirZ * launchSpeed);
		target.needsSync = true;

		// Crisp bat-crack + wind burst audio & particles
		level.playSound(
				null,
				target.getX(),
				target.getY() + target.getBbHeight() * 0.5,
				target.getZ(),
				SoundEvents.PLAYER_ATTACK_KNOCKBACK,
				SoundSource.PLAYERS,
				1.2F,
				1.35F
		);
		level.playSound(
				null,
				target.getX(),
				target.getY() + target.getBbHeight() * 0.5,
				target.getZ(),
				SoundEvents.BREEZE_SHOOT,
				SoundSource.PLAYERS,
				1.2F,
				1.15F
		);

		double cy = target.getY() + target.getBbHeight() * 0.5;
		level.sendParticles(ParticleTypes.GUST, target.getX(), cy, target.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
		level.sendParticles(ParticleTypes.CLOUD, target.getX(), cy, target.getZ(), 14, 0.35, 0.25, 0.35, 0.14);
		level.sendParticles(WIND_CYAN, target.getX(), cy, target.getZ(), 16, 0.4, 0.3, 0.4, 0.05);

		// For high knockback levels, sustain flat line-drive propulsion so mobs scream straight across the map
		if (power >= 20) {
			int totalTicks = Math.min(55, Math.max(4, (int) Math.round(scale * 7.5)));
			ACTIVE_FLIGHTS
					.computeIfAbsent(level.dimension(), k -> new HashMap<>())
					.put(target.getUUID(), new BaseballFlight(dirX, dirZ, launchSpeed, totalTicks, totalTicks));
		}
	}

	private static void tickLevel(ServerLevel level) {
		Map<UUID, BaseballFlight> flights = ACTIVE_FLIGHTS.get(level.dimension());
		if (flights == null || flights.isEmpty()) {
			return;
		}

		Iterator<Map.Entry<UUID, BaseballFlight>> it = flights.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, BaseballFlight> entry = it.next();
			BaseballFlight flight = entry.getValue();
			Entity entity = level.getEntity(entry.getKey());
			if (!(entity instanceof LivingEntity living) || !living.isAlive() || living.isRemoved()) {
				it.remove();
				continue;
			}

			// If the flying mob smacks into a solid wall, end flight with a wind poof
			if (living.horizontalCollision && flight.ticksLeft < flight.totalTicks - 1) {
				double cy = living.getY() + living.getBbHeight() * 0.5;
				level.sendParticles(ParticleTypes.CLOUD, living.getX(), cy, living.getZ(), 10, 0.3, 0.3, 0.3, 0.08);
				it.remove();
				continue;
			}

			double progress = 1.0 - ((double) flight.ticksLeft / (double) flight.totalTicks);
			double speed = flight.baseSpeed * (1.0 - 0.4 * progress);
			Vec3 current = living.getDeltaMovement();
			// Keep trajectory flat like a baseball line-drive while gently resisting gravity
			double vy = Math.max(current.y, 0.055);
			living.setDeltaMovement(flight.dirX * speed, vy, flight.dirZ * speed);
			living.needsSync = true;

			double cy = living.getY() + living.getBbHeight() * 0.5;
			level.sendParticles(ParticleTypes.CLOUD, living.getX(), cy, living.getZ(), 2, 0.18, 0.12, 0.18, 0.02);
			level.sendParticles(WIND_WHITE, living.getX(), cy, living.getZ(), 3, 0.22, 0.18, 0.22, 0.01);

			flight.ticksLeft--;
			if (flight.ticksLeft <= 0) {
				it.remove();
			}
		}

		if (flights.isEmpty()) {
			ACTIVE_FLIGHTS.remove(level.dimension());
		}
	}

	private static final class BaseballFlight {
		final double dirX;
		final double dirZ;
		final double baseSpeed;
		final int totalTicks;
		int ticksLeft;

		BaseballFlight(double dirX, double dirZ, double baseSpeed, int totalTicks, int ticksLeft) {
			this.dirX = dirX;
			this.dirZ = dirZ;
			this.baseSpeed = baseSpeed;
			this.totalTicks = totalTicks;
			this.ticksLeft = ticksLeft;
		}
	}
}
