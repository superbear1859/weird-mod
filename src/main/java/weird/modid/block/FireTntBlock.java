package weird.modid.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;

import weird.modid.WandConfig;
import weird.modid.entity.PrimedFireTntEntity;

/**
 * Explosive Fire TNT block crafted from Fiery Gunpowder that erupts into a blazing fireball storm.
 */
public class FireTntBlock extends Block {
	public FireTntBlock(Properties properties) {
		super(properties);
	}

	public static void prime(Level level, BlockPos pos, LivingEntity igniter) {
		if (!level.isClientSide()) {
			PrimedFireTntEntity primed = new PrimedFireTntEntity(
					level,
					pos.getX() + 0.5,
					pos.getY(),
					pos.getZ() + 0.5,
					igniter
			);
			level.addFreshEntity(primed);
			level.playSound(
					null,
					primed.getX(),
					primed.getY(),
					primed.getZ(),
					SoundEvents.TNT_PRIMED,
					SoundSource.BLOCKS,
					1.0F,
					1.0F
			);
			level.gameEvent(igniter, GameEvent.PRIME_FUSE, pos);
		}
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!oldState.is(state.getBlock()) && level.hasNeighborSignal(pos)) {
			prime(level, pos, null);
			level.removeBlock(pos, false);
		}
	}

	@Override
	protected void neighborChanged(
			BlockState state,
			Level level,
			BlockPos pos,
			Block block,
			Orientation orientation,
			boolean movedByPiston
	) {
		if (level.hasNeighborSignal(pos)) {
			prime(level, pos, null);
			level.removeBlock(pos, false);
		}
	}

	@Override
	public void wasExploded(ServerLevel level, BlockPos pos, Explosion explosion) {
		PrimedFireTntEntity primed = new PrimedFireTntEntity(
				level,
				pos.getX() + 0.5,
				pos.getY(),
				pos.getZ() + 0.5,
				explosion.getIndirectSourceEntity()
		);
		int base = WandConfig.getFireTntFuse();
		int shortFuse = Math.max(5, Math.min(28, base / 4)) + level.getRandom().nextInt(Math.max(1, base / 8));
		primed.setFuse(shortFuse);
		level.addFreshEntity(primed);
	}

	@Override
	protected InteractionResult useItemOn(
			ItemStack stack,
			BlockState state,
			Level level,
			BlockPos pos,
			Player player,
			InteractionHand hand,
			BlockHitResult hit
	) {
		if (stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE)) {
			prime(level, pos, player);
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
			if (!player.level().isClientSide()) {
				if (stack.is(Items.FLINT_AND_STEEL)) {
					stack.hurtAndBreak(1, player, hand);
				} else {
					stack.consume(1, player);
				}
			}
			return InteractionResult.SUCCESS;
		}
		return super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	@Override
	protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
		if (level instanceof ServerLevel && projectile.isOnFire()) {
			BlockPos pos = hit.getBlockPos();
			LivingEntity owner = projectile.getOwner() instanceof LivingEntity living ? living : null;
			prime(level, pos, owner);
			level.removeBlock(pos, false);
		}
	}

	@Override
	public boolean dropFromExplosion(Explosion explosion) {
		return false;
	}
}
