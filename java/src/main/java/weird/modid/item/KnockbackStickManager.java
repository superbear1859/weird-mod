package weird.modid.item;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import weird.modid.WandConfig;

/**
 * Sustains the flat baseball line-drive wind flight when a mob or player is smacked by the Knockback 10000 Stick.
 */
public final class KnockbackStickManager {
	private static final DustParticleOptions WIND_CYAN = new DustParticleOptions(0x73E0FF, 1.35F);
	private static final DustParticleOptions WIND_WHITE = new DustParticleOptions(0xE8FAFF, 1.15F);
	private static final long MOVEMENT_CHECK_GRACE_TICKS = 40L;

	private static final Map<ResourceKey<Level>, Map<UUID, BaseballFlight>> ACTIVE_FLIGHTS = new HashMap<>();
	private static final Map<UUID, Long> PLAYER_MOVEMENT_GRACE_UNTIL = new HashMap<>();

	private KnockbackStickManager() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(KnockbackStickManager::tickLevel);
	}

	/**
	 * Returns true while a player is mid-flight from a Knockback Stick hit or briefly decelerating afterward,
	 * so vanilla server movement speed checks do not rubber-band Survival players back to the hit location.
	 */
	public static boolean isExemptFromMovementCheck(ServerPlayer player) {
		if (player == null) {
			return false;
		}
		Long graceUntil = PLAYER_MOVEMENT_GRACE_UNTIL.get(player.getUUID());
		if (graceUntil == null) {
			return false;
		}
		long now = player.level().getGameTime();
		if (now <= graceUntil) {
			return true;
		}
		PLAYER_MOVEMENT_GRACE_UNTIL.remove(player.getUUID());
		return false;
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
		double initialLift = 0.42;

		int totalTicks = power >= 20 ? Math.min(55, Math.max(4, (int) Math.round(scale * 7.5))) : 0;

		// Exempt Survival players from server speed rubber-banding during flight and landing
		if (target instanceof ServerPlayer serverPlayer) {
			long now = level.getGameTime();
			PLAYER_MOVEMENT_GRACE_UNTIL.put(
					serverPlayer.getUUID(),
					now + totalTicks + MOVEMENT_CHECK_GRACE_TICKS
			);
		}

		// Instant baseball-bat line-drive launch
		applyVelocity(target, new Vec3(dirX * launchSpeed, initialLift, dirZ * launchSpeed));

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

		// For high knockback levels, sustain flat line-drive propulsion so mobs & players scream straight across the map
		if (totalTicks > 0) {
			ACTIVE_FLIGHTS
					.computeIfAbsent(level.dimension(), k -> new HashMap<>())
					.put(
							target.getUUID(),
							new BaseballFlight(
									dirX,
									dirZ,
									launchSpeed,
									totalTicks,
									totalTicks,
									target.getX(),
									target.getZ()
							)
					);
		}
	}

	private static void applyVelocity(LivingEntity target, Vec3 velocity) {
		target.setDeltaMovement(velocity);
		target.needsSync = true;
		if (target instanceof ServerPlayer serverPlayer && !serverPlayer.hasDisconnected()) {
			serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(serverPlayer.getId(), velocity));
		}
	}

	private static void tickLevel(ServerLevel level) {
		Map<UUID, BaseballFlight> flights = ACTIVE_FLIGHTS.get(level.dimension());
		if (flights == null || flights.isEmpty()) {
			return;
		}

		long now = level.getGameTime();
		Iterator<Map.Entry<UUID, BaseballFlight>> it = flights.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, BaseballFlight> entry = it.next();
			BaseballFlight flight = entry.getValue();
			Entity entity = level.getEntity(entry.getKey());
			if (!(entity instanceof LivingEntity living) || !living.isAlive() || living.isRemoved()) {
				it.remove();
				continue;
			}

			boolean isPlayer = living instanceof ServerPlayer;
			int elapsedTicks = flight.totalTicks - flight.ticksLeft;

			if (isPlayer) {
				ServerPlayer serverPlayer = (ServerPlayer) living;
				if (serverPlayer.hasDisconnected()) {
					it.remove();
					continue;
				}
				PLAYER_MOVEMENT_GRACE_UNTIL.put(
						serverPlayer.getUUID(),
						now + flight.ticksLeft + MOVEMENT_CHECK_GRACE_TICKS
				);
				// For players, wait 6 ticks for client network RTT before checking wall impacts
				double moved = Math.hypot(living.getX() - flight.lastX, living.getZ() - flight.lastZ);
				if (elapsedTicks >= 6 && moved < 0.15) {
					double cy = living.getY() + living.getBbHeight() * 0.5;
					level.sendParticles(ParticleTypes.CLOUD, living.getX(), cy, living.getZ(), 10, 0.3, 0.3, 0.3, 0.08);
					it.remove();
					continue;
				}
			} else if (living.horizontalCollision && elapsedTicks >= 2) {
				// If a flying mob smacks into a solid wall, end flight with a wind poof
				double cy = living.getY() + living.getBbHeight() * 0.5;
				level.sendParticles(ParticleTypes.CLOUD, living.getX(), cy, living.getZ(), 10, 0.3, 0.3, 0.3, 0.08);
				it.remove();
				continue;
			}

			flight.lastX = living.getX();
			flight.lastZ = living.getZ();

			double progress = (double) elapsedTicks / (double) flight.totalTicks;
			double speed = flight.baseSpeed * (1.0 - 0.38 * progress);
			Vec3 current = living.getDeltaMovement();
			// Keep trajectory flat like a baseball line-drive while lifting cleanly above ground friction
			double vy = isPlayer ? 0.14 : Math.max(current.y, 0.08);
			applyVelocity(living, new Vec3(flight.dirX * speed, vy, flight.dirZ * speed));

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
		double lastX;
		double lastZ;

		BaseballFlight(
				double dirX,
				double dirZ,
				double baseSpeed,
				int totalTicks,
				int ticksLeft,
				double lastX,
				double lastZ
		) {
			this.dirX = dirX;
			this.dirZ = dirZ;
			this.baseSpeed = baseSpeed;
			this.totalTicks = totalTicks;
			this.ticksLeft = ticksLeft;
			this.lastX = lastX;
			this.lastZ = lastZ;
		}
	}
}
