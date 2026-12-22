package weird.modid.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;

/**
 * Renders fitted glowing 3D Warden Gloves onto BOTH arms in third person
 * for both standard player models (wide/slim) and The Weird Guy stick-figure model.
 */
public class WardenGlovesLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	private final boolean slim;

	public WardenGlovesLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer, boolean slim) {
		super(renderer);
		this.slim = slim;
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
		WardenGlovesRenderHelper.GauntletStyle style = WardenGlovesRenderHelper.getEquippedStyle(state);
		if (style == WardenGlovesRenderHelper.GauntletStyle.NONE) {
			return;
		}
		if (state.isInvisible && state.isInvisibleToPlayer) {
			return;
		}

		int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
		if (WeirdGuyRenderHelper.isWeirdGuy(state)) {
			WeirdGuyModel weirdGuy = WeirdGuyRenderHelper.getModel();
			weirdGuy.setupAnim(state);

			poseStack.pushPose();
			weirdGuy.translateToArm(HumanoidArm.RIGHT, poseStack);
			WardenGlovesRenderHelper.submitWeirdGuyThirdPersonGlove(
					poseStack,
					submitNodeCollector,
					packedLight,
					overlay,
					true,
					style
			);
			poseStack.popPose();

			poseStack.pushPose();
			weirdGuy.translateToArm(HumanoidArm.LEFT, poseStack);
			WardenGlovesRenderHelper.submitWeirdGuyThirdPersonGlove(
					poseStack,
					submitNodeCollector,
					packedLight,
					overlay,
					false,
					style
			);
			poseStack.popPose();
		} else {
			PlayerModel parent = this.getParentModel();

			poseStack.pushPose();
			parent.root().translateAndRotate(poseStack);
			parent.rightArm.translateAndRotate(poseStack);
			WardenGlovesRenderHelper.submitStandardGlove(
					poseStack,
					submitNodeCollector,
					packedLight,
					overlay,
					true,
					this.slim,
					style
			);
			poseStack.popPose();

			poseStack.pushPose();
			parent.root().translateAndRotate(poseStack);
			parent.leftArm.translateAndRotate(poseStack);
			WardenGlovesRenderHelper.submitStandardGlove(
					poseStack,
					submitNodeCollector,
					packedLight,
					overlay,
					false,
					this.slim,
					style
			);
			poseStack.popPose();
		}
	}
}
