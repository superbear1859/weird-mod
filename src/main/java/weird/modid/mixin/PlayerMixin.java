package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;

import weird.modid.entity.WeirdGolemEntity;

/**
 * Routes incoming combat, projectile, and explosion damage on a Weird Golem mech pilot
 * into the armored Weird Golem hull instead of hurting the pilot directly.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void weirdMod$redirectDamageToWeirdGolemMech(
			ServerLevel level,
			DamageSource source,
			float amount,
			CallbackInfoReturnable<Boolean> cir
	) {
		Player self = (Player) (Object) this;
		if (self.getVehicle() instanceof WeirdGolemEntity golem
				&& golem.isAlive()
				&& !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				&& source.getEntity() != self) {
			golem.hurtServer(level, source, amount);
			cir.setReturnValue(false);
		}
	}
}
