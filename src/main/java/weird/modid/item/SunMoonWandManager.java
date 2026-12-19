package weird.modid.item;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import weird.modid.WandConfig;

/**
 * Smoothly spins the sky between Day and Night when the Sun & Moon Wand is cast,
 * then unleashes a Sunlight Undead Blast (Day) or Night Vision moonburst (Night).
 */
public final class SunMoonWandManager {
	private static final long DAY_LENGTH = 24000L;
	private static final long TARGET_DAY = 1000L;
	private static final long TARGET_NIGHT = 14000L;

	private static final DustParticleOptions SUN_GOLD = new DustParticleOptions(0xFFD83B, 1.4F);
	private static final DustParticleOptions SUN_AMBER = new DustParticleOptions(0xFF9F1C, 1.35F);
	private static final DustParticleOptions MOON_INDIGO = new DustParticleOptions(0x6C7BFF, 1.4F);
	private static final DustParticleOptions MOON_LAVENDER = new DustParticleOptions(0xC288FF, 1.3F);

	private static final Map<ResourceKey<Level>, SkySpin> ACTIVE_SPINS = new HashMap<>();

	private SunMoonWandManager() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(SunMoonWandManager::tickLevel);
	}

	public static boolean startSkySpin(ServerLevel level, ServerPlayer player) {
		Optional<Holder<WorldClock>> optClock = level.dimensionType().defaultClock();
		if (!level.dimensionType().hasSkyLight() || optClock.isEmpty()) {
			level.playSound(
					null,
					player.getX(),
					player.getY(),
					player.getZ(),
					SoundEvents.AMETHYST_BLOCK_CHIME,
					SoundSource.PLAYERS,
					0.7F,
					0.7F
			);
			player.sendOverlayMessage(
					Component.literal("Take the Sun & Moon Wand to the Overworld to spin the sky!")
							.withStyle(ChatFormatting.YELLOW)
			);
			return false;
		}

		long currentTime = level.getDefaultClockTime();
		long timeOfDay = Math.floorMod(currentTime, DAY_LENGTH);

		SkySpin existing = ACTIVE_SPINS.get(level.dimension());
		boolean toNight;
		if (existing != null) {
			toNight = !existing.toNight;
		} else {
			boolean currentlyDay = timeOfDay < 12500L || timeOfDay >= 23500L;
			toNight = currentlyDay;
		}

		long targetMod = toNight ? TARGET_NIGHT : TARGET_DAY;
		long forwardDelta = Math.floorMod(targetMod - timeOfDay, DAY_LENGTH);
		if (forwardDelta < 600L) {
			forwardDelta += DAY_LENGTH;
		}

		int durationTicks = Math.max(1, WandConfig.getSkySpinTicks());
		SkySpin spin = new SkySpin(optClock.get(), player.getUUID(), currentTime, forwardDelta, durationTicks, toNight);

		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.ENCHANTMENT_TABLE_USE,
				SoundSource.PLAYERS,
				0.85F,
				toNight ? 0.9F : 1.25F
		);
		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.AMETHYST_BLOCK_CHIME,
				SoundSource.PLAYERS,
				0.8F,
				toNight ? 0.95F : 1.35F
		);

		player.sendOverlayMessage(
				Component.literal(toNight ? "Turning Day into Night..." : "Turning Night into Day...")
						.withStyle(toNight ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GOLD)
		);

		if (durationTicks == 1) {
			ACTIVE_SPINS.remove(level.dimension());
			stepSpin(level, spin);
		} else {
			ACTIVE_SPINS.put(level.dimension(), spin);
		}
		return true;
	}

	private static void tickLevel(ServerLevel level) {
		SkySpin spin = ACTIVE_SPINS.get(level.dimension());
		if (spin == null) {
			return;
		}
		boolean done = stepSpin(level, spin);
		if (done) {
			ACTIVE_SPINS.remove(level.dimension());
		}
	}

	private static boolean stepSpin(ServerLevel level, SkySpin spin) {
		spin.elapsed++;
		double u = Math.min(1.0, (double) spin.elapsed / spin.totalTicks);
		double eased = u * u * (3.0 - 2.0 * u);

		boolean complete = spin.elapsed >= spin.totalTicks;
		long desiredTime = complete
				? spin.startTime + spin.forwardDelta
				: spin.startTime + Math.round(spin.forwardDelta * eased);
		level.clockManager().setTotalTicks(spin.clock, desiredTime);

		ServerPlayer caster = level.getServer().getPlayerList().getPlayer(spin.casterId);
		if (caster != null && caster.level() == level) {
			double angle = spin.elapsed * 0.55;
			double height = 0.3 + 2.1 * u;
			for (int arm = 0; arm < 2; arm++) {
				double theta = angle + arm * Math.PI;
				double px = caster.getX() + Math.cos(theta) * 1.15;
				double py = caster.getY() + height;
				double pz = caster.getZ() + Math.sin(theta) * 1.15;
				if (spin.toNight) {
					level.sendParticles(MOON_INDIGO, px, py, pz, 2, 0.08, 0.08, 0.08, 0.02);
					level.sendParticles(MOON_LAVENDER, px, py, pz, 1, 0.06, 0.06, 0.06, 0.02);
					level.sendParticles(ParticleTypes.GLOW, px, py, pz, 1, 0.08, 0.08, 0.08, 0.02);
				} else {
					level.sendParticles(SUN_GOLD, px, py, pz, 2, 0.08, 0.08, 0.08, 0.02);
					level.sendParticles(ParticleTypes.WAX_ON, px, py, pz, 1, 0.08, 0.08, 0.08, 0.02);
				}
				level.sendParticles(ParticleTypes.END_ROD, px, py, pz, 1, 0.04, 0.04, 0.04, 0.02);
			}
			if (!complete && spin.elapsed % 8 == 0) {
				level.playSound(
						null,
						caster.getX(),
						caster.getY(),
						caster.getZ(),
						SoundEvents.AMETHYST_BLOCK_CHIME,
						SoundSource.PLAYERS,
						0.65F,
						0.85F + 0.85F * (float) u
				);
			}

			if (complete) {
				if (spin.toNight) {
					triggerMoonrise(level, caster);
				} else {
					triggerSunrise(level, caster);
				}
			}
		}

		return complete;
	}

	private static void triggerSunrise(ServerLevel level, ServerPlayer caster) {
		double cx = caster.getX();
		double cy = caster.getY() + 1.0;
		double cz = caster.getZ();

		level.playSound(null, cx, cy, cz, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9F, 1.25F);
		level.playSound(null, cx, cy, cz, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.7F, 1.5F);

		for (int i = 0; i < 24; i++) {
			double angle = (Math.PI * 2.0 * i) / 24.0;
			double rx = cx + Math.cos(angle) * 2.4;
			double rz = cz + Math.sin(angle) * 2.4;
			level.sendParticles(ParticleTypes.END_ROD, rx, cy, rz, 2, 0.15, 0.35, 0.15, 0.08);
			level.sendParticles(ParticleTypes.FLAME, rx, cy, rz, 2, 0.15, 0.25, 0.15, 0.06);
			level.sendParticles(i % 2 == 0 ? SUN_GOLD : SUN_AMBER, rx, cy + 0.2, rz, 2, 0.2, 0.2, 0.2, 0.04);
		}

		int blasted = 0;
		double radius = WandConfig.getSunBlastRadius();
		if (radius > 0.0) {
			double radiusSq = radius * radius;
			AABB box = caster.getBoundingBox().inflate(radius);
			List<LivingEntity> candidates = level.getEntitiesOfClass(
					LivingEntity.class,
					box,
					entity -> entity.isAlive()
							&& !(entity instanceof Player)
							&& (entity.typeHolder().is(EntityTypeTags.BURN_IN_DAYLIGHT)
							|| entity.typeHolder().is(EntityTypeTags.UNDEAD))
			);
			Iterator<LivingEntity> it = candidates.iterator();
			while (it.hasNext()) {
				LivingEntity mob = it.next();
				if (mob.distanceToSqr(caster) <= radiusSq) {
					mob.igniteForSeconds(8.0F);
					mob.hurtServer(level, level.damageSources().onFire(), 6.0F);
					double my = mob.getY() + mob.getBbHeight() * 0.5;
					level.sendParticles(ParticleTypes.FLAME, mob.getX(), my, mob.getZ(), 12, 0.35, 0.5, 0.35, 0.08);
					level.sendParticles(ParticleTypes.END_ROD, mob.getX(), my + 0.3, mob.getZ(), 8, 0.25, 0.6, 0.25, 0.06);
					blasted++;
				}
			}
		}

		String message = blasted > 0
				? "☀ SUNRISE! Sunlight blasted " + blasted + " undead!"
				: "☀ SUNRISE!";
		caster.sendOverlayMessage(Component.literal(message).withStyle(ChatFormatting.GOLD));
	}

	private static void triggerMoonrise(ServerLevel level, ServerPlayer caster) {
		double cx = caster.getX();
		double cy = caster.getY() + 1.0;
		double cz = caster.getZ();

		level.playSound(null, cx, cy, cz, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.85F, 1.15F);
		level.playSound(null, cx, cy, cz, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.3F);

		for (int i = 0; i < 24; i++) {
			double angle = (Math.PI * 2.0 * i) / 24.0;
			double rx = cx + Math.cos(angle) * 2.4;
			double rz = cz + Math.sin(angle) * 2.4;
			level.sendParticles(ParticleTypes.END_ROD, rx, cy, rz, 2, 0.15, 0.35, 0.15, 0.08);
			level.sendParticles(ParticleTypes.GLOW, rx, cy, rz, 2, 0.2, 0.25, 0.2, 0.05);
			level.sendParticles(i % 2 == 0 ? MOON_INDIGO : MOON_LAVENDER, rx, cy + 0.2, rz, 2, 0.2, 0.2, 0.2, 0.04);
		}

		int seconds = WandConfig.getNightVisionSeconds();
		if (seconds > 0) {
			int durationTicks = seconds * 20;
			AABB area = caster.getBoundingBox().inflate(16.0);
			List<Player> nearbyPlayers = level.getEntitiesOfClass(Player.class, area, Player::isAlive);
			for (Player target : nearbyPlayers) {
				if (target.distanceToSqr(caster) <= 16.0 * 16.0) {
					target.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, durationTicks, 0, false, true));
				}
			}
		}

		String message = seconds > 0
				? "🌙 MOONRISE! Night Vision activated!"
				: "🌙 MOONRISE!";
		caster.sendOverlayMessage(Component.literal(message).withStyle(ChatFormatting.AQUA));
	}

	private static final class SkySpin {
		final Holder<WorldClock> clock;
		final UUID casterId;
		final long startTime;
		final long forwardDelta;
		final int totalTicks;
		final boolean toNight;
		int elapsed;

		SkySpin(
				Holder<WorldClock> clock,
				UUID casterId,
				long startTime,
				long forwardDelta,
				int totalTicks,
				boolean toNight
		) {
			this.clock = clock;
			this.casterId = casterId;
			this.startTime = startTime;
			this.forwardDelta = forwardDelta;
			this.totalTicks = totalTicks;
			this.toNight = toNight;
		}
	}
}
