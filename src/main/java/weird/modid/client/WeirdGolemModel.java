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

import weird.modid.entity.WeirdGolemEntity;

/**
 * Giant lopsided Copper-Bulb Weird Golem model featuring The Weird Guy's head & angry 3D V-eyebrows,
 * one huge copper-bulb hulk arm, one tiny stick arm, and mismatched copper & zig-zag stick legs.
 */
public class WeirdGolemModel extends EntityModel<WeirdGolemRenderState> {
	private final ModelPart head;
	private final ModelPart eyebrowLeft;
	private final ModelPart eyebrowRight;
	private final ModelPart antennaRod;
	private final ModelPart body;
	private final ModelPart cockpitBulb;
	private final ModelPart rightArm;
	private final ModelPart rightFist;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;
	private final ModelPart leftShin;

	public WeirdGolemModel(ModelPart root) {
		super(root, RenderTypes::entityCutout);
		this.head = root.getChild("head");
		this.eyebrowLeft = this.head.getChild("eyebrow_left");
		this.eyebrowRight = this.head.getChild("eyebrow_right");
		this.antennaRod = this.head.getChild("antenna_rod");
		this.body = root.getChild("body");
		this.cockpitBulb = this.body.getChild("cockpit_bulb");
		this.rightArm = root.getChild("right_arm");
		this.rightFist = this.rightArm.getChild("right_fist");
		this.leftArm = root.getChild("left_arm");
		this.rightLeg = root.getChild("right_leg");
		this.leftLeg = root.getChild("left_leg");
		this.leftShin = this.leftLeg.getChild("left_shin");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		// Giant Weird Guy comic head sitting right above the copper collar
		PartDefinition head = root.addOrReplaceChild(
				"head",
				CubeListBuilder.create()
						.texOffs(0, 0)
						.addBox(-6.0F, -13.0F, -4.5F, 12.0F, 13.0F, 9.0F),
				PartPose.offset(0.0F, -11.0F, -1.0F)
		);

		head.addOrReplaceChild(
				"eyebrow_left",
				CubeListBuilder.create()
						.texOffs(72, 72)
						.addBox(-0.6F, -4.2F, -0.6F, 1.2F, 4.4F, 1.2F),
				PartPose.offsetAndRotation(0.0F, -12.3F, -4.15F, 0.0F, 0.0F, -0.62F)
		);

		head.addOrReplaceChild(
				"eyebrow_right",
				CubeListBuilder.create()
						.texOffs(72, 72)
						.addBox(-0.6F, -4.2F, -0.6F, 1.2F, 4.4F, 1.2F),
				PartPose.offsetAndRotation(0.0F, -12.3F, -4.15F, 0.0F, 0.0F, 0.62F)
		);

		PartDefinition antennaRod = head.addOrReplaceChild(
				"antenna_rod",
				CubeListBuilder.create()
						.texOffs(72, 72)
						.addBox(-0.6F, -5.0F, -0.6F, 1.2F, 5.2F, 1.2F),
				PartPose.offsetAndRotation(-3.8F, -12.5F, 1.2F, -0.15F, 0.0F, -0.35F)
		);

		antennaRod.addOrReplaceChild(
				"antenna_bulb",
				CubeListBuilder.create()
						.texOffs(90, 72)
						.addBox(-1.5F, -7.8F, -1.5F, 3.0F, 3.0F, 3.0F),
				PartPose.ZERO
		);

		// Chunky glowing copper-bulb torso + narrow waist + giant lopsided shoulder hump
		PartDefinition body = root.addOrReplaceChild(
				"body",
				CubeListBuilder.create()
						.texOffs(0, 24)
						.addBox(-7.5F, 0.0F, -4.5F, 15.0F, 13.0F, 9.0F),
				PartPose.offset(0.0F, -11.0F, 0.0F)
		);

		body.addOrReplaceChild(
				"waist",
				CubeListBuilder.create()
						.texOffs(50, 24)
						.addBox(-4.5F, 13.0F, -3.0F, 9.0F, 6.0F, 6.0F),
				PartPose.ZERO
		);

		body.addOrReplaceChild(
				"right_hump",
				CubeListBuilder.create()
						.texOffs(82, 24)
						.addBox(-8.5F, -2.5F, -4.0F, 5.0F, 5.0F, 8.0F),
				PartPose.ZERO
		);

		// Solid glowing bulb plate behind the yellow cockpit window (hidden when a pilot climbs inside)
		body.addOrReplaceChild(
				"cockpit_bulb",
				CubeListBuilder.create()
						.texOffs(90, 90)
						.addBox(-4.2F, 2.3F, -4.35F, 8.4F, 8.4F, 1.0F),
				PartPose.ZERO
		);

		// HUGE glowing copper-bulb hulk arm on right side
		PartDefinition rightArm = root.addOrReplaceChild(
				"right_arm",
				CubeListBuilder.create()
						.texOffs(0, 48)
						.addBox(-4.0F, -1.0F, -4.0F, 7.0F, 14.0F, 8.0F),
				PartPose.offset(-10.5F, -10.0F, 0.0F)
		);

		rightArm.addOrReplaceChild(
				"right_fist",
				CubeListBuilder.create()
						.texOffs(32, 48)
						.addBox(-4.5F, 12.0F, -4.5F, 8.0F, 11.0F, 9.0F),
				PartPose.ZERO
		);

		// TINY stick arm on left side
		PartDefinition leftArm = root.addOrReplaceChild(
				"left_arm",
				CubeListBuilder.create()
						.texOffs(72, 72)
						.addBox(-0.8F, 0.0F, -0.8F, 1.6F, 12.0F, 1.6F),
				PartPose.offsetAndRotation(8.0F, -7.0F, 0.0F, 0.0F, 0.0F, -0.35F)
		);

		leftArm.addOrReplaceChild(
				"left_hand",
				CubeListBuilder.create()
						.texOffs(56, 72)
						.addBox(-1.5F, 11.5F, -1.5F, 3.0F, 3.0F, 3.0F),
				PartPose.ZERO
		);

		// THICK stompy copper leg on right
		root.addOrReplaceChild(
				"right_leg",
				CubeListBuilder.create()
						.texOffs(0, 72)
						.addBox(-3.5F, 0.0F, -3.5F, 7.0F, 16.0F, 7.0F),
				PartPose.offset(-4.0F, 8.0F, 0.0F)
		);

		// SKINNY zig-zag stick leg with white comic sneaker on left
		PartDefinition leftLeg = root.addOrReplaceChild(
				"left_leg",
				CubeListBuilder.create()
						.texOffs(72, 72)
						.addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.5F, 2.0F),
				PartPose.offsetAndRotation(3.5F, 8.0F, 0.0F, 0.0F, 0.0F, -0.22F)
		);

		PartDefinition leftShin = leftLeg.addOrReplaceChild(
				"left_shin",
				CubeListBuilder.create()
						.texOffs(72, 72)
						.addBox(-1.0F, 0.0F, -1.0F, 2.0F, 7.5F, 2.0F),
				PartPose.offsetAndRotation(1.8F, 7.6F, 0.0F, 0.0F, 0.0F, 0.25F)
		);

		leftShin.addOrReplaceChild(
				"left_shoe",
				CubeListBuilder.create()
						.texOffs(32, 72)
						.addBox(-2.5F, 5.5F, -3.5F, 5.0F, 3.0F, 6.0F),
				PartPose.ZERO
		);

		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(WeirdGolemRenderState state) {
		super.setupAnim(state);

		this.cockpitBulb.visible = !state.hasPilot;

		boolean excited = state.excitedTicks > 0;
		float age = state.ageInTicks;

		// Head look + goofy sideways comic wobble
		this.head.yRot = state.yRot * ((float) Math.PI / 180.0F);
		this.head.xRot = state.xRot * ((float) Math.PI / 180.0F);
		this.head.zRot = 0.07F * Mth.sin(age * 0.12F) + (excited ? 0.14F * Mth.sin(age * 0.65F) : 0.0F);

		float baseBrow = excited ? 0.50F : 0.62F;
		float browTwitch = (excited ? 0.09F : 0.03F) * Mth.sin(age * (excited ? 0.55F : 0.16F));
		this.eyebrowLeft.zRot = -(baseBrow + browTwitch);
		this.eyebrowRight.zRot = baseBrow + browTwitch;
		this.eyebrowLeft.y = -12.3F + (excited ? 0.45F : 0.0F);
		this.eyebrowRight.y = -12.3F + (excited ? 0.45F : 0.0F);

		this.antennaRod.zRot = -0.35F + (excited ? 0.25F * Mth.sin(age * 0.7F) : 0.06F * Mth.sin(age * 0.15F));

		// Lopsided heavy/bouncy walk cycle
		float walkPos = state.walkAnimationPos;
		float walkSpeed = state.walkAnimationSpeed;
		this.rightLeg.xRot = Mth.cos(walkPos * 0.6F) * 1.15F * walkSpeed;
		this.leftLeg.xRot = Mth.cos(walkPos * 0.6F + (float) Math.PI) * 1.45F * walkSpeed;
		this.leftShin.xRot = Math.max(0.0F, Mth.sin(walkPos * 0.6F) * 0.45F * walkSpeed);

		this.body.zRot = 0.06F * Mth.sin(walkPos * 0.6F) * walkSpeed + 0.04F;
		this.body.xRot = 0.0F;
		this.body.yRot = 0.0F;

		// Tiny left stick arm flaps cheerfully fast
		this.leftArm.xRot = Mth.cos(walkPos * 0.6F) * 1.6F * walkSpeed - 0.15F;
		this.leftArm.zRot = -0.35F - 0.12F * Mth.sin(age * (excited ? 0.65F : 0.14F));

		// Giant right copper-bulb arm swings dramatically
		this.rightArm.xRot = Mth.cos(walkPos * 0.6F + (float) Math.PI) * 1.1F * walkSpeed;
		this.rightArm.yRot = 0.0F;
		this.rightArm.zRot = 0.14F + 0.04F * Mth.cos(age * 0.1F);
		this.rightArm.z = 0.0F;
		this.rightFist.xRot = 0.0F;

		if (excited) {
			float progress = 1.0F - Math.min(1.0F, state.excitedTicks / 28.0F);
			if (state.chaosAnimType == WeirdGolemEntity.CHAOS_PUNCH) {
				// Crisp giant copper-fist haymaker thrust right out across cockpit view
				float p = 1.0F - Math.min(1.0F, state.excitedTicks / 12.0F);
				if (p < 0.22F) {
					float t = p / 0.22F;
					this.rightArm.xRot = Mth.lerp(t, 0.0F, 0.55F);
					this.rightArm.zRot = Mth.lerp(t, 0.14F, 0.35F);
					this.body.yRot = Mth.lerp(t, 0.0F, 0.18F);
				} else if (p < 0.55F) {
					float t = (p - 0.22F) / 0.33F;
					this.rightArm.xRot = Mth.lerp(t, 0.55F, -1.75F);
					this.rightArm.yRot = Mth.lerp(t, 0.0F, 0.38F);
					this.rightArm.zRot = Mth.lerp(t, 0.35F, -0.22F);
					this.rightArm.z = Mth.lerp(t, 0.0F, -3.8F);
					this.body.yRot = Mth.lerp(t, 0.18F, -0.25F);
				} else {
					float t = (p - 0.55F) / 0.45F;
					this.rightArm.xRot = Mth.lerp(t, -1.75F, 0.0F);
					this.rightArm.yRot = Mth.lerp(t, 0.38F, 0.0F);
					this.rightArm.zRot = Mth.lerp(t, -0.22F, 0.14F);
					this.rightArm.z = Mth.lerp(t, -3.8F, 0.0F);
					this.body.yRot = Mth.lerp(t, -0.25F, 0.0F);
				}
			} else if (state.chaosAnimType == WeirdGolemEntity.CHAOS_SNEEZE) {
				// Overhead sneeze wind-up slam
				float slam = progress < 0.35F
						? Mth.lerp(progress / 0.35F, 0.0F, -2.5F)
						: Mth.lerp((progress - 0.35F) / 0.65F, -2.5F, 0.65F);
				this.rightArm.xRot = slam;
				this.body.xRot = progress > 0.35F ? 0.25F * (1.0F - progress) : -0.15F;
			} else if (state.chaosAnimType == WeirdGolemEntity.CHAOS_LASER) {
				// Aim huge copper arm forward & wiggle belly zap
				this.rightArm.xRot = -1.55F + 0.15F * Mth.sin(age * 0.8F);
				this.rightArm.zRot = -0.15F;
			} else {
				// Happy bouncy arms up!
				this.rightArm.xRot = -2.2F + 0.45F * Mth.sin(age * 0.7F);
				this.leftArm.xRot = -2.4F + 0.55F * Mth.cos(age * 0.7F);
				this.rightArm.zRot = 0.45F;
				this.leftArm.zRot = -0.55F;
			}
		}
	}
}
