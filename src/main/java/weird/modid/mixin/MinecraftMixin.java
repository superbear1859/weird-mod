package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import weird.modid.entity.WeirdGolemEntity;
import weird.modid.network.WeirdGolemFirePayload;

/**
 * Intercepts middle-click (Pick Block) while piloting a Weird Golem mech so it fires
 * the ranged Copper-Bulb laser instead of picking blocks.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Shadow
	public LocalPlayer player;

	@Inject(method = "pickBlockOrEntity", at = @At("HEAD"), cancellable = true)
	private void weirdMod$fireMechLaserOnMiddleClick(CallbackInfo ci) {
		if (this.player != null && this.player.getVehicle() instanceof WeirdGolemEntity) {
			ClientPlayNetworking.send(WeirdGolemFirePayload.INSTANCE);
			ci.cancel();
		}
	}
}
