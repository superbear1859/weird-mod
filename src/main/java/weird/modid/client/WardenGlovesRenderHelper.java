package weird.modid.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

import weird.modid.WeirdMod;
import weird.modid.item.ModItems;

/**
 * Shared 3D Warden Glove geometry, emissive glow submission, and double-handed arm pose helpers
 * for standard wide/slim players and The Weird Guy stick-figure model.
 */
public final class WardenGlovesRenderHelper {
	public static final Identifier TEXTURE = WeirdMod.id("textures/entity/warden_gloves.png");
	public static final Identifier GLOW_TEXTURE = WeirdMod.id("textures/entity/warden_gloves_glow.png");
	private static final int FULL_BRIGHT = 0xF000F0;

	private static ModelPart wideRightGlove;
	private static ModelPart wideLeftGlove;
	private static ModelPart slimRightGlove;
	private static ModelPart slimLeftGlove;
	private static ModelPart weirdGuyThirdRightGlove;
	private static ModelPart weirdGuyThirdLeftGlove;
	private static ModelPart weirdGuyFirstRightGlove;
	private static ModelPart weirdGuyFirstLeftGlove;

	private WardenGlovesRenderHelper() {
	}

	public static boolean isWearingGloves(AvatarRenderState state) {
		return state != null
				&& (state.rightHandItemStack.is(ModItems.WARDEN_GLOVES)
						|| state.leftHandItemStack.is(ModItems.WARDEN_GLOVES));
	}

	public static boolean isChargingGloves(AvatarRenderState state) {
		if (state == null || !state.isUsingItem || state.useItemHand == null) {
			return false;
		}
		HumanoidArm useArm = state.useItemHand.asArm(state.mainArm);
		return (useArm == HumanoidArm.RIGHT && state.rightHandItemStack.is(ModItems.WARDEN_GLOVES))
				|| (useArm == HumanoidArm.LEFT && state.leftHandItemStack.is(ModItems.WARDEN_GLOVES));
	}

	public static boolean isLocalPlayerWearingGloves() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return false;
		}
		return mc.player.getMainHandItem().is(ModItems.WARDEN_GLOVES)
				|| mc.player.getOffhandItem().is(ModItems.WARDEN_GLOVES);
	}

	public static void applyArmPose(
			AvatarRenderState state,
			ModelPart head,
			ModelPart rightArm,
			ModelPart leftArm
	) {
		if (state.isPassenger || !isWearingGloves(state)) {
			return;
		}
		if (isChargingGloves(state)) {
			float tremble = Mth.sin(state.ageInTicks * 1.9F) * 0.055F;
			float yawClamped = Mth.clamp(head.yRot, -0.75F, 0.75F);
			rightArm.xRot = -1.52F + head.xRot + tremble;
			leftArm.xRot = -1.52F + head.xRot - tremble;
			rightArm.yRot = yawClamped - 0.18F;
			leftArm.yRot = yawClamped + 0.18F;
			rightArm.zRot = -0.10F;
			leftArm.zRot = 0.10F;
		} else if (state.swingAnimation <= 0.0F) {
			if (!state.rightHandItemStack.is(ModItems.NERF_GUN)) {
				rightArm.xRot = rightArm.xRot * 0.65F - 0.28F;
			}
			if (!state.leftHandItemStack.is(ModItems.NERF_GUN)) {
				leftArm.xRot = leftArm.xRot * 0.65F - 0.28F;
			}
		}
	}

	public static void submitStandardGlove(
			PoseStack poseStack,
			SubmitNodeCollector collector,
			int packedLight,
			int overlay,
			boolean right,
			boolean slim
	) {
		ModelPart part;
		if (slim) {
			if (right) {
				if (slimRightGlove == null) {
					slimRightGlove = createStandardGlove(true, true);
				}
				part = slimRightGlove;
			} else {
				if (slimLeftGlove == null) {
					slimLeftGlove = createStandardGlove(false, true);
				}
				part = slimLeftGlove;
			}
		} else {
			if (right) {
				if (wideRightGlove == null) {
					wideRightGlove = createStandardGlove(true, false);
				}
				part = wideRightGlove;
			} else {
				if (wideLeftGlove == null) {
					wideLeftGlove = createStandardGlove(false, false);
				}
				part = wideLeftGlove;
			}
		}
		submitGlovePart(part, poseStack, collector, packedLight, overlay);
	}

	public static void submitWeirdGuyThirdPersonGlove(
			PoseStack poseStack,
			SubmitNodeCollector collector,
			int packedLight,
			int overlay,
			boolean right
	) {
		ModelPart part;
		if (right) {
			if (weirdGuyThirdRightGlove == null) {
				weirdGuyThirdRightGlove = createWeirdGuyThirdPersonGlove(true);
			}
			part = weirdGuyThirdRightGlove;
		} else {
			if (weirdGuyThirdLeftGlove == null) {
				weirdGuyThirdLeftGlove = createWeirdGuyThirdPersonGlove(false);
			}
			part = weirdGuyThirdLeftGlove;
		}
		submitGlovePart(part, poseStack, collector, packedLight, overlay);
	}

	public static void submitWeirdGuyFirstPersonGlove(
			PoseStack poseStack,
			SubmitNodeCollector collector,
			int packedLight,
			int overlay,
			boolean right
	) {
		ModelPart part;
		if (right) {
			if (weirdGuyFirstRightGlove == null) {
				weirdGuyFirstRightGlove = createWeirdGuyFirstPersonGlove(true);
			}
			part = weirdGuyFirstRightGlove;
		} else {
			if (weirdGuyFirstLeftGlove == null) {
				weirdGuyFirstLeftGlove = createWeirdGuyFirstPersonGlove(false);
			}
			part = weirdGuyFirstLeftGlove;
		}
		submitGlovePart(part, poseStack, collector, packedLight, overlay);
	}

	private static void submitGlovePart(
			ModelPart part,
			PoseStack poseStack,
			SubmitNodeCollector collector,
			int packedLight,
			int overlay
	) {
		collector.submitModelPart(
				part,
				poseStack,
				RenderTypes.entityCutout(TEXTURE),
				packedLight,
				overlay,
				null
		);
		collector.submitModelPart(
				part,
				poseStack,
				RenderTypes.eyes(GLOW_TEXTURE),
				FULL_BRIGHT,
				OverlayTexture.NO_OVERLAY,
				null
		);
	}

	private static ModelPart createStandardGlove(boolean right, boolean slim) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition glove = root.addOrReplaceChild("glove", CubeListBuilder.create(), PartPose.ZERO);

		if (slim) {
			float armX = right ? -2.0F : -1.0F;
			float coreX = right ? -1.5F : -0.5F;
			glove.addOrReplaceChild(
					"gauntlet",
					CubeListBuilder.create()
							.texOffs(0, 12)
							.addBox(armX, 4.2F, -2.0F, 3.0F, 6.0F, 4.0F, new CubeDeformation(0.45F)),
					PartPose.ZERO
			);
			glove.addOrReplaceChild(
					"bone_cuff",
					CubeListBuilder.create()
							.texOffs(0, 32)
							.addBox(armX, 3.6F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.68F)),
					PartPose.ZERO
			);
			glove.addOrReplaceChild(
					"sonic_core",
					CubeListBuilder.create()
							.texOffs(34, 0)
							.addBox(coreX, 6.6F, -2.0F, 2.0F, 3.0F, 4.0F, new CubeDeformation(0.62F)),
					PartPose.ZERO
			);
			glove.addOrReplaceChild(
					"tendril_main",
					CubeListBuilder.create()
							.texOffs(34, 18)
							.addBox(right ? -3.35F : 2.35F, 4.0F, -1.0F, 1.0F, 3.0F, 2.0F),
					PartPose.ZERO
			);
			glove.addOrReplaceChild(
					"tendril_tip",
					CubeListBuilder.create()
							.texOffs(42, 18)
							.addBox(right ? -3.85F : 2.85F, 3.2F, -0.5F, 1.0F, 2.0F, 1.0F),
					PartPose.ZERO
			);
		} else {
			float armX = right ? -3.0F : -1.0F;
			float coreX = right ? -2.0F : 0.0F;
			glove.addOrReplaceChild(
					"gauntlet",
					CubeListBuilder.create()
							.texOffs(0, 0)
							.addBox(armX, 4.2F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.45F)),
					PartPose.ZERO
			);
			glove.addOrReplaceChild(
					"bone_cuff",
					CubeListBuilder.create()
							.texOffs(0, 24)
							.addBox(armX, 3.6F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.68F)),
					PartPose.ZERO
			);
			glove.addOrReplaceChild(
					"sonic_core",
					CubeListBuilder.create()
							.texOffs(34, 0)
							.addBox(coreX, 6.6F, -2.0F, 2.0F, 3.0F, 4.0F, new CubeDeformation(0.62F)),
					PartPose.ZERO
			);
			glove.addOrReplaceChild(
					"tendril_main",
					CubeListBuilder.create()
							.texOffs(34, 18)
							.addBox(right ? -4.35F : 3.35F, 4.0F, -1.0F, 1.0F, 3.0F, 2.0F),
					PartPose.ZERO
			);
			glove.addOrReplaceChild(
					"tendril_tip",
					CubeListBuilder.create()
							.texOffs(42, 18)
							.addBox(right ? -4.85F : 3.85F, 3.2F, -0.5F, 1.0F, 2.0F, 1.0F),
					PartPose.ZERO
			);
		}

		return LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("glove");
	}

	private static ModelPart createWeirdGuyThirdPersonGlove(boolean right) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition glove = root.addOrReplaceChild("glove", CubeListBuilder.create(), PartPose.ZERO);

		glove.addOrReplaceChild(
				"gauntlet",
				CubeListBuilder.create()
						.texOffs(18, 0)
						.addBox(-1.5F, 5.2F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.18F)),
				PartPose.ZERO
		);
		glove.addOrReplaceChild(
				"bone_cuff",
				CubeListBuilder.create()
						.texOffs(18, 12)
						.addBox(-1.5F, 4.4F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.38F)),
				PartPose.ZERO
		);
		glove.addOrReplaceChild(
				"sonic_core",
				CubeListBuilder.create()
						.texOffs(34, 10)
						.addBox(-1.0F, 7.2F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.32F)),
				PartPose.ZERO
		);
		glove.addOrReplaceChild(
				"tendril_main",
				CubeListBuilder.create()
						.texOffs(34, 18)
						.addBox(right ? -2.55F : 1.55F, 5.0F, -1.0F, 1.0F, 3.0F, 2.0F),
				PartPose.ZERO
		);

		return LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("glove");
	}

	private static ModelPart createWeirdGuyFirstPersonGlove(boolean right) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition glove = root.addOrReplaceChild("glove", CubeListBuilder.create(), PartPose.ZERO);

		glove.addOrReplaceChild(
				"gauntlet",
				CubeListBuilder.create()
						.texOffs(18, 0)
						.addBox(-1.5F, 4.2F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.28F)),
				PartPose.ZERO
		);
		glove.addOrReplaceChild(
				"bone_cuff",
				CubeListBuilder.create()
						.texOffs(18, 12)
						.addBox(-1.5F, 3.6F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.50F)),
				PartPose.ZERO
		);
		glove.addOrReplaceChild(
				"sonic_core",
				CubeListBuilder.create()
						.texOffs(34, 10)
						.addBox(-1.0F, 6.8F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.44F)),
				PartPose.ZERO
		);
		glove.addOrReplaceChild(
				"tendril_main",
				CubeListBuilder.create()
						.texOffs(34, 18)
						.addBox(right ? -2.65F : 1.65F, 4.2F, -1.0F, 1.0F, 3.0F, 2.0F),
				PartPose.ZERO
		);
		glove.addOrReplaceChild(
				"tendril_tip",
				CubeListBuilder.create()
						.texOffs(42, 18)
						.addBox(right ? -3.1F : 2.1F, 3.4F, -0.5F, 1.0F, 2.0F, 1.0F),
				PartPose.ZERO
		);

		return LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("glove");
	}
}
