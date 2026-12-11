package com.summy.reliquary.item;

import com.summy.reliquary.effect.RiceHungerLock;
import com.summy.reliquary.slot.ReliquarySlots;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;

/**
 * 白饭（Freeloader's Rice）：只能装进「胃袋」栏位。
 *
 * <p>佩戴期间的实际效果由 {@code com.summy.reliquary.effect.RiceHungerLock} 处理。
 */
public class FreeloadersRiceItem extends Item implements ICurioItem {
	public FreeloadersRiceItem(Properties properties) {
		super(properties);
	}

	@Override
	public boolean canEquip(SlotContext slotContext, ItemStack stack) {
		return CurioItemSupport.canEquipInto(slotContext, stack, ReliquarySlots.STOMACH);
	}

	@Override
	public void onEquip(SlotContext slotContext, ItemStack previous, ItemStack stack) {
		if (!slotContext.cosmetic() && slotContext.entity() instanceof ServerPlayer player && !previous.is(this)) {
			RiceHungerLock.beginEquipLock(player);
		}
	}

	@Override
	public boolean canUnequip(SlotContext slotContext, ItemStack stack) {
		return slotContext.cosmetic() || !(slotContext.entity() instanceof Player player)
				|| RiceHungerLock.canUnequip(player);
	}

	@Override
	public List<Component> getSlotsTooltip(List<Component> tooltips, ItemStack stack) {
		return CurioItemSupport.keepLines(tooltips);
	}

	@Override
	public List<Component> getAttributesTooltip(List<Component> tooltips, ItemStack stack) {
		return CurioItemSupport.keepLines(tooltips);
	}

	@Override
	public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		// 栏位行交给 Curios 自带文本，这里只输出风味文本与 Shift 提示
		ReliquaryTooltips.append(tooltip,
				"item.summy-reliquary.freeloaders_rice.tagline",
				"item.summy-reliquary.freeloaders_rice.desc");
		if (ReliquaryTooltips.localPlayer() instanceof Player player && RiceHungerLock.wearsRice(player)) {
			int remaining = RiceHungerLock.lockSeconds(player);
			if (remaining > 0) {
				tooltip.add(Component.translatable("item.summy-reliquary.freeloaders_rice.lock", remaining));
			}
		}
	}

	/** 2.15：饰品死亡不掉落 */
	@Override
	public top.theillusivec4.curios.api.type.capability.ICurio.DropRule getDropRule(
			top.theillusivec4.curios.api.SlotContext slotContext,
			net.minecraft.world.damagesource.DamageSource source,
			int lootingLevel, boolean recentlyHit, net.minecraft.world.item.ItemStack stack) {
		return CurioItemSupport.keepOnDeath();
	}
}
