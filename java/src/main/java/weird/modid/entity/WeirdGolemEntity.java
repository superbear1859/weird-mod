package weird.modid.entity;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import eu.pb4.polymer.core.api.entity.PolymerEntity;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Crackiness;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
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
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import weird.modid.WandConfig;
import weird.modid.WeirdMod;
import weird.modid.mixin.EntityAccessor;
import weird.modid.polymer.WeirdGolemPolymerVisuals;
import weird.modid.polymer.WeirdModPolymer;

/**
 * Lopsided Copper-Bulb Weird Golem with The Weird Guy's face that protects players
 * using random silly chaos attacks (sneeze shockwaves, copper laser zaps, and bubble floats).
 */
public class WeirdGolemEntity extends AbstractGolem implements PolymerEntity {
	public static final int CHAOS_NONE = 0;
	public static final int CHAOS_SNEEZE = 1;
	public static final int CHAOS_LASER = 2;
	public static final int CHAOS_BUBBLES = 3;
	public static final int CHAOS_PUNCH = 4;

	private static final double BASE_SPEED = 0.30;
	private static final EntityDataAccessor<Integer> DATA_EXCITED_TICKS =
			SynchedEntityData.defineId(WeirdGolemEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DATA_CHAOS_ANIM_TYPE =
			SynchedEntityData.defineId(WeirdGolemEntity.class, EntityDataSerializers.INT);

	private static final DustParticleOptions CYAN_LASER_DUST = new DustParticleOptions(0x29E8FF, 1.55F);
	private static final DustParticleOptions COPPER_LASER_DUST = new DustParticleOptions(0xFFCC33, 1.55F);
	private static final DustParticleOptions[] RAINBOW_DUST = {
			new DustParticleOptions(0xFF3B8D, 1.8F),
			new DustParticleOptions(0xFFE135, 1.8F),
			new DustParticleOptions(0x4AE54A, 1.8F),
			new DustParticleOptions(0x29C7FF, 1.8F),
			new DustParticleOptions(0xB84DFF, 1.8F)
	};

	private static final Identifier PILOT_COCKPIT_SCALE_ID = WeirdMod.id("weird_golem_cockpit_scale");
	private static final Identifier PILOT_COCKPIT_CAM_ID = WeirdMod.id("weird_golem_cockpit_camera");
	// Scale pilot to 0.34x and disguised IRON_GOLEM to 0.535x (seatY = 1.4445, playerY = 1.2405) so:
	//  - Pilot's head (1.719..1.878, center 1.799) & eyes (1.791) sit dead-center in the 1.78125 chest circle.
	//  - Sitting bare & armored legs stay in Y >= 1.392 (> chest bottom 1.375) and Z <= 0.254 (< chest front 0.281,
	//    strictly below the circular window opening at Y >= 1.547) so zero leg/boot clipping ever occurs!
	//  - F5 camera distance = 0.34 * (4.0 + 9.5) = 4.59 blocks so the whole Weird Golem stays cleanly framed.
	private static final double PILOT_SCALE_MODIFIER = -0.66;
	private static final double PILOT_CAMERA_BONUS = 9.5;
	public static final double GOLEM_COCKPIT_SCALE = 0.535;
	private static final double GOLEM_COCKPIT_SEAT_Y = 2.7 * GOLEM_COCKPIT_SCALE;

	private EntityAttachment polymerAttachment;
	private boolean lastSyncedPiloted;
	private int excitedTicks;
	private int chaosAnimType;
	private int chaosCooldownTicks;
	private int pilotLaserCooldownTicks;
	private long lastLaserSoundTick = Long.MIN_VALUE / 4;
	private long lastPilotPunchTick = Long.MIN_VALUE / 4;
	private int lastChaosType;
	private boolean followMode;

	public WeirdGolemEntity(EntityType<? extends WeirdGolemEntity> entityType, Level level) {
		super(entityType, level);
	}

	@Override
	public EntityType<?> getPolymerEntityType(PacketContext context) {
		return WeirdModPolymer.hasModdedClient(context) ? this.getType() : EntityTypes.IRON_GOLEM;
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
		data.removeIf(entry -> entry.id() == DATA_EXCITED_TICKS.id() || entry.id() == DATA_CHAOS_ANIM_TYPE.id());
		// Hide the underlying vanilla Iron Golem mesh so only the full custom 3D Weird Golem model renders.
		EntityDataAccessor<Byte> flagsKey = EntityAccessor.weirdMod$getDataSharedFlagsId();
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
	}

	@Override
	public void modifyRawEntityAttributeData(
			List<ClientboundUpdateAttributesPacket.AttributeSnapshot> data,
			ServerPlayer player,
			boolean initial
	) {
		if (WeirdModPolymer.hasModdedClient(player)) {
			return;
		}
		if (this.isVehicle()) {
			data.removeIf(s -> s.attribute().equals(Attributes.SCALE));
			data.add(new ClientboundUpdateAttributesPacket.AttributeSnapshot(
					Attributes.SCALE,
					GOLEM_COCKPIT_SCALE,
					List.of()
			));
		}
	}

	@Override
	public void onEntityTrackerTick(Set<ServerPlayerConnection> listeners) {
		boolean piloted = this.isVehicle();
		if (piloted != this.lastSyncedPiloted) {
			this.lastSyncedPiloted = piloted;
			ClientboundUpdateAttributesPacket scalePacket = createClientScalePacket(piloted ? GOLEM_COCKPIT_SCALE : 1.0);
			for (ServerPlayerConnection conn : listeners) {
				ServerPlayer viewer = conn.getPlayer();
				if (!WeirdModPolymer.hasModdedClient(viewer)) {
					viewer.connection.send(scalePacket);
				}
			}
		}
	}

	private static final java.util.Set<Integer> MODDED_PILOT_ENTITY_IDS = java.util.concurrent.ConcurrentHashMap.newKeySet();

	public static boolean hasAnyModdedPilots() {
		return !MODDED_PILOT_ENTITY_IDS.isEmpty();
	}

	/**
	 * Rewrites outbound {@link ClientboundUpdateAttributesPacket} (standalone or inside a
	 * {@link net.minecraft.network.protocol.game.ClientboundBundlePacket}) sent to vanilla viewers
	 * so a modded pilot riding a Weird Golem renders at {@code 0.34x} scale tucked inside the
	 * circular chest cockpit window on vanilla clients while staying {@code 1.0x} on modded clients.
	 */
	public static net.minecraft.network.protocol.Packet<?> rewritePilotScaleAttributePacket(
			net.minecraft.network.protocol.Packet<?> packet
	) {
		if (MODDED_PILOT_ENTITY_IDS.isEmpty()) {
			return packet;
		}
		if (packet instanceof ClientboundUpdateAttributesPacket attrPacket
				&& MODDED_PILOT_ENTITY_IDS.contains(attrPacket.getEntityId())) {
			return rewriteSinglePilotAttrPacket(attrPacket);
		}
		if (packet instanceof net.minecraft.network.protocol.game.ClientboundBundlePacket bundle) {
			boolean modified = false;
			java.util.List<net.minecraft.network.protocol.Packet<? super net.minecraft.network.protocol.game.ClientGamePacketListener>> rebuilt = null;
			for (var sub : bundle.subPackets()) {
				var next = sub;
				if (sub instanceof ClientboundUpdateAttributesPacket attrPacket
						&& MODDED_PILOT_ENTITY_IDS.contains(attrPacket.getEntityId())) {
					ClientboundUpdateAttributesPacket rewritten = rewriteSinglePilotAttrPacket(attrPacket);
					if (rewritten != attrPacket) {
						next = rewritten;
						if (!modified) {
							modified = true;
							rebuilt = new java.util.ArrayList<>();
							for (var prev : bundle.subPackets()) {
								if (prev == sub) {
									break;
								}
								rebuilt.add(prev);
							}
						}
					}
				}
				if (modified) {
					rebuilt.add(next);
				}
			}
			if (modified) {
				return new net.minecraft.network.protocol.game.ClientboundBundlePacket(rebuilt);
			}
		}
		return packet;
	}

	private static ClientboundUpdateAttributesPacket rewriteSinglePilotAttrPacket(
			ClientboundUpdateAttributesPacket packet
	) {
		java.util.List<AttributeInstance> instances = new java.util.ArrayList<>();
		boolean hadScale = false;
		for (ClientboundUpdateAttributesPacket.AttributeSnapshot snap : packet.getValues()) {
			AttributeInstance inst = new AttributeInstance(snap.attribute(), ignored -> {});
			if (snap.attribute().equals(Attributes.SCALE)) {
				inst.setBaseValue(1.0 + PILOT_SCALE_MODIFIER);
				hadScale = true;
			} else {
				inst.setBaseValue(snap.base());
				for (AttributeModifier mod : snap.modifiers()) {
					inst.addTransientModifier(mod);
				}
			}
			instances.add(inst);
		}
		if (!hadScale) {
			AttributeInstance scaleAttr = new AttributeInstance(Attributes.SCALE, ignored -> {});
			scaleAttr.setBaseValue(1.0 + PILOT_SCALE_MODIFIER);
			instances.add(scaleAttr);
		}
		return new ClientboundUpdateAttributesPacket(packet.getEntityId(), instances);
	}

	private static ClientboundUpdateAttributesPacket createEntityScalePacket(int entityId, double clientScale) {
		AttributeInstance scaleAttr = new AttributeInstance(Attributes.SCALE, ignored -> {});
		scaleAttr.setBaseValue(clientScale);
		return new ClientboundUpdateAttributesPacket(entityId, List.of(scaleAttr));
	}

	private ClientboundUpdateAttributesPacket createClientScalePacket(double clientScale) {
		return createEntityScalePacket(this.getId(), clientScale);
	}

	private static void broadcastVanillaViewerPilotScale(ServerPlayer pilot, double visualScale) {
		if (pilot == null || !(pilot.level() instanceof ServerLevel serverLevel)) {
			return;
		}
		ClientboundUpdateAttributesPacket pkt = createEntityScalePacket(pilot.getId(), visualScale);
		for (ServerPlayer viewer : serverLevel.players()) {
			if (viewer != pilot && !WeirdModPolymer.hasModdedClient(viewer) && viewer.connection != null) {
				viewer.connection.send(pkt);
			}
		}
	}

	public static void applyPilotScale(ServerPlayer player) {
		if (player == null) {
			return;
		}
		if (WeirdModPolymer.hasModdedClient(player)) {
			if (MODDED_PILOT_ENTITY_IDS.add(player.getId())) {
				broadcastVanillaViewerPilotScale(player, 1.0 + PILOT_SCALE_MODIFIER);
			}
			return;
		}
		AttributeInstance scale = player.getAttribute(Attributes.SCALE);
		if (scale != null && !scale.hasModifier(PILOT_COCKPIT_SCALE_ID)) {
			scale.addTransientModifier(new AttributeModifier(
					PILOT_COCKPIT_SCALE_ID,
					PILOT_SCALE_MODIFIER,
					AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
			));
		}
		AttributeInstance camDist = player.getAttribute(Attributes.CAMERA_DISTANCE);
		if (camDist != null && !camDist.hasModifier(PILOT_COCKPIT_CAM_ID)) {
			camDist.addTransientModifier(new AttributeModifier(
					PILOT_COCKPIT_CAM_ID,
					PILOT_CAMERA_BONUS,
					AttributeModifier.Operation.ADD_VALUE
			));
		}
	}

	public static void clearPilotScale(ServerPlayer player) {
		if (player == null) {
			return;
		}
		if (MODDED_PILOT_ENTITY_IDS.remove(player.getId())) {
			broadcastVanillaViewerPilotScale(player, player.getScale());
		}
		AttributeInstance scale = player.getAttribute(Attributes.SCALE);
		if (scale != null) {
			scale.removeModifier(PILOT_COCKPIT_SCALE_ID);
		}
		AttributeInstance camDist = player.getAttribute(Attributes.CAMERA_DISTANCE);
		if (camDist != null) {
			camDist.removeModifier(PILOT_COCKPIT_CAM_ID);
		}
	}

	public static void ensurePilotScaleSynced(ServerPlayer player) {
		if (player == null) {
			return;
		}
		if (player.getVehicle() instanceof WeirdGolemEntity) {
			applyPilotScale(player);
		} else {
			clearPilotScale(player);
		}
	}

	@Override
	protected void addPassenger(Entity passenger) {
		super.addPassenger(passenger);
		if (passenger instanceof ServerPlayer sp) {
			applyPilotScale(sp);
			if (!WeirdModPolymer.hasModdedClient(sp) && sp.connection != null) {
				sp.connection.send(createClientScalePacket(GOLEM_COCKPIT_SCALE));
			}
		}
	}

	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		if (passenger instanceof ServerPlayer sp) {
			clearPilotScale(sp);
			if (!WeirdModPolymer.hasModdedClient(sp) && sp.connection != null) {
				sp.connection.send(createClientScalePacket(1.0));
			}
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
		for (Entity passenger : List.copyOf(this.getPassengers())) {
			if (passenger instanceof ServerPlayer sp) {
				clearPilotScale(sp);
			}
		}
		if (this.polymerAttachment != null) {
			this.polymerAttachment.destroy();
			this.polymerAttachment = null;
		}
		super.remove(reason);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, WandConfig.DEFAULT_GOLEM_HEALTH)
				.add(Attributes.MOVEMENT_SPEED, BASE_SPEED)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
				.add(Attributes.ATTACK_DAMAGE, 14.0)
				.add(Attributes.STEP_HEIGHT, 1.2)
				.add(Attributes.FOLLOW_RANGE, 28.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_EXCITED_TICKS, 0);
		builder.define(DATA_CHAOS_ANIM_TYPE, CHAOS_NONE);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15, true));
		this.goalSelector.addGoal(2, new FollowNearbyPlayerGoal(this, 1.0, 5.5, 3.8, 24.0));
		this.goalSelector.addGoal(3, new StopAndLookAtClosePlayerGoal(this, 4.0, 4.8));
		this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.75));
		this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 10.0F));
		this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(
				2,
				new NearestAttackableTargetGoal<>(
						this,
						Mob.class,
						5,
						true,
						false,
						(target, level) -> target instanceof Enemy
				)
		);
	}

	@Override
	public boolean canAttack(LivingEntity target) {
		if (target instanceof Player || target instanceof WeirdGolemEntity) {
			return false;
		}
		return super.canAttack(target);
	}

	@Override
	public boolean causeFallDamage(double fallDistance, float damageMultiplier, DamageSource source) {
		return false;
	}

	@Override
	protected int decreaseAirSupply(int air) {
		return air;
	}

	public int getExcitedTicks() {
		return this.entityData.get(DATA_EXCITED_TICKS);
	}

	public int getChaosAnimType() {
		return this.entityData.get(DATA_CHAOS_ANIM_TYPE);
	}

	public Crackiness.Level getCrackiness() {
		return Crackiness.GOLEM.byFraction(this.getHealth() / this.getMaxHealth());
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (source.getEntity() != null && this.hasPassenger(source.getEntity())) {
			return false;
		}
		Crackiness.Level previous = this.getCrackiness();
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt && this.getCrackiness() != previous) {
			this.playSound(SoundEvents.IRON_GOLEM_DAMAGE, 1.0F, 1.0F);
		}
		return hurt;
	}

	private void setExcited(int ticks, int animType) {
		this.excitedTicks = ticks;
		this.chaosAnimType = animType;
		this.entityData.set(DATA_EXCITED_TICKS, ticks);
		this.entityData.set(DATA_CHAOS_ANIM_TYPE, animType);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level() instanceof ServerLevel) {
			if (this.polymerAttachment == null && !this.isRemoved() && this.isAlive()) {
				WeirdGolemPolymerVisuals visuals = new WeirdGolemPolymerVisuals(this);
				this.polymerAttachment = EntityAttachment.ofTicking(visuals, this);
				if (!visuals.getWatchingPlayers().isEmpty()) {
					visuals.sendPacket(new ClientboundSetPassengersPacket(this));
				}
			}
			syncLiveAttributes();

			if (this.excitedTicks > 0) {
				this.excitedTicks--;
				if (this.excitedTicks == 0) {
					this.chaosAnimType = CHAOS_NONE;
				}
				this.entityData.set(DATA_EXCITED_TICKS, this.excitedTicks);
				this.entityData.set(DATA_CHAOS_ANIM_TYPE, this.chaosAnimType);
			}

			if (this.chaosCooldownTicks > 0) {
				this.chaosCooldownTicks--;
			}
			if (this.pilotLaserCooldownTicks > 0) {
				this.pilotLaserCooldownTicks--;
			}
			boolean ridden = this.isVehicle();
			this.goalSelector.setControlFlag(Goal.Flag.MOVE, !ridden);
			this.goalSelector.setControlFlag(Goal.Flag.LOOK, !ridden);
			this.goalSelector.setControlFlag(Goal.Flag.JUMP, !ridden);
			if (ridden) {
				this.getNavigation().stop();
				if (this.getTarget() != null) {
					this.setTarget(null);
				}
			}
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (this.isVehicle()) {
			return;
		}

		LivingEntity target = this.getTarget();
		if (target != null && target.isAlive() && this.chaosCooldownTicks <= 0) {
			double distSqr = this.distanceToSqr(target);
			if (distSqr <= 18.0 * 18.0 && this.hasLineOfSight(target)) {
				int chosen;
				if (distSqr > 8.0 * 8.0) {
					chosen = CHAOS_LASER;
				} else if (distSqr > 3.5 * 3.5) {
					chosen = level.getRandom().nextBoolean() ? CHAOS_LASER : CHAOS_BUBBLES;
				} else {
					chosen = pickRandomChaosType(level.getRandom());
				}
				this.lastChaosType = chosen;
				this.chaosCooldownTicks = 45;
				performChaosAttack(level, target, chosen);
			}
		}
	}

	private void syncLiveAttributes() {
		AttributeInstance speedAttr = this.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speedAttr != null) {
			double targetSpeed = BASE_SPEED * WandConfig.getGolemSpeed();
			if (Math.abs(speedAttr.getBaseValue() - targetSpeed) > 1.0E-4) {
				speedAttr.setBaseValue(targetSpeed);
			}
		}

		AttributeInstance maxHealthAttr = this.getAttribute(Attributes.MAX_HEALTH);
		if (maxHealthAttr != null) {
			double targetMax = WandConfig.getGolemHealth();
			double prevMax = maxHealthAttr.getBaseValue();
			if (Math.abs(prevMax - targetMax) > 1.0E-4) {
				double ratio = prevMax > 0.0 ? this.getHealth() / prevMax : 1.0;
				maxHealthAttr.setBaseValue(targetMax);
				this.setHealth((float) Math.clamp(ratio * targetMax, 1.0, targetMax));
			}
		}
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		if (!(target instanceof LivingEntity living)) {
			return super.doHurtTarget(level, target);
		}
		int chosen = pickRandomChaosType(level.getRandom());
		this.lastChaosType = chosen;
		this.chaosCooldownTicks = Math.max(this.chaosCooldownTicks, 24);
		performChaosAttack(level, living, chosen);
		return true;
	}

	private int pickRandomChaosType(RandomSource random) {
		int chosen = 1 + random.nextInt(3);
		if (chosen == this.lastChaosType) {
			chosen = (chosen % 3) + 1;
		}
		return chosen;
	}

	private void performChaosAttack(ServerLevel level, LivingEntity primaryTarget, int type) {
		setExcited(28, type);
		this.getLookControl().setLookAt(primaryTarget, 30.0F, 30.0F);
		double power = WandConfig.getGolemPower();

		switch (type) {
			case CHAOS_SNEEZE -> performSneezeYeet(level, primaryTarget, power);
			case CHAOS_LASER -> performCopperLaserZap(level, primaryTarget, power);
			default -> performBubbleFloat(level, primaryTarget, power);
		}
	}

	private void performSneezeYeet(ServerLevel level, LivingEntity primaryTarget, double power) {
		double gx = this.getX();
		double gy = this.getY() + 1.2;
		double gz = this.getZ();

		this.playSound(SoundEvents.PANDA_SNEEZE, 1.2F, 0.9F);
		this.playSound(SoundEvents.SLIME_SQUISH, 0.9F, 1.15F);
		this.playSound(SoundEvents.IRON_GOLEM_ATTACK, 0.85F, 1.2F);

		level.sendParticles(ParticleTypes.SNEEZE, gx, gy + 0.5, gz, 26, 1.2, 0.5, 1.2, 0.08);
		level.sendParticles(ParticleTypes.ITEM_SLIME, gx, gy, gz, 24, 1.4, 0.4, 1.4, 0.14);
		level.sendParticles(ParticleTypes.GUST, gx, gy, gz, 4, 0.6, 0.2, 0.6, 0.05);
		for (int i = 0; i < 16; i++) {
			double angle = (Math.PI * 2.0 * i) / 16.0;
			level.sendParticles(
					RAINBOW_DUST[i % RAINBOW_DUST.length],
					gx + Math.cos(angle) * 2.0,
					this.getY() + 0.6,
					gz + Math.sin(angle) * 2.0,
					2,
					0.15,
					0.2,
					0.15,
					0.02
			);
		}

		double radius = Math.clamp(4.5 * Math.sqrt(power), 3.0, 14.0);
		float damage = (float) (14.0 * power);
		List<LivingEntity> enemies = getNearbyEnemies(level, this.position(), radius, primaryTarget);
		for (LivingEntity enemy : enemies) {
			enemy.hurtServer(level, this.damageSources().mobAttack(this), damage);
			Vec3 dir = horizontalDir(gx, gz, enemy.getX(), enemy.getZ());
			enemy.push(dir.x * 1.4 * power, Math.min(1.25 * power, 2.5), dir.z * 1.4 * power);
			enemy.syncVelocity = true;
		}
	}

	private void performCopperLaserZap(ServerLevel level, LivingEntity primaryTarget, double power) {
		double sx = this.getX();
		double sy = this.getY() + 1.35;
		double sz = this.getZ();
		double tx = primaryTarget.getX();
		double ty = primaryTarget.getY() + primaryTarget.getBbHeight() * 0.5;
		double tz = primaryTarget.getZ();

		this.playSound(SoundEvents.COPPER_BULB_TURN_ON, 1.1F, 1.25F);
		this.playSound(SoundEvents.LIGHTNING_BOLT_IMPACT, 0.65F, 1.45F);
		this.playSound(SoundEvents.COPPER_GOLEM_SPIN, 0.9F, 1.2F);

		int steps = 20;
		for (int i = 0; i <= steps; i++) {
			double t = (double) i / (double) steps;
			double px = sx + (tx - sx) * t;
			double py = sy + (ty - sy) * t;
			double pz = sz + (tz - sz) * t;
			DustParticleOptions dust = (i % 2 == 0) ? CYAN_LASER_DUST : COPPER_LASER_DUST;
			level.sendParticles(dust, px, py, pz, 2, 0.08, 0.08, 0.08, 0.01);
			if (i % 3 == 0) {
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, px, py, pz, 2, 0.1, 0.1, 0.1, 0.04);
			}
		}
		level.sendParticles(ParticleTypes.GUST, tx, ty, tz, 3, 0.4, 0.4, 0.4, 0.05);
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, tx, ty, tz, 18, 0.5, 0.5, 0.5, 0.12);

		float damage = (float) (12.0 * power);
		primaryTarget.hurtServer(level, this.damageSources().mobAttack(this), damage);
		Vec3 dir = horizontalDir(sx, sz, tx, tz);
		primaryTarget.push(dir.x * 0.9 * power, Math.min(0.45 * power, 1.2), dir.z * 0.9 * power);
		primaryTarget.syncVelocity = true;
		primaryTarget.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
	}

	private void performBubbleFloat(ServerLevel level, LivingEntity primaryTarget, double power) {
		double gx = this.getX();
		double gy = this.getY() + 1.0;
		double gz = this.getZ();

		this.playSound(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1.15F, 1.15F);
		this.playSound(SoundEvents.SLIME_JUMP, 0.9F, 1.25F);
		this.playSound(SoundEvents.ALLAY_AMBIENT_WITH_ITEM, 0.95F, 1.3F);

		this.push(0.0, 0.42, 0.0);
		this.syncVelocity = true;

		level.sendParticles(ParticleTypes.BUBBLE_POP, gx, gy, gz, 28, 2.0, 0.9, 2.0, 0.08);
		level.sendParticles(ParticleTypes.GLOW, gx, gy + 0.5, gz, 18, 1.6, 0.8, 1.6, 0.04);
		level.sendParticles(ParticleTypes.HEART, gx, gy + 1.5, gz, 8, 0.7, 0.4, 0.7, 0.05);

		double radius = Math.clamp(6.0 * Math.sqrt(power), 4.0, 16.0);
		float damage = (float) (10.0 * power);
		List<LivingEntity> enemies = getNearbyEnemies(level, this.position(), radius, primaryTarget);
		for (LivingEntity enemy : enemies) {
			enemy.hurtServer(level, this.damageSources().mobAttack(this), damage);
			enemy.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 55, 2));
			enemy.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
			level.sendParticles(
					ParticleTypes.BUBBLE_POP,
					enemy.getX(),
					enemy.getY() + enemy.getBbHeight() * 0.5,
					enemy.getZ(),
					14,
					0.5,
					0.5,
					0.5,
					0.06
			);
		}
	}

	private List<LivingEntity> getNearbyEnemies(
			ServerLevel level,
			Vec3 center,
			double radius,
			LivingEntity primaryTarget
	) {
		AABB box = new AABB(center, center).inflate(radius, 4.0, radius);
		List<LivingEntity> list = level.getEntitiesOfClass(
				LivingEntity.class,
				box,
				entity -> entity != this
						&& entity.isAlive()
						&& !(entity instanceof Player)
						&& !(entity instanceof WeirdGolemEntity)
						&& (entity instanceof Enemy || entity == primaryTarget)
		);
		if (primaryTarget.isAlive()
				&& !(primaryTarget instanceof Player)
				&& !(primaryTarget instanceof WeirdGolemEntity)
				&& !list.contains(primaryTarget)) {
			list.add(primaryTarget);
		}
		return list;
	}

	private static Vec3 horizontalDir(double cx, double cz, double tx, double tz) {
		double dx = tx - cx;
		double dz = tz - cz;
		double len = Math.sqrt(dx * dx + dz * dz);
		if (len < 1.0E-4) {
			return new Vec3(0.0, 0.0, 1.0);
		}
		return new Vec3(dx / len, 0.0, dz / len);
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		// Vanilla clients scale the disguised IRON_GOLEM to GOLEM_COCKPIT_SCALE while ridden and shrink the
		// pilot to 0.48x so the pilot's head and eyes sit dead-center inside the circular chest cockpit window.
		if (passenger instanceof ServerPlayer sp && !WeirdModPolymer.hasModdedClient(sp)) {
			return new Vec3(0.0, GOLEM_COCKPIT_SEAT_Y * scale, 0.0);
		}
		float rad = this.yBodyRot * ((float) Math.PI / 180.0F);
		double forward = 0.22 * scale;
		return new Vec3(-Mth.sin(rad) * forward, 0.76 * scale, Mth.cos(rad) * forward);
	}

	@Override
	public LivingEntity getControllingPassenger() {
		return this.getFirstPassenger() instanceof Player player ? player : null;
	}

	@Override
	public boolean isClientAuthoritative() {
		if (this.getControllingPassenger() instanceof ServerPlayer serverPlayer
				&& !WeirdModPolymer.hasModdedClient(serverPlayer)) {
			return false;
		}
		return super.isClientAuthoritative();
	}

	@Override
	protected Vec3 getRiddenInput(Player driver, Vec3 travelVector) {
		if (driver instanceof ServerPlayer serverPlayer && !WeirdModPolymer.hasModdedClient(serverPlayer)) {
			Input keys = serverPlayer.getLastClientInput();
			float rawStrafe = (keys.left() ? 1.0F : 0.0F) - (keys.right() ? 1.0F : 0.0F);
			float rawForward = (keys.forward() ? 1.0F : 0.0F) - (keys.backward() ? 1.0F : 0.0F);
			float strafe = rawStrafe * 0.65F;
			float forward = rawForward <= 0.0F ? rawForward * 0.5F : rawForward;
			return new Vec3(strafe, 0.0, forward);
		}
		float strafe = driver.xxa * 0.65F;
		float forward = driver.zza <= 0.0F ? driver.zza * 0.5F : driver.zza;
		return new Vec3(strafe, 0.0, forward);
	}

	@Override
	protected float getRiddenSpeed(Player driver) {
		return (float) (this.getAttributeValue(Attributes.MOVEMENT_SPEED) * 1.15);
	}

	@Override
	protected void tickRidden(Player driver, Vec3 travelVector) {
		super.tickRidden(driver, travelVector);
		this.setRot(driver.getYRot(), driver.getXRot() * 0.5F);
		this.yRotO = this.yBodyRot = this.yHeadRot = this.getYRot();

		boolean vanillaPilot = driver instanceof ServerPlayer sp && !WeirdModPolymer.hasModdedClient(sp);
		boolean jumping = vanillaPilot
				? ((ServerPlayer) driver).getLastClientInput().jump()
				: driver.isJumping();

		if (this.isLocalInstanceAuthoritative() && jumping) {
			if (this.onGround()) {
				double jumpY = Math.min(0.62 * Math.sqrt(WandConfig.getGolemPower()), 1.05);
				Vec3 dm = this.getDeltaMovement();
				this.setDeltaMovement(dm.x, Math.max(dm.y, jumpY), dm.z);
				this.needsSync = true;
				this.playSound(SoundEvents.IRON_GOLEM_STEP, 0.9F, 0.85F);
				this.playSound(SoundEvents.COPPER_BULB_TURN_ON, 0.45F, 1.15F);
			} else if (this.isInWater()) {
				Vec3 dm = this.getDeltaMovement();
				this.setDeltaMovement(dm.x, Math.max(dm.y, 0.25), dm.z);
			}
		}

		if (vanillaPilot) {
			ServerPlayer serverPlayer = (ServerPlayer) driver;
			if (serverPlayer.getLastClientInput().sprint()) {
				this.firePilotRangedAttack(serverPlayer);
			}
		}
	}

	public void firePilotRangedAttack(ServerPlayer pilot) {
		if (this.pilotLaserCooldownTicks > 0 || !(this.level() instanceof ServerLevel level)) {
			return;
		}
		this.pilotLaserCooldownTicks = WandConfig.getGolemLaserCooldown();

		double maxRange = WandConfig.getGolemLaserRange();
		Vec3 eyePos = pilot.getEyePosition();
		Vec3 look = pilot.getLookAngle();
		Vec3 maxEnd = eyePos.add(look.scale(maxRange));

		BlockHitResult blockHit = level.clip(
				new ClipContext(eyePos, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, pilot)
		);
		Vec3 blockEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;
		double maxDistSqr = eyePos.distanceToSqr(blockEnd);

		EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
				pilot,
				eyePos,
				blockEnd,
				new AABB(eyePos, blockEnd).inflate(1.2),
				entity -> entity instanceof LivingEntity living
						&& living.isAlive()
						&& entity != pilot
						&& entity != this
						&& !(entity instanceof WeirdGolemEntity)
						&& !entity.isSpectator(),
				maxDistSqr
		);

		Vec3 beamEnd = entityHit != null ? entityHit.getLocation() : blockEnd;
		LivingEntity directTarget = entityHit != null && entityHit.getEntity() instanceof LivingEntity living
				? living
				: null;

		setExcited(18, CHAOS_LASER);
		long now = level.getGameTime();
		if (now - this.lastLaserSoundTick >= 4) {
			this.lastLaserSoundTick = now;
			this.playSound(SoundEvents.COPPER_BULB_TURN_ON, 1.0F, 1.3F);
			this.playSound(SoundEvents.LIGHTNING_BOLT_IMPACT, 0.55F, 1.5F);
			this.playSound(SoundEvents.COPPER_GOLEM_SPIN, 0.8F, 1.25F);
		}

		Vec3 beamStart = new Vec3(this.getX(), this.getY() + 1.4, this.getZ());
		double dist = beamStart.distanceTo(beamEnd);
		int steps = Math.clamp((int) (dist * 1.4), 10, 56);
		for (int i = 0; i <= steps; i++) {
			double t = (double) i / (double) steps;
			double px = beamStart.x + (beamEnd.x - beamStart.x) * t;
			double py = beamStart.y + (beamEnd.y - beamStart.y) * t;
			double pz = beamStart.z + (beamEnd.z - beamStart.z) * t;
			DustParticleOptions dust = (i % 2 == 0) ? CYAN_LASER_DUST : COPPER_LASER_DUST;
			level.sendParticles(dust, px, py, pz, 1, 0.06, 0.06, 0.06, 0.01);
			if (i % 4 == 0) {
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, px, py, pz, 1, 0.06, 0.06, 0.06, 0.04);
			}
		}

		level.sendParticles(ParticleTypes.GUST, beamEnd.x, beamEnd.y, beamEnd.z, 2, 0.35, 0.35, 0.35, 0.04);
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, beamEnd.x, beamEnd.y, beamEnd.z, 12, 0.5, 0.5, 0.5, 0.12);
		level.sendParticles(ParticleTypes.FIREWORK, beamEnd.x, beamEnd.y, beamEnd.z, 6, 0.4, 0.4, 0.4, 0.06);
		for (int i = 0; i < RAINBOW_DUST.length; i++) {
			level.sendParticles(RAINBOW_DUST[i], beamEnd.x, beamEnd.y, beamEnd.z, 2, 0.4, 0.4, 0.4, 0.03);
		}

		double power = WandConfig.getGolemPower();
		float damage = (float) (14.0 * power);
		double splash = Math.clamp(2.4 * Math.sqrt(power), 1.8, 8.0);
		AABB hitBox = new AABB(beamEnd, beamEnd).inflate(splash);
		List<LivingEntity> hitTargets = level.getEntitiesOfClass(
				LivingEntity.class,
				hitBox,
				target -> target.isAlive()
						&& target != pilot
						&& target != this
						&& !(target instanceof WeirdGolemEntity)
						&& !target.isSpectator()
		);
		if (directTarget != null
				&& directTarget.isAlive()
				&& !hitTargets.contains(directTarget)) {
			hitTargets.add(directTarget);
		}

		for (LivingEntity target : hitTargets) {
			if (now % 3 == 0) {
				target.setInvulnerableTime(0);
			}
			target.hurtServer(level, level.damageSources().mobAttack(this), damage);
			target.setLastHurtByPlayer(pilot, 100);
			Vec3 dir = horizontalDir(beamStart.x, beamStart.z, target.getX(), target.getZ());
			target.push(dir.x * 1.0 * power, Math.min(0.65 * power, 1.6), dir.z * 1.0 * power);
			target.syncVelocity = true;
			target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
		}
	}

	public void performPilotHandPunch(ServerPlayer pilot, Entity directTarget) {
		if (!(this.level() instanceof ServerLevel level) || !this.isAlive()) {
			return;
		}
		long now = level.getGameTime();
		if (now - this.lastPilotPunchTick < 8) {
			return;
		}
		this.lastPilotPunchTick = now;

		setExcited(12, CHAOS_PUNCH);
		this.playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.0F, 1.05F);

		Entity target = isValidPunchTarget(directTarget, pilot) ? directTarget : null;
		if (target == null) {
			Vec3 eyePos = pilot.getEyePosition();
			Vec3 endPos = eyePos.add(pilot.getLookAngle().scale(5.5));
			EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
					pilot,
					eyePos,
					endPos,
					new AABB(eyePos, endPos).inflate(1.3),
					entity -> isValidPunchTarget(entity, pilot),
					30.25
			);
			if (entityHit != null) {
				target = entityHit.getEntity();
			}
		}
		if (target == null) {
			return;
		}

		double power = WandConfig.getGolemPower();
		float damage = (float) (14.0 * power);
		target.hurtServer(level, level.damageSources().mobAttack(this), damage);
		if (target instanceof LivingEntity living) {
			living.setLastHurtByPlayer(pilot, 100);
		}
		Vec3 dir = horizontalDir(this.getX(), this.getZ(), target.getX(), target.getZ());
		target.push(dir.x * 1.1 * power, Math.min(0.85 * power, 1.8), dir.z * 1.1 * power);
		target.syncVelocity = true;

		SoundEvents.COPPER_BULB.hitSound().ifPresent(sound -> this.playSound(sound.value(), 1.0F, 0.9F));
		double ty = target.getY() + target.getBbHeight() * 0.5;
		level.sendParticles(ParticleTypes.GUST, target.getX(), ty, target.getZ(), 2, 0.3, 0.3, 0.3, 0.04);
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), ty, target.getZ(), 14, 0.4, 0.4, 0.4, 0.12);
		level.sendParticles(COPPER_LASER_DUST, target.getX(), ty, target.getZ(), 8, 0.35, 0.35, 0.35, 0.03);
	}

	private boolean isValidPunchTarget(Entity entity, ServerPlayer pilot) {
		return entity instanceof LivingEntity living
				&& living.isAlive()
				&& entity != this
				&& entity != pilot
				&& !(entity instanceof WeirdGolemEntity)
				&& !entity.isSpectator();
	}

	private static boolean isCopperBulb(ItemStack stack) {
		return !stack.isEmpty()
				&& stack.getItem() instanceof BlockItem blockItem
				&& blockItem.getBlock() instanceof CopperBulbBlock;
	}

	public boolean isFollowMode() {
		return this.followMode;
	}

	public void setFollowMode(boolean followMode) {
		this.followMode = followMode;
		if (!followMode && this.getTarget() == null) {
			this.getNavigation().stop();
		}
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (stack.is(Items.COPPER_INGOT)) {
			if (this.getHealth() >= this.getMaxHealth()) {
				return InteractionResult.PASS;
			}
			if (!this.level().isClientSide()) {
				float healAmount = Math.max(25.0F, this.getMaxHealth() * 0.25F);
				this.heal(healAmount);
				float pitch = 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F;
				this.playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.0F, pitch);
				if (this.level() instanceof ServerLevel serverLevel) {
					serverLevel.sendParticles(
							ParticleTypes.HEART,
							this.getX(),
							this.getY() + 1.8,
							this.getZ(),
							8,
							0.5,
							0.4,
							0.5,
							0.05
					);
					serverLevel.sendParticles(
							ParticleTypes.HAPPY_VILLAGER,
							this.getX(),
							this.getY() + 1.3,
							this.getZ(),
							12,
							0.6,
							0.5,
							0.6,
							0.05
					);
				}
				setExcited(20, CHAOS_BUBBLES);
				stack.consume(1, player);
			}
			return InteractionResult.SUCCESS;
		}

		if (isCopperBulb(stack) && player.getVehicle() != this) {
			if (!this.level().isClientSide()) {
				boolean nextFollow = !this.followMode;
				this.setFollowMode(nextFollow);
				this.playSound(
						nextFollow ? SoundEvents.COPPER_BULB_TURN_ON : SoundEvents.COPPER_BULB_TURN_OFF,
						1.0F,
						nextFollow ? 1.25F : 0.95F
				);
				if (this.level() instanceof ServerLevel serverLevel) {
					serverLevel.sendParticles(
							nextFollow ? ParticleTypes.HEART : ParticleTypes.SMOKE,
							this.getX(),
							this.getY() + 2.0,
							this.getZ(),
							8,
							0.45,
							0.35,
							0.45,
							0.04
					);
					serverLevel.sendParticles(
							ParticleTypes.ELECTRIC_SPARK,
							this.getX(),
							this.getY() + 1.4,
							this.getZ(),
							12,
							0.5,
							0.4,
							0.5,
							0.08
					);
				}
				if (nextFollow) {
					setExcited(18, CHAOS_BUBBLES);
				}
				if (player instanceof ServerPlayer serverPlayer) {
					Component msg = nextFollow
							? Component.literal("Weird Golem: FOLLOW MODE ON!")
									.withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
							: Component.literal("Weird Golem: PATROL MODE (Follow OFF)")
									.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
					serverPlayer.sendOverlayMessage(msg);
				}
			}
			return InteractionResult.SUCCESS;
		}

		if (player.isSecondaryUseActive() && stack.isEmpty()) {
			if (!this.level().isClientSide()) {
				this.playSound(SoundEvents.PANDA_SNEEZE, 0.85F, 1.45F);
				this.push(0.0, 0.32, 0.0);
				this.syncVelocity = true;
				if (this.level() instanceof ServerLevel serverLevel) {
					serverLevel.sendParticles(
							ParticleTypes.HEART,
							this.getX(),
							this.getY() + 2.1,
							this.getZ(),
							6,
							0.4,
							0.3,
							0.4,
							0.05
					);
				}
				setExcited(20, CHAOS_BUBBLES);
			}
			return InteractionResult.SUCCESS;
		}

		if (player.getVehicle() == this) {
			if (player instanceof ServerPlayer serverPlayer && !WeirdModPolymer.hasModdedClient(serverPlayer)) {
				this.firePilotRangedAttack(serverPlayer);
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		}

		if (hand == InteractionHand.MAIN_HAND && stack.isEmpty() && isCopperBulb(player.getOffhandItem())) {
			return InteractionResult.PASS;
		}

		if (!this.isVehicle()) {
			if (!this.level().isClientSide() && player.startRiding(this)) {
				this.playSound(SoundEvents.COPPER_BULB_TURN_ON, 1.0F, 1.15F);
				this.playSound(SoundEvents.COPPER_GOLEM_SPIN, 0.9F, 1.15F);
				if (this.level() instanceof ServerLevel serverLevel) {
					for (Mob nearby : serverLevel.getEntitiesOfClass(
							Mob.class,
							this.getBoundingBox().inflate(32.0),
							mob -> mob instanceof Enemy && mob.getTarget() == player
					)) {
						nearby.setTarget(player);
					}
				}
				if (player instanceof ServerPlayer serverPlayer) {
					String controlsHint = WeirdModPolymer.hasModdedClient(serverPlayer)
							? "MECH MODE! WASD to move, Space to jump, HOLD Middle-Click for INFINITE BEAMS!"
							: "MECH MODE! WASD to move, Space to jump, HOLD CTRL or press F for INFINITE BEAMS!";
					serverPlayer.sendOverlayMessage(
							Component.literal(controlsHint)
									.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
					);
				}
			}
			return InteractionResult.SUCCESS;
		}

		return super.mobInteract(player, hand);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.COPPER_BULB_TURN_ON;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.COPPER_GOLEM_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.COPPER_GOLEM_DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState blockState) {
		SoundEvents.COPPER_BULB.stepSound().ifPresent(sound -> this.playSound(sound.value(), 0.6F, 0.9F));
	}

	@Override
	public int getAmbientSoundInterval() {
		return 180;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("LastChaosType", this.lastChaosType);
		output.putBoolean("FollowMode", this.followMode);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.lastChaosType = input.getIntOr("LastChaosType", 0);
		this.followMode = input.getBooleanOr("FollowMode", false);
	}

	private static final class FollowNearbyPlayerGoal extends Goal {
		private final WeirdGolemEntity golem;
		private final double speedModifier;
		private final double startDistanceSqr;
		private final double stopDistanceSqr;
		private final double maxDistance;
		private Player targetPlayer;
		private int recalcTicks;

		FollowNearbyPlayerGoal(
				WeirdGolemEntity golem,
				double speedModifier,
				double startDistance,
				double stopDistance,
				double maxDistance
		) {
			this.golem = golem;
			this.speedModifier = speedModifier;
			this.startDistanceSqr = startDistance * startDistance;
			this.stopDistanceSqr = stopDistance * stopDistance;
			this.maxDistance = maxDistance;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (!this.golem.isFollowMode() || this.golem.isVehicle() || this.golem.getTarget() != null) {
				return false;
			}
			Player nearest = this.golem.level().getNearestPlayer(this.golem, this.maxDistance);
			if (nearest == null || !nearest.isAlive() || nearest.isSpectator()) {
				return false;
			}
			if (this.golem.distanceToSqr(nearest) < this.startDistanceSqr) {
				return false;
			}
			this.targetPlayer = nearest;
			return true;
		}

		@Override
		public boolean canContinueToUse() {
			if (!this.golem.isFollowMode()) {
				return false;
			}
			if (this.targetPlayer == null || !this.targetPlayer.isAlive() || this.targetPlayer.isSpectator()) {
				return false;
			}
			if (this.golem.isVehicle() || this.golem.getTarget() != null) {
				return false;
			}
			double distSqr = this.golem.distanceToSqr(this.targetPlayer);
			return distSqr > this.stopDistanceSqr && distSqr <= this.maxDistance * this.maxDistance;
		}

		@Override
		public void start() {
			this.recalcTicks = 0;
		}

		@Override
		public void stop() {
			this.targetPlayer = null;
			this.golem.getNavigation().stop();
		}

		@Override
		public void tick() {
			this.golem.getLookControl().setLookAt(this.targetPlayer, 10.0F, this.golem.getMaxHeadXRot());
			if (--this.recalcTicks <= 0) {
				this.recalcTicks = 10;
				this.golem.getNavigation().moveTo(this.targetPlayer, this.speedModifier);
			}
		}
	}

	private static final class StopAndLookAtClosePlayerGoal extends Goal {
		private final WeirdGolemEntity golem;
		private final double startDistance;
		private final double stopDistanceSqr;
		private Player targetPlayer;
		private int recheckTicks;

		StopAndLookAtClosePlayerGoal(WeirdGolemEntity golem, double startDistance, double stopDistance) {
			this.golem = golem;
			this.startDistance = startDistance;
			this.stopDistanceSqr = stopDistance * stopDistance;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public boolean canUse() {
			if (this.golem.isVehicle() || this.golem.getTarget() != null) {
				return false;
			}
			Player nearest = this.golem.level().getNearestPlayer(this.golem, this.startDistance);
			if (nearest == null || !nearest.isAlive() || nearest.isSpectator()) {
				return false;
			}
			this.targetPlayer = nearest;
			return true;
		}

		@Override
		public boolean canContinueToUse() {
			if (this.golem.isVehicle() || this.golem.getTarget() != null) {
				return false;
			}
			if (this.targetPlayer == null
					|| !this.targetPlayer.isAlive()
					|| this.targetPlayer.isSpectator()
					|| this.targetPlayer.level() != this.golem.level()) {
				return false;
			}
			return this.golem.distanceToSqr(this.targetPlayer) <= this.stopDistanceSqr;
		}

		@Override
		public void start() {
			this.recheckTicks = 10;
			this.golem.getNavigation().stop();
		}

		@Override
		public void stop() {
			this.targetPlayer = null;
		}

		@Override
		public void tick() {
			this.golem.getNavigation().stop();
			if (--this.recheckTicks <= 0) {
				this.recheckTicks = 10;
				Player nearest = this.golem.level().getNearestPlayer(this.golem, this.startDistance);
				if (nearest != null && nearest.isAlive() && !nearest.isSpectator()) {
					this.targetPlayer = nearest;
				}
			}
			this.golem.getLookControl().setLookAt(this.targetPlayer, 15.0F, this.golem.getMaxHeadXRot());
		}
	}
}
