package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import weird.modid.entity.WeirdGolemEntity;
import weird.modid.item.JetpackItem;

/**
 * Routes incoming combat, projectile, and explosion damage on a Weird Golem mech pilot
 * into the armored Weird Golem hull instead of hurting the pilot directly,
 * and replaces empty-hand punches inside the mech with full Weird Golem fist damage.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
	@Inject(method = "attack", at = @At("HEAD"), cancellable = true)
	private void weirdMod$useMechPunchWhenRiding(Entity target, CallbackInfo ci) {
		Player self = (Player) (Object) this;
		if (!(self.getVehicle() instanceof WeirdGolemEntity golem) || !golem.isAlive()) {
			return;
		}
		if (target == golem) {
			if (self instanceof ServerPlayer serverPlayer && self.getMainHandItem().isEmpty()) {
				golem.performPilotHandPunch(serverPlayer, null);
			}
			ci.cancel();
		} else if (self.getMainHandItem().isEmpty()) {
			if (self instanceof ServerPlayer serverPlayer) {
				golem.performPilotHandPunch(serverPlayer, target);
			}
			ci.cancel();
		}
	}

	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void weirdMod$redirectDamageToWeirdGolemMech(
			ServerLevel level,
			DamageSource source,
			float amount,
			CallbackInfoReturnable<Boolean> cir
	) {
		Player self = (Player) (Object) this;
		if (JetpackItem.isWearingJetpack(self)
				&& (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypes.FLY_INTO_WALL))) {
			cir.setReturnValue(false);
			return;
		}
		if (self.getVehicle() instanceof WeirdGolemEntity golem
				&& golem.isAlive()
				&& !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				&& source.getEntity() != self) {
			golem.hurtServer(level, source, amount);
			cir.setReturnValue(false);
		}
	}
}
