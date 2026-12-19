package weird.modid.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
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
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import weird.modid.WandConfig;

/**
 * Orange-red Hyper Creeper whose front two legs retract into its body and pop out as arms
 * wielding a fiery sword and shield, charging up across 3 hits and exploding on the 4th hit!
 */
public class HyperCreeperEntity extends Monster {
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

	private int spawnAgeTicks;
	private boolean hasInitialTransformed;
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

	public HyperCreeperEntity(EntityType<? extends HyperCreeperEntity> entityType, Level level) {
		super(entityType, level);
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
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15, true));
		this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.8));
		this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 10.0F));
		this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));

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

	public float getSwelling(float partialTick) {
		return Mth.lerp(partialTick, (float) this.oldSwell, (float) this.swell) / (MAX_SWELL - 2.0F);
	}

	public float getSwingProgress(float partialTick) {
		if (this.prevClientSwingTicks <= 0 && this.clientSwingTicks <= 0) {
			return 0.0F;
		}
		float remaining = Mth.lerp(partialTick, (float) this.prevClientSwingTicks, (float) this.clientSwingTicks);
		return Mth.clamp(1.0F - (remaining / (float) MAX_SWING_TICKS), 0.0F, 1.0F);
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
			}
			if (prevT > 0.25F && curT <= 0.25F) {
				this.playSound(SoundEvents.PISTON_EXTEND, 0.8F, 0.95F);
			}

			if (curT > 0.01F && curT < 0.99F) {
				this.getNavigation().stop();
				Player nearest = this.level().getNearestPlayer(this, 12.0);
				if (nearest != null) {
					this.getLookControl().setLookAt(nearest, 30.0F, 30.0F);
				}
			}

			LivingEntity target = this.getTarget();
			if (!this.isArmsOut()) {
				this.spawnAgeTicks++;
				boolean shouldAutoTransform = (target != null && target.isAlive())
						|| (!this.hasInitialTransformed && this.spawnAgeTicks >= TRANSFORM_DELAY_TICKS);
				if (shouldAutoTransform) {
					this.setArmsOut(true);
					this.hasInitialTransformed = true;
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
		} else {
			if (this.isArmsOut() && this.tickCount % 4 == 0) {
				this.level().addParticle(
						ParticleTypes.SMALL_FLAME,
						this.getX() + (this.random.nextDouble() - 0.5) * 0.9,
						this.getY() + 0.85 + this.random.nextDouble() * 0.5,
						this.getZ() + (this.random.nextDouble() - 0.5) * 0.9,
						0.0,
						0.03,
						0.0
				);
			}
			int charges = this.getChargeHits();
			if (!this.isCharged() && charges == 1 && this.tickCount % 5 == 0) {
				this.level().addParticle(
						ParticleTypes.FLAME,
						this.getX() + (this.random.nextDouble() - 0.5) * 0.65,
						this.getY() + 1.0 + this.random.nextDouble() * 0.6,
						this.getZ() + (this.random.nextDouble() - 0.5) * 0.65,
						0.0,
						0.04,
						0.0
				);
			} else if (!this.isCharged() && charges >= 2 && this.tickCount % 3 == 0) {
				this.level().addParticle(
						ParticleTypes.FLAME,
						this.getX() + (this.random.nextDouble() - 0.5) * 0.7,
						this.getY() + 1.0 + this.random.nextDouble() * 0.7,
						this.getZ() + (this.random.nextDouble() - 0.5) * 0.7,
						0.0,
						0.05,
						0.0
				);
				this.level().addParticle(
						ParticleTypes.SMOKE,
						this.getX() + (this.random.nextDouble() - 0.5) * 0.6,
						this.getY() + 1.5,
						this.getZ() + (this.random.nextDouble() - 0.5) * 0.6,
						0.0,
						0.04,
						0.0
				);
			}
			if (this.isCharged() || this.swell > 0) {
				if (this.tickCount % 2 == 0) {
					this.level().addParticle(
							ParticleTypes.FLAME,
							this.getX() + (this.random.nextDouble() - 0.5) * 0.75,
							this.getY() + 1.0 + this.random.nextDouble() * 0.8,
							this.getZ() + (this.random.nextDouble() - 0.5) * 0.75,
							0.0,
							0.07,
							0.0
					);
					this.level().addParticle(
							ParticleTypes.SMOKE,
							this.getX() + (this.random.nextDouble() - 0.5) * 0.6,
							this.getY() + 1.55,
							this.getZ() + (this.random.nextDouble() - 0.5) * 0.6,
							0.0,
							0.05,
							0.0
					);
				}
				if (this.tickCount % 5 == 0) {
					this.level().addParticle(
							ParticleTypes.LAVA,
							this.getX() + (this.random.nextDouble() - 0.5) * 0.6,
							this.getY() + 1.1 + this.random.nextDouble() * 0.5,
							this.getZ() + (this.random.nextDouble() - 0.5) * 0.6,
							0.0,
							0.04,
							0.0
					);
				}
			}
		}

		this.oldSwell = this.swell;
		this.swell = Mth.clamp(this.swell + this.getSwellDir(), 0, MAX_SWELL);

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
			double targetSpeed = BASE_SPEED * WandConfig.getHyperSpeed() * (this.isCharged() ? 1.18 : 1.0);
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
