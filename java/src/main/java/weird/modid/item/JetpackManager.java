package weird.modid.item;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;

import weird.modid.WandConfig;
import weird.modid.polymer.WeirdModPolymer;

/**
 * Server-side Jetpack exhaust particles, supersonic Mach rings, ignition/roar sounds,
 * anti-fall & anti-kick resets, live speedometer action bar, and server-driven flight
 * physics for 100% vanilla clients via {@link ServerPlayer#getLastClientInput()}.
 */
public final class JetpackManager {
	private static final float DEFAULT_VANILLA_FLYING_SPEED = 0.05F;
	private static final DustParticleOptions FLAME_ORANGE = new DustParticleOptions(0xFF7B1A, 1.35F);
	private static final DustParticleOptions PLASMA_CYAN = new DustParticleOptions(0x2CEEFF, 1.55F);
	private static final Map<UUID, PlayerJetState> STATES = new HashMap<>();

	private JetpackManager() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(JetpackManager::tickLevel);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			ServerPlayer player = handler.getPlayer();
			PlayerJetState state = STATES.remove(player.getUUID());
			restoreFlyingSpeed(player, state);
		});
	}

	public static void updateInput(ServerPlayer player, boolean thrusting, boolean turbo) {
		if (!player.isAlive() || player.isSpectator() || !JetpackItem.isWearingJetpack(player)) {
			PlayerJetState removed = STATES.remove(player.getUUID());
			restoreFlyingSpeed(player, removed);
			return;
		}
		PlayerJetState state = STATES.computeIfAbsent(
				player.getUUID(),
				id -> new PlayerJetState(player.position())
		);
		state.thrusting = thrusting;
		state.turbo = thrusting && turbo;
		state.lastModdedInputTick = player.level().getGameTime();
	}

	private static void restoreFlyingSpeed(ServerPlayer player, PlayerJetState state) {
		if (state != null && state.modifiedFlyingSpeed) {
			state.modifiedFlyingSpeed = false;
			if (Math.abs(player.getAbilities().getFlyingSpeed() - DEFAULT_VANILLA_FLYING_SPEED) > 1.0E-4F) {
				player.getAbilities().setFlyingSpeed(DEFAULT_VANILLA_FLYING_SPEED);
				player.onUpdateAbilities();
			}
		}
	}

	private static void tickLevel(ServerLevel level) {
		long gameTime = level.getGameTime();
		for (ServerPlayer player : level.players()) {
			UUID id = player.getUUID();
			if (!player.isAlive() || player.isSpectator() || !JetpackItem.isWearingJetpack(player)) {
				PlayerJetState removed = STATES.remove(id);
				restoreFlyingSpeed(player, removed);
				continue;
			}

			player.resetFallDistance();
			player.connection.resetFlyingTicks();

			PlayerJetState state = STATES.computeIfAbsent(
					id,
					key -> new PlayerJetState(player.position())
			);
			double blocksPerSec = state.recordAndComputeSpeed(player.position());

			boolean useVanillaServerFlight = !WeirdModPolymer.hasModdedClient(player)
					&& (gameTime - state.lastModdedInputTick) > 30L;
			if (useVanillaServerFlight) {
				tickVanillaFlight(player, state);
			} else {
				restoreFlyingSpeed(player, state);
			}

			if (state.thrusting) {
				spawnExhaust(level, player, state);
				playAudio(level, player, state);
				if (state.activeTicks % 2 == 0) {
					long speedRounded = Math.round(blocksPerSec);
					Component hud = state.turbo
							? Component.literal("⚡ ULTRA TURBO  " + speedRounded + " bl/s!! ⚡")
									.withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
							: Component.literal(
									useVanillaServerFlight
											? "JETPACK  " + speedRounded + " bl/s  [Hold SPACE to fly, CTRL for TURBO]"
											: "JETPACK  " + speedRounded + " bl/s  [Hold CTRL for TURBO]"
							).withStyle(ChatFormatting.GOLD);
					player.sendOverlayMessage(hud);
				}
				state.activeTicks++;
			} else {
				state.activeTicks = 0;
			}

			state.wasThrusting = state.thrusting;
			state.wasTurbo = state.turbo;
		}
	}

	private static void tickVanillaFlight(ServerPlayer player, PlayerJetState state) {
		if (player.isPassenger()) {
			state.thrusting = false;
			state.turbo = false;
			state.turboGraceTicks = 0;
			state.airborneJetpack = false;
			state.airborneTicks = 0;
			state.vanillaVel = Vec3.ZERO;
			restoreFlyingSpeed(player, state);
			return;
		}

		Input keys = player.getLastClientInput();
		double fwdInput = (keys.forward() ? 1.0 : 0.0) - (keys.backward() ? 1.0 : 0.0);
		double rightInput = (keys.right() ? 1.0 : 0.0) - (keys.left() ? 1.0 : 0.0);
		boolean hasMove = fwdInput != 0.0 || rightInput != 0.0;
		boolean rawSprint = keys.sprint() || player.isSprinting();
		if (rawSprint && (hasMove || keys.jump())) {
			state.turboGraceTicks = 6;
		} else if (!hasMove && !keys.jump()) {
			state.turboGraceTicks = 0;
		} else if (state.turboGraceTicks > 0) {
			state.turboGraceTicks--;
		}
		boolean wantTurbo = state.turboGraceTicks > 0 && (hasMove || keys.jump());

		Vec3 look = player.getLookAngle();
		if (look.lengthSqr() > 1.0E-6) {
			look = look.normalize();
		}
		float yawRad = player.getYRot() * ((float) Math.PI / 180.0F);
		Vec3 horizForward = new Vec3(-Mth.sin(yawRad), 0.0, Mth.cos(yawRad));
		Vec3 horizRight = new Vec3(-Mth.cos(yawRad), 0.0, -Mth.sin(yawRad));
		Vec3 horizDir = horizForward.scale(fwdInput).add(horizRight.scale(rightInput));
		if (horizDir.lengthSqr() > 1.0E-5) {
			horizDir = horizDir.normalize();
		} else {
			horizDir = Vec3.ZERO;
		}

		double baseSpeed = WandConfig.getJetpackSpeed();
		double turboMult = wantTurbo ? WandConfig.getJetpackTurbo() : 1.0;
		double climbSpeed = WandConfig.getJetpackClimb();
		// Scale Survival Cruise (~29 bl/s default) and Ultra-Turbo (~52 bl/s default) cleanly below chunk-stall speeds.
		double survivalCruise = Math.clamp(baseSpeed * 0.56, 0.5, 2.2);
		double maxHorizSpeed = wantTurbo ? Math.min(survivalCruise * turboMult, 3.2) : survivalCruise;
		Vec3 currentVel = state.vanillaVel;

		// In Creative/allowFlying flight, vanilla Player.getFlyingSpeed() ALREADY multiplies
		// abilities.flyingSpeed by 2.0 when sprinting! Keep a single steady speed per mode (no isSprinting ping-pong).
		if (player.getAbilities().flying) {
			state.airborneJetpack = false;
			state.airborneTicks = 0;
			float speedScale = (float) (baseSpeed / WandConfig.DEFAULT_JETPACK_SPEED);
			float cruiseFly = Math.clamp(0.12F * speedScale, 0.06F, 0.20F);
			float turboFactor = (float) Math.clamp(WandConfig.getJetpackTurbo() / 1.5, 0.9, 1.8);
			float desiredFly = wantTurbo ? Math.clamp(cruiseFly * turboFactor, 0.09F, 0.22F) : cruiseFly;
			if (!state.modifiedFlyingSpeed || Math.abs(player.getAbilities().getFlyingSpeed() - desiredFly) > 0.005F) {
				player.getAbilities().setFlyingSpeed(desiredFly);
				player.onUpdateAbilities();
				state.modifiedFlyingSpeed = true;
			}
			boolean movingInCreative = hasMove || keys.jump() || keys.shift();
			state.thrusting = movingInCreative;
			state.turbo = movingInCreative && wantTurbo;
			state.vanillaVel = Vec3.ZERO;
			return;
		}

		restoreFlyingSpeed(player, state);

		if (player.onGround()) {
			state.airborneTicks = 0;
		} else {
			state.airborneTicks++;
		}

		boolean activeThrust = false;
		if (keys.jump()) {
			activeThrust = true;
			state.airborneJetpack = true;
			Vec3 horizTarget = horizDir.scale(maxHorizSpeed);
			double nextY;
			if (player.onGround() || state.airborneTicks < 3) {
				// Crisp liftoff impulse so pressing Space (even while moving forward) breaks free from ground immediately.
				double takeoff = Math.clamp(climbSpeed * 0.85, 0.46, 0.95);
				nextY = Math.max(takeoff, currentVel.y);
			} else {
				double targetY;
				if (!hasMove) {
					targetY = Math.min(climbSpeed * (wantTurbo ? 1.30 : 1.0), 1.45);
				} else if (look.y > 0.12) {
					targetY = Math.min(climbSpeed * 1.35, Math.max(0.26, look.y * baseSpeed * 0.72 * turboMult));
				} else if (look.y < -0.35) {
					targetY = Math.max(-0.45, look.y * 0.72);
				} else {
					// Comfortably overcomes vanilla gravity (-0.08/tick) + air drag + latency for true level flight.
					targetY = 0.18;
				}
				double baseY = targetY >= 0.0 ? Math.max(0.0, currentVel.y) : currentVel.y;
				nextY = Mth.lerp(0.40, baseY, targetY);
				if (targetY > 0.0) {
					nextY = Math.max(0.16, nextY);
				}
			}
			Vec3 nextVel = new Vec3(
					Mth.lerp(0.28, currentVel.x, horizTarget.x),
					nextY,
					Mth.lerp(0.28, currentVel.z, horizTarget.z)
			);
			state.vanillaVel = nextVel;
			pushVanillaVelocity(player, nextVel);
		} else if (!player.onGround() && !keys.shift() && wantTurbo && hasMove) {
			// Mid-air level HYPER-TURBO cruise without dropping altitude even when Space is released.
			activeThrust = true;
			state.airborneJetpack = true;
			Vec3 horizTarget = horizDir.scale(maxHorizSpeed);
			Vec3 nextVel = new Vec3(
					Mth.lerp(0.28, currentVel.x, horizTarget.x),
					0.14,
					Mth.lerp(0.28, currentVel.z, horizTarget.z)
			);
			state.vanillaVel = nextVel;
			pushVanillaVelocity(player, nextVel);
		} else if (!player.onGround() && state.airborneJetpack) {
			// Smooth hover-brake glide when Space is released in mid-air.
			double nextY = keys.shift() ? Math.max(currentVel.y - 0.16, -0.85) : -0.10;
			Vec3 steer = horizDir.scale(0.26);
			Vec3 nextVel = new Vec3(
					currentVel.x * 0.86 + steer.x,
					nextY,
					currentVel.z * 0.86 + steer.z
			);
			state.vanillaVel = nextVel;
			pushVanillaVelocity(player, nextVel);
		} else if (player.onGround()) {
			state.airborneJetpack = false;
			state.vanillaVel = Vec3.ZERO;
		}

		state.thrusting = activeThrust;
		state.turbo = activeThrust && wantTurbo;
	}

	private static void pushVanillaVelocity(ServerPlayer player, Vec3 velocity) {
		player.setDeltaMovement(velocity);
		player.syncVelocity = true;
		player.connection.send(new ClientboundSetEntityMotionPacket(player));
	}

	private static void spawnExhaust(ServerLevel level, ServerPlayer player, PlayerJetState state) {
		float yawRad = player.yBodyRot * ((float) Math.PI / 180.0F);
		double backX = Math.sin(yawRad) * 0.34;
		double backZ = -Math.cos(yawRad) * 0.34;
		double sideX = Math.cos(yawRad) * 0.23;
		double sideZ = Math.sin(yawRad) * 0.23;
		double nozzleY = player.getY() + 0.78;

		double lx = player.getX() + backX + sideX;
		double lz = player.getZ() + backZ + sideZ;
		double rx = player.getX() + backX - sideX;
		double rz = player.getZ() + backZ - sideZ;

		if (state.turbo) {
			level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, lx, nozzleY, lz, 3, 0.08, 0.08, 0.08, 0.05);
			level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, rx, nozzleY, rz, 3, 0.08, 0.08, 0.08, 0.05);
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK, lx, nozzleY, lz, 2, 0.12, 0.12, 0.12, 0.08);
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK, rx, nozzleY, rz, 2, 0.12, 0.12, 0.12, 0.08);
			level.sendParticles(PLASMA_CYAN, lx, nozzleY - 0.1, lz, 2, 0.06, 0.06, 0.06, 0.02);
			level.sendParticles(PLASMA_CYAN, rx, nozzleY - 0.1, rz, 2, 0.06, 0.06, 0.06, 0.02);

			if (state.activeTicks % 5 == 0) {
				spawnMachRing(level, player);
			}
		} else {
			level.sendParticles(ParticleTypes.FLAME, lx, nozzleY, lz, 2, 0.06, 0.06, 0.06, 0.04);
			level.sendParticles(ParticleTypes.FLAME, rx, nozzleY, rz, 2, 0.06, 0.06, 0.06, 0.04);
			level.sendParticles(ParticleTypes.SMOKE, lx, nozzleY - 0.1, lz, 1, 0.05, 0.05, 0.05, 0.02);
			level.sendParticles(ParticleTypes.SMOKE, rx, nozzleY - 0.1, rz, 1, 0.05, 0.05, 0.05, 0.02);
			level.sendParticles(FLAME_ORANGE, lx, nozzleY - 0.08, lz, 1, 0.05, 0.05, 0.05, 0.01);
			level.sendParticles(FLAME_ORANGE, rx, nozzleY - 0.08, rz, 1, 0.05, 0.05, 0.05, 0.01);
		}
	}

	private static void spawnMachRing(ServerLevel level, ServerPlayer player) {
		Vec3 look = player.getLookAngle();
		Vec3 dir = look.lengthSqr() > 1.0E-6 ? look.normalize() : new Vec3(0.0, 0.0, 1.0);
		Vec3 center = player.position().add(0.0, 0.9, 0.0).subtract(dir.scale(0.8));
		Vec3 ref = Math.abs(dir.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
		Vec3 right = dir.cross(ref).normalize();
		Vec3 up = right.cross(dir).normalize();

		int points = 14;
		double radius = 1.05;
		for (int i = 0; i < points; i++) {
			double angle = (Math.PI * 2.0 * i) / points;
			Vec3 offset = right.scale(Math.cos(angle) * radius).add(up.scale(Math.sin(angle) * radius));
			Vec3 p = center.add(offset);
			level.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.01);
			level.sendParticles(PLASMA_CYAN, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
		}
	}

	private static void playAudio(ServerLevel level, ServerPlayer player, PlayerJetState state) {
		double x = player.getX();
		double y = player.getY();
		double z = player.getZ();
		if (!state.wasThrusting) {
			level.playSound(null, x, y, z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 0.65F, 1.25F);
		}
		if (state.turbo && !state.wasTurbo) {
			level.playSound(null, x, y, z, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.75F, 1.45F);
			level.playSound(null, x, y, z, SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.PLAYERS, 0.45F, 1.4F);
		}
		if (state.activeTicks % 4 == 0) {
			level.playSound(
					null,
					x,
					y,
					z,
					SoundEvents.BLAZE_BURN,
					SoundSource.PLAYERS,
					state.turbo ? 0.45F : 0.30F,
					state.turbo ? 1.75F : 1.35F
			);
		}
	}

	private static final class PlayerJetState {
		private static final int SPEED_WINDOW_TICKS = 10;

		boolean thrusting;
		boolean turbo;
		boolean wasThrusting;
		boolean wasTurbo;
		boolean airborneJetpack;
		boolean modifiedFlyingSpeed;
		int turboGraceTicks;
		int airborneTicks;
		int activeTicks;
		long lastModdedInputTick = Long.MIN_VALUE / 4;
		final Vec3[] posWindow = new Vec3[SPEED_WINDOW_TICKS];
		int posCursor;
		int posCount;
		double smoothedSpeed;
		Vec3 vanillaVel = Vec3.ZERO;

		PlayerJetState(Vec3 initialPos) {
			this.posWindow[0] = initialPos;
			this.posCount = 1;
		}

		double recordAndComputeSpeed(Vec3 now) {
			int prevIdx = this.posCursor;
			Vec3 oldest = this.posCount < SPEED_WINDOW_TICKS
					? this.posWindow[0]
					: this.posWindow[(this.posCursor + 1) % SPEED_WINDOW_TICKS];
			int spanTicks = Math.max(1, this.posCount);
			double windowSpeed = now.distanceTo(oldest) * (20.0 / spanTicks);
			// Reset sliding window cleanly only if player genuinely teleported across a huge distance.
			if (now.distanceTo(this.posWindow[prevIdx]) > 18.0) {
				this.posWindow[0] = now;
				this.posCursor = 0;
				this.posCount = 1;
				this.smoothedSpeed = 0.0;
				return 0.0;
			}
			this.posCursor = (this.posCursor + 1) % SPEED_WINDOW_TICKS;
			this.posWindow[this.posCursor] = now;
			if (this.posCount < SPEED_WINDOW_TICKS) {
				this.posCount++;
			}
			this.smoothedSpeed = Mth.lerp(0.35, this.smoothedSpeed, windowSpeed);
			return this.smoothedSpeed;
		}
	}
}
