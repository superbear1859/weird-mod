package weird.modid.polymer;

import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Brightness;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import weird.modid.entity.HyperCreeperEntity;

/**
 * Polymer Virtual Entity display attachments for Hyper Creeper on vanilla clients:
 * a blazing Magma head crest plus pop-out fiery Golden Sword and Shield limbs.
 * Skipped automatically for singleplayer clients that render the custom transforming model.
 */
public final class HyperCreeperPolymerVisuals extends ElementHolder {
	private final HyperCreeperEntity creeper;
	private final ItemDisplayElement crest;
	private final ItemDisplayElement fireSword;
	private final ItemDisplayElement fireShield;

	public HyperCreeperPolymerVisuals(HyperCreeperEntity creeper) {
		this.creeper = creeper;

		this.crest = new ItemDisplayElement(new ItemStack(Items.MAGMA_BLOCK));
		this.crest.setItemDisplayContext(ItemDisplayContext.FIXED);
		this.crest.setScale(new Vector3f(0.56F, 0.24F, 0.56F));
		this.crest.setBrightness(Brightness.FULL_BRIGHT);
		this.crest.setTeleportDuration(2);
		this.crest.setInterpolationDuration(2);

		ItemStack swordStack = new ItemStack(Items.GOLDEN_SWORD);
		swordStack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		this.fireSword = new ItemDisplayElement(swordStack);
		this.fireSword.setItemDisplayContext(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
		this.fireSword.setBrightness(Brightness.FULL_BRIGHT);
		this.fireSword.setTeleportDuration(2);
		this.fireSword.setInterpolationDuration(2);

		ItemStack shieldStack = new ItemStack(Items.SHIELD);
		shieldStack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		this.fireShield = new ItemDisplayElement(shieldStack);
		this.fireShield.setItemDisplayContext(ItemDisplayContext.THIRD_PERSON_LEFT_HAND);
		this.fireShield.setBrightness(Brightness.FULL_BRIGHT);
		this.fireShield.setTeleportDuration(2);
		this.fireShield.setInterpolationDuration(2);

		this.addElement(this.crest);
		this.addElement(this.fireSword);
		this.addElement(this.fireShield);
		syncTransforms();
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
		if (this.creeper.isRemoved() || !this.creeper.isAlive()) {
			this.destroy();
			return;
		}
		syncTransforms();
		super.onTick();
	}

	private void syncTransforms() {
		float bodyYaw = this.creeper.yBodyRot;
		float rad = bodyYaw * ((float) Math.PI / 180.0F);
		double fwdX = -Mth.sin(rad);
		double fwdZ = Mth.cos(rad);
		double rightX = -Mth.cos(rad);
		double rightZ = -Mth.sin(rad);

		this.crest.setYaw(bodyYaw);
		this.crest.setOffset(new Vec3(0.0, 1.72, 0.0));

		boolean armsOut = this.creeper.isArmsOut();
		boolean blocking = this.creeper.isBlocking();
		float armScale = armsOut ? 0.78F : 0.0F;
		float shieldScale = armsOut ? 0.65F : 0.0F;

		this.fireSword.setYaw(bodyYaw);
		this.fireSword.setScale(new Vector3f(armScale, armScale, armScale));
		this.fireSword.setOffset(new Vec3(
				rightX * 0.56 + fwdX * 0.28,
				1.05,
				rightZ * 0.56 + fwdZ * 0.28
		));
		this.fireSword.setLeftRotation(new Quaternionf().rotateX(armsOut ? -0.35F : 0.0F));

		this.fireShield.setYaw(bodyYaw);
		this.fireShield.setScale(new Vector3f(shieldScale, shieldScale, shieldScale));
		double shieldForward = blocking ? 0.48 : 0.20;
		double shieldSide = blocking ? -0.22 : -0.56;
		this.fireShield.setOffset(new Vec3(
				rightX * shieldSide + fwdX * shieldForward,
				blocking ? 1.02 : 0.94,
				rightZ * shieldSide + fwdZ * shieldForward
		));
	}
}
