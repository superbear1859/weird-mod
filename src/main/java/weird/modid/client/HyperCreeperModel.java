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

	@Override
	public void setupAnim(HyperCreeperRenderState state) {
		super.setupAnim(state);

		float age = state.ageInTicks;
		float walkPos = state.walkAnimationPos;
		float walkSpeed = state.walkAnimationSpeed;

		this.head.yRot = state.yRot * ((float) Math.PI / 180.0F);
		this.head.xRot = state.xRot * ((float) Math.PI / 180.0F);
		if (state.readyToExplode || state.swelling > 0.0F) {
			float jitter = state.swelling > 0.0F ? 0.09F : 0.04F;
			this.head.zRot = Mth.sin(age * 1.4F) * jitter;
		} else {
			this.head.zRot = 0.0F;
		}

		this.body.yRot = 0.0F;
		this.body.xRot = 0.0F;
		this.body.zRot = 0.0F;

		float t = Mth.clamp(state.transformProgress, 0.0F, 1.0F);

		// Rear legs stay permanent and shift slightly forward once standing upright on 2 legs
		float hindZ = Mth.lerp(t, 4.0F, 0.5F);
		this.rightHindLeg.z = hindZ;
		this.leftHindLeg.z = hindZ;
		this.rightHindLeg.xRot = Mth.cos(walkPos * 0.6662F) * 1.4F * walkSpeed;
		this.leftHindLeg.xRot = Mth.cos(walkPos * 0.6662F + (float) Math.PI) * 1.4F * walkSpeed;

		// Front 2 legs visibly retract/pop INTO the body during t = 0.0 .. 0.55
		float legFade = 1.0F - Mth.clamp(t / 0.55F, 0.0F, 1.0F);
		if (legFade <= 0.01F) {
			this.rightFrontLeg.visible = false;
			this.leftFrontLeg.visible = false;
		} else {
			this.rightFrontLeg.visible = true;
			this.leftFrontLeg.visible = true;
			float retract = 1.0F - legFade;
			this.rightFrontLeg.xScale = legFade;
			this.rightFrontLeg.yScale = legFade;
			this.rightFrontLeg.zScale = legFade;
			this.leftFrontLeg.xScale = legFade;
			this.leftFrontLeg.yScale = legFade;
			this.leftFrontLeg.zScale = legFade;
			this.rightFrontLeg.z = Mth.lerp(retract, -4.0F, 0.0F);
			this.leftFrontLeg.z = Mth.lerp(retract, -4.0F, 0.0F);
			this.rightFrontLeg.y = Mth.lerp(retract, 18.0F, 14.0F);
			this.leftFrontLeg.y = Mth.lerp(retract, 18.0F, 14.0F);
			this.rightFrontLeg.xRot = Mth.cos(walkPos * 0.6662F + (float) Math.PI) * 1.4F * walkSpeed * legFade;
			this.leftFrontLeg.xRot = Mth.cos(walkPos * 0.6662F) * 1.4F * walkSpeed * legFade;
		}

		// Upper 2 arms POP OUT from the sides during t = 0.38 .. 1.0 with crisp overshoot
		float armRaw = Mth.clamp((t - 0.38F) / 0.62F, 0.0F, 1.0F);
		if (armRaw <= 0.01F) {
			this.rightArm.visible = false;
			this.leftArm.visible = false;
		} else {
			this.rightArm.visible = true;
			this.leftArm.visible = true;
			float u = armRaw - 1.0F;
			float popScale = Math.max(0.05F, 1.0F + 2.2F * u * u * u + 1.2F * u * u);
			this.rightArm.xScale = popScale;
			this.rightArm.yScale = popScale;
			this.rightArm.zScale = popScale;
			this.leftArm.xScale = popScale;
			this.leftArm.yScale = popScale;
			this.leftArm.zScale = popScale;
			this.rightArm.x = Mth.lerp(armRaw, -1.0F, -4.0F);
			this.leftArm.x = Mth.lerp(armRaw, 1.0F, 4.0F);

			float walkSwing = Mth.cos(walkPos * 0.6662F) * 0.45F * walkSpeed;

			// Right arm + Fiery Sword
			this.rightArm.xRot = -0.35F + walkSwing;
			this.rightArm.yRot = 0.0F;
			this.rightArm.zRot = 0.14F + 0.04F * Mth.sin(age * 0.12F);
			this.fierySword.xRot = 0.0F;
			this.fierySword.yRot = 0.0F;
			this.fierySword.zRot = 0.0F;

			float s = state.swingProgress;
			if (s > 0.0F) {
				if (s < 0.30F) {
					float p = s / 0.30F;
					this.rightArm.xRot = Mth.lerp(p, -0.35F, -2.15F);
					this.rightArm.zRot = Mth.lerp(p, 0.14F, 0.32F);
					this.body.yRot = Mth.lerp(p, 0.0F, 0.24F);
				} else if (s < 0.70F) {
					float p = (s - 0.30F) / 0.40F;
					this.rightArm.xRot = Mth.lerp(p, -2.15F, 0.55F);
					this.rightArm.zRot = Mth.lerp(p, 0.32F, -0.18F);
					this.body.yRot = Mth.lerp(p, 0.24F, -0.30F);
				} else {
					float p = (s - 0.70F) / 0.30F;
					this.rightArm.xRot = Mth.lerp(p, 0.55F, -0.35F);
					this.rightArm.zRot = Mth.lerp(p, -0.18F, 0.14F);
					this.body.yRot = Mth.lerp(p, -0.30F, 0.0F);
				}
			}

			// Left arm + Fiery Shield (smoothly raises across chest when blocking)
			float b = Mth.clamp(state.blockProgress, 0.0F, 1.0F);
			this.leftArm.xRot = Mth.lerp(b, -0.45F - walkSwing * 0.6F, -0.95F);
			this.leftArm.yRot = 0.0F;
			this.leftArm.zRot = Mth.lerp(b, -0.15F, 0.38F);
			this.fieryShield.xRot = Mth.lerp(b, 0.32F, 0.72F);
			this.fieryShield.yRot = Mth.lerp(b, -0.42F, 0.0F);
			this.fieryShield.zRot = 0.0F;
		}
	}
}
