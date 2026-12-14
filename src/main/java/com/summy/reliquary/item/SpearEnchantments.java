package com.summy.reliquary.item;

import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;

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

	public static boolean allows(Enchantment enchantment, boolean defaultValue) {
		ResourceLocation id = id(enchantment);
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

	private static ResourceLocation id(Enchantment enchantment) {
		return ForgeRegistries.ENCHANTMENTS.getKey(enchantment);
	}
}
