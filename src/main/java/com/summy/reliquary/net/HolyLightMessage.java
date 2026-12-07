package com.summy.reliquary.net;

import com.summy.reliquary.client.ClientRenderHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** 救恩锁定的进度快照及圣光、救恩共用的落光事件。 */
public record HolyLightMessage(long id, Phase phase, ResourceLocation dimension, int entityId, UUID target,
		Vec3 from, Vec3 to, int progress, int duration) {

	public enum Phase { LOCK, CANCEL, SALVATION, HOLY }

	public HolyLightMessage(FriendlyByteBuf buffer) {
		this(buffer.readVarLong(), buffer.readEnum(Phase.class), buffer.readResourceLocation(), buffer.readVarInt(),
				buffer.readBoolean() ? buffer.readUUID() : null, readPoint(buffer), readPoint(buffer),
				buffer.readVarInt(), buffer.readVarInt());
	}

	public void encode(FriendlyByteBuf buffer) {
		buffer.writeVarLong(id);
		buffer.writeEnum(phase);
		buffer.writeResourceLocation(dimension);
		buffer.writeVarInt(entityId);
		buffer.writeBoolean(target != null);
		if (target != null) buffer.writeUUID(target);
		writePoint(buffer, from);
		writePoint(buffer, to);
		buffer.writeVarInt(progress);
		buffer.writeVarInt(duration);
	}

	private static Vec3 readPoint(FriendlyByteBuf buffer) {
		return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
	}

	private static void writePoint(FriendlyByteBuf buffer, Vec3 point) {
		buffer.writeDouble(point.x);
		buffer.writeDouble(point.y);
		buffer.writeDouble(point.z);
	}

	public void handle(Supplier<NetworkEvent.Context> supplier) {
		NetworkEvent.Context context = supplier.get();
		ClientRenderHooks.holyLightSink.accept(this);
		context.setPacketHandled(true);
	}
}
