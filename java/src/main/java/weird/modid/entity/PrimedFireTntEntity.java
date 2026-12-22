package weird.modid.entity;

import java.util.List;

import eu.pb4.polymer.core.api.entity.PolymerEntity;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import weird.modid.WandConfig;
import weird.modid.block.ModBlocks;
import weird.modid.mixin.PrimedTntAccessor;
import weird.modid.polymer.PrimedFireTntPolymerVisuals;
import weird.modid.polymer.WeirdModPolymer;

/**
 * Lit Fire TNT entity that erupts in a massive fiery explosion and sprays bouncing fireballs everywhere.
 */
public class PrimedFireTntEntity extends PrimedTnt implements PolymerEntity {
	private LivingEntity fireOwner;
	private EntityAttachment polymerAttachment;

	public PrimedFireTntEntity(EntityType<? extends PrimedFireTntEntity> entityType, Level level) {
		super(entityType, level);
		this.setBlockState(ModBlocks.FIRE_TNT.defaultBlockState());
	}

	public PrimedFireTntEntity(Level level, double x, double y, double z, LivingEntity owner) {
		this(ModEntities.PRIMED_FIRE_TNT, level);
		this.setPos(x, y, z);
		double angle = level.getRandom().nextDouble() * Math.PI * 2.0;
		this.setDeltaMovement(-Math.sin(angle) * 0.02, 0.2, -Math.cos(angle) * 0.02);
		this.setFuse(WandConfig.getFireTntFuse());
		this.xo = x;
		this.yo = y;
		this.zo = z;
		this.fireOwner = owner;
	}

	public void ensurePolymerVisuals() {
		if (this.level() instanceof ServerLevel && this.polymerAttachment == null && !this.isRemoved()) {
			this.polymerAttachment = EntityAttachment.ofTicking(new PrimedFireTntPolymerVisuals(this), this);
		}
	}

	@Override
	public EntityType<?> getPolymerEntityType(PacketContext context) {
		return WeirdModPolymer.hasModdedClient(context) ? this.getType() : EntityTypes.TNT;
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
		// Render empty AIR in vanilla TntRenderer so our 3D PrimedFireTntPolymerVisuals cube renders cleanly
		// without ever showing Polymer's backing Note Block state.
		int blockStateDataId = PrimedTntAccessor.weirdMod$getDataBlockStateId().id();
		BlockState hiddenState = Blocks.AIR.defaultBlockState();
		boolean replaced = false;
		for (int i = 0; i < data.size(); i++) {
			if (data.get(i).id() == blockStateDataId) {
				data.set(i, SynchedEntityData.DataValue.create(PrimedTntAccessor.weirdMod$getDataBlockStateId(), hiddenState));
				replaced = true;
			}
		}
		if (initial && !replaced) {
			data.add(SynchedEntityData.DataValue.create(PrimedTntAccessor.weirdMod$getDataBlockStateId(), hiddenState));
		}
	}

	@Override
	public void remove(RemovalReason reason) {
		if (this.polymerAttachment != null) {
			this.polymerAttachment.destroy();
			this.polymerAttachment = null;
		}
		super.remove(reason);
	}

	@Override
	public LivingEntity getOwner() {
		return this.fireOwner != null ? this.fireOwner : super.getOwner();
	}

	@Override
	public void tick() {
		ensurePolymerVisuals();
		this.handlePortal();
		this.applyGravity();
		this.move(MoverType.SELF, this.getDeltaMovement());
		this.applyEffectsFromBlocks();
		this.setDeltaMovement(this.getDeltaMovement().scale(0.98));
		if (this.onGround()) {
			this.setDeltaMovement(this.getDeltaMovement().multiply(0.7, -0.5, 0.7));
		}

		int nextFuse = this.getFuse() - 1;
		this.setFuse(nextFuse);
		if (nextFuse <= 0) {
			this.discard();
			if (this.level() instanceof ServerLevel serverLevel) {
				explodeFireTnt(serverLevel);
			}
		} else {
			this.updateFluidInteraction();
			if (this.level() instanceof ServerLevel serverLevel) {
				serverLevel.sendParticles(
						ParticleTypes.FLAME,
						this.getX(),
						this.getY() + 1.05,
						this.getZ(),
						1,
						0.15,
						0.05,
						0.15,
						0.04
				);
				serverLevel.sendParticles(
						ParticleTypes.SMOKE,
						this.getX(),
						this.getY() + 1.05,
						this.getZ(),
						1,
						0.05,
						0.05,
						0.05,
						0.03
				);
				if (this.tickCount % 3 == 0) {
					serverLevel.sendParticles(
							ParticleTypes.LAVA,
							this.getX(),
							this.getY() + 1.05,
							this.getZ(),
							1,
							0.08,
							0.05,
							0.08,
							0.06
					);
				}
			}
		}
	}

	private void explodeFireTnt(ServerLevel level) {
		float power = (float) WandConfig.getFireTntPower();
		double x = this.getX();
		double y = this.getY();
		double z = this.getZ();

		level.explode(this, x, y + 0.0625, z, power, true, Level.ExplosionInteraction.TNT);

		double fireRadius = power * 1.8;
		AABB fireBox = AABB.ofSize(this.position(), fireRadius * 2.0, fireRadius * 2.0, fireRadius * 2.0);
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, fireBox, LivingEntity::isAlive)) {
			if (entity.distanceToSqr(this) <= fireRadius * fireRadius) {
				entity.igniteForSeconds(6.0F);
			}
		}

		int fireballCount = WandConfig.getFireTntFireballs();
		LivingEntity owner = this.getOwner();
		for (int i = 0; i < fireballCount; i++) {
			double baseAngle = (Math.PI * 2.0 * i) / Math.max(1, fireballCount);
			double angle = baseAngle + (level.getRandom().nextDouble() - 0.5) * 0.35;
			double horizSpeed = 0.28 + level.getRandom().nextDouble() * 0.40;
			double vy = 0.42 + level.getRandom().nextDouble() * 0.36;
			FireTntFireballEntity fireball = new FireTntFireballEntity(level, x, y + 0.6, z, owner);
			fireball.setDeltaMovement(Math.cos(angle) * horizSpeed, vy, Math.sin(angle) * horizSpeed);
			fireball.syncVelocity = true;
			level.addFreshEntity(fireball);
		}

		level.sendParticles(ParticleTypes.FLAME, x, y + 0.6, z, 50, power * 0.45, 0.9, power * 0.45, 0.18);
		level.sendParticles(ParticleTypes.LAVA, x, y + 0.6, z, 25, power * 0.35, 0.7, power * 0.35, 0.12);
		level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 0.9, z, 20, power * 0.4, 0.8, power * 0.4, 0.10);
		level.playSound(null, x, y, z, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 1.4F, 0.65F);
	}
}
