package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;

import weird.modid.entity.WeirdGolemEntity;
import weird.modid.network.WeirdGolemFirePayload;

/**
 * Intercepts middle-click (tap or hold) while piloting a Weird Golem mech so it fires
 * continuous infinite Copper-Bulb beams instead of picking blocks.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Shadow
	public LocalPlayer player;
	@Shadow
	public Options options;
	@Shadow
	public ClientLevel level;

	@Unique
	private long weirdMod$lastFireTick = -1L;

	@Unique
	private void weirdMod$tryFireLaser() {
		if (this.player == null || this.level == null || !(this.player.getVehicle() instanceof WeirdGolemEntity)) {
			return;
		}
		long tick = this.level.getGameTime();
		if (tick != this.weirdMod$lastFireTick) {
			this.weirdMod$lastFireTick = tick;
			ClientPlayNetworking.send(WeirdGolemFirePayload.INSTANCE);
		}
	}

	@Inject(method = "pickBlockOrEntity", at = @At("HEAD"), cancellable = true)
	private void weirdMod$fireMechLaserOnMiddleClick(CallbackInfo ci) {
		if (this.player != null && this.player.getVehicle() instanceof WeirdGolemEntity) {
			weirdMod$tryFireLaser();
			ci.cancel();
		}
	}

	@Inject(method = "handleKeybinds", at = @At("TAIL"))
	private void weirdMod$holdMiddleClickForInfiniteBeams(CallbackInfo ci) {
		if (this.options.keyPickItem.isDown()) {
			weirdMod$tryFireLaser();
		}
	}
}
