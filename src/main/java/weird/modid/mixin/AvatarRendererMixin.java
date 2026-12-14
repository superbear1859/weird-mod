package weird.modid.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;

import weird.modid.client.WeirdGuyLayer;
import weird.modid.client.WeirdGuyRenderHelper;

/**
 * Registers the 3D stick-figure render layer and swaps first-person arms for skinny stick arms.
 */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin<AvatarlikeEntity extends Avatar & ClientAvatarEntity>
		extends LivingEntityRenderer<AvatarlikeEntity, AvatarRenderState, PlayerModel> {
	protected AvatarRendererMixin(EntityRendererProvider.Context context, PlayerModel model, float shadowRadius) {
		super(context, model, shadowRadius);
	}

	@Inject(method = "<init>", at = @At("RETURN"))
	private void weirdMod$addWeirdGuyLayer(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
		this.addLayer(new WeirdGuyLayer(this));
	}

	@Inject(method = "renderRightHand", at = @At("HEAD"), cancellable = true)
	private void weirdMod$renderRightStickHand(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			Identifier skinTexture,
			boolean isSleeveVisible,
			CallbackInfo ci
	) {
		if (trySubmitStickHand(poseStack, submitNodeCollector, packedLight, skinTexture, true)) {
			ci.cancel();
		}
	}

	@Inject(method = "renderLeftHand", at = @At("HEAD"), cancellable = true)
	private void weirdMod$renderLeftStickHand(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			Identifier skinTexture,
			boolean isSleeveVisible,
			CallbackInfo ci
	) {
		if (trySubmitStickHand(poseStack, submitNodeCollector, packedLight, skinTexture, false)) {
			ci.cancel();
		}
	}

	private static boolean trySubmitStickHand(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			Identifier skinTexture,
			boolean right
	) {
		if (!WeirdGuyRenderHelper.isWeirdGuyTexture(skinTexture)) {
			return false;
		}
		ModelPart arm = right
				? WeirdGuyRenderHelper.getFirstPersonRightArm()
				: WeirdGuyRenderHelper.getFirstPersonLeftArm();
		submitNodeCollector.submitModelPart(
				arm,
				poseStack,
				RenderTypes.entityCutout(skinTexture),
				packedLight,
				OverlayTexture.NO_OVERLAY,
				null
		);
		return true;
	}
}
