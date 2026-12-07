package com.summy.reliquary.mixin;

import com.summy.reliquary.effect.SalvationDomain;
import com.summy.reliquary.effect.VengefulSpirit;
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
public abstract class SalvationRangeMixin implements SalvationDomain.RangeState, VengefulSpirit.RangeState {
	@Unique
	private static final EntityDataAccessor<Float> summyReliquary$salvationRadius =
			SynchedEntityData.defineId(Player.class, EntityDataSerializers.FLOAT);
	@Unique
	private static final EntityDataAccessor<Float> summyReliquary$vengefulRadius =
			SynchedEntityData.defineId(Player.class, EntityDataSerializers.FLOAT);

	@Inject(method = "defineSynchedData", at = @At("TAIL"), require = 1)
	private void summyReliquary$defineSalvationRadius(CallbackInfo ci) {
		((Player) (Object) this).getEntityData().define(summyReliquary$salvationRadius, 0.0F);
		((Player) (Object) this).getEntityData().define(summyReliquary$vengefulRadius, 0.0F);
	}

	@Override
	public float summyReliquary$salvationRadius() {
		return ((Player) (Object) this).getEntityData().get(summyReliquary$salvationRadius);
	}

	@Override
	public void summyReliquary$salvationRadius(float radius) {
		((Player) (Object) this).getEntityData().set(summyReliquary$salvationRadius, radius);
	}

	@Override
	public float summyReliquary$vengefulRadius() {
		return ((Player) (Object) this).getEntityData().get(summyReliquary$vengefulRadius);
	}

	@Override
	public void summyReliquary$vengefulRadius(float radius) {
		((Player) (Object) this).getEntityData().set(summyReliquary$vengefulRadius, radius);
	}
}
