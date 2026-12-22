package weird.modid.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import weird.modid.polymer.WeirdPolymerItem;

/**
 * Blazing gunpowder dropped by Hyper Creepers, used to craft Fire TNT.
 */
public class FieryGunpowderItem extends Item implements WeirdPolymerItem {
	public FieryGunpowderItem(Properties properties) {
		super(properties);
	}

	@Override
	public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
		return Items.GUNPOWDER;
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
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
				Component.translatable("item.weird-mod.fiery_gunpowder.tooltip").withStyle(ChatFormatting.GOLD)
		);
	}
}
