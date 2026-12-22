package weird.modid.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import weird.modid.polymer.WeirdPolymerItem;

/**
 * Cosmic greatsword whose overhead slam and half-health beam unleash infinite-damage shockwaves.
 */
public class InfinityQuakeSwordItem extends Item implements WeirdPolymerItem {
	public InfinityQuakeSwordItem(Properties properties) {
		super(properties);
	}

	@Override
	public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
		return Items.NETHERITE_SWORD;
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(stack)) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return player.getHealth() >= player.getMaxHealth() * 0.5F
					? InteractionResult.SUCCESS
					: InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer serverPlayer) {
			boolean fired = QuakeSlamManager.triggerBeam(serverPlayer, stack);
			if (fired) {
				player.swing(hand, new SwingAnimation(SwingAnimationType.WHACK, 12), true);
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.FAIL;
		}
		return InteractionResult.PASS;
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
		tooltipAdder.accept(
				Component.translatable("item.weird-mod.infinity_quake_sword.tooltip3")
						.withStyle(ChatFormatting.LIGHT_PURPLE)
		);
	}
}
