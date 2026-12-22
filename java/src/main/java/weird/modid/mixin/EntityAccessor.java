package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Entity;

/**
 * Exposes {@code Entity.DATA_SHARED_FLAGS_ID} so custom Polymer mobs can hide their
 * underlying vanilla disguise mesh while rendering full custom 3D display models.
 */
@Mixin(Entity.class)
public interface EntityAccessor {
	@Accessor("DATA_SHARED_FLAGS_ID")
	static EntityDataAccessor<Byte> weirdMod$getDataSharedFlagsId() {
		throw new AssertionError();
	}
}
