package com.summy.reliquary.mixin;

import com.mojang.blaze3d.shaders.BlendMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BlendMode.class)
public interface BlendModeAccess {
	@Accessor("lastApplied")
	static BlendMode summyReliquary$getLastApplied() {
		throw new AssertionError();
	}

	@Accessor("lastApplied")
	static void summyReliquary$setLastApplied(BlendMode mode) {
		throw new AssertionError();
	}
}
