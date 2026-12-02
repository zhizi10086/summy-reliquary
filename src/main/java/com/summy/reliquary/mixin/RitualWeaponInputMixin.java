package com.summy.reliquary.mixin;

import com.summy.reliquary.effect.WeaponGates;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class RitualWeaponInputMixin {
	@Unique
	private boolean summyReliquary$attackAttempted;

	@Shadow
	private boolean startAttack() {
		throw new AssertionError();
	}

	@Inject(method = "handleKeybinds", at = @At("HEAD"), require = 1)
	private void summyReliquary$beginInput(CallbackInfo ci) {
		summyReliquary$attackAttempted = false;
	}

	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true, require = 1)
	private void summyReliquary$gateAttack(CallbackInfoReturnable<Boolean> cir) {
		Minecraft client = (Minecraft) (Object) this;
		LocalPlayer player = client.player;
		if (!summyReliquary$holdingWeapon(player)) {
			return;
		}
		if ((client.hitResult != null && client.hitResult.getType() == HitResult.Type.BLOCK)
				|| !WeaponGates.meleeReady(player)) {
			cir.setReturnValue(false);
			return;
		}
		summyReliquary$attackAttempted = true;
	}

	@Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true, require = 1)
	private void summyReliquary$repeatAttack(boolean held, CallbackInfo ci) {
		Minecraft client = (Minecraft) (Object) this;
		LocalPlayer player = client.player;
		if (!summyReliquary$holdingWeapon(player)) {
			return;
		}
		// 换到仪式武器时结束上一件工具已经开始的挖掘。
		if (client.gameMode.isDestroying()) {
			client.gameMode.stopDestroyBlock();
		}
		if (!held) {
			return;
		}
		ci.cancel();
		// 自动续击多留一刻余量，避免客户端和服务端的刻边界相差一刻时被门禁拒绝。
		if (!summyReliquary$attackAttempted && client.isWindowActive() && player.isAlive()
				&& !player.isSpectator() && !player.isUsingItem() && player.getAttackStrengthScale(-0.5F) >= 1.0F
				&& WeaponGates.mainHandAttackAllowed(player)
				&& client.hitResult instanceof EntityHitResult hit && hit.getEntity().isAttackable()) {
			// 沿用原版攻击包、输入事件与挥手，并在出手当刻读取准星目标。
			startAttack();
		}
	}

	@Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true, require = 1)
	private void summyReliquary$attackHasPriority(CallbackInfo ci) {
		Minecraft client = (Minecraft) (Object) this;
		if (summyReliquary$holdingWeapon(client.player) && client.options.keyAttack.isDown()
				&& !client.player.isSpectator()) {
			ci.cancel();
		}
	}

	@Unique
	private static boolean summyReliquary$holdingWeapon(LocalPlayer player) {
		return player != null && WeaponGates.isRitualWeapon(player.getMainHandItem().getItem());
	}
}
