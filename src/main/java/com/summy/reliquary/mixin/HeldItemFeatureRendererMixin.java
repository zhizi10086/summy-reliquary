package com.summy.reliquary.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.summy.reliquary.client.SpearAnimation;
import com.summy.reliquary.item.SpearItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 长矛第三人称手持物品矩阵（1.8.8）：蓄力前移、戳刺前突。
 *
 * <p>Forge 没有这一层的扩展点，只能 Mixin；仅对两把长矛生效。
 */
@Mixin(ItemInHandLayer.class)
public abstract class HeldItemFeatureRendererMixin {
	@Inject(method = "renderArmWithItem",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
	private void summyReliquary$spearItemTransform(LivingEntity entity, ItemStack stack, ItemDisplayContext context,
			HumanoidArm arm, PoseStack poseStack, MultiBufferSource buffer, int light, CallbackInfo ci) {
		if (entity.getMainArm() != arm || !(stack.getItem() instanceof SpearItem)) {
			return;
		}
		float partialTick = Minecraft.getInstance().getFrameTime();
		// 戳刺：物品随三段曲线前突
		SpearAnimation.Stab stab = SpearAnimation.stab(entity.getAttackAnim(partialTick));
		poseStack.translate(0.0F, -0.125F, 0.125F);
		poseStack.mulPose(Axis.XN.rotationDegrees(70.0F * (stab.h() - stab.j())));
		poseStack.translate(0.0F, 0.125F, -0.125F);
	}

	// 在单手矩阵入栈后、手臂旋转前平移，实体空间的 Y 不受手腕角度影响。
	@Inject(method = "renderArmWithItem", at = @At(value = "INVOKE",
			target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
	private void summyReliquary$spearGripOffset(LivingEntity entity, ItemStack stack, ItemDisplayContext context,
			HumanoidArm arm, PoseStack poseStack, MultiBufferSource buffer, int light, CallbackInfo ci) {
		if (!(stack.getItem() instanceof SpearItem)) {
			return;
		}
		boolean mainArm = entity.getMainArm() == arm;
		InteractionHand hand = mainArm ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
		if (entity.isUsingItem() && entity.getUsedItemHand() == hand
				&& entity.getUseItem().getItem() instanceof SpearItem) {
			poseStack.translate(0.0, -0.1, -0.3);
		} else if (mainArm && entity.getAttackAnim(Minecraft.getInstance().getFrameTime()) > 0.0F) {
			poseStack.translate(0.0, 0.3, 0.0);
		} else {
			// 实体渲染的 Y 已翻转，缩小下移量可抬高静止握点。
			poseStack.translate(0.0, 0.28, 0.0);
		}
	}
}
