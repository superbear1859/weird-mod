package weird.modid.client;

import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.resources.Identifier;

import weird.modid.WeirdMod;
import weird.modid.entity.NerfDartEntity;

/**
 * Renders 3D Blue-and-Orange Nerf Foam Dart projectiles using ArrowModel.
 */
public class NerfDartRenderer extends ArrowRenderer<NerfDartEntity, ArrowRenderState> {
	private static final Identifier TEXTURE = WeirdMod.id("textures/entity/projectiles/nerf_dart.png");

	public NerfDartRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected Identifier getTextureLocation(ArrowRenderState state) {
		return TEXTURE;
	}

	@Override
	public ArrowRenderState createRenderState() {
		return new ArrowRenderState();
	}
}
