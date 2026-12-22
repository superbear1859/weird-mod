package weird.modid.polymer;

import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import weird.modid.WeirdMod;
import weird.modid.entity.NerfDartEntity;

/**
 * Renders a true 3D blue-and-orange Nerf Foam Dart oriented tip-first along its exact velocity vector
 * (and frozen cleanly at its impact angle when stuck in blocks) for 100% vanilla clients.
 */
public final class NerfDartPolymerVisuals extends ElementHolder {
	private static final ItemStack DART_3D_STACK = createDartStack();

	private final NerfDartEntity dart;
	private final ItemDisplayElement model;
	private float lastYaw;
	private float lastPitch;
	private boolean hasOrientation;

	public NerfDartPolymerVisuals(NerfDartEntity dart) {
		this.dart = dart;
		this.model = new ItemDisplayElement(DART_3D_STACK);
		this.model.setItemDisplayContext(ItemDisplayContext.NONE);
		this.model.setScale(new org.joml.Vector3f(1.25F, 1.25F, 1.25F));
		this.model.setTeleportDuration(1);
		this.model.setInterpolationDuration(1);
		this.model.setViewRange(1.4F);
		this.addElement(this.model);
		syncOrientation();
	}

	private static ItemStack createDartStack() {
		ItemStack stack = new ItemStack(Items.PAPER);
		stack.set(DataComponents.ITEM_MODEL, WeirdMod.id("mob/nerf_dart_3d"));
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
		if (this.dart.isRemoved()) {
			this.destroy();
			return;
		}
		syncOrientation();
		super.onTick();
	}

	private void syncOrientation() {
		Vec3 vel = this.dart.getDeltaMovement();
		double speedSqr = vel.lengthSqr();
		if (speedSqr > 1.0E-5) {
			double horiz = Math.hypot(vel.x, vel.z);
			this.lastYaw = (float) (Mth.atan2(-vel.x, vel.z) * Mth.RAD_TO_DEG);
			this.lastPitch = (float) (Mth.atan2(-vel.y, horiz) * Mth.RAD_TO_DEG);
			this.hasOrientation = true;
		} else if (!this.hasOrientation) {
			// Fallback to AbstractArrow's stored yaw/pitch (arrow yRot uses -x,z flipped by 180)
			this.lastYaw = -this.dart.getYRot();
			this.lastPitch = -this.dart.getXRot();
			this.hasOrientation = true;
		}
		this.model.setYaw(this.lastYaw);
		this.model.setPitch(this.lastPitch);
	}
}
