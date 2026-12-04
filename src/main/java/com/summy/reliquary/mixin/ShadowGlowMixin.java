package com.summy.reliquary.mixin;

import com.summy.reliquary.effect.DemonShadow;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class ShadowGlowMixin {
	@Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true, require = 1)
	private void summyReliquary$hideOutline(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (entity instanceof Player player && DemonShadow.hidden(player)) {
			cir.setReturnValue(false);
		}
	}
}
