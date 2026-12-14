package weird.modid.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;

import weird.modid.client.WeirdGuyRenderHelper;

/**
 * Redirects held-item hand transforms to The Weird Guy's skinny stick arms.
 */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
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
