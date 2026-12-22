package weird.modid.polymer;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Shared {@link PolymerItem} base that keeps native modded items untouched in singleplayer
 * and for verified modded Fabric multiplayer clients while translating every item into a
 * vanilla-compatible Polymer stack for vanilla clients.
 */
public interface WeirdPolymerItem extends PolymerItem {
	@Override
	default boolean canSyncRawToClient(PacketContext context) {
		return WeirdModPolymer.hasModdedClient(context);
	}

	@Override
	default Item getPolymerReplacement(Item item, PacketContext context) {
		if (WeirdModPolymer.hasModdedClient(context)) {
			return item;
		}
		return PolymerItem.super.getPolymerReplacement(item, context);
	}

	@Override
	default ItemStack getPolymerItemStack(
			ItemStack itemStack,
			TooltipFlag tooltipType,
			PacketContext context,
			HolderLookup.Provider lookup
	) {
		if (WeirdModPolymer.hasModdedClient(context)) {
			return itemStack;
		}
		return PolymerItem.super.getPolymerItemStack(itemStack, tooltipType, context, lookup);
	}
}
