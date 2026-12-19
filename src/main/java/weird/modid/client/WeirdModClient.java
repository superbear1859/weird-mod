package weird.modid.client;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.entity.EntityRenderers;

import weird.modid.entity.ModEntities;

/**
 * Registers client-only renderers for custom Weird Mod entities.
 */
public class WeirdModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRenderers.register(ModEntities.WEIRD_GOLEM, WeirdGolemRenderer::new);
		EntityRenderers.register(ModEntities.NERF_DART, NerfDartRenderer::new);
		EntityRenderers.register(ModEntities.HYPER_CREEPER, HyperCreeperRenderer::new);
	}
}
