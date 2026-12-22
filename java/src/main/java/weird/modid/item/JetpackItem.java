package weird.modid.item;

import java.util.function.Consumer;

import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.Equippable;

import weird.modid.polymer.WeirdModPolymer;
import weird.modid.polymer.WeirdPolymerItem;

/**
 * Wearable twin-thruster chestpiece that launches you at ultra speed with a Hyper-Turbo afterburner.
 */
public class JetpackItem extends Item implements WeirdPolymerItem {
	public JetpackItem(Properties properties) {
		super(properties);
	}

	@Override
	public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
		return Items.IRON_CHESTPLATE;
	}

	@Override
	public void modifyBasePolymerItemStack(
			ItemStack out,
			ItemStack stack,
			PacketContext context,
			HolderLookup.Provider lookup
	) {
		Equippable equippable = out.get(DataComponents.EQUIPPABLE);
		if (equippable != null && !InvisibleArmorHelper.isArmorHidden(stack)) {
			out.set(DataComponents.EQUIPPABLE, WeirdModPolymer.withAsset(equippable, WeirdModPolymer.JETPACK_ARMOR_ASSET));
		}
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
