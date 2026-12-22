package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Exposes vanilla PrimedTnt block state data key so lit Fire TNT renders with its Polymer
 * block state on vanilla clients.
 */
@Mixin(PrimedTnt.class)
public interface PrimedTntAccessor {
	@Accessor("DATA_BLOCK_STATE_ID")
	static EntityDataAccessor<BlockState> weirdMod$getDataBlockStateId() {
		throw new AssertionError();
	}
}
