package com.summy.reliquary.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 补差致死时调用原版不死保护判定。 */
@Mixin(LivingEntity.class)
public interface LivingEntityDeathProtection {
	@Invoker("checkTotemDeathProtection")
	boolean summyReliquary$checkTotemDeathProtection(DamageSource source);
}
