package weird.modid.polymer;

import java.util.EnumMap;
import java.util.function.Consumer;

import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Brightness;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Crackiness;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import weird.modid.WeirdMod;
import weird.modid.entity.WeirdGolemEntity;

/**
 * Full custom articulated 3D Weird Golem model rendered via Polymer Display Entities
 * for 100% vanilla clients (while the underlying disguised Iron Golem mesh is hidden).
 *
 * <p>All 6 parts ride the Weird Golem as client-locked virtual passengers so the chest cockpit
 * stays 100% rigidly locked to the pilot at native 60+ FPS with zero springing or view obstruction
 * while moving, turning, or jumping.
 */
public final class WeirdGolemPolymerVisuals extends ElementHolder {
	private static final float PIXEL = 1.0F / 16.0F;
	private static final float BASE_IRON_GOLEM_HEIGHT = 2.7F;

	private final WeirdGolemEntity golem;

	private final EnumMap<Crackiness.Level, ItemStack> headResting = mobPartVariants("weird_golem_head");
	private final EnumMap<Crackiness.Level, ItemStack> headExcited = mobPartVariants("weird_golem_head_excited");
	private final EnumMap<Crackiness.Level, ItemStack> bodyResting = mobPartVariants("weird_golem_body");
	private final EnumMap<Crackiness.Level, ItemStack> bodyExcited = mobPartVariants("weird_golem_body_excited");
	private final EnumMap<Crackiness.Level, ItemStack> bodyPilotedResting = mobPartVariants("weird_golem_body_piloted");
	private final EnumMap<Crackiness.Level, ItemStack> bodyPilotedExcited = mobPartVariants("weird_golem_body_piloted_excited");
	private final EnumMap<Crackiness.Level, ItemStack> rightArmResting = mobPartVariants("weird_golem_right_arm");
	private final EnumMap<Crackiness.Level, ItemStack> rightArmExcited = mobPartVariants("weird_golem_right_arm_excited");
	private final EnumMap<Crackiness.Level, ItemStack> leftArmVariants = mobPartVariants("weird_golem_left_arm");
	private final EnumMap<Crackiness.Level, ItemStack> rightLegResting = mobPartVariants("weird_golem_right_leg");
	private final EnumMap<Crackiness.Level, ItemStack> rightLegExcited = mobPartVariants("weird_golem_right_leg_excited");
	private final EnumMap<Crackiness.Level, ItemStack> leftLegVariants = mobPartVariants("weird_golem_left_leg");

	private final ItemDisplayElement head;
	private final ItemDisplayElement body;
	private final ItemDisplayElement rightArm;
	private final ItemDisplayElement leftArm;
	private final ItemDisplayElement rightLeg;
	private final ItemDisplayElement leftLeg;

	private boolean lastExcited;
	private boolean lastPiloted;
	private Crackiness.Level lastCrackiness = Crackiness.Level.NONE;
	private boolean snapInterpolationNextTick;
	private double lastX;
	private double lastZ;
	private float walkPos;
	private float walkSpeed;

	public WeirdGolemPolymerVisuals(WeirdGolemEntity golem) {
		this.golem = golem;
		this.lastX = golem.getX();
		this.lastZ = golem.getZ();

		Crackiness.Level initialCrackiness = golem.getCrackiness();
		this.head = createPart(this.headResting.get(initialCrackiness));
		this.body = createPart(this.bodyResting.get(initialCrackiness));
		this.body.setShadowRadius(0.75F);
		this.body.setShadowStrength(0.85F);
		this.rightArm = createPart(this.rightArmResting.get(initialCrackiness));
		this.leftArm = createPart(this.leftArmVariants.get(initialCrackiness));
		this.rightLeg = createPart(this.rightLegResting.get(initialCrackiness));
		this.leftLeg = createPart(this.leftLegVariants.get(initialCrackiness));

		this.addPassengerElement(this.head);
		this.addPassengerElement(this.body);
		this.addPassengerElement(this.rightArm);
		this.addPassengerElement(this.leftArm);
		this.addPassengerElement(this.rightLeg);
		this.addPassengerElement(this.leftLeg);
		syncTransforms(true);
	}

	private static EnumMap<Crackiness.Level, ItemStack> mobPartVariants(String baseName) {
		EnumMap<Crackiness.Level, ItemStack> variants = new EnumMap<>(Crackiness.Level.class);
		variants.put(Crackiness.Level.NONE, mobPart(baseName));
		variants.put(Crackiness.Level.LOW, mobPart(baseName + "_crack_low"));
		variants.put(Crackiness.Level.MEDIUM, mobPart(baseName + "_crack_medium"));
		variants.put(Crackiness.Level.HIGH, mobPart(baseName + "_crack_high"));
		return variants;
	}

	private static ItemStack mobPart(String name) {
		ItemStack stack = new ItemStack(Items.PAPER);
		stack.set(DataComponents.ITEM_MODEL, WeirdMod.id("mob/" + name));
		return stack;
	}

	private static ItemDisplayElement createPart(ItemStack stack) {
		ItemDisplayElement el = new ItemDisplayElement(stack);
		el.setItemDisplayContext(ItemDisplayContext.NONE);
		el.setSendPositionUpdates(false);
		el.setTeleportDuration(0);
		el.setInterpolationDuration(1);
		el.setViewRange(1.5F);
		return el;
	}

	private static Vector3f modelPivot(float px, float py, float pz, float passengerBaseY) {
		return new Vector3f(px * PIXEL, (24.0F - py) * PIXEL - passengerBaseY, -pz * PIXEL);
	}

	private static Quaternionf modelRot(float xRot, float yRot, float zRot) {
		return new Quaternionf().rotateZ(-zRot).rotateY(-yRot).rotateX(xRot);
	}

	@Override
	public boolean startWatching(ServerGamePacketListenerImpl player) {
		if (WeirdModPolymer.hasModdedClient(player)) {
			return false;
		}
		return super.startWatching(player);
	}

	@Override
	protected void startWatchingExtraPackets(
			ServerGamePacketListenerImpl player,
			Consumer<Packet<ClientGamePacketListener>> packetConsumer
	) {
		super.startWatchingExtraPackets(player, packetConsumer);
		packetConsumer.accept(new ClientboundSetPassengersPacket(this.golem));
	}

	@Override
	protected void onTick() {
		if (this.golem.isRemoved() || !this.golem.isAlive()) {
			this.destroy();
			return;
		}
		syncTransforms(false);
		super.onTick();
	}

	private void setAllInterpolationDuration(int ticks) {
		this.head.setInterpolationDuration(ticks);
		this.body.setInterpolationDuration(ticks);
		this.rightArm.setInterpolationDuration(ticks);
		this.leftArm.setInterpolationDuration(ticks);
		this.rightLeg.setInterpolationDuration(ticks);
		this.leftLeg.setInterpolationDuration(ticks);
	}

	private void syncTransforms(boolean force) {
		double dx = this.golem.getX() - this.lastX;
		double dz = this.golem.getZ() - this.lastZ;
		this.lastX = this.golem.getX();
		this.lastZ = this.golem.getZ();
		float horizDist = (float) Math.sqrt(dx * dx + dz * dz);
		float targetSpeed = Math.min(1.0F, horizDist * 4.0F);
		this.walkSpeed = Mth.lerp(0.4F, this.walkSpeed, targetSpeed);
		this.walkPos += horizDist * 4.0F;

		int excitedTicks = this.golem.getExcitedTicks();
		boolean excited = excitedTicks > 0;
		boolean piloted = this.golem.isVehicle();
		Crackiness.Level crackiness = this.golem.getCrackiness();
		boolean pilotedChanged = !force && piloted != this.lastPiloted;

		if (pilotedChanged) {
			// Snap passenger Y offset instantaneously on mount/dismount so the golem matches the scale change in 0 ticks.
			setAllInterpolationDuration(0);
			this.snapInterpolationNextTick = true;
		} else if (this.snapInterpolationNextTick) {
			setAllInterpolationDuration(1);
			this.snapInterpolationNextTick = false;
		}

		if (force || excited != this.lastExcited || piloted != this.lastPiloted || crackiness != this.lastCrackiness) {
			this.lastExcited = excited;
			this.lastPiloted = piloted;
			this.lastCrackiness = crackiness;
			this.head.setItem((excited ? this.headExcited : this.headResting).get(crackiness));
			if (piloted) {
				this.body.setItem((excited ? this.bodyPilotedExcited : this.bodyPilotedResting).get(crackiness));
			} else {
				this.body.setItem((excited ? this.bodyExcited : this.bodyResting).get(crackiness));
			}
			this.rightArm.setItem((excited ? this.rightArmExcited : this.rightArmResting).get(crackiness));
			this.leftArm.setItem(this.leftArmVariants.get(crackiness));
			this.rightLeg.setItem((excited ? this.rightLegExcited : this.rightLegResting).get(crackiness));
			this.leftLeg.setItem(this.leftLegVariants.get(crackiness));
			Brightness glow = excited ? Brightness.FULL_BRIGHT : null;
			this.rightArm.setBrightness(glow);
		}

		// Client mounts virtual passengers at (golem.x, golem.y + 2.7 * clientGolemScale, golem.z).
		float passengerBaseY = piloted
				? (float) (BASE_IRON_GOLEM_HEIGHT * WeirdGolemEntity.GOLEM_COCKPIT_SCALE)
				: BASE_IRON_GOLEM_HEIGHT;

		float age = this.golem.tickCount;
		float bodyYaw = this.golem.yBodyRot;
		Quaternionf bodyYawRot = new Quaternionf().rotateY(-bodyYaw * Mth.DEG_TO_RAD);
		float headYawRel = Mth.wrapDegrees(this.golem.yHeadRot - bodyYaw) * Mth.DEG_TO_RAD;
		float headPitch = this.golem.getXRot() * Mth.DEG_TO_RAD;

		float headZRot = 0.07F * Mth.sin(age * 0.12F) + (excited ? 0.14F * Mth.sin(age * 0.65F) : 0.0F);

		float rightLegX = Mth.cos(this.walkPos * 0.6F) * 1.15F * this.walkSpeed;
		float leftLegX = Mth.cos(this.walkPos * 0.6F + (float) Math.PI) * 1.45F * this.walkSpeed;

		float bodyXRot = 0.0F;
		float bodyYRot = 0.0F;
		// Keep torso rock-steady while a pilot is inside the cockpit so the window never sways over their view.
		float bodyZRot = piloted ? 0.0F : (0.06F * Mth.sin(this.walkPos * 0.6F) * this.walkSpeed + 0.04F);

		float leftArmX = Mth.cos(this.walkPos * 0.6F) * 1.6F * this.walkSpeed - 0.15F;
		float leftArmZ = -0.35F - 0.12F * Mth.sin(age * (excited ? 0.65F : 0.14F));

		float rightArmX = Mth.cos(this.walkPos * 0.6F + (float) Math.PI) * 1.1F * this.walkSpeed;
		float rightArmY = 0.0F;
		float rightArmZ = 0.14F + 0.04F * Mth.cos(age * 0.1F);
		float rightArmZOff = 0.0F;

		if (excited) {
			int animType = this.golem.getChaosAnimType();
			float progress = 1.0F - Math.min(1.0F, excitedTicks / 28.0F);
			if (animType == WeirdGolemEntity.CHAOS_PUNCH) {
				float p = 1.0F - Math.min(1.0F, excitedTicks / 12.0F);
				if (p < 0.20F) {
					float t = p / 0.20F;
					rightArmX = Mth.lerp(t, 0.0F, 0.65F);
					rightArmZ = Mth.lerp(t, 0.14F, 0.35F);
					if (!piloted) {
						bodyYRot = Mth.lerp(t, 0.0F, 0.20F);
					}
				} else if (p < 0.55F) {
					float t = (p - 0.20F) / 0.35F;
					rightArmX = Mth.lerp(t, 0.65F, -1.35F);
					rightArmY = Mth.lerp(t, 0.0F, -0.32F);
					rightArmZ = Mth.lerp(t, 0.35F, -0.18F);
					rightArmZOff = Mth.lerp(t, 0.0F, -4.2F);
					if (!piloted) {
						bodyYRot = Mth.lerp(t, 0.20F, -0.28F);
					}
				} else {
					float t = (p - 0.55F) / 0.45F;
					rightArmX = Mth.lerp(t, -1.35F, 0.0F);
					rightArmY = Mth.lerp(t, -0.32F, 0.0F);
					rightArmZ = Mth.lerp(t, -0.18F, 0.14F);
					rightArmZOff = Mth.lerp(t, -4.2F, 0.0F);
					if (!piloted) {
						bodyYRot = Mth.lerp(t, -0.28F, 0.0F);
					}
				}
			} else if (animType == WeirdGolemEntity.CHAOS_SNEEZE) {
				rightArmX = progress < 0.35F
						? Mth.lerp(progress / 0.35F, 0.0F, -2.5F)
						: Mth.lerp((progress - 0.35F) / 0.65F, -2.5F, 0.65F);
				if (!piloted) {
					bodyXRot = progress > 0.35F ? 0.25F * (1.0F - progress) : -0.15F;
				}
			} else if (animType == WeirdGolemEntity.CHAOS_LASER) {
				rightArmX = -1.55F + 0.15F * Mth.sin(age * 0.8F);
				rightArmZ = -0.15F;
			} else {
				rightArmX = -2.2F + 0.45F * Mth.sin(age * 0.7F);
				leftArmX = -2.4F + 0.55F * Mth.cos(age * 0.7F);
				rightArmZ = 0.45F;
				leftArmZ = -0.55F;
			}
		}

		updatePart(this.head, bodyYawRot, modelPivot(0.0F, -11.0F, -1.0F, passengerBaseY), modelRot(headPitch, headYawRel, headZRot));
		updatePart(this.body, bodyYawRot, modelPivot(0.0F, -11.0F, 0.0F, passengerBaseY), modelRot(bodyXRot, bodyYRot, bodyZRot));
		updatePart(this.rightArm, bodyYawRot, modelPivot(-10.5F, -10.0F, rightArmZOff, passengerBaseY), modelRot(rightArmX, rightArmY, rightArmZ));
		updatePart(this.leftArm, bodyYawRot, modelPivot(8.0F, -7.0F, 0.0F, passengerBaseY), modelRot(leftArmX, 0.0F, leftArmZ));
		updatePart(this.rightLeg, bodyYawRot, modelPivot(-4.0F, 8.0F, 0.0F, passengerBaseY), modelRot(rightLegX, 0.0F, 0.0F));
		updatePart(this.leftLeg, bodyYawRot, modelPivot(3.5F, 8.0F, 0.0F, passengerBaseY), modelRot(leftLegX, 0.0F, -0.22F));
	}

	private static void updatePart(
			ItemDisplayElement el,
			Quaternionf bodyYawRot,
			Vector3f localTranslation,
			Quaternionf localRotation
	) {
		Vector3f worldTranslation = new Vector3f(localTranslation).rotate(bodyYawRot);
		Quaternionf worldRotation = new Quaternionf(bodyYawRot).mul(localRotation);
		el.setTranslation(worldTranslation);
		el.setLeftRotation(worldRotation);
		el.startInterpolationIfDirty();
	}
}
