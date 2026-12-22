package weird.modid.block;

import eu.pb4.polymer.blocks.api.BlockModelType;
import eu.pb4.polymer.blocks.api.PolymerBlockModel;
import eu.pb4.polymer.blocks.api.PolymerBlockResourceUtils;
import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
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
import weird.modid.WeirdMod;
import weird.modid.entity.PrimedFireTntEntity;
import weird.modid.item.ModItems;
import weird.modid.polymer.WeirdModPolymer;

/**
 * Explosive Fire TNT block crafted from Fiery Gunpowder that erupts into a blazing fireball storm.
 */
public class FireTntBlock extends Block implements PolymerTexturedBlock {
	private final BlockState polymerBlockState;

	public FireTntBlock(Properties properties) {
		super(properties);
		BlockState requested = PolymerBlockResourceUtils.requestBlock(
				BlockModelType.FULL_BLOCK,
				PolymerBlockModel.of(WeirdMod.id("block/fire_tnt"))
		);
		this.polymerBlockState = requested != null ? requested : Blocks.TNT.defaultBlockState();
	}

	public BlockState getPolymerDisplayState() {
		return this.polymerBlockState;
	}

	@Override
	public boolean canSyncRawToClient(PacketContext context) {
		return WeirdModPolymer.hasModdedClient(context);
	}

	@Override
	public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
		if (WeirdModPolymer.hasModdedClient(context)) {
			return state;
		}
		return this.polymerBlockState;
	}

	@Override
	public BlockState getPolymerBreakEventBlockState(BlockState state, PacketContext context) {
		if (WeirdModPolymer.hasModdedClient(context)) {
			return state;
		}
		return Blocks.TNT.defaultBlockState();
	}

	@Override
	public boolean forceLightUpdates(BlockState state) {
		return true;
	}

	@Override
	public boolean isPolymerBlockInteraction(
			BlockState state,
			ServerPlayer player,
			InteractionHand hand,
			ItemStack stack,
			ServerLevel world,
			BlockHitResult blockHitResult,
			InteractionResult actionResult
	) {
		return !WeirdModPolymer.hasModdedClient(player);
	}

	public static PrimedFireTntEntity prime(Level level, BlockPos pos, LivingEntity igniter) {
		if (!level.isClientSide()) {
			PrimedFireTntEntity primed = new PrimedFireTntEntity(
					level,
					pos.getX() + 0.5,
					pos.getY(),
					pos.getZ() + 0.5,
					igniter
			);
			level.addFreshEntity(primed);
			primed.ensurePolymerVisuals();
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
			return primed;
		}
		return null;
	}

	private static boolean hasAdjacentFireOrLava(Level level, BlockPos pos) {
		for (Direction dir : Direction.values()) {
			BlockPos neighbor = pos.relative(dir);
			BlockState neighborState = level.getBlockState(neighbor);
			if (neighborState.is(Blocks.FIRE)
					|| neighborState.is(Blocks.SOUL_FIRE)
					|| level.getFluidState(neighbor).is(FluidTags.LAVA)) {
				return true;
			}
		}
		return false;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!oldState.is(state.getBlock()) && (level.hasNeighborSignal(pos) || hasAdjacentFireOrLava(level, pos))) {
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
		if (level.hasNeighborSignal(pos) || hasAdjacentFireOrLava(level, pos)) {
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
		primed.ensurePolymerVisuals();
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
		if (stack.is(Items.FLINT_AND_STEEL)
				|| stack.is(Items.FIRE_CHARGE)
				|| stack.is(ModItems.BLAZE_GAUNTLETS)) {
			prime(level, pos, player);
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
			if (!player.level().isClientSide()) {
				if (stack.is(Items.FLINT_AND_STEEL)) {
					stack.hurtAndBreak(1, player, hand);
				} else if (stack.is(Items.FIRE_CHARGE)) {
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
