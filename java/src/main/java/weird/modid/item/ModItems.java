package weird.modid.item;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.Equippable;

import weird.modid.WeirdMod;
import weird.modid.block.ModBlocks;
import weird.modid.entity.ModEntities;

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
	public static final Item SUN_MOON_WAND = registerItem(
			"sun_moon_wand",
			properties -> new SunMoonWandItem(properties.stacksTo(1).rarity(Rarity.EPIC))
	);
	public static final Item INFINITY_QUAKE_SWORD = registerItem(
			"infinity_quake_sword",
			properties -> new InfinityQuakeSwordItem(
					properties
							.sword(ToolMaterial.NETHERITE, 3.0F, -2.4F)
							.rarity(Rarity.EPIC)
							.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
							.component(DataComponents.ATTACK_ANIMATION, new SwingAnimation(SwingAnimationType.WHACK, 12))
			)
	);
	public static final Item WEIRD_HELMET = registerItem(
			"weird_helmet",
			properties -> new WeirdArmorItem(
					properties
							.humanoidArmor(WeirdArmorItem.MATERIAL, ArmorType.HELMET)
							.rarity(Rarity.EPIC)
			)
	);
	public static final Item WEIRD_CHESTPLATE = registerItem(
			"weird_chestplate",
			properties -> new WeirdArmorItem(
					properties
							.humanoidArmor(WeirdArmorItem.MATERIAL, ArmorType.CHESTPLATE)
							.rarity(Rarity.EPIC)
			)
	);
	public static final Item WEIRD_LEGGINGS = registerItem(
			"weird_leggings",
			properties -> new WeirdArmorItem(
					properties
							.humanoidArmor(WeirdArmorItem.MATERIAL, ArmorType.LEGGINGS)
							.rarity(Rarity.EPIC)
			)
	);
	public static final Item WEIRD_BOOTS = registerItem(
			"weird_boots",
			properties -> new WeirdArmorItem(
					properties
							.humanoidArmor(WeirdArmorItem.MATERIAL, ArmorType.BOOTS)
							.rarity(Rarity.EPIC)
			)
	);
	public static final Item WEIRD_GOLEM_SPAWN_EGG = registerItem(
			"weird_golem_spawn_egg",
			properties -> new WeirdSpawnEggItem(
					Items.IRON_GOLEM_SPAWN_EGG,
					properties.spawns(ModEntities.WEIRD_GOLEM).rarity(Rarity.EPIC)
			)
	);
	public static final Item HYPER_CREEPER_SPAWN_EGG = registerItem(
			"hyper_creeper_spawn_egg",
			properties -> new WeirdSpawnEggItem(
					Items.CREEPER_SPAWN_EGG,
					properties.spawns(ModEntities.HYPER_CREEPER).rarity(Rarity.EPIC)
			)
	);
	public static final Item NERF_GUN = registerItem(
			"nerf_gun",
			properties -> new NerfGunItem(properties.stacksTo(1).rarity(Rarity.RARE))
	);
	public static final Item NERF_DART = registerItem(
			"nerf_dart",
			properties -> new NerfDartItem(properties.stacksTo(64))
	);
	public static final Item FIERY_GUNPOWDER = registerItem(
			"fiery_gunpowder",
			properties -> new FieryGunpowderItem(properties.stacksTo(64).rarity(Rarity.UNCOMMON))
	);
	public static final Item FIRE_TNT = registerItem(
			"fire_tnt",
			properties -> new WeirdBlockItem(
					ModBlocks.FIRE_TNT,
					properties.useBlockDescriptionPrefix().rarity(Rarity.RARE),
					Items.TRIAL_KEY
			)
	);
	public static final Item WARDEN_GLOVES = registerItem(
			"warden_gloves",
			properties -> new WardenGlovesItem(properties.stacksTo(1).rarity(Rarity.EPIC))
	);
	public static final Item BLAZE_GAUNTLETS = registerItem(
			"blaze_gauntlets",
			properties -> new BlazeGauntletsItem(properties.stacksTo(1).rarity(Rarity.EPIC))
	);
	public static final Item JETPACK = registerItem(
			"jetpack",
			properties -> new JetpackItem(
					properties
							.stacksTo(1)
							.rarity(Rarity.EPIC)
							.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
							.component(
									DataComponents.EQUIPPABLE,
									Equippable.builder(EquipmentSlot.CHEST)
											.setEquipSound(SoundEvents.ARMOR_EQUIP_IRON)
											.setDamageOnHurt(false)
											.build()
							)
			)
	);
	public static final Item WEIRD_GUY_MASK = registerItem(
			"weird_guy_mask",
			properties -> new WeirdGuyMaskItem(
					properties
							.stacksTo(1)
							.rarity(Rarity.EPIC)
							.component(
									DataComponents.EQUIPPABLE,
									Equippable.builder(EquipmentSlot.HEAD)
											.setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER)
											.setDamageOnHurt(false)
											.build()
							)
			)
	);
	public static final Item WEIRD_MOD_CATALOG = registerItem(
			"weird_mod_catalog",
			properties -> new WeirdModCatalogItem(properties.stacksTo(1).rarity(Rarity.EPIC))
	);
	public static final Item KNOCKBACK_STICK = registerItem(
			"knockback_stick",
			properties -> new KnockbackStickItem(
					properties
							.stacksTo(1)
							.rarity(Rarity.EPIC)
							.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
			)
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
					output.accept(WEIRD_MOD_CATALOG);
					output.accept(PIG_ZOMBIFIER_WAND);
					output.accept(UNZOMBIFING_WAND);
					output.accept(SUN_MOON_WAND);
					output.accept(JETPACK);
					output.accept(WEIRD_GUY_MASK);
				});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
				.register(output -> {
					output.accept(INFINITY_QUAKE_SWORD);
					output.accept(KNOCKBACK_STICK);
					output.accept(NERF_GUN);
					output.accept(NERF_DART);
					output.accept(WEIRD_HELMET);
					output.accept(WEIRD_CHESTPLATE);
					output.accept(WEIRD_LEGGINGS);
					output.accept(WEIRD_BOOTS);
					output.accept(WEIRD_GUY_MASK);
					output.accept(FIRE_TNT);
					output.accept(WARDEN_GLOVES);
					output.accept(BLAZE_GAUNTLETS);
					output.accept(JETPACK);
				});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
				.register(output -> output.accept(FIERY_GUNPOWDER));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.REDSTONE_BLOCKS)
				.register(output -> output.accept(FIRE_TNT));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS)
				.register(output -> {
					output.accept(WEIRD_GOLEM_SPAWN_EGG);
					output.accept(HYPER_CREEPER_SPAWN_EGG);
				});
	}
}
