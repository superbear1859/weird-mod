package weird.modid.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

import weird.modid.client.WardenGlovesRenderHelper;

/**
 * Hides the flat 2D gauntlet sprite in third person because Warden Gloves and Blaze Gauntlets are worn on both hands.
 */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {
	@Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
	private void weirdMod$hideWardenGlovesItem(
			ArmedEntityRenderState state,
			ItemStackRenderState itemState,
			ItemStack itemStack,
			HumanoidArm arm,
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			CallbackInfo ci
	) {
		if (WardenGlovesRenderHelper.isAnyGauntlet(itemStack)) {
			ci.cancel();
		}
	}
}
