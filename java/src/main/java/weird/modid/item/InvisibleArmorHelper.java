package weird.modid.item;

import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.equipment.Equippable;

/**
 * Tracks Glass Cloak customization and visibility toggling for any wearable armor piece.
 */
public final class InvisibleArmorHelper {
	private static final String TAG_GLASS_CLOAK = "weird_mod_glass_cloak";
	private static final String TAG_ARMOR_HIDDEN = "weird_mod_armor_hidden";

	private InvisibleArmorHelper() {
	}

	public static boolean isValidArmor(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
		return equippable != null
				&& (equippable.assetId().isPresent() || stack.is(ModItems.JETPACK))
				&& isHumanoidArmorSlot(equippable.slot());
	}

	private static boolean isHumanoidArmorSlot(EquipmentSlot slot) {
		return slot == EquipmentSlot.HEAD
				|| slot == EquipmentSlot.CHEST
				|| slot == EquipmentSlot.LEGS
				|| slot == EquipmentSlot.FEET;
	}

	public static boolean isParticleCloakableGauntlet(ItemStack stack) {
		return stack != null
				&& !stack.isEmpty()
				&& (stack.is(ModItems.WARDEN_GLOVES) || stack.is(ModItems.BLAZE_GAUNTLETS));
	}

	public static boolean canBeCloaked(ItemStack stack) {
		return (isValidArmor(stack) || isParticleCloakableGauntlet(stack)) && !hasGlassCloak(stack);
	}

	public static boolean areParticlesHidden(ItemStack stack) {
		return isParticleCloakableGauntlet(stack) && isArmorHidden(stack);
	}

	public static boolean hasGlassCloak(DataComponentGetter components) {
		if (components == null) {
			return false;
		}
		CustomData data = components.get(DataComponents.CUSTOM_DATA);
		return data != null && !data.isEmpty() && data.copyTag().getBooleanOr(TAG_GLASS_CLOAK, false);
	}

	public static boolean hasGlassCloak(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		return hasGlassCloak((DataComponentGetter) stack);
	}

	public static boolean isArmorHidden(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null || data.isEmpty()) {
			return false;
		}
		CompoundTag tag = data.copyTag();
		return tag.getBooleanOr(TAG_GLASS_CLOAK, false)
				&& tag.getBooleanOr(TAG_ARMOR_HIDDEN, false);
	}

	public static void setGlassCloak(ItemStack stack, boolean hidden) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
			tag.putBoolean(TAG_GLASS_CLOAK, true);
			tag.putBoolean(TAG_ARMOR_HIDDEN, hidden);
		});
	}

	public static boolean toggleArmorHidden(ItemStack stack) {
		boolean nextHidden = !isArmorHidden(stack);
		setGlassCloak(stack, nextHidden);
		return nextHidden;
	}
}
