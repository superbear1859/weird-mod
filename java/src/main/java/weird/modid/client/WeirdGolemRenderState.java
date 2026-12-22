package weird.modid.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Crackiness;

/**
 * Render state carrying excited/attack animation flags, crackiness level, and cockpit pilot state for Weird Golem.
 */
public class WeirdGolemRenderState extends LivingEntityRenderState {
	public int excitedTicks;
	public float excitedTime;
	public int chaosAnimType;
	public boolean hasPilot;
	public Crackiness.Level crackiness = Crackiness.Level.NONE;
}
