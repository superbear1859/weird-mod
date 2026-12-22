package weird.modid.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;

/**
 * Transforming Hyper Creeper model whose front two legs retract into the body and pop out as
 * upper arms carrying a fiery sword and fiery shield.
 */
public class HyperCreeperModel extends EntityModel<HyperCreeperRenderState> {
	private final ModelPart head;
	private final ModelPart body;
	private final ModelPart rightHindLeg;
	private final ModelPart leftHindLeg;
	private final ModelPart rightFrontLeg;
	private final ModelPart leftFrontLeg;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart fierySword;
	private final ModelPart fieryShield;

	public HyperCreeperModel(ModelPart root) {
		super(root, RenderTypes::entityCutout);
		this.head = root.getChild("head");
		this.body = root.getChild("body");
		this.rightHindLeg = root.getChild("right_hind_leg");
		this.leftHindLeg = root.getChild("left_hind_leg");
		this.rightFrontLeg = root.getChild("right_front_leg");
		this.leftFrontLeg = root.getChild("left_front_leg");
		this.rightArm = root.getChild("right_arm");
		this.leftArm = root.getChild("left_arm");
		this.fierySword = this.rightArm.getChild("fiery_sword");
		this.fieryShield = this.leftArm.getChild("fiery_shield");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		root.addOrReplaceChild(
				"head",
				CubeListBuilder.create()
						.texOffs(0, 0)
						.addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
				PartPose.offset(0.0F, 6.0F, 0.0F)
		);

		root.addOrReplaceChild(
				"body",
				CubeListBuilder.create()
						.texOffs(0, 20)
						.addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F),
				PartPose.offset(0.0F, 6.0F, 0.0F)
		);

		CubeListBuilder legCube = CubeListBuilder.create()
				.texOffs(32, 20)
				.addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F);

		root.addOrReplaceChild("right_hind_leg", legCube, PartPose.offset(-2.0F, 18.0F, 4.0F));
		root.addOrReplaceChild("left_hind_leg", legCube, PartPose.offset(2.0F, 18.0F, 4.0F));
		root.addOrReplaceChild("right_front_leg", legCube, PartPose.offset(-2.0F, 18.0F, -4.0F));
		root.addOrReplaceChild("left_front_leg", legCube, PartPose.offset(2.0F, 18.0F, -4.0F));

		PartDefinition rightArm = root.addOrReplaceChild(
				"right_arm",
				CubeListBuilder.create()
						.texOffs(52, 20)
						.addBox(-4.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F),
				PartPose.offset(-4.0F, 7.0F, 0.0F)
		);

		PartDefinition fierySword = rightArm.addOrReplaceChild(
				"fiery_sword",
				CubeListBuilder.create(),
				PartPose.offset(-2.0F, 7.0F, -1.0F)
		);
		fierySword.addOrReplaceChild(
				"sword_hilt",
				CubeListBuilder.create()
						.texOffs(0, 44)
						.addBox(-1.0F, -1.0F, -2.0F, 2.0F, 2.0F, 4.0F),
				PartPose.ZERO
		);
		fierySword.addOrReplaceChild(
				"sword_guard",
				CubeListBuilder.create()
						.texOffs(16, 44)
						.addBox(-1.0F, -3.0F, -4.0F, 2.0F, 6.0F, 2.0F),
				PartPose.ZERO
		);
		fierySword.addOrReplaceChild(
				"sword_blade",
				CubeListBuilder.create()
						.texOffs(0, 56)
						.addBox(-0.5F, -1.5F, -15.0F, 1.0F, 3.0F, 11.0F),
				PartPose.ZERO
		);
		fierySword.addOrReplaceChild(
				"sword_tip",
				CubeListBuilder.create()
						.texOffs(30, 56)
						.addBox(-0.5F, -1.0F, -18.0F, 1.0F, 2.0F, 3.0F),
				PartPose.ZERO
		);

		PartDefinition leftArm = root.addOrReplaceChild(
				"left_arm",
				CubeListBuilder.create()
						.texOffs(52, 20)
						.addBox(0.0F, -1.0F, -2.0F, 4.0F, 9.0F, 4.0F),
				PartPose.offset(4.0F, 7.0F, 0.0F)
		);

		PartDefinition fieryShield = leftArm.addOrReplaceChild(
				"fiery_shield",
				CubeListBuilder.create(),
				PartPose.offset(2.0F, 5.0F, -3.2F)
		);
		fieryShield.addOrReplaceChild(
				"shield_plate",
				CubeListBuilder.create()
						.texOffs(0, 76)
						.addBox(-4.5F, -5.5F, -1.0F, 9.0F, 11.0F, 2.0F),
				PartPose.ZERO
		);
		fieryShield.addOrReplaceChild(
				"shield_boss",
				CubeListBuilder.create()
						.texOffs(28, 76)
						.addBox(-2.0F, -2.5F, -2.0F, 4.0F, 5.0F, 1.0F),
				PartPose.ZERO
		);
		fieryShield.addOrReplaceChild(
				"shield_handle",
				CubeListBuilder.create()
						.texOffs(44, 76)
						.addBox(-1.0F, -2.0F, 1.0F, 2.0F, 4.0F, 2.0F),
				PartPose.ZERO
		);

		return LayerDefinition.create(mesh, 128, 128);
	}

	private static float smoothstep(float x) {
		x = Math.clamp(x, 0.0F, 1.0F);
		return x * x * (3.0F - 2.0F * x);
	}

	@Override
	public void setupAnim(HyperCreeperRenderState state) {
		super.setupAnim(state);

		float age = state.ageInTicks;
		float walkPos = state.walkAnimationPos;
		float walkSpeed = state.walkAnimationSpeed;

		this.head.y = 6.0F;
		this.head.yRot = state.yRot * ((float) Math.PI / 180.0F);
		this.head.xRot = state.xRot * ((float) Math.PI / 180.0F);
		if (state.charged || state.swelling > 0.0F) {
			this.head.zRot = Mth.sin(age * 1.4F) * 0.07F;
		} else {
			this.head.zRot = 0.0F;
		}

		this.body.yRot = 0.0F;
		this.body.xRot = 0.0F;
		this.body.zRot = 0.0F;
		this.body.xScale = 1.0F;
		this.body.yScale = 1.0F;
		this.body.zScale = 1.0F;

		float t = Math.clamp(state.transformProgress, 0.0F, 1.0F);
		float tSmooth = smoothstep(t);
		float swim = smoothstep(state.swimProgress);
		float kick = Mth.sin(age * 0.65F) * 0.85F;

		if (swim > 0.01F) {
			this.head.xRot -= 1.15F * swim;
			this.head.y += 0.3F * Mth.sin(age * 0.34F) * swim;
		}

		// Subtle torso squash during leg retraction and chest puff during arm emergence
		if (t > 0.0F && t < 0.38F) {
			float squash = Mth.sin((t / 0.38F) * (float) Math.PI);
			this.body.yScale = 1.0F - 0.07F * squash;
			this.head.y = 6.0F + 0.5F * squash;
		}
		if (t > 0.30F && t < 0.72F) {
			float puff = Mth.sin(((t - 0.30F) / 0.42F) * (float) Math.PI);
			this.body.xScale = 1.0F + 0.10F * puff;
		}

		// Rear legs stay permanent and glide smoothly forward once standing upright on 2 legs
		float hindZ = Mth.lerp(tSmooth, 4.0F, 0.5F);
		this.rightHindLeg.z = hindZ;
		this.leftHindLeg.z = hindZ;
		this.rightHindLeg.xRot = Mth.cos(walkPos * 0.6662F) * 1.4F * walkSpeed;
		this.leftHindLeg.xRot = Mth.cos(walkPos * 0.6662F + (float) Math.PI) * 1.4F * walkSpeed;
		if (swim > 0.01F) {
			this.rightHindLeg.xRot = Mth.lerp(swim, this.rightHindLeg.xRot, 0.15F + kick);
			this.leftHindLeg.xRot = Mth.lerp(swim, this.leftHindLeg.xRot, 0.15F - kick);
		}

		// Stage A (t = 0.00 .. 0.38): Front 2 legs tuck & slide smoothly INTO the torso
		float legU = Math.clamp(t / 0.38F, 0.0F, 1.0F);
		if (legU >= 0.99F) {
			this.rightFrontLeg.visible = false;
			this.leftFrontLeg.visible = false;
		} else {
			float legS = smoothstep(legU);
			float legXZ = Mth.lerp(legS, 1.0F, 0.45F);
			float legY = Mth.lerp(legS, 1.0F, 0.15F);
			float rightWalkRot = Mth.cos(walkPos * 0.6662F + (float) Math.PI) * 1.4F * walkSpeed;
			float leftWalkRot = Mth.cos(walkPos * 0.6662F) * 1.4F * walkSpeed;
			if (swim > 0.01F) {
				rightWalkRot = Mth.lerp(swim, rightWalkRot, 0.15F - kick);
				leftWalkRot = Mth.lerp(swim, leftWalkRot, 0.15F + kick);
			}

			this.rightFrontLeg.visible = true;
			this.leftFrontLeg.visible = true;
			this.rightFrontLeg.xScale = legXZ;
			this.rightFrontLeg.yScale = legY;
			this.rightFrontLeg.zScale = legXZ;
			this.leftFrontLeg.xScale = legXZ;
			this.leftFrontLeg.yScale = legY;
			this.leftFrontLeg.zScale = legXZ;
			this.rightFrontLeg.z = Mth.lerp(legS, -4.0F, -0.5F);
			this.leftFrontLeg.z = Mth.lerp(legS, -4.0F, -0.5F);
			this.rightFrontLeg.y = Mth.lerp(legS, 18.0F, 12.5F);
			this.leftFrontLeg.y = Mth.lerp(legS, 18.0F, 12.5F);
			this.rightFrontLeg.xRot = Mth.lerp(legS, rightWalkRot, -0.75F);
			this.leftFrontLeg.xRot = Mth.lerp(legS, leftWalkRot, -0.75F);
		}

		// Stage B (t = 0.30 .. 0.72): 2 arms emerge smoothly UP & OUT from the shoulders
		float armU = Math.clamp((t - 0.30F) / 0.42F, 0.0F, 1.0F);
		if (armU <= 0.01F) {
			this.rightArm.visible = false;
			this.leftArm.visible = false;
			this.fierySword.visible = false;
			this.fieryShield.visible = false;
		} else {
			float armS = smoothstep(armU);
			float pop = 1.0F + 0.12F * Mth.sin(armU * (float) Math.PI);
			float armScale = Mth.lerp(armS, 0.35F, 1.0F) * pop;
			float emergeFlare = Mth.sin(armU * (float) Math.PI);

			this.rightArm.visible = true;
			this.leftArm.visible = true;
			this.rightArm.xScale = armScale;
			this.rightArm.yScale = armScale;
			this.rightArm.zScale = armScale;
			this.leftArm.xScale = armScale;
			this.leftArm.yScale = armScale;
			this.leftArm.zScale = armScale;
			this.rightArm.x = Mth.lerp(armS, -0.5F, -4.0F);
			this.leftArm.x = Mth.lerp(armS, 0.5F, 4.0F);
			float armY = Mth.lerp(armS, 11.5F, 7.0F);
			this.rightArm.y = armY;
			this.leftArm.y = armY;
			this.rightArm.z = 0.0F;
			this.leftArm.z = 0.0F;

			// Stage C (t = 0.64 .. 1.00): Fiery sword & shield ignite & extend into hands
			float gearU = Math.clamp((t - 0.64F) / 0.36F, 0.0F, 1.0F);
			if (gearU <= 0.01F) {
				this.fierySword.visible = false;
				this.fieryShield.visible = false;
			} else {
				float gearS = smoothstep(gearU);
				float gearScale = Mth.lerp(gearS, 0.05F, 1.0F) + 0.10F * Mth.sin(gearU * (float) Math.PI);
				this.fierySword.visible = true;
				this.fieryShield.visible = true;
				this.fierySword.xScale = gearScale;
				this.fierySword.yScale = gearScale;
				this.fierySword.zScale = gearScale;
				this.fieryShield.xScale = gearScale;
				this.fieryShield.yScale = gearScale;
				this.fieryShield.zScale = gearScale;
			}

			float walkSwing = Mth.cos(walkPos * 0.6662F) * 0.45F * walkSpeed;
			float breathe = Mth.sin(age * 0.14F);

			// Right arm + Fiery Sword
			this.rightArm.xRot = -0.35F + walkSwing - 0.35F * emergeFlare + 0.04F * breathe;
			this.rightArm.yRot = 0.0F;
			this.rightArm.zRot = 0.14F + 0.42F * emergeFlare + 0.04F * breathe;
			this.fierySword.xRot = 0.0F;
			this.fierySword.yRot = 0.0F;
			this.fierySword.zRot = 0.0F;

			float s = state.swingProgress;
			if (state.charged && s <= 0.0F) {
				this.rightArm.xRot -= 0.25F;
			}
			if (s > 0.0F) {
				if (s < 0.32F) {
					float p = smoothstep(s / 0.32F);
					this.rightArm.xRot = Mth.lerp(p, -0.35F, -2.15F);
					this.rightArm.zRot = Mth.lerp(p, 0.14F, 0.32F);
					this.rightArm.z = Mth.lerp(p, 0.0F, 0.6F);
					this.body.yRot = Mth.lerp(p, 0.0F, 0.24F);
				} else if (s < 0.68F) {
					float p = smoothstep((s - 0.32F) / 0.36F);
					this.rightArm.xRot = Mth.lerp(p, -2.15F, 0.55F);
					this.rightArm.zRot = Mth.lerp(p, 0.32F, -0.18F);
					this.rightArm.z = Mth.lerp(p, 0.6F, -2.2F);
					this.body.yRot = Mth.lerp(p, 0.24F, -0.30F);
				} else {
					float p = smoothstep((s - 0.68F) / 0.32F);
					this.rightArm.xRot = Mth.lerp(p, 0.55F, -0.35F);
					this.rightArm.zRot = Mth.lerp(p, -0.18F, 0.14F);
					this.rightArm.z = Mth.lerp(p, -2.2F, 0.0F);
					this.body.yRot = Mth.lerp(p, -0.30F, 0.0F);
				}
			}

			// Left arm + Fiery Shield (smoothly raises across chest when blocking)
			float b = smoothstep(state.blockProgress);
			this.leftArm.xRot = Mth.lerp(b, -0.45F - walkSwing * 0.6F - 0.04F * breathe, -0.95F) - 0.35F * emergeFlare;
			this.leftArm.yRot = 0.0F;
			this.leftArm.zRot = Mth.lerp(b, -0.15F - 0.03F * breathe, 0.38F) - 0.42F * emergeFlare;
			this.fieryShield.xRot = Mth.lerp(b, 0.32F, 0.72F);
			this.fieryShield.yRot = Mth.lerp(b, -0.42F, 0.0F);
			this.fieryShield.zRot = 0.0F;

			if (swim > 0.01F && s <= 0.0F && b <= 0.01F) {
				float strokePhase = age * 0.34F;
				float rPull = Mth.sin(strokePhase);
				float rLift = Mth.cos(strokePhase);
				float swimRightX = -1.65F - 1.15F * rPull;
				float swimRightZ = 0.45F + 0.55F * Math.max(0.0F, -rLift);
				this.rightArm.xRot = Mth.lerp(swim, this.rightArm.xRot, swimRightX);
				this.rightArm.zRot = Mth.lerp(swim, this.rightArm.zRot, swimRightZ);

				float lPull = -rPull;
				float lLift = -rLift;
				float swimLeftX = -1.65F - 1.15F * lPull;
				float swimLeftZ = -0.45F - 0.55F * Math.max(0.0F, -lLift);
				this.leftArm.xRot = Mth.lerp(swim, this.leftArm.xRot, swimLeftX);
				this.leftArm.zRot = Mth.lerp(swim, this.leftArm.zRot, swimLeftZ);
			}
		}
	}
}
