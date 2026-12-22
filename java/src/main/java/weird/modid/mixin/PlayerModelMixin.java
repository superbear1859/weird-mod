package weird.modid.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

import weird.modid.client.JetpackClientController;
import weird.modid.client.WardenGlovesRenderHelper;
import weird.modid.client.WeirdGuyRenderHelper;
import weird.modid.item.ModItems;

/**
 * Redirects held-item hand transforms to The Weird Guy's skinny stick arms,
 * aims normal player arms straight forward when holding the Nerf Gun,
 * applies the rocket-flight pose during Jetpack thrust,
 * and applies the double-handed ready/charging pose when wearing Warden Gloves.
 */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
	@Inject(
			method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V",
			at = @At("TAIL")
	)
	private void weirdMod$aimNerfGunArm(AvatarRenderState state, CallbackInfo ci) {
		if (state.isPassenger) {
			return;
		}
		HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
		if (state.rightHandItemStack.is(ModItems.NERF_GUN)) {
			model.rightArm.xRot = -1.52F + model.head.xRot;
			model.rightArm.yRot = Mth.clamp(model.head.yRot, -0.9F, 0.75F);
			model.rightArm.zRot = 0.0F;
		}
		if (state.leftHandItemStack.is(ModItems.NERF_GUN)) {
			model.leftArm.xRot = -1.52F + model.head.xRot;
			model.leftArm.yRot = Mth.clamp(model.head.yRot, -0.75F, 0.9F);
			model.leftArm.zRot = 0.0F;
		}
		JetpackClientController.applyFlightPose(state, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg);
		WardenGlovesRenderHelper.applyArmPose(state, model.head, model.rightArm, model.leftArm);
	}

	@Inject(
			method = "translateToHand(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
			at = @At("HEAD"),
			cancellable = true
	)
	private void weirdMod$translateToWeirdGuyHand(
			AvatarRenderState state,
			HumanoidArm arm,
			PoseStack poseStack,
			CallbackInfo ci
	) {
		if (WeirdGuyRenderHelper.isWeirdGuy(state)) {
			WeirdGuyRenderHelper.getModel().translateToHand(state, arm, poseStack);
			ci.cancel();
		}
	}
}
