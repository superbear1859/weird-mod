package weird.modid.item;

import java.util.List;
import java.util.function.Consumer;

import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import weird.modid.SkinConfig;
import weird.modid.polymer.WeirdPolymerItem;

/**
 * Wearable 3D Weird Guy Mask for vanilla and modded players alike:
 * right-click to wear on your head, or sneak + right-click to switch between Resting and Excited faces!
 */
public class WeirdGuyMaskItem extends Item implements WeirdPolymerItem {
	private static final String TAG_EXCITED = "weird_mod_mask_excited";

	public WeirdGuyMaskItem(Properties properties) {
		super(properties);
	}

	@Override
	public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
		return Items.PAPER;
	}

	public static boolean isExcited(ItemStack stack) {
		if (stack.isEmpty() || !stack.is(ModItems.WEIRD_GUY_MASK)) {
			return false;
		}
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data != null && !data.isEmpty() && data.copyTag().getBooleanOr(TAG_EXCITED, false);
	}

	public static void setExcited(ItemStack stack, boolean excited) {
		if (stack.isEmpty() || !stack.is(ModItems.WEIRD_GUY_MASK)) {
			return;
		}
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean(TAG_EXCITED, excited));
		if (excited) {
			stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(1.0F), List.of(), List.of(), List.of()));
		} else {
			stack.remove(DataComponents.CUSTOM_MODEL_DATA);
		}
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player.isShiftKeyDown()) {
			ItemStack stack = player.getItemInHand(hand);
			if (level instanceof ServerLevel) {
				boolean nextExcited = !isExcited(stack);
				setExcited(stack, nextExcited);
				if (player instanceof ServerPlayer serverPlayer) {
					WeirdGuyMaskManager.setFaceMode(
							serverPlayer,
							nextExcited ? SkinConfig.FaceMode.EXCITED : SkinConfig.FaceMode.RESTING
					);
					serverPlayer.getInventory().setChanged();
					serverPlayer.containerMenu.sendAllDataToRemote();
				}
				level.playSound(
						null,
						player.getX(),
						player.getY(),
						player.getZ(),
						SoundEvents.BUBBLE_COLUMN_BUBBLE_POP,
						SoundSource.PLAYERS,
						0.9F,
						nextExcited ? 1.45F : 0.95F
				);
				player.sendOverlayMessage(
						Component.literal(
								nextExcited
										? "Weird Guy Mask: EXCITED face! (/weird-mod face auto for jump-reactive)"
										: "Weird Guy Mask: RESTING face! (/weird-mod face auto for jump-reactive)"
						).withStyle(nextExcited ? ChatFormatting.YELLOW : ChatFormatting.GREEN)
				);
			}
			return InteractionResult.SUCCESS;
		}
		return super.use(level, player, hand);
	}

	@Override
	public void appendHoverText(
			ItemStack stack,
			TooltipContext context,
			TooltipDisplay tooltipDisplay,
			Consumer<Component> tooltipAdder,
			TooltipFlag flag
	) {
		boolean excited = isExcited(stack);
		tooltipAdder.accept(
				Component.literal("Expression: " + (excited ? "EXCITED" : "RESTING"))
						.withStyle(excited ? ChatFormatting.YELLOW : ChatFormatting.GREEN)
		);
		tooltipAdder.accept(
				Component.translatable("item.weird-mod.weird_guy_mask.tooltip").withStyle(ChatFormatting.AQUA)
		);
		tooltipAdder.accept(
				Component.translatable("item.weird-mod.weird_guy_mask.tooltip2").withStyle(ChatFormatting.GOLD)
		);
	}
}
