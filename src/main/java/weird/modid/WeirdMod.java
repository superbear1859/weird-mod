package weird.modid;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import weird.modid.command.WeirdModCommands;
import weird.modid.entity.ModEntities;
import weird.modid.item.BlueDustSprayManager;
import weird.modid.item.InvisibleArmorRecipe;
import weird.modid.item.ModItems;
import weird.modid.item.QuakeSlamManager;
import weird.modid.item.WeirdArmorManager;

public class WeirdMod implements ModInitializer {
	public static final String MOD_ID = "weird-mod";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		ModEntities.register();
		ModItems.register();
		InvisibleArmorRecipe.register();
		BlueDustSprayManager.register();
		QuakeSlamManager.register();
		WeirdArmorManager.register();
		WeirdModCommands.register();
		LOGGER.info("Weird Mod initialized!");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
