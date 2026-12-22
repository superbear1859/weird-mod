package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.monster.Creeper;

/**
 * Exposes vanilla Creeper tracked-data keys so Hyper Creeper can map swelling, ignition,
 * and charged aura cleanly for vanilla clients via Polymer.
 */
@Mixin(Creeper.class)
public interface CreeperAccessor {
	@Accessor("DATA_SWELL_DIR")
	static EntityDataAccessor<Integer> weirdMod$getDataSwellDir() {
		throw new AssertionError();
	}

	@Accessor("DATA_IS_POWERED")
	static EntityDataAccessor<Boolean> weirdMod$getDataIsPowered() {
		throw new AssertionError();
	}

	@Accessor("DATA_IS_IGNITED")
	static EntityDataAccessor<Boolean> weirdMod$getDataIsIgnited() {
		throw new AssertionError();
	}
}
