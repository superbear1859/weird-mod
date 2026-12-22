package weird.modid.item;

import java.util.function.Consumer;

import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import weird.modid.polymer.WeirdModPolymer;
import weird.modid.polymer.WeirdPolymerItem;

/**
 * Right-click catalog book given to Creative players on dedicated servers so vanilla clients
 * can open the Weird Mod Creative item menu in one click without typing {@code /polymer creative}.
 */
public class WeirdModCatalogItem extends Item implements WeirdPolymerItem {
	public WeirdModCatalogItem(Properties properties) {
		super(properties);
	}

	@Override
	public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
		return Items.BOOK;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
			WeirdModPolymer.openWeirdModCatalog(serverPlayer);
		}
		return InteractionResult.SUCCESS;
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
				Component.translatable("item.weird-mod.weird_mod_catalog.tooltip").withStyle(ChatFormatting.LIGHT_PURPLE)
		);
		tooltipAdder.accept(
				Component.translatable("item.weird-mod.weird_mod_catalog.tooltip2").withStyle(ChatFormatting.AQUA)
		);
	}
}
