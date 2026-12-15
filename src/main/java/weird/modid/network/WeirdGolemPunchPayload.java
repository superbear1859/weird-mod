package weird.modid.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import weird.modid.WeirdMod;

/**
 * Sent by the client when left-clicking with an empty hand while piloting a Weird Golem mech
 * so the mech punches with its giant copper arm instead of the pilot's hand swinging.
 */
public record WeirdGolemPunchPayload() implements CustomPacketPayload {
	public static final WeirdGolemPunchPayload INSTANCE = new WeirdGolemPunchPayload();
	public static final CustomPacketPayload.Type<WeirdGolemPunchPayload> TYPE =
			new CustomPacketPayload.Type<>(WeirdMod.id("weird_golem_punch"));
	public static final StreamCodec<RegistryFriendlyByteBuf, WeirdGolemPunchPayload> STREAM_CODEC =
			StreamCodec.unit(INSTANCE);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
