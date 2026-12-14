package weird.modid.item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Manages forward-spraying blue dust waves that cure Zombified Piglins back into pigs.
 */
public final class BlueDustSprayManager {
	private static final DustParticleOptions BLUE_DUST_BRIGHT = new DustParticleOptions(0x2299FF, 1.55F);
	private static final DustParticleOptions BLUE_DUST_CYAN = new DustParticleOptions(0x66EEFF, 1.35F);
	private static final int SPRAY_TICKS = 8;
	private static final int MAX_ACTIVE_SPRAYS_PER_LEVEL = 40;

	private static final Map<ResourceKey<Level>, List<BlueDustSpray>> ACTIVE_SPRAYS = new HashMap<>();

	private BlueDustSprayManager() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(BlueDustSprayManager::tickLevel);
	}

	public static void spawnSpray(
			ServerLevel level,
			Player player,
			Vec3 origin,
			Vec3 direction,
			double maxRange,
			double maxWidth
	) {
		Vec3 normalizedDir = direction.lengthSqr() > 1.0E-6 ? direction.normalize() : new Vec3(0.0, 0.0, 1.0);
		Vec3 eyePos = player.getEyePosition();
		Vec3 maxEnd = eyePos.add(normalizedDir.scale(maxRange));

		BlockHitResult blockHit = level.clip(
				new ClipContext(eyePos, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)
		);
		Vec3 endPoint = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;
		double actualRange = Math.max(1.5, origin.distanceTo(endPoint));

		BlueDustSpray spray = new BlueDustSpray(origin, normalizedDir, actualRange, maxWidth);
		stepSpray(level, spray);
		if (spray.age < SPRAY_TICKS) {
			List<BlueDustSpray> sprays = ACTIVE_SPRAYS.computeIfAbsent(level.dimension(), k -> new ArrayList<>());
			if (sprays.size() >= MAX_ACTIVE_SPRAYS_PER_LEVEL) {
				sprays.removeFirst();
			}
			sprays.add(spray);
		}
	}

	public static boolean cureZombifiedPiglin(ServerLevel level, ZombifiedPiglin piglin) {
		if (!piglin.isAlive() || piglin.isRemoved()) {
			return false;
		}

		boolean wasBaby = piglin.isBaby();
		Vec3 pos = piglin.position();
		double midY = piglin.getY() + piglin.getBbHeight() * 0.5;

		Pig pig = piglin.convertTo(
				EntityTypes.PIG,
				ConversionParams.single(piglin, false, false),
				newPig -> {
					newPig.finalizeSpawn(
							level,
							level.getCurrentDifficultyAt(piglin.blockPosition()),
							EntitySpawnReason.CONVERSION,
							null
					);
					newPig.setBaby(wasBaby);
					newPig.setPersistenceRequired();
				}
		);

		if (pig == null) {
			return false;
		}

		level.sendParticles(ParticleTypes.HEART, pos.x, midY + 0.35, pos.z, 10, 0.5, 0.45, 0.5, 0.05);
		level.sendParticles(BLUE_DUST_BRIGHT, pos.x, midY, pos.z, 26, 0.55, 0.65, 0.55, 0.08);
		level.sendParticles(BLUE_DUST_CYAN, pos.x, midY, pos.z, 20, 0.55, 0.65, 0.55, 0.08);
		level.sendParticles(ParticleTypes.GLOW, pos.x, midY, pos.z, 16, 0.5, 0.6, 0.5, 0.12);

		pig.playAmbientSound();
		level.playSound(
				null,
				pos.x,
				midY,
				pos.z,
				SoundEvents.EXPERIENCE_ORB_PICKUP,
				SoundSource.PLAYERS,
				0.75F,
				1.35F
		);
		return true;
	}

	private static void tickLevel(ServerLevel level) {
		List<BlueDustSpray> sprays = ACTIVE_SPRAYS.get(level.dimension());
		if (sprays == null || sprays.isEmpty()) {
			return;
		}

		Iterator<BlueDustSpray> it = sprays.iterator();
		while (it.hasNext()) {
			BlueDustSpray spray = it.next();
			stepSpray(level, spray);
			if (spray.age >= SPRAY_TICKS) {
				it.remove();
			}
		}
		if (sprays.isEmpty()) {
			ACTIVE_SPRAYS.remove(level.dimension());
		}
	}

	private static void stepSpray(ServerLevel level, BlueDustSpray spray) {
		double prevFrac = (double) spray.age / SPRAY_TICKS;
		double nextFrac = (double) (spray.age + 1) / SPRAY_TICKS;
		double midFrac = (prevFrac + nextFrac) * 0.5;

		double prevDist = spray.range * prevFrac;
		double nextDist = spray.range * nextFrac;
		double radius = 0.9 + (spray.maxWidth - 0.9) * midFrac;
		double spread = Math.min(3.0, radius * 0.55);

		for (int sub = 0; sub < 3; sub++) {
			double t = prevDist + (nextDist - prevDist) * ((sub + 0.5) / 3.0);
			Vec3 point = spray.origin.add(spray.direction.scale(t));
			level.sendParticles(BLUE_DUST_BRIGHT, point.x, point.y, point.z, 8, spread, spread * 0.75, spread, 0.03);
			level.sendParticles(BLUE_DUST_CYAN, point.x, point.y, point.z, 6, spread, spread * 0.75, spread, 0.03);
			level.sendParticles(
					ParticleTypes.GLOW,
					point.x,
					point.y,
					point.z,
					3,
					spread * 0.8,
					spread * 0.6,
					spread * 0.8,
					0.04
			);
			level.sendParticles(
					ParticleTypes.SNOWFLAKE,
					point.x,
					point.y,
					point.z,
					2,
					spread * 0.7,
					spread * 0.5,
					spread * 0.7,
					0.03
			);
		}

		// Back-sweep slightly so moving Zombified Piglins cannot slip between tick slices.
		double backDist = Math.max(0.0, prevDist - 1.5);
		Vec3 segStart = spray.origin.add(spray.direction.scale(backDist));
		Vec3 segEnd = spray.origin.add(spray.direction.scale(nextDist));
		double hitRadius = radius + 0.65;
		double hitRadiusSq = hitRadius * hitRadius;

		AABB searchBox = new AABB(segStart, segEnd).inflate(hitRadius);
		List<ZombifiedPiglin> targets = level.getEntitiesOfClass(
				ZombifiedPiglin.class,
				searchBox,
				ZombifiedPiglin::isAlive
		);
		for (ZombifiedPiglin piglin : targets) {
			Vec3 center = piglin.getBoundingBox().getCenter();
			if (distanceSqPointToSegment(center, segStart, segEnd) <= hitRadiusSq) {
				cureZombifiedPiglin(level, piglin);
			}
		}

		spray.age++;
	}

	private static double distanceSqPointToSegment(Vec3 p, Vec3 a, Vec3 b) {
		Vec3 ab = b.subtract(a);
		double lenSq = ab.lengthSqr();
		if (lenSq < 1.0E-8) {
			return p.distanceToSqr(a);
		}
		double proj = Math.clamp(p.subtract(a).dot(ab) / lenSq, 0.0, 1.0);
		Vec3 closest = a.add(ab.scale(proj));
		return p.distanceToSqr(closest);
	}

	private static final class BlueDustSpray {
		final Vec3 origin;
		final Vec3 direction;
		final double range;
		final double maxWidth;
		int age;

		BlueDustSpray(Vec3 origin, Vec3 direction, double range, double maxWidth) {
			this.origin = origin;
			this.direction = direction;
			this.range = range;
			this.maxWidth = maxWidth;
		}
	}
}
