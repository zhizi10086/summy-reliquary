package com.summy.reliquary.net;

import com.summy.reliquary.client.ClientRenderHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** 成功施放后同步一次命中点和爆炸半径。 */
public record SacredVerdictBlastMessage(Vec3 center, float radius) {
	public SacredVerdictBlastMessage(FriendlyByteBuf buffer) {
		this(new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()), buffer.readFloat());
	}

	public void encode(FriendlyByteBuf buffer) {
		buffer.writeDouble(center.x);
		buffer.writeDouble(center.y);
		buffer.writeDouble(center.z);
		buffer.writeFloat(radius);
	}

	public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
		NetworkEvent.Context context = contextSupplier.get();
		ClientRenderHooks.verdictBlastSink.accept(this);
		context.setPacketHandled(true);
	}
}
