package com.summy.reliquary.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.summy.reliquary.effect.DemonShadow;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class ShadowEntityRendererMixin {
	@Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 1)
	private void summyReliquary$hidePlayer(Entity entity, double x, double y, double z,
			float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
		if (entity instanceof Player player && DemonShadow.hidden(player)) {
			ci.cancel();
		}
	}
}
