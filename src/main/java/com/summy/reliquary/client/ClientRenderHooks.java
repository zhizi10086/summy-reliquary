package com.summy.reliquary.client;

import com.summy.reliquary.net.DivineBarrierMessage;
import com.summy.reliquary.net.WeaponBurstMessage;
import com.summy.reliquary.net.HexSealCastMessage;
import com.summy.reliquary.net.HolyLightMessage;
import com.summy.reliquary.net.RevelationBeamMessage;
import com.summy.reliquary.net.SacredVerdictBlastMessage;

import java.util.function.Consumer;

/**
 * 通用代码 → 客户端渲染的中转。
 *
 * <p>为什么需要它：通用类（网络包等）只要在字节码里直接引用客户端类，专用服务端加载/校验该类时
 * 就会被 Forge 的 dist 校验判为非法而崩溃（我们此前正好踩过这个坑）。所以通用代码只调用这里定义的
 * 函数式接口，真正的客户端实现由客户端初始化阶段（{@code SummyReliquaryClient}）注册进来。
 *
 * <p>本类本身**不引用任何客户端类型**，在服务端加载是安全的。
 */
public final class ClientRenderHooks {
	public static Consumer<HexSealCastMessage> hexSealCastSink = message -> {
	};

	public static Consumer<SacredVerdictBlastMessage> verdictBlastSink = message -> {
	};

	/** 客户端初始化后接收光束姿态。 */
	public static Consumer<RevelationBeamMessage> beamSink = message -> {
	};

	/**
	 * 「播放不死图腾动画（贴图换成五芒星）」的回调（1.5.9）。
	 *
	 * <p>契约签署成功时由 {@code DemonDealMessage} 触发；默认空操作，客户端初始化时替换为
	 * {@code Minecraft.getInstance().gameRenderer.displayItemActivation(new ItemStack(五芒星))}。
	 */
	public static Runnable itemActivationSink = () -> {
	};

	/**
	 * 「播放不死图腾动画（贴图换成创世纪）」的回调（1.7.2）。
	 *
	 * <p>创世纪真正生效之后由 {@code GenesisUsedMessage} 触发；默认空操作，客户端初始化时替换为
	 * {@code Minecraft.getInstance().gameRenderer.displayItemActivation(new ItemStack(创世纪))}。
	 */
	public static Runnable genesisActivationSink = () -> {
	};

	public static Consumer<HolyLightMessage> holyLightSink = message -> {};

	public static Consumer<WeaponBurstMessage> weaponBurstSink = message -> {};
	public static Consumer<DivineBarrierMessage> divineBarrierSink = message -> {};

	private ClientRenderHooks() {
	}
}
