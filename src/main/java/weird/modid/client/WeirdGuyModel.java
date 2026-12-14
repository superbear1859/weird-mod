package weird.modid.client;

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

/**
 * True 3D skinny stick-figure model with giant comic head and bouncy 3D V-hair antennae.
 */
public class WeirdGuyModel extends EntityModel<AvatarRenderState> {
	private final ModelPart head;
	private final ModelPart hairLeft;
	private final ModelPart hairRight;
	private final ModelPart body;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;

	public WeirdGuyModel(ModelPart root) {
		super(root, RenderTypes::entityCutout);
		this.head = root.getChild("head");
		this.hairLeft = this.head.getChild("hair_left");
		this.hairRight = this.head.getChild("hair_right");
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
				"hair_left",
				CubeListBuilder.create()
						.texOffs(40, 0)
						.addBox(-0.6F, -5.2F, -0.6F, 1.2F, 5.4F, 1.2F),
				PartPose.offsetAndRotation(0.0F, -11.6F, 0.0F, 0.0F, 0.0F, -0.44F)
		);

		head.addOrReplaceChild(
				"hair_right",
				CubeListBuilder.create()
						.texOffs(40, 0)
						.addBox(-0.6F, -5.2F, -0.6F, 1.2F, 5.4F, 1.2F),
				PartPose.offsetAndRotation(0.0F, -11.6F, 0.0F, 0.0F, 0.0F, 0.44F)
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

		head.yRot = state.yRot * ((float) Math.PI / 180.0F);
		head.xRot = state.xRot * ((float) Math.PI / 180.0F);

		boolean excited = state.skin != null
				&& state.skin.body() != null
				&& WeirdGuyRenderHelper.isExcitedTexture(state.skin.body().texturePath());
		float baseSpread = excited ? 0.56F : 0.42F;
		float wiggle = 0.05F * Mth.sin(state.ageInTicks * (excited ? 0.45F : 0.14F));
		hairLeft.zRot = -(baseSpread + wiggle);
		hairRight.zRot = baseSpread + wiggle;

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

		if (state.swingAnimation > 0.0F) {
			float sinSwing = Mth.sin(state.swingAnimation * (float) Math.PI);
			ModelPart activeArm = state.mainArm == HumanoidArm.LEFT ? leftArm : rightArm;
			float armSide = state.mainArm == HumanoidArm.LEFT ? -1.0F : 1.0F;
			activeArm.xRot -= sinSwing * 1.6F;
			body.yRot = sinSwing * 0.2F * armSide;
		}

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
}
