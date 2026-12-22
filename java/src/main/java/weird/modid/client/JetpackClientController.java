package weird.modid.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;

import weird.modid.WandConfig;
import weird.modid.item.JetpackItem;
import weird.modid.item.ModItems;
import weird.modid.network.JetpackInputPayload;

/**
 * Client-side ultra-speed Jetpack flight physics, Hyper-Turbo FOV boost,
 * network sync, and superhero rocket-flight pose helper.
 */
public final class JetpackClientController {
	private static boolean localThrusting;
	private static boolean localTurbo;
	private static float fovBoost;
	private static int syncTimer;
	private static boolean lastSentThrusting;
	private static boolean lastSentTurbo;

	private JetpackClientController() {
	}

	public static boolean isLocalThrusting() {
		return localThrusting;
	}

	public static boolean isLocalTurbo() {
		return localTurbo;
	}

	public static float getFovBoost() {
		return fovBoost;
	}

	public static boolean isThrusting(AvatarRenderState state) {
		if (state == null) {
			return false;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && state.id == mc.player.getId()) {
			return localThrusting;
		}
		return state.speedValue > 0.35F;
	}

	public static boolean isTurbo(AvatarRenderState state) {
		if (state == null) {
			return false;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && state.id == mc.player.getId()) {
			return localTurbo;
		}
		return state.speedValue > 0.85F;
	}

	public static void tick(LocalPlayer player) {
		boolean wearing = JetpackItem.isWearingJetpack(player)
				&& player.isAlive()
				&& !player.isSpectator()
				&& !player.isPassenger();
		if (!wearing) {
			localThrusting = false;
			localTurbo = false;
			fovBoost = Mth.lerp(0.18F, fovBoost, 0.0F);
			if (lastSentThrusting || lastSentTurbo) {
				lastSentThrusting = false;
				lastSentTurbo = false;
				syncTimer = 0;
				ClientPlayNetworking.send(new JetpackInputPayload(false, false));
			}
			return;
		}

		Input keys = player.input.keyPresses;
		double fwdInput = (keys.forward() ? 1.0 : 0.0) - (keys.backward() ? 1.0 : 0.0);
		double rightInput = (keys.right() ? 1.0 : 0.0) - (keys.left() ? 1.0 : 0.0);
		boolean hasMove = fwdInput != 0.0 || rightInput != 0.0;
		boolean wantTurbo = (keys.sprint() || player.isSprinting()) && (hasMove || keys.jump());

		Vec3 look = player.getLookAngle();
		if (look.lengthSqr() > 1.0E-6) {
			look = look.normalize();
		}
		float yawRad = player.getYRot() * ((float) Math.PI / 180.0F);
		Vec3 horizForward = new Vec3(-Mth.sin(yawRad), 0.0, Mth.cos(yawRad));
		Vec3 horizRight = new Vec3(-Mth.cos(yawRad), 0.0, -Mth.sin(yawRad));

		double baseSpeed = WandConfig.getJetpackSpeed();
		double turboMult = wantTurbo ? WandConfig.getJetpackTurbo() : 1.0;
		double climbSpeed = WandConfig.getJetpackClimb();
		Vec3 currentVel = player.getDeltaMovement();
		Vec3 horizDir = horizForward.scale(fwdInput).add(horizRight.scale(rightInput));
		if (horizDir.lengthSqr() > 1.0E-5) {
			horizDir = horizDir.normalize();
		} else {
			horizDir = Vec3.ZERO;
		}
		boolean activeThrust = false;

		if (player.getAbilities().flying) {
			if (hasMove || keys.jump() || keys.shift()) {
				Vec3 horizTarget = horizDir.scale(baseSpeed * 0.85 * turboMult);
				double targetY = 0.0;
				if (keys.jump()) {
					targetY = climbSpeed * 0.85 * (wantTurbo ? 1.4 : 1.0);
				} else if (keys.shift()) {
					targetY = -climbSpeed * 0.85;
				}
				double nextY = (targetY == 0.0) ? 0.0 : Mth.lerp(0.35, currentVel.y, targetY);
				player.setDeltaMovement(
						Mth.lerp(0.30, currentVel.x, horizTarget.x),
						nextY,
						Mth.lerp(0.30, currentVel.z, horizTarget.z)
				);
				player.resetFallDistance();
				activeThrust = true;
			}
		} else if (keys.jump()) {
			activeThrust = true;
			Vec3 horizTarget = horizDir.scale(baseSpeed * turboMult);
			double targetY;
			if (!hasMove) {
				targetY = climbSpeed * (wantTurbo ? 1.4 : 1.0);
			} else if (look.y > 0.12) {
				targetY = Math.min(climbSpeed * 1.5, Math.max(0.18, look.y * baseSpeed * 0.75 * turboMult));
			} else {
				targetY = 0.06;
			}
			double baseY = Math.max(0.0, currentVel.y);
			double nextY = Math.max(0.02, Mth.lerp(0.35, baseY, targetY));
			player.setDeltaMovement(
					Mth.lerp(0.28, currentVel.x, horizTarget.x),
					nextY,
					Mth.lerp(0.28, currentVel.z, horizTarget.z)
			);
			player.resetFallDistance();
		} else if (!player.onGround() && !keys.shift() && wantTurbo && hasMove) {
			// Mid-air level HYPER-TURBO cruise: never drops altitude even with Space released
			activeThrust = true;
			Vec3 horizTarget = horizDir.scale(baseSpeed * turboMult);
			player.setDeltaMovement(
					Mth.lerp(0.28, currentVel.x, horizTarget.x),
					0.0,
					Mth.lerp(0.28, currentVel.z, horizTarget.z)
			);
			player.resetFallDistance();
		} else if (!player.onGround()) {
			// Safe smooth hover-brake landing whenever Space is released in mid-air
			double nextY = keys.shift() ? Math.max(currentVel.y - 0.12, -1.1) : Math.max(currentVel.y, -0.22);
			Vec3 steer = horizDir.scale(0.12);
			player.setDeltaMovement(currentVel.x * 0.93 + steer.x, nextY, currentVel.z * 0.93 + steer.z);
			player.resetFallDistance();
		}

		localThrusting = activeThrust;
		localTurbo = activeThrust && wantTurbo;

		float targetFov = localTurbo ? 0.28F : (localThrusting ? 0.15F : 0.0F);
		fovBoost = Mth.lerp(0.16F, fovBoost, targetFov);

		if (localThrusting != lastSentThrusting || localTurbo != lastSentTurbo || (localThrusting && ++syncTimer >= 20)) {
			lastSentThrusting = localThrusting;
			lastSentTurbo = localTurbo;
			syncTimer = 0;
			ClientPlayNetworking.send(new JetpackInputPayload(localThrusting, localTurbo));
		}
	}

	public static void applyFlightPose(
			AvatarRenderState state,
			ModelPart rightArm,
			ModelPart leftArm,
			ModelPart rightLeg,
			ModelPart leftLeg
	) {
		if (state.isPassenger || !JetpackItem.isJetpackStack(state.chestEquipment) || !isThrusting(state)) {
			return;
		}
		float flicker = Mth.sin(state.ageInTicks * 1.4F) * 0.08F;
		rightLeg.xRot = 0.28F + flicker;
		leftLeg.xRot = 0.42F - flicker;
		rightLeg.zRot = 0.08F;
		leftLeg.zRot = -0.08F;

		boolean chargingGloves = WardenGlovesRenderHelper.isChargingGloves(state);
		if (!chargingGloves && state.swingAnimation <= 0.0F) {
			if (!state.rightHandItemStack.is(ModItems.NERF_GUN)) {
				rightArm.xRot = 0.24F;
				rightArm.zRot = 0.42F + flicker * 0.5F;
			}
			if (!state.leftHandItemStack.is(ModItems.NERF_GUN)) {
				leftArm.xRot = 0.24F;
				leftArm.zRot = -0.42F - flicker * 0.5F;
			}
		}
	}
}
