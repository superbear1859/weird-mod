package weird.modid.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import weird.modid.WandConfig;
import weird.modid.polymer.WeirdPolymerItem;

/**
 * Magic wand that smoothly spins Day into Night or Night into Day with Sun & Moon bonus powers.
 */
public class SunMoonWandItem extends Item implements WeirdPolymerItem {
	public SunMoonWandItem(Properties properties) {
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
	public void appendHoverText(
			ItemStack stack,
			TooltipContext context,
			TooltipDisplay tooltipDisplay,
			Consumer<Component> tooltipAdder,
			TooltipFlag flag
	) {
		tooltipAdder.accept(
				Component.translatable("item.weird-mod.sun_moon_wand.tooltip").withStyle(ChatFormatting.GOLD)
		);
		tooltipAdder.accept(
				Component.translatable("item.weird-mod.sun_moon_wand.tooltip2").withStyle(ChatFormatting.AQUA)
		);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(stack)) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
			boolean started = SunMoonWandManager.startSkySpin(serverLevel, serverPlayer);
			if (started) {
				int cooldown = WandConfig.getTimeWandCooldown();
				if (cooldown > 0) {
					player.getCooldowns().addCooldown(stack, cooldown);
				}
			}
		}
		return InteractionResult.SUCCESS;
	}
}
