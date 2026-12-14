package com.summy.reliquary.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.summy.reliquary.compat.BetterCombatCompat;
import com.summy.reliquary.compat.BetterCombatMelee;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** BC 1.9 在副手攻击前仅替换属性，物品栏主手仍是另一件物品。 */
@Pseudo
@Mixin(targets = "net.bettercombat.network.ServerNetwork", remap = false)
abstract class BetterCombatServerMixin {
	@ModifyExpressionValue(method = "lambda$initializeHandlers$5", at = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/bettercombat/api/AttackHand;isOffHand()Z"), remap = false, require = 0)
	private static boolean summyReliquary$rememberHand(boolean offHand, ServerPlayer player,
			@Share("srWeapon") LocalRef<Item> weapon) {
		if (offHand && BetterCombatCompat.SUPPORTED) {
			weapon.set(player.getOffhandItem().getItem());
		}
		return offHand;
	}

	@WrapOperation(method = "lambda$initializeHandlers$5", at = {
			@At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;m_6946_(Lnet/minecraft/network/protocol/game/ServerboundInteractPacket;)V"),
			@At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;handleInteract(Lnet/minecraft/network/protocol/game/ServerboundInteractPacket;)V")
	}, remap = false, require = 0)
	private static void summyReliquary$interact(ServerGamePacketListenerImpl listener, ServerboundInteractPacket packet,
			Operation<Void> original, @Share("srWeapon") LocalRef<Item> weapon) {
		ServerPlayer player = listener.player;
		BetterCombatMelee.run(player, packet.getTarget(player.serverLevel()), weapon.get(), () -> original.call(listener, packet));
	}

	@WrapOperation(method = "lambda$initializeHandlers$5", at = {
			@At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;m_5706_(Lnet/minecraft/world/entity/Entity;)V"),
			@At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;attack(Lnet/minecraft/world/entity/Entity;)V")
	}, remap = false, require = 0)
	private static void summyReliquary$attack(ServerPlayer player, Entity target, Operation<Void> original,
			@Share("srWeapon") LocalRef<Item> weapon) {
		BetterCombatMelee.run(player, target, weapon.get(), () -> original.call(player, target));
	}
}
