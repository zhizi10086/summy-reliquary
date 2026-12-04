package com.summy.reliquary.mixin;

import com.summy.reliquary.effect.HardcoreRevivalState;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerCooldownMixin {
	@Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemCooldowns;tick()V"), require = 1)
	private void summyReliquary$freezeItemCooldowns(CallbackInfo callback) {
		HardcoreRevivalState.beforeItemCooldownTick((Player) (Object) this);
	}
}
