package weird.modid.polymer;

import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Brightness;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import weird.modid.WeirdMod;
import weird.modid.entity.PrimedFireTntEntity;

/**
 * Renders lit {@link PrimedFireTntEntity} as a true full-size 3D Fire TNT cube with authentic
 * flashing fuse pulses and pre-detonation swell for 100% vanilla clients (replacing the Note Block
 * fallback state that Polymer block entities otherwise show inside vanilla PrimedTnt).
 */
public final class PrimedFireTntPolymerVisuals extends ElementHolder {
	private static final ItemStack FIRE_TNT_CUBE = createModelStack("mob/fire_tnt_primed");
	private static final ItemStack FIRE_TNT_FLASH = createModelStack("mob/fire_tnt_flash");

	private final PrimedFireTntEntity tnt;
	private final ItemDisplayElement cube;
	private boolean lastFlash;
	private float lastScale = 1.0F;

	public PrimedFireTntPolymerVisuals(PrimedFireTntEntity tnt) {
		this.tnt = tnt;
		this.cube = new ItemDisplayElement(FIRE_TNT_CUBE);
		this.cube.setItemDisplayContext(ItemDisplayContext.NONE);
		this.cube.setOffset(new Vec3(0.0, 0.5, 0.0));
		this.cube.setTeleportDuration(1);
		this.cube.setInterpolationDuration(1);
		this.cube.setViewRange(1.5F);
		this.addElement(this.cube);
		syncVisualState();
	}

	private static ItemStack createModelStack(String modelPath) {
		ItemStack stack = new ItemStack(Items.PAPER);
		stack.set(DataComponents.ITEM_MODEL, WeirdMod.id(modelPath));
		return stack;
	}

	@Override
	public boolean startWatching(ServerGamePacketListenerImpl player) {
		if (WeirdModPolymer.hasModdedClient(player)) {
			return false;
		}
		return super.startWatching(player);
	}

	@Override
	protected void onTick() {
		if (this.tnt.isRemoved()) {
			this.destroy();
			return;
		}
		syncVisualState();
		super.onTick();
	}

	private void syncVisualState() {
		int fuse = this.tnt.getFuse();
		boolean flash = (fuse / 5) % 2 == 0;
		if (flash != this.lastFlash) {
			this.lastFlash = flash;
			this.cube.setItem(flash ? FIRE_TNT_FLASH : FIRE_TNT_CUBE);
			this.cube.setBrightness(flash ? Brightness.FULL_BRIGHT : null);
		}

		float scale = 1.0F;
		if (fuse < 10) {
			float f = 1.0F - (Math.max(0, fuse) / 10.0F);
			f = Math.clamp(f, 0.0F, 1.0F);
			f = f * f;
			f = f * f;
			scale = 1.0F + f * 0.35F;
		}
		if (Math.abs(scale - this.lastScale) > 0.005F) {
			this.lastScale = scale;
			this.cube.setScale(new Vector3f(scale, scale, scale));
			this.cube.startInterpolationIfDirty();
		}
	}
}
