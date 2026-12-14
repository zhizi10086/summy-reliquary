package com.summy.reliquary.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.summy.reliquary.compat.BetterCombatCompat;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "net.bettercombat.client.collision.TargetFinder", remap = false)
abstract class BetterCombatTargetMixin {
	// 仅包住本次碰撞筛选；混持时另一手和嵌套的选择器各自判断归属。
	@WrapOperation(method = "findAttackTargetResult", at = @At(value = "INVOKE", target =
			"Lnet/bettercombat/client/collision/TargetFinder$CollisionFilter;filter(Ljava/util/List;)Ljava/util/List;"),
			remap = false, require = 0)
	private static List<Entity> summyReliquary$filter(@Coerce Object filter, List<Entity> candidates,
			Operation<List<Entity>> original, Player player, Entity cursor, @Coerce Object attack) {
		Boolean previous = BetterCombatCompat.beginFilter(player, attack);
		try {
			return original.call(filter, candidates);
		} finally {
			BetterCombatCompat.endFilter(previous);
		}
	}
}
