package weird.modid.mixin;

import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import weird.modid.item.WeirdGuyMaskManager;
import weird.modid.polymer.WeirdModPolymer;

/**
 * Sets entity shared flag {@code 0x20} (invisible) ONLY on outbound {@code ClientboundSetEntityDataPacket}
 * packets for vanilla multiplayer players wearing the Weird Guy skin — hiding the underlying Steve/Alex
 * body without ever applying an {@code INVISIBILITY} potion status effect to the player.
 */
@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class ServerCommonPacketListenerImplMixin {
	@ModifyVariable(
			method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V",
			at = @At("HEAD"),
			argsOnly = true
	)
	private Packet<?> weirdMod$hideWeirdGuyVanillaBodyOnWire(Packet<?> packet) {
		if (!WeirdGuyMaskManager.hasAnyHiddenVanillaPlayers()) {
			return packet;
		}
		if ((Object) this instanceof ServerGamePacketListenerImpl gameListener
				&& !WeirdModPolymer.hasModdedClient(gameListener.player)) {
			return WeirdGuyMaskManager.rewriteEntityDataPacket(gameListener.player, packet);
		}
		return packet;
	}
}
