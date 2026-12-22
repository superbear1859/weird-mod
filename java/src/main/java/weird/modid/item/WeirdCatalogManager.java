package weird.modid.item;

import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import weird.modid.polymer.WeirdModPolymer;

/**
 * Gives Creative players a Weird Mod Catalog on multiplayer join and sends a clickable
 * {@code [Open Weird Mod Items]} chat button so vanilla clients can browse all mod gear immediately.
 */
public final class WeirdCatalogManager {
	private WeirdCatalogManager() {
	}

	public static void register() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.getPlayer();
			server.execute(() -> onPlayerJoin(player));
		});
	}

	private static void onPlayerJoin(ServerPlayer player) {
		if (player == null || player.hasDisconnected() || WeirdModPolymer.isSingleplayer(player)) {
			return;
		}

		if (player.isCreative()) {
			if (!hasCatalog(player)) {
				ItemStack catalog = new ItemStack(ModItems.WEIRD_MOD_CATALOG);
				if (player.getInventory().add(catalog)) {
					player.getInventory().setChanged();
					player.containerMenu.sendAllDataToRemote();
				}
			}

			Component button = Component.literal("[Open Weird Mod Items]")
					.withStyle(style -> style
							.withColor(ChatFormatting.GOLD)
							.withBold(true)
							.withUnderlined(true)
							.withClickEvent(new ClickEvent.RunCommand("/weird"))
							.withHoverEvent(new HoverEvent.ShowText(
									Component.literal("Click to open the Weird Mod Creative item menu!")
											.withStyle(ChatFormatting.YELLOW)
							))
					);

			Component message = Component.literal("Weird Mod: ")
					.withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
					.append(button)
					.append(Component.literal("  (or right-click your Weird Mod Catalog, or type /weird / /items)")
							.withStyle(ChatFormatting.GRAY));

			player.sendSystemMessage(message);
		} else {
			Component message = Component.literal("Weird Mod: ")
					.withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
					.append(Component.literal("Craft Weird Mod gear at a Crafting Table! (In Creative mode, type /weird or /items to browse all items.)")
							.withStyle(ChatFormatting.AQUA));
			player.sendSystemMessage(message);
		}
	}

	public static boolean hasCatalog(ServerPlayer player) {
		Inventory inventory = player.getInventory();
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			if (inventory.getItem(i).is(ModItems.WEIRD_MOD_CATALOG)) {
				return true;
			}
		}
		return false;
	}

	public static void giveCatalog(ServerPlayer player) {
		ItemStack catalog = new ItemStack(ModItems.WEIRD_MOD_CATALOG);
		if (!player.getInventory().add(catalog)) {
			player.drop(catalog, false, Prediction.SERVER_ONLY);
		}
		player.getInventory().setChanged();
		player.containerMenu.sendAllDataToRemote();
	}
}
