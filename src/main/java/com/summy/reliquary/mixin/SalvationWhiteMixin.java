package com.summy.reliquary.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.summy.reliquary.client.HolyLightClient;
import com.summy.reliquary.client.SalvationWhiteLayer;
import com.summy.reliquary.effect.DemonShadow;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
public abstract class SalvationWhiteMixin {
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target =
			"Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V"), require = 1)
	private void summyReliquary$renderWhite(EntityModel<?> model, PoseStack pose, VertexConsumer buffer,
			int light, int overlay, float red, float green, float blue, float alpha, Operation<Void> original,
			@Local(argsOnly = true) LivingEntity entity, @Local(argsOnly = true, ordinal = 1) float partialTick) {
		original.call(model, pose, buffer, light, overlay, red, green, blue, alpha);
		float white = HolyLightClient.whiteness(entity, partialTick);
		if (white <= 0 || (entity instanceof Player player && DemonShadow.hidden(player)) || alpha < 1.0F) return;
		@SuppressWarnings("unchecked")
		var renderer = (LivingEntityRenderer<LivingEntity, ?>) (Object) this;
		ResourceLocation texture = renderer.getTextureLocation(entity);
		var whiteBuffer = SalvationWhiteLayer.buffer(texture);
		if (whiteBuffer != null) model.renderToBuffer(pose, whiteBuffer, light, overlay, 1.0F, 1.0F, 1.0F, white);
	}
}
