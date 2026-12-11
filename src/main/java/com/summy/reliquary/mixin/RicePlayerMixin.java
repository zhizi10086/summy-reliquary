package com.summy.reliquary.mixin;

import com.summy.reliquary.effect.RiceHungerLock;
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
abstract class RicePlayerMixin implements RiceHungerLock.PlayerState {
	@Unique
	private static final EntityDataAccessor<Integer> summyReliquary$riceLock =
			SynchedEntityData.defineId(Player.class, EntityDataSerializers.INT);

	@Inject(method = "defineSynchedData", at = @At("TAIL"))
	private void summyReliquary$defineRiceLock(SynchedEntityData.Builder builder, CallbackInfo ci) {
		builder.define(summyReliquary$riceLock, 0);
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void summyReliquary$bindFoodOwner(CallbackInfo ci) {
		Player player = (Player) (Object) this;
		if (!player.level().isClientSide()) {
			((RiceHungerLock.FoodOwner) player.getFoodData()).summyReliquary$bindFoodOwner(player);
		}
	}

	@Override
	public int summyReliquary$riceLockSeconds() {
		return ((Player) (Object) this).getEntityData().get(summyReliquary$riceLock);
	}

	@Override
	public void summyReliquary$riceLockSeconds(int seconds) {
		((Player) (Object) this).getEntityData().set(summyReliquary$riceLock, seconds);
	}
}
