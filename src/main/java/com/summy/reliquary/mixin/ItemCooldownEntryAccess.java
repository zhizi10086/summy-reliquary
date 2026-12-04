package com.summy.reliquary.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.world.item.ItemCooldowns$CooldownInstance")
public interface ItemCooldownEntryAccess {
	@Accessor("startTime")
	int sr$getStartTime();

	@Accessor("endTime")
	int sr$getEndTime();

	@Mutable
	@Accessor("startTime")
	void sr$setStartTime(int value);

	@Mutable
	@Accessor("endTime")
	void sr$setEndTime(int value);
}
