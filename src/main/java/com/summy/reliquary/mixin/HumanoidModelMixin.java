package com.summy.reliquary.mixin;

import com.summy.reliquary.client.SpearAnimation;
import com.summy.reliquary.item.SpearItem;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 长矛第三人称挥臂（1.8.8）。
 *
 * <p>常态与蓄力完全交还原版（{@code ArmPose.ITEM} / {@code THROW_TRIDENT}），
 * 只在左键戳刺时替换 {@code setupAttackAnimation} 的挥臂，并按头部朝向设定基准。
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> extends AgeableListModel<T> {
	@Shadow @Final public ModelPart rightArm;
	@Shadow @Final public ModelPart leftArm;
	@Shadow @Final public ModelPart body;
	@Shadow @Final public ModelPart head;
	@Shadow protected abstract ModelPart getArm(HumanoidArm arm);

	/** 左键戳刺：替换原版挥臂 */
	@Inject(method = "setupAttackAnimation(Lnet/minecraft/world/entity/LivingEntity;F)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(F)F", ordinal = 3),
			cancellable = true)
	private void summyReliquary$stabArms(T entity, float ageInTicks, CallbackInfo ci) {
		if (!(entity.getMainHandItem().getItem() instanceof SpearItem)) {
			return;
		}
		rightArm.yRot -= body.yRot;
		leftArm.yRot -= body.yRot;
		leftArm.xRot -= body.yRot;
		ci.cancel();
		if (entity.isUsingItem()) {
			return;
		}

		// 以 NeoForge 同款瞄准姿势起算，避免在原版普通持物角度上叠加戳刺。
		ModelPart attackArm = getArm(entity.getMainArm());
		attackArm.yRot = -0.1F * head.yRot;
		float aimPitch = -Mth.HALF_PI + head.xRot + 0.8F;
		if (entity.isFallFlying() || entity.getSwimAmount(1.0F) > 0.0F) {
			aimPitch -= 0.9599311F;
		}
		SpearAnimation.Stab stab = SpearAnimation.stab(this.attackTime);
		attackArm.xRot = aimPitch + (90.0F * stab.g() - 120.0F * stab.h() + 30.0F * stab.j()) * Mth.DEG_TO_RAD;
	}

}
