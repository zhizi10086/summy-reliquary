package com.summy.reliquary.net;

import com.summy.reliquary.client.ClientRenderHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** 向每位观察者同步厄咒前摇、爆发及本次是否被标记。 */
public record HexSealCastMessage(int caster, long castTick, Phase phase, Vec3 origin, Vec3 axis, float halfAngle, float range, boolean hit) {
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

	public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
		NetworkEvent.Context context = contextSupplier.get();
		ClientRenderHooks.hexSealCastSink.accept(this);
		context.setPacketHandled(true);
	}
}
