package weird.modid.item;

import com.mojang.serialization.MapCodec;

import eu.pb4.polymer.rsm.api.RegistrySyncUtils;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import weird.modid.WeirdMod;

/**
 * Crafts Glass-Cloaked Invisible Armor from any armor piece surrounded by 8 Glass in a 3x3 crafting grid.
 */
public class InvisibleArmorRecipe extends CustomRecipe {
	public static final InvisibleArmorRecipe INSTANCE = new InvisibleArmorRecipe();
	public static final MapCodec<InvisibleArmorRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
	public static final StreamCodec<RegistryFriendlyByteBuf, InvisibleArmorRecipe> STREAM_CODEC =
			StreamCodec.unit(INSTANCE);
	public static final RecipeSerializer<InvisibleArmorRecipe> SERIALIZER =
			new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	private InvisibleArmorRecipe() {
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		if (input.width() != 3 || input.height() != 3) {
			return false;
		}
		for (int y = 0; y < 3; y++) {
			for (int x = 0; x < 3; x++) {
				ItemStack stack = input.getItem(x, y);
				if (x == 1 && y == 1) {
					if (!InvisibleArmorHelper.canBeCloaked(stack)) {
						return false;
					}
				} else if (!stack.is(Items.GLASS)) {
					return false;
				}
			}
		}
		return true;
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		if (input.width() != 3 || input.height() != 3) {
			return ItemStack.EMPTY;
		}
		ItemStack center = input.getItem(1, 1);
		if (!InvisibleArmorHelper.canBeCloaked(center)) {
			return ItemStack.EMPTY;
		}
		ItemStack result = center.copyWithCount(1);
		InvisibleArmorHelper.setGlassCloak(result, true);
		return result;
	}

	@Override
	public RecipeSerializer<InvisibleArmorRecipe> getSerializer() {
		return SERIALIZER;
	}

	public static void register() {
		Registry.register(
				BuiltInRegistries.RECIPE_SERIALIZER,
				WeirdMod.id("crafting_special_invisible_armor"),
				SERIALIZER
		);
		RegistrySyncUtils.setServerEntry(BuiltInRegistries.RECIPE_SERIALIZER, SERIALIZER);
	}
}
