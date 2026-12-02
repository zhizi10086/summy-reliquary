package com.summy.reliquary.mixin;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 读取和同步已经计入玩家属性的装备。 */
@Mixin(LivingEntity.class)
public interface LivingEquipmentAccess {
	@Invoker("detectEquipmentUpdates")
	void summyReliquary$detectEquipmentUpdates();

	@Invoker("getLastHandItem")
	ItemStack summyReliquary$getLastHandItem(EquipmentSlot slot);
}
