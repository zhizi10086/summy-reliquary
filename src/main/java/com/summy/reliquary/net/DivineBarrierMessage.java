package com.summy.reliquary.net;

import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.client.ClientRenderHooks;
import com.summy.reliquary.effect.DivineBarrierShape;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** 屏障快照、提前收束和实际交点。 */
public record DivineBarrierMessage(long id, Kind kind, Snapshot snapshot, float horizontal, float vertical)
		implements CustomPacketPayload {
	public static final Type<DivineBarrierMessage> TYPE = new Type<>(SummyReliquary.id("divine_barrier"));
	public static final StreamCodec<RegistryFriendlyByteBuf, DivineBarrierMessage> CODEC =
			StreamCodec.of((buffer, message) -> message.encode(buffer), DivineBarrierMessage::decode);

	public enum Kind { SHOW, STOP, BLOCK, BOOST }

	public record Snapshot(UUID owner, DivineBarrierShape shape, int ageTicks, int remainingTicks) {}

	public static DivineBarrierMessage show(long id, UUID owner, DivineBarrierShape shape, int age, int remaining) {
		return new DivineBarrierMessage(id, Kind.SHOW, new Snapshot(owner, shape, age, remaining), 0.0F, 0.0F);
	}

	public static DivineBarrierMessage stop(long id) {
		return new DivineBarrierMessage(id, Kind.STOP, null, 0.0F, 0.0F);
	}

	public static DivineBarrierMessage hit(long id, Kind kind, double horizontal, double vertical) {
		return new DivineBarrierMessage(id, kind, null, (float) horizontal, (float) vertical);
	}

	public static DivineBarrierMessage decode(FriendlyByteBuf buffer) {
		long id = buffer.readVarLong();
		Kind kind = buffer.readEnum(Kind.class);
		return switch (kind) {
			case SHOW -> {
				UUID owner = buffer.readUUID();
				DivineBarrierShape shape = new DivineBarrierShape(
						new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()),
						readVector(buffer), readVector(buffer), readVector(buffer),
						buffer.readFloat(), buffer.readFloat(), buffer.readFloat());
				yield show(id, owner, shape, buffer.readVarInt(), buffer.readVarInt());
			}
			case STOP -> stop(id);
			case BLOCK, BOOST -> hit(id, kind, buffer.readFloat(), buffer.readFloat());
		};
	}

	public void encode(FriendlyByteBuf buffer) {
		buffer.writeVarLong(id);
		buffer.writeEnum(kind);
		switch (kind) {
			case SHOW -> {
				DivineBarrierShape shape = snapshot.shape();
				buffer.writeUUID(snapshot.owner());
				buffer.writeDouble(shape.center().x);
				buffer.writeDouble(shape.center().y);
				buffer.writeDouble(shape.center().z);
				writeVector(buffer, shape.normal());
				writeVector(buffer, shape.right());
				writeVector(buffer, shape.up());
				buffer.writeFloat((float) shape.halfWidth());
				buffer.writeFloat((float) shape.halfHeight());
				buffer.writeFloat((float) shape.curvature());
				buffer.writeVarInt(snapshot.ageTicks());
				buffer.writeVarInt(snapshot.remainingTicks());
			}
			case BLOCK, BOOST -> {
				buffer.writeFloat(horizontal);
				buffer.writeFloat(vertical);
			}
			case STOP -> { }
		}
	}

	private static Vec3 readVector(FriendlyByteBuf buffer) {
		return new Vec3(buffer.readFloat(), buffer.readFloat(), buffer.readFloat());
	}

	private static void writeVector(FriendlyByteBuf buffer, Vec3 value) {
		buffer.writeFloat((float) value.x);
		buffer.writeFloat((float) value.y);
		buffer.writeFloat((float) value.z);
	}

	public void handle(IPayloadContext context) {
		context.enqueueWork(() -> ClientRenderHooks.divineBarrierSink.accept(this));
	}

	@Override
	public Type<DivineBarrierMessage> type() {
		return TYPE;
	}
}
