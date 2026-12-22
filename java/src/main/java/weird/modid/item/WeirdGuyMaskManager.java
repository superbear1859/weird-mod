package weird.modid.item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import eu.pb4.polymer.virtualentity.api.data.DisplayEntityData;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

import weird.modid.SkinConfig;
import weird.modid.entity.WeirdGolemEntity;
import weird.modid.mixin.EntityAccessor;
import weird.modid.network.WeirdGuySkinSyncPayload;
import weird.modid.polymer.WeirdGuyPolymerAvatar;
import weird.modid.polymer.WeirdModPolymer;

/**
 * Drives the full 6-part 3D Weird Guy skin on vanilla multiplayer clients — giant 3D comic head
 * with V-eyebrows (reactive Resting/Excited expressions) plus articulated stick-figure torso,
 * arms, and legs ({@link WeirdGuyPolymerAvatar}) — and synchronizes native per-player Weird Guy
 * skin state to modded Fabric multiplayer clients, honoring {@code /weird-mod skin weird-guy|normal}
 * and {@code /weird-mod face auto|resting|excited}.
 *
 * <p>Does NOT touch the player's helmet slot and does NOT apply any {@code INVISIBILITY} potion
 * status effect: the underlying vanilla Steve/Alex mesh is hidden purely via outbound entity-flag
 * packets ({@code FLAG_INVISIBLE = 0x20}) sent only to vanilla clients so inventory effects, mob AI,
 * milk, and real Invisibility potions all behave 100% natively.
 */
public final class WeirdGuyMaskManager {
	/** Marker RGB tint ({@code rgb(254, 254, 253)}) recognized by {@code core/item.{vsh,fsh}} for self-only FP clipping. */
	private static final CustomModelData SELF_AVATAR_FP_CLIP_CMD =
			new CustomModelData(List.of(), List.of(), List.of(), List.of(0xFEFEFD));

	private static final Map<UUID, PlayerMaskState> STATES = new HashMap<>();
	private static final Set<Integer> HIDDEN_VANILLA_BODY_ENTITY_IDS = ConcurrentHashMap.newKeySet();
	private static final Map<Integer, UUID> OWNER_BY_AVATAR_PART_ENTITY_ID = new ConcurrentHashMap<>();

	private WeirdGuyMaskManager() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(WeirdGuyMaskManager::tickLevel);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer joining = handler.getPlayer();
			if (!WeirdModPolymer.isSingleplayer(joining)) {
				syncAllSkinsToViewer(joining);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			ServerPlayer player = handler.getPlayer();
			WeirdGolemEntity.clearPilotScale(player);
			PlayerMaskState removed = STATES.remove(player.getUUID());
			if (removed != null) {
				cleanupAvatar(player, removed);
			} else {
				HIDDEN_VANILLA_BODY_ENTITY_IDS.remove(player.getId());
			}
			broadcastSkinSync(player, false, SkinConfig.FaceMode.AUTO, false);
		});
	}

	public static boolean hasAnyHiddenVanillaPlayers() {
		return !HIDDEN_VANILLA_BODY_ENTITY_IDS.isEmpty() || !OWNER_BY_AVATAR_PART_ENTITY_ID.isEmpty();
	}

	public static boolean isFullBodyActive(ServerPlayer player) {
		if (player == null) {
			return false;
		}
		PlayerMaskState state = STATES.get(player.getUUID());
		return state != null && state.avatarAttachment != null;
	}

	/**
	 * Returns true if the player has a real Invisibility potion or {@code /effect} active.
	 * Because the Weird Guy skin never applies {@code MobEffects.INVISIBILITY}, this check is exact.
	 */
	public static boolean hasRealInvisibility(ServerPlayer player) {
		return player != null && player.hasEffect(MobEffects.INVISIBILITY);
	}

	/**
	 * Rewrites outbound {@link ClientboundSetEntityDataPacket} (standalone or inside a
	 * {@link ClientboundBundlePacket}) for vanilla multiplayer clients:
	 * <ol>
	 *   <li>Sets {@code FLAG_INVISIBLE} ({@code 0x20}) on players wearing the Weird Guy skin.</li>
	 *   <li>Tags {@code recipient}'s own 6 virtual Weird Guy parts with {@code 0xFEFEFD} tint so
	 *       the core item shader clips them per-pixel in first-person without affecting other players.</li>
	 * </ol>
	 */
	public static Packet<?> rewriteEntityDataPacket(ServerPlayer recipient, Packet<?> packet) {
		if (HIDDEN_VANILLA_BODY_ENTITY_IDS.isEmpty() && OWNER_BY_AVATAR_PART_ENTITY_ID.isEmpty()) {
			return packet;
		}
		if (packet instanceof ClientboundSetEntityDataPacket dataPacket) {
			return rewriteSingleDataPacket(recipient, dataPacket);
		}
		if (packet instanceof ClientboundBundlePacket bundle) {
			boolean modified = false;
			List<Packet<? super ClientGamePacketListener>> rebuilt = null;
			for (Packet<? super ClientGamePacketListener> sub : bundle.subPackets()) {
				Packet<? super ClientGamePacketListener> next = sub;
				if (sub instanceof ClientboundSetEntityDataPacket dataPacket
						&& needsRewrite(recipient, dataPacket.id())) {
					ClientboundSetEntityDataPacket rewritten = rewriteSingleDataPacket(recipient, dataPacket);
					if (rewritten != dataPacket) {
						next = rewritten;
						if (!modified) {
							modified = true;
							rebuilt = new ArrayList<>();
							for (Packet<? super ClientGamePacketListener> prev : bundle.subPackets()) {
								if (prev == sub) {
									break;
								}
								rebuilt.add(prev);
							}
						}
					}
				}
				if (modified) {
					rebuilt.add(next);
				}
			}
			if (modified) {
				return new ClientboundBundlePacket(rebuilt);
			}
		}
		return packet;
	}

	private static boolean needsRewrite(ServerPlayer recipient, int entityId) {
		if (HIDDEN_VANILLA_BODY_ENTITY_IDS.contains(entityId)) {
			return true;
		}
		if (recipient != null) {
			UUID ownerId = OWNER_BY_AVATAR_PART_ENTITY_ID.get(entityId);
			return ownerId != null && ownerId.equals(recipient.getUUID());
		}
		return false;
	}

	private static ClientboundSetEntityDataPacket rewriteSingleDataPacket(
			ServerPlayer recipient,
			ClientboundSetEntityDataPacket packet
	) {
		int entityId = packet.id();
		if (HIDDEN_VANILLA_BODY_ENTITY_IDS.contains(entityId)) {
			EntityDataAccessor<Byte> flagsKey = EntityAccessor.weirdMod$getDataSharedFlagsId();
			List<SynchedEntityData.DataValue<?>> items = packet.packedItems();
			for (int i = 0; i < items.size(); i++) {
				SynchedEntityData.DataValue<?> entry = items.get(i);
				if (entry.id() == flagsKey.id() && entry.value() instanceof Byte flags) {
					if ((flags & 0x20) != 0) {
						return packet;
					}
					List<SynchedEntityData.DataValue<?>> copy = new ArrayList<>(items);
					copy.set(i, SynchedEntityData.DataValue.create(flagsKey, (byte) (flags | 0x20)));
					return new ClientboundSetEntityDataPacket(entityId, copy);
				}
			}
			return packet;
		}
		if (recipient != null) {
			UUID ownerId = OWNER_BY_AVATAR_PART_ENTITY_ID.get(entityId);
			if (ownerId != null && ownerId.equals(recipient.getUUID())) {
				EntityDataAccessor<ItemStack> itemKey = DisplayEntityData.Item.ITEM;
				List<SynchedEntityData.DataValue<?>> items = packet.packedItems();
				for (int i = 0; i < items.size(); i++) {
					SynchedEntityData.DataValue<?> entry = items.get(i);
					if (entry.id() == itemKey.id() && entry.value() instanceof ItemStack stack && !stack.isEmpty()) {
						ItemStack tagged = stack.copy();
						tagged.set(DataComponents.CUSTOM_MODEL_DATA, SELF_AVATAR_FP_CLIP_CMD);
						List<SynchedEntityData.DataValue<?>> copy = new ArrayList<>(items);
						copy.set(i, SynchedEntityData.DataValue.create(itemKey, tagged));
						return new ClientboundSetEntityDataPacket(entityId, copy);
					}
				}
			}
		}
		return packet;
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
		applyImmediateFace(player, state, mode);
	}

	/**
	 * Enables the full 6-part 3D Weird Guy skin (head + torso + stick arms + stick legs) for
	 * {@code player} without touching their helmet slot or applying any status effect.
	 */
	public static boolean equipMask(ServerPlayer player) {
		PlayerMaskState state = STATES.computeIfAbsent(player.getUUID(), id -> new PlayerMaskState());
		boolean wasEnabled = state.weirdGuySkinEnabled;
		state.weirdGuySkinEnabled = true;
		ensureFullBodyActive(player, state);
		broadcastSkinSync(player, true, state.mode, state.lastSyncedExcited);
		return !wasEnabled;
	}

	/**
	 * Disables the full 3D Weird Guy skin and immediately restores the player's normal vanilla
	 * Minecraft skin without modifying their equipped helmet.
	 */
	public static boolean unequipMask(ServerPlayer player) {
		PlayerMaskState state = STATES.get(player.getUUID());
		boolean wasActive = false;
		if (state != null) {
			wasActive = state.weirdGuySkinEnabled || state.avatarAttachment != null;
			state.weirdGuySkinEnabled = false;
			cleanupAvatar(player, state);
		}
		broadcastSkinSync(player, false, state != null ? state.mode : SkinConfig.FaceMode.AUTO, false);
		return wasActive;
	}

	private static void ensureFullBodyActive(ServerPlayer player, PlayerMaskState state) {
		if (WeirdModPolymer.isSingleplayer(player) || !player.isAlive() || player.isSpectator()) {
			return;
		}
		// If the player has real Invisibility (potion / effect), hide the virtual Weird Guy avatar too.
		if (hasRealInvisibility(player)) {
			destroyAvatarOnly(state);
			setVanillaBodyHidden(player, state, false);
			return;
		}
		setVanillaBodyHidden(player, state, true);

		boolean needsReattach = state.avatarAttachment == null
				|| state.avatarOwner != player
				|| state.avatarLevel != player.level();
		if (needsReattach) {
			destroyAvatarOnly(state);
			WeirdGuyPolymerAvatar avatar = new WeirdGuyPolymerAvatar(player);
			for (int partId : avatar.getPartEntityIds()) {
				OWNER_BY_AVATAR_PART_ENTITY_ID.put(partId, player.getUUID());
			}
			state.avatar = avatar;
			state.avatarAttachment = EntityAttachment.ofTicking(avatar, player);
			state.avatarOwner = player;
			state.avatarLevel = player.level();
			// Nearby watchers start watching inside setAttachment() before polymerVE$addHolder() finishes,
			// so rebroadcast passengers now that the attachment is registered on `player`.
			if (!avatar.getWatchingPlayers().isEmpty()) {
				avatar.sendPacket(new ClientboundSetPassengersPacket(player));
			}
			if (player.connection != null && !WeirdModPolymer.hasModdedClient(player)) {
				avatar.startWatching(player.connection);
			}
		}
	}

	private static void setVanillaBodyHidden(ServerPlayer player, PlayerMaskState state, boolean hidden) {
		int entityId = player.getId();
		if (state.hiddenEntityId != -1 && state.hiddenEntityId != entityId) {
			HIDDEN_VANILLA_BODY_ENTITY_IDS.remove(state.hiddenEntityId);
			state.hiddenEntityId = -1;
		}
		if (hidden) {
			boolean added = HIDDEN_VANILLA_BODY_ENTITY_IDS.add(entityId);
			state.hiddenEntityId = entityId;
			if (added) {
				broadcastPlayerSharedFlags(player);
			}
		} else if (state.hiddenEntityId != -1) {
			HIDDEN_VANILLA_BODY_ENTITY_IDS.remove(state.hiddenEntityId);
			state.hiddenEntityId = -1;
			broadcastPlayerSharedFlags(player);
		}
	}

	private static void broadcastPlayerSharedFlags(ServerPlayer player) {
		if (player == null || player.isRemoved() || !(player.level() instanceof ServerLevel level)) {
			return;
		}
		EntityDataAccessor<Byte> flagsKey = EntityAccessor.weirdMod$getDataSharedFlagsId();
		byte realFlags = player.getEntityData().get(flagsKey);
		ClientboundSetEntityDataPacket packet = new ClientboundSetEntityDataPacket(
				player.getId(),
				List.of(SynchedEntityData.DataValue.create(flagsKey, realFlags))
		);
		level.getChunkSource().sendToTrackingPlayersAndSelf(player, packet);
	}

	private static void destroyAvatarOnly(PlayerMaskState state) {
		if (state.avatar != null) {
			for (int partId : state.avatar.getPartEntityIds()) {
				OWNER_BY_AVATAR_PART_ENTITY_ID.remove(partId);
			}
		}
		if (state.avatarAttachment != null) {
			state.avatarAttachment.destroy();
			state.avatarAttachment = null;
		}
		state.avatar = null;
		state.avatarOwner = null;
		state.avatarLevel = null;
	}

	private static void cleanupAvatar(ServerPlayer player, PlayerMaskState state) {
		destroyAvatarOnly(state);
		if (player != null) {
			setVanillaBodyHidden(player, state, false);
		} else if (state.hiddenEntityId != -1) {
			HIDDEN_VANILLA_BODY_ENTITY_IDS.remove(state.hiddenEntityId);
			state.hiddenEntityId = -1;
		}
	}

	private static void applyImmediateFace(ServerPlayer player, PlayerMaskState state, SkinConfig.FaceMode mode) {
		boolean desired = switch (mode) {
			case EXCITED -> true;
			case RESTING -> false;
			case AUTO -> isPlayerExcitedNow(player);
		};
		if (state.avatar != null) {
			state.avatar.setExcited(desired);
		}
		state.lastSyncedExcited = desired;
		broadcastSkinSync(player, state.weirdGuySkinEnabled, mode, desired);
		boolean changed = false;
		ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
		if (head.is(ModItems.WEIRD_GUY_MASK) && WeirdGuyMaskItem.isExcited(head) != desired) {
			WeirdGuyMaskItem.setExcited(head, desired);
			changed = true;
		}
		ItemStack main = player.getMainHandItem();
		if (main.is(ModItems.WEIRD_GUY_MASK) && mode != SkinConfig.FaceMode.AUTO) {
			boolean handDesired = mode == SkinConfig.FaceMode.EXCITED;
			if (WeirdGuyMaskItem.isExcited(main) != handDesired) {
				WeirdGuyMaskItem.setExcited(main, handDesired);
				changed = true;
			}
		}
		if (changed) {
			player.getInventory().setChanged();
			player.inventoryMenu.broadcastChanges();
		}
	}

	private static void syncAllSkinsToViewer(ServerPlayer viewer) {
		if (viewer == null || WeirdModPolymer.isSingleplayer(viewer)
				|| !ServerPlayNetworking.canSend(viewer, WeirdGuySkinSyncPayload.TYPE)) {
			return;
		}
		var server = viewer.level().getServer();
		if (server == null) {
			return;
		}
		for (ServerPlayer online : server.getPlayerList().getPlayers()) {
			PlayerMaskState st = STATES.get(online.getUUID());
			boolean enabled = st != null && st.weirdGuySkinEnabled;
			SkinConfig.FaceMode mode = st != null ? st.mode : SkinConfig.FaceMode.AUTO;
			boolean excited = st != null && st.lastSyncedExcited;
			ServerPlayNetworking.send(
					viewer,
					new WeirdGuySkinSyncPayload(online.getUUID(), enabled, (byte) mode.ordinal(), excited)
			);
		}
	}

	private static void broadcastSkinSync(
			ServerPlayer subject,
			boolean enabled,
			SkinConfig.FaceMode mode,
			boolean excited
	) {
		if (subject == null || WeirdModPolymer.isSingleplayer(subject)) {
			return;
		}
		var server = subject.level().getServer();
		if (server == null) {
			return;
		}
		WeirdGuySkinSyncPayload payload = new WeirdGuySkinSyncPayload(
				subject.getUUID(),
				enabled,
				(byte) (mode != null ? mode.ordinal() : 0),
				excited
		);
		for (ServerPlayer viewer : server.getPlayerList().getPlayers()) {
			if (!WeirdModPolymer.isSingleplayer(viewer)
					&& ServerPlayNetworking.canSend(viewer, WeirdGuySkinSyncPayload.TYPE)) {
				ServerPlayNetworking.send(viewer, payload);
			}
		}
	}

	private static void tickLevel(ServerLevel level) {
		for (ServerPlayer player : level.players()) {
			WeirdGolemEntity.ensurePilotScaleSynced(player);
			ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
			boolean wearingMask = head.is(ModItems.WEIRD_GUY_MASK);
			PlayerMaskState state = STATES.get(player.getUUID());
			boolean skinActive = state != null && state.weirdGuySkinEnabled;

			if (!player.isAlive() || player.isSpectator() || !skinActive) {
				if (state != null && (state.avatarAttachment != null || state.hiddenEntityId != -1)) {
					cleanupAvatar(player, state);
				}
			} else {
				ensureFullBodyActive(player, state);
			}

			if (!skinActive && !wearingMask) {
				continue;
			}
			if (state == null) {
				state = STATES.computeIfAbsent(player.getUUID(), id -> new PlayerMaskState());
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

			if (state.avatar != null) {
				state.avatar.setExcited(desiredExcited);
			}
			if (skinActive && state.lastSyncedExcited != desiredExcited) {
				state.lastSyncedExcited = desiredExcited;
				broadcastSkinSync(player, true, state.mode, desiredExcited);
			}
			if (wearingMask && WeirdGuyMaskItem.isExcited(head) != desiredExcited) {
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
		boolean weirdGuySkinEnabled;
		boolean lastSyncedExcited;
		int hiddenEntityId = -1;
		WeirdGuyPolymerAvatar avatar;
		EntityAttachment avatarAttachment;
		ServerPlayer avatarOwner;
		ServerLevel avatarLevel;
	}
}
