package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;

import weird.modid.entity.WeirdGolemEntity;
import weird.modid.network.WeirdGolemFirePayload;
import weird.modid.network.WeirdGolemPunchPayload;

/**
 * Intercepts middle-click (tap or hold) and empty-hand left-click while piloting a Weird Golem mech
 * so the mech fires infinite Copper-Bulb beams and throws giant copper-arm punches instead of the pilot's hand swinging.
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
	private long weirdMod$lastPunchTick = -1L;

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

	@Unique
	private boolean weirdMod$isEmptyHandInMech() {
		return this.player != null
				&& !this.player.isSpectator()
				&& this.player.getMainHandItem().isEmpty()
				&& this.player.getVehicle() instanceof WeirdGolemEntity;
	}

	@Unique
	private void weirdMod$tryMechPunch() {
		if (this.level == null || !weirdMod$isEmptyHandInMech()) {
			return;
		}
		long tick = this.level.getGameTime();
		if (tick != this.weirdMod$lastPunchTick) {
			this.weirdMod$lastPunchTick = tick;
			ClientPlayNetworking.send(WeirdGolemPunchPayload.INSTANCE);
		}
	}

	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
	private void weirdMod$mechPunchOnStartAttack(CallbackInfoReturnable<Boolean> cir) {
		if (weirdMod$isEmptyHandInMech()) {
			weirdMod$tryMechPunch();
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
	private void weirdMod$mechPunchOnContinueAttack(boolean isAttackHeld, CallbackInfo ci) {
		if (weirdMod$isEmptyHandInMech()) {
			if (isAttackHeld) {
				weirdMod$tryMechPunch();
			}
			ci.cancel();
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
