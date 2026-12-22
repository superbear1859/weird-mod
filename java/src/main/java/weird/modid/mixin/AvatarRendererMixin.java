package weird.modid.mixin;

import java.util.IdentityHashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import weird.modid.client.JetpackLayer;
import weird.modid.client.WardenGlovesLayer;
import weird.modid.client.WardenGlovesRenderHelper;
import weird.modid.client.WeirdGuyLayer;
import weird.modid.client.WeirdGuyRenderHelper;
import weird.modid.entity.WeirdGolemEntity;
import weird.modid.item.JetpackItem;

/**
 * Registers the 3D stick-figure, Warden Gloves, and Jetpack render layers, swaps first-person arms for skinny stick arms,
 * adds 3D Warden Gloves onto first-person hands, and tucks pilots neatly inside the Weird Golem's yellow chest cockpit window.
 */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin<AvatarlikeEntity extends Avatar & ClientAvatarEntity>
		extends LivingEntityRenderer<AvatarlikeEntity, AvatarRenderState, PlayerModel> {
	@Unique
	private static final Map<AvatarRenderState, Boolean> WEIRD_MOD$IN_MECH = new IdentityHashMap<>();
	@Unique
	private boolean weirdMod$slim;

	protected AvatarRendererMixin(EntityRendererProvider.Context context, PlayerModel model, float shadowRadius) {
		super(context, model, shadowRadius);
	}

	@Inject(method = "<init>", at = @At("RETURN"))
	private void weirdMod$addWeirdGuyLayer(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
		this.weirdMod$slim = slim;
		this.addLayer(new WeirdGuyLayer(this));
		this.addLayer(new WardenGlovesLayer(this, slim));
		this.addLayer(new JetpackLayer(this));
	}

	@Inject(
			method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
			at = @At("TAIL")
	)
	private void weirdMod$trackMechPilot(
			AvatarlikeEntity entity,
			AvatarRenderState state,
			float partialTick,
			CallbackInfo ci
	) {
		WEIRD_MOD$IN_MECH.put(state, entity.getVehicle() instanceof WeirdGolemEntity);
		ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
		if (JetpackItem.isJetpackStack(chest)) {
			state.chestEquipment = chest.copy();
		}
	}

	@Inject(
			method = "scale(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
			at = @At("TAIL")
	)
	private void weirdMod$tuckPilotIntoCockpit(AvatarRenderState state, PoseStack poseStack, CallbackInfo ci) {
		if (Boolean.TRUE.equals(WEIRD_MOD$IN_MECH.get(state))) {
			poseStack.translate(0.0F, -0.8875F, 0.14F);
			poseStack.scale(0.48F, 0.48F, 0.48F);
		}
	}

	@Unique
	private static boolean weirdMod$isInWeirdGolemMech() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null && mc.player.getVehicle() instanceof WeirdGolemEntity;
	}

	@Inject(method = "renderRightHand", at = @At("HEAD"), cancellable = true)
	private void weirdMod$renderRightStickHand(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			Identifier skinTexture,
			boolean isSleeveVisible,
			CallbackInfo ci
	) {
		if (weirdMod$isInWeirdGolemMech()) {
			ci.cancel();
			return;
		}
		if (trySubmitStickHand(poseStack, submitNodeCollector, packedLight, skinTexture, true)) {
			ci.cancel();
		}
	}

	@Inject(method = "renderLeftHand", at = @At("HEAD"), cancellable = true)
	private void weirdMod$renderLeftStickHand(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			Identifier skinTexture,
			boolean isSleeveVisible,
			CallbackInfo ci
	) {
		if (weirdMod$isInWeirdGolemMech()) {
			ci.cancel();
			return;
		}
		if (trySubmitStickHand(poseStack, submitNodeCollector, packedLight, skinTexture, false)) {
			ci.cancel();
		}
	}

	@Inject(method = "renderRightHand", at = @At("TAIL"))
	private void weirdMod$renderRightStandardGlove(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			Identifier skinTexture,
			boolean isSleeveVisible,
			CallbackInfo ci
	) {
		WardenGlovesRenderHelper.GauntletStyle style = WardenGlovesRenderHelper.getLocalPlayerStyle();
		if (style != WardenGlovesRenderHelper.GauntletStyle.NONE) {
			ModelPart arm = this.getModel().rightArm;
			poseStack.pushPose();
			arm.translateAndRotate(poseStack);
			WardenGlovesRenderHelper.submitStandardGlove(
					poseStack,
					submitNodeCollector,
					packedLight,
					OverlayTexture.NO_OVERLAY,
					true,
					this.weirdMod$slim,
					style
			);
			poseStack.popPose();
		}
	}

	@Inject(method = "renderLeftHand", at = @At("TAIL"))
	private void weirdMod$renderLeftStandardGlove(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			Identifier skinTexture,
			boolean isSleeveVisible,
			CallbackInfo ci
	) {
		WardenGlovesRenderHelper.GauntletStyle style = WardenGlovesRenderHelper.getLocalPlayerStyle();
		if (style != WardenGlovesRenderHelper.GauntletStyle.NONE) {
			ModelPart arm = this.getModel().leftArm;
			poseStack.pushPose();
			arm.translateAndRotate(poseStack);
			WardenGlovesRenderHelper.submitStandardGlove(
					poseStack,
					submitNodeCollector,
					packedLight,
					OverlayTexture.NO_OVERLAY,
					false,
					this.weirdMod$slim,
					style
			);
			poseStack.popPose();
		}
	}

	private static boolean trySubmitStickHand(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			Identifier skinTexture,
			boolean right
	) {
		if (!WeirdGuyRenderHelper.isWeirdGuyTexture(skinTexture)) {
			return false;
		}
		ModelPart arm = right
				? WeirdGuyRenderHelper.getFirstPersonRightArm()
				: WeirdGuyRenderHelper.getFirstPersonLeftArm();
		submitNodeCollector.submitModelPart(
				arm,
				poseStack,
				RenderTypes.entityCutout(skinTexture),
				packedLight,
				OverlayTexture.NO_OVERLAY,
				null
		);
		WardenGlovesRenderHelper.GauntletStyle style = WardenGlovesRenderHelper.getLocalPlayerStyle();
		if (style != WardenGlovesRenderHelper.GauntletStyle.NONE) {
			poseStack.pushPose();
			arm.translateAndRotate(poseStack);
			WardenGlovesRenderHelper.submitWeirdGuyFirstPersonGlove(
					poseStack,
					submitNodeCollector,
					packedLight,
					OverlayTexture.NO_OVERLAY,
					right,
					style
			);
			poseStack.popPose();
		}
		return true;
	}
}
