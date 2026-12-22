package weird.modid.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

import weird.modid.item.ModItems;

/**
 * True 3D skinny stick-figure model with giant comic head and angry 3D V-eyebrows.
 */
public class WeirdGuyModel extends EntityModel<AvatarRenderState> {
	private final ModelPart head;
	private final ModelPart eyebrowLeft;
	private final ModelPart eyebrowRight;
	private final ModelPart body;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;

	public WeirdGuyModel(ModelPart root) {
		super(root, RenderTypes::entityCutout);
		this.head = root.getChild("head");
		this.eyebrowLeft = this.head.getChild("eyebrow_left");
		this.eyebrowRight = this.head.getChild("eyebrow_right");
		this.body = root.getChild("body");
		this.rightArm = root.getChild("right_arm");
		this.leftArm = root.getChild("left_arm");
		this.rightLeg = root.getChild("right_leg");
		this.leftLeg = root.getChild("left_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		PartDefinition head = root.addOrReplaceChild(
				"head",
				CubeListBuilder.create()
						.texOffs(0, 0)
						.addBox(-5.0F, -12.0F, -3.5F, 10.0F, 12.0F, 7.0F),
				PartPose.offset(0.0F, 2.0F, 0.0F)
		);

		head.addOrReplaceChild(
				"eyebrow_left",
				CubeListBuilder.create()
						.texOffs(40, 0)
						.addBox(-0.55F, -3.8F, -0.55F, 1.1F, 4.0F, 1.1F),
				PartPose.offsetAndRotation(0.0F, -11.4F, -3.25F, 0.0F, 0.0F, -0.64F)
		);

		head.addOrReplaceChild(
				"eyebrow_right",
				CubeListBuilder.create()
						.texOffs(40, 0)
						.addBox(-0.55F, -3.8F, -0.55F, 1.1F, 4.0F, 1.1F),
				PartPose.offsetAndRotation(0.0F, -11.4F, -3.25F, 0.0F, 0.0F, 0.64F)
		);

		root.addOrReplaceChild(
				"body",
				CubeListBuilder.create()
						.texOffs(0, 22)
						.addBox(-2.5F, 0.0F, -1.5F, 5.0F, 10.0F, 3.0F),
				PartPose.offset(0.0F, 2.0F, 0.0F)
		);

		root.addOrReplaceChild(
				"right_arm",
				CubeListBuilder.create()
						.texOffs(40, 0)
						.addBox(-0.7F, -0.5F, -0.7F, 1.4F, 10.5F, 1.4F),
				PartPose.offset(-2.4F, 4.0F, 0.0F)
		);

		root.addOrReplaceChild(
				"left_arm",
				CubeListBuilder.create()
						.texOffs(40, 0)
						.addBox(-0.7F, -0.5F, -0.7F, 1.4F, 10.5F, 1.4F),
				PartPose.offset(2.4F, 4.0F, 0.0F)
		);

		root.addOrReplaceChild(
				"right_leg",
				CubeListBuilder.create()
						.texOffs(40, 0)
						.addBox(-0.75F, 0.0F, -0.75F, 1.5F, 12.0F, 1.5F),
				PartPose.offset(-1.2F, 12.0F, 0.0F)
		);

		root.addOrReplaceChild(
				"left_leg",
				CubeListBuilder.create()
						.texOffs(40, 0)
						.addBox(-0.75F, 0.0F, -0.75F, 1.5F, 12.0F, 1.5F),
				PartPose.offset(1.2F, 12.0F, 0.0F)
		);

		return LayerDefinition.create(mesh, 64, 64);
	}

	public static ModelPart createFirstPersonArm(boolean right) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild(
				"arm",
				CubeListBuilder.create()
						.texOffs(40, 0)
						.addBox(-1.0F, -2.0F, -1.0F, 2.0F, 12.0F, 2.0F),
				PartPose.rotation(0.0F, 0.0F, right ? 0.1F : -0.1F)
		);
		return LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("arm");
	}

	@Override
	public void setupAnim(AvatarRenderState state) {
		super.setupAnim(state);

		boolean excited = state.skin != null
				&& state.skin.body() != null
				&& WeirdGuyRenderHelper.isExcitedTexture(state.skin.body().texturePath());
		float baseAngle = excited ? 0.54F : 0.64F;
		float twitch = (excited ? 0.05F : 0.03F) * Mth.sin(state.ageInTicks * (excited ? 0.45F : 0.14F));
		eyebrowLeft.zRot = -(baseAngle + twitch);
		eyebrowRight.zRot = baseAngle + twitch;
		if (excited) {
			eyebrowLeft.y += 0.35F;
			eyebrowRight.y += 0.35F;
		}

		applyLimbPose(state, head, body, rightArm, leftArm, rightLeg, leftLeg);
	}

	public static void applyLimbPose(
			AvatarRenderState state,
			ModelPart head,
			ModelPart body,
			ModelPart rightArm,
			ModelPart leftArm,
			ModelPart rightLeg,
			ModelPart leftLeg
	) {
		head.yRot = state.yRot * ((float) Math.PI / 180.0F);
		head.xRot = state.xRot * ((float) Math.PI / 180.0F);

		float walkPos = state.walkAnimationPos;
		float walkSpeed = state.walkAnimationSpeed;
		rightLeg.xRot = Mth.cos(walkPos * 0.6662F) * 1.35F * walkSpeed;
		leftLeg.xRot = Mth.cos(walkPos * 0.6662F + (float) Math.PI) * 1.35F * walkSpeed;
		rightArm.xRot = Mth.cos(walkPos * 0.6662F + (float) Math.PI) * 1.4F * walkSpeed;
		leftArm.xRot = Mth.cos(walkPos * 0.6662F) * 1.4F * walkSpeed;

		float idleSway = 0.03F * Mth.cos(state.ageInTicks * 0.09F);
		rightArm.zRot = 0.22F + idleSway;
		leftArm.zRot = -0.22F - idleSway;
		rightLeg.zRot = 0.11F;
		leftLeg.zRot = -0.11F;

		if (!state.rightHandItemStack.isEmpty()) {
			rightArm.xRot = rightArm.xRot * 0.5F - 0.31415927F;
		}
		if (!state.leftHandItemStack.isEmpty()) {
			leftArm.xRot = leftArm.xRot * 0.5F - 0.31415927F;
		}
		if (!state.isPassenger) {
			if (state.rightHandItemStack.is(ModItems.NERF_GUN)) {
				rightArm.xRot = -1.4708F + head.xRot;
				rightArm.yRot = Math.clamp(head.yRot, -0.9F, 0.75F) - 0.3F;
				rightArm.zRot = 0.0F;
			}
			if (state.leftHandItemStack.is(ModItems.NERF_GUN)) {
				leftArm.xRot = -1.4708F + head.xRot;
				leftArm.yRot = Math.clamp(head.yRot, -0.75F, 0.9F) + 0.3F;
				leftArm.zRot = 0.0F;
			}
		}

		if (state.swingAnimation > 0.0F) {
			float swing = state.swingAnimation;
			ModelPart activeArm = state.mainArm == HumanoidArm.LEFT ? leftArm : rightArm;
			float armSide = state.mainArm == HumanoidArm.LEFT ? -1.0F : 1.0F;
			if (state.getMainHandItemStack().is(ModItems.INFINITY_QUAKE_SWORD)) {
				// Overhead wind-up -> heavy downward ground slam -> smooth recovery.
				if (swing < 0.35F) {
					float t = swing / 0.35F;
					activeArm.xRot = Mth.lerp(t, activeArm.xRot, -2.7F);
					body.xRot = Mth.lerp(t, 0.0F, -0.15F);
				} else if (swing < 0.65F) {
					float t = (swing - 0.35F) / 0.30F;
					activeArm.xRot = Mth.lerp(t, -2.7F, 0.95F);
					body.xRot = Mth.lerp(t, -0.15F, 0.45F);
				} else {
					float t = (swing - 0.65F) / 0.35F;
					activeArm.xRot = Mth.lerp(t, 0.95F, activeArm.xRot);
					body.xRot = Mth.lerp(t, 0.45F, 0.0F);
				}
			} else {
				float sinSwing = Mth.sin(swing * (float) Math.PI);
				activeArm.xRot -= sinSwing * 1.6F;
				body.yRot = sinSwing * 0.2F * armSide;
			}
		}

		JetpackClientController.applyFlightPose(state, rightArm, leftArm, rightLeg, leftLeg);
		WardenGlovesRenderHelper.applyArmPose(state, head, rightArm, leftArm);

		if (state.isPassenger) {
			rightLeg.xRot = -1.4137167F;
			leftLeg.xRot = -1.4137167F;
			rightLeg.yRot = 0.314F;
			leftLeg.yRot = -0.314F;
			rightArm.xRot -= 0.62831855F;
			leftArm.xRot -= 0.62831855F;
		}

		if (state.isCrouching) {
			body.xRot = 0.45F;
			head.y += 4.0F;
			body.y += 3.0F;
			rightArm.y += 3.0F;
			leftArm.y += 3.0F;
			rightArm.xRot += 0.35F;
			leftArm.xRot += 0.35F;
			rightLeg.z += 3.6F;
			leftLeg.z += 3.6F;
			rightLeg.y += 0.2F;
			leftLeg.y += 0.2F;
		}
	}

	public void translateToBody(PoseStack poseStack) {
		this.root().translateAndRotate(poseStack);
		this.body.translateAndRotate(poseStack);
	}

	public void translateToArm(HumanoidArm arm, PoseStack poseStack) {
		this.root().translateAndRotate(poseStack);
		ModelPart armPart = arm == HumanoidArm.LEFT ? this.leftArm : this.rightArm;
		armPart.translateAndRotate(poseStack);
	}

	public void translateToHand(AvatarRenderState state, HumanoidArm arm, PoseStack poseStack) {
		this.setupAnim(state);
		this.root().translateAndRotate(poseStack);
		ModelPart armPart = arm == HumanoidArm.LEFT ? this.leftArm : this.rightArm;
		armPart.translateAndRotate(poseStack);
		// Cancel vanilla ItemInHandLayer's +/-1.0 Steve arm box X-offset and snug grip onto the thin stick tip.
		float xCancel = (arm == HumanoidArm.RIGHT ? 1.0F : -1.0F) / 16.0F;
		poseStack.translate(xCancel, -0.5F / 16.0F, 1.2F / 16.0F);
	}
}
