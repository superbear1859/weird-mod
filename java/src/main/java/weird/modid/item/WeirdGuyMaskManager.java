package weird.modid.item;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import weird.modid.SkinConfig;
import weird.modid.entity.WeirdGolemEntity;
import weird.modid.polymer.WeirdGuyPolymerAvatar;
import weird.modid.polymer.WeirdModPolymer;

/**
 * Drives the full 3D Weird Guy transformation on vanilla multiplayer clients — including
 * the giant comic 3D V-eyebrow mask (with reactive Resting/Excited expressions),
 * the articulated 5-part stick-figure body ({@link WeirdGuyPolymerAvatar}), and
 * silent vanilla body hiding — honoring {@code /weird-mod skin weird-guy|normal}
 * and {@code /weird-mod face auto|resting|excited}.
 */
public final class WeirdGuyMaskManager {
	private static final Map<UUID, PlayerMaskState> STATES = new HashMap<>();

	private WeirdGuyMaskManager() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(WeirdGuyMaskManager::tickLevel);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			ServerPlayer player = handler.getPlayer();
			WeirdGolemEntity.clearPilotScale(player);
			PlayerMaskState removed = STATES.remove(player.getUUID());
			if (removed != null) {
				cleanupAvatar(player, removed);
			}
		});
	}

	public static boolean isFullBodyActive(ServerPlayer player) {
		if (player == null) {
			return false;
		}
		PlayerMaskState state = STATES.get(player.getUUID());
		return state != null && state.avatarAttachment != null;
	}

	/**
	 * Returns true if the player has a real Invisibility potion or {@code /effect} active
	 * (as opposed to our own silent 30-tick ambient body-hide effect used by the Weird Guy avatar).
	 */
	public static boolean hasRealInvisibility(ServerPlayer player) {
		if (player == null) {
			return false;
		}
		MobEffectInstance inv = player.getEffect(MobEffects.INVISIBILITY);
		if (inv == null) {
			return false;
		}
		PlayerMaskState state = STATES.get(player.getUUID());
		if (state == null || !state.appliedInvisibility) {
			return true;
		}
		return inv.isInfiniteDuration()
				|| inv.getDuration() > 35
				|| inv.isVisible()
				|| inv.showIcon()
				|| inv.getAmplifier() > 0
				|| !inv.isAmbient();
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
	 * Enables the full 3D Weird Guy skin for {@code player}: equips the 3D V-eyebrow mask
	 * (safely stashing any existing helmet in inventory), hides the vanilla Steve/Alex body,
	 * and attaches the articulated 3D stick-figure body.
	 */
	public static boolean equipMask(ServerPlayer player) {
		PlayerMaskState state = STATES.computeIfAbsent(player.getUUID(), id -> new PlayerMaskState());
		state.fullBodyRequested = true;
		ItemStack currentHead = player.getItemBySlot(EquipmentSlot.HEAD);
		boolean equippedNew = false;
		if (currentHead.is(ModItems.WEIRD_GUY_MASK)) {
			setFaceMode(player, SkinConfig.FaceMode.AUTO);
		} else {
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
			equippedNew = true;
		}
		ensureFullBodyActive(player, state);
		return equippedNew;
	}

	/**
	 * Disables the full 3D Weird Guy skin, removes any worn Weird Guy Mask back into inventory,
	 * tears down the stick-figure body, and restores the player's normal visible body.
	 */
	public static boolean unequipMask(ServerPlayer player) {
		PlayerMaskState state = STATES.get(player.getUUID());
		boolean wasActive = false;
		if (state != null) {
			wasActive = state.fullBodyRequested || state.avatarAttachment != null;
			state.fullBodyRequested = false;
			cleanupAvatar(player, state);
		}
		ItemStack currentHead = player.getItemBySlot(EquipmentSlot.HEAD);
		if (currentHead.is(ModItems.WEIRD_GUY_MASK)) {
			ItemStack removed = currentHead.copy();
			player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
			if (!player.getInventory().add(removed)) {
				player.drop(removed, false, Prediction.SERVER_ONLY);
			}
			player.getInventory().setChanged();
			player.containerMenu.sendAllDataToRemote();
			return true;
		}
		return wasActive;
	}

	private static void ensureFullBodyActive(ServerPlayer player, PlayerMaskState state) {
		if (WeirdModPolymer.isSingleplayer(player) || !player.isAlive() || player.isSpectator()) {
			return;
		}
		// If the player has real Invisibility (potion / effect), hide the virtual body too and keep their effect intact!
		if (hasRealInvisibility(player)) {
			destroyAvatarOnly(state);
			state.appliedInvisibility = false;
			return;
		}
		// Keep vanilla Steve/Alex mesh hidden silently (no particles, no HUD icon) while Weird Guy body is shown.
		MobEffectInstance existing = player.getEffect(MobEffects.INVISIBILITY);
		if (existing == null || existing.getDuration() < 15) {
			player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, true, false, false));
			state.appliedInvisibility = true;
		}
		// While piloting a Weird Golem, tuck only the 0.48x Weird Guy Mask head inside the chest cockpit circle
		// without spawning full-size stick limbs that would poke outside the copper torso.
		if (player.getVehicle() instanceof WeirdGolemEntity) {
			destroyAvatarOnly(state);
			return;
		}
		boolean needsReattach = state.avatarAttachment == null
				|| state.avatarOwner != player
				|| state.avatarLevel != player.level();
		if (needsReattach) {
			destroyAvatarOnly(state);
			WeirdGuyPolymerAvatar avatar = new WeirdGuyPolymerAvatar(player);
			state.avatarAttachment = EntityAttachment.ofTicking(avatar, player);
			state.avatarOwner = player;
			state.avatarLevel = player.level();
			// Nearby watchers start watching inside setAttachment() before polymerVE$addHolder() finishes,
			// so rebroadcast passengers now that the attachment is registered on `player`.
			if (!avatar.getWatchingPlayers().isEmpty()) {
				avatar.sendPacket(new ClientboundSetPassengersPacket(player));
			}
			if (player.connection != null && player.getXRot() <= 36.0F) {
				avatar.startWatching(player.connection);
			}
		}
	}

	private static void destroyAvatarOnly(PlayerMaskState state) {
		if (state.avatarAttachment != null) {
			state.avatarAttachment.destroy();
			state.avatarAttachment = null;
		}
		state.avatarOwner = null;
		state.avatarLevel = null;
	}

	private static void cleanupAvatar(ServerPlayer player, PlayerMaskState state) {
		boolean realInvis = hasRealInvisibility(player);
		destroyAvatarOnly(state);
		if (state.appliedInvisibility) {
			state.appliedInvisibility = false;
			if (!realInvis && player != null && !player.isRemoved()) {
				player.removeEffect(MobEffects.INVISIBILITY);
			}
		}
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
			WeirdGolemEntity.ensurePilotScaleSynced(player);
			ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
			boolean wearingMask = head.is(ModItems.WEIRD_GUY_MASK);
			PlayerMaskState state = STATES.get(player.getUUID());
			boolean wantFullBody = wearingMask || (state != null && state.fullBodyRequested);

			if (!player.isAlive() || player.isSpectator() || !wantFullBody) {
				if (state != null && (state.avatarAttachment != null || state.appliedInvisibility)) {
					cleanupAvatar(player, state);
				}
				continue;
			}

			if (state == null) {
				state = STATES.computeIfAbsent(player.getUUID(), id -> new PlayerMaskState());
			}
			ensureFullBodyActive(player, state);

			if (!wearingMask) {
				continue;
			}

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
		boolean fullBodyRequested;
		boolean appliedInvisibility;
		EntityAttachment avatarAttachment;
		ServerPlayer avatarOwner;
		ServerLevel avatarLevel;
	}
}
