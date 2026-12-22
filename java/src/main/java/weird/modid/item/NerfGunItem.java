package weird.modid.item;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import weird.modid.WandConfig;
import weird.modid.entity.NerfDartEntity;
import weird.modid.polymer.WeirdModPolymer;
import weird.modid.polymer.WeirdPolymerItem;

/**
 * Classic blue-and-orange Nerf blaster with click-to-load Foam Dart ammo and a live LED counter:
 * single right-click shoots 1 dart from the blaster barrel, hold right-click for Rapid-Fire Foam Storm.
 */
public class NerfGunItem extends Item implements WeirdPolymerItem {
	private static final int USE_DURATION_TICKS = 72000;
	private static final String TAG_NERF_AMMO = "weird_mod_nerf_ammo";

	private static net.minecraft.world.item.component.ChargedProjectiles polymerAimedProjectile;

	private static net.minecraft.world.item.component.ChargedProjectiles getPolymerAimedProjectile() {
		if (polymerAimedProjectile == null) {
			polymerAimedProjectile = net.minecraft.world.item.component.ChargedProjectiles.ofNonEmpty(
					List.of(new ItemStack(Items.ARROW))
			);
		}
		return polymerAimedProjectile;
	}

	public NerfGunItem(Properties properties) {
		super(properties);
	}

	@Override
	public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
		return Items.CROSSBOW;
	}

	@Override
	public void modifyBasePolymerItemStack(
			ItemStack out,
			ItemStack stack,
			PacketContext context,
			HolderLookup.Provider lookup
	) {
		out.remove(DataComponents.CONSUMABLE);
		out.set(DataComponents.CHARGED_PROJECTILES, getPolymerAimedProjectile());
		TooltipDisplay tooltip = out.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
		out.set(DataComponents.TOOLTIP_DISPLAY, tooltip.withHidden(DataComponents.CHARGED_PROJECTILES, true));
	}

	public static int getLoadedAmmo(ItemStack stack) {
		if (stack.isEmpty() || !stack.is(ModItems.NERF_GUN)) {
			return 0;
		}
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null || data.isEmpty()) {
			return 0;
		}
		return Math.max(0, data.copyTag().getIntOr(TAG_NERF_AMMO, 0));
	}

	public static void setLoadedAmmo(ItemStack stack, int ammo) {
		if (stack.isEmpty() || !stack.is(ModItems.NERF_GUN)) {
			return;
		}
		int clamped = Math.max(0, ammo);
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(TAG_NERF_AMMO, clamped));
		if (clamped <= 0) {
			stack.remove(DataComponents.CUSTOM_MODEL_DATA);
		} else {
			float modelValue = (float) Math.min(clamped, 100);
			stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(modelValue), List.of(), List.of(), List.of()));
		}
	}

	/**
	 * Loads up to {@code requestedCount} Foam Darts into {@code gunStack}, respecting {@code nerf_ammo_max}
	 * and returning how many darts were actually loaded (or 0 if full/empty).
	 */
	public static int loadDartsIntoGun(
			ItemStack gunStack,
			ItemStack dartSource,
			int requestedCount,
			boolean infinite
	) {
		int current = getLoadedAmmo(gunStack);
		int desired = Math.max(0, requestedCount);
		int maxAmmo = WandConfig.getNerfAmmoMax();
		if (maxAmmo > 0) {
			desired = Math.min(desired, Math.max(0, maxAmmo - current));
		}
		if (!infinite) {
			desired = Math.min(desired, dartSource.getCount());
		}
		if (desired <= 0) {
			return 0;
		}
		setLoadedAmmo(gunStack, current + desired);
		if (!infinite) {
			dartSource.shrink(desired);
		}
		return desired;
	}

	/**
	 * Loads up to {@code requestedCount} Foam Darts from the player's offhand or main inventory into
	 * {@code gunStack}, returning how many darts were loaded.
	 */
	public static int loadDartsFromInventory(Player player, ItemStack gunStack, int requestedCount) {
		int totalLoaded = 0;
		boolean infinite = player.hasInfiniteMaterials();
		ItemStack offhand = player.getOffhandItem();
		if (offhand.is(ModItems.NERF_DART)) {
			int loaded = loadDartsIntoGun(gunStack, offhand, requestedCount, infinite);
			totalLoaded += loaded;
			if (totalLoaded >= requestedCount || infinite) {
				return totalLoaded;
			}
		}
		int size = player.getInventory().getContainerSize();
		for (int i = 0; i < size && totalLoaded < requestedCount; i++) {
			ItemStack candidate = player.getInventory().getItem(i);
			if (candidate.is(ModItems.NERF_DART)) {
				int loaded = loadDartsIntoGun(gunStack, candidate, requestedCount - totalLoaded, infinite);
				totalLoaded += loaded;
				if (infinite && loaded > 0) {
					break;
				}
			}
		}
		return totalLoaded;
	}

	public static void playReloadSounds(Level level, Player player) {
		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.WOODEN_BUTTON_CLICK_ON,
				SoundSource.PLAYERS,
				0.85F,
				1.45F
		);
		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.PISTON_CONTRACT,
				SoundSource.PLAYERS,
				0.35F,
				1.85F
		);
		level.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.ITEM_PICKUP,
				SoundSource.PLAYERS,
				0.5F,
				1.25F
		);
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
	public boolean allowComponentsUpdateAnimation(
			Player player,
			InteractionHand hand,
			ItemStack oldStack,
			ItemStack newStack
	) {
		return !(oldStack.is(ModItems.NERF_GUN) && newStack.is(ModItems.NERF_GUN));
	}

	@Override
	public Component getName(ItemStack stack) {
		int ammo = getLoadedAmmo(stack);
		return super.getName(stack).copy().append(
				Component.literal(" [" + ammo + "]")
						.withStyle(ammo > 0 ? ChatFormatting.YELLOW : ChatFormatting.GRAY)
		);
	}

	@Override
	public void appendHoverText(
			ItemStack stack,
			TooltipContext context,
			TooltipDisplay tooltipDisplay,
			Consumer<Component> tooltipAdder,
			TooltipFlag flag
	) {
		int ammo = getLoadedAmmo(stack);
		tooltipAdder.accept(
				Component.literal("Loaded Foam Darts: " + ammo)
						.withStyle(ammo > 0 ? ChatFormatting.YELLOW : ChatFormatting.RED)
		);
		tooltipAdder.accept(
				Component.translatable("item.weird-mod.nerf_gun.tooltip").withStyle(ChatFormatting.AQUA)
		);
		tooltipAdder.accept(
				Component.translatable("item.weird-mod.nerf_gun.tooltip2").withStyle(ChatFormatting.GOLD)
		);
	}

	@Override
	public boolean overrideOtherStackedOnMe(
			ItemStack self,
			ItemStack other,
			Slot slot,
			ClickAction action,
			Player player,
			SlotAccess access
	) {
		if (action == ClickAction.SECONDARY
				&& other.is(ModItems.NERF_DART)
				&& slot != null
				&& !(slot instanceof ResultSlot)) {
			int loaded = loadDartsIntoGun(self, other, 1, player.hasInfiniteMaterials());
			if (loaded > 0) {
				slot.setChanged();
				if (player.level() instanceof ServerLevel) {
					playReloadSounds(player.level(), player);
				} else {
					player.playSound(SoundEvents.WOODEN_BUTTON_CLICK_ON, 0.85F, 1.45F);
				}
			} else if (player.level() instanceof ServerLevel) {
				player.level().playSound(
						null,
						player.getX(),
						player.getY(),
						player.getZ(),
						SoundEvents.DISPENSER_FAIL,
						SoundSource.PLAYERS,
						0.8F,
						1.35F
				);
			} else {
				player.playSound(SoundEvents.DISPENSER_FAIL, 0.8F, 1.35F);
			}
			if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
				serverPlayer.containerMenu.sendAllDataToRemote();
			}
			return true;
		}
		return super.overrideOtherStackedOnMe(self, other, slot, action, player, access);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		// Only reload when explicitly sneaking + right-clicking (never auto-reload on plain right-click at 0 ammo!)
		if (player.isShiftKeyDown()) {
			if (level instanceof ServerLevel) {
				int loaded = loadDartsFromInventory(player, stack, 10);
				if (loaded > 0) {
					player.getInventory().setChanged();
					if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
						serverPlayer.inventoryMenu.broadcastChanges();
					}
					int nextAmmo = getLoadedAmmo(stack);
					playReloadSounds(level, player);
					player.sendOverlayMessage(
							Component.literal("Reloaded +" + loaded + "! Nerf Gun: " + nextAmmo + (nextAmmo == 1 ? " dart" : " darts"))
									.withStyle(ChatFormatting.GREEN)
					);
					return InteractionResult.SUCCESS;
				}
				notifyEmpty(level, player);
				return InteractionResult.FAIL;
			}
			return InteractionResult.SUCCESS;
		}

		if (getLoadedAmmo(stack) <= 0) {
			if (level instanceof ServerLevel) {
				notifyEmpty(level, player);
			}
			return InteractionResult.FAIL;
		}

		if (level instanceof ServerLevel serverLevel) {
			fireSingleDart(serverLevel, player, hand, stack, false);
		}
		boolean nativeClient = !(player instanceof net.minecraft.server.level.ServerPlayer sp)
				|| WeirdModPolymer.hasModdedClient(sp);
		if (nativeClient && getLoadedAmmo(stack) > 0) {
			player.startUsingItem(hand);
		}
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
			if (getLoadedAmmo(stack) <= 0) {
				notifyEmpty(level, player);
				player.stopUsingItem();
				return;
			}
			fireSingleDart(serverLevel, player, player.getUsedItemHand(), stack, true);
			if (getLoadedAmmo(stack) <= 0) {
				player.stopUsingItem();
			}
		}
	}

	private static void notifyEmpty(Level level, Player player) {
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
				Component.literal("Nerf Gun EMPTY! Hold SHIFT + Right-Click (or Right-Click Foam Darts) to reload!")
						.withStyle(ChatFormatting.GOLD)
		);
	}

	private static void fireSingleDart(
			ServerLevel level,
			Player player,
			InteractionHand hand,
			ItemStack blasterStack,
			boolean rapidFire
	) {
		int remaining = Math.max(0, getLoadedAmmo(blasterStack) - 1);
		setLoadedAmmo(blasterStack, remaining);
		player.getInventory().setChanged();
		if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
			serverPlayer.inventoryMenu.broadcastChanges();
		}

		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle().normalize();
		double horizLen = Math.hypot(look.x, look.z);
		Vec3 rightVec = horizLen > 1.0E-4
				? new Vec3(-look.z / horizLen, 0.0, look.x / horizLen)
				: new Vec3(1.0, 0.0, 0.0);
		boolean usingRightHand = (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT);
		double handSign = usingRightHand ? 1.0 : -1.0;

		Vec3 barrelPos = eye
				.add(look.scale(0.85))
				.add(rightVec.scale(0.16 * handSign))
				.add(0.0, -0.12, 0.0);
		Vec3 aimPoint = eye.add(look.scale(48.0));
		Vec3 aimDir = aimPoint.subtract(barrelPos).normalize();

		ItemStack dartPickup = new ItemStack(ModItems.NERF_DART);
		NerfDartEntity dart = new NerfDartEntity(level, player, dartPickup, blasterStack);
		dart.setPos(barrelPos.x, barrelPos.y, barrelPos.z);

		float speed = (float) WandConfig.getNerfSpeed();
		float spread = rapidFire ? 2.2F : 0.8F;
		dart.shoot(aimDir.x, aimDir.y, aimDir.z, speed, spread);
		dart.pickup = player.hasInfiniteMaterials() ? AbstractArrow.Pickup.CREATIVE_ONLY : AbstractArrow.Pickup.ALLOWED;
		level.addFreshEntity(dart);
		dart.ensurePolymerVisuals();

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

		level.sendParticles(NerfDartEntity.BLUE_FOAM_DUST, barrelPos.x, barrelPos.y, barrelPos.z, 2, 0.05, 0.05, 0.05, 0.02);
		level.sendParticles(NerfDartEntity.ORANGE_FOAM_DUST, barrelPos.x, barrelPos.y, barrelPos.z, 2, 0.05, 0.05, 0.05, 0.02);
		level.sendParticles(ParticleTypes.CLOUD, barrelPos.x, barrelPos.y, barrelPos.z, 1, 0.03, 0.03, 0.03, 0.01);

		player.sendOverlayMessage(
				remaining > 0
						? Component.literal("Nerf Gun: " + remaining + (remaining == 1 ? " dart" : " darts"))
								.withStyle(ChatFormatting.AQUA)
						: Component.literal("Nerf Gun EMPTY! Hold SHIFT + Right-Click or Right-Click Foam Darts to reload!")
								.withStyle(ChatFormatting.GOLD)
		);
	}
}
