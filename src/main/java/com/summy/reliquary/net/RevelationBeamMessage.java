package com.summy.reliquary.net;

import com.summy.reliquary.client.ClientRenderHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** 蓄力或发射的姿态快照。剩余时间为零时撤掉对应特效。 */
public record RevelationBeamMessage(long id, Vec3 origin, Vec3 direction, float length, float radius,
		int remainingTicks, int kind, int caster, int chargeTicks, int ageTicks) {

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

	public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
		NetworkEvent.Context context = contextSupplier.get();
		context.enqueueWork(() -> ClientRenderHooks.beamSink.accept(this));
		context.setPacketHandled(true);
	}
}
