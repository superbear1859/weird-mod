package weird.modid.item;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import weird.modid.WeirdMod;

/**
 * Registers custom mod items and places them into Creative tabs.
 */
public final class ModItems {
	public static final Item PIG_ZOMBIFIER_WAND = registerItem(
			"pig_zombifier_wand",
			properties -> new PigZombifierWandItem(properties.stacksTo(1).rarity(Rarity.EPIC))
	);
	public static final Item UNZOMBIFING_WAND = registerItem(
			"unzombifing_wand",
			properties -> new UnzombifingWandItem(properties.stacksTo(1).rarity(Rarity.RARE))
	);

	private ModItems() {
	}

	private static Item registerItem(String name, java.util.function.Function<Item.Properties, Item> factory) {
		Identifier id = WeirdMod.id(name);
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		Item.Properties properties = new Item.Properties().setId(key);
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties));
	}

	public static void register() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(output -> {
					output.accept(PIG_ZOMBIFIER_WAND);
					output.accept(UNZOMBIFING_WAND);
				});
	}
}
