package com.summy.reliquary.mixin;

import com.summy.reliquary.compat.BetterCombatCompat;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.bettercombat.client.collision.OrientedBoundingBox", remap = false)
abstract class BetterCombatAxisMixin {
	// 平行边叉积可能含负零，向量相等比较会漏掉它。零轴没有投影方向，不能证明两盒分离。
	@Inject(method = "Separated", at = @At("HEAD"), cancellable = true, require = 0)
	private static void summyReliquary$ignoreZeroAxis(Vec3[] left, Vec3[] right, Vec3 axis,
			CallbackInfoReturnable<Boolean> result) {
		if (axis.lengthSqr() == 0.0D && BetterCombatCompat.filteringRitualAttack()) {
			result.setReturnValue(false);
		}
	}
}
