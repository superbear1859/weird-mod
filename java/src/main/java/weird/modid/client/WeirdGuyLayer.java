package weird.modid.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * Renders the 3D skinny stick-figure Weird Guy model in place of the vanilla player mesh.
 */
public class WeirdGuyLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public WeirdGuyLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
		super(renderer);
	}

	@Override
	public void submit(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			AvatarRenderState state,
			float yRot,
			float xRot
	) {
		if (!WeirdGuyRenderHelper.isWeirdGuy(state)) {
			return;
		}
		if (state.isInvisible && state.isInvisibleToPlayer) {
			return;
		}

		Identifier texture = state.skin.body().texturePath();
		RenderType renderType = state.isInvisible
				? RenderTypes.entityTranslucent(texture)
				: RenderTypes.entityCutout(texture);
		int color = state.isInvisible ? 0x26FFFFFF : -1;
		int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);

		submitNodeCollector.submitModel(
				WeirdGuyRenderHelper.getModel(),
				state,
				poseStack,
				renderType,
				packedLight,
				overlay,
				color,
				null,
				state.outlineColor
		);
	}
}
