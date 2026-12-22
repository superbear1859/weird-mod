package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.network.syncher.SynchedEntityData;

/**
 * Exposes {@code SynchedEntityData.itemsById} so the automated Polymer selftest can inspect
 * every tracked data entry produced by custom entities and validate it against vanilla schemas.
 */
@Mixin(SynchedEntityData.class)
public interface SynchedEntityDataAccessor {
	@Accessor("itemsById")
	SynchedEntityData.DataItem<?>[] weirdMod$getItemsById();
}
