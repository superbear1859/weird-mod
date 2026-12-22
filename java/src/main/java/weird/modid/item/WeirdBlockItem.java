package weird.modid.item;

import eu.pb4.polymer.core.api.item.PolymerBlockItem;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import weird.modid.polymer.WeirdModPolymer;

/**
 * BlockItem with Polymer support for vanilla clients and raw passthrough in singleplayer.
 */
public class WeirdBlockItem extends PolymerBlockItem {
	public WeirdBlockItem(Block block, Properties properties, Item polymerItem) {
		super(block, properties, polymerItem, true);
	}

	@Override
	public boolean canSyncRawToClient(PacketContext context) {
		return WeirdModPolymer.hasModdedClient(context);
	}

	@Override
	public Item getPolymerReplacement(Item item, PacketContext context) {
		if (WeirdModPolymer.hasModdedClient(context)) {
			return item;
		}
		return super.getPolymerReplacement(item, context);
	}

	@Override
	public ItemStack getPolymerItemStack(
			ItemStack itemStack,
			TooltipFlag tooltipType,
			PacketContext context,
			HolderLookup.Provider lookup
	) {
		if (WeirdModPolymer.hasModdedClient(context)) {
			return itemStack;
		}
		return super.getPolymerItemStack(itemStack, tooltipType, context, lookup);
	}
}
