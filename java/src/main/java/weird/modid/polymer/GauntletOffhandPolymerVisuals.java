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
import org.joml.Quaternionf;
import org.joml.Vector3f;

import weird.modid.WeirdMod;
import weird.modid.item.ModItems;
import weird.modid.item.WeirdGuyMaskManager;

/**
 * Renders the companion 3D Warden Glove or Blaze Gauntlet on the player's empty offhand arm
 * in third person (both F5 self-view and multiplayer viewers) as a client-locked virtual passenger
 * so gauntlets stay glued to BOTH hands even during ultra-speed Jetpack flight.
 */
public final class GauntletOffhandPolymerVisuals extends ElementHolder {
	private static ItemStack wardenStack;
	private static ItemStack blazeStack;

	private final ServerPlayer owner;
	private final ItemDisplayElement glove;
	private boolean isBlaze;
	private Vec3 lastPos;
	private float walkPhase;
	private float walkIntensity;
	private float lastScale = 1.0F;
	private int animTick;

	public GauntletOffhandPolymerVisuals(ServerPlayer owner, boolean isBlaze) {
		this.owner = owner;
		this.isBlaze = isBlaze;
		this.lastPos = owner.position();
		this.glove = new ItemDisplayElement(isBlaze ? getBlazeStack() : getWardenStack());
		this.glove.setItemDisplayContext(ItemDisplayContext.NONE);
		this.glove.setSendPositionUpdates(false);
		this.glove.setTeleportDuration(0);
		this.glove.setInterpolationDuration(1);
		this.glove.setViewRange(1.4F);
		this.addPassengerElement(this.glove);
		syncPose();
	}

	private static ItemStack getWardenStack() {
		if (wardenStack == null) {
			wardenStack = createModelStack("mob/warden_gloves_offhand");
		}
		return wardenStack;
	}

	private static ItemStack getBlazeStack() {
		if (blazeStack == null) {
			blazeStack = createModelStack("mob/blaze_gauntlets_offhand");
		}
		return blazeStack;
	}

	private static ItemStack createModelStack(String modelPath) {
		ItemStack stack = new ItemStack(Items.PAPER);
		stack.set(DataComponents.ITEM_MODEL, WeirdMod.id(modelPath));
		return stack;
	}

	public void setStyle(boolean blaze) {
		if (this.isBlaze != blaze) {
			this.isBlaze = blaze;
			this.glove.setItem(blaze ? getBlazeStack() : getWardenStack());
		}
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
		if (!WeirdModPolymer.isSingleplayer(this.owner) && this.owner.connection != null) {
			boolean watching = this.getWatchingPlayers().contains(this.owner.connection);
			float pitch = this.owner.getXRot();
			// Hide from owner's own first-person camera when looking down at the ground; always show in F5 & to others.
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
		if (horizSpeed < 4.0 && !inAir && !this.owner.isPassenger()) {
			float target = (float) Math.clamp(horizSpeed * 4.2, 0.0, 1.0);
			this.walkIntensity = Mth.lerp(0.35F, this.walkIntensity, target);
			this.walkPhase += (float) Math.min(horizSpeed * 2.4, 1.15);
		} else {
			this.walkIntensity = Mth.lerp(0.25F, this.walkIntensity, 0.0F);
		}

		// Determine which arm is the empty companion arm (opposite of the arm holding the gauntlet)
		boolean gauntletInMain = isGauntlet(this.owner.getMainHandItem());
		HumanoidArm mainArm = this.owner.getMainArm();
		HumanoidArm companionArm = gauntletInMain ? mainArm.getOpposite() : mainArm;
		boolean isLeftArm = companionArm == HumanoidArm.LEFT;

		boolean weirdGuy = WeirdGuyMaskManager.isFullBodyActive(this.owner);
		boolean crouching = this.owner.isCrouching();
		boolean charging = this.owner.isUsingItem() && isGauntlet(this.owner.getUseItem());
		float riderBaseY = this.owner.getBbHeight();

		float bodyYawRad = -this.owner.yBodyRot * Mth.DEG_TO_RAD;
		Quaternionf bodyRot = new Quaternionf().rotateY(bodyYawRad);

		// Shoulder pivot in passenger-local space (+Z forward, +Y up, +X left, -X right)
		float shoulderX = (isLeftArm ? 1.0F : -1.0F) * (weirdGuy ? 0.18F : 0.30F);
		float shoulderY = (weirdGuy
				? (crouching ? 1.04F : 1.24F)
				: (crouching ? 1.08F : 1.30F)) - riderBaseY;
		float sleeveDrop = -0.45F;

		float limbSwing = Mth.sin(this.walkPhase) * 1.15F * this.walkIntensity;
		float armPitch;
		float armYaw = 0.0F;
		float armRoll;
		if (charging) {
			float headRelYaw = -Mth.wrapDegrees(this.owner.getYHeadRot() - this.owner.yBodyRot) * Mth.DEG_TO_RAD;
			if (weirdGuy) {
				float tremble = Mth.sin(this.animTick * 1.9F) * 0.04F;
				armPitch = -1.5707964F + this.owner.getXRot() * Mth.DEG_TO_RAD + (isLeftArm ? -tremble : tremble);
				armYaw = headRelYaw + (isLeftArm ? -0.10F : 0.10F);
				armRoll = 0.0F;
			} else {
				// Match vanilla HumanoidModel ArmPose.BOW_AND_ARROW offhand arm (xRot=-PI/2+headX, yRot=headY ± 0.5)
				armPitch = -1.5707964F + this.owner.getXRot() * Mth.DEG_TO_RAD;
				armYaw = headRelYaw + (isLeftArm ? -0.50F : 0.50F);
				armRoll = 0.0F;
			}
		} else {
			armPitch = (isLeftArm ? limbSwing : -limbSwing) - 0.18F;
			armRoll = isLeftArm ? (weirdGuy ? 0.22F : 0.06F) : (weirdGuy ? -0.22F : -0.06F);
		}

		Quaternionf armRot = new Quaternionf().rotateY(armYaw).rotateZ(armRoll).rotateX(armPitch);
		Vector3f sleeveLocal = new Vector3f(0.0F, sleeveDrop, 0.0F).rotate(armRot);
		Vector3f totalLocal = new Vector3f(shoulderX + sleeveLocal.x, shoulderY + sleeveLocal.y, sleeveLocal.z);

		// Flip outer tendril around Y so left arm tendril sticks outward (+X) and right arm tendril sticks outward (-X)
		Quaternionf modelFlip = isLeftArm ? new Quaternionf().rotateY(Mth.PI) : new Quaternionf();
		Quaternionf worldRot = new Quaternionf(bodyRot).mul(armRot).mul(modelFlip);
		Vector3f worldOffset = totalLocal.rotate(bodyRot);

		float scale = weirdGuy ? 0.78F : 1.0F;
		if (Math.abs(scale - this.lastScale) > 0.01F) {
			this.lastScale = scale;
			this.glove.setScale(new Vector3f(scale, scale, scale));
		}
		this.glove.setTranslation(worldOffset);
		this.glove.setLeftRotation(worldRot);
		this.glove.startInterpolationIfDirty();
	}

	private static boolean isGauntlet(ItemStack stack) {
		return !stack.isEmpty() && (stack.is(ModItems.WARDEN_GLOVES) || stack.is(ModItems.BLAZE_GAUNTLETS));
	}
}
