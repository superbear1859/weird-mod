package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;

import weird.modid.entity.WeirdGolemEntity;

/**
 * Makes monsters treat a player piloting a Weird Golem mech as if they were the golem itself:
 * neutral mobs ignore the pilot unless provoked, while golem-hunting mobs target the Weird Golem mech.
 */
@Mixin(Mob.class)
public abstract class MobMixin {
	@ModifyVariable(method = "setTarget", at = @At("HEAD"), argsOnly = true)
	private LivingEntity weirdMod$treatMechPilotAsGolem(LivingEntity target) {
		if ((Object) this instanceof Enemy
				&& target instanceof Player player
				&& player.getVehicle() instanceof WeirdGolemEntity golem
				&& golem.isAlive()) {
			Mob self = (Mob) (Object) this;
			boolean attacksGolems = self instanceof Zombie
					|| self instanceof AbstractIllager
					|| self instanceof Slime
					|| self instanceof Ravager
					|| self.getLastHurtByMob() == golem
					|| self.getLastHurtByMob() == player;
			return attacksGolems ? golem : null;
		}
		return target;
	}
}
