package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.entity.LivingEntity;

import weird.modid.client.WeirdGuyRenderHelper;

/**
 * Hides the chunky vanilla player body mesh when rendering The Weird Guy so only the 3D stick-figure layer draws.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<
		T extends LivingEntity,
		S extends LivingEntityRenderState,
		M extends EntityModel<? super S>> {
	@Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
	private void weirdMod$hideVanillaModelForWeirdGuy(
			S state,
			boolean isBodyVisible,
			boolean isTranslucent,
			boolean appearsGlowing,
			CallbackInfoReturnable<RenderType> cir
	) {
		if (state instanceof AvatarRenderState avatarState && WeirdGuyRenderHelper.isWeirdGuy(avatarState)) {
			cir.setReturnValue(null);
		}
	}
}
