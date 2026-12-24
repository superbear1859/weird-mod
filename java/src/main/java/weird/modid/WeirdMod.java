package weird.modid;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import weird.modid.block.ModBlocks;
import weird.modid.command.WeirdModCommands;
import weird.modid.entity.ModEntities;
import weird.modid.entity.WeirdGolemEntity;
import weird.modid.item.BlueDustSprayManager;
import weird.modid.item.GauntletVisualsManager;
import weird.modid.item.InvisibleArmorRecipe;
import weird.modid.item.JetpackManager;
import weird.modid.item.KnockbackStickManager;
import weird.modid.item.ModItems;
import weird.modid.item.QuakeSlamManager;
import weird.modid.item.SunMoonWandManager;
import weird.modid.item.WeirdArmorManager;
import weird.modid.item.WeirdCatalogManager;
import weird.modid.item.WeirdGuyMaskManager;
import weird.modid.network.JetpackInputPayload;
import weird.modid.network.WeirdGolemFirePayload;
import weird.modid.network.WeirdGolemPunchPayload;
import weird.modid.network.WeirdGuySkinSyncPayload;
import weird.modid.polymer.WeirdModPolymer;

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

		ModBlocks.register();
		ModEntities.register();
		ModItems.register();
		WeirdModPolymer.register();
		InvisibleArmorRecipe.register();
		BlueDustSprayManager.register();
		SunMoonWandManager.register();
		QuakeSlamManager.register();
		KnockbackStickManager.register();
		WeirdArmorManager.register();
		JetpackManager.register();
		WeirdGuyMaskManager.register();
		GauntletVisualsManager.register();
		WeirdCatalogManager.register();
		WeirdModCommands.register();

		PayloadTypeRegistry.clientboundPlay().register(
				WeirdGuySkinSyncPayload.TYPE,
				WeirdGuySkinSyncPayload.STREAM_CODEC
		);
		PayloadTypeRegistry.serverboundPlay().register(
				WeirdGolemFirePayload.TYPE,
				WeirdGolemFirePayload.STREAM_CODEC
		);
		PayloadTypeRegistry.serverboundPlay().register(
				WeirdGolemPunchPayload.TYPE,
				WeirdGolemPunchPayload.STREAM_CODEC
		);
		PayloadTypeRegistry.serverboundPlay().register(
				JetpackInputPayload.TYPE,
				JetpackInputPayload.STREAM_CODEC
		);
		ServerPlayNetworking.registerGlobalReceiver(JetpackInputPayload.TYPE, (payload, context) ->
				context.server().execute(() ->
						JetpackManager.updateInput(context.player(), payload.thrusting(), payload.turbo())
				)
		);
		ServerPlayNetworking.registerGlobalReceiver(WeirdGolemFirePayload.TYPE, (payload, context) ->
				context.server().execute(() -> {
					ServerPlayer player = context.player();
					if (player.isAlive()
							&& !player.isSpectator()
							&& player.getVehicle() instanceof WeirdGolemEntity golem
							&& golem.isAlive()
							&& golem.getControllingPassenger() == player) {
						golem.firePilotRangedAttack(player);
					}
				})
		);
		ServerPlayNetworking.registerGlobalReceiver(WeirdGolemPunchPayload.TYPE, (payload, context) ->
				context.server().execute(() -> {
					ServerPlayer player = context.player();
					if (player.isAlive()
							&& !player.isSpectator()
							&& player.getMainHandItem().isEmpty()
							&& player.getVehicle() instanceof WeirdGolemEntity golem
							&& golem.isAlive()
							&& golem.getControllingPassenger() == player) {
						golem.performPilotHandPunch(player, null);
					}
				})
		);
		LOGGER.info("Weird Mod initialized!");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
