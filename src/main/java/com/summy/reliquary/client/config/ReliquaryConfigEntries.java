package com.summy.reliquary.client.config;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.summy.reliquary.config.ReliquaryClientConfig;
import com.summy.reliquary.config.ReliquaryConfig;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class ReliquaryConfigEntries {
	record Group(List<String> path, String translation, String comment, List<Entry> entries, List<Group> children) {
	}

	record Entry(List<String> path, ForgeConfigSpec.ConfigValue<?> value, ForgeConfigSpec.ValueSpec spec,
				 ForgeConfigSpec owner) {
		String key() {
			return String.join(".", path);
		}

		Object currentValue() {
			if (!owner.isLoaded()) return spec.getDefault();
			Object current = value.get();
			return current instanceof List<?> list ? List.copyOf(list) : current;
		}

		boolean localOnly() {
			return owner == ReliquaryClientConfig.SPEC;
		}

		boolean accepts(Object candidate) {
			return candidate != null && spec.test(candidate);
		}

		Object parseNumber(String text) {
			try {
				Object number;
				if (spec.getDefault() instanceof Integer) {
					number = Integer.valueOf(text.strip());
				} else {
					double parsed = Double.parseDouble(text.strip());
					if (!Double.isFinite(parsed)) return null;
					number = parsed;
				}
				return accepts(number) ? number : null;
			} catch (NumberFormatException invalid) {
				return null;
			}
		}

		String range() {
			var range = spec.getRange();
			return range == null ? "" : range.getMin() + " – " + range.getMax();
		}

		@SuppressWarnings("unchecked")
		void set(Object candidate) {
			// 上层按原值类型解析，这里仍用规范复核提交值。
			if (!accepts(candidate)) throw new IllegalArgumentException(key());
			((ForgeConfigSpec.ConfigValue<Object>) value).set(candidate);
		}
	}

	static List<Group> groups() {
		List<Group> groups = new ArrayList<>();
		for (var spec : List.of(ReliquaryConfig.SPEC, ReliquaryClientConfig.SPEC)) {
			groups.addAll(loadGroup(spec, List.of(), spec.getValues()).children());
		}
		return List.copyOf(groups);
	}

	private static Group loadGroup(ForgeConfigSpec owner, List<String> path, UnmodifiableConfig values) {
		List<Group> children = new ArrayList<>();
		List<Entry> entries = new ArrayList<>();
		values.valueMap().forEach((key, node) -> {
			List<String> next = new ArrayList<>(path);
			next.add(key);
			List<String> elementPath = List.copyOf(next);
			if (node instanceof UnmodifiableConfig folder) {
				children.add(loadGroup(owner, elementPath, folder));
			} else if (node instanceof ForgeConfigSpec.ConfigValue<?> value) {
				ForgeConfigSpec.ValueSpec spec = owner.getSpec().get(elementPath);
				entries.add(new Entry(elementPath, value, spec, owner));
			}
		});
		// 两端配置规范按定义顺序保留分组和条目。
		return new Group(path, owner.getLevelTranslationKey(path), owner.getLevelComment(path),
				List.copyOf(entries), List.copyOf(children));
	}

	static void save(Map<Entry, Object> updates) {
		var owners = updates.keySet().stream().map(Entry::owner).distinct().toList();
		Map<Entry, Object> previous = new LinkedHashMap<>();
		for (var update : updates.entrySet()) {
			Entry entry = update.getKey();
			if (!entry.owner().isLoaded()) throw new IllegalStateException("SR config is not loaded: " + entry.key());
			if (!entry.accepts(update.getValue())) throw new IllegalArgumentException(entry.key());
			previous.put(entry, entry.currentValue());
		}
		try {
			updates.forEach(Entry::set);
			owners.forEach(ForgeConfigSpec::save);
		} catch (RuntimeException failure) {
			// 保留编辑页中的草稿，并尽量还原内存与磁盘中的原值。
			try {
				previous.forEach(Entry::set);
			} catch (RuntimeException rollbackFailure) {
				failure.addSuppressed(rollbackFailure);
			}
			for (var owner : owners) {
				try {
					owner.save();
				} catch (RuntimeException rollbackFailure) {
					failure.addSuppressed(rollbackFailure);
				}
			}
			throw failure;
		}
	}
}
