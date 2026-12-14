package weird.modid.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;

import weird.modid.SkinConfig;
import weird.modid.WeirdMod;

/**
 * Shared textures, expression selector, and lazily baked 3D Weird Guy models.
 */
public final class WeirdGuyRenderHelper {
	public static final ClientAsset.Texture SHOCKED_ASSET =
			new ClientAsset.ResourceTexture(WeirdMod.id("entity/player/weird_guy_shocked"));
	public static final ClientAsset.Texture HAPPY_ASSET =
			new ClientAsset.ResourceTexture(WeirdMod.id("entity/player/weird_guy_happy"));

	public static final Identifier SHOCKED_TEXTURE = SHOCKED_ASSET.texturePath();
	public static final Identifier HAPPY_TEXTURE = HAPPY_ASSET.texturePath();

	private static WeirdGuyModel model;
	private static ModelPart firstPersonRightArm;
	private static ModelPart firstPersonLeftArm;

	private WeirdGuyRenderHelper() {
	}

	public static boolean shouldShowShockedFace(LocalPlayer player) {
		return switch (SkinConfig.getFaceMode()) {
			case SHOCKED -> true;
			case HAPPY -> false;
			case AUTO -> !player.onGround()
					|| player.isSprinting()
					|| player.isSwinging()
					|| player.hurtTime > 0
					|| player.isOnFire()
					|| player.isUsingItem();
		};
	}

	public static ClientAsset.Texture getTextureForPlayer(LocalPlayer player) {
		return shouldShowShockedFace(player) ? SHOCKED_ASSET : HAPPY_ASSET;
	}

	public static boolean isWeirdGuyTexture(Identifier texture) {
		return SHOCKED_TEXTURE.equals(texture) || HAPPY_TEXTURE.equals(texture);
	}

	public static boolean isShockedTexture(Identifier texture) {
		return SHOCKED_TEXTURE.equals(texture);
	}

	public static boolean isWeirdGuy(AvatarRenderState state) {
		return state != null
				&& state.skin != null
				&& state.skin.body() != null
				&& isWeirdGuyTexture(state.skin.body().texturePath());
	}

	public static WeirdGuyModel getModel() {
		if (model == null) {
			model = new WeirdGuyModel(WeirdGuyModel.createBodyLayer().bakeRoot());
		}
		return model;
	}

	public static ModelPart getFirstPersonRightArm() {
		if (firstPersonRightArm == null) {
			firstPersonRightArm = WeirdGuyModel.createFirstPersonArm(true);
		}
		return firstPersonRightArm;
	}

	public static ModelPart getFirstPersonLeftArm() {
		if (firstPersonLeftArm == null) {
			firstPersonLeftArm = WeirdGuyModel.createFirstPersonArm(false);
		}
		return firstPersonLeftArm;
	}
}
