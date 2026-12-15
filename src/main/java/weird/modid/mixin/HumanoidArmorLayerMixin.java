package weird.modid.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import weird.modid.SkinConfig;
import weird.modid.client.WeirdGuyRenderHelper;
import weird.modid.item.InvisibleArmorHelper;

/**
 * Fits armor pieces onto The Weird Guy's custom 3D model, or hides armor while keeping protection.
 */
@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin<
		S extends HumanoidRenderState,
		M extends HumanoidModel<S>,
		A extends HumanoidModel<S>> {
	@Inject(
			method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
			at = @At("HEAD"),
			cancellable = true
	)
	private void weirdMod$maybeHideArmor(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			S state,
			float yRot,
			float xRot,
			CallbackInfo ci
	) {
		if (state instanceof AvatarRenderState avatarState
				&& WeirdGuyRenderHelper.isWeirdGuy(avatarState)
				&& SkinConfig.getArmorMode() == SkinConfig.ArmorMode.HIDDEN) {
			ci.cancel();
		}
	}

	@Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true)
	private void weirdMod$hideCloakedArmorPiece(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			ItemStack itemStack,
			EquipmentSlot slot,
			int packedLight,
			S state,
			CallbackInfo ci
	) {
		if (InvisibleArmorHelper.isArmorHidden(itemStack)) {
			ci.cancel();
		}
	}

	@SuppressWarnings("unchecked")
	@Inject(method = "getArmorModel", at = @At("RETURN"), cancellable = true)
	private void weirdMod$useWeirdGuyArmorModel(
			S state,
			EquipmentSlot slot,
			CallbackInfoReturnable<A> cir
	) {
		if (state instanceof AvatarRenderState avatarState && WeirdGuyRenderHelper.isWeirdGuy(avatarState)) {
			cir.setReturnValue((A) WeirdGuyRenderHelper.getArmorModel(slot));
		}
	}
}
