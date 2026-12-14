package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import weird.modid.SkinConfig;
import weird.modid.client.WeirdGuyRenderHelper;

/**
 * Applies The Weird Guy character skin (animated between happy and shocked faces) to the local player.
 */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void weirdMod$useWeirdGuySkin(CallbackInfoReturnable<PlayerSkin> cir) {
		if (!SkinConfig.isWeirdGuySkinEnabled()) {
			return;
		}
		if (!((Object) this instanceof LocalPlayer localPlayer)) {
			return;
		}
		PlayerSkin original = cir.getReturnValue();
		cir.setReturnValue(new PlayerSkin(
				WeirdGuyRenderHelper.getTextureForPlayer(localPlayer),
				original != null ? original.cape() : null,
				original != null ? original.elytra() : null,
				PlayerModelType.SLIM,
				true
		));
	}
}
