package weird.modid.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import weird.modid.WandConfig;
import weird.modid.entity.NerfDartEntity;

/**
 * Classic blue-and-orange Nerf blaster: single right-click shoots 1 Foam Dart,
 * or hold right-click to unleash a Rapid-Fire Foam Storm.
 */
public class NerfGunItem extends Item {
	private static final int USE_DURATION_TICKS = 72000;

	public NerfGunItem(Properties properties) {
		super(properties);
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return USE_DURATION_TICKS;
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.NONE;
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
				Component.translatable("item.weird-mod.nerf_gun.tooltip").withStyle(ChatFormatting.AQUA)
		);
		tooltipAdder.accept(
				Component.translatable("item.weird-mod.nerf_gun.tooltip2").withStyle(ChatFormatting.GOLD)
		);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		boolean infinite = player.hasInfiniteMaterials();
		ItemStack ammo = infinite ? new ItemStack(ModItems.NERF_DART) : findFoamDartAmmo(player);

		if (!infinite && ammo.isEmpty()) {
			if (level instanceof ServerLevel) {
				notifyOutOfAmmo(level, player);
			}
			return InteractionResult.FAIL;
		}

		if (level instanceof ServerLevel serverLevel) {
			fireSingleDart(serverLevel, player, stack, ammo, false);
		}
		player.startUsingItem(hand);
		return InteractionResult.CONSUME;
	}

	@Override
	public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseTicks) {
		if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof Player player)) {
			return;
		}

		int usedTicks = this.getUseDuration(stack, entity) - remainingUseTicks;
		int interval = Math.max(1, WandConfig.getNerfCooldown());
		int startDelay = Math.max(4, interval);

		if (usedTicks >= startDelay && (usedTicks - startDelay) % interval == 0) {
			boolean infinite = player.hasInfiniteMaterials();
			ItemStack ammo = infinite ? new ItemStack(ModItems.NERF_DART) : findFoamDartAmmo(player);
			if (!infinite && ammo.isEmpty()) {
				notifyOutOfAmmo(level, player);
				player.stopUsingItem();
				return;
			}
			fireSingleDart(serverLevel, player, stack, ammo, true);
		}
	}

	private static ItemStack findFoamDartAmmo(Player player) {
		if (player.getOffhandItem().is(ModItems.NERF_DART)) {
			return player.getOffhandItem();
		}
		Inventory inv = player.getInventory();
		int size = inv.getContainerSize();
		for (int i = 0; i < size; i++) {
			ItemStack candidate = inv.getItem(i);
			if (candidate.is(ModItems.NERF_DART)) {
				return candidate;
			}
		}
		return ItemStack.EMPTY;
	}

	private static void notifyOutOfAmmo(Level level, Player player) {
		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.DISPENSER_FAIL,
				SoundSource.PLAYERS,
				0.8F,
				1.35F
		);
		player.sendOverlayMessage(
				Component.literal("Out of Foam Darts! Craft more Foam Darts to reload!")
						.withStyle(ChatFormatting.GOLD)
		);
	}

	private static void fireSingleDart(
			ServerLevel level,
			Player player,
			ItemStack blasterStack,
			ItemStack ammoStack,
			boolean rapidFire
	) {
		boolean infinite = player.hasInfiniteMaterials();
		ItemStack dartPickup = new ItemStack(ModItems.NERF_DART);
		NerfDartEntity dart = new NerfDartEntity(level, player, dartPickup, blasterStack);

		float speed = (float) WandConfig.getNerfSpeed();
		float spread = rapidFire ? 3.2F : 1.4F;
		dart.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, speed, spread);
		dart.pickup = infinite ? AbstractArrow.Pickup.CREATIVE_ONLY : AbstractArrow.Pickup.ALLOWED;
		level.addFreshEntity(dart);

		if (!infinite) {
			ammoStack.shrink(1);
		}

		float jitter = level.getRandom().nextFloat() * 0.15F;
		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.PISTON_EXTEND,
				SoundSource.PLAYERS,
				0.42F,
				1.85F + jitter
		);
		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.WIND_CHARGE_THROW,
				SoundSource.PLAYERS,
				0.65F,
				1.55F + jitter
		);
		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.BUBBLE_COLUMN_BUBBLE_POP,
				SoundSource.PLAYERS,
				0.55F,
				1.6F
		);

		Vec3 muzzle = player.getEyePosition().add(player.getLookAngle().scale(0.85)).add(0.0, -0.15, 0.0);
		level.sendParticles(NerfDartEntity.BLUE_FOAM_DUST, muzzle.x, muzzle.y, muzzle.z, 2, 0.08, 0.08, 0.08, 0.02);
		level.sendParticles(NerfDartEntity.ORANGE_FOAM_DUST, muzzle.x, muzzle.y, muzzle.z, 2, 0.08, 0.08, 0.08, 0.02);
		level.sendParticles(ParticleTypes.CLOUD, muzzle.x, muzzle.y, muzzle.z, 1, 0.04, 0.04, 0.04, 0.01);
	}
}
