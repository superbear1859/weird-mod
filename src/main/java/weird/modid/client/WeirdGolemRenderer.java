package weird.modid.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

import weird.modid.WeirdMod;
import weird.modid.entity.WeirdGolemEntity;

/**
 * Renders The Weird Golem and switches between resting and excited facial/bulb textures.
 */
public class WeirdGolemRenderer
		extends MobRenderer<WeirdGolemEntity, WeirdGolemRenderState, WeirdGolemModel> {
	private static final Identifier TEXTURE_RESTING =
			WeirdMod.id("textures/entity/weird_golem/weird_golem.png");
	private static final Identifier TEXTURE_EXCITED =
			WeirdMod.id("textures/entity/weird_golem/weird_golem_excited.png");

	public WeirdGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new WeirdGolemModel(WeirdGolemModel.createBodyLayer().bakeRoot()), 0.75F);
		this.addLayer(new WeirdGolemCrackinessLayer(this));
	}

	@Override
	public WeirdGolemRenderState createRenderState() {
		return new WeirdGolemRenderState();
	}

	@Override
	public void extractRenderState(WeirdGolemEntity entity, WeirdGolemRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		int ticks = entity.getExcitedTicks();
		state.excitedTicks = ticks;
		state.excitedTime = ticks > 0 ? Math.max(0.0F, ticks - partialTick) : 0.0F;
		state.chaosAnimType = entity.getChaosAnimType();
		state.hasPilot = entity.isVehicle();
		state.crackiness = entity.getCrackiness();
	}

	@Override
	public Identifier getTextureLocation(WeirdGolemRenderState state) {
		return state.excitedTicks > 0 ? TEXTURE_EXCITED : TEXTURE_RESTING;
	}
}
