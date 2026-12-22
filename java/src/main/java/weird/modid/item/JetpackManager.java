package weird.modid.item;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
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
	private static final DustParticleOptions FLAME_ORANGE = new DustParticleOptions(0xFF7B1A, 1.35F);
	private static final DustParticleOptions PLASMA_CYAN = new DustParticleOptions(0x2CEEFF, 1.55F);
	private static final Map<UUID, PlayerJetState> STATES = new HashMap<>();

	private JetpackManager() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(JetpackManager::tickLevel);
	}

	public static void updateInput(ServerPlayer player, boolean thrusting, boolean turbo) {
		if (!player.isAlive() || player.isSpectator() || !JetpackItem.isWearingJetpack(player)) {
			STATES.remove(player.getUUID());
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

	private static void tickLevel(ServerLevel level) {
		long gameTime = level.getGameTime();
		for (ServerPlayer player : level.players()) {
			UUID id = player.getUUID();
			if (!player.isAlive() || player.isSpectator() || !JetpackItem.isWearingJetpack(player)) {
				STATES.remove(id);
				continue;
			}

			player.resetFallDistance();
			player.connection.resetFlyingTicks();

			PlayerJetState state = STATES.computeIfAbsent(
					id,
					key -> new PlayerJetState(player.position())
			);
			Vec3 now = player.position();
			double blocksPerSec = now.distanceTo(state.lastPos) * 20.0;
			state.lastPos = now;

			boolean useVanillaServerFlight = !WeirdModPolymer.isSingleplayer(player)
					&& (gameTime - state.lastModdedInputTick) > 30L;
			if (useVanillaServerFlight) {
				tickVanillaFlight(player, state);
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
			state.airborneJetpack = false;
			state.vanillaVel = Vec3.ZERO;
			return;
		}

		Input keys = player.getLastClientInput();
		double fwdInput = (keys.forward() ? 1.0 : 0.0) - (keys.backward() ? 1.0 : 0.0);
		double rightInput = (keys.right() ? 1.0 : 0.0) - (keys.left() ? 1.0 : 0.0);
		boolean hasMove = fwdInput != 0.0 || rightInput != 0.0;
		boolean wantTurbo = (keys.sprint() || player.isSprinting()) && (hasMove || keys.jump());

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
		double maxHorizSpeed = Math.min(baseSpeed * turboMult, 3.6);
		Vec3 currentVel = state.vanillaVel;

		if (player.getAbilities().flying) {
			if (hasMove || keys.jump() || keys.shift()) {
				Vec3 horizTarget = horizDir.scale(Math.min(baseSpeed * 0.85 * turboMult, 3.2));
				double targetY = 0.0;
				if (keys.jump()) {
					targetY = Math.min(climbSpeed * 0.85 * (wantTurbo ? 1.35 : 1.0), 1.5);
				} else if (keys.shift()) {
					targetY = -Math.min(climbSpeed * 0.85, 1.2);
				}
				Vec3 nextVel = new Vec3(
						Mth.lerp(0.32, currentVel.x, horizTarget.x),
						targetY == 0.0 ? 0.0 : Mth.lerp(0.35, currentVel.y, targetY),
						Mth.lerp(0.32, currentVel.z, horizTarget.z)
				);
				state.vanillaVel = nextVel;
				state.thrusting = true;
				state.turbo = wantTurbo;
				if (wantTurbo) {
					pushVanillaVelocity(player, nextVel);
				}
			} else {
				state.thrusting = false;
				state.turbo = false;
				state.vanillaVel = Vec3.ZERO;
			}
			return;
		}

		boolean activeThrust = false;
		if (keys.jump()) {
			activeThrust = true;
			state.airborneJetpack = true;
			Vec3 horizTarget = horizDir.scale(maxHorizSpeed);
			double targetY;
			if (!hasMove) {
				targetY = Math.min(climbSpeed * (wantTurbo ? 1.35 : 1.0), 1.6);
			} else if (look.y > 0.12) {
				targetY = Math.min(climbSpeed * 1.4, Math.max(0.22, look.y * baseSpeed * 0.72 * turboMult));
			} else {
				// Slightly positive vertical velocity counters vanilla client gravity (-0.08/tick) for level flight.
				targetY = 0.12;
			}
			double baseY = Math.max(0.0, currentVel.y);
			double nextY = Math.max(0.08, Mth.lerp(0.35, baseY, targetY));
			Vec3 nextVel = new Vec3(
					Mth.lerp(0.30, currentVel.x, horizTarget.x),
					nextY,
					Mth.lerp(0.30, currentVel.z, horizTarget.z)
			);
			state.vanillaVel = nextVel;
			pushVanillaVelocity(player, nextVel);
		} else if (!player.onGround() && !keys.shift() && wantTurbo && hasMove) {
			// Mid-air level HYPER-TURBO cruise without dropping altitude even when Space is released.
			activeThrust = true;
			state.airborneJetpack = true;
			Vec3 horizTarget = horizDir.scale(maxHorizSpeed);
			Vec3 nextVel = new Vec3(
					Mth.lerp(0.30, currentVel.x, horizTarget.x),
					0.10,
					Mth.lerp(0.30, currentVel.z, horizTarget.z)
			);
			state.vanillaVel = nextVel;
			pushVanillaVelocity(player, nextVel);
		} else if (!player.onGround() && state.airborneJetpack) {
			// Smooth hover-brake glide when Space is released in mid-air.
			double nextY = keys.shift() ? Math.max(currentVel.y - 0.14, -0.95) : -0.14;
			Vec3 steer = horizDir.scale(0.24);
			Vec3 nextVel = new Vec3(
					currentVel.x * 0.88 + steer.x,
					nextY,
					currentVel.z * 0.88 + steer.z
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
		boolean thrusting;
		boolean turbo;
		boolean wasThrusting;
		boolean wasTurbo;
		boolean airborneJetpack;
		int activeTicks;
		long lastModdedInputTick = Long.MIN_VALUE / 4;
		Vec3 lastPos;
		Vec3 vanillaVel = Vec3.ZERO;

		PlayerJetState(Vec3 initialPos) {
			this.lastPos = initialPos;
		}
	}
}
