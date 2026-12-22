package weird.modid.polymer;

import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Brightness;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import weird.modid.entity.WeirdGolemEntity;
import weird.modid.item.ModItems;
import weird.modid.item.WeirdGuyMaskItem;

/**
 * Polymer Virtual Entity display attachments that dress the vanilla-disguised Weird Golem
 * with Copper Bulb shoulders, a Lightning Rod antenna, and The Weird Guy's reactive comic face.
 * Skipped automatically for singleplayer clients that render the full custom 3D model.
 */
public final class WeirdGolemPolymerVisuals extends ElementHolder {
	private final WeirdGolemEntity golem;
	private final ItemDisplayElement facePlate;
	private final ItemDisplayElement leftShoulder;
	private final ItemDisplayElement rightShoulder;
	private final ItemDisplayElement antenna;
	private final ItemStack restingMask;
	private final ItemStack excitedMask;
	private boolean lastExcited;

	public WeirdGolemPolymerVisuals(WeirdGolemEntity golem) {
		this.golem = golem;
		this.restingMask = new ItemStack(ModItems.WEIRD_GUY_MASK);
		this.excitedMask = new ItemStack(ModItems.WEIRD_GUY_MASK);
		WeirdGuyMaskItem.setExcited(this.excitedMask, true);

		this.facePlate = createPart(this.restingMask, 0.95F);
		this.facePlate.setItemDisplayContext(ItemDisplayContext.HEAD);

		this.leftShoulder = createPart(new ItemStack(Items.COPPER_BULB.weathering().unaffected()), 0.72F);
		this.rightShoulder = createPart(new ItemStack(Items.COPPER_BULB.weathering().unaffected()), 0.72F);
		this.antenna = createPart(new ItemStack(Items.LIGHTNING_ROD.weathering().unaffected()), 0.65F);

		this.addElement(this.facePlate);
		this.addElement(this.leftShoulder);
		this.addElement(this.rightShoulder);
		this.addElement(this.antenna);
		syncTransforms(true);
	}

	private static ItemDisplayElement createPart(ItemStack stack, float scale) {
		ItemDisplayElement el = new ItemDisplayElement(stack);
		el.setItemDisplayContext(ItemDisplayContext.FIXED);
		el.setScale(new Vector3f(scale, scale, scale));
		el.setTeleportDuration(2);
		el.setInterpolationDuration(2);
		return el;
	}

	@Override
	public boolean startWatching(ServerGamePacketListenerImpl player) {
		if (WeirdModPolymer.isSingleplayer(player)) {
			return false;
		}
		return super.startWatching(player);
	}

	@Override
	protected void onTick() {
		if (this.golem.isRemoved() || !this.golem.isAlive()) {
			this.destroy();
			return;
		}
		syncTransforms(false);
		super.onTick();
	}

	private void syncTransforms(boolean force) {
		boolean excited = this.golem.getExcitedTicks() > 0;
		if (force || excited != this.lastExcited) {
			this.lastExcited = excited;
			this.facePlate.setItem(excited ? this.excitedMask : this.restingMask);
			Brightness glow = excited ? Brightness.FULL_BRIGHT : null;
			this.leftShoulder.setBrightness(glow);
			this.rightShoulder.setBrightness(glow);
			float shoulderScale = excited ? 0.80F : 0.72F;
			this.leftShoulder.setScale(new Vector3f(shoulderScale, shoulderScale, shoulderScale));
			this.rightShoulder.setScale(new Vector3f(shoulderScale, shoulderScale, shoulderScale));
		}

		float bodyYaw = this.golem.yBodyRot;
		float rad = bodyYaw * ((float) Math.PI / 180.0F);
		double fwdX = -Mth.sin(rad);
		double fwdZ = Mth.cos(rad);
		double rightX = -Mth.cos(rad);
		double rightZ = -Mth.sin(rad);

		this.facePlate.setYaw(bodyYaw);
		this.facePlate.setOffset(new Vec3(fwdX * 0.20, 2.28, fwdZ * 0.20));

		this.leftShoulder.setYaw(bodyYaw);
		this.leftShoulder.setOffset(new Vec3(-rightX * 0.68, 2.02, -rightZ * 0.68));

		this.rightShoulder.setYaw(bodyYaw);
		this.rightShoulder.setOffset(new Vec3(rightX * 0.68, 2.02, rightZ * 0.68));

		this.antenna.setYaw(bodyYaw);
		this.antenna.setOffset(new Vec3(0.0, 2.86, 0.0));
	}
}
