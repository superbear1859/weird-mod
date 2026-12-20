package weird.modid.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import weird.modid.SkinConfig;
import weird.modid.WeirdMod;
import weird.modid.item.InvisibleArmorHelper;
import weird.modid.item.JetpackItem;

/**
 * Renders the 3D twin-thruster Jetpack with glowing cyan reactor core and animated flame/plasma exhaust cones
 * on both standard player models and The Weird Guy stick-figure model.
 */
public class JetpackLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	private static final Identifier TEXTURE = WeirdMod.id("textures/entity/jetpack.png");
	private static final Identifier GLOW_TEXTURE = WeirdMod.id("textures/entity/jetpack_glow.png");
	private static final int FULL_BRIGHT = 0xF000F0;

	private static ModelPart packBody;
	private static ModelPart normalFlameCone;
	private static ModelPart turboFlameCone;

	public JetpackLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
		super(renderer);
	}

	@Override
	public void submit(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			AvatarRenderState state,
			float yRot,
			float xRot
	) {
		if (!JetpackItem.isJetpackStack(state.chestEquipment)) {
			return;
		}
		if (InvisibleArmorHelper.isArmorHidden(state.chestEquipment)) {
			return;
		}
		if (state.isInvisible && state.isInvisibleToPlayer) {
			return;
		}
		if (WeirdGuyRenderHelper.isWeirdGuy(state) && SkinConfig.getArmorMode() == SkinConfig.ArmorMode.HIDDEN) {
			return;
		}

		ensureModels();
		int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);

		poseStack.pushPose();
		if (WeirdGuyRenderHelper.isWeirdGuy(state)) {
			WeirdGuyModel weirdGuy = WeirdGuyRenderHelper.getModel();
			weirdGuy.setupAnim(state);
			weirdGuy.translateToBody(poseStack);
			poseStack.translate(0.0F, 0.4F / 16.0F, 0.0F);
			poseStack.scale(0.76F, 0.78F, 0.78F);
		} else {
			PlayerModel parent = this.getParentModel();
			parent.root().translateAndRotate(poseStack);
			parent.body.translateAndRotate(poseStack);
		}

		submitNodeCollector.submitModelPart(
				packBody,
				poseStack,
				RenderTypes.entityCutout(TEXTURE),
				packedLight,
				overlay,
				null
		);
		submitNodeCollector.submitModelPart(
				packBody,
				poseStack,
				RenderTypes.eyes(GLOW_TEXTURE),
				FULL_BRIGHT,
				OverlayTexture.NO_OVERLAY,
				null
		);

		if (JetpackClientController.isThrusting(state)) {
			ModelPart cone = JetpackClientController.isTurbo(state) ? turboFlameCone : normalFlameCone;
			submitExhaustCone(poseStack, submitNodeCollector, cone, 3.6F / 16.0F, state.ageInTicks, 0.0F);
			submitExhaustCone(poseStack, submitNodeCollector, cone, -3.6F / 16.0F, state.ageInTicks, 1.7F);
		}
		poseStack.popPose();
	}

	private static void submitExhaustCone(
			PoseStack poseStack,
			SubmitNodeCollector collector,
			ModelPart cone,
			float nozzleX,
			float ageInTicks,
			float phase
	) {
		poseStack.pushPose();
		poseStack.translate(nozzleX, 11.0F / 16.0F, 3.8F / 16.0F);
		float hPulse = 1.0F + 0.35F * Mth.sin(ageInTicks * 2.9F + phase);
		float wPulse = 0.92F + 0.14F * Mth.cos(ageInTicks * 3.4F + phase);
		poseStack.scale(wPulse, hPulse, wPulse);
		collector.submitModelPart(
				cone,
				poseStack,
				RenderTypes.eyes(GLOW_TEXTURE),
				FULL_BRIGHT,
				OverlayTexture.NO_OVERLAY,
				null
		);
		poseStack.popPose();
	}

	private static void ensureModels() {
		if (packBody == null) {
			MeshDefinition mesh = new MeshDefinition();
			PartDefinition root = mesh.getRoot();
			PartDefinition pack = root.addOrReplaceChild("pack", CubeListBuilder.create(), PartPose.ZERO);

			pack.addOrReplaceChild(
					"strap_left",
					CubeListBuilder.create()
							.texOffs(30, 0)
							.addBox(-3.2F, 0.0F, -2.0F, 2.0F, 10.0F, 4.0F, new CubeDeformation(0.28F)),
					PartPose.ZERO
			);
			pack.addOrReplaceChild(
					"strap_right",
					CubeListBuilder.create()
							.texOffs(30, 0)
							.addBox(1.2F, 0.0F, -2.0F, 2.0F, 10.0F, 4.0F, new CubeDeformation(0.28F)),
					PartPose.ZERO
			);
			pack.addOrReplaceChild(
					"chest_buckle",
					CubeListBuilder.create()
							.texOffs(30, 16)
							.addBox(-2.0F, 3.0F, -2.65F, 4.0F, 3.0F, 1.0F),
					PartPose.ZERO
			);
			pack.addOrReplaceChild(
					"center_core",
					CubeListBuilder.create()
							.texOffs(14, 0)
							.addBox(-2.0F, 2.0F, 2.1F, 4.0F, 6.0F, 3.0F),
					PartPose.ZERO
			);
			pack.addOrReplaceChild(
					"left_tank",
					CubeListBuilder.create()
							.texOffs(0, 0)
							.addBox(2.1F, 1.0F, 2.3F, 3.0F, 8.0F, 3.0F),
					PartPose.ZERO
			);
			pack.addOrReplaceChild(
					"right_tank",
					CubeListBuilder.create()
							.texOffs(0, 0)
							.addBox(-5.1F, 1.0F, 2.3F, 3.0F, 8.0F, 3.0F),
					PartPose.ZERO
			);
			pack.addOrReplaceChild(
					"left_nozzle",
					CubeListBuilder.create()
							.texOffs(0, 13)
							.addBox(2.1F, 9.0F, 2.3F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.18F)),
					PartPose.ZERO
			);
			pack.addOrReplaceChild(
					"right_nozzle",
					CubeListBuilder.create()
							.texOffs(0, 13)
							.addBox(-5.1F, 9.0F, 2.3F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.18F)),
					PartPose.ZERO
			);
			pack.addOrReplaceChild(
					"left_fin",
					CubeListBuilder.create()
							.texOffs(14, 11)
							.addBox(0.0F, 0.0F, -1.5F, 1.0F, 4.0F, 3.0F),
					PartPose.offsetAndRotation(5.0F, 3.5F, 3.8F, 0.0F, 0.0F, -0.32F)
			);
			pack.addOrReplaceChild(
					"right_fin",
					CubeListBuilder.create()
							.texOffs(14, 11)
							.addBox(-1.0F, 0.0F, -1.5F, 1.0F, 4.0F, 3.0F),
					PartPose.offsetAndRotation(-5.0F, 3.5F, 3.8F, 0.0F, 0.0F, 0.32F)
			);

			packBody = LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("pack");
		}

		if (normalFlameCone == null) {
			MeshDefinition mesh = new MeshDefinition();
			mesh.getRoot().addOrReplaceChild(
					"cone",
					CubeListBuilder.create()
							.texOffs(0, 22)
							.addBox(-1.0F, 0.0F, -1.0F, 2.0F, 7.0F, 2.0F),
					PartPose.ZERO
			);
			normalFlameCone = LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("cone");
		}

		if (turboFlameCone == null) {
			MeshDefinition mesh = new MeshDefinition();
			mesh.getRoot().addOrReplaceChild(
					"cone",
					CubeListBuilder.create()
							.texOffs(10, 22)
							.addBox(-1.5F, 0.0F, -1.5F, 3.0F, 10.0F, 3.0F),
					PartPose.ZERO
			);
			turboFlameCone = LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("cone");
		}
	}
}
