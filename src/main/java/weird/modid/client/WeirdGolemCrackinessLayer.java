package weird.modid.client;

import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Crackiness;

import weird.modid.WeirdMod;

/**
 * Renders Iron-Golem-style progressive crack overlays on The Weird Golem as it takes damage.
 */
public class WeirdGolemCrackinessLayer extends RenderLayer<WeirdGolemRenderState, WeirdGolemModel> {
	private static final Map<Crackiness.Level, Identifier> TEXTURES = Map.of(
			Crackiness.Level.LOW, WeirdMod.id("textures/entity/weird_golem/weird_golem_crackiness_low.png"),
			Crackiness.Level.MEDIUM, WeirdMod.id("textures/entity/weird_golem/weird_golem_crackiness_medium.png"),
			Crackiness.Level.HIGH, WeirdMod.id("textures/entity/weird_golem/weird_golem_crackiness_high.png")
	);

	public WeirdGolemCrackinessLayer(RenderLayerParent<WeirdGolemRenderState, WeirdGolemModel> parent) {
		super(parent);
	}

	@Override
	public void submit(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			WeirdGolemRenderState state,
			float yRot,
			float xRot
	) {
		if (state.isInvisible) {
			return;
		}
		Crackiness.Level level = state.crackiness;
		if (level == Crackiness.Level.NONE) {
			return;
		}
		Identifier texture = TEXTURES.get(level);
		if (texture != null) {
			renderColoredCutoutModel(
					this.getParentModel(),
					texture,
					poseStack,
					submitNodeCollector,
					packedLight,
					state,
					-1,
					1
			);
		}
	}
}
