package com.summy.reliquary.client;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.summy.reliquary.SummyReliquary;
import com.summy.reliquary.effect.DemonShadow;
import com.summy.reliquary.effect.SalvationDomain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(modid = SummyReliquary.MOD_ID, value = Dist.CLIENT)
final class RangeRingRenderer extends RenderType {
	private static final int THORNS = 10;
	private static final int SEGMENTS = THORNS * 16;
	private static final double TURN = Math.PI * 2.0;
	private static final double HEIGHT = 0.075;
	private static final double RETREAT_EQUATOR = 1.1;
	// 赤道带以深紫衬浅紫，在亮天空和水面上仍可辨认。
	private static final double[] RETREAT_HEIGHTS = {-5.0, -3.8, -2.4, -1.4, -0.9, -0.5,
			-0.24, -0.13, -0.055, 0.055, 0.13, 0.24, 0.5, 0.9, 1.4, 2.4, 3.8, 5.0};
	private static final int[] RETREAT_OPACITY = {0, 10, 15, 20, 32, 54, 58, 196, 216, 216, 196, 58,
			54, 32, 20, 15, 10, 0};
	private static final int RETREAT_SHELL_COLOR = 0xBC97F6;
	private static final int RETREAT_EDGE_COLOR = 0x441E68;
	private static final int RETREAT_LINE_COLOR = 0xEBB1FF;
	private static final int RETREAT_SEGMENTS = 96;
	private static final double[] RETREAT_RADII = new double[RETREAT_HEIGHTS.length];
	private static final int[][] RETREAT_ALPHA = new int[RETREAT_HEIGHTS.length][RETREAT_SEGMENTS];
	private static final double[] RETREAT_COS = new double[RETREAT_SEGMENTS];
	private static final double[] RETREAT_SIN = new double[RETREAT_SEGMENTS];

	static {
		for (int segment = 0; segment < RETREAT_SEGMENTS; segment++) {
			double angle = segment * TURN / RETREAT_SEGMENTS;
			RETREAT_COS[segment] = Math.cos(angle);
			RETREAT_SIN[segment] = Math.sin(angle);
		}
		for (int row = 0; row < RETREAT_HEIGHTS.length; row++) {
			RETREAT_RADII[row] = retreatRadius(RETREAT_HEIGHTS[row]);
		}
	}
	private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediate(new ByteBufferBuilder(65536));
	private static final RenderType RINGS = create("summy_reliquary_range_rings", DefaultVertexFormat.POSITION_COLOR,
			VertexFormat.Mode.QUADS, 65536, false, false, CompositeState.builder()
					.setShaderState(POSITION_COLOR_SHADER)
					.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
					.setDepthTestState(LEQUAL_DEPTH_TEST)
					.setCullState(NO_CULL)
					.setWriteMaskState(COLOR_WRITE)
					.createCompositeState(false));

	private static final RenderType RETREAT = create("summy_reliquary_retreat_shell", DefaultVertexFormat.POSITION_COLOR,
			VertexFormat.Mode.QUADS, 65536, false, false, CompositeState.builder()
					.setShaderState(POSITION_COLOR_SHADER)
					.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
					.setDepthTestState(LEQUAL_DEPTH_TEST)
					.setWriteMaskState(COLOR_WRITE)
					.createCompositeState(false));

	private RangeRingRenderer() {
		super("summy_reliquary_range_rings", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS,
				65536, false, false, () -> {}, () -> {});
	}

	@SubscribeEvent
	public static void render(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || SalvationWhiteLayer.inShadowPass()) return;
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null) return;

		float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
		double time = client.level.getGameTime() % 28800L + partial;
		Vec3 camera = event.getCamera().getPosition();
		Matrix4f matrix = event.getPoseStack().last().pose();
		VertexConsumer buffer = BUFFERS.getBuffer(RINGS);
		for (var player : client.level.players()) {
			float radius = ((SalvationDomain.RangeState) player).summyReliquary$salvationRadius();
			if (radius > 0 && player.isAlive()) {
				Vec3 center = player.getPosition(partial).subtract(camera).add(0, HEIGHT, 0);
				salvation(buffer, matrix, center, radius, time);
			}
		}

		BUFFERS.endBatch(RINGS);

		LivingEntity target = retreatTarget(client);
		if (target != null) {
			Vec3 center = target.getPosition(partial).add(0, RETREAT_EQUATOR, 0);
			retreat(BUFFERS.getBuffer(RETREAT), matrix, client.level, center, camera);
			BUFFERS.endBatch(RETREAT);
		}
	}

	private static void salvation(VertexConsumer buffer, Matrix4f matrix, Vec3 center, double radius, double time) {
		// 旋转只改变荆棘的朝向，呼吸只改变亮度，中心与判定半径始终一致。
		double rotation = time * TURN / 480.0;
		double breath = 0.9 + 0.1 * Math.sin(time * TURN / 80.0);
		double scale = Math.min(radius, 4.5);
		for (int strand = 0; strand < 2; strand++) {
			double phase = strand * Math.PI;
			int color = strand == 0 ? 0x79CBEA : 0xE3F3FF;
			for (int segment = 0; segment < SEGMENTS; segment++) {
				double a = segment * TURN / SEGMENTS;
				double b = (segment + 1) * TURN / SEGMENTS;
				double waveA = Math.sin(a * THORNS + phase);
				double waveB = Math.sin(b * THORNS + phase);
				double r1 = radius + scale * 0.075 * waveA;
				double r2 = radius + scale * 0.075 * waveB;
				int alpha = (int) (breath * (150 + 75 * Math.cos(a * THORNS + phase)));
				band(buffer, matrix, center, a + rotation, b + rotation, r1, r2, scale * 0.053, color, 30);
				band(buffer, matrix, center, a + rotation, b + rotation, r1, r2, scale * 0.033, color, alpha);
			}
			for (int thorn = 0; thorn < THORNS * 2; thorn++) {
				double angle = (Math.PI * (thorn + 0.5) - phase) / THORNS;
				int side = thorn % 2 == 0 ? 1 : -1;
				double root = radius + side * scale * 0.075;
				double direction = angle + rotation;
				int alpha = (int) (breath * 199);
				vertex(buffer, matrix, center, direction - 0.051, root, color, alpha);
				vertex(buffer, matrix, center, direction + 0.055, root - side * scale * 0.015, color, alpha);
				vertex(buffer, matrix, center, direction + 0.101, root + side * scale * 0.115, color, alpha);
				vertex(buffer, matrix, center, direction + 0.038, root + side * scale * 0.080, color, alpha);
			}
		}
	}

	static LivingEntity retreatTarget(Minecraft client) {
		if (client.player == null || client.level == null) return null;
		int id = ((DemonShadow.State) client.player).summyReliquary$retreatTarget();
		return client.level.getEntity(id) instanceof LivingEntity target && target.isAlive() && !target.isRemoved()
				? target : null;
	}

	private static double retreatRadius(double height) {
		// 赤道两侧保留一格高的等半径边界，上下球面从此处圆滑收束。
		double bend = Math.max(0, Math.abs(height) - 0.5);
		double radius = DemonShadow.RETREAT_RADIUS;
		return Math.sqrt(radius * radius - bend * bend);
	}

	private static void retreat(VertexConsumer buffer, Matrix4f matrix, ClientLevel level, Vec3 center, Vec3 camera) {
		Vec3 relative = camera.subtract(center);
		double limit = retreatRadius(Mth.clamp(relative.y, RETREAT_HEIGHTS[0], RETREAT_HEIGHTS[RETREAT_HEIGHTS.length - 1]));
		// 根据视点只提交朝向镜头的一层，避免近侧与远侧壳面混成重色。
		boolean inside = relative.horizontalDistanceSqr() < limit * limit;
		boolean cameraUnderwater = waterAt(level, new BlockPos.MutableBlockPos(), camera.x, camera.y, camera.z);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int row = 1; row < RETREAT_HEIGHTS.length - 1; row++) {
			double height = RETREAT_HEIGHTS[row];
			double y = center.y + height;
			double radius = RETREAT_RADII[row];
			boolean border = Math.abs(height) <= 0.13;
			float submergedScale = border ? (cameraUnderwater ? 0.88F : 0.72F)
					: (cameraUnderwater ? 0.65F : 0.30F);
			for (int segment = 0; segment < RETREAT_SEGMENTS; segment++) {
				double x = center.x + RETREAT_COS[segment] * radius;
				double z = center.z + RETREAT_SIN[segment] * radius;
				int alpha = RETREAT_OPACITY[row];
				if (waterAt(level, pos, x, y, z)) alpha = Math.round(alpha * submergedScale);
				RETREAT_ALPHA[row][segment] = alpha;
			}
		}
		Vec3 origin = center.subtract(camera);
		for (int row = 0; row < RETREAT_HEIGHTS.length - 1; row++) {
			for (int segment = 0; segment < RETREAT_SEGMENTS; segment++) {
				int next = (segment + 1) % RETREAT_SEGMENTS;
				int a = inside ? next : segment;
				int b = inside ? segment : next;
				retreatVertex(buffer, matrix, origin, row, a);
				retreatVertex(buffer, matrix, origin, row + 1, a);
				retreatVertex(buffer, matrix, origin, row + 1, b);
				retreatVertex(buffer, matrix, origin, row, b);
			}
		}
	}

	private static boolean waterAt(ClientLevel level, BlockPos.MutableBlockPos position, double x, double y, double z) {
		position.set(x, y, z);
		var fluid = level.getFluidState(position);
		return fluid.is(FluidTags.WATER) && y < position.getY() + fluid.getHeight(level, position);
	}

	private static void retreatVertex(VertexConsumer buffer, Matrix4f matrix, Vec3 origin, int row, int segment) {
		double radius = RETREAT_RADII[row];
		float x = (float) (origin.x + RETREAT_COS[segment] * radius);
		float y = (float) (origin.y + RETREAT_HEIGHTS[row]);
		float z = (float) (origin.z + RETREAT_SIN[segment] * radius);
		double height = Math.abs(RETREAT_HEIGHTS[row]);
		int color = RETREAT_SHELL_COLOR;
		if (height <= 0.055) color = RETREAT_LINE_COLOR;
		else if (height <= 0.13) color = RETREAT_EDGE_COLOR;
		int alpha = RETREAT_ALPHA[row][segment];
		buffer.addVertex(matrix, x, y, z).setColor((color >> 16) & 255, (color >> 8) & 255, color & 255, alpha);
	}

	private static void band(VertexConsumer buffer, Matrix4f matrix, Vec3 center, double a, double b,
			double r1, double r2, double halfWidth, int color, int alpha) {
		vertex(buffer, matrix, center, a, r1 - halfWidth, color, alpha);
		vertex(buffer, matrix, center, a, r1 + halfWidth, color, alpha);
		vertex(buffer, matrix, center, b, r2 + halfWidth, color, alpha);
		vertex(buffer, matrix, center, b, r2 - halfWidth, color, alpha);
	}

	private static void vertex(VertexConsumer buffer, Matrix4f matrix, Vec3 center,
			double angle, double radius, int color, int alpha) {
		float x = (float) (center.x + Math.cos(angle) * radius);
		float y = (float) center.y;
		float z = (float) (center.z + Math.sin(angle) * radius);
		buffer.addVertex(matrix, x, y, z).setColor((color >> 16) & 255, (color >> 8) & 255, color & 255, alpha);
	}
}
