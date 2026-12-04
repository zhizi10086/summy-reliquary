package com.summy.reliquary.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.summy.reliquary.client.RobeRenderLayers;
import com.summy.reliquary.effect.DemonShadow;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(EntityRenderDispatcher.class)
public abstract class ShadowEntityRendererMixin {
	@WrapMethod(method = "render", require = 1)
	private void summyReliquary$renderShadowPlayer(Entity entity, double x, double y, double z,
			float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, Operation<Void> original) {
		if (entity instanceof Player player) {
			var appearance = DemonShadow.appearance(player);
			if (appearance == DemonShadow.Appearance.DASH) {
				return;
			}
			if (appearance == DemonShadow.Appearance.ROBE) {
				try (var translucent = RobeRenderLayers.borrowBuffers()) {
					original.call(entity, x, y, z, yaw, partialTick, pose, translucent, light);
				}
				return;
			}
		}
		original.call(entity, x, y, z, yaw, partialTick, pose, buffers, light);
	}
}
