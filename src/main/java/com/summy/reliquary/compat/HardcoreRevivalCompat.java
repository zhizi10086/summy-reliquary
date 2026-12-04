package com.summy.reliquary.compat;

import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.effect.HardcoreRevivalState;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Method;
import java.util.function.Consumer;

/** HR 为可选依赖。倒地的权威状态仍由 HR 持有。 */
public final class HardcoreRevivalCompat {
	private static final String API_PACKAGE = "net.blay09.mods.hardcorerevival.api.";
	private static final ResourceKey<DamageType> FINAL_DAMAGE =
			ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("hardcorerevival", "not_rescued_in_time"));
	private static final Method IS_KNOCKED_OUT = findQuery();
	private static boolean queryFailed;

	private HardcoreRevivalCompat() {
	}

	public static boolean isKnockedOut(LivingEntity entity) {
		if (IS_KNOCKED_OUT == null || queryFailed || !(entity instanceof Player player)) {
			return false;
		}
		try {
			return Boolean.TRUE.equals(IS_KNOCKED_OUT.invoke(null, player));
		} catch (ReflectiveOperationException | LinkageError exception) {
			queryFailed = true;
			SummyReliquary.LOGGER.warn("无法读取 Hardcore Revival 倒地状态", exception);
			return false;
		}
	}

	public static boolean isFinalDamage(DamageSource source) {
		return source.is(FINAL_DAMAGE);
	}

	/** HR 负责倒地时的承伤。SR 只放行伤害，跳过自己的减免、护盾和免死。 */
	public static boolean bypassesReliquary(LivingEntity victim, DamageSource source) {
		return victim instanceof ServerPlayer && (isFinalDamage(source) || isKnockedOut(victim));
	}

	public static void registerEvents() {
		if (IS_KNOCKED_OUT == null) {
			return;
		}
		try {
			Object events = Class.forName("net.blay09.mods.balm.api.Balm").getMethod("getEvents").invoke(null);
			Method onEvent = Class.forName("net.blay09.mods.balm.api.event.BalmEvents")
					.getMethod("onEvent", Class.class, Consumer.class);
			register(events, onEvent, "PlayerKnockedOutEvent", HardcoreRevivalState::enter);
			register(events, onEvent, "PlayerRevivedEvent", HardcoreRevivalState::tick);
		} catch (ReflectiveOperationException | LinkageError exception) {
			SummyReliquary.LOGGER.warn("无法订阅 Hardcore Revival 事件，改由玩家刻更新倒地状态", exception);
		}
	}

	private static void register(Object events, Method onEvent, String name, Consumer<ServerPlayer> action)
			throws ReflectiveOperationException {
		Class<?> event = Class.forName(API_PACKAGE + name);
		Method getPlayer = event.getMethod("getPlayer");
		Consumer<Object> handler = payload -> {
			ServerPlayer player;
			try {
				if (!(getPlayer.invoke(payload) instanceof ServerPlayer serverPlayer)) {
					return;
				}
				player = serverPlayer;
			} catch (ReflectiveOperationException exception) {
				throw new IllegalStateException("无法读取 HR 事件玩家", exception);
			}
			action.accept(player);
		};
		onEvent.invoke(events, event, handler);
	}

	private static Method findQuery() {
		try {
			return Class.forName(API_PACKAGE + "HardcoreRevivalAPI", false, HardcoreRevivalCompat.class.getClassLoader())
					.getMethod("isKnockedOut", Player.class);
		} catch (ClassNotFoundException exception) {
			return null;
		} catch (NoSuchMethodException | LinkageError exception) {
			SummyReliquary.LOGGER.warn("当前 Hardcore Revival 缺少倒地查询接口", exception);
			return null;
		}
	}
}
