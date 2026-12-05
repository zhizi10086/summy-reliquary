package com.summy.reliquary.net;

import com.summy.reliquary.client.ClientRenderHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import com.summy.reliquary.SummyReliquary;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 成功施放后同步一次命中点和爆炸半径。 */
public record SacredVerdictBlastMessage(Vec3 center, float radius) implements CustomPacketPayload {
	public static final Type<SacredVerdictBlastMessage> TYPE = new Type<>(SummyReliquary.id("sacred_verdict_blast"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SacredVerdictBlastMessage> CODEC =
			StreamCodec.of((buffer, message) -> message.encode(buffer), SacredVerdictBlastMessage::new);

	public SacredVerdictBlastMessage(FriendlyByteBuf buffer) {
		this(new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()), buffer.readFloat());
	}

	public void encode(FriendlyByteBuf buffer) {
		buffer.writeDouble(center.x);
		buffer.writeDouble(center.y);
		buffer.writeDouble(center.z);
		buffer.writeFloat(radius);
	}

	public void handle(IPayloadContext context) {
		context.enqueueWork(() -> ClientRenderHooks.verdictBlastSink.accept(this));
	}

	@Override
	public Type<SacredVerdictBlastMessage> type() {
		return TYPE;
	}
}
