package weird.modid.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Unique;

import weird.modid.entity.WeirdGolemEntity;
import weird.modid.item.InvisibleArmorHelper;
import weird.modid.item.JetpackItem;
import weird.modid.item.KnockbackStickManager;
import weird.modid.item.QuakeSlamManager;
import weird.modid.polymer.WeirdModPolymer;

/**
 * Triggers the Infinity Quake Sword ground slam whenever the player attacks in air, on blocks, or on mobs,
 * forwards empty-hand mech swings to Weird Golem's full-strength punch,
 * lets vanilla mech pilots fire Copper Laser beams with F (Swap Offhand),
 * lets players Sneak + Right-Click held Glass-Cloaked gear to toggle visibility in both Survival and Creative,
 * and disables speed rubber-banding while wearing the ultra-speed Jetpack or flying from the Knockback 10000 Stick.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
	@Shadow
	public ServerPlayer player;

	@Shadow
	public abstract void ackBlockChangesUpTo(int sequence);

	@Inject(method = "shouldCheckPlayerMovement", at = @At("HEAD"), cancellable = true)
	private void weirdMod$allowUltraSpeedJetpack(boolean isFallFlying, CallbackInfoReturnable<Boolean> cir) {
		if (JetpackItem.isWearingJetpack(this.player)
				|| KnockbackStickManager.isExemptFromMovementCheck(this.player)) {
			cir.setReturnValue(false);
		}
	}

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

	@Inject(
			method = "handleUseItem",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",
					shift = At.Shift.AFTER
			),
			cancellable = true
	)
	private void weirdMod$onSneakToggleGlassCloakInHand(ServerboundUseItemPacket packet, CallbackInfo ci) {
		if (weirdMod$trySneakToggleGlassCloak(packet.hand())) {
			this.ackBlockChangesUpTo(packet.sequence());
			ci.cancel();
		}
	}

	@Inject(
			method = "handleUseItemOn",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",
					shift = At.Shift.AFTER
			),
			cancellable = true
	)
	private void weirdMod$onSneakToggleGlassCloakOnBlock(ServerboundUseItemOnPacket packet, CallbackInfo ci) {
		if (weirdMod$trySneakToggleGlassCloak(packet.hand())) {
			this.ackBlockChangesUpTo(packet.sequence());
			ci.cancel();
		}
	}

	@Unique
	private boolean weirdMod$trySneakToggleGlassCloak(InteractionHand hand) {
		if (!player.isAlive() || player.isSpectator() || !player.isShiftKeyDown()) {
			return false;
		}
		ItemStack held = player.getItemInHand(hand);
		if (!InvisibleArmorHelper.hasGlassCloak(held)) {
			return false;
		}
		boolean nowHidden = InvisibleArmorHelper.toggleArmorHidden(held);
		player.getInventory().setChanged();
		player.inventoryMenu.broadcastChanges();
		player.containerMenu.sendAllDataToRemote();
		if (player.level() instanceof ServerLevel serverLevel) {
			serverLevel.playSound(
					null,
					player.getX(),
					player.getY(),
					player.getZ(),
					SoundEvents.AMETHYST_BLOCK_CHIME,
					SoundSource.PLAYERS,
					0.85F,
					nowHidden ? 1.45F : 0.85F
			);
		}
		boolean gauntlet = InvisibleArmorHelper.isParticleCloakableGauntlet(held);
		player.sendOverlayMessage(
				Component.literal(
						gauntlet
								? (nowHidden ? "Glass Cloak: Gauntlet Particles HIDDEN" : "Glass Cloak: Gauntlet Particles VISIBLE")
								: (nowHidden ? "Glass Cloak: Armor INVISIBLE" : "Glass Cloak: Armor VISIBLE")
				).withStyle(nowHidden ? ChatFormatting.AQUA : ChatFormatting.GREEN, ChatFormatting.BOLD)
		);
		return true;
	}

	@Inject(
			method = "handlePlayerAction",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",
					shift = At.Shift.AFTER
			),
			cancellable = true
	)
	private void weirdMod$onSwapOffhandMechBeam(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
		if (packet.getAction() == ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND
				&& player.isAlive()
				&& !player.isSpectator()
				&& player.getVehicle() instanceof WeirdGolemEntity golem
				&& golem.isAlive()
				&& golem.getControllingPassenger() == player
				&& !WeirdModPolymer.hasModdedClient(player)) {
			golem.firePilotRangedAttack(player);
			ci.cancel();
		}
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
