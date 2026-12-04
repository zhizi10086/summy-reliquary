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
	private static final EntityDataAccessor<Boolean> summyReliquary$shadowHidden =
			SynchedEntityData.defineId(Player.class, EntityDataSerializers.BOOLEAN);
	@Unique
	private static final EntityDataAccessor<Integer> summyReliquary$shadowRetreat =
			SynchedEntityData.defineId(Player.class, EntityDataSerializers.INT);
	@Unique
	private boolean summyReliquary$robeHidden;

	@Inject(method = "defineSynchedData", at = @At("TAIL"), require = 1)
	private void summyReliquary$defineShadow(CallbackInfo ci) {
		summyReliquary$entityData().define(summyReliquary$shadowHidden, false);
		summyReliquary$entityData().define(summyReliquary$shadowRetreat, -1);
	}

	@Override
	public boolean summyReliquary$hidden() {
		return summyReliquary$entityData().get(summyReliquary$shadowHidden);
	}

	@Override
	public void summyReliquary$hidden(boolean hidden) {
		summyReliquary$entityData().set(summyReliquary$shadowHidden, hidden);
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
		return summyReliquary$entityData().get(summyReliquary$shadowRetreat);
	}

	@Override
	public void summyReliquary$retreatTarget(int id) {
		summyReliquary$entityData().set(summyReliquary$shadowRetreat, id);
	}

	@Unique
	private SynchedEntityData summyReliquary$entityData() {
		return ((Player) (Object) this).getEntityData();
	}
}
