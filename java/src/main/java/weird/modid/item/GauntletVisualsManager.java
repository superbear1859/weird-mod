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
import net.minecraft.world.item.ItemStack;

import weird.modid.entity.WeirdGolemEntity;
import weird.modid.polymer.GauntletOffhandPolymerVisuals;
import weird.modid.polymer.WeirdModPolymer;

/**
 * Attaches and removes the companion third-person 3D gauntlet visual ({@link GauntletOffhandPolymerVisuals})
 * whenever a vanilla multiplayer player holds Warden Gloves or Blaze Gauntlets with an empty companion hand.
 */
public final class GauntletVisualsManager {
	private static final Map<UUID, State> STATES = new HashMap<>();

	private GauntletVisualsManager() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(GauntletVisualsManager::tickLevel);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			State removed = STATES.remove(handler.getPlayer().getUUID());
			if (removed != null && removed.attachment != null) {
				removed.attachment.destroy();
			}
		});
	}

	private static void tickLevel(ServerLevel level) {
		for (ServerPlayer player : level.players()) {
			UUID id = player.getUUID();
			if (WeirdModPolymer.isSingleplayer(player)
					|| !player.isAlive()
					|| player.isSpectator()
					|| player.getVehicle() instanceof WeirdGolemEntity
					|| WeirdGuyMaskManager.hasRealInvisibility(player)) {
				cleanup(id);
				continue;
			}
			ItemStack main = player.getMainHandItem();
			ItemStack off = player.getOffhandItem();
			boolean mainWarden = main.is(ModItems.WARDEN_GLOVES);
			boolean mainBlaze = main.is(ModItems.BLAZE_GAUNTLETS);
			boolean offWarden = off.is(ModItems.WARDEN_GLOVES);
			boolean offBlaze = off.is(ModItems.BLAZE_GAUNTLETS);

			// While actively charging gauntlets, thirdperson *_3d_charging renders BOTH gloves natively via
			// ItemInHandLayer (zero first-person ghosting and 240 FPS arm lock); only show virtual offhand when idle/moving.
			boolean chargingGauntlet = player.isUsingItem()
					&& (player.getUseItem().is(ModItems.WARDEN_GLOVES) || player.getUseItem().is(ModItems.BLAZE_GAUNTLETS));
			// Show companion gauntlet only when one hand holds a gauntlet and the other hand is empty
			boolean needCompanion = !chargingGauntlet
					&& (((mainWarden || mainBlaze) && off.isEmpty())
							|| ((offWarden || offBlaze) && main.isEmpty()));
			if (!needCompanion) {
				cleanup(id);
				continue;
			}

			boolean isBlaze = mainBlaze || offBlaze;
			State state = STATES.get(id);
			boolean needsReattach = state == null
					|| state.attachment == null
					|| state.owner != player
					|| state.level != level;
			if (needsReattach) {
				cleanup(id);
				GauntletOffhandPolymerVisuals holder = new GauntletOffhandPolymerVisuals(player, isBlaze);
				EntityAttachment attachment = EntityAttachment.ofTicking(holder, player);
				// Nearby watchers start watching inside setAttachment() before polymerVE$addHolder() finishes,
				// so rebroadcast passengers now that the attachment is registered on `player`.
				if (!holder.getWatchingPlayers().isEmpty()) {
					holder.sendPacket(new ClientboundSetPassengersPacket(player));
				}
				if (player.connection != null) {
					holder.startWatching(player.connection);
				}
				STATES.put(id, new State(holder, attachment, player, level));
			} else {
				state.holder.setStyle(isBlaze);
			}
		}
	}

	private static void cleanup(UUID id) {
		State removed = STATES.remove(id);
		if (removed != null && removed.attachment != null) {
			removed.attachment.destroy();
		}
	}

	private record State(
			GauntletOffhandPolymerVisuals holder,
			EntityAttachment attachment,
			ServerPlayer owner,
			ServerLevel level
	) {
	}
}
