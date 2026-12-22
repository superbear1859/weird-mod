package weird.modid.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import weird.modid.WeirdMod;
import weird.modid.entity.HyperCreeperEntity;

/**
 * Renders the transforming orange-red Hyper Creeper with its fiery glow overlay and classic Creeper swell-flash.
 */
public class HyperCreeperRenderer
		extends MobRenderer<HyperCreeperEntity, HyperCreeperRenderState, HyperCreeperModel> {
	private static final Identifier TEXTURE =
			WeirdMod.id("textures/entity/hyper_creeper/hyper_creeper.png");

	public HyperCreeperRenderer(EntityRendererProvider.Context context) {
		super(context, new HyperCreeperModel(HyperCreeperModel.createBodyLayer().bakeRoot()), 0.5F);
		this.addLayer(new HyperCreeperGlowLayer(this));
	}

	@Override
	public HyperCreeperRenderState createRenderState() {
		return new HyperCreeperRenderState();
	}

	@Override
	public void extractRenderState(HyperCreeperEntity entity, HyperCreeperRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.transformProgress = entity.getTransformProgress(partialTick);
		state.blockProgress = entity.getBlockProgress(partialTick);
		state.swingProgress = entity.getSwingProgress(partialTick);
		state.swelling = entity.getSwelling(partialTick);
		state.chargeHits = entity.getChargeHits();
		state.charged = entity.isCharged();
		state.swimProgress = entity.getSwimProgress(partialTick);
	}

	@Override
	protected void setupRotations(
			HyperCreeperRenderState state,
			PoseStack poseStack,
			float bodyRot,
			float scale
	) {
		super.setupRotations(state, poseStack, bodyRot, scale);
		float s = Math.clamp(state.swimProgress, 0.0F, 1.0F);
		float swim = s * s * (3.0F - 2.0F * s);
		if (swim > 0.001F) {
			poseStack.translate(0.0F, 0.52F * swim, 0.45F * swim);
			poseStack.rotateDegrees(Axis.XP, -74.0F * swim);
			poseStack.rotateDegrees(Axis.YP, Mth.sin(state.ageInTicks * 0.34F) * 14.0F * swim);
		}
	}

	@Override
	protected void scale(HyperCreeperRenderState state, PoseStack poseStack) {
		float g = state.swelling;
		if (g > 0.0F) {
			float h = 1.0F + Mth.sin(g * 100.0F) * g * 0.01F;
			g = Math.clamp(g, 0.0F, 1.0F);
			g *= g;
			g *= g;
			float i = (1.0F + g * 0.4F) * h;
			float j = (1.0F + g * 0.1F) / h;
			poseStack.scale(i, j, i);
		} else if (state.charged) {
			float pulse = 0.5F + 0.5F * Mth.sin(state.ageInTicks * 0.55F);
			float xz = 1.0F + 0.09F * pulse;
			float y = 1.0F - 0.04F * pulse;
			poseStack.scale(xz, y, xz);
		} else if (state.chargeHits > 0) {
			float amp = Math.min(0.04F, 0.02F * state.chargeHits);
			float pulse = 0.5F + 0.5F * Mth.sin(state.ageInTicks * 0.35F);
			poseStack.scale(1.0F + amp * pulse, 1.0F, 1.0F + amp * pulse);
		}
	}

	@Override
	protected float getWhiteOverlayProgress(HyperCreeperRenderState state) {
		float g = state.swelling;
		if (g > 0.0F) {
			return (int) (g * 10.0F) % 2 == 0 ? 0.0F : Math.clamp(g, 0.5F, 1.0F);
		}
		if (state.charged) {
			return ((int) (state.ageInTicks * 0.5F)) % 3 == 0 ? 0.45F : 0.0F;
		}
		return 0.0F;
	}

	@Override
	public Identifier getTextureLocation(HyperCreeperRenderState state) {
		return TEXTURE;
	}
}
