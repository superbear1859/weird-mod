package weird.modid.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/**
 * Render state carrying leg-to-arm transformation, sword slash, shield block, and boom swell progress.
 */
public class HyperCreeperRenderState extends LivingEntityRenderState {
	public float transformProgress;
	public float blockProgress;
	public float swingProgress;
	public float swelling;
	public int chargeHits;
	public boolean charged;
	public float swimProgress;
}
