package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import net.minecraft.world.level.block.state.pattern.BlockPatternBuilder;

import weird.modid.entity.ModEntities;
import weird.modid.entity.WeirdGolemEntity;

/**
 * Lets players summon a Weird Golem by building an Iron Golem T-shape out of Copper Bulbs
 * with a Carved Pumpkin or Jack o'Lantern on top.
 */
@Mixin(CarvedPumpkinBlock.class)
public abstract class CarvedPumpkinBlockMixin {
	@Unique
	private BlockPattern weirdMod$weirdGolemBase;
	@Unique
	private BlockPattern weirdMod$weirdGolemFull;

	@Unique
	private BlockPattern weirdMod$getOrCreateWeirdGolemBase() {
		if (this.weirdMod$weirdGolemBase == null) {
			this.weirdMod$weirdGolemBase = BlockPatternBuilder.start()
					.aisle("~ ~", "###", "~#~")
					.where('#', BlockInWorld.hasState(state -> state.getBlock() instanceof CopperBulbBlock))
					.where('~', BlockInWorld.hasState(BlockBehaviour.BlockStateBase::isAir))
					.build();
		}
		return this.weirdMod$weirdGolemBase;
	}

	@Unique
	private BlockPattern weirdMod$getOrCreateWeirdGolemFull() {
		if (this.weirdMod$weirdGolemFull == null) {
			this.weirdMod$weirdGolemFull = BlockPatternBuilder.start()
					.aisle("~^~", "###", "~#~")
					.where('^', BlockInWorld.hasState(
							state -> state.is(Blocks.CARVED_PUMPKIN) || state.is(Blocks.JACK_O_LANTERN)
					))
					.where('#', BlockInWorld.hasState(state -> state.getBlock() instanceof CopperBulbBlock))
					.where('~', BlockInWorld.hasState(BlockBehaviour.BlockStateBase::isAir))
					.build();
		}
		return this.weirdMod$weirdGolemFull;
	}

	@Inject(method = "canSpawnGolem", at = @At("RETURN"), cancellable = true)
	private void weirdMod$allowCopperBulbGolem(LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValue() && weirdMod$getOrCreateWeirdGolemBase().find(level, pos) != null) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "trySpawnGolem", at = @At("HEAD"), cancellable = true)
	private void weirdMod$trySpawnWeirdGolem(Level level, BlockPos pos, CallbackInfo ci) {
		BlockPattern.BlockPatternMatch match = weirdMod$getOrCreateWeirdGolemFull().find(level, pos);
		if (match == null) {
			return;
		}
		WeirdGolemEntity golem = ModEntities.WEIRD_GOLEM.create(level, EntitySpawnReason.TRIGGERED);
		if (golem == null) {
			return;
		}

		CarvedPumpkinBlock.clearPatternBlocks(level, match);
		BlockPos basePos = match.getBlock(1, 2, 0).getPos();
		golem.snapTo(
				(double) basePos.getX() + 0.5,
				(double) basePos.getY() + 0.05,
				(double) basePos.getZ() + 0.5,
				0.0F,
				0.0F
		);
		level.addFreshEntity(golem);

		for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, golem.getBoundingBox().inflate(5.0))) {
			CriteriaTriggers.SUMMONED_ENTITY.trigger(player, golem);
		}

		level.playSound(null, basePos, SoundEvents.COPPER_GOLEM_SPAWN, SoundSource.BLOCKS, 1.0F, 1.0F);
		level.playSound(null, basePos, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 1.0F, 1.2F);
		if (level instanceof ServerLevel serverLevel) {
			serverLevel.sendParticles(
					ParticleTypes.ELECTRIC_SPARK,
					golem.getX(),
					golem.getY() + 1.3,
					golem.getZ(),
					30,
					0.7,
					0.8,
					0.7,
					0.12
			);
			serverLevel.sendParticles(
					ParticleTypes.HAPPY_VILLAGER,
					golem.getX(),
					golem.getY() + 1.5,
					golem.getZ(),
					20,
					0.6,
					0.7,
					0.6,
					0.05
			);
			serverLevel.sendParticles(
					ParticleTypes.TOTEM_OF_UNDYING,
					golem.getX(),
					golem.getY() + 1.3,
					golem.getZ(),
					16,
					0.5,
					0.6,
					0.5,
					0.18
			);
		}

		CarvedPumpkinBlock.updatePatternBlocks(level, match);
		ci.cancel();
	}
}
