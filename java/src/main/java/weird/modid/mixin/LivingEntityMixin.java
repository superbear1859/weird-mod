package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import weird.modid.item.JetpackItem;

/**
 * Grants post-impulse movement grace while wearing the Jetpack so vanilla dedicated servers
 * never rubber-band Survival pilots with "moved wrongly!" during high-speed server-driven flight.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@Inject(method = "isInPostImpulseGraceTime", at = @At("HEAD"), cancellable = true)
	private void weirdMod$allowJetpackImpulseMovement(CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof Player player && JetpackItem.isWearingJetpack(player)) {
			cir.setReturnValue(true);
		}
	}
}
