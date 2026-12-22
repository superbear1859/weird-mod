package weird.modid.polymer;

import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Brightness;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import weird.modid.WeirdMod;
import weird.modid.entity.HyperCreeperEntity;

/**
 * Full custom articulated 3D orange-red transforming Hyper Creeper rendered via Polymer Display
 * Entities for 100% vanilla clients (while the underlying green Creeper mesh is hidden).
 * Matches {@code HyperCreeperModel} stage-for-stage: front legs retract into torso, upper arms
 * pop out, and glowing fiery sword & shield ignite, slash, block, and pulse when charged!
 */
public final class HyperCreeperPolymerVisuals extends ElementHolder {
	private static final float PIXEL = 1.0F / 16.0F;
	private static final Vector3f ZERO_SCALE = new Vector3f(0.0F, 0.0F, 0.0F);
	private static final Vector3f UNIT_SCALE = new Vector3f(1.0F, 1.0F, 1.0F);

	private final HyperCreeperEntity creeper;

	private final ItemDisplayElement head;
	private final ItemDisplayElement body;
	private final ItemDisplayElement rightHindLeg;
	private final ItemDisplayElement leftHindLeg;
	private final ItemDisplayElement rightFrontLeg;
	private final ItemDisplayElement leftFrontLeg;
	private final ItemDisplayElement rightArm;
	private final ItemDisplayElement leftArm;
	private final ItemDisplayElement fierySword;
	private final ItemDisplayElement fieryShield;

	private double lastX;
	private double lastZ;
	private float walkPos;
	private float walkSpeed;

	public HyperCreeperPolymerVisuals(HyperCreeperEntity creeper) {
		this.creeper = creeper;
		this.lastX = creeper.getX();
		this.lastZ = creeper.getZ();

		ItemStack legStack = mobPart("hyper_creeper_leg");
		this.head = createPart(mobPart("hyper_creeper_head"), false);
		this.body = createPart(mobPart("hyper_creeper_body"), false);
		this.body.setShadowRadius(0.5F);
		this.body.setShadowStrength(0.85F);
		this.rightHindLeg = createPart(legStack, false);
		this.leftHindLeg = createPart(legStack, false);
		this.rightFrontLeg = createPart(legStack, false);
		this.leftFrontLeg = createPart(legStack, false);
		this.rightArm = createPart(mobPart("hyper_creeper_right_arm"), false);
		this.leftArm = createPart(mobPart("hyper_creeper_left_arm"), false);
		this.fierySword = createPart(mobPart("hyper_creeper_sword"), true);
		this.fieryShield = createPart(mobPart("hyper_creeper_shield"), true);

		this.addElement(this.head);
		this.addElement(this.body);
		this.addElement(this.rightHindLeg);
		this.addElement(this.leftHindLeg);
		this.addElement(this.rightFrontLeg);
		this.addElement(this.leftFrontLeg);
		this.addElement(this.rightArm);
		this.addElement(this.leftArm);
		this.addElement(this.fierySword);
		this.addElement(this.fieryShield);
		syncTransforms();
	}

	private static ItemStack mobPart(String name) {
		ItemStack stack = new ItemStack(Items.PAPER);
		stack.set(DataComponents.ITEM_MODEL, WeirdMod.id("mob/" + name));
		return stack;
	}

	private static ItemDisplayElement createPart(ItemStack stack, boolean alwaysBright) {
		ItemDisplayElement el = new ItemDisplayElement(stack);
		el.setItemDisplayContext(ItemDisplayContext.NONE);
		el.setTeleportDuration(2);
		el.setInterpolationDuration(2);
		el.setViewRange(1.4F);
		if (alwaysBright) {
			el.setBrightness(Brightness.FULL_BRIGHT);
		}
		return el;
	}

	private static float smoothstep(float x) {
		x = Math.clamp(x, 0.0F, 1.0F);
		return x * x * (3.0F - 2.0F * x);
	}

	private static Vector3f modelPivot(float px, float py, float pz) {
		return new Vector3f(px * PIXEL, (24.0F - py) * PIXEL, -pz * PIXEL);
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
	protected void onTick() {
		if (this.creeper.isRemoved() || !this.creeper.isAlive()) {
			this.destroy();
			return;
		}
		syncTransforms();
		super.onTick();
	}

	private void syncTransforms() {
		double dx = this.creeper.getX() - this.lastX;
		double dz = this.creeper.getZ() - this.lastZ;
		this.lastX = this.creeper.getX();
		this.lastZ = this.creeper.getZ();
		float horizDist = (float) Math.sqrt(dx * dx + dz * dz);
		float targetSpeed = Math.min(1.0F, horizDist * 4.0F);
		this.walkSpeed = Mth.lerp(0.4F, this.walkSpeed, targetSpeed);
		this.walkPos += horizDist * 4.0F;

		float age = this.creeper.tickCount;
		float bodyYaw = this.creeper.yBodyRot;
		float headYawRel = Mth.wrapDegrees(this.creeper.yHeadRot - bodyYaw) * Mth.DEG_TO_RAD;
		float headPitch = this.creeper.getXRot() * Mth.DEG_TO_RAD;

		float t = Math.clamp(this.creeper.getTransformProgress(1.0F), 0.0F, 1.0F);
		float tSmooth = smoothstep(t);
		float swim = smoothstep(this.creeper.getSwimProgress(1.0F));
		Quaternionf swimRot = null;
		Vector3f swimOffset = null;
		if (swim > 0.001F) {
			float sway = Mth.sin(age * 0.34F) * 14.0F * Mth.DEG_TO_RAD * swim;
			swimRot = new Quaternionf()
					.rotateX(74.0F * Mth.DEG_TO_RAD * swim)
					.rotateY(-sway);
			swimOffset = new Vector3f(0.0F, 0.52F * swim, -0.45F * swim);
		}
		float kick = Mth.sin(age * 0.65F) * 0.85F;
		float swell = this.creeper.getSwelling(1.0F);
		boolean charged = this.creeper.isCharged();
		int chargeHits = this.creeper.getChargeHits();

		// Global charge/swell scale pulse
		float globalXZ = 1.0F;
		float globalY = 1.0F;
		if (swell > 0.0F) {
			float h = 1.0F + Mth.sin(swell * 100.0F) * swell * 0.01F;
			float g = Math.clamp(swell, 0.0F, 1.0F);
			g *= g;
			g *= g;
			globalXZ = (1.0F + g * 0.4F) * h;
			globalY = (1.0F + g * 0.1F) / h;
		} else if (charged) {
			float pulse = 0.5F + 0.5F * Mth.sin(age * 0.55F);
			globalXZ = 1.0F + 0.09F * pulse;
			globalY = 1.0F - 0.04F * pulse;
		} else if (chargeHits > 0) {
			float amp = Math.min(0.04F, 0.02F * chargeHits);
			float pulse = 0.5F + 0.5F * Mth.sin(age * 0.35F);
			globalXZ = 1.0F + amp * pulse;
		}

		Brightness bodyBright = (charged || swell > 0.0F) ? Brightness.FULL_BRIGHT : null;
		this.head.setBrightness(bodyBright);
		this.body.setBrightness(bodyBright);

		float headY = 6.0F;
		float headXRot = headPitch;
		float headZRot = (charged || swell > 0.0F) ? Mth.sin(age * 1.4F) * 0.07F : 0.0F;
		if (swim > 0.01F) {
			headXRot -= 1.15F * swim;
			headY += 0.3F * Mth.sin(age * 0.34F) * swim;
		}

		float bodyScaleX = 1.0F;
		float bodyScaleY = 1.0F;
		float bodyYRot = 0.0F;
		if (t > 0.0F && t < 0.38F) {
			float squash = Mth.sin((t / 0.38F) * (float) Math.PI);
			bodyScaleY = 1.0F - 0.07F * squash;
			headY += 0.5F * squash;
		}
		if (t > 0.30F && t < 0.72F) {
			float puff = Mth.sin(((t - 0.30F) / 0.42F) * (float) Math.PI);
			bodyScaleX = 1.0F + 0.10F * puff;
		}

		// Stage A: front legs retract into torso
		float hindZ = Mth.lerp(tSmooth, 4.0F, 0.5F);
		float rHindXRot = Mth.cos(this.walkPos * 0.6662F) * 1.4F * this.walkSpeed;
		float lHindXRot = Mth.cos(this.walkPos * 0.6662F + (float) Math.PI) * 1.4F * this.walkSpeed;
		if (swim > 0.01F) {
			rHindXRot = Mth.lerp(swim, rHindXRot, 0.15F + kick);
			lHindXRot = Mth.lerp(swim, lHindXRot, 0.15F - kick);
		}
		updatePart(this.rightHindLeg, bodyYaw, scaledPivot(-2.0F, 18.0F, hindZ, globalXZ, globalY),
				modelRot(rHindXRot, 0.0F, 0.0F), new Vector3f(globalXZ, globalY, globalXZ), swimRot, swimOffset);
		updatePart(this.leftHindLeg, bodyYaw, scaledPivot(2.0F, 18.0F, hindZ, globalXZ, globalY),
				modelRot(lHindXRot, 0.0F, 0.0F), new Vector3f(globalXZ, globalY, globalXZ), swimRot, swimOffset);

		float legU = Math.clamp(t / 0.38F, 0.0F, 1.0F);
		if (legU >= 0.99F) {
			hidePart(this.rightFrontLeg, bodyYaw);
			hidePart(this.leftFrontLeg, bodyYaw);
		} else {
			float legS = smoothstep(legU);
			float legXZ = Mth.lerp(legS, 1.0F, 0.45F);
			float legY = Mth.lerp(legS, 1.0F, 0.15F);
			float rFrontRot = Mth.cos(this.walkPos * 0.6662F + (float) Math.PI) * 1.4F * this.walkSpeed;
			float lFrontRot = Mth.cos(this.walkPos * 0.6662F) * 1.4F * this.walkSpeed;
			if (swim > 0.01F) {
				rFrontRot = Mth.lerp(swim, rFrontRot, 0.15F - kick);
				lFrontRot = Mth.lerp(swim, lFrontRot, 0.15F + kick);
			}
			float fz = Mth.lerp(legS, -4.0F, -0.5F);
			float fy = Mth.lerp(legS, 18.0F, 12.5F);
			Vector3f legScale = new Vector3f(legXZ * globalXZ, legY * globalY, legXZ * globalXZ);
			updatePart(this.rightFrontLeg, bodyYaw, scaledPivot(-2.0F, fy, fz, globalXZ, globalY),
					modelRot(Mth.lerp(legS, rFrontRot, -0.75F), 0.0F, 0.0F), legScale, swimRot, swimOffset);
			updatePart(this.leftFrontLeg, bodyYaw, scaledPivot(2.0F, fy, fz, globalXZ, globalY),
					modelRot(Mth.lerp(legS, lFrontRot, -0.75F), 0.0F, 0.0F), legScale, swimRot, swimOffset);
		}

		// Stage B & C: upper arms emerge & ignite fiery sword and fiery shield
		float armU = Math.clamp((t - 0.30F) / 0.42F, 0.0F, 1.0F);
		if (armU <= 0.01F) {
			hidePart(this.rightArm, bodyYaw);
			hidePart(this.leftArm, bodyYaw);
			hidePart(this.fierySword, bodyYaw);
			hidePart(this.fieryShield, bodyYaw);
		} else {
			float armS = smoothstep(armU);
			float pop = 1.0F + 0.12F * Mth.sin(armU * (float) Math.PI);
			float armScale = Mth.lerp(armS, 0.35F, 1.0F) * pop;
			float emergeFlare = Mth.sin(armU * (float) Math.PI);

			float rArmXPos = Mth.lerp(armS, -0.5F, -4.0F);
			float lArmXPos = Mth.lerp(armS, 0.5F, 4.0F);
			float armYPos = Mth.lerp(armS, 11.5F, 7.0F);
			float rArmZPos = 0.0F;

			float walkSwing = Mth.cos(this.walkPos * 0.6662F) * 0.45F * this.walkSpeed;
			float breathe = Mth.sin(age * 0.14F);

			float rArmXRot = -0.35F + walkSwing - 0.35F * emergeFlare + 0.04F * breathe;
			float rArmZRot = 0.14F + 0.42F * emergeFlare + 0.04F * breathe;
			float s = this.creeper.getSwingProgress(1.0F);
			if (charged && s <= 0.0F) {
				rArmXRot -= 0.25F;
			}
			if (s > 0.0F) {
				if (s < 0.32F) {
					float p = smoothstep(s / 0.32F);
					rArmXRot = Mth.lerp(p, -0.35F, -2.15F);
					rArmZRot = Mth.lerp(p, 0.14F, 0.32F);
					rArmZPos = Mth.lerp(p, 0.0F, 0.6F);
					bodyYRot = Mth.lerp(p, 0.0F, 0.24F);
				} else if (s < 0.68F) {
					float p = smoothstep((s - 0.32F) / 0.36F);
					rArmXRot = Mth.lerp(p, -2.15F, 0.55F);
					rArmZRot = Mth.lerp(p, 0.32F, -0.18F);
					rArmZPos = Mth.lerp(p, 0.6F, -2.2F);
					bodyYRot = Mth.lerp(p, 0.24F, -0.30F);
				} else {
					float p = smoothstep((s - 0.68F) / 0.32F);
					rArmXRot = Mth.lerp(p, 0.55F, -0.35F);
					rArmZRot = Mth.lerp(p, -0.18F, 0.14F);
					rArmZPos = Mth.lerp(p, -2.2F, 0.0F);
					bodyYRot = Mth.lerp(p, -0.30F, 0.0F);
				}
			}

			float b = smoothstep(this.creeper.getBlockProgress(1.0F));
			float lArmXRot = Mth.lerp(b, -0.45F - walkSwing * 0.6F - 0.04F * breathe, -0.95F) - 0.35F * emergeFlare;
			float lArmZRot = Mth.lerp(b, -0.15F - 0.03F * breathe, 0.38F) - 0.42F * emergeFlare;
			float shieldXRot = Mth.lerp(b, 0.32F, 0.72F);
			float shieldYRot = Mth.lerp(b, -0.42F, 0.0F);

			if (swim > 0.01F && s <= 0.0F && b <= 0.01F) {
				float strokePhase = age * 0.34F;
				float rPull = Mth.sin(strokePhase);
				float rLift = Mth.cos(strokePhase);
				rArmXRot = Mth.lerp(swim, rArmXRot, -1.65F - 1.15F * rPull);
				rArmZRot = Mth.lerp(swim, rArmZRot, 0.45F + 0.55F * Math.max(0.0F, -rLift));
				lArmXRot = Mth.lerp(swim, lArmXRot, -1.65F + 1.15F * rPull);
				lArmZRot = Mth.lerp(swim, lArmZRot, -0.45F - 0.55F * Math.max(0.0F, rLift));
			}

			Vector3f rArmPivot = scaledPivot(rArmXPos, armYPos, rArmZPos, globalXZ, globalY);
			Quaternionf rArmRot = modelRot(rArmXRot, 0.0F, rArmZRot);
			Vector3f armScaleVec = new Vector3f(armScale * globalXZ, armScale * globalY, armScale * globalXZ);
			updatePart(this.rightArm, bodyYaw, rArmPivot, rArmRot, armScaleVec, swimRot, swimOffset);

			Vector3f lArmPivot = scaledPivot(lArmXPos, armYPos, 0.0F, globalXZ, globalY);
			Quaternionf lArmRot = modelRot(lArmXRot, 0.0F, lArmZRot);
			updatePart(this.leftArm, bodyYaw, lArmPivot, lArmRot, armScaleVec, swimRot, swimOffset);

			float gearU = Math.clamp((t - 0.64F) / 0.36F, 0.0F, 1.0F);
			if (gearU <= 0.01F) {
				hidePart(this.fierySword, bodyYaw);
				hidePart(this.fieryShield, bodyYaw);
			} else {
				float gearS = smoothstep(gearU);
				float gearScale = Mth.lerp(gearS, 0.05F, 1.0F) + 0.10F * Mth.sin(gearU * (float) Math.PI);
				float totalGear = armScale * gearScale;
				Vector3f gearScaleVec = new Vector3f(totalGear * globalXZ, totalGear * globalY, totalGear * globalXZ);

				// Sword child offset (-2, 7, -1) relative to rightArm pivot
				Vector3f swordLocal = new Vector3f(-2.0F * PIXEL * armScale * globalXZ, -7.0F * PIXEL * armScale * globalY, 1.0F * PIXEL * armScale * globalXZ);
				rArmRot.transform(swordLocal);
				swordLocal.add(rArmPivot);
				updatePart(this.fierySword, bodyYaw, swordLocal, new Quaternionf(rArmRot), gearScaleVec, swimRot, swimOffset);

				// Shield child offset (+2, 5, -3.2) relative to leftArm pivot
				Vector3f shieldLocal = new Vector3f(2.0F * PIXEL * armScale * globalXZ, -5.0F * PIXEL * armScale * globalY, 3.2F * PIXEL * armScale * globalXZ);
				lArmRot.transform(shieldLocal);
				shieldLocal.add(lArmPivot);
				Quaternionf shieldRot = new Quaternionf(lArmRot).mul(modelRot(shieldXRot, shieldYRot, 0.0F));
				updatePart(this.fieryShield, bodyYaw, shieldLocal, shieldRot, gearScaleVec, swimRot, swimOffset);
			}
		}

		updatePart(this.head, bodyYaw, scaledPivot(0.0F, headY, 0.0F, globalXZ, globalY),
				modelRot(headXRot, headYawRel, headZRot), new Vector3f(globalXZ, globalY, globalXZ), swimRot, swimOffset);
		updatePart(this.body, bodyYaw, scaledPivot(0.0F, 6.0F, 0.0F, globalXZ, globalY),
				modelRot(0.0F, bodyYRot, 0.0F), new Vector3f(bodyScaleX * globalXZ, bodyScaleY * globalY, globalXZ), swimRot, swimOffset);
	}

	private static Vector3f scaledPivot(float px, float py, float pz, float globalXZ, float globalY) {
		Vector3f v = modelPivot(px, py, pz);
		return new Vector3f(v.x * globalXZ, v.y * globalY, v.z * globalXZ);
	}

	private static void hidePart(ItemDisplayElement el, float bodyYaw) {
		el.setYaw(bodyYaw);
		el.setScale(ZERO_SCALE);
		el.startInterpolationIfDirty();
	}

	private static void updatePart(
			ItemDisplayElement el,
			float bodyYaw,
			Vector3f translation,
			Quaternionf rotation,
			Vector3f scale,
			Quaternionf swimRot,
			Vector3f swimOffset
	) {
		Vector3f finalPos = translation;
		Quaternionf finalRot = rotation;
		if (swimRot != null && swimOffset != null) {
			finalPos = new Vector3f(translation);
			swimRot.transform(finalPos);
			finalPos.add(swimOffset);
			finalRot = new Quaternionf(swimRot).mul(rotation);
		}
		el.setYaw(bodyYaw);
		el.setTranslation(finalPos);
		el.setLeftRotation(finalRot);
		el.setScale(scale != null ? scale : UNIT_SCALE);
		el.startInterpolationIfDirty();
	}
}
