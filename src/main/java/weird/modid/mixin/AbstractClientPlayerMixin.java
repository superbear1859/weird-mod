package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import weird.modid.SkinConfig;
import weird.modid.WeirdMod;

/**
 * Applies The Weird Guy comic character skin to the local player when enabled.
 */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
	private static final ClientAsset.Texture WEIRD_GUY_TEXTURE =
			new ClientAsset.ResourceTexture(WeirdMod.id("entity/player/weird_guy"));

	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void weirdMod$useWeirdGuySkin(CallbackInfoReturnable<PlayerSkin> cir) {
		if (!SkinConfig.isWeirdGuySkinEnabled()) {
			return;
		}
		if (!((Object) this instanceof LocalPlayer)) {
			return;
		}
		PlayerSkin original = cir.getReturnValue();
		cir.setReturnValue(new PlayerSkin(
				WEIRD_GUY_TEXTURE,
				original != null ? original.cape() : null,
				original != null ? original.elytra() : null,
				PlayerModelType.SLIM,
				true
		));
	}
}
