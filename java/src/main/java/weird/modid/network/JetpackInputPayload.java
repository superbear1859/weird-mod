package weird.modid.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import weird.modid.WeirdMod;

/**
 * Syncs local Jetpack thrust & Hyper-Turbo state to the server for flames, Mach rings, sounds, and speedometer HUD.
 */
public record JetpackInputPayload(boolean thrusting, boolean turbo) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<JetpackInputPayload> TYPE =
			new CustomPacketPayload.Type<>(WeirdMod.id("jetpack_input"));
	public static final StreamCodec<RegistryFriendlyByteBuf, JetpackInputPayload> STREAM_CODEC =
			StreamCodec.of(
					(buf, payload) -> {
						buf.writeBoolean(payload.thrusting());
						buf.writeBoolean(payload.turbo());
					},
					buf -> new JetpackInputPayload(buf.readBoolean(), buf.readBoolean())
			);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
