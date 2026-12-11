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
import net.neoforged.neoforge.common.damagesource.DamageContainer;

import com.summy.reliquary.client.SpearAnimation;
import com.summy.reliquary.item.SpearItem;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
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

	@WrapOperation(method = "hurt", at = @At(value = "INVOKE",
			target = "Lnet/neoforged/neoforge/common/CommonHooks;onEntityIncomingDamage(Lnet/minecraft/world/entity/LivingEntity;Lnet/neoforged/neoforge/common/damagesource/DamageContainer;)Z"), require = 1)
	private boolean summyReliquary$applyShadowMultiplier(LivingEntity target, DamageContainer damage,
			Operation<Boolean> original) {
		boolean canceled = original.call(target, damage);
		if (!canceled) {
			damage.setNewDamage(ShadowStrikes.beforeCooldown(target, damage.getSource(), damage.getNewDamage()));
		}
		return canceled;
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

	@Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), require = 1)
	private void summyReliquary$recordLossBeforeTotem(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
		ShadowStrikes.beforeTotem((LivingEntity) (Object) this, source);
	}


	@Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
	private void summyReliquary$skipDeathProtectionWhileKnockedOut(DamageSource source,
			CallbackInfoReturnable<Boolean> cir) {
		if (HardcoreRevivalCompat.bypassesReliquary((LivingEntity) (Object) this, source)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "checkTotemDeathProtection", at = @At("RETURN"))
	private void summyReliquary$recordDeathProtection(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) {
			com.summy.reliquary.effect.TrueDamageLimits.recordDeathProtection((LivingEntity) (Object) this, source);
		}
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
