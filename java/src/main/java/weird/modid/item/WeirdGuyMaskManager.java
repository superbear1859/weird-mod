package weird.modid.item;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import weird.modid.SkinConfig;
import weird.modid.entity.WeirdGolemEntity;

/**
 * Drives reactive Resting/Excited facial expressions on worn 3D Weird Guy Masks for vanilla
 * and modded multiplayer players, honoring {@code /weird-mod face auto|resting|excited}
 * and {@code /weird-mod skin weird-guy|normal}.
 */
public final class WeirdGuyMaskManager {
	private static final Map<UUID, PlayerMaskState> STATES = new HashMap<>();

	private WeirdGuyMaskManager() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(WeirdGuyMaskManager::tickLevel);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
				STATES.remove(handler.getPlayer().getUUID())
		);
	}

	public static SkinConfig.FaceMode getFaceMode(ServerPlayer player) {
		if (player == null) {
			return SkinConfig.getFaceMode();
		}
		PlayerMaskState state = STATES.get(player.getUUID());
		return state != null ? state.mode : SkinConfig.getFaceMode();
	}

	public static void setFaceMode(ServerPlayer player, SkinConfig.FaceMode mode) {
		if (player == null || mode == null) {
			return;
		}
		PlayerMaskState state = STATES.computeIfAbsent(player.getUUID(), id -> new PlayerMaskState());
		state.mode = mode;
		applyImmediateFace(player, mode);
	}

	/**
	 * Equips a 3D Weird Guy Mask onto the player's head slot (moving any existing helmet safely
	 * to their inventory) and sets reactive AUTO expression mode.
	 */
	public static boolean equipMask(ServerPlayer player) {
		ItemStack currentHead = player.getItemBySlot(EquipmentSlot.HEAD);
		if (currentHead.is(ModItems.WEIRD_GUY_MASK)) {
			setFaceMode(player, SkinConfig.FaceMode.AUTO);
			return false;
		}
		if (!currentHead.isEmpty()) {
			ItemStack stashed = currentHead.copy();
			if (!player.getInventory().add(stashed)) {
				player.drop(stashed, false, Prediction.SERVER_ONLY);
			}
		}
		ItemStack mask = new ItemStack(ModItems.WEIRD_GUY_MASK);
		SkinConfig.FaceMode mode = getFaceMode(player);
		if (mode == SkinConfig.FaceMode.EXCITED) {
			WeirdGuyMaskItem.setExcited(mask, true);
		}
		player.setItemSlot(EquipmentSlot.HEAD, mask);
		player.getInventory().setChanged();
		player.containerMenu.sendAllDataToRemote();
		return true;
	}

	/**
	 * Removes a worn 3D Weird Guy Mask from the head slot and puts it into the player's inventory.
	 */
	public static boolean unequipMask(ServerPlayer player) {
		ItemStack currentHead = player.getItemBySlot(EquipmentSlot.HEAD);
		if (!currentHead.is(ModItems.WEIRD_GUY_MASK)) {
			return false;
		}
		ItemStack removed = currentHead.copy();
		player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
		if (!player.getInventory().add(removed)) {
			player.drop(removed, false, Prediction.SERVER_ONLY);
		}
		player.getInventory().setChanged();
		player.containerMenu.sendAllDataToRemote();
		return true;
	}

	private static void applyImmediateFace(ServerPlayer player, SkinConfig.FaceMode mode) {
		boolean changed = false;
		ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
		if (head.is(ModItems.WEIRD_GUY_MASK)) {
			boolean desired = switch (mode) {
				case EXCITED -> true;
				case RESTING -> false;
				case AUTO -> isPlayerExcitedNow(player);
			};
			if (WeirdGuyMaskItem.isExcited(head) != desired) {
				WeirdGuyMaskItem.setExcited(head, desired);
				changed = true;
			}
		}
		ItemStack main = player.getMainHandItem();
		if (main.is(ModItems.WEIRD_GUY_MASK) && mode != SkinConfig.FaceMode.AUTO) {
			boolean desired = mode == SkinConfig.FaceMode.EXCITED;
			if (WeirdGuyMaskItem.isExcited(main) != desired) {
				WeirdGuyMaskItem.setExcited(main, desired);
				changed = true;
			}
		}
		if (changed) {
			player.getInventory().setChanged();
			player.inventoryMenu.broadcastChanges();
		}
	}

	private static void tickLevel(ServerLevel level) {
		for (ServerPlayer player : level.players()) {
			if (!player.isAlive() || player.isSpectator()) {
				continue;
			}
			ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
			if (!head.is(ModItems.WEIRD_GUY_MASK)) {
				continue;
			}
			PlayerMaskState state = STATES.computeIfAbsent(player.getUUID(), id -> new PlayerMaskState());
			boolean desiredExcited;
			if (state.mode == SkinConfig.FaceMode.EXCITED) {
				desiredExcited = true;
			} else if (state.mode == SkinConfig.FaceMode.RESTING) {
				desiredExcited = false;
			} else {
				if (isPlayerExcitedNow(player)) {
					state.excitedHoldTicks = 8;
				} else if (state.excitedHoldTicks > 0) {
					state.excitedHoldTicks--;
				}
				desiredExcited = state.excitedHoldTicks > 0;
			}

			if (WeirdGuyMaskItem.isExcited(head) != desiredExcited) {
				WeirdGuyMaskItem.setExcited(head, desiredExcited);
				player.getInventory().setChanged();
				player.inventoryMenu.broadcastChanges();
			}
		}
	}

	private static boolean isPlayerExcitedNow(ServerPlayer player) {
		if (player.getVehicle() instanceof WeirdGolemEntity golem && golem.getExcitedTicks() > 0) {
			return true;
		}
		return (!player.onGround() && !player.isInWater())
				|| player.getAbilities().flying
				|| player.isFallFlying()
				|| player.getLastClientInput().jump()
				|| player.isSprinting();
	}

	private static final class PlayerMaskState {
		SkinConfig.FaceMode mode = SkinConfig.getFaceMode();
		int excitedHoldTicks;
	}
}
