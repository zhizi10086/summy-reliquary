package com.summy.reliquary;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

/** SR 技能声音注册和定位。 */
public final class ReliquarySounds {
    private static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, SummyReliquary.NAMESPACE);

	public static final DeferredHolder<SoundEvent, SoundEvent> REVELATION_CHARGE = sound("revelation_charge");
	public static final DeferredHolder<SoundEvent, SoundEvent> REVELATION_ATTACK = sound("revelation_attack");
	public static final DeferredHolder<SoundEvent, SoundEvent> REVELATION_LOOP = sound("revelation_loop");
	public static final DeferredHolder<SoundEvent, SoundEvent> REVELATION_DEFAULT = sound("revelation_default");
	public static final DeferredHolder<SoundEvent, SoundEvent> BRIMSTONE_CHARGE = sound("brimstone_charge");
	public static final DeferredHolder<SoundEvent, SoundEvent> BRIMSTONE_ATTACK = sound("brimstone_attack");
	public static final DeferredHolder<SoundEvent, SoundEvent> BRIMSTONE_LOOP = sound("brimstone_loop");
	public static final DeferredHolder<SoundEvent, SoundEvent> VERDICT_CHARGE = sound("verdict_charge");
	public static final DeferredHolder<SoundEvent, SoundEvent> VERDICT_BURST = sound("verdict_burst");
	public static final DeferredHolder<SoundEvent, SoundEvent> HEX_CHARGE = sound("hex_charge");
	public static final DeferredHolder<SoundEvent, SoundEvent> HEX_BURST = sound("hex_burst");
	public static final DeferredHolder<SoundEvent, SoundEvent> BARRIER_OPEN = sound("barrier_open");
	public static final DeferredHolder<SoundEvent, SoundEvent> HOLY_STRIKE = sound("holy_strike");
	public static final DeferredHolder<SoundEvent, SoundEvent> SALVATION_GATHER = sound("salvation_gather");
	public static final DeferredHolder<SoundEvent, SoundEvent> DAGGER_MARK = sound("dagger_mark");
	public static final DeferredHolder<SoundEvent, SoundEvent> DAGGER_SLASH = sound("dagger_slash");
	public static final DeferredHolder<SoundEvent, SoundEvent> DAGGER_FINISH = sound("dagger_finish");
	public static final DeferredHolder<SoundEvent, SoundEvent> SPEAR_IMPACT = sound("spear_impact");

    private ReliquarySounds() {}

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String path) {
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(SummyReliquary.id(path)));
    }

    static void register(IEventBus bus) {
        SOUNDS.register(bus);
    }

    public static void play(ServerLevel level, Vec3 position, SoundEvent sound, float volume) {
        level.playSound(null, position.x, position.y, position.z, sound, SoundSource.PLAYERS, volume, 1.0F);
    }
}
