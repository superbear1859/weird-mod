package weird.modid.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Wearable twin-thruster chestpiece that launches you at ultra speed with a Hyper-Turbo afterburner.
 */
public class JetpackItem extends Item {
	public JetpackItem(Properties properties) {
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
				Component.translatable("item.weird-mod.jetpack.tooltip").withStyle(ChatFormatting.GOLD)
		);
		tooltipAdder.accept(
				Component.translatable("item.weird-mod.jetpack.tooltip2").withStyle(ChatFormatting.AQUA)
		);
	}

	public static boolean isWearingJetpack(LivingEntity entity) {
		return entity != null && entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.JETPACK);
	}

	public static boolean isJetpackStack(ItemStack stack) {
		return stack != null && stack.is(ModItems.JETPACK);
	}
}
