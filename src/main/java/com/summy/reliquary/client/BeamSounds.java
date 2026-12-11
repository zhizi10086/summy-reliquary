package com.summy.reliquary.client;

import com.summy.reliquary.ReliquarySounds;
import com.summy.reliquary.effect.RevelationBeam.BeamKind;
import com.summy.reliquary.net.RevelationBeamMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** 跟随光束快照。重复姿态只更新位置和结束刻。 */
final class BeamSounds {
	private static final int FADE_TICKS = 9;
	// 默认连续稿为 2.26 秒，30 刻喷射之后留足采样自身的退声。
	private static final int DEFAULT_TAIL_TICKS = 20;
	private static final Map<Long, Voice> VOICES = new HashMap<>();

	private BeamSounds() {}

	static void clear() {
		VOICES.values().forEach(voice -> Minecraft.getInstance().getSoundManager().stop(voice));
		VOICES.clear();
	}

	static void accept(ClientLevel level, RevelationBeamMessage message) {
		long id = message.id();
		if (message.remainingTicks() <= 0) {
			Voice existing = VOICES.remove(id);
			if (existing != null && (!existing.fullSample || message.ageTicks() < 30)) {
				existing.fade();
			}
			return;
		}
		Voice existing = VOICES.get(id);
		if (existing != null) {
			existing.update(message);
			return;
		}
		boolean charge = message.chargeTicks() > 0;
		if (charge && message.ageTicks() > 1) {
			return;
		}
		boolean holy = BeamKind.byOrdinal(message.kind()) == BeamKind.HOLY;
		boolean fullSample = !charge && holy && message.ageTicks() == 0 && message.remainingTicks() == 30;
		SoundEvent sound;
		if (charge) {
			sound = holy ? ReliquarySounds.REVELATION_CHARGE.get() : ReliquarySounds.BRIMSTONE_CHARGE.get();
		} else if (fullSample) {
			sound = ReliquarySounds.REVELATION_DEFAULT.get();
		} else {
			sound = holy ? ReliquarySounds.REVELATION_LOOP.get() : ReliquarySounds.BRIMSTONE_LOOP.get();
		}
		Voice voice = new Voice(level, message, sound, charge, holy, fullSample);
		VOICES.put(id, voice);
		var manager = Minecraft.getInstance().getSoundManager();
		if (!charge && !fullSample && message.ageTicks() <= 1) {
			Vec3 point = message.origin();
			var attack = holy ? ReliquarySounds.REVELATION_ATTACK.get() : ReliquarySounds.BRIMSTONE_ATTACK.get();
			manager.play(new SimpleSoundInstance(attack, SoundSource.PLAYERS, 1.0F, 1.0F,
					RandomSource.create(), point.x, point.y, point.z));
		}
		manager.play(voice);
	}

	private static final class Voice extends AbstractTickableSoundInstance {
		private final ClientLevel level;
		private final long id;
		private final long start;
		private final boolean fullSample;
		private long end;
		private int fadeTick;

		private Voice(ClientLevel level, RevelationBeamMessage message, SoundEvent sound,
				boolean charge, boolean holy, boolean fullSample) {
			super(sound, SoundSource.PLAYERS, RandomSource.create());
			this.level = level;
			this.id = message.id();
			this.fullSample = fullSample;
			start = level.getGameTime() - message.ageTicks();
			looping = !charge && !fullSample;
			volume = looping ? 0.04F : 1.0F;
			if (charge) pitch = Mth.clamp((holy ? 50.0F : 30.0F) / message.chargeTicks(), 0.5F, 2.0F);
			update(message);
		}

		private void update(RevelationBeamMessage message) {
			Vec3 point = message.origin();
			x = point.x;
			y = point.y;
			z = point.z;
			end = level.getGameTime() + message.remainingTicks() + (fullSample ? DEFAULT_TAIL_TICKS : 0);
		}

		private void fade() {
			if (fadeTick == 0) fadeTick = 1;
		}

		@Override
		public void tick() {
			if (Minecraft.getInstance().level != level) {
				stopVoice();
				return;
			}
			if (level.getGameTime() >= end) {
				if (fullSample) {
					stopVoice();
					return;
				}
				fade();
			}
			if (fadeTick > 0) {
				volume *= 0.70F;
				if (++fadeTick > FADE_TICKS) stopVoice();
			} else if (looping) {
				volume = Mth.clamp((level.getGameTime() - start + 1) / 4.0F, 0.04F, 1.0F);
			}
		}

		private void stopVoice() {
			VOICES.remove(id, this);
			stop();
		}
	}
}
