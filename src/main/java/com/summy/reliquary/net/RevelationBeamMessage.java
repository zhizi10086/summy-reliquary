package com.summy.reliquary.net;

import com.summy.reliquary.client.ClientRenderHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import com.summy.reliquary.SummyReliquary;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 蓄力或发射的姿态快照。剩余时间为零时撤掉对应特效。 */
public record RevelationBeamMessage(long id, Vec3 origin, Vec3 direction, float length, float radius,
		int remainingTicks, int kind, int caster, int chargeTicks, int ageTicks) implements CustomPacketPayload {

	public static final Type<RevelationBeamMessage> TYPE = new Type<>(SummyReliquary.id("revelation_beam"));
	public static final StreamCodec<RegistryFriendlyByteBuf, RevelationBeamMessage> CODEC =
			StreamCodec.of((buffer, message) -> message.encode(buffer), RevelationBeamMessage::new);

	public RevelationBeamMessage(FriendlyByteBuf buffer) {
		this(buffer.readVarLong(), new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()),
				new Vec3(buffer.readFloat(), buffer.readFloat(), buffer.readFloat()), buffer.readFloat(),
				buffer.readFloat(), buffer.readVarInt(), buffer.readVarInt(),
				buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
	}

	public void encode(FriendlyByteBuf buffer) {
		buffer.writeVarLong(id);
		buffer.writeDouble(origin.x);
		buffer.writeDouble(origin.y);
		buffer.writeDouble(origin.z);
		buffer.writeFloat((float) direction.x);
		buffer.writeFloat((float) direction.y);
		buffer.writeFloat((float) direction.z);
		buffer.writeFloat(length);
		buffer.writeFloat(radius);
		buffer.writeVarInt(remainingTicks);
		buffer.writeVarInt(kind);
		buffer.writeVarInt(caster);
		buffer.writeVarInt(chargeTicks);
		buffer.writeVarInt(ageTicks);
	}

	public RevelationBeamMessage stopped() {
		return new RevelationBeamMessage(id, origin, direction, length, radius, 0, kind, caster, chargeTicks, ageTicks);
	}

	public void handle(IPayloadContext context) {
		context.enqueueWork(() -> ClientRenderHooks.beamSink.accept(this));
	}

	@Override
	public Type<RevelationBeamMessage> type() {
		return TYPE;
	}
}
