package weird.modid.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

import weird.modid.WandConfig;
import weird.modid.client.WardenGlovesRenderHelper;
import weird.modid.item.ModItems;

/**
 * Replaces the flat first-person gauntlet sprites (Warden Gloves & Blaze Gauntlets) with BOTH gloved player hands
 * raised together and trembling slightly while charging up.
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class FirstPersonHandsAndItemsRendererMixin {
	@Shadow
	private void submitPlayerArm(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			float equipProgress,
			float swingProgress,
			InteractionHand hand,
			HumanoidArm arm,
			PlayerRenderState playerRenderState
	) {
	}

	@Unique
	private static float weirdMod$getWardenChargeProgress(
			AvatarRenderState avatarState,
			FirstPersonHandsAndItemsRenderState handsState,
			float partialTick
	) {
		if (!avatarState.isUsingItem || handsState.useItemRemainingTicks <= 0 || avatarState.useItemHand == null) {
			return 0.0F;
		}
		boolean usingMain = avatarState.useItemHand == InteractionHand.MAIN_HAND;
		ItemStack activeStack = usingMain ? handsState.mainHandItem : handsState.offHandItem;
		if (!WardenGlovesRenderHelper.isAnyGauntlet(activeStack)) {
			return 0.0F;
		}
		int useDuration = usingMain ? handsState.mainHandUseDuration : handsState.offHandUseDuration;
		float elapsed = useDuration - (handsState.useItemRemainingTicks - partialTick + 1.0F);
		float chargeTicks = activeStack.is(ModItems.BLAZE_GAUNTLETS)
				? (float) WandConfig.getBlazeChargeTicks()
				: (float) WandConfig.getWardenChargeTicks();
		return Math.clamp(elapsed / Math.max(1.0F, chargeTicks), 0.0F, 1.0F);
	}

	@Unique
	private void weirdMod$renderWardenGloveArm(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			float equipProgress,
			float swingProgress,
			InteractionHand hand,
			HumanoidArm arm,
			PlayerRenderState playerRenderState,
			float chargeProgress,
			float ageInTicks
	) {
		poseStack.pushPose();
		float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
		// Ready fighting stance bringing both gloved hands into view
		poseStack.translate(side * -0.06F, 0.05F, -0.04F);
		if (chargeProgress > 0.0F) {
			float ease = 1.0F - (1.0F - chargeProgress) * (1.0F - chargeProgress);
			float shakeX = chargeProgress > 0.08F
					? Mth.sin(ageInTicks * 2.2F + side * 1.5F) * 0.014F * chargeProgress
					: 0.0F;
			float shakeY = chargeProgress > 0.08F
					? Mth.cos(ageInTicks * 2.6F) * 0.010F * chargeProgress
					: 0.0F;
			poseStack.translate(side * (-0.15F * ease) + shakeX, 0.12F * ease + shakeY, -0.14F * ease);
			poseStack.rotateDegrees(Axis.XP, 10.0F * ease);
			poseStack.rotateDegrees(Axis.YP, side * 12.0F * ease);
			poseStack.rotateDegrees(Axis.ZP, side * -8.0F * ease);
		}
		this.submitPlayerArm(
				poseStack,
				submitNodeCollector,
				packedLight,
				equipProgress,
				swingProgress,
				hand,
				arm,
				playerRenderState
		);
		poseStack.popPose();
	}

	@Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
	private void weirdMod$replaceGloveItemWithArm(
			PlayerRenderState playerRenderState,
			FirstPersonHandsAndItemsRenderState handsState,
			float partialTick,
			float xRot,
			InteractionHand hand,
			float swingProgress,
			ItemStack itemStack,
			float equipProgress,
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			CallbackInfo ci
	) {
		if (handsState.isScoping || playerRenderState.avatarRenderState == null) {
			return;
		}
		if (hand == InteractionHand.MAIN_HAND && itemStack.is(ModItems.NERF_GUN) && !handsState.isScoping) {
			AvatarRenderState avatarState = playerRenderState.avatarRenderState;
			float side = avatarState.mainArm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
			poseStack.translate(side * -0.641864F, 0.0F, 0.0F);
			poseStack.rotateDegrees(Axis.YP, side * 10.0F);
			return;
		}
		boolean mainIsGloves = WardenGlovesRenderHelper.isAnyGauntlet(handsState.mainHandItem);
		boolean offIsGloves = WardenGlovesRenderHelper.isAnyGauntlet(handsState.offHandItem);
		if (!mainIsGloves && !offIsGloves) {
			return;
		}

		if (WardenGlovesRenderHelper.isAnyGauntlet(itemStack) || itemStack.isEmpty()) {
			AvatarRenderState avatarState = playerRenderState.avatarRenderState;
			if (!avatarState.isInvisible) {
				boolean isMain = hand == InteractionHand.MAIN_HAND;
				HumanoidArm arm = isMain ? avatarState.mainArm : avatarState.mainArm.getOpposite();
				float effectiveEquip = equipProgress;
				if (itemStack.isEmpty()) {
					effectiveEquip = isMain
							? handsState.offHandSwapScale * (1.0F - Mth.lerp(partialTick, handsState.oldOffHandHeight, handsState.offHandHeight))
							: handsState.mainHandSwapScale * (1.0F - Mth.lerp(partialTick, handsState.oldMainHandHeight, handsState.mainHandHeight));
				}
				float chargeProgress = weirdMod$getWardenChargeProgress(avatarState, handsState, partialTick);
				this.weirdMod$renderWardenGloveArm(
						poseStack,
						submitNodeCollector,
						packedLight,
						effectiveEquip,
						swingProgress,
						hand,
						arm,
						playerRenderState,
						chargeProgress,
						avatarState.ageInTicks
				);
			}
			ci.cancel();
		}
	}

	@Inject(method = "submitHandsWithItems", at = @At("TAIL"))
	private void weirdMod$renderCompanionGlovedArm(
			float partialTick,
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			PlayerRenderState playerRenderState,
			FirstPersonHandsAndItemsRenderState handsState,
			CallbackInfo ci
	) {
		if (handsState.isScoping
				|| playerRenderState.avatarRenderState == null
				|| handsState.handRenderSelection == null
				|| playerRenderState.avatarRenderState.isInvisible) {
			return;
		}
		boolean mainIsGloves = WardenGlovesRenderHelper.isAnyGauntlet(handsState.mainHandItem);
		boolean offIsGloves = WardenGlovesRenderHelper.isAnyGauntlet(handsState.offHandItem);
		if (!mainIsGloves && !offIsGloves) {
			return;
		}

		AvatarRenderState avatarState = playerRenderState.avatarRenderState;
		float chargeProgress = weirdMod$getWardenChargeProgress(avatarState, handsState, partialTick);
		float swing = avatarState.swingAnimation;
		int packedLight = avatarState.lightCoords;

		if (!handsState.handRenderSelection.renderOffHand && (handsState.offHandItem.isEmpty() || offIsGloves)) {
			float offSwing = handsState.attackHand == InteractionHand.OFF_HAND ? swing : 0.0F;
			float offEquip = handsState.offHandItem.isEmpty()
					? handsState.mainHandSwapScale * (1.0F - Mth.lerp(partialTick, handsState.oldMainHandHeight, handsState.mainHandHeight))
					: handsState.offHandSwapScale * (1.0F - Mth.lerp(partialTick, handsState.oldOffHandHeight, handsState.offHandHeight));
			this.weirdMod$renderWardenGloveArm(
					poseStack,
					submitNodeCollector,
					packedLight,
					offEquip,
					offSwing,
					InteractionHand.OFF_HAND,
					avatarState.mainArm.getOpposite(),
					playerRenderState,
					chargeProgress,
					avatarState.ageInTicks
			);
		}
		if (!handsState.handRenderSelection.renderMainHand && (handsState.mainHandItem.isEmpty() || mainIsGloves)) {
			float mainSwing = handsState.attackHand == InteractionHand.MAIN_HAND ? swing : 0.0F;
			float mainEquip = handsState.mainHandItem.isEmpty()
					? handsState.offHandSwapScale * (1.0F - Mth.lerp(partialTick, handsState.oldOffHandHeight, handsState.offHandHeight))
					: handsState.mainHandSwapScale * (1.0F - Mth.lerp(partialTick, handsState.oldMainHandHeight, handsState.mainHandHeight));
			this.weirdMod$renderWardenGloveArm(
					poseStack,
					submitNodeCollector,
					packedLight,
					mainEquip,
					mainSwing,
					InteractionHand.MAIN_HAND,
					avatarState.mainArm,
					playerRenderState,
					chargeProgress,
					avatarState.ageInTicks
			);
		}
	}
}
