package weird.modid.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/**
 * Render state carrying excited/attack animation flags and cockpit pilot state for Weird Golem.
 */
public class WeirdGolemRenderState extends LivingEntityRenderState {
	public int excitedTicks;
	public float excitedTime;
	public int chaosAnimType;
	public boolean hasPilot;
}
