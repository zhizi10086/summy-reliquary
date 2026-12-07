package com.summy.reliquary.mixin;

import com.summy.reliquary.effect.DemonShadow;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class ShadowPlayerMixin implements DemonShadow.State {
	@Unique
	private static final EntityDataAccessor<Byte> summyReliquary$shadowAppearance =
			SynchedEntityData.defineId(Player.class, EntityDataSerializers.BYTE);
	@Unique
	private static final EntityDataAccessor<Integer> summyReliquary$shadowRetreat =
			SynchedEntityData.defineId(Player.class, EntityDataSerializers.INT);
	@Unique
	private boolean summyReliquary$robeHidden;

	@Inject(method = "defineSynchedData", at = @At("TAIL"), require = 1)
	private void summyReliquary$defineShadow(CallbackInfo ci) {
		summyReliquary$entityData().define(summyReliquary$shadowAppearance, (byte) 0);
		summyReliquary$entityData().define(summyReliquary$shadowRetreat, -1);
	}

	@Override
	public DemonShadow.Appearance summyReliquary$appearance() {
		return switch (summyReliquary$entityData().get(summyReliquary$shadowAppearance)) {
			case 1 -> DemonShadow.Appearance.ROBE;
			case 2 -> DemonShadow.Appearance.DASH;
			default -> DemonShadow.Appearance.VISIBLE;
		};
	}

	@Override
	public void summyReliquary$appearance(DemonShadow.Appearance appearance) {
		byte value = switch (appearance) {
			case VISIBLE -> 0;
			case ROBE -> 1;
			case DASH -> 2;
		};
		summyReliquary$entityData().set(summyReliquary$shadowAppearance, value);
	}

	@Override
	public boolean summyReliquary$robeHidden() {
		return summyReliquary$robeHidden;
	}

	@Override
	public void summyReliquary$robeHidden(boolean hidden) {
		summyReliquary$robeHidden = hidden;
	}

	@Override
	public int summyReliquary$retreatTarget() {
		return Math.max(-1, summyReliquary$entityData().get(summyReliquary$shadowRetreat));
	}

	@Override
	public void summyReliquary$retreatTarget(int id) {
		summyReliquary$entityData().set(summyReliquary$shadowRetreat, id);
	}

	@Override
	public int summyReliquary$finishedRetreatTarget() {
		int value = summyReliquary$entityData().get(summyReliquary$shadowRetreat);
		return value < -1 ? ~value : -1;
	}

	@Override
	public void summyReliquary$finishRetreat(int id) {
		// 复用已有的实体追踪值，负值区分自然回隐和目标失效。旧入口仍返回 -1。
		summyReliquary$entityData().set(summyReliquary$shadowRetreat, ~id);
	}

	@Unique
	private SynchedEntityData summyReliquary$entityData() {
		return ((Player) (Object) this).getEntityData();
	}
}
