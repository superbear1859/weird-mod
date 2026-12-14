package weird.modid.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Cosmic greatsword whose overhead slam triggers an expanding 5x5 infinite-damage shockwave.
 */
public class InfinityQuakeSwordItem extends Item {
	public InfinityQuakeSwordItem(Properties properties) {
		super(properties);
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
				Component.translatable("item.weird-mod.infinity_quake_sword.tooltip")
						.withStyle(ChatFormatting.LIGHT_PURPLE)
		);
		tooltipAdder.accept(
				Component.translatable("item.weird-mod.infinity_quake_sword.tooltip2")
						.withStyle(ChatFormatting.AQUA)
		);
	}
}
