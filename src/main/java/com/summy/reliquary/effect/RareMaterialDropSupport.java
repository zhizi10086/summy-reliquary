package com.summy.reliquary.effect;

import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.compat.SummyThreatDropCompat;
import com.summy.reliquary.config.RareMaterialDropConfig;
import com.summy.reliquary.config.RareMaterialDropConfig.Tier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** 心之碎片与碎心共用的目标筛选、概率和不可摧毁掉落生成。 */
public final class RareMaterialDropSupport {
	private static final TagKey<EntityType<?>> BOSSES =
			TagKey.create(Registries.ENTITY_TYPE, SummyReliquary.id("heart_drop_bosses"));
	private static final TagKey<EntityType<?>> LEADERS =
			TagKey.create(Registries.ENTITY_TYPE, SummyReliquary.id("heart_drop_structure_leaders"));
	private static final Tier[] TIERS = Tier.values();

	private RareMaterialDropSupport() {
	}

	public static boolean qualifies(LivingEntity victim) {
		if (victim == null || victim instanceof Player
				|| DummySupport.isTargetDummyEntity(victim)) {
			return false;
		}
		return victim instanceof Enemy
				|| (victim instanceof Mob mob && mob.getTarget() != null);
	}

	public static double chanceFor(LivingEntity victim, RareMaterialDropConfig config) {
		EntityType<?> type = victim.getType();
		ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
		String entityKey = id.toString();
		Tier exact = null;
		Tier tagged = null;
		for (Tier tier : TIERS) {
			for (String entry : config.entries(tier)) {
				String key = entry.strip();
				if (key.equals(entityKey)) {
					if (exact != null && exact != tier) {
						config.warnConflict(id);
					}
					exact = higherChance(config, exact, tier);
				} else if (exact == null && key.startsWith("#")) {
					ResourceLocation tag = ResourceLocation.tryParse(key.substring(1));
					if (tag != null && type.is(TagKey.create(Registries.ENTITY_TYPE, tag))) {
						tagged = higherChance(config, tagged, tier);
					}
				}
			}
		}
		if (exact != null) return config.chance(exact);
		if (tagged != null) return config.chance(tagged);

		// ST 判为普通或卓越者时已明确落入低档，无需再查静态名单。
		Tier live = SummyThreatDropCompat.currentTier(victim);
		if (live != null) return config.chance(live);
		if (type.is(BOSSES)) return config.chance(Tier.HIGH);
		if (type.is(LEADERS)) return config.chance(Tier.MIDDLE);
		return config.chance(Tier.LOW);
	}

	private static Tier higherChance(RareMaterialDropConfig config, Tier previous, Tier candidate) {
		return previous == null || config.chance(candidate) > config.chance(previous) ? candidate : previous;
	}

	/** 在死亡位置生成受保护的稀有材料；数量大于 1 时合并为一个掉落堆。 */
	public static ItemEntity spawnProtected(LivingEntity victim, Item item, int count) {
		if (!(victim.level() instanceof ServerLevel level) || count <= 0) {
			return null;
		}
		ItemEntity entity = new ItemEntity(level, victim.getX(), victim.getY() + 0.5D, victim.getZ(),
				new ItemStack(item, count));
		entity.setInvulnerable(true);
		level.addFreshEntity(entity);
		return entity;
	}
}
