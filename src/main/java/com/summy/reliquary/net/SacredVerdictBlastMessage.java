package com.summy.reliquary.net;

import com.summy.reliquary.client.ClientRenderHooks;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** 同步裁决的锁定爆点、实际判定半径和施法阶段。 */
public record SacredVerdictBlastMessage(long castId, Phase phase, Vec3 center, double radius, Direction hitFace) {
	public static final int WINDUP_TICKS = 8;
	public enum Phase { WINDUP, BURST, CANCEL }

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

	public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
		NetworkEvent.Context context = contextSupplier.get();
		ClientRenderHooks.verdictBlastSink.accept(this);
		context.setPacketHandled(true);
	}
}
