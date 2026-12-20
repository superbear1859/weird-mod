package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.player.LocalPlayer;

import weird.modid.client.JetpackClientController;

/**
 * Runs ultra-speed Jetpack flight physics and input syncing on each local player tick.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
	@Inject(method = "aiStep", at = @At("TAIL"))
	private void weirdMod$tickJetpack(CallbackInfo ci) {
		JetpackClientController.tick((LocalPlayer) (Object) this);
	}
}
