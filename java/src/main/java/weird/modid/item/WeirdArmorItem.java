package weird.modid.item;

import java.util.Map;
import java.util.function.Consumer;

import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

import weird.modid.WeirdMod;
import weird.modid.polymer.WeirdPolymerItem;

/**
 * Comic Doodle Weird Armor piece with diamond-tier protection and random chaotic powers.
 */
public class WeirdArmorItem extends Item implements WeirdPolymerItem {
	public static final ResourceKey<EquipmentAsset> ASSET_ID =
			ResourceKey.create(EquipmentAssets.ROOT_ID, WeirdMod.id("weird"));

	public static final ArmorMaterial MATERIAL = new ArmorMaterial(
			35,
			Map.of(
					ArmorType.BOOTS, 3,
					ArmorType.LEGGINGS, 6,
					ArmorType.CHESTPLATE, 8,
					ArmorType.HELMET, 3,
					ArmorType.BODY, 11
			),
			22,
			SoundEvents.ARMOR_EQUIP_LEATHER,
			2.0F,
			0.1F,
			ItemTags.REPAIRS_LEATHER_ARMOR,
			ASSET_ID
	);

	private static final EquipmentSlot[] ARMOR_SLOTS = {
			EquipmentSlot.HEAD,
			EquipmentSlot.CHEST,
			EquipmentSlot.LEGS,
			EquipmentSlot.FEET
	};

	public WeirdArmorItem(Properties properties) {
		super(properties);
	}

	@Override
	public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
		Equippable equippable = itemStack.get(DataComponents.EQUIPPABLE);
		if (equippable == null) {
			return Items.DIAMOND_CHESTPLATE;
		}
		return switch (equippable.slot()) {
			case HEAD -> Items.DIAMOND_HELMET;
			case LEGS -> Items.DIAMOND_LEGGINGS;
			case FEET -> Items.DIAMOND_BOOTS;
			default -> Items.DIAMOND_CHESTPLATE;
		};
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
				Component.translatable("item.weird-mod.weird_armor.tooltip")
						.withStyle(ChatFormatting.YELLOW)
		);
		tooltipAdder.accept(
				Component.translatable("item.weird-mod.weird_armor.tooltip2")
						.withStyle(ChatFormatting.LIGHT_PURPLE)
		);
	}

	public static boolean isWeirdArmor(ItemStack stack) {
		return !stack.isEmpty() && stack.getItem() instanceof WeirdArmorItem;
	}

	public static int countEquippedPieces(LivingEntity entity) {
		int count = 0;
		for (EquipmentSlot slot : ARMOR_SLOTS) {
			if (isWeirdArmor(entity.getItemBySlot(slot))) {
				count++;
			}
		}
		return count;
	}
}
