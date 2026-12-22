package weird.modid.item;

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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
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
import net.minecraft.world.phys.Vec3;

import weird.modid.WandConfig;
import weird.modid.polymer.WeirdModPolymer;
import weird.modid.polymer.WeirdPolymerItem;

/**
 * Wearable golden Blaze-rod gauntlets: hold right-click to heat up your fists
 * and blast a rapid 3-shot volley of blazing Fire Charges!
 */
public class BlazeGauntletsItem extends Item implements WeirdPolymerItem {
	private static final int USE_DURATION_TICKS = 72000;
	private static final int BURST_GAP_TICKS = 4;
	private static final DustParticleOptions MAGMA_ORANGE = new DustParticleOptions(0xFF5A00, 1.4F);
	private static final DustParticleOptions BLAZE_GOLD = new DustParticleOptions(0xFFDC5E, 1.35F);

	public BlazeGauntletsItem(Properties properties) {
		super(properties);
	}

	@Override
	public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
		return Items.BLAZE_POWDER;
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
				Component.translatable("item.weird-mod.blaze_gauntlets.tooltip").withStyle(ChatFormatting.GOLD)
		);
		tooltipAdder.accept(
				Component.translatable("item.weird-mod.blaze_gauntlets.tooltip2").withStyle(ChatFormatting.YELLOW)
		);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(stack)) {
			return InteractionResult.PASS;
		}
		player.startUsingItem(hand);
		if (level instanceof ServerLevel serverLevel) {
			serverLevel.playSound(
					null,
					player.getX(),
					player.getY(),
					player.getZ(),
					SoundEvents.BLAZE_AMBIENT,
					SoundSource.PLAYERS,
					0.75F,
					1.25F
			);
			serverLevel.playSound(
					null,
					player.getX(),
					player.getY(),
					player.getZ(),
					SoundEvents.BLAZE_BURN,
					SoundSource.PLAYERS,
					0.65F,
					1.35F
			);
		}
		return InteractionResult.CONSUME;
	}

	@Override
	public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseTicks) {
		if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof Player player)) {
			return;
		}
		int chargeTicks = Math.max(1, WandConfig.getBlazeChargeTicks());
		int burstCount = Math.max(1, WandConfig.getBlazeBurstCount());
		int elapsed = USE_DURATION_TICKS - remainingUseTicks;

		boolean showParticles = !InvisibleArmorHelper.areParticlesHidden(stack);

		if (elapsed < chargeTicks) {
			double frac = (double) elapsed / chargeTicks;
			if (showParticles) {
				Vec3 look = player.getLookAngle();
				Vec3 dir = look.lengthSqr() > 1.0E-6 ? look.normalize() : new Vec3(0.0, 0.0, 1.0);
				Vec3 ref = Math.abs(dir.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
				Vec3 right = dir.cross(ref).normalize();
				Vec3 up = right.cross(dir).normalize();
				Vec3 center = player.getEyePosition().add(dir.scale(0.85)).add(0.0, -0.2, 0.0);

				double radius = 0.72 - 0.35 * frac;
				double angle = elapsed * 0.9;
				for (int i = 0; i < 2; i++) {
					double theta = angle + i * Math.PI;
					Vec3 p = center.add(right.scale(Math.cos(theta) * radius)).add(up.scale(Math.sin(theta) * radius));
					serverLevel.sendParticles(i == 0 ? MAGMA_ORANGE : BLAZE_GOLD, p.x, p.y, p.z, 2, 0.04, 0.04, 0.04, 0.01);
					serverLevel.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0.02);
				}
				if (elapsed % 2 == 0) {
					serverLevel.sendParticles(ParticleTypes.SMOKE, center.x, center.y, center.z, 1, 0.12, 0.12, 0.12, 0.02);
				}
			}
			if (elapsed > 0 && elapsed % 6 == 0) {
				serverLevel.playSound(
						null,
						player.getX(),
						player.getY(),
						player.getZ(),
						SoundEvents.BLAZE_BURN,
						SoundSource.PLAYERS,
						0.55F,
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
						Component.literal("🔥 Heating Blaze Volley " + bar).withStyle(ChatFormatting.GOLD)
				);
			}
			return;
		}

		int burstOffset = elapsed - chargeTicks;
		if (burstOffset % BURST_GAP_TICKS != 0) {
			return;
		}

		int shotIndex = burstOffset / BURST_GAP_TICKS;
		if (shotIndex < burstCount) {
			fireSingleFireCharge(serverLevel, player, shotIndex, burstCount);
		}
		if (shotIndex + 1 >= burstCount) {
			int cooldown = WandConfig.getBlazeCooldown();
			if (cooldown > 0) {
				player.getCooldowns().addCooldown(stack, cooldown);
			}
			player.stopUsingItem();
		}
	}

	@Override
	public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingUseTicks) {
		if (level instanceof ServerLevel && entity instanceof Player player) {
			int chargeTicks = Math.max(1, WandConfig.getBlazeChargeTicks());
			int elapsed = USE_DURATION_TICKS - remainingUseTicks;
			if (elapsed >= chargeTicks) {
				int cooldown = WandConfig.getBlazeCooldown();
				if (cooldown > 0 && !player.getCooldowns().isOnCooldown(stack)) {
					player.getCooldowns().addCooldown(stack, cooldown);
				}
				return true;
			}
			if (player instanceof ServerPlayer serverPlayer) {
				serverPlayer.sendOverlayMessage(
						Component.literal("Hold right-click to blast " + WandConfig.getBlazeBurstCount() + " Fire Charges!")
								.withStyle(ChatFormatting.GOLD)
				);
			}
		}
		return false;
	}

	private static void fireSingleFireCharge(
			ServerLevel level,
			Player player,
			int shotIndex,
			int burstCount
	) {
		Vec3 look = player.getLookAngle();
		Vec3 dir = look.lengthSqr() > 1.0E-6 ? look.normalize() : new Vec3(0.0, 0.0, 1.0);
		Vec3 ref = Math.abs(dir.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
		Vec3 right = dir.cross(ref).normalize();
		Vec3 up = right.cross(dir).normalize();

		// Alternate left and right gauntlets, converging cleanly on the crosshair target point!
		double side = (shotIndex % 2 == 0) ? 0.30 : -0.30;
		double forwardDist = player.getVehicle() != null ? 1.25 : 0.85;
		Vec3 eye = player.getEyePosition();
		Vec3 muzzle = eye.add(dir.scale(forwardDist)).add(right.scale(side)).add(0.0, -0.18, 0.0);
		Vec3 targetPoint = eye.add(dir.scale(24.0));
		Vec3 shotDir = targetPoint.subtract(muzzle).normalize();

		if (burstCount > 3) {
			double spreadX = (level.getRandom().nextDouble() - 0.5) * 0.055;
			double spreadY = (level.getRandom().nextDouble() - 0.5) * 0.04;
			shotDir = shotDir.add(right.scale(spreadX)).add(up.scale(spreadY)).normalize();
		}

		SmallFireball fireball = new SmallFireball(level, player, shotDir);
		fireball.setPos(muzzle.x, muzzle.y, muzzle.z);
		double speed = WandConfig.getBlazeSpeed();
		fireball.setDeltaMovement(shotDir.scale(speed));
		fireball.accelerationPower = Math.max(0.1, speed * 0.12);
		level.addFreshEntity(fireball);

		level.sendParticles(ParticleTypes.FLAME, muzzle.x, muzzle.y, muzzle.z, 8, 0.08, 0.08, 0.08, 0.06);
		level.sendParticles(ParticleTypes.LAVA, muzzle.x, muzzle.y, muzzle.z, 3, 0.05, 0.05, 0.05, 0.05);
		level.sendParticles(BLAZE_GOLD, muzzle.x, muzzle.y, muzzle.z, 4, 0.06, 0.06, 0.06, 0.02);

		float pitchStep = 0.95F + 0.10F * Math.min(shotIndex, 6);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.15F, pitchStep);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.75F, 1.2F);

		if (player instanceof ServerPlayer serverPlayer) {
			serverPlayer.sendOverlayMessage(
					Component.literal("🔥 FIRE CHARGE " + (shotIndex + 1) + "/" + burstCount + "!! 🔥")
							.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
			);
		}
	}
}
