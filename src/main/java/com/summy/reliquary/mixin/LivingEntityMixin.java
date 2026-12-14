package com.summy.reliquary.mixin;

import com.summy.reliquary.compat.HardcoreRevivalCompat;
import com.summy.reliquary.effect.DemonShadow;
import com.summy.reliquary.effect.ShadowStrikes;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.summy.reliquary.client.SpearAnimation;
import com.summy.reliquary.item.SpearItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 长矛挥击时长（1.8.8）：让左键戳刺动画严格跟随当前攻速。
 *
 * <p>原版 {@code getCurrentSwingDuration} 固定 6 tick（受急迫/疲劳修正），与攻击冷却无关；
 * 长矛需要把挥击时长改成 {@code 20 / 攻速}，动画才会和冷却同步。副手与非长矛走原版。
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@WrapMethod(method = "hurt", require = 1)
	private boolean summyReliquary$trackShadowStrike(DamageSource source, float amount, Operation<Boolean> original) {
		LivingEntity self = (LivingEntity) (Object) this;
		ShadowStrikes.Hit hit = ShadowStrikes.begin(self, source, amount);
		boolean completed = false;
		try {
			boolean result = original.call(source, amount);
			completed = true;
			return result;
		} finally {
			ShadowStrikes.end(hit, completed);
		}
	}

	@ModifyVariable(method = "hurt", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;isSleeping()Z"), argsOnly = true, ordinal = 0, require = 1)
	private float summyReliquary$applyShadowMultiplier(float amount, DamageSource source) {
		return ShadowStrikes.beforeCooldown((LivingEntity) (Object) this, source, amount);
	}

	@WrapOperation(method = "hurt", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/damagesource/DamageSource;is(Lnet/minecraft/tags/TagKey;)Z"), require = 1)
	private boolean summyReliquary$finisherIgnoresCooldown(DamageSource source, TagKey<DamageType> tag,
			Operation<Boolean> original) {
		return (tag == DamageTypeTags.BYPASSES_COOLDOWN
				&& ShadowStrikes.finisher((LivingEntity) (Object) this, source)) || original.call(source, tag);
	}


	@WrapOperation(method = "actuallyHurt", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"), require = 1)
	private void summyReliquary$recordCommittedSlash(LivingEntity target, float health, Operation<Void> original,
			DamageSource source) {
		ShadowStrikes.recordHealthWrite(target, source, health);
		original.call(target, health);
	}

	@Inject(method = "setLastHurtByMob", at = @At("HEAD"), cancellable = true, require = 1)
	private void summyReliquary$ignoreHiddenAggressor(LivingEntity attacker, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		if ((Object) this instanceof Mob && DemonShadow.hidden(attacker)) {
			ci.cancel();
		}
	}

	@Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
	private void summyReliquary$skipDeathProtectionWhileKnockedOut(DamageSource source,
			CallbackInfoReturnable<Boolean> cir) {
		if (HardcoreRevivalCompat.bypassesReliquary((LivingEntity) (Object) this, source)) {
			cir.setReturnValue(false);
		}
	}

	// 在受伤调用点记录实际免死结果，兼容其他模组从 HEAD 提前返回。
	@WrapOperation(method = "hurt", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;checkTotemDeathProtection(Lnet/minecraft/world/damagesource/DamageSource;)Z"), require = 1)
	private boolean summyReliquary$recordDeathProtection(LivingEntity target, DamageSource source,
			Operation<Boolean> original) {
		ShadowStrikes.beforeTotem(target, source);
		boolean protectedHit = original.call(target, source);
		if (protectedHit) {
			com.summy.reliquary.effect.TrueDamageLimits.recordDeathProtection(target, source);
		}
		return protectedHit;
	}

	/**
	 * 血债祭坛：护甲已经在上一步处理，本返回值是抗性 / 保护 / 附魔等法伤减免后的最终金额。
	 * 此时原版尚未扣吸收值，正好是血债应在的结算点。
	 */
	@ModifyReturnValue(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"), require = 1)
	private float summyReliquary$applyBloodDebt(float amount, DamageSource source) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self instanceof ServerPlayer player) {
			return com.summy.reliquary.effect.BloodDebtAltar.onPostMitigationHurt(player, source, amount);
		}
		return amount;
	}

	@Inject(method = "getCurrentSwingDuration", at = @At("HEAD"), cancellable = true)
	private void summyReliquary$spearSwingDuration(CallbackInfoReturnable<Integer> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (!(self.getMainHandItem().getItem() instanceof SpearItem)) {
			return;
		}
		float attackSpeed = (float) self.getAttributeValue(Attributes.ATTACK_SPEED);
		cir.setReturnValue(SpearAnimation.swingDuration(attackSpeed));
	}
}
