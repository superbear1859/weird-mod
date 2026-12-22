package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;

/**
 * Exposes vanilla ThrowableItemProjectile item stack data key so Nerf Foam Darts render
 * with the custom blue-and-orange Nerf Dart texture on vanilla clients instead of wooden arrows.
 */
@Mixin(ThrowableItemProjectile.class)
public interface ThrowableItemProjectileAccessor {
	@Accessor("DATA_ITEM_STACK")
	static EntityDataAccessor<ItemStack> weirdMod$getDataItemStack() {
		throw new AssertionError();
	}
}
