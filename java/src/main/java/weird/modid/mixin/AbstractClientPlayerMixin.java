package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import weird.modid.SkinConfig;
import weird.modid.client.ClientSkinSyncCache;
import weird.modid.client.JetpackClientController;
import weird.modid.client.WeirdGuyRenderHelper;

/**
 * Applies The Weird Guy character skin (animated between happy and shocked faces) only when
 * synchronized by a Weird Mod server or explicitly activated locally in singleplayer,
 * and adds a dynamic speed-rush FOV kick during ultra-speed Jetpack flight.
 */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void weirdMod$useWeirdGuySkin(CallbackInfoReturnable<PlayerSkin> cir) {
		AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
		net.minecraft.core.ClientAsset.Texture weirdTexture = null;
		if (ClientSkinSyncCache.isServerSynced()) {
			ClientSkinSyncCache.SyncedSkinState synced = ClientSkinSyncCache.get(self.getUUID());
			if (synced == null || !synced.skinEnabled()) {
				return;
			}
			if (self instanceof LocalPlayer localPlayer) {
				weirdTexture = WeirdGuyRenderHelper.getTextureForPlayer(localPlayer, synced.faceMode());
			} else {
				weirdTexture = synced.excited()
						? WeirdGuyRenderHelper.EXCITED_ASSET
						: WeirdGuyRenderHelper.RESTING_ASSET;
			}
		} else {
			if (!Minecraft.getInstance().isLocalServer()
					|| !SkinConfig.isWeirdGuySkinEnabled()
					|| !(self instanceof LocalPlayer localPlayer)) {
				return;
			}
			weirdTexture = WeirdGuyRenderHelper.getTextureForPlayer(localPlayer);
		}
		PlayerSkin original = cir.getReturnValue();
		cir.setReturnValue(new PlayerSkin(
				weirdTexture,
				original != null ? original.cape() : null,
				original != null ? original.elytra() : null,
				PlayerModelType.SLIM,
				true
		));
	}

	@Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
	private void weirdMod$addJetpackFovRush(
			boolean firstPerson,
			float fovEffectScale,
			CallbackInfoReturnable<Float> cir
	) {
		if ((Object) this instanceof LocalPlayer) {
			float boost = JetpackClientController.getFovBoost();
			if (boost > 0.001F) {
				float current = cir.getReturnValue();
				cir.setReturnValue(Math.min(1.5F, current + boost * fovEffectScale));
			}
		}
	}
}
