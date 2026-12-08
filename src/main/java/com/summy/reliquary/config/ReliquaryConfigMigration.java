package com.summy.reliquary.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.io.ParsingException;
import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.ForgeConfigSpec;
import org.slf4j.Logger;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class ReliquaryConfigMigration {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final String PATHS = "/META-INF/summy_reliquary-config-paths-2.0.3.tsv";
	private static final String BACKUP_SUFFIX = ".before-layout-2.0.3.bak";

	private ReliquaryConfigMigration() {
	}

	/** 注册 COMMON 配置前调用，避免加载器先删除旧路径。 */
	public static void migrate(Path file) {
		if (Files.notExists(file)) {
			return;
		}
		try {
			CommentedConfig config;
			try (BufferedReader reader = Files.newBufferedReader(file)) {
				config = new TomlParser().parse(reader);
			}
			int moved = moveLegacyValues(config) + retireUnusedValues(config);
			if (moved == 0) {
				return;
			}

			Path backup = backUp(file);
			ReliquaryConfig.SPEC.correct(config);
			writeConfig(file, config);
			LOGGER.info("SR 配置已迁移 {} 项，原文件备份至 {}", moved, backup);
		} catch (ParsingException exception) {
			// 无法解析的 TOML 交给加载器按其原有规则处理。
			LOGGER.warn("SR 配置无法解析，由加载器处理：{}", file, exception);
		} catch (IOException exception) {
			throw new IllegalStateException("无法迁移 SR 配置 " + file, exception);
		}
	}

	/** 在加载器校正前，换算旧裁决速度并合并旧爆闪配置。 */
	public static void migrateClientEffects(Path file) {
		if (Files.notExists(file)) {
			return;
		}
		try {
			CommentedConfig config;
			try (BufferedReader reader = Files.newBufferedReader(file)) {
				config = new TomlParser().parse(reader);
			}
			boolean speedMoved = migrateVerdictSpeed(config);
			boolean lightMoved = migrateNearLightMode(config);
			if (!speedMoved && !lightMoved) return;
			Path backup = backUp(file);
			writeConfig(file, config);
			LOGGER.info("SR 客户端特效配置已迁移，原文件备份至 {}", backup);
		} catch (ParsingException | IOException exception) {
			LOGGER.warn("SR 客户端特效配置迁移失败：{}", file, exception);
		}
	}

	private static boolean migrateVerdictSpeed(CommentedConfig config) {
		Object previous = config.getRaw(ReliquaryClientConfig.VERDICT_SPEED_PATH);
		if (previous == null) return false;
		if (!config.contains(ReliquaryClientConfig.VERDICT_MULTIPLIER_PATH) && previous instanceof Number number) {
			double oldSpeed = number.doubleValue();
			// 旧出厂值切换到新默认。测试端的 0.6 倍换算为 1.0 倍。
			double multiplier = oldSpeed == 0.75 ? 1.0 : oldSpeed / ReliquaryClientConfig.ACCEPTED_SPEED;
			if (Double.isFinite(multiplier)) {
				config.set(ReliquaryClientConfig.VERDICT_MULTIPLIER_PATH,
						Math.max(ReliquaryClientConfig.MIN_SPEED, Math.min(ReliquaryClientConfig.MAX_SPEED, multiplier)));
			}
		}
		config.remove(ReliquaryClientConfig.VERDICT_SPEED_PATH);
		return true;
	}

	private static boolean migrateNearLightMode(CommentedConfig config) {
		String verdict = "effects.sacred_verdict_full_flash";
		String beam = "effects.beam_full_flash";
		String firstPerson = "effects.beam_first_person_flash";
		if (!config.contains(verdict) && !config.contains(beam) && !config.contains(firstPerson)) return false;
		if (!config.contains(ReliquaryClientConfig.NEAR_LIGHT_MODE_PATH)) {
			// 两种外部视角都已启用满亮，才可合并为对应档位。部分开启回到带保护的默认值。
			boolean full = Boolean.TRUE.equals(config.getRaw(verdict)) && Boolean.TRUE.equals(config.getRaw(beam));
			var mode = !full ? ReliquaryClientConfig.NearLightMode.DIMMED
					: Boolean.TRUE.equals(config.getRaw(firstPerson))
							? ReliquaryClientConfig.NearLightMode.FULL_WITH_FIRST_PERSON
							: ReliquaryClientConfig.NearLightMode.FULL;
			config.set(ReliquaryClientConfig.NEAR_LIGHT_MODE_PATH, mode.key());
		}
		for (String path : new String[]{verdict, beam, firstPerson}) {
			config.remove(path);
			config.removeComment(path);
		}
		return true;
	}

	private static int moveLegacyValues(CommentedConfig config) throws IOException {
		InputStream paths = ReliquaryConfigMigration.class.getResourceAsStream(PATHS);
		if (paths == null) {
			throw new IOException("找不到 SR 配置迁移表 " + PATHS);
		}
		int moved = 0;
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(paths, StandardCharsets.UTF_8))) {
			String line;
			while ((line = reader.readLine()) != null) {
				if (line.isBlank() || line.startsWith("#")) {
					continue;
				}
				String[] pair = line.split("\t", -1);
				if ((pair.length != 2 && pair.length != 3) || pair[0].isEmpty() || pair[1].isEmpty()) {
					throw new IOException("无效的 SR 配置路径映射：" + line);
				}
				String oldPath = pair[0];
				String newPath = pair[1];
				if (!config.contains(oldPath)) {
					continue;
				}
				Object legacyValue = config.getRaw(oldPath);
				// 先到的旧路径优先。原厂概率升级到新版默认值。
				if (!config.contains(newPath)) {
					boolean useNewDefault = pair.length == 3 && legacyValue instanceof Number number
							&& number.doubleValue() == Double.parseDouble(pair[2]);
					if (useNewDefault) {
						ForgeConfigSpec.ValueSpec spec = ReliquaryConfig.SPEC.getSpec().get(newPath);
						config.set(newPath, spec.getDefault());
					} else {
						config.set(newPath, legacyValue);
					}
				}
				config.remove(oldPath);
				moved++;
			}
		}
		return moved;
	}

	private static int retireUnusedValues(CommentedConfig config) {
		String oldDarkness = "occult_eye.fear_blindness";
		String groupedDarkness = "demon_path.occult_eye.fear_blindness";
		Object oldValue = config.contains(groupedDarkness) ? config.getRaw(groupedDarkness) : config.getRaw(oldDarkness);
		// 旧版任一开关为 false 就关闭黑暗，迁移后保留实际效果。
		if (Boolean.FALSE.equals(oldValue)) {
			config.set("demon_path.occult_eye.fear_darkness", false);
		}

		int removed = 0;
		for (String path : new String[] {oldDarkness, groupedDarkness,
				"shadow_dash.sacrificial_duration_ticks", "shadow_dash.sacrificial_slash_multiplier",
				"divine_intervention.barrier_edge_particles_per_tick",
				"covenants_and_weapons.covenants.divine_intervention.barrier_edge_particles_per_tick",
				"covenants_and_weapons.weapons.legacy"}) {
			if (config.contains(path)) {
				config.remove(path);
				removed++;
			}
		}
		return removed;
	}

	private static Path backUp(Path file) throws IOException {
		Path backup = file.resolveSibling(file.getFileName() + BACKUP_SUFFIX);
		if (Files.notExists(backup)) {
			return Files.copy(file, backup);
		}
		if (Files.mismatch(file, backup) == -1) {
			return backup;
		}

		// 有过降级再升级时，另外保留当次的旧配置。
		Path nextBackup = Files.createTempFile(file.getParent(), file.getFileName() + ".before-layout-2.0.3-", ".bak");
		return Files.copy(file, nextBackup, StandardCopyOption.REPLACE_EXISTING);
	}

	private static void writeConfig(Path file, CommentedConfig config) throws IOException {
		Path staged = Files.createTempFile(file.getParent(), file.getFileName() + "-", ".tmp");
		try {
			try (Writer writer = Files.newBufferedWriter(staged)) {
				new TomlWriter().write(config, writer);
			}
			Files.move(staged, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
		} finally {
			Files.deleteIfExists(staged);
		}
	}
}
