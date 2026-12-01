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
 * 长矛第三人称手持物品矩阵（1.8.8）：蓄力前移、戳刺枢轴旋转与局部推进。
 *
 * <p>NeoForge 没有这一层的现成扩展点，只能 Mixin；仅对两把长矛生效。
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
		float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
		float attack = entity.getAttackAnim(partialTick);
		if (attack <= 0.0F) {
			return;
		}
		// 与 Backported-Spears 1.21.1 一致：围绕手腕附近枢轴旋转，再沿局部 Y 轴推进。
		float rotation = SpearAnimation.thirdPersonRotationDegrees(attack);
		float advance = SpearAnimation.thirdPersonAdvance(attack);
		poseStack.translate(0.0F, -0.125F, 0.125F);
		poseStack.mulPose(Axis.XN.rotationDegrees(rotation));
		poseStack.translate(0.0F, 0.125F, -0.125F);
		poseStack.translate(0.0F, advance, 0.0F);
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
		} else if (mainArm && entity.getAttackAnim(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)) > 0.0F) {
			poseStack.translate(0.0, 0.1125, 0.0);
		} else {
			poseStack.translate(0.0, SpearAnimation.THIRD_PERSON_HOLD_Y_OFFSET, 0.0);
		}
	}
}
