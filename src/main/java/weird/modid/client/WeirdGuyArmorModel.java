package weird.modid.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/**
 * Custom-fitted armor model scaled and pivoted to match The Weird Guy's 3D stick-figure proportions.
 */
public class WeirdGuyArmorModel extends HumanoidModel<AvatarRenderState> {
	public WeirdGuyArmorModel(ModelPart root) {
		super(root);
	}

	public static ArmorModelSet<WeirdGuyArmorModel> createArmorModelSet() {
		ArmorModelSet<MeshDefinition> vanilla =
				PlayerModel.createArmorMeshSet(new CubeDeformation(0.5F), new CubeDeformation(1.0F));
		return new ArmorModelSet<>(
				bakeArmorSlot(createWeirdGuyHelmetMesh()),
				bakeArmorSlot(vanilla.chest()),
				bakeArmorSlot(vanilla.legs()),
				bakeArmorSlot(vanilla.feet())
		);
	}

	private static WeirdGuyArmorModel bakeArmorSlot(MeshDefinition mesh) {
		return new WeirdGuyArmorModel(LayerDefinition.create(mesh, 64, 32).bakeRoot());
	}

	private static MeshDefinition createWeirdGuyHelmetMesh() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		PartDefinition head = root.addOrReplaceChild(
				"head",
				CubeListBuilder.create()
						.texOffs(0, 0)
						.addBox(-4.0F, -20.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(1.0F)),
				PartPose.ZERO
		);
		head.addOrReplaceChild(
				"hat",
				CubeListBuilder.create()
						.texOffs(32, 0)
						.addBox(-4.0F, -20.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(1.5F)),
				PartPose.ZERO
		);

		CubeListBuilder empty = CubeListBuilder.create();
		root.addOrReplaceChild("body", empty, PartPose.ZERO);
		root.addOrReplaceChild("right_arm", empty, PartPose.ZERO);
		root.addOrReplaceChild("left_arm", empty, PartPose.ZERO);
		root.addOrReplaceChild("right_leg", empty, PartPose.ZERO);
		root.addOrReplaceChild("left_leg", empty, PartPose.ZERO);
		return mesh;
	}

	@Override
	public void setupAnim(AvatarRenderState state) {
		this.resetPose();

		head.y = 2.0F;
		head.xScale = 1.12F;
		head.yScale = 0.64F;
		head.zScale = 0.82F;

		body.y = 2.0F;
		body.xScale = 0.62F;
		body.yScale = 0.82F;
		body.zScale = 0.72F;

		// Vanilla armor arms are offset inward from the pivot by +/-1.0, so shift pivots to stay centered on stick arms.
		rightArm.x = -1.96F;
		rightArm.y = 4.6F;
		rightArm.xScale = 0.44F;
		rightArm.yScale = 0.78F;
		rightArm.zScale = 0.44F;

		leftArm.x = 1.96F;
		leftArm.y = 4.6F;
		leftArm.xScale = 0.44F;
		leftArm.yScale = 0.78F;
		leftArm.zScale = 0.44F;

		rightLeg.x = -1.2F;
		rightLeg.y = 12.0F;
		rightLeg.xScale = 0.48F;
		rightLeg.yScale = 0.96F;
		rightLeg.zScale = 0.48F;

		leftLeg.x = 1.2F;
		leftLeg.y = 12.0F;
		leftLeg.xScale = 0.48F;
		leftLeg.yScale = 0.96F;
		leftLeg.zScale = 0.48F;

		WeirdGuyModel.applyLimbPose(state, head, body, rightArm, leftArm, rightLeg, leftLeg);
	}
}
