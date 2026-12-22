package weird.modid.entity;

import eu.pb4.polymer.core.api.entity.PolymerEntity;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import weird.modid.polymer.WeirdModPolymer;

/**
 * Bouncing fireball launched in a fiery storm whenever Fire TNT explodes.
 */
public class FireTntFireballEntity extends ThrowableItemProjectile implements PolymerEntity {
	private int bouncesLeft = 2;

	public FireTntFireballEntity(EntityType<? extends FireTntFireballEntity> entityType, Level level) {
		super(entityType, level);
		this.setItem(new ItemStack(Items.FIRE_CHARGE));
	}

	public FireTntFireballEntity(Level level, double x, double y, double z, LivingEntity owner) {
		super(ModEntities.FIRE_TNT_FIREBALL, x, y, z, level, new ItemStack(Items.FIRE_CHARGE));
		if (owner != null) {
			this.setOwner(owner);
		}
	}

	@Override
	public EntityType<?> getPolymerEntityType(PacketContext context) {
		return WeirdModPolymer.hasModdedClient(context) ? this.getType() : EntityTypes.SNOWBALL;
	}

	@Override
	protected Item getDefaultItem() {
		return Items.FIRE_CHARGE;
	}

	@Override
	protected double getDefaultGravity() {
		return 0.045;
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level() instanceof ServerLevel serverLevel) {
			if (this.tickCount > 120) {
				this.discard();
				return;
			}
			if (this.tickCount % 2 == 0) {
				serverLevel.sendParticles(
						ParticleTypes.FLAME,
						this.getX(),
						this.getY(),
						this.getZ(),
						1,
						0.12,
						0.12,
						0.12,
						0.02
				);
				serverLevel.sendParticles(
						ParticleTypes.SMOKE,
						this.getX(),
						this.getY(),
						this.getZ(),
						1,
						0.05,
						0.05,
						0.05,
						0.01
				);
			}
			if (this.tickCount % 4 == 0) {
				serverLevel.sendParticles(
						ParticleTypes.LAVA,
						this.getX(),
						this.getY(),
						this.getZ(),
						1,
						0.05,
						0.05,
						0.05,
						0.02
				);
			}
		}
	}

	@Override
	protected void onHitBlock(BlockHitResult result) {
		if (!(this.level() instanceof ServerLevel serverLevel)) {
			return;
		}
		Direction dir = result.getDirection();
		BlockPos placePos = result.getBlockPos().relative(dir);
		if (serverLevel.isEmptyBlock(placePos) && BaseFireBlock.canBePlacedAt(serverLevel, placePos, dir)) {
			serverLevel.setBlockAndUpdate(placePos, BaseFireBlock.getState(serverLevel, placePos));
		}

		Vec3 hitLoc = result.getLocation();
		if (this.bouncesLeft > 0) {
			this.bouncesLeft--;
			Vec3 motion = this.getDeltaMovement();
			double vx = motion.x;
			double vy = motion.y;
			double vz = motion.z;
			Direction.Axis axis = dir.getAxis();
			if (axis == Direction.Axis.X) {
				vx = -vx;
			} else if (axis == Direction.Axis.Y) {
				vy = -vy;
			} else {
				vz = -vz;
			}
			vx *= 0.65;
			vy *= 0.65;
			vz *= 0.65;
			if (dir == Direction.UP) {
				vy = Math.max(vy, 0.36);
			}
			Vec3 normal = Vec3.atLowerCornerOf(dir.getUnitVec3i());
			this.setPos(hitLoc.x + normal.x * 0.16, hitLoc.y + normal.y * 0.16, hitLoc.z + normal.z * 0.16);
			this.setDeltaMovement(vx, vy, vz);
			this.syncVelocity = true;
			serverLevel.playSound(
					null,
					hitLoc.x,
					hitLoc.y,
					hitLoc.z,
					SoundEvents.FIRECHARGE_USE,
					SoundSource.BLOCKS,
					0.6F,
					1.25F
			);
			serverLevel.sendParticles(ParticleTypes.FLAME, hitLoc.x, hitLoc.y, hitLoc.z, 10, 0.2, 0.2, 0.2, 0.08);
			serverLevel.sendParticles(ParticleTypes.LAVA, hitLoc.x, hitLoc.y, hitLoc.z, 4, 0.15, 0.15, 0.15, 0.05);
		} else {
			serverLevel.explode(this, hitLoc.x, hitLoc.y, hitLoc.z, 1.4F, true, Level.ExplosionInteraction.MOB);
			serverLevel.sendParticles(ParticleTypes.FLAME, hitLoc.x, hitLoc.y, hitLoc.z, 14, 0.3, 0.3, 0.3, 0.1);
			serverLevel.sendParticles(ParticleTypes.LAVA, hitLoc.x, hitLoc.y, hitLoc.z, 6, 0.2, 0.2, 0.2, 0.06);
			this.discard();
		}
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		if (!(this.level() instanceof ServerLevel serverLevel)) {
			return;
		}
		if (result.getEntity() instanceof LivingEntity victim && victim != this.getOwner()) {
			victim.igniteForSeconds(5.0F);
			victim.hurtServer(serverLevel, serverLevel.damageSources().onFire(), 6.0F);
			double my = victim.getY() + victim.getBbHeight() * 0.5;
			serverLevel.sendParticles(ParticleTypes.FLAME, victim.getX(), my, victim.getZ(), 12, 0.3, 0.35, 0.3, 0.08);
			serverLevel.sendParticles(ParticleTypes.LAVA, victim.getX(), my, victim.getZ(), 5, 0.2, 0.25, 0.2, 0.05);
			this.discard();
		}
	}
}
