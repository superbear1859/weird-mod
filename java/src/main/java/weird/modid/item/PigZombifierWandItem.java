package weird.modid.item;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import weird.modid.WandConfig;
import weird.modid.polymer.WeirdPolymerItem;

/**
 * Magic wand that shoots a zap beam and turns pigs into Zombified Piglins with lightning and green sparkles.
 */
public class PigZombifierWandItem extends Item implements WeirdPolymerItem {
	private static final DustParticleOptions BEAM_DUST = new DustParticleOptions(0x66FF33, 1.25f);
	private static final DustParticleOptions ZOMBIE_SPARKLE_DUST = new DustParticleOptions(0x39FF14, 1.8f);
	private static final double BEAM_AIM_PADDING = 0.65;

	public PigZombifierWandItem(Properties properties) {
		super(properties);
	}

	@Override
	public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
		return Items.STICK;
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
	}

	@Override
	public void appendHoverText(
			ItemStack stack,
			TooltipContext context,
			TooltipDisplay tooltipDisplay,
			Consumer<Component> tooltipAdder,
			TooltipFlag flag
	) {
		tooltipAdder.accept(
				Component.translatable("item.weird-mod.pig_zombifier_wand.tooltip").withStyle(ChatFormatting.GREEN)
		);
	}

	@Override
	public InteractionResult interactLivingEntity(
			ItemStack stack,
			Player player,
			LivingEntity entity,
			InteractionHand hand
	) {
		if (!(entity instanceof Pig pig)) {
			return InteractionResult.PASS;
		}
		if (player.getCooldowns().isOnCooldown(stack)) {
			return InteractionResult.PASS;
		}
		if (player.level().isClientSide()) {
			return InteractionResult.SUCCESS;
		}

		ServerLevel serverLevel = (ServerLevel) player.level();
		Vec3 impactPos = pig.getBoundingBox().getCenter();
		castZap(serverLevel, player, stack, impactPos, pig);
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(stack)) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}

		ServerLevel serverLevel = (ServerLevel) level;
		Vec3 eyePos = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		Vec3 maxEnd = eyePos.add(look.scale(WandConfig.getRange()));

		BlockHitResult blockHit = serverLevel.clip(
				new ClipContext(eyePos, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)
		);
		Vec3 endPos = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;

		Pig hitPig = findClosestPigOnBeam(serverLevel, eyePos, endPos);
		Vec3 impactPos = hitPig != null ? hitPig.getBoundingBox().getCenter() : endPos;
		castZap(serverLevel, player, stack, impactPos, hitPig);
		return InteractionResult.SUCCESS;
	}

	private static Pig findClosestPigOnBeam(ServerLevel level, Vec3 start, Vec3 end) {
		AABB searchBox = new AABB(start, end).inflate(1.25);
		List<Pig> candidates = level.getEntitiesOfClass(Pig.class, searchBox, Pig::isAlive);

		Pig closest = null;
		double bestDistSq = Double.MAX_VALUE;

		for (Pig candidate : candidates) {
			AABB paddedBox = candidate.getBoundingBox().inflate(BEAM_AIM_PADDING);
			double distSq;
			if (paddedBox.contains(start)) {
				distSq = 0.0;
			} else {
				Optional<Vec3> hit = paddedBox.clip(start, end);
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

	private static void castZap(
			ServerLevel level,
			Player player,
			ItemStack stack,
			Vec3 impactPos,
			Pig directTarget
	) {
		spawnZapBeam(level, getBeamStart(player), impactPos);

		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.EVOKER_CAST_SPELL,
				SoundSource.PLAYERS,
				0.6f,
				1.4f
		);
		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.AMETHYST_BLOCK_CHIME,
				SoundSource.PLAYERS,
				0.6f,
				1.6f
		);

		Set<Pig> targets = new LinkedHashSet<>();
		if (directTarget != null && directTarget.isAlive()) {
			targets.add(directTarget);
		}

		double radius = WandConfig.getRadius();
		if (radius > 0.0) {
			double radiusSq = radius * radius;
			AABB area = AABB.ofSize(impactPos, radius * 2.0, radius * 2.0, radius * 2.0);
			for (Pig nearby : level.getEntitiesOfClass(Pig.class, area, Pig::isAlive)) {
				if (nearby.getBoundingBox().getCenter().distanceToSqr(impactPos) <= radiusSq) {
					targets.add(nearby);
				}
			}
		}

		if (!targets.isEmpty()) {
			zombifyPigs(level, player, new ArrayList<>(targets));
		} else {
			level.sendParticles(ZOMBIE_SPARKLE_DUST, impactPos.x, impactPos.y, impactPos.z, 8, 0.25, 0.25, 0.25, 0.04);
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK, impactPos.x, impactPos.y, impactPos.z, 8, 0.25, 0.25, 0.25, 0.15);
		}

		int cooldown = WandConfig.getCooldown();
		if (cooldown > 0) {
			player.getCooldowns().addCooldown(stack, cooldown);
		}
	}

	private static void zombifyPigs(ServerLevel level, Player player, List<Pig> pigs) {
		if (level.getDifficulty() == Difficulty.PEACEFUL) {
			for (Pig pig : pigs) {
				double midY = pig.getY() + pig.getBbHeight() * 0.5;
				level.sendParticles(ParticleTypes.SMOKE, pig.getX(), midY, pig.getZ(), 10, 0.3, 0.3, 0.3, 0.05);
			}
			level.playSound(
					null,
					player.getX(),
					player.getY(),
					player.getZ(),
					SoundEvents.FIRE_EXTINGUISH,
					SoundSource.PLAYERS,
					0.7f,
					1.0f
			);
			player.sendOverlayMessage(
					Component.literal("Switch off Peaceful mode so Zombified Piglins can appear!")
							.withStyle(ChatFormatting.YELLOW)
			);
			return;
		}

		for (int i = 0; i < pigs.size(); i++) {
			Pig pig = pigs.get(i);
			if (!pig.isAlive() || pig.isRemoved()) {
				continue;
			}

			Vec3 pigPos = pig.position();
			double midY = pig.getY() + pig.getBbHeight() * 0.5;

			ZombifiedPiglin piglin = pig.convertTo(
					EntityTypes.ZOMBIFIED_PIGLIN,
					ConversionParams.single(pig, false, true),
					newPiglin -> {
						newPiglin.populateDefaultEquipmentSlots(
								pig.getRandom(),
								level.getCurrentDifficultyAt(pig.blockPosition())
						);
						newPiglin.setPersistenceRequired();
					}
			);

			if (piglin == null) {
				continue;
			}

			LightningBolt lightning = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
			if (lightning != null) {
				lightning.snapTo(pigPos);
				// Visual-only bolt avoids fire spread and damaging nearby mobs or the new piglin.
				lightning.setVisualOnly(true);
				if (i > 0) {
					lightning.setSilent(true);
				}
				if (player instanceof ServerPlayer serverPlayer) {
					lightning.setCause(serverPlayer);
				}
				level.addFreshEntity(lightning);
			}

			int count = WandConfig.getSparkles();
			level.sendParticles(ZOMBIE_SPARKLE_DUST, pigPos.x, midY, pigPos.z, count, 0.55, 0.7, 0.55, 0.08);
			level.sendParticles(
					ParticleTypes.HAPPY_VILLAGER,
					pigPos.x,
					midY,
					pigPos.z,
					Math.max(8, count / 2),
					0.6,
					0.75,
					0.6,
					0.1
			);
			level.sendParticles(
					ParticleTypes.ELECTRIC_SPARK,
					pigPos.x,
					midY,
					pigPos.z,
					Math.max(8, count / 2),
					0.5,
					0.7,
					0.5,
					0.25
			);
			level.sendParticles(
					ParticleTypes.SCRAPE,
					pigPos.x,
					midY,
					pigPos.z,
					Math.max(6, count / 3),
					0.45,
					0.6,
					0.45,
					0.15
			);

			if (i == 0) {
				level.playSound(
						null,
						pigPos.x,
						midY,
						pigPos.z,
						SoundEvents.ZOMBIFIED_PIGLIN_ANGRY,
						SoundSource.HOSTILE,
						0.9f,
						1.05f
				);
			}
		}
	}

	private static Vec3 getBeamStart(Player player) {
		return player.getEyePosition().add(player.getLookAngle().scale(0.8)).add(0.0, -0.2, 0.0);
	}

	private static void spawnZapBeam(ServerLevel level, Vec3 start, Vec3 end) {
		Vec3 delta = end.subtract(start);
		double dist = delta.length();
		if (dist < 0.01) {
			return;
		}

		int steps = Math.min(180, Math.max(6, (int) Math.ceil(dist / 0.45)));
		for (int i = 0; i <= steps; i++) {
			double t = (double) i / steps;
			Vec3 point = start.add(delta.scale(t));
			level.sendParticles(BEAM_DUST, point.x, point.y, point.z, 1, 0.03, 0.03, 0.03, 0.0);
			if (i % 2 == 0) {
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, point.x, point.y, point.z, 1, 0.04, 0.04, 0.04, 0.02);
			}
		}
	}
}
