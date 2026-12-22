package weird.modid.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import weird.modid.WeirdMod;

/**
 * Sent by the client when middle-clicking while piloting a Weird Golem mech to fire its ranged laser.
 */
public record WeirdGolemFirePayload() implements CustomPacketPayload {
	public static final WeirdGolemFirePayload INSTANCE = new WeirdGolemFirePayload();
	public static final CustomPacketPayload.Type<WeirdGolemFirePayload> TYPE =
			new CustomPacketPayload.Type<>(WeirdMod.id("weird_golem_fire"));
	public static final StreamCodec<RegistryFriendlyByteBuf, WeirdGolemFirePayload> STREAM_CODEC =
			StreamCodec.unit(INSTANCE);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
