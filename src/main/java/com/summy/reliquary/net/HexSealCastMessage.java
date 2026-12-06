package com.summy.reliquary.net;

import com.summy.reliquary.client.ClientRenderHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import com.summy.reliquary.SummyReliquary;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 向每位观察者同步厄咒前摇、爆发及本次是否被标记。 */
public record HexSealCastMessage(int caster, long castTick, Phase phase, Vec3 origin, Vec3 axis, float halfAngle, float range, boolean hit) implements CustomPacketPayload {
	public static final Type<HexSealCastMessage> TYPE = new Type<>(SummyReliquary.id("hex_seal_cast"));
	public static final StreamCodec<RegistryFriendlyByteBuf, HexSealCastMessage> CODEC =
			StreamCodec.of((buffer, message) -> message.encode(buffer), HexSealCastMessage::new);

	public enum Phase { WINDUP, BURST, CANCEL }

	public HexSealCastMessage(FriendlyByteBuf buffer) {
		this(buffer.readVarInt(), buffer.readVarLong(), buffer.readEnum(Phase.class),
				readVector(buffer), readVector(buffer), buffer.readFloat(), buffer.readFloat(), buffer.readBoolean());
	}

	public void encode(FriendlyByteBuf buffer) {
		buffer.writeVarInt(caster);
		buffer.writeVarLong(castTick);
		buffer.writeEnum(phase);
		writeVector(buffer, origin);
		writeVector(buffer, axis);
		buffer.writeFloat(halfAngle);
		buffer.writeFloat(range);
		buffer.writeBoolean(hit);
	}

	private static Vec3 readVector(FriendlyByteBuf buffer) {
		return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
	}

	private static void writeVector(FriendlyByteBuf buffer, Vec3 vector) {
		buffer.writeDouble(vector.x);
		buffer.writeDouble(vector.y);
		buffer.writeDouble(vector.z);
	}

	public void handle(IPayloadContext context) {
		context.enqueueWork(() -> ClientRenderHooks.hexSealCastSink.accept(this));
	}

	@Override
	public Type<HexSealCastMessage> type() {
		return TYPE;
	}
}
