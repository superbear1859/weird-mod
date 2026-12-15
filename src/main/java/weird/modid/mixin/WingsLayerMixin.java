package weird.modid.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

import weird.modid.item.InvisibleArmorHelper;

/**
 * Hides Glass-Cloaked Elytras when toggled invisible while preserving glide functionality.
 */
@Mixin(WingsLayer.class)
public abstract class WingsLayerMixin<S extends HumanoidRenderState, M extends EntityModel<S>> {
	@Inject(
			method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
			at = @At("HEAD"),
			cancellable = true
	)
	private void weirdMod$hideCloakedElytra(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			S state,
			float yRot,
			float xRot,
			CallbackInfo ci
	) {
		if (InvisibleArmorHelper.isArmorHidden(state.chestEquipment)) {
			ci.cancel();
		}
	}
}
