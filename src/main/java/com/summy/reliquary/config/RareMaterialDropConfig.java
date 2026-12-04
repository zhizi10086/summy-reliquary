package com.summy.reliquary.config;

import com.summy.reliquary.SummyReliquary;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.EnumMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** 一种稀有材料的三档掉率和玩家名单。 */
public final class RareMaterialDropConfig {
	public enum Tier {
		HIGH("high", "高档", 25.0D),
		MIDDLE("middle", "中档", 12.0D),
		LOW("low", "低档", 1.0D);

		private final String key;
		private final String label;
		private final double defaultChance;

		Tier(String key, String label, double defaultChance) {
			this.key = key;
			this.label = label;
			this.defaultChance = defaultChance;
		}
	}

	private record TierOptions(ForgeConfigSpec.DoubleValue chance,
			ForgeConfigSpec.ConfigValue<List<? extends String>> entities) {
	}

	private final String section;
	private final EnumMap<Tier, TierOptions> options = new EnumMap<>(Tier.class);
	private final Set<ResourceLocation> warnedConflicts = ConcurrentHashMap.newKeySet();

	RareMaterialDropConfig(ForgeConfigSpec.Builder builder, String section) {
		this.section = section;
		String prefix = "config.summy_reliquary.option." + section + ".";
		for (Tier tier : List.of(Tier.LOW, Tier.MIDDLE, Tier.HIGH)) {
			String chanceKey = tier.key + "_chance_percent";
			String entitiesKey = tier.key + "_entities";
			var chance = builder.comment(tier.label + "生物掉落材料的概率（%）")
					.translation(prefix + chanceKey)
					.defineInRange(chanceKey, tier.defaultChance, 0.0D, 100.0D);
			ForgeConfigSpec.ConfigValue<List<? extends String>> entities = builder
					.comment(tier.label + "生物名单。每项填写实体 ID 或 #实体类型标签。",
							"精确 ID 优先于标签，两者均覆盖预设。同类规则冲突时取较高掉率，掉率相同取高档。")
					.translation(prefix + entitiesKey)
					.defineListAllowEmpty(entitiesKey, List.of(), RareMaterialDropConfig::validEntry);
			options.put(tier, new TierOptions(chance, entities));
		}
	}

	public double chance(Tier tier) {
		try {
			return options.get(tier).chance().get();
		} catch (IllegalStateException exception) {
			return tier.defaultChance;
		}
	}

	public List<? extends String> entries(Tier tier) {
		try {
			return options.get(tier).entities().get();
		} catch (IllegalStateException exception) {
			return List.of();
		}
	}

	public void warnConflict(ResourceLocation id) {
		if (warnedConflicts.add(id)) {
			SummyReliquary.LOGGER.warn("SR 配置 {} 的实体 {} 同时列在多个掉落档位，将取较高掉率", section, id);
		}
	}

	private static boolean validEntry(Object value) {
		if (!(value instanceof String entry)) {
			return false;
		}
		String trimmed = entry.strip();
		String id = trimmed.startsWith("#") ? trimmed.substring(1) : trimmed;
		int separator = id.indexOf(':');
		return separator > 0 && separator < id.length() - 1 && ResourceLocation.tryParse(id) != null;
	}
}
