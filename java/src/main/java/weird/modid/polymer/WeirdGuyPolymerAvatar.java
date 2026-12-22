package weird.modid.polymer;

import java.util.function.Consumer;

import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import weird.modid.WeirdMod;
import weird.modid.item.JetpackItem;
import weird.modid.item.ModItems;

/**
 * Renders the full articulated 3D stick-figure Weird Guy body (skinny white comic torso +
 * skinny black stick arms + skinny black stick legs) onto vanilla multiplayer players
 * when {@code /weird-mod skin weird-guy} is active.
 *
 * <p>All 5 parts ride the player as virtual passengers so the client locks their world XYZ
 * position to the player at native 60+ FPS with zero trailing lag even during 64+ bl/s Jetpack
 * Ultra-Turbo flight.
 */
public final class WeirdGuyPolymerAvatar extends ElementHolder {
	private static final float ARM_LENGTH = 10.5F / 16.0F;
	private static ItemStack torsoStack;
	private static ItemStack armStack;
	private static ItemStack legStack;

	private final ServerPlayer owner;
	private final ItemDisplayElement torso;
	private final ItemDisplayElement rightArm;
	private final ItemDisplayElement leftArm;
	private final ItemDisplayElement rightLeg;
	private final ItemDisplayElement leftLeg;

	private Vec3 lastPos;
	private float walkPhase;
	private float walkIntensity;
	private float lastRightArmScaleY = 1.0F;
	private float lastLeftArmScaleY = 1.0F;
	private int animTick;

	public WeirdGuyPolymerAvatar(ServerPlayer owner) {
		this.owner = owner;
		this.lastPos = owner.position();
		this.torso = createPart(getTorsoStack());
		this.rightArm = createPart(getArmStack());
		this.leftArm = createPart(getArmStack());
		this.rightLeg = createPart(getLegStack());
		this.leftLeg = createPart(getLegStack());

		this.addPassengerElement(this.torso);
		this.addPassengerElement(this.rightArm);
		this.addPassengerElement(this.leftArm);
		this.addPassengerElement(this.rightLeg);
		this.addPassengerElement(this.leftLeg);
		syncPose();
	}

	private static ItemStack getTorsoStack() {
		if (torsoStack == null) {
			torsoStack = createPartStack("mob/weird_guy_torso");
		}
		return torsoStack;
	}

	private static ItemStack getArmStack() {
		if (armStack == null) {
			armStack = createPartStack("mob/weird_guy_arm");
		}
		return armStack;
	}

	private static ItemStack getLegStack() {
		if (legStack == null) {
			legStack = createPartStack("mob/weird_guy_leg");
		}
		return legStack;
	}

	private static ItemStack createPartStack(String modelPath) {
		ItemStack stack = new ItemStack(Items.PAPER);
		stack.set(DataComponents.ITEM_MODEL, WeirdMod.id(modelPath));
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

	@Override
	public boolean startWatching(ServerGamePacketListenerImpl player) {
		if (WeirdModPolymer.isSingleplayer(player)) {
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
		packetConsumer.accept(new ClientboundSetPassengersPacket(this.owner));
	}

	@Override
	protected void onTick() {
		if (this.owner.isRemoved() || !this.owner.isAlive()) {
			return;
		}
		// Show full Weird Guy body in F5 third-person, but hide from owner's own first-person camera
		// whenever looking sharply down at the ground so the torso never blocks downward view.
		// Other players always see the full Weird Guy body at all pitch angles!
		if (!WeirdModPolymer.isSingleplayer(this.owner) && this.owner.connection != null) {
			boolean watching = this.getWatchingPlayers().contains(this.owner.connection);
			float pitch = this.owner.getXRot();
			if (pitch > 36.0F) {
				if (watching) {
					this.stopWatching(this.owner.connection);
				}
			} else if (pitch <= 32.0F && !watching) {
				this.startWatching(this.owner.connection);
			}
		}
		syncPose();
		super.onTick();
	}

	private void syncPose() {
		this.animTick++;
		Vec3 pos = this.owner.position();
		double dx = pos.x - this.lastPos.x;
		double dz = pos.z - this.lastPos.z;
		this.lastPos = pos;

		double horizSpeed = Math.hypot(dx, dz);
		boolean inAir = !this.owner.onGround() && !this.owner.isPassenger();
		boolean jetpackFlying = inAir && JetpackItem.isWearingJetpack(this.owner)
				&& (this.owner.getAbilities().flying || this.owner.getLastClientInput().jump() || horizSpeed > 0.45);

		if (horizSpeed < 4.0 && !inAir && !this.owner.isPassenger()) {
			float targetIntensity = (float) Math.clamp(horizSpeed * 4.2, 0.0, 1.0);
			this.walkIntensity = Mth.lerp(0.35F, this.walkIntensity, targetIntensity);
			this.walkPhase += (float) Math.min(horizSpeed * 2.4, 1.15);
		} else {
			this.walkIntensity = Mth.lerp(0.25F, this.walkIntensity, 0.0F);
		}

		boolean crouching = this.owner.isCrouching();
		boolean sitting = this.owner.isPassenger();
		// Passenger origin sits at (owner.x, owner.y + owner.getBbHeight(), owner.z) on the client.
		float riderBaseY = this.owner.getBbHeight();

		float bodyYawDeg = this.owner.yBodyRot;
		float bodyYawRad = -bodyYawDeg * Mth.DEG_TO_RAD;
		Quaternionf bodyRot = new Quaternionf().rotateY(bodyYawRad);

		float idleSway = 0.03F * Mth.cos(this.animTick * 0.12F);
		float limbSwing = Mth.sin(this.walkPhase) * 1.15F * this.walkIntensity;

		// Torso: hangs down from neck pivot at y = 1.32 (1.14 when crouching) cleanly below head mask chin
		float torsoPitch = crouching ? 0.35F : 0.0F;
		float torsoY = (crouching ? 1.14F : (sitting ? 1.00F : 1.32F)) - riderBaseY;
		placePart(
				this.torso,
				bodyRot,
				0.0F,
				torsoY,
				0.0F,
				new Quaternionf().rotateX(torsoPitch)
		);

		// Right & Left stick arms: hang down (-Y) from shoulder pivot at (±0.18, 1.24, 0).
		// Note: In entity space facing +Z, player's RIGHT is -X, player's LEFT is +X.
		// rotateZ(-r) moves -Y outward toward -X (right); rotateX(-p) swings -Y forward toward +Z.
		float rightArmPitch = -limbSwing;
		float leftArmPitch = limbSwing;
		float rightArmYaw = 0.0F;
		float leftArmYaw = 0.0F;
		float rightArmRoll = -0.22F - idleSway;
		float leftArmRoll = 0.22F + idleSway;

		if (jetpackFlying) {
			float flicker = Mth.sin(this.animTick * 1.4F) * 0.08F;
			rightArmPitch = 0.25F;
			leftArmPitch = 0.25F;
			rightArmRoll = -0.48F - flicker;
			leftArmRoll = 0.48F + flicker;
		}

		boolean mainIsRight = this.owner.getMainArm() == HumanoidArm.RIGHT;
		boolean mainNerf = this.owner.getMainHandItem().is(ModItems.NERF_GUN);
		boolean offNerf = this.owner.getOffhandItem().is(ModItems.NERF_GUN);
		boolean rightHasNerf = mainIsRight ? mainNerf : offNerf;
		boolean leftHasNerf = mainIsRight ? offNerf : mainNerf;
		boolean chargingGauntlet = this.owner.isUsingItem()
				&& (this.owner.getUseItem().is(ModItems.WARDEN_GLOVES) || this.owner.getUseItem().is(ModItems.BLAZE_GAUNTLETS));

		float headRelYaw = -Mth.wrapDegrees(this.owner.getYHeadRot() - this.owner.yBodyRot) * Mth.DEG_TO_RAD;
		float aimPitch = this.owner.getXRot() * Mth.DEG_TO_RAD;

		if (!rightHasNerf && !leftHasNerf && chargingGauntlet) {
			float tremble = Mth.sin(this.animTick * 1.9F) * 0.04F;
			rightArmPitch = -1.5707964F + aimPitch + tremble;
			leftArmPitch = -1.5707964F + aimPitch - tremble;
			rightArmYaw = headRelYaw + 0.10F;
			leftArmYaw = headRelYaw - 0.10F;
			rightArmRoll = 0.0F;
			leftArmRoll = 0.0F;
		}

		float shoulderWorldY = crouching ? 1.04F : (sitting ? 0.88F : 1.24F);
		float shoulderY = shoulderWorldY - riderBaseY;

		Quaternionf rightArmRot;
		float rightScaleY = 1.0F;
		if (rightHasNerf) {
			Vector3f grip = computeNerfGripLocal(headRelYaw, aimPitch, crouching, true);
			Vector3f delta = grip.sub(-0.18F, shoulderWorldY, 0.0F);
			float len = Math.max(0.15F, delta.length());
			rightScaleY = Math.clamp(len / ARM_LENGTH, 0.45F, 1.35F);
			rightArmRot = new Quaternionf().rotationTo(new Vector3f(0.0F, -1.0F, 0.0F), delta.div(len));
		} else {
			rightArmRot = new Quaternionf().rotateY(rightArmYaw).rotateZ(rightArmRoll).rotateX(rightArmPitch);
		}
		if (Math.abs(rightScaleY - this.lastRightArmScaleY) > 0.008F) {
			this.lastRightArmScaleY = rightScaleY;
			this.rightArm.setScale(new Vector3f(1.0F, rightScaleY, 1.0F));
		}
		placePart(this.rightArm, bodyRot, -0.18F, shoulderY, 0.0F, rightArmRot);

		Quaternionf leftArmRot;
		float leftScaleY = 1.0F;
		if (leftHasNerf) {
			Vector3f grip = computeNerfGripLocal(headRelYaw, aimPitch, crouching, false);
			Vector3f delta = grip.sub(0.18F, shoulderWorldY, 0.0F);
			float len = Math.max(0.15F, delta.length());
			leftScaleY = Math.clamp(len / ARM_LENGTH, 0.45F, 1.35F);
			leftArmRot = new Quaternionf().rotationTo(new Vector3f(0.0F, -1.0F, 0.0F), delta.div(len));
		} else {
			leftArmRot = new Quaternionf().rotateY(leftArmYaw).rotateZ(leftArmRoll).rotateX(leftArmPitch);
		}
		if (Math.abs(leftScaleY - this.lastLeftArmScaleY) > 0.008F) {
			this.lastLeftArmScaleY = leftScaleY;
			this.leftArm.setScale(new Vector3f(1.0F, leftScaleY, 1.0F));
		}
		placePart(this.leftArm, bodyRot, 0.18F, shoulderY, 0.0F, leftArmRot);

		// Right & Left stick legs: hang down (-Y) from hip pivot at (±0.085, 0.75, 0)
		float rightLegPitch;
		float leftLegPitch;
		if (sitting) {
			rightLegPitch = -1.35F;
			leftLegPitch = -1.35F;
		} else if (jetpackFlying) {
			float flicker = Mth.sin(this.animTick * 1.4F) * 0.08F;
			rightLegPitch = 0.32F + flicker;
			leftLegPitch = 0.46F - flicker;
		} else {
			rightLegPitch = limbSwing;
			leftLegPitch = -limbSwing;
		}

		float hipY = (crouching ? 0.65F : (sitting ? 0.45F : 0.75F)) - riderBaseY;
		float hipZ = crouching ? -0.14F : 0.0F;
		placePart(
				this.rightLeg,
				bodyRot,
				-0.085F,
				hipY,
				hipZ,
				new Quaternionf().rotateZ(-0.08F).rotateX(rightLegPitch)
		);
		placePart(
				this.leftLeg,
				bodyRot,
				0.085F,
				hipY,
				hipZ,
				new Quaternionf().rotateZ(0.08F).rotateX(leftLegPitch)
		);
	}

	/**
	 * Computes the exact 3D position of the Nerf Gun's grip pixel in player body-local space
	 * (+Z forward, +Y up from feet, -X right) by mirroring Minecraft 26.4.1's vanilla
	 * LivingEntityRenderer -> HumanoidModel (CROSSBOW_HOLD) -> ItemInHandLayer -> nerf_gun.json chain.
	 */
	private static Vector3f computeNerfGripLocal(
			float headRelYawRad,
			float headPitchRad,
			boolean crouching,
			boolean rightHand
	) {
		Matrix4f m = new Matrix4f();
		if (crouching) {
			m.translate(0.0F, -2.0F / 16.0F, 0.0F);
		}
		m.rotateY(Mth.PI);
		m.scale(-1.0F, -1.0F, 1.0F);
		m.scale(0.9375F, 0.9375F, 0.9375F);
		m.translate(0.0F, -1.501F, 0.0F);

		m.translate((rightHand ? -5.0F : 5.0F) / 16.0F, (crouching ? 5.2F : 2.0F) / 16.0F, 0.0F);
		float modelHeadYRot = -headRelYawRad;
		m.rotateY((rightHand ? -0.3F : 0.3F) + modelHeadYRot);
		m.rotateX(-1.5707964F + headPitchRad + 0.1F);

		m.rotateX(-90.0F * Mth.DEG_TO_RAD);
		m.rotateY(Mth.PI);
		boolean isLeft = !rightHand;
		m.translate((isLeft ? -1.0F : 1.0F) / 16.0F, 2.0F / 16.0F, -10.0F / 16.0F);

		// Matches assets/weird-mod/models/item/nerf_gun.json thirdperson_righthand / thirdperson_lefthand
		float ty = 2.0F / 16.0F;
		float tz = -3.5F / 16.0F;
		float rx = 6.0F * Mth.DEG_TO_RAD;
		float ry = (rightHand ? 73.0F : -107.0F) * Mth.DEG_TO_RAD;
		if (isLeft) {
			ry = -ry;
		}
		m.translate(0.0F, ty, tz);
		m.rotate(new Quaternionf().rotationXYZ(rx, ry, 0.0F));
		m.scale(0.9F, 0.9F, 0.9F);
		m.translate(-0.5F, -0.5F, -0.5F);

		// Center of the orange Nerf Gun grip in nerf_gun.png (4.0, 4.5, 8.0)
		return m.transformPosition(new Vector3f(4.0F / 16.0F, 4.5F / 16.0F, 8.0F / 16.0F));
	}

	private static void placePart(
			ItemDisplayElement element,
			Quaternionf bodyRot,
			float localX,
			float localY,
			float localZ,
			Quaternionf localRot
	) {
		Vector3f worldOffset = new Vector3f(localX, localY, localZ).rotate(bodyRot);
		Quaternionf worldRot = new Quaternionf(bodyRot).mul(localRot);
		element.setTranslation(worldOffset);
		element.setLeftRotation(worldRot);
		element.startInterpolationIfDirty();
	}
}
