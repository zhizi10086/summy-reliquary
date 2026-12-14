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

	/** 仅在两把长矛上放行穿刺搭配任一原版近战伤害附魔。 */
	public static boolean allowsDamageEnchantWithImpaling(Holder<Enchantment> first, Holder<Enchantment> second) {
		if (net.neoforged.fml.ModList.get().isLoaded("universalenchants")) {
			return false;
		}
		return first.is(Enchantments.IMPALING) && isMeleeDamageEnchant(second)
				|| second.is(Enchantments.IMPALING) && isMeleeDamageEnchant(first);
	}

	private static boolean isMeleeDamageEnchant(Holder<Enchantment> enchantment) {
		return enchantment.is(Enchantments.SHARPNESS) || enchantment.is(Enchantments.SMITE)
				|| enchantment.is(Enchantments.BANE_OF_ARTHROPODS);
	}

	private static ResourceLocation id(Holder<Enchantment> enchantment) {
		return enchantment.unwrapKey().map(key -> key.location()).orElse(null);
	}
}
