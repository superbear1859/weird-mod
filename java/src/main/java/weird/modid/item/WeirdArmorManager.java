package weird.modid.item;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import weird.modid.WandConfig;

/**
 * Triggers random comic superpowers when a player wearing Weird Armor performs
 * any action other than normal walking, using items, or hitting.
 */
public final class WeirdArmorManager {
	private static final int EVENT_COUNT = 6;
	private static final DustParticleOptions LIME_DUST = new DustParticleOptions(0x66FF44, 1.8F);
	private static final DustParticleOptions CYAN_DUST = new DustParticleOptions(0x55EEFF, 1.7F);
	private static final DustParticleOptions GREEN_TRAMPOLINE_DUST = new DustParticleOptions(0x4AE54A, 2.0F);
	private static final DustParticleOptions[] RAINBOW_DUST = {
			new DustParticleOptions(0xFF3B8D, 1.8F),
			new DustParticleOptions(0xFFE135, 1.8F),
			new DustParticleOptions(0x4AE54A, 1.8F),
			new DustParticleOptions(0x29C7FF, 1.8F),
			new DustParticleOptions(0xB84DFF, 1.8F)
	};

	private static final Map<UUID, PlayerTrackState> PLAYER_STATES = new HashMap<>();

	private WeirdArmorManager() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(WeirdArmorManager::tickLevel);
	}

	private static void tickLevel(ServerLevel level) {
		long gameTime = level.getGameTime();
		for (ServerPlayer player : level.players()) {
			tickPlayer(level, player, gameTime);
		}
	}

	private static void tickPlayer(ServerLevel level, ServerPlayer player, long gameTime) {
		UUID id = player.getUUID();
		PlayerTrackState state = PLAYER_STATES.get(id);
		if (state == null || state.dimension != level.dimension()) {
			state = new PlayerTrackState(level.dimension());
			state.capture(player);
			PLAYER_STATES.put(id, state);
			return;
		}

		if (!player.isAlive() || player.isSpectator()) {
			state.capture(player);
			return;
		}

		double dy = player.getY() - state.lastY;
		if (!player.onGround()) {
			state.airTicks++;
			state.peakYInAir = Math.max(state.peakYInAir, player.getY());
		}

		net.minecraft.world.entity.player.Input keys = player.getLastClientInput();
		boolean crouchingNow = player.isShiftKeyDown() || keys.shift();
		boolean sprintingNow = player.isSprinting() || keys.sprint();
		boolean flyingNow = player.getAbilities().flying;

		boolean startedCrouching = crouchingNow && !state.wasCrouching;
		boolean startedJumpKey = keys.jump()
				&& !state.wasJumpKey
				&& !player.isInWater()
				&& !player.isPassenger()
				&& !flyingNow;
		boolean startedJumpMotion = !player.onGround()
				&& state.wasOnGround
				&& dy > 0.04
				&& !player.isInWater()
				&& !player.isPassenger()
				&& !player.isFallFlying();
		boolean startedJump = startedJumpKey || startedJumpMotion;
		boolean startedSprinting = sprintingNow && !state.wasSprinting;
		boolean startedFlying = flyingNow && !state.wasFlying;
		boolean enteredWater = player.isInWater() && !state.wasInWater;
		boolean startedSwimming = player.isSwimming() && !state.wasSwimming;
		boolean landedHard = player.onGround()
				&& !state.wasOnGround
				&& state.airTicks >= 10
				&& (state.peakYInAir - player.getY()) >= 1.5;
		boolean gotHurt = player.hurtTime > state.lastHurtTime && player.hurtTime > 0;
		boolean mounted = player.isPassenger() && !state.wasPassenger;
		boolean startedGliding = player.isFallFlying() && !state.wasFallFlying;

		boolean triggered = startedCrouching
				|| startedJump
				|| startedSprinting
				|| startedFlying
				|| enteredWater
				|| startedSwimming
				|| landedHard
				|| gotHurt
				|| mounted
				|| startedGliding;

		int pieces = WeirdArmorItem.countEquippedPieces(player);
		if (pieces > 0
				&& triggered
				&& (gameTime - state.lastTriggerTick) >= WandConfig.getWeirdCooldown()) {
			state.lastTriggerTick = gameTime;
			int eventIndex = pickNextEvent(level.getRandom(), state.lastEventIndex);
			state.lastEventIndex = eventIndex;
			fireWeirdEvent(level, player, pieces, eventIndex);
		}

		state.capture(player);
	}

	private static int pickNextEvent(RandomSource random, int lastEventIndex) {
		int eventIndex = random.nextInt(EVENT_COUNT);
		if (eventIndex == lastEventIndex) {
			eventIndex = (eventIndex + 1 + random.nextInt(EVENT_COUNT - 1)) % EVENT_COUNT;
		}
		return eventIndex;
	}

	private static void fireWeirdEvent(ServerLevel level, ServerPlayer player, int pieces, int eventIndex) {
		double power = WandConfig.getWeirdPower() * (0.70 + 0.30 * pieces);
		double radius = Math.clamp(5.0 * Math.sqrt(power), 3.0, 20.0);

		String caption;
		ChatFormatting color;
		switch (eventIndex) {
			case 0 -> {
				triggerSneezeShockwave(level, player, radius, power);
				caption = "*ACHOO!!* Weird Sneeze Shockwave!";
				color = ChatFormatting.GREEN;
			}
			case 1 -> {
				triggerRainbowBoing(level, player, radius, power);
				caption = "*BOING!!* Rainbow Confetti Bounce!";
				color = ChatFormatting.LIGHT_PURPLE;
			}
			case 2 -> {
				triggerBubbleFloat(level, player, radius, power);
				caption = "*ZOING!!* Anti-Gravity Bubble Float!";
				color = ChatFormatting.AQUA;
			}
			case 3 -> {
				triggerTurboZoomies(level, player, radius, power);
				caption = "*ZOOM!!* Turbo Comic Zoomies!";
				color = ChatFormatting.YELLOW;
			}
			case 4 -> {
				triggerSlimeTrampoline(level, player, radius, power);
				caption = "*SPROING!!* Slime Trampoline Blast!";
				color = ChatFormatting.GREEN;
			}
			default -> {
				triggerStickerTornado(level, player, radius, power);
				caption = "*KA-POOF!!* Silly Sticker Tornado!";
				color = ChatFormatting.GOLD;
			}
		}

		if (pieces == 4) {
			spawnRainbowRing(level, player.getX(), player.getY() + 1.0, player.getZ(), 20, 1.3);
			caption += " [MEGA WEIRD!]";
		}

		player.sendOverlayMessage(Component.literal(caption).withStyle(color, ChatFormatting.BOLD));
	}

	private static void triggerSneezeShockwave(ServerLevel level, ServerPlayer player, double radius, double power) {
		double cx = player.getX();
		double cy = player.getY() + 1.0;
		double cz = player.getZ();

		playSound(level, cx, cy, cz, SoundEvents.PANDA_SNEEZE, 1.0F, 1.0F);
		playSound(level, cx, cy, cz, SoundEvents.SLIME_SQUISH, 0.8F, 1.25F);

		level.sendParticles(ParticleTypes.SNEEZE, cx, cy + 0.3, cz, 28, 1.2, 0.5, 1.2, 0.08);
		level.sendParticles(ParticleTypes.ITEM_SLIME, cx, cy, cz, 30, 1.4, 0.5, 1.4, 0.15);
		level.sendParticles(ParticleTypes.GUST, cx, cy + 0.1, cz, 4, 0.6, 0.2, 0.6, 0.05);
		for (int i = 0; i < 24; i++) {
			double angle = (Math.PI * 2.0 * i) / 24.0;
			double px = cx + Math.cos(angle) * (radius * 0.45);
			double pz = cz + Math.sin(angle) * (radius * 0.45);
			level.sendParticles(LIME_DUST, px, player.getY() + 0.4, pz, 2, 0.2, 0.2, 0.2, 0.02);
		}
		spawnRainbowRing(level, cx, cy, cz, 14, 1.0);

		for (LivingEntity target : getNearbyTargets(level, player, radius)) {
			Vec3 dir = horizontalDir(cx, cz, target.getX(), target.getZ());
			target.push(dir.x * 1.15 * power, Math.min(0.75 * power, 1.8), dir.z * 1.15 * power);
			target.syncVelocity = true;
		}
	}

	private static void triggerRainbowBoing(ServerLevel level, ServerPlayer player, double radius, double power) {
		double cx = player.getX();
		double cy = player.getY() + 0.8;
		double cz = player.getZ();

		playSound(level, cx, cy, cz, SoundEvents.SLIME_JUMP, 1.0F, 1.15F);
		playSound(level, cx, cy, cz, SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.85F, 1.35F);

		spawnRainbowRing(level, cx, cy, cz, 30, 1.4);
		level.sendParticles(ParticleTypes.FIREWORK, cx, cy + 0.4, cz, 22, 0.9, 0.7, 0.9, 0.12);
		level.sendParticles(ParticleTypes.HEART, cx, cy + 0.6, cz, 12, 0.8, 0.5, 0.8, 0.05);

		double bounceY = Math.min(0.62 * Math.sqrt(power), 1.35);
		Vec3 current = player.getDeltaMovement();
		player.setDeltaMovement(current.x, Math.max(current.y, bounceY), current.z);
		player.resetFallDistance();
		player.syncVelocity = true;
		player.connection.send(new ClientboundSetEntityMotionPacket(player));
		player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 50, 0));

		for (LivingEntity target : getNearbyTargets(level, player, radius)) {
			target.push(0.0, Math.min(0.55 * power, 1.4), 0.0);
			target.syncVelocity = true;
		}
	}

	private static void triggerBubbleFloat(ServerLevel level, ServerPlayer player, double radius, double power) {
		double cx = player.getX();
		double cy = player.getY() + 0.9;
		double cz = player.getZ();

		playSound(level, cx, cy, cz, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1.0F, 1.2F);
		playSound(level, cx, cy, cz, SoundEvents.ALLAY_AMBIENT_WITH_ITEM, 0.9F, 1.3F);

		level.sendParticles(ParticleTypes.BUBBLE_POP, cx, cy, cz, 32, 1.8, 0.9, 1.8, 0.08);
		level.sendParticles(ParticleTypes.GLOW, cx, cy + 0.3, cz, 20, 1.5, 0.8, 1.5, 0.05);
		for (int i = 0; i < 20; i++) {
			double angle = (Math.PI * 2.0 * i) / 20.0;
			level.sendParticles(
					CYAN_DUST,
					cx + Math.cos(angle) * 1.6,
					cy + (i % 3) * 0.25,
					cz + Math.sin(angle) * 1.6,
					2,
					0.15,
					0.15,
					0.15,
					0.01
			);
		}

		player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 70, 0));
		player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 70, 1));

		int levitationAmp = Math.min(3, 1 + (int) (power * 0.5));
		for (LivingEntity target : getNearbyTargets(level, player, radius)) {
			target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, levitationAmp));
			target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
		}
	}

	private static void triggerTurboZoomies(ServerLevel level, ServerPlayer player, double radius, double power) {
		double cx = player.getX();
		double cy = player.getY() + 0.8;
		double cz = player.getZ();

		playSound(level, cx, cy, cz, SoundEvents.GOAT_SCREAMING_AMBIENT, 0.7F, 1.55F);
		playSound(level, cx, cy, cz, SoundEvents.FROG_AMBIENT, 0.9F, 1.4F);

		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, cx, cy, cz, 28, 1.0, 0.7, 1.0, 0.2);
		level.sendParticles(ParticleTypes.CLOUD, cx, player.getY() + 0.2, cz, 16, 0.7, 0.15, 0.7, 0.06);
		level.sendParticles(RAINBOW_DUST[1], cx, cy, cz, 18, 1.0, 0.5, 1.0, 0.05);
		level.sendParticles(RAINBOW_DUST[3], cx, cy, cz, 18, 1.0, 0.5, 1.0, 0.05);

		int speedAmp = Math.min(5, 2 + (int) power);
		int jumpAmp = Math.min(3, 1 + (int) (power * 0.5));
		player.addEffect(new MobEffectInstance(MobEffects.SPEED, 70, speedAmp));
		player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 70, jumpAmp));

		for (LivingEntity target : getNearbyTargets(level, player, radius)) {
			Vec3 dir = horizontalDir(cx, cz, target.getX(), target.getZ());
			target.push(dir.x * 0.7 * power, Math.min(0.35 * power, 1.0), dir.z * 0.7 * power);
			target.syncVelocity = true;
		}
	}

	private static void triggerSlimeTrampoline(ServerLevel level, ServerPlayer player, double radius, double power) {
		double cx = player.getX();
		double cy = player.getY() + 0.4;
		double cz = player.getZ();

		playSound(level, cx, cy, cz, SoundEvents.SLIME_SQUISH, 1.0F, 0.85F);
		playSound(level, cx, cy, cz, SoundEvents.SLIME_JUMP, 0.95F, 1.35F);

		level.sendParticles(ParticleTypes.ITEM_SLIME, cx, cy + 0.2, cz, 36, 2.0, 0.3, 2.0, 0.18);
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, cx, cy + 0.8, cz, 18, 1.6, 0.6, 1.6, 0.05);
		level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, cx, cy + 0.5, cz, 14, 1.2, 0.6, 1.2, 0.2);
		for (int i = 0; i < 24; i++) {
			double angle = (Math.PI * 2.0 * i) / 24.0;
			level.sendParticles(
					GREEN_TRAMPOLINE_DUST,
					cx + Math.cos(angle) * 2.1,
					cy + 0.1,
					cz + Math.sin(angle) * 2.1,
					2,
					0.15,
					0.1,
					0.15,
					0.01
			);
		}

		player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0));

		for (LivingEntity target : getNearbyTargets(level, player, radius)) {
			Vec3 dir = horizontalDir(cx, cz, target.getX(), target.getZ());
			target.push(dir.x * 0.35 * power, Math.min(1.05 * power, 2.2), dir.z * 0.35 * power);
			target.syncVelocity = true;
		}
	}

	private static void triggerStickerTornado(ServerLevel level, ServerPlayer player, double radius, double power) {
		double cx = player.getX();
		double cy = player.getY() + 0.9;
		double cz = player.getZ();

		playSound(level, cx, cy, cz, SoundEvents.CHICKEN_EGG, 1.0F, 1.4F);
		playSound(level, cx, cy, cz, SoundEvents.PARROT_AMBIENT, 0.95F, 1.2F);

		level.sendParticles(ParticleTypes.NOTE, cx, cy + 0.6, cz, 16, 1.5, 0.8, 1.5, 1.0);
		level.sendParticles(ParticleTypes.HEART, cx, cy + 0.4, cz, 14, 1.4, 0.6, 1.4, 0.05);
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, cx, cy + 0.4, cz, 16, 1.5, 0.6, 1.5, 0.05);
		level.sendParticles(ParticleTypes.CHERRY_LEAVES, cx, cy + 0.8, cz, 24, 1.8, 0.8, 1.8, 0.08);
		spawnRainbowRing(level, cx, cy, cz, 25, 1.7);

		for (LivingEntity target : getNearbyTargets(level, player, radius)) {
			Vec3 dir = horizontalDir(cx, cz, target.getX(), target.getZ());
			double swirlX = (-dir.z * 0.9 + dir.x * 0.5) * power;
			double swirlZ = (dir.x * 0.9 + dir.z * 0.5) * power;
			target.push(swirlX, Math.min(0.65 * power, 1.5), swirlZ);
			target.syncVelocity = true;
			target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0));
		}
	}

	private static List<LivingEntity> getNearbyTargets(ServerLevel level, ServerPlayer player, double radius) {
		AABB box = player.getBoundingBox().inflate(radius, 3.5, radius);
		return level.getEntitiesOfClass(
				LivingEntity.class,
				box,
				target -> target != player && target.isAlive() && !target.isSpectator()
		);
	}

	private static Vec3 horizontalDir(double cx, double cz, double tx, double tz) {
		double dx = tx - cx;
		double dz = tz - cz;
		double len = Math.sqrt(dx * dx + dz * dz);
		if (len < 1.0E-4) {
			return new Vec3(0.0, 0.0, 1.0);
		}
		return new Vec3(dx / len, 0.0, dz / len);
	}

	private static void spawnRainbowRing(
			ServerLevel level,
			double cx,
			double cy,
			double cz,
			int count,
			double radius
	) {
		for (int i = 0; i < count; i++) {
			double angle = (Math.PI * 2.0 * i) / count;
			DustParticleOptions dust = RAINBOW_DUST[i % RAINBOW_DUST.length];
			double px = cx + Math.cos(angle) * radius;
			double pz = cz + Math.sin(angle) * radius;
			level.sendParticles(dust, px, cy, pz, 2, 0.15, 0.25, 0.15, 0.02);
		}
	}

	private static void playSound(
			ServerLevel level,
			double x,
			double y,
			double z,
			SoundEvent sound,
			float volume,
			float pitch
	) {
		level.playSound(null, x, y, z, sound, SoundSource.PLAYERS, volume, pitch);
	}

	private static final class PlayerTrackState {
		final ResourceKey<Level> dimension;
		boolean wasCrouching;
		boolean wasOnGround;
		boolean wasJumpKey;
		boolean wasSprinting;
		boolean wasFlying;
		boolean wasInWater;
		boolean wasSwimming;
		boolean wasPassenger;
		boolean wasFallFlying;
		double lastY;
		double peakYInAir;
		int airTicks;
		int lastHurtTime;
		long lastTriggerTick = Long.MIN_VALUE / 4;
		int lastEventIndex = -1;

		PlayerTrackState(ResourceKey<Level> dimension) {
			this.dimension = dimension;
		}

		void capture(ServerPlayer player) {
			net.minecraft.world.entity.player.Input keys = player.getLastClientInput();
			this.wasCrouching = player.isShiftKeyDown() || keys.shift();
			this.wasOnGround = player.onGround();
			this.wasJumpKey = keys.jump();
			this.wasSprinting = player.isSprinting() || keys.sprint();
			this.wasFlying = player.getAbilities().flying;
			this.wasInWater = player.isInWater();
			this.wasSwimming = player.isSwimming();
			this.wasPassenger = player.isPassenger();
			this.wasFallFlying = player.isFallFlying();
			this.lastY = player.getY();
			this.lastHurtTime = player.hurtTime;
			if (this.wasOnGround) {
				this.airTicks = 0;
				this.peakYInAir = this.lastY;
			}
		}
	}
}
