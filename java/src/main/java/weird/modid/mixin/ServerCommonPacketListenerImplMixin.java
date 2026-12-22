package weird.modid.mixin;

import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import weird.modid.entity.WeirdGolemEntity;
import weird.modid.item.WeirdGuyMaskManager;
import weird.modid.polymer.WeirdModPolymer;

/**
 * Per-viewer outbound packet rewriter for vanilla multiplayer clients:
 * <ul>
 *   <li>Hides vanilla Steve/Alex body ({@code FLAG_INVISIBLE = 0x20}) and tags owner-only Weird Guy
 *       avatar parts without applying any {@code INVISIBILITY} potion effect.</li>
 *   <li>Scales modded Weird Golem pilots to {@code 0.34x} visually for vanilla watchers so their
 *       head sits dead-center inside the circular chest cockpit window.</li>
 * </ul>
 */
@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class ServerCommonPacketListenerImplMixin {
	@ModifyVariable(
			method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V",
			at = @At("HEAD"),
			argsOnly = true
	)
	private Packet<?> weirdMod$hideWeirdGuyVanillaBodyOnWire(Packet<?> packet) {
		boolean checkWeirdGuy = WeirdGuyMaskManager.hasAnyHiddenVanillaPlayers();
		boolean checkModdedPilots = WeirdGolemEntity.hasAnyModdedPilots();
		if (!checkWeirdGuy && !checkModdedPilots) {
			return packet;
		}
		if ((Object) this instanceof ServerGamePacketListenerImpl gameListener
				&& !WeirdModPolymer.hasModdedClient(gameListener.player)) {
			Packet<?> out = packet;
			if (checkWeirdGuy) {
				out = WeirdGuyMaskManager.rewriteEntityDataPacket(gameListener.player, out);
			}
			if (checkModdedPilots) {
				out = WeirdGolemEntity.rewritePilotScaleAttributePacket(out);
			}
			return out;
		}
		return packet;
	}
}
