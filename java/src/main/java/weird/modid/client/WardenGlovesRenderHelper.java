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
import net.minecraft.world.item.ItemStack;

import weird.modid.WeirdMod;
import weird.modid.item.ModItems;

/**
 * Shared 3D gauntlet geometry, emissive glow submission, and double-handed arm pose helpers
 * for both Warden Gloves and Blaze Gauntlets on standard wide/slim players and The Weird Guy.
 */
public final class WardenGlovesRenderHelper {
	public enum GauntletStyle {
		NONE(null, null),
		WARDEN(
				WeirdMod.id("textures/entity/warden_gloves.png"),
				WeirdMod.id("textures/entity/warden_gloves_glow.png")
		),
		BLAZE(
				WeirdMod.id("textures/entity/blaze_gauntlets.png"),
				WeirdMod.id("textures/entity/blaze_gauntlets_glow.png")
		);

		public final Identifier texture;
		public final Identifier glowTexture;

		GauntletStyle(Identifier texture, Identifier glowTexture) {
			this.texture = texture;
			this.glowTexture = glowTexture;
		}
	}

	public static final Identifier TEXTURE = GauntletStyle.WARDEN.texture;
	public static final Identifier GLOW_TEXTURE = GauntletStyle.WARDEN.glowTexture;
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

	public static boolean isAnyGauntlet(ItemStack stack) {
		return stack != null && (stack.is(ModItems.WARDEN_GLOVES) || stack.is(ModItems.BLAZE_GAUNTLETS));
	}

	public static GauntletStyle getStyleForStack(ItemStack stack) {
		if (stack == null) {
			return GauntletStyle.NONE;
		}
		if (stack.is(ModItems.WARDEN_GLOVES)) {
			return GauntletStyle.WARDEN;
		}
		if (stack.is(ModItems.BLAZE_GAUNTLETS)) {
			return GauntletStyle.BLAZE;
		}
		return GauntletStyle.NONE;
	}

	public static GauntletStyle getEquippedStyle(AvatarRenderState state) {
		if (state == null) {
			return GauntletStyle.NONE;
		}
		ItemStack mainStack = state.mainArm == HumanoidArm.LEFT ? state.leftHandItemStack : state.rightHandItemStack;
		GauntletStyle mainStyle = getStyleForStack(mainStack);
		if (mainStyle != GauntletStyle.NONE) {
			return mainStyle;
		}
		ItemStack offStack = state.mainArm == HumanoidArm.LEFT ? state.rightHandItemStack : state.leftHandItemStack;
		return getStyleForStack(offStack);
	}

	public static GauntletStyle getLocalPlayerStyle() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return GauntletStyle.NONE;
		}
		GauntletStyle mainStyle = getStyleForStack(mc.player.getMainHandItem());
		if (mainStyle != GauntletStyle.NONE) {
			return mainStyle;
		}
		return getStyleForStack(mc.player.getOffhandItem());
	}

	public static boolean isWearingGloves(AvatarRenderState state) {
		return getEquippedStyle(state) != GauntletStyle.NONE;
	}

	public static boolean isChargingGloves(AvatarRenderState state) {
		if (state == null || !state.isUsingItem || state.useItemHand == null) {
			return false;
		}
		HumanoidArm useArm = state.useItemHand.asArm(state.mainArm);
		ItemStack activeStack = useArm == HumanoidArm.RIGHT ? state.rightHandItemStack : state.leftHandItemStack;
		return isAnyGauntlet(activeStack);
	}

	public static boolean isLocalPlayerWearingGloves() {
		return getLocalPlayerStyle() != GauntletStyle.NONE;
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
			float yawClamped = Math.clamp(head.yRot, -0.75F, 0.75F);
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
			boolean slim,
			GauntletStyle style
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
		submitGlovePart(part, poseStack, collector, packedLight, overlay, style);
	}

	public static void submitWeirdGuyThirdPersonGlove(
			PoseStack poseStack,
			SubmitNodeCollector collector,
			int packedLight,
			int overlay,
			boolean right,
			GauntletStyle style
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
		submitGlovePart(part, poseStack, collector, packedLight, overlay, style);
	}

	public static void submitWeirdGuyFirstPersonGlove(
			PoseStack poseStack,
			SubmitNodeCollector collector,
			int packedLight,
			int overlay,
			boolean right,
			GauntletStyle style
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
		submitGlovePart(part, poseStack, collector, packedLight, overlay, style);
	}

	private static void submitGlovePart(
			ModelPart part,
			PoseStack poseStack,
			SubmitNodeCollector collector,
			int packedLight,
			int overlay,
			GauntletStyle style
	) {
		if (style == null || style == GauntletStyle.NONE) {
			return;
		}
		collector.submitModelPart(
				part,
				poseStack,
				RenderTypes.entityCutout(style.texture),
				packedLight,
				overlay,
				null
		);
		collector.submitModelPart(
				part,
				poseStack,
				RenderTypes.eyes(style.glowTexture),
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
