package weird.modid.entity;

import java.util.EnumSet;
import java.util.List;

import eu.pb4.polymer.core.api.entity.PolymerEntity;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import weird.modid.WandConfig;
import weird.modid.mixin.CreeperAccessor;
import weird.modid.mixin.EntityAccessor;
import weird.modid.polymer.HyperCreeperPolymerVisuals;
import weird.modid.polymer.WeirdModPolymer;

/**
 * Orange-red Hyper Creeper whose front two legs retract into its body and pop out as arms
 * wielding a fiery sword and shield, charging up across 2 hits and exploding on the 3rd hit!
 */
public class HyperCreeperEntity extends Monster implements PolymerEntity {
	private static final double BASE_SPEED = 0.34;
	private static final int TRANSFORM_DELAY_TICKS = 24;
	private static final int TRANSFORM_DURATION_TICKS = 36;
	private static final int MAX_SWING_TICKS = 14;
	private static final int MAX_SWELL = 30;

	private static final EntityDataAccessor<Boolean> DATA_ARMS_OUT =
			SynchedEntityData.defineId(HyperCreeperEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_BLOCKING =
			SynchedEntityData.defineId(HyperCreeperEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> DATA_SWING_COUNTER =
			SynchedEntityData.defineId(HyperCreeperEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DATA_SWELL_DIR =
			SynchedEntityData.defineId(HyperCreeperEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> DATA_IGNITED =
			SynchedEntityData.defineId(HyperCreeperEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> DATA_CHARGE_HITS =
			SynchedEntityData.defineId(HyperCreeperEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> DATA_CHARGED =
			SynchedEntityData.defineId(HyperCreeperEntity.class, EntityDataSerializers.BOOLEAN);

	private EntityAttachment polymerAttachment;
	private int spawnAgeTicks;
	private boolean hasInitialTransformed;
	private int stanceSwitchCooldown = 140;
	private int swingCounter;
	private int lastSeenSwingCounter;
	private int prevClientSwingTicks;
	private int clientSwingTicks;
	private int blockDurationTicks;
	private int blockCooldownTicks;
	private int oldSwell;
	private int swell;
	private boolean exploded;

	private float prevTransformProgress;
	private float transformProgress;
	private float prevBlockProgress;
	private float blockProgress;
	private float prevSwimProgress;
	private float swimProgress;

	public HyperCreeperEntity(EntityType<? extends HyperCreeperEntity> entityType, Level level) {
		super(entityType, level);
		this.setPathfindingMalus(PathType.LAVA, 0.0F);
		this.setPathfindingMalus(PathType.FIRE, 0.0F);
		this.setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 0.0F);
	}

	@Override
	public EntityType<?> getPolymerEntityType(PacketContext context) {
		return WeirdModPolymer.hasModdedClient(context) ? this.getType() : EntityTypes.CREEPER;
	}

	@Override
	public void modifyRawTrackedData(
			List<SynchedEntityData.DataValue<?>> data,
			ServerPlayer player,
			boolean initial
	) {
		if (WeirdModPolymer.hasModdedClient(player)) {
			return;
		}
		boolean hasSwell = initial;
		boolean hasPowered = initial;
		boolean hasIgnited = initial;
		EntityDataAccessor<Byte> flagsKey = EntityAccessor.weirdMod$getDataSharedFlagsId();
		boolean sawFlags = false;
		for (int i = data.size() - 1; i >= 0; i--) {
			SynchedEntityData.DataValue<?> entry = data.get(i);
			int id = entry.id();
			if (id == flagsKey.id() && entry.value() instanceof Byte flags) {
				data.set(i, SynchedEntityData.DataValue.create(flagsKey, (byte) (flags | 0x20)));
				sawFlags = true;
			} else if (id == DATA_SWELL_DIR.id()) {
				hasSwell = true;
				data.remove(i);
			} else if (id == DATA_CHARGED.id()) {
				hasPowered = true;
				data.remove(i);
			} else if (id == DATA_IGNITED.id()) {
				hasIgnited = true;
				data.remove(i);
			} else if (id == DATA_ARMS_OUT.id()
					|| id == DATA_BLOCKING.id()
					|| id == DATA_SWING_COUNTER.id()
					|| id == DATA_CHARGE_HITS.id()) {
				data.remove(i);
			}
		}
		if (initial && !sawFlags) {
			byte flags = this.entityData.get(flagsKey);
			data.add(SynchedEntityData.DataValue.create(flagsKey, (byte) (flags | 0x20)));
		}
		if (hasSwell) {
			data.add(SynchedEntityData.DataValue.create(CreeperAccessor.weirdMod$getDataSwellDir(), this.getSwellDir()));
		}
		if (hasPowered) {
			data.add(SynchedEntityData.DataValue.create(CreeperAccessor.weirdMod$getDataIsPowered(), this.isCharged()));
		}
		if (hasIgnited) {
			data.add(SynchedEntityData.DataValue.create(CreeperAccessor.weirdMod$getDataIsIgnited(), this.isIgnited()));
		}
	}

	@Override
	public boolean isPolymerEntityInteraction(
			ServerPlayer player,
			InteractionHand hand,
			ItemStack stack,
			ServerLevel world,
			InteractionResult actionResult
	) {
		return !WeirdModPolymer.hasModdedClient(player);
	}

	@Override
	public void remove(RemovalReason reason) {
		if (this.polymerAttachment != null) {
			this.polymerAttachment.destroy();
			this.polymerAttachment = null;
		}
		super.remove(reason);
	}

	public static boolean checkHyperCreeperSpawnRules(
			EntityType<HyperCreeperEntity> entityType,
			ServerLevelAccessor level,
			EntitySpawnReason spawnReason,
			BlockPos pos,
			RandomSource random
	) {
		if (level.getDifficulty() == Difficulty.PEACEFUL) {
			return false;
		}
		if (level.getFluidState(pos).is(FluidTags.LAVA)) {
			BlockPos.MutableBlockPos cursor = pos.mutable();
			do {
				cursor.move(Direction.UP);
			} while (level.getFluidState(cursor).is(FluidTags.LAVA));
			return level.getBlockState(cursor).isAir() && level.getBlockState(cursor.above()).isAir();
		}
		return Mob.checkMobSpawnRules(entityType, level, spawnReason, pos, random);
	}

	@Override
	public boolean checkSpawnObstruction(LevelReader level) {
		return level.isUnobstructed(this);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, WandConfig.DEFAULT_HYPER_HEALTH)
				.add(Attributes.MOVEMENT_SPEED, BASE_SPEED)
				.add(Attributes.ATTACK_DAMAGE, WandConfig.DEFAULT_HYPER_DAMAGE)
				.add(Attributes.FOLLOW_RANGE, 32.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.25);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_ARMS_OUT, false);
		builder.define(DATA_BLOCKING, false);
		builder.define(DATA_SWING_COUNTER, 0);
		builder.define(DATA_SWELL_DIR, -1);
		builder.define(DATA_IGNITED, false);
		builder.define(DATA_CHARGE_HITS, 0);
		builder.define(DATA_CHARGED, false);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this) {
			@Override
			public boolean canUse() {
				return HyperCreeperEntity.this.isInWater()
						&& HyperCreeperEntity.this.getFluidHeight(FluidTags.WATER)
						> HyperCreeperEntity.this.getFluidJumpThreshold();
			}
		});
		this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15, true));
		this.goalSelector.addGoal(2, new SwimInLavaGoal(this));
		this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.8));
		this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 10.0F));
		this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
		this.targetSelector.addGoal(2, new HurtByTargetGoal(this));
	}

	public boolean isArmsOut() {
		return this.entityData.get(DATA_ARMS_OUT);
	}

	private void setArmsOut(boolean armsOut) {
		this.entityData.set(DATA_ARMS_OUT, armsOut);
	}

	public boolean isBlocking() {
		return this.entityData.get(DATA_BLOCKING);
	}

	private void setBlocking(boolean blocking) {
		this.entityData.set(DATA_BLOCKING, blocking);
	}

	public int getSwingCounter() {
		return this.entityData.get(DATA_SWING_COUNTER);
	}

	public int getSwellDir() {
		return this.entityData.get(DATA_SWELL_DIR);
	}

	private void setSwellDir(int dir) {
		this.entityData.set(DATA_SWELL_DIR, dir);
	}

	public boolean isIgnited() {
		return this.entityData.get(DATA_IGNITED);
	}

	public void setIgnited(boolean ignited) {
		this.entityData.set(DATA_IGNITED, ignited);
	}

	public int getChargeHits() {
		return this.entityData.get(DATA_CHARGE_HITS);
	}

	private void setChargeHits(int hits) {
		this.entityData.set(DATA_CHARGE_HITS, hits);
	}

	public boolean isCharged() {
		return this.entityData.get(DATA_CHARGED);
	}

	private void setCharged(boolean charged) {
		this.entityData.set(DATA_CHARGED, charged);
	}

	public float getTransformProgress(float partialTick) {
		return Mth.lerp(partialTick, this.prevTransformProgress, this.transformProgress);
	}

	public float getBlockProgress(float partialTick) {
		return Mth.lerp(partialTick, this.prevBlockProgress, this.blockProgress);
	}

	public float getSwimProgress(float partialTick) {
		return Mth.lerp(partialTick, this.prevSwimProgress, this.swimProgress);
	}

	public float getSwelling(float partialTick) {
		return Mth.lerp(partialTick, (float) this.oldSwell, (float) this.swell) / (MAX_SWELL - 2.0F);
	}

	public float getSwingProgress(float partialTick) {
		if (this.prevClientSwingTicks <= 0 && this.clientSwingTicks <= 0) {
			return 0.0F;
		}
		float remaining = Mth.lerp(partialTick, (float) this.prevClientSwingTicks, (float) this.clientSwingTicks);
		return Math.clamp(1.0F - (remaining / (float) MAX_SWING_TICKS), 0.0F, 1.0F);
	}

	@Override
	public void tick() {
		if (this.tickCount <= 1 && this.isArmsOut()) {
			this.prevTransformProgress = 1.0F;
			this.transformProgress = 1.0F;
		} else {
			this.prevTransformProgress = this.transformProgress;
			float targetTransform = this.isArmsOut() ? 1.0F : 0.0F;
			float step = 1.0F / (float) TRANSFORM_DURATION_TICKS;
			if (this.transformProgress < targetTransform) {
				this.transformProgress = Math.min(targetTransform, this.transformProgress + step);
			} else if (this.transformProgress > targetTransform) {
				this.transformProgress = Math.max(targetTransform, this.transformProgress - step);
			}
		}

		this.prevBlockProgress = this.blockProgress;
		float targetBlock = this.isBlocking() ? 1.0F : 0.0F;
		if (this.blockProgress < targetBlock) {
			this.blockProgress = Math.min(targetBlock, this.blockProgress + 0.12F);
		} else if (this.blockProgress > targetBlock) {
			this.blockProgress = Math.max(targetBlock, this.blockProgress - 0.12F);
		}

		this.prevSwimProgress = this.swimProgress;
		float targetSwim = this.isInLava() ? 1.0F : 0.0F;
		if (this.swimProgress < targetSwim) {
			this.swimProgress = Math.min(targetSwim, this.swimProgress + 0.14F);
		} else if (this.swimProgress > targetSwim) {
			this.swimProgress = Math.max(targetSwim, this.swimProgress - 0.14F);
		}

		int seenCounter = this.entityData.get(DATA_SWING_COUNTER);
		if (seenCounter != this.lastSeenSwingCounter) {
			this.lastSeenSwingCounter = seenCounter;
			this.prevClientSwingTicks = MAX_SWING_TICKS;
			this.clientSwingTicks = MAX_SWING_TICKS;
		} else {
			this.prevClientSwingTicks = this.clientSwingTicks;
			if (this.clientSwingTicks > 0) {
				this.clientSwingTicks--;
			}
		}

		if (this.level() instanceof ServerLevel serverLevel) {
			if (this.polymerAttachment == null && !this.isRemoved() && this.isAlive()) {
				this.polymerAttachment = EntityAttachment.ofTicking(new HyperCreeperPolymerVisuals(this), this);
			}
			syncLiveAttributes();

			float prevT = this.prevTransformProgress;
			float curT = this.transformProgress;
			if (prevT < 0.05F && curT >= 0.05F) {
				this.playSound(SoundEvents.PISTON_CONTRACT, 0.9F, 1.15F);
				serverLevel.sendParticles(
						ParticleTypes.SMALL_FLAME,
						this.getX(),
						this.getY() + 0.25,
						this.getZ(),
						6,
						0.3,
						0.12,
						0.3,
						0.03
				);
			}
			if (prevT < 0.36F && curT >= 0.36F) {
				this.playSound(SoundEvents.PISTON_EXTEND, 1.0F, 1.2F);
				serverLevel.sendParticles(
						ParticleTypes.SMALL_FLAME,
						this.getX(),
						this.getY() + 1.05,
						this.getZ(),
						6,
						0.45,
						0.12,
						0.45,
						0.03
				);
			}
			if (prevT < 0.68F && curT >= 0.68F) {
				this.playSound(SoundEvents.FIRECHARGE_USE, 0.7F, 1.4F);
				serverLevel.sendParticles(
						ParticleTypes.FLAME,
						this.getX(),
						this.getY() + 0.95,
						this.getZ(),
						8,
						0.55,
						0.18,
						0.55,
						0.04
				);
			}
			if (prevT > 0.65F && curT <= 0.65F) {
				this.playSound(SoundEvents.PISTON_CONTRACT, 0.75F, 1.2F);
				serverLevel.sendParticles(
						ParticleTypes.SMALL_FLAME,
						this.getX(),
						this.getY() + 1.05,
						this.getZ(),
						6,
						0.45,
						0.12,
						0.45,
						0.03
				);
			}
			if (prevT > 0.25F && curT <= 0.25F) {
				this.playSound(SoundEvents.PISTON_EXTEND, 0.8F, 0.95F);
				serverLevel.sendParticles(
						ParticleTypes.SMALL_FLAME,
						this.getX(),
						this.getY() + 0.25,
						this.getZ(),
						6,
						0.3,
						0.12,
						0.3,
						0.03
				);
			}

			if (curT > 0.01F && curT < 0.99F) {
				this.getNavigation().stop();
				Player nearest = this.level().getNearestPlayer(this, 12.0);
				if (nearest != null) {
					this.getLookControl().setLookAt(nearest, 30.0F, 30.0F);
				}
			}

			LivingEntity target = this.getTarget();
			if (!this.hasInitialTransformed) {
				if (!this.isArmsOut()) {
					this.spawnAgeTicks++;
					boolean shouldAutoTransform = (target != null && target.isAlive())
							|| this.spawnAgeTicks >= TRANSFORM_DELAY_TICKS;
					if (shouldAutoTransform) {
						this.setArmsOut(true);
						this.hasInitialTransformed = true;
						this.stanceSwitchCooldown = 140 + this.random.nextInt(120);
					}
				}
			} else if ((curT <= 0.01F || curT >= 0.99F) && !this.isIgnited()) {
				if (this.stanceSwitchCooldown > 0) {
					this.stanceSwitchCooldown--;
				}
				if (target != null && target.isAlive()) {
					double distSqr = this.distanceToSqr(target);
					if (!this.isArmsOut() && (this.isCharged() || distSqr <= 5.5 * 5.5)) {
						this.setArmsOut(true);
						this.stanceSwitchCooldown = 140 + this.random.nextInt(100);
					} else if (this.isArmsOut()
							&& !this.isCharged()
							&& distSqr >= 8.5 * 8.5
							&& this.stanceSwitchCooldown <= 0) {
						this.setArmsOut(false);
						this.stanceSwitchCooldown = 120 + this.random.nextInt(80);
					}
				} else if (!this.isCharged() && this.stanceSwitchCooldown <= 0) {
					boolean nextArms = !this.isArmsOut();
					this.setArmsOut(nextArms);
					this.stanceSwitchCooldown = nextArms
							? (140 + this.random.nextInt(140))
							: (100 + this.random.nextInt(100));
				}
			}

			if (!this.isCharged() && this.getChargeHits() >= WandConfig.getHyperChargeHits()) {
				this.setCharged(true);
			}

			boolean shouldSwell = this.isIgnited();
			int desiredSwellDir = shouldSwell ? 1 : -1;
			if (this.getSwellDir() <= 0 && desiredSwellDir == 1) {
				this.setBlocking(false);
				this.playSound(SoundEvents.CREEPER_PRIMED, 1.0F, 0.55F);
			}
			this.setSwellDir(desiredSwellDir);

			if (this.isArmsOut() && this.tickCount % 4 == 0) {
				serverLevel.sendParticles(
						ParticleTypes.SMALL_FLAME,
						this.getX(),
						this.getY() + 1.1,
						this.getZ(),
						1,
						0.35,
						0.25,
						0.35,
						0.02
				);
			}
			if (this.isInLava()) {
				Vec3 look = this.getLookAngle();
				Vec3 horizLook = new Vec3(look.x, 0.0, look.z);
				if (horizLook.lengthSqr() > 1.0E-4) {
					horizLook = horizLook.normalize();
				}
				double wakeX = this.getX() - horizLook.x * 0.55;
				double wakeZ = this.getZ() - horizLook.z * 0.55;
				if (this.tickCount % 2 == 0) {
					serverLevel.sendParticles(
							ParticleTypes.FLAME,
							wakeX,
							this.getY() + 0.65,
							wakeZ,
							1,
							0.3,
							0.12,
							0.3,
							0.04
					);
				}
				if (this.tickCount % 4 == 0) {
					serverLevel.sendParticles(
							ParticleTypes.LAVA,
							wakeX,
							this.getY() + 0.55,
							wakeZ,
							1,
							0.25,
							0.05,
							0.25,
							0.05
					);
				}
			}
			int charges = this.getChargeHits();
			if (!this.isCharged() && charges == 1 && this.tickCount % 5 == 0) {
				serverLevel.sendParticles(
						ParticleTypes.FLAME,
						this.getX(),
						this.getY() + 1.25,
						this.getZ(),
						1,
						0.28,
						0.3,
						0.28,
						0.03
				);
			} else if (!this.isCharged() && charges >= 2 && this.tickCount % 3 == 0) {
				serverLevel.sendParticles(
						ParticleTypes.FLAME,
						this.getX(),
						this.getY() + 1.3,
						this.getZ(),
						1,
						0.32,
						0.35,
						0.32,
						0.04
				);
				serverLevel.sendParticles(
						ParticleTypes.SMOKE,
						this.getX(),
						this.getY() + 1.5,
						this.getZ(),
						1,
						0.25,
						0.1,
						0.25,
						0.03
				);
			}
			if (this.isCharged() || this.swell > 0) {
				if (this.tickCount % 2 == 0) {
					serverLevel.sendParticles(
							ParticleTypes.FLAME,
							this.getX(),
							this.getY() + 1.35,
							this.getZ(),
							1,
							0.35,
							0.35,
							0.35,
							0.05
					);
					serverLevel.sendParticles(
							ParticleTypes.SMOKE,
							this.getX(),
							this.getY() + 1.55,
							this.getZ(),
							1,
							0.25,
							0.12,
							0.25,
							0.04
					);
				}
				if (this.tickCount % 5 == 0) {
					serverLevel.sendParticles(
							ParticleTypes.LAVA,
							this.getX(),
							this.getY() + 1.3,
							this.getZ(),
							1,
							0.25,
							0.22,
							0.25,
							0.04
					);
				}
			}
		}

		this.oldSwell = this.swell;
		this.swell = Math.clamp(this.swell + this.getSwellDir(), 0, MAX_SWELL);

		super.tick();

		if (this.level() instanceof ServerLevel serverLevel && this.swell >= MAX_SWELL && !this.exploded) {
			explodeHyper(serverLevel);
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);

		if (this.blockDurationTicks > 0) {
			this.blockDurationTicks--;
		}
		if (this.blockCooldownTicks > 0) {
			this.blockCooldownTicks--;
		}

		LivingEntity target = this.getTarget();
		if (this.isInLava() && target != null && target.isAlive() && this.getNavigation().isDone()) {
			this.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.15);
		}
		if (this.isArmsOut() && !this.isCharged() && !this.isIgnited() && target != null && target.isAlive()) {
			double distSqr = this.distanceToSqr(target);
			if (this.isBlocking()) {
				if (distSqr <= 2.3 * 2.3 || this.blockDurationTicks <= 0) {
					this.setBlocking(false);
					this.blockCooldownTicks = 35 + this.random.nextInt(20);
				}
			} else if (this.blockCooldownTicks <= 0 && distSqr >= 2.8 * 2.8 && distSqr <= 12.0 * 12.0) {
				if (this.random.nextInt(25) == 0) {
					this.setBlocking(true);
					this.blockDurationTicks = 24 + this.random.nextInt(16);
				}
			}
		} else if (this.isBlocking()) {
			this.setBlocking(false);
		}
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		boolean hit = super.doHurtTarget(level, target);
		this.swingCounter++;
		this.entityData.set(DATA_SWING_COUNTER, this.swingCounter);
		this.setBlocking(false);
		if (hit) {
			target.igniteForSeconds(3.0F);
			this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F, 1.15F);
			this.playSound(SoundEvents.BLAZE_SHOOT, 0.45F, 1.45F);
			level.sendParticles(
					ParticleTypes.SWEEP_ATTACK,
					target.getX(),
					target.getY() + target.getBbHeight() * 0.5,
					target.getZ(),
					1,
					0.1,
					0.1,
					0.1,
					0.0
			);
			level.sendParticles(
					ParticleTypes.FLAME,
					target.getX(),
					target.getY() + target.getBbHeight() * 0.5,
					target.getZ(),
					10,
					0.45,
					0.2,
					0.45,
					0.06
			);

			int requiredHits = WandConfig.getHyperChargeHits();
			int currentCharges = this.getChargeHits();
			if (this.isCharged() || currentCharges >= requiredHits) {
				if (!this.exploded) {
					explodeHyper(level);
				}
			} else {
				int nextCharges = currentCharges + 1;
				this.setChargeHits(nextCharges);
				if (nextCharges >= requiredHits) {
					this.setCharged(true);
					this.playSound(SoundEvents.CREEPER_PRIMED, 1.0F, 0.85F);
					this.playSound(SoundEvents.BLAZE_BURN, 1.0F, 1.35F);
					level.sendParticles(
							ParticleTypes.FLAME,
							this.getX(),
							this.getY() + 1.0,
							this.getZ(),
							22,
							0.45,
							0.45,
							0.45,
							0.10
					);
					level.sendParticles(
							ParticleTypes.LAVA,
							this.getX(),
							this.getY() + 1.0,
							this.getZ(),
							10,
							0.35,
							0.35,
							0.35,
							0.06
					);
				} else {
					this.playSound(SoundEvents.BLAZE_BURN, 0.85F, 0.85F + 0.25F * nextCharges);
					level.sendParticles(
							ParticleTypes.FLAME,
							this.getX(),
							this.getY() + 1.0,
							this.getZ(),
							6 * nextCharges,
							0.35,
							0.35,
							0.35,
							0.06
					);
					level.sendParticles(
							ParticleTypes.LAVA,
							this.getX(),
							this.getY() + 1.0,
							this.getZ(),
							2 * nextCharges,
							0.25,
							0.25,
							0.25,
							0.04
					);
				}
			}
		}
		return hit;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (this.isBlocking()
				&& !source.is(DamageTypeTags.BYPASSES_SHIELD)
				&& !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			Vec3 sourcePos = source.getSourcePosition();
			if (sourcePos != null) {
				Vec3 look = this.getLookAngle();
				Vec3 horizLook = new Vec3(look.x, 0.0, look.z);
				Vec3 toSource = new Vec3(sourcePos.x - this.getX(), 0.0, sourcePos.z - this.getZ());
				if (horizLook.lengthSqr() > 1.0E-4 && toSource.lengthSqr() > 1.0E-4) {
					double dot = horizLook.normalize().dot(toSource.normalize());
					if (dot > -0.2) {
						this.playSound(
								SoundEvents.SHIELD_BLOCK.value(),
								1.0F,
								0.95F + this.random.nextFloat() * 0.2F
						);
						Vec3 forward = horizLook.normalize();
						double sx = this.getX() + forward.x * 0.55;
						double sy = this.getY() + 1.0;
						double sz = this.getZ() + forward.z * 0.55;
						level.sendParticles(ParticleTypes.FLAME, sx, sy, sz, 10, 0.2, 0.2, 0.2, 0.08);
						level.sendParticles(ParticleTypes.LAVA, sx, sy, sz, 4, 0.15, 0.15, 0.15, 0.05);
						if (source.getDirectEntity() instanceof LivingEntity attacker) {
							attacker.knockback(
									0.42,
									this.getX() - attacker.getX(),
									this.getZ() - attacker.getZ(),
									this.damageSources().mobAttack(this),
									0.0F
							);
						}
						return false;
					}
				}
			}
		}

		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt
				&& this.isArmsOut()
				&& !this.isCharged()
				&& !this.isIgnited()
				&& !this.isBlocking()
				&& this.blockCooldownTicks <= 0) {
			this.setBlocking(true);
			this.blockDurationTicks = 28;
		}
		return hurt;
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack itemStack = player.getItemInHand(hand);
		if (itemStack.is(ItemTags.CREEPER_IGNITERS)) {
			SoundEvent sound = itemStack.is(Items.FIRE_CHARGE)
					? SoundEvents.FIRECHARGE_USE
					: SoundEvents.FLINTANDSTEEL_USE;
			this.level().playSound(
					player,
					this.getX(),
					this.getY(),
					this.getZ(),
					sound,
					this.getSoundSource(),
					1.0F,
					this.random.nextFloat() * 0.4F + 0.8F
			);
			if (!this.level().isClientSide()) {
				this.setIgnited(true);
				if (!itemStack.isDamageableItem()) {
					itemStack.consume(1, player);
				} else {
					itemStack.hurtAndBreak(1, player, hand);
				}
			}
			return InteractionResult.SUCCESS;
		}
		if (itemStack.isEmpty()
				&& !this.isCharged()
				&& !this.isIgnited()
				&& (this.transformProgress <= 0.01F || this.transformProgress >= 0.99F)) {
			if (!this.level().isClientSide()) {
				this.setArmsOut(!this.isArmsOut());
				this.hasInitialTransformed = true;
				this.stanceSwitchCooldown = 180 + this.random.nextInt(120);
			}
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	private void explodeHyper(ServerLevel level) {
		this.exploded = true;
		float radius = (float) WandConfig.getHyperPower();
		double x = this.getX();
		double y = this.getY();
		double z = this.getZ();

		level.explode(this, x, y, z, radius, true, Level.ExplosionInteraction.MOB);

		double fireRadius = radius * 1.6;
		AABB fireBox = this.getBoundingBox().inflate(fireRadius);
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, fireBox, e -> e != this && e.isAlive())) {
			if (entity.distanceToSqr(this) <= fireRadius * fireRadius) {
				entity.igniteForSeconds(4.0F);
			}
		}

		level.sendParticles(ParticleTypes.FLAME, x, y + 0.8, z, 40, radius * 0.45, 0.8, radius * 0.45, 0.16);
		level.sendParticles(ParticleTypes.LAVA, x, y + 0.8, z, 20, radius * 0.35, 0.6, radius * 0.35, 0.1);
		level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 1.0, z, 16, radius * 0.35, 0.7, radius * 0.35, 0.08);
		level.playSound(null, x, y, z, SoundEvents.BLAZE_SHOOT, this.getSoundSource(), 1.2F, 0.7F);

		this.discard();
	}

	private void syncLiveAttributes() {
		AttributeInstance speedAttr = this.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speedAttr != null) {
			double stanceMult = this.isCharged() ? 1.18 : (!this.isArmsOut() ? 1.16 : 1.0);
			double targetSpeed = BASE_SPEED * WandConfig.getHyperSpeed() * stanceMult;
			if (Math.abs(speedAttr.getBaseValue() - targetSpeed) > 1.0E-4) {
				speedAttr.setBaseValue(targetSpeed);
			}
		}

		AttributeInstance damageAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
		if (damageAttr != null) {
			double targetDamage = WandConfig.getHyperDamage();
			if (Math.abs(damageAttr.getBaseValue() - targetDamage) > 1.0E-4) {
				damageAttr.setBaseValue(targetDamage);
			}
		}

		AttributeInstance healthAttr = this.getAttribute(Attributes.MAX_HEALTH);
		if (healthAttr != null) {
			double targetHealth = WandConfig.getHyperHealth();
			if (Math.abs(healthAttr.getBaseValue() - targetHealth) > 1.0E-4) {
				healthAttr.setBaseValue(targetHealth);
				if (this.getHealth() > targetHealth) {
					this.setHealth((float) targetHealth);
				}
			}
		}
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.CREEPER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.CREEPER_DEATH;
	}

	@Override
	public void travel(Vec3 travelVector) {
		if (this.isInLava()) {
			float swimSpeed = (float) (this.getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.42);
			this.moveRelative(swimSpeed, travelVector);
			this.move(MoverType.SELF, this.getDeltaMovement());
			Vec3 motion = this.getDeltaMovement().scale(0.82);
			double vy = motion.y;
			double lavaDepth = this.getFluidHeight(FluidTags.LAVA);
			if (lavaDepth > 0.55) {
				vy = Math.min(0.16, Math.max(vy + 0.06, 0.08));
			} else if (lavaDepth > 0.28) {
				vy = vy * 0.5 + 0.015 * Mth.sin(this.tickCount * 0.25F);
			} else {
				vy -= 0.02;
			}
			if (this.horizontalCollision && this.isFree(motion.x, vy + 0.6, motion.z)) {
				vy = 0.34;
			}
			this.setDeltaMovement(motion.x, vy, motion.z);
			this.calculateEntityAnimation(false);
			return;
		}
		super.travel(travelVector);
	}

	private static final class SwimInLavaGoal extends Goal {
		private final HyperCreeperEntity creeper;
		private double targetX;
		private double targetZ;
		private int swimTicks;

		private SwimInLavaGoal(HyperCreeperEntity creeper) {
			this.creeper = creeper;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			return this.creeper.isInLava()
					&& this.creeper.getTarget() == null
					&& (this.creeper.transformProgress <= 0.01F || this.creeper.transformProgress >= 0.99F);
		}

		@Override
		public boolean canContinueToUse() {
			return this.swimTicks > 0 && this.canUse();
		}

		@Override
		public void start() {
			pickSwimTarget();
			this.swimTicks = 35 + this.creeper.random.nextInt(41);
		}

		@Override
		public void tick() {
			this.swimTicks--;
			double dx = this.targetX - this.creeper.getX();
			double dz = this.targetZ - this.creeper.getZ();
			if (dx * dx + dz * dz < 2.25) {
				pickSwimTarget();
				this.swimTicks = 35 + this.creeper.random.nextInt(41);
			}
			this.creeper.getMoveControl().setWantedPosition(
					this.targetX,
					this.creeper.getY(),
					this.targetZ,
					1.0
			);
		}

		private void pickSwimTarget() {
			RandomSource random = this.creeper.random;
			Level level = this.creeper.level();
			double fallbackX = this.creeper.getX();
			double fallbackZ = this.creeper.getZ();
			int baseY = Mth.floor(this.creeper.getY());
			for (int i = 0; i < 8; i++) {
				double angle = random.nextDouble() * Math.PI * 2.0;
				double dist = 5.0 + random.nextDouble() * 7.0;
				double cx = this.creeper.getX() + Math.cos(angle) * dist;
				double cz = this.creeper.getZ() + Math.sin(angle) * dist;
				if (i == 0) {
					fallbackX = cx;
					fallbackZ = cz;
				}
				BlockPos probe = BlockPos.containing(cx, baseY, cz);
				if (level.getFluidState(probe).is(FluidTags.LAVA)
						|| level.getFluidState(probe.below()).is(FluidTags.LAVA)) {
					this.targetX = cx;
					this.targetZ = cz;
					return;
				}
			}
			this.targetX = fallbackX;
			this.targetZ = fallbackZ;
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("ArmsOut", this.isArmsOut());
		output.putBoolean("HasInitialTransformed", this.hasInitialTransformed);
		output.putInt("ChargeHits", this.getChargeHits());
		output.putBoolean("Ignited", this.isIgnited());
		output.putBoolean("Charged", this.isCharged());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		boolean armsOut = input.getBooleanOr("ArmsOut", false);
		this.setArmsOut(armsOut);
		this.hasInitialTransformed = input.getBooleanOr("HasInitialTransformed", armsOut);
		if (armsOut) {
			this.prevTransformProgress = 1.0F;
			this.transformProgress = 1.0F;
			this.spawnAgeTicks = TRANSFORM_DELAY_TICKS;
		}
		this.setChargeHits(input.getIntOr("ChargeHits", 0));
		this.setIgnited(input.getBooleanOr("Ignited", false));
		this.setCharged(input.getBooleanOr("Charged", false));
	}
}
