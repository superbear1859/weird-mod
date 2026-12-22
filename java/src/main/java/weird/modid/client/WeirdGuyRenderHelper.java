package weird.modid.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;

import weird.modid.SkinConfig;
import weird.modid.WeirdMod;

/**
 * Shared textures, expression selector, and lazily baked 3D Weird Guy models.
 */
public final class WeirdGuyRenderHelper {
	public static final ClientAsset.Texture RESTING_ASSET =
			new ClientAsset.ResourceTexture(WeirdMod.id("entity/player/weird_guy_resting"));
	public static final ClientAsset.Texture EXCITED_ASSET =
			new ClientAsset.ResourceTexture(WeirdMod.id("entity/player/weird_guy_excited"));

	public static final Identifier RESTING_TEXTURE = RESTING_ASSET.texturePath();
	public static final Identifier EXCITED_TEXTURE = EXCITED_ASSET.texturePath();

	private static WeirdGuyModel model;
	private static ArmorModelSet<WeirdGuyArmorModel> armorModels;
	private static ModelPart firstPersonRightArm;
	private static ModelPart firstPersonLeftArm;

	private WeirdGuyRenderHelper() {
	}

	public static boolean shouldShowExcitedFace(LocalPlayer player) {
		return shouldShowExcitedFace(player, SkinConfig.getFaceMode());
	}

	public static boolean shouldShowExcitedFace(LocalPlayer player, SkinConfig.FaceMode mode) {
		SkinConfig.FaceMode effective = mode != null ? mode : SkinConfig.FaceMode.AUTO;
		return switch (effective) {
			case EXCITED -> true;
			case RESTING -> false;
			case AUTO -> !player.onGround()
					|| player.isSwinging()
					|| player.hurtTime > 0
					|| player.isOnFire()
					|| JetpackClientController.isLocalThrusting()
					|| (player.isUsingItem() && WardenGlovesRenderHelper.isAnyGauntlet(player.getUseItem()));
		};
	}

	public static ClientAsset.Texture getTextureForPlayer(LocalPlayer player) {
		return shouldShowExcitedFace(player) ? EXCITED_ASSET : RESTING_ASSET;
	}

	public static ClientAsset.Texture getTextureForPlayer(LocalPlayer player, SkinConfig.FaceMode mode) {
		return shouldShowExcitedFace(player, mode) ? EXCITED_ASSET : RESTING_ASSET;
	}

	public static boolean isWeirdGuyTexture(Identifier texture) {
		return RESTING_TEXTURE.equals(texture) || EXCITED_TEXTURE.equals(texture);
	}

	public static boolean isExcitedTexture(Identifier texture) {
		return EXCITED_TEXTURE.equals(texture);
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

	public static WeirdGuyArmorModel getArmorModel(EquipmentSlot slot) {
		if (armorModels == null) {
			armorModels = WeirdGuyArmorModel.createArmorModelSet();
		}
		return armorModels.get(slot);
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
