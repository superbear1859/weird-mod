package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

import weird.modid.entity.WeirdGolemEntity;
import weird.modid.item.QuakeSlamManager;

/**
 * Triggers the Infinity Quake Sword ground slam whenever the player attacks in air, on blocks, or on mobs,
 * and forwards empty-hand mech swings to Weird Golem's full-strength punch.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
	@Shadow
	public ServerPlayer player;

	@Inject(method = "handlePunch", at = @At("RETURN"))
	private void weirdMod$onAirSwing(ServerboundPunchPacket packet, CallbackInfo ci) {
		QuakeSlamManager.triggerSlam(player, player.getMainHandItem());
		if (player.getMainHandItem().isEmpty()
				&& player.getVehicle() instanceof WeirdGolemEntity golem
				&& golem.isAlive()) {
			golem.performPilotHandPunch(player, null);
		}
	}

	@Inject(method = "handleAttack", at = @At("RETURN"))
	private void weirdMod$onEntityAttack(ServerboundAttackPacket packet, CallbackInfo ci) {
		QuakeSlamManager.triggerSlam(player, player.getMainHandItem());
	}

	@Inject(method = "handlePlayerAction", at = @At("RETURN"))
	private void weirdMod$onBlockSwing(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
		if (packet.getAction() == ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK) {
			QuakeSlamManager.triggerSlam(player, player.getMainHandItem());
			if (player.getMainHandItem().isEmpty()
					&& player.getVehicle() instanceof WeirdGolemEntity golem
					&& golem.isAlive()) {
				golem.performPilotHandPunch(player, null);
			}
		}
	}
}
