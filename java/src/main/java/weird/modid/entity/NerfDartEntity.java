package weird.modid.entity;

import java.util.List;

import eu.pb4.polymer.core.api.entity.PolymerEntity;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import weird.modid.WandConfig;
import weird.modid.item.ModItems;
import weird.modid.mixin.EntityAccessor;
import weird.modid.mixin.ThrowableItemProjectileAccessor;
import weird.modid.polymer.NerfDartPolymerVisuals;
import weird.modid.polymer.WeirdModPolymer;

/**
 * Blue-and-orange Nerf Foam Dart projectile with flat trajectory, playful foam bonk knockback,
 * and Survival ground pickup.
 */
public class NerfDartEntity extends AbstractArrow implements PolymerEntity {
	public static final DustParticleOptions BLUE_FOAM_DUST = new DustParticleOptions(0x1E88FF, 1.0F);
	public static final DustParticleOptions ORANGE_FOAM_DUST = new DustParticleOptions(0xFF6B00, 1.0F);
	private static ItemStack emptySnowballStack;

	private EntityAttachment polymerAttachment;

	private static ItemStack getEmptySnowballStack() {
		if (emptySnowballStack == null) {
			ItemStack stack = new ItemStack(net.minecraft.world.item.Items.PAPER);
			stack.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, weird.modid.WeirdMod.id("mob/empty"));
			emptySnowballStack = stack;
		}
		return emptySnowballStack.copy();
	}

	public NerfDartEntity(EntityType<? extends NerfDartEntity> entityType, Level level) {
		super(entityType, level);
	}

	public NerfDartEntity(
			Level level,
			LivingEntity owner,
			ItemStack pickupItemStack,
			ItemStack firedFromWeapon
	) {
		super(ModEntities.NERF_DART, owner, level, pickupItemStack, firedFromWeapon);
	}

	@Override
	public EntityType<?> getPolymerEntityType(PacketContext context) {
		return WeirdModPolymer.hasModdedClient(context) ? this.getType() : EntityTypes.SNOWBALL;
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
		EntityDataAccessor<ItemStack> itemStackKey = ThrowableItemProjectileAccessor.weirdMod$getDataItemStack();
		EntityDataAccessor<Byte> flagsKey = EntityAccessor.weirdMod$getDataSharedFlagsId();
		data.removeIf(entry -> entry.id() >= itemStackKey.id());
		boolean sawFlags = false;
		for (int i = 0; i < data.size(); i++) {
			SynchedEntityData.DataValue<?> entry = data.get(i);
			if (entry.id() == flagsKey.id() && entry.value() instanceof Byte flags) {
				data.set(i, SynchedEntityData.DataValue.create(flagsKey, (byte) (flags | 0x20)));
				sawFlags = true;
			}
		}
		if (initial && !sawFlags) {
			byte flags = this.entityData.get(flagsKey);
			data.add(SynchedEntityData.DataValue.create(flagsKey, (byte) (flags | 0x20)));
		}
		if (initial) {
			// ThrownItemRenderer ignores FLAG_INVISIBLE and draws DATA_ITEM_STACK starting at tick 2;
			// sending an empty item model hides the 2D billboard completely so only our 3D dart renders!
			data.add(SynchedEntityData.DataValue.create(itemStackKey, getEmptySnowballStack()));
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
	protected ItemStack getDefaultPickupItem() {
		return new ItemStack(ModItems.NERF_DART);
	}

	@Override
	protected double getDefaultGravity() {
		return 0.025;
	}

	@Override
	protected SoundEvent getDefaultHitGroundSoundEvent() {
		return SoundEvents.BUBBLE_COLUMN_BUBBLE_POP;
	}

	public void ensurePolymerVisuals() {
		if (this.level() instanceof ServerLevel && this.polymerAttachment == null && !this.isRemoved()) {
			this.polymerAttachment = EntityAttachment.ofTicking(new NerfDartPolymerVisuals(this), this);
		}
	}

	@Override
	public void tick() {
		ensurePolymerVisuals();
		super.tick();
		if (this.level() instanceof ServerLevel serverLevel) {
			boolean grounded = this.isInGround();
			if (this.isNoGravity() != grounded) {
				this.setNoGravity(grounded);
			}
			if (!grounded && (this.tickCount % 2 == 0)) {
				DustParticleOptions trail = (this.tickCount % 4 == 0) ? BLUE_FOAM_DUST : ORANGE_FOAM_DUST;
				serverLevel.sendParticles(trail, this.getX(), this.getY(), this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
			}
			if (grounded && this.pickup == Pickup.CREATIVE_ONLY && this.inGroundTime >= 200) {
				this.discard();
			}
		}
	}

	@Override
	protected void onHitEntity(EntityHitResult hitResult) {
		double speed = Math.max(0.5, this.getDeltaMovement().length());
		this.setBaseDamage(WandConfig.getNerfDamage() / speed);
		Entity target = hitResult.getEntity();
		// Clear i-frames so Rapid-Fire Foam Storm darts keep hitting cleanly instead of bouncing off.
		target.setInvulnerableTime(0);
		super.onHitEntity(hitResult);
	}

	@Override
	protected void doPostHurtEffects(LivingEntity target) {
		super.doPostHurtEffects(target);
		if (!(this.level() instanceof ServerLevel serverLevel)) {
			return;
		}

		double ty = target.getY() + target.getBbHeight() * 0.5;
		serverLevel.playSound(
				null,
				target.getX(),
				ty,
				target.getZ(),
				SoundEvents.BUBBLE_COLUMN_BUBBLE_POP,
				this.getSoundSource(),
				0.9F,
				1.25F
		);
		serverLevel.playSound(
				null,
				target.getX(),
				ty,
				target.getZ(),
				SoundEvents.SLIME_SQUISH_SMALL,
				this.getSoundSource(),
				0.7F,
				1.45F
		);

		serverLevel.sendParticles(BLUE_FOAM_DUST, target.getX(), ty, target.getZ(), 8, 0.3, 0.3, 0.3, 0.04);
		serverLevel.sendParticles(ORANGE_FOAM_DUST, target.getX(), ty, target.getZ(), 8, 0.3, 0.3, 0.3, 0.04);
		serverLevel.sendParticles(ParticleTypes.BUBBLE_POP, target.getX(), ty, target.getZ(), 6, 0.25, 0.25, 0.25, 0.05);

		double kb = WandConfig.getNerfKnockback();
		if (kb > 0.0) {
			Vec3 vel = this.getDeltaMovement();
			double horiz = Math.hypot(vel.x, vel.z);
			if (horiz > 1.0E-4) {
				target.push((vel.x / horiz) * kb, Math.min(0.28 * kb, 0.85), (vel.z / horiz) * kb);
				target.syncVelocity = true;
			}
		}
	}

	@Override
	protected void onHitBlock(BlockHitResult hitResult) {
		super.onHitBlock(hitResult);
		if (this.level() instanceof ServerLevel serverLevel) {
			if (this.isInGround()) {
				this.setNoGravity(true);
				this.setDeltaMovement(Vec3.ZERO);
				this.syncVelocity = true;
			}
			Vec3 hit = hitResult.getLocation();
			serverLevel.sendParticles(ORANGE_FOAM_DUST, hit.x, hit.y, hit.z, 4, 0.12, 0.12, 0.12, 0.02);
			serverLevel.sendParticles(BLUE_FOAM_DUST, hit.x, hit.y, hit.z, 4, 0.12, 0.12, 0.12, 0.02);
		}
	}
}
