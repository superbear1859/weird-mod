package weird.modid.item;

import java.util.function.Consumer;

import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import weird.modid.WandConfig;
import weird.modid.polymer.WeirdPolymerItem;

/**
 * Windy Knockback 10000 Stick that launches mobs straight across the map like a baseball.
 */
public class KnockbackStickItem extends Item implements WeirdPolymerItem {
	public KnockbackStickItem(Properties properties) {
		super(properties);
	}

	@Override
	public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
		return Items.STICK;
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
	}

	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		super.hurtEnemy(stack, target, attacker);
		if (!attacker.level().isClientSide()) {
			KnockbackStickManager.launchTarget(attacker, target);
		}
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
				Component.literal("Knockback " + WandConfig.getKnockbackStickPower())
						.withStyle(ChatFormatting.GRAY)
		);
		tooltipAdder.accept(
				Component.translatable("item.weird-mod.knockback_stick.tooltip")
						.withStyle(ChatFormatting.AQUA)
		);
		tooltipAdder.accept(
				Component.translatable("item.weird-mod.knockback_stick.tooltip2")
						.withStyle(ChatFormatting.WHITE)
		);
	}
}
