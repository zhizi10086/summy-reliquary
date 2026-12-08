package com.summy.reliquary.net;

import com.summy.reliquary.client.ClientRenderHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import com.summy.reliquary.SummyReliquary;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.concurrent.ThreadLocalRandom;

/** 同步投枪撞闪与终斩的结算位置、范围和观察者相关的表现参数。 */
public record WeaponBurstMessage(Kind kind, int casterId, Vec3 center, double radius, Vec3 normal, float seed) implements CustomPacketPayload {
	public enum Kind {
		SHADOW_FINISHER(10), SPEAR_SURFACE(12), SPEAR_ENTITY(12);

		private final int durationTicks;

		Kind(int durationTicks) {
			this.durationTicks = durationTicks;
		}

		public int durationTicks() {
			return durationTicks;
		}
	}

	public static final Type<WeaponBurstMessage> TYPE = new Type<>(SummyReliquary.id("weapon_burst"));
	public static final StreamCodec<RegistryFriendlyByteBuf, WeaponBurstMessage> CODEC =
			StreamCodec.of((buffer, message) -> message.encode(buffer), WeaponBurstMessage::new);

	public WeaponBurstMessage(FriendlyByteBuf buffer) {
		this(buffer.readEnum(Kind.class), buffer.readVarInt(),
				new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()), buffer.readDouble(),
				new Vec3(buffer.readFloat(), buffer.readFloat(), buffer.readFloat()), buffer.readFloat());
	}

	public void encode(FriendlyByteBuf buffer) {
		buffer.writeEnum(kind);
		buffer.writeVarInt(casterId);
		buffer.writeDouble(center.x);
		buffer.writeDouble(center.y);
		buffer.writeDouble(center.z);
		buffer.writeDouble(radius);
		buffer.writeFloat((float) normal.x);
		buffer.writeFloat((float) normal.y);
		buffer.writeFloat((float) normal.z);
		buffer.writeFloat(seed);
	}

	public static void broadcast(ServerPlayer caster, Kind kind, Vec3 center, double radius, Vec3 normal) {
		var message = new WeaponBurstMessage(kind, caster.getId(), center, radius, normal,
				ThreadLocalRandom.current().nextFloat(64F));
		double viewDistance = radius + 64.0D;
		for (ServerPlayer observer : caster.serverLevel().players()) {
			if (observer == caster || observer.distanceToSqr(center) <= viewDistance * viewDistance) {
				ReliquaryNetworking.sendWeaponBurst(observer, message);
			}
		}
	}

	public void handle(IPayloadContext context) {
		context.enqueueWork(() -> ClientRenderHooks.weaponBurstSink.accept(this));
	}

	@Override
	public Type<WeaponBurstMessage> type() {
		return TYPE;
	}
}
