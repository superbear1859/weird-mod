package weird.modid.client;

import eu.pb4.polymer.networking.api.client.PolymerClientNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.TntRenderer;
import net.minecraft.nbt.LongTag;

import weird.modid.entity.ModEntities;
import weird.modid.network.WeirdGuySkinSyncPayload;
import weird.modid.polymer.WeirdModPolymer;

/**
 * Registers client-only renderers, Polymer registry-fingerprint handshake metadata, and
 * multiplayer skin-sync receivers for custom Weird Mod visuals.
 */
public class WeirdModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		PolymerClientNetworking.setClientMetadata(
				WeirdModPolymer.CLIENT_SYNC_METADATA,
				LongTag.valueOf(WeirdModPolymer.computeRegistryFingerprint())
		);
		ClientPlayNetworking.registerGlobalReceiver(WeirdGuySkinSyncPayload.TYPE, (payload, context) ->
				context.client().execute(() -> ClientSkinSyncCache.update(
						payload.playerId(),
						payload.skinEnabled(),
						payload.faceModeOrdinal(),
						payload.excited()
				))
		);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientSkinSyncCache.clear());

		EntityRenderers.register(
				BuiltInClientRegistries.ENTITY_RENDERER,
				ModEntities.WEIRD_GOLEM,
				WeirdGolemRenderer::new
		);
		EntityRenderers.register(
				BuiltInClientRegistries.ENTITY_RENDERER,
				ModEntities.NERF_DART,
				NerfDartRenderer::new
		);
		EntityRenderers.register(
				BuiltInClientRegistries.ENTITY_RENDERER,
				ModEntities.HYPER_CREEPER,
				HyperCreeperRenderer::new
		);
		EntityRenderers.register(
				BuiltInClientRegistries.ENTITY_RENDERER,
				ModEntities.PRIMED_FIRE_TNT,
				TntRenderer::new
		);
		EntityRenderers.register(
				BuiltInClientRegistries.ENTITY_RENDERER,
				ModEntities.FIRE_TNT_FIREBALL,
				context -> new ThrownItemRenderer<>(context, 1.35F, true)
		);
	}
}
