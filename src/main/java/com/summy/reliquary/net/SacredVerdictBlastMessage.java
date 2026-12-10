package com.summy.reliquary.net;

import com.summy.reliquary.client.ClientRenderHooks;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import com.summy.reliquary.SummyReliquary;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 同步裁决的锁定爆点、实际判定半径和施法阶段。 */
public record SacredVerdictBlastMessage(long castId, Phase phase, Vec3 center, double radius, Direction hitFace) implements CustomPacketPayload {
	public static final int WINDUP_TICKS = 8;
	public enum Phase { WINDUP, BURST, CANCEL }

	public static final Type<SacredVerdictBlastMessage> TYPE = new Type<>(SummyReliquary.id("sacred_verdict_blast"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SacredVerdictBlastMessage> CODEC =
			StreamCodec.of((buffer, message) -> message.encode(buffer), SacredVerdictBlastMessage::new);

	public SacredVerdictBlastMessage(FriendlyByteBuf buffer) {
		this(buffer.readVarLong(), buffer.readEnum(Phase.class),
				new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()), buffer.readDouble(),
				buffer.readBoolean() ? buffer.readEnum(Direction.class) : null);
	}

	public void encode(FriendlyByteBuf buffer) {
		buffer.writeVarLong(castId);
		buffer.writeEnum(phase);
		buffer.writeDouble(center.x);
		buffer.writeDouble(center.y);
		buffer.writeDouble(center.z);
		buffer.writeDouble(radius);
		buffer.writeBoolean(hitFace != null);
		if (hitFace != null) buffer.writeEnum(hitFace);
	}

	public void handle(IPayloadContext context) {
		context.enqueueWork(() -> ClientRenderHooks.verdictBlastSink.accept(this));
	}

	@Override
	public Type<SacredVerdictBlastMessage> type() {
		return TYPE;
	}
}
