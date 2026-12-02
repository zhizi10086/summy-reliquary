package com.summy.reliquary.item;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.Set;

/** 长矛的附魔资格与对旧物品的实际生效限制。 */
public final class SpearEnchantments {
	private static final Set<String> VANILLA_ALLOWED = Set.of(
			"sharpness", "smite", "bane_of_arthropods", "knockback", "fire_aspect",
			"looting", "unbreaking", "mending", "vanishing_curse", "impaling");
	private static final Set<String> VANILLA_EXCLUDED = Set.of(
			"sweeping", "sweeping_edge", "loyalty", "channeling", "riptide");
	private static final Set<String> SE_ALLOWED = Set.of("sharpness_plus", "spellblade", "lifesteal",
			"quick_strike", "surprise", "execution", "life_mending");
	private static final Set<String> SE_EXCLUDED = Set.of("beheading", "hidden_blade", "electric_blade");
	private static final Set<String> EXCLUSIVE_WITH_IMPALING = Set.of("minecraft:smite",
			"minecraft:bane_of_arthropods");

	private SpearEnchantments() {}

	public static boolean allows(Holder<Enchantment> enchantment, boolean defaultValue) {
		return allows(id(enchantment), defaultValue);
	}

	public static boolean allows(ResourceLocation id, boolean defaultValue) {
		if (id == null) {
			return defaultValue;
		}
		return switch (id.getNamespace()) {
			case "minecraft" -> !VANILLA_EXCLUDED.contains(id.getPath())
					&& (VANILLA_ALLOWED.contains(id.getPath()) || defaultValue);
			case "summy_enchantment" -> !SE_EXCLUDED.contains(id.getPath())
					&& (SE_ALLOWED.contains(id.getPath()) || defaultValue);
			default -> defaultValue;
		};
	}

	public static boolean conflicts(Holder<Enchantment> first, Holder<Enchantment> second) {
		ResourceLocation firstId = id(first);
		ResourceLocation secondId = id(second);
		return firstId != null && secondId != null
				&& (isImpaling(firstId) && EXCLUSIVE_WITH_IMPALING.contains(secondId.toString())
				|| isImpaling(secondId) && EXCLUSIVE_WITH_IMPALING.contains(firstId.toString()));
	}

	/** 两把长矛允许原版伤害互斥组中的穿刺与锋利同存。 */
	public static boolean allowsSharpnessWithImpaling(Holder<Enchantment> first, Holder<Enchantment> second) {
		return first.is(Enchantments.IMPALING) && second.is(Enchantments.SHARPNESS)
				|| first.is(Enchantments.SHARPNESS) && second.is(Enchantments.IMPALING);
	}

	private static boolean isImpaling(ResourceLocation id) {
		return id.getNamespace().equals("minecraft") && id.getPath().equals("impaling");
	}

	private static ResourceLocation id(Holder<Enchantment> enchantment) {
		return enchantment.unwrapKey().map(key -> key.location()).orElse(null);
	}
}
