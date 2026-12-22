package weird.modid.client;

import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

import weird.modid.WeirdMod;

/**
 * Emissive fiery glow layer for Hyper Creeper's eyes, chest magma cracks, sword blade, and shield crest.
 */
public class HyperCreeperGlowLayer extends EyesLayer<HyperCreeperRenderState, HyperCreeperModel> {
	private static final RenderType GLOW = RenderTypes.eyes(
			WeirdMod.id("textures/entity/hyper_creeper/hyper_creeper_glow.png")
	);

	public HyperCreeperGlowLayer(RenderLayerParent<HyperCreeperRenderState, HyperCreeperModel> parent) {
		super(parent);
	}

	@Override
	public RenderType renderType() {
		return GLOW;
	}
}
