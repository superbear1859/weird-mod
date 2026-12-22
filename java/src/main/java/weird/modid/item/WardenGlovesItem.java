package weird.modid.item;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import weird.modid.WandConfig;
import weird.modid.polymer.WeirdModPolymer;
import weird.modid.polymer.WeirdPolymerItem;

/**
 * Deep Dark Sculk gauntlets: hold right-click to charge up with glowing cyan Sculk energy,
 * then unleash a piercing Warden Sonic Boom straight through walls, armor, and shields!
 */
public class WardenGlovesItem extends Item implements WeirdPolymerItem {
	private static final int USE_DURATION_TICKS = 72000;
	private static final DustParticleOptions SCULK_CYAN = new DustParticleOptions(0x26FFF2, 1.45F);
	private static final DustParticleOptions SCULK_TEAL = new DustParticleOptions(0x0E9AA7, 1.35F);
	private static final DustParticleOptions SCULK_DARK = new DustParticleOptions(0x072B3B, 1.5F);

	public WardenGlovesItem(Properties properties) {
		super(properties);
	}

	@Override
	public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
		return Items.ECHO_SHARD;
	}

	@Override
	public void modifyBasePolymerItemStack(
			ItemStack out,
			ItemStack stack,
			PacketContext context,
			HolderLookup.Provider lookup
	) {
		out.set(DataComponents.CONSUMABLE, WeirdModPolymer.HOLD_BOW_CONSUMABLE);
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return USE_DURATION_TICKS;
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.BOW;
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
				Component.translatable("item.weird-mod.warden_gloves.tooltip").withStyle(ChatFormatting.AQUA)
		);
		tooltipAdder.accept(
				Component.translatable("item.weird-mod.warden_gloves.tooltip2").withStyle(ChatFormatting.DARK_AQUA)
		);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(stack)) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel serverLevel && WandConfig.getWardenChargeTicks() <= 1) {
			fireSonicBoom(serverLevel, player, stack, 1.0);
			return InteractionResult.SUCCESS;
		}

		player.startUsingItem(hand);
		if (level instanceof ServerLevel serverLevel) {
			serverLevel.playSound(
					null,
					player.getX(),
					player.getY(),
					player.getZ(),
					SoundEvents.WARDEN_SONIC_CHARGE,
					SoundSource.PLAYERS,
					1.0F,
					1.25F
			);
			serverLevel.playSound(
					null,
					player.getX(),
					player.getY(),
					player.getZ(),
					SoundEvents.WARDEN_HEARTBEAT,
					SoundSource.PLAYERS,
					0.8F,
					1.2F
			);
		}
		return InteractionResult.CONSUME;
	}

	@Override
	public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseTicks) {
		if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof Player player)) {
			return;
		}
		int chargeTicks = Math.max(1, WandConfig.getWardenChargeTicks());
		int elapsed = USE_DURATION_TICKS - remainingUseTicks;
		double frac = Math.min(1.0, (double) elapsed / chargeTicks);

		boolean showParticles = !InvisibleArmorHelper.areParticlesHidden(stack);
		if (showParticles) {
			Vec3 look = player.getLookAngle();
			Vec3 dir = look.lengthSqr() > 1.0E-6 ? look.normalize() : new Vec3(0.0, 0.0, 1.0);
			Vec3 center = player.getEyePosition().add(dir.scale(0.85)).add(0.0, -0.2, 0.0);
			Vec3 ref = Math.abs(dir.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
			Vec3 right = dir.cross(ref).normalize();
			Vec3 up = right.cross(dir).normalize();

			double orbitRadius = 1.15 - 0.8 * frac;
			double baseAngle = elapsed * 0.65;
			for (int i = 0; i < 2; i++) {
				double theta = baseAngle + i * Math.PI;
				Vec3 p = center.add(right.scale(Math.cos(theta) * orbitRadius)).add(up.scale(Math.sin(theta) * orbitRadius));
				serverLevel.sendParticles(i == 0 ? SCULK_CYAN : SCULK_TEAL, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.01);
				serverLevel.sendParticles(ParticleTypes.SCULK_SOUL, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.02);
			}
			if (elapsed % 3 == 0) {
				serverLevel.sendParticles(ParticleTypes.SCULK_CHARGE_POP, center.x, center.y, center.z, 2, 0.15, 0.15, 0.15, 0.03);
			}
		}
		if (elapsed > 0 && elapsed % 6 == 0) {
			serverLevel.playSound(
					null,
					player.getX(),
					player.getY(),
					player.getZ(),
					SoundEvents.WARDEN_HEARTBEAT,
					SoundSource.PLAYERS,
					0.7F,
					1.0F + 0.55F * (float) frac
			);
		}

		if (player instanceof ServerPlayer serverPlayer) {
			int filled = (int) Math.round(frac * 8.0);
			StringBuilder bar = new StringBuilder("[");
			for (int i = 0; i < 8; i++) {
				bar.append(i < filled ? "█" : "░");
			}
			bar.append("]");
			serverPlayer.sendOverlayMessage(
					Component.literal("Sonic Boom " + bar).withStyle(ChatFormatting.AQUA)
			);
		}

		if (elapsed >= chargeTicks) {
			fireSonicBoom(serverLevel, player, stack, 1.0);
			player.stopUsingItem();
		}
	}

	@Override
	public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingUseTicks) {
		if (level instanceof ServerLevel serverLevel
				&& entity instanceof Player player
				&& !player.getCooldowns().isOnCooldown(stack)) {
			int chargeTicks = Math.max(1, WandConfig.getWardenChargeTicks());
			int elapsed = USE_DURATION_TICKS - remainingUseTicks;
			if (elapsed >= Math.max(1, chargeTicks / 2)) {
				fireSonicBoom(serverLevel, player, stack, Math.min(1.0, (double) elapsed / chargeTicks));
				return true;
			}
			if (player instanceof ServerPlayer serverPlayer) {
				serverPlayer.sendOverlayMessage(
						Component.literal("Hold right-click to charge the Warden Sonic Boom!")
								.withStyle(ChatFormatting.DARK_AQUA)
				);
			}
		}
		return false;
	}

	private static void fireSonicBoom(ServerLevel level, Player player, ItemStack stack, double powerScale) {
		Vec3 start = player.getEyePosition().add(0.0, -0.25, 0.0);
		Vec3 look = player.getLookAngle();
		Vec3 dir = look.lengthSqr() > 1.0E-6 ? look.normalize() : new Vec3(0.0, 0.0, 1.0);
		double range = WandConfig.getWardenRange() * (0.55 + 0.45 * powerScale);
		Vec3 end = start.add(dir.scale(range));

		Vec3 ref = Math.abs(dir.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
		Vec3 right = dir.cross(ref).normalize();
		Vec3 up = right.cross(dir).normalize();

		// Pierce straight through blocks with unmistakable Warden Sonic Boom rings!
		int boomSteps = Math.max(4, (int) Math.ceil(range / 1.2));
		for (int i = 1; i <= boomSteps; i++) {
			double d = Math.min(range, i * 1.2);
			Vec3 p = start.add(dir.scale(d));
			level.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);

			double theta = i * 0.7;
			Vec3 swirl = right.scale(Math.cos(theta) * 0.45).add(up.scale(Math.sin(theta) * 0.45));
			Vec3 s1 = p.add(swirl);
			Vec3 s2 = p.subtract(swirl);
			level.sendParticles(SCULK_CYAN, s1.x, s1.y, s1.z, 2, 0.08, 0.08, 0.08, 0.02);
			level.sendParticles(SCULK_TEAL, s2.x, s2.y, s2.z, 2, 0.08, 0.08, 0.08, 0.02);
			if (i % 2 == 0) {
				level.sendParticles(SCULK_DARK, p.x, p.y, p.z, 2, 0.14, 0.14, 0.14, 0.01);
				level.sendParticles(ParticleTypes.SCULK_SOUL, p.x, p.y, p.z, 2, 0.16, 0.16, 0.16, 0.04);
				level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, p.x, p.y, p.z, 1, 0.16, 0.16, 0.16, 0.04);
			}
		}

		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.WARDEN_SONIC_BOOM,
				SoundSource.PLAYERS,
				1.6F,
				0.95F + 0.15F * (float) powerScale
		);
		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.WARDEN_ROAR,
				SoundSource.PLAYERS,
				0.4F,
				1.25F
		);

		DamageSource boomSource = level.damageSources().sonicBoom(player);
		float damage = (float) (WandConfig.getWardenDamage() * powerScale);
		double knockback = WandConfig.getWardenKnockback() * (0.6 + 0.4 * powerScale);
		double hitRadiusSq = 1.65 * 1.65;

		AABB searchBox = new AABB(start, end).inflate(1.9);
		List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, searchBox, LivingEntity::isAlive);
		int hits = 0;
		for (LivingEntity target : candidates) {
			if (target.getUUID().equals(player.getUUID()) || target == player.getVehicle()) {
				continue;
			}
			if (target instanceof Player otherPlayer && (otherPlayer.isCreative() || otherPlayer.isSpectator())) {
				continue;
			}
			Vec3 center = target.getBoundingBox().getCenter();
			if (distanceSqPointToSegment(center, start, end) <= hitRadiusSq) {
				target.hurtServer(level, boomSource, damage);
				target.push(dir.x * knockback, 0.45 * Math.min(2.0, knockback * 0.5), dir.z * knockback);
				target.syncVelocity = true;
				double my = target.getY() + target.getBbHeight() * 0.5;
				level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, target.getX(), my, target.getZ(), 10, 0.35, 0.45, 0.35, 0.08);
				level.sendParticles(ParticleTypes.SCULK_SOUL, target.getX(), my, target.getZ(), 6, 0.3, 0.4, 0.3, 0.06);
				hits++;
			}
		}

		// Fun gentle sonic recoil!
		player.push(-dir.x * 0.25, 0.08, -dir.z * 0.25);
		player.syncVelocity = true;
		if (player instanceof ServerPlayer serverPlayer) {
			serverPlayer.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(serverPlayer));
			String msg = hits > 0 ? "SONIC BOOM! Hit " + hits + "!" : "SONIC BOOM!";
			serverPlayer.sendOverlayMessage(Component.literal(msg).withStyle(ChatFormatting.AQUA));
		}

		int cooldown = WandConfig.getWardenCooldown();
		if (cooldown > 0) {
			player.getCooldowns().addCooldown(stack, cooldown);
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
}
