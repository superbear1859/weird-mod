package weird.modid.network;

import java.util.UUID;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import weird.modid.WeirdMod;

/**
 * Server-to-client payload synchronizing a player's Weird Guy skin toggle, face mode, and
 * excited expression to modded Fabric multiplayer clients so native client rendering matches
 * the server state for both the local player (including the E inventory view) and other players.
 */
public record WeirdGuySkinSyncPayload(
		UUID playerId,
		boolean skinEnabled,
		byte faceModeOrdinal,
		boolean excited
) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<WeirdGuySkinSyncPayload> TYPE =
			new CustomPacketPayload.Type<>(WeirdMod.id("weird_guy_skin_sync"));

	public static final StreamCodec<FriendlyByteBuf, WeirdGuySkinSyncPayload> STREAM_CODEC = StreamCodec.of(
			(buf, payload) -> {
				buf.writeUUID(payload.playerId);
				buf.writeBoolean(payload.skinEnabled);
				buf.writeByte(payload.faceModeOrdinal);
				buf.writeBoolean(payload.excited);
			},
			buf -> new WeirdGuySkinSyncPayload(
					buf.readUUID(),
					buf.readBoolean(),
					buf.readByte(),
					buf.readBoolean()
			)
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
