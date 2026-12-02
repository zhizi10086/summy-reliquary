package com.summy.reliquary.effect;

import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.compat.EnchantmentReforgedCompat;
import com.summy.reliquary.item.SpearItem;
import com.summy.reliquary.mixin.LivingEquipmentAccess;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EntityTypeTags;

public final class SpearCombat {
	public static final int TWO_HAND_DAMAGE_BONUS = 2;
	private static final AttributeModifier TWO_HAND_DAMAGE = new AttributeModifier(
			SummyReliquary.id("spear_two_hand_damage"), TWO_HAND_DAMAGE_BONUS, AttributeModifier.Operation.ADD_VALUE);

	private SpearCombat() {}

	private static boolean twoHanded(Player player) {
		return player.getMainHandItem().getItem() instanceof SpearItem && player.getOffhandItem().isEmpty();
	}

	/** 同刻切换主手时同步原版装备属性，避免新武器借用旧武器的面板。 */
	public static void prepareMelee(Player player) {
		LivingEquipmentAccess equipment = (LivingEquipmentAccess) player;
		ItemStack main = player.getMainHandItem();
		ItemStack applied = equipment.summyReliquary$getLastHandItem(EquipmentSlot.MAINHAND);
		if ((main.getItem() instanceof SpearItem || applied.getItem() instanceof SpearItem)
				&& !ItemStack.matches(main, applied)) {
			equipment.summyReliquary$detectEquipmentUpdates();
		}
		updateGrip(player);
	}

	/** 变更副手后同步面板。攻击前也调用，覆盖同一刻内换手后立刻攻击的情况。 */
	public static void updateGrip(Player player) {
		AttributeInstance damage = player.getAttribute(Attributes.ATTACK_DAMAGE);
		var id = TWO_HAND_DAMAGE.id();
		if (twoHanded(player)) {
			if (damage.getModifier(id) == null) {
				damage.addTransientModifier(TWO_HAND_DAMAGE);
			}
		} else if (damage.getModifier(id) != null) {
			damage.removeModifier(id);
		}
	}

	/** 用投出的物品替换面板中的主手装备项，保留玩家的其他攻击属性。 */
	public static float throwDamage(Player player, ItemStack weapon, InteractionHand hand) {
		AttributeInstance live = player.getAttribute(Attributes.ATTACK_DAMAGE);
		AttributeInstance snapshot = new AttributeInstance(live.getAttribute(), unused -> {});
		snapshot.replaceFrom(live);
		snapshot.removeModifier(TWO_HAND_DAMAGE.id());
		ItemStack appliedMainHand = ((LivingEquipmentAccess) player).summyReliquary$getLastHandItem(EquipmentSlot.MAINHAND);
		appliedMainHand.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
			if (attribute.equals(Attributes.ATTACK_DAMAGE)) {
				snapshot.removeModifier(modifier.id());
			}
		});
		weapon.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
			if (attribute.equals(Attributes.ATTACK_DAMAGE)) {
				snapshot.removeModifier(modifier.id());
				snapshot.addTransientModifier(modifier);
			}
		});
		if (hand == InteractionHand.MAIN_HAND && twoHanded(player)) {
			snapshot.addTransientModifier(TWO_HAND_DAMAGE);
		}
		return (float) snapshot.getValue();
	}

	/** SE 开启基岩规则时，只更换穿刺对本次目标的贡献。 */
	public static float impalingAdjustment(ItemStack weapon, Entity target) {
		if (target.level().isClientSide || !(weapon.getItem() instanceof SpearItem)
				|| !(target instanceof LivingEntity living)) {
			return 0.0F;
		}
		var enchantment = target.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
				.getHolder(Enchantments.IMPALING);
		int level = enchantment.map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, weapon)).orElse(0);
		if (level == 0 || !EnchantmentReforgedCompat.spearUsesBedrockImpaling()) {
			return 0.0F;
		}
		boolean inWater = living.isInWater();
		boolean wet = (inWater || living.level().isRainingAt(living.blockPosition()))
				&& !(inWater && living.isPassenger());
		boolean aquatic = living.getType().is(EntityTypeTags.SENSITIVE_TO_IMPALING);
		return wet == aquatic ? 0.0F : (wet ? 2.5F : -2.5F) * level;
	}
}
