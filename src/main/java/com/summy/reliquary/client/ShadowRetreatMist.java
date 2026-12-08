package com.summy.reliquary.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.summy.reliquary.effect.DemonShadow;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** 仪式法袍的撤离雾片，沿地表向外流动，在水平判定边界前抬升。 */
final class ShadowRetreatMist {
	private static final int SECTORS = 16;
	private static final int MAX_SHEETS = 48;
	private static final int LENGTH_STEPS = 16;
	private static final int WIDTH_STEPS = 10;
	private static final double MAX_CREST_HEIGHT = 1.35;
	private static final double TURN = Math.PI * 2.0;
	private static final RandomSource RANDOM = RandomSource.create();
	private static final List<Sheet> SHEETS = new ArrayList<>(MAX_SHEETS);
	private static final double[] NEXT_BIRTH = new double[SECTORS];
	private static final Long2DoubleOpenHashMap SURFACE = new Long2DoubleOpenHashMap(512);
	private static final BlockPos.MutableBlockPos SAMPLE_POS = new BlockPos.MutableBlockPos();

	private static ClientLevel level;
	private static LocalPlayer player;
	private static LivingEntity anchor;
	private static Vec3 origin;
	private static boolean emitting;
	private static int tick;

	private ShadowRetreatMist() {
	}

	static void tick(Minecraft client) {
		if (client.level != level || client.player != player) {
			clear();
			level = client.level;
			player = client.player;
		}
		if (level == null || player == null || client.isPaused()) return;
		if (!player.isAlive() || player.isSpectator()) {
			clear();
			return;
		}

		tick++;
		LivingEntity target = RangeRingRenderer.retreatTarget(client);
		if (anchor != null && (!anchor.isAlive() || anchor.isRemoved() || level.getEntity(anchor.getId()) != anchor)) {
			clear();
		}
		if (target != null) {
			if (target != anchor) {
				clear();
				anchor = target;
			}
			if (!emitting) {
				for (int sector = 0; sector < SECTORS; sector++) {
					NEXT_BIRTH[sector] = tick - 1 + RANDOM.nextDouble() * 3.4;
				}
			}
			emitting = true;
			origin = target.position();
		} else if (emitting) {
			// 完成撤离后保留余雾。目标失效则立即清除。
			if (((DemonShadow.State) player).summyReliquary$finishedRetreatTarget() != anchor.getId()) {
				clear();
				return;
			}
			emitting = false;
		}

		SHEETS.removeIf(sheet -> tick - 1 - sheet.birth >= sheet.travel + sheet.dissolve);
		if (emitting) {
			for (int sector = 0; sector < SECTORS && SHEETS.size() < MAX_SHEETS; sector++) {
				if (tick >= NEXT_BIRTH[sector]) {
					SHEETS.add(Sheet.create(sector, NEXT_BIRTH[sector]));
					NEXT_BIRTH[sector] = tick + 14 + RANDOM.nextDouble() * 15;
				}
			}
		} else if (SHEETS.isEmpty()) {
			clear();
		}
	}

	private static void clear() {
		SHEETS.clear();
		anchor = null;
		origin = null;
		emitting = false;
	}

	static boolean visible(Minecraft client) {
		if (client.level != level || client.player != player || anchor == null
				|| !anchor.isAlive() || anchor.isRemoved() || SHEETS.isEmpty()) return false;
		DemonShadow.State state = (DemonShadow.State) player;
		return state.summyReliquary$retreatTarget() == anchor.getId()
				|| state.summyReliquary$finishedRetreatTarget() == anchor.getId();
	}

	static void render(VertexConsumer buffer, Matrix4f matrix, Vec3 camera, float partial) {
		Vec3 center = emitting ? anchor.getPosition(partial) : origin;
		Vec3 relative = center.subtract(camera);
		SURFACE.clear();
		double ageTime = tick - 1 + partial;
		for (Sheet sheet : SHEETS) drawSheet(buffer, matrix, center, relative, ageTime, sheet, false);
	}

	private static final List<Sheet> PREVIEW_SHEETS = previewSheets();
	private static final Matrix4f PREVIEW_MATRIX = new Matrix4f();

	private static List<Sheet> previewSheets() {
		RandomSource random = RandomSource.create(53);
		List<Sheet> sheets = new ArrayList<>();
		for (int start = 0; start < 38; start += 7) {
			for (int sector = start == 0 ? 0 : start % 4; sector < SECTORS; sector += start == 0 ? 1 : 3) {
				sheets.add(Sheet.create(sector, start + random.nextDouble() * 2, random));
			}
		}
		return List.copyOf(sheets);
	}

	static void preview(VertexConsumer buffer, Vec3 feet, float tick) {
		for (Sheet sheet : PREVIEW_SHEETS) drawSheet(buffer, PREVIEW_MATRIX, feet, feet, tick, sheet, true);
	}

	private static void drawSheet(VertexConsumer buffer, Matrix4f matrix, Vec3 center, Vec3 relative,
			double time, Sheet sheet, boolean flat) {
		double age = time - sheet.birth;
		double progress = Mth.clamp(age / sheet.travel, 0, 1);
		double arrival = 1 - Math.pow(1 - progress, 1.27);
		double dissolve = smooth((age - sheet.travel) / sheet.dissolve);
		double opacity = smooth(age / 2.8) * (1 - dissolve) * sheet.strength;
		if (opacity <= 0.003) return;
		double front = 0.34 + (sheet.edge + 0.67 * sheet.peak - 0.34) * arrival + 1.2 * dissolve;
		mesh(buffer, matrix, center, relative, sheet, front, opacity, flat);
	}

	private static void mesh(VertexConsumer buffer, Matrix4f matrix, Vec3 center, Vec3 relative,
			Sheet sheet, double front, double opacity, boolean flat) {
		double start = Math.max(0.23, front - 7.4);
		double end = Math.min(sheet.edge + 0.17, front + 0.62);
		if (start >= end) return;

		// 两行交替复用，雾面沿高度场弯曲，颜色和透明度按顶点连续过渡。
		MistRow previous = ROW_A;
		MistRow current = ROW_B;
		fill(previous, center, relative, sheet, start, front, opacity, flat);
		for (int row = 1; row <= LENGTH_STEPS; row++) {
			// 雾片前端的网格更密，避免短渐变被拉成一整格。
			double remaining = 1 - row / (double) LENGTH_STEPS;
			double radius = Mth.lerp(1 - Math.pow(remaining, 1.45), start, end);
			fill(current, center, relative, sheet, radius, front, opacity, flat);
			for (int col = 0; col < WIDTH_STEPS; col++) {
				if ((previous.argb[col] | current.argb[col] | current.argb[col + 1] | previous.argb[col + 1]) >>> 24 == 0) {
					continue;
				}
				// 两层以朝上的绕序提交，卷边背面由无剔除材质保留。
				vertex(buffer, matrix, previous, col);
				vertex(buffer, matrix, previous, col + 1);
				vertex(buffer, matrix, current, col + 1);
				vertex(buffer, matrix, current, col);
				upperVertex(buffer, matrix, previous, col);
				upperVertex(buffer, matrix, previous, col + 1);
				upperVertex(buffer, matrix, current, col + 1);
				upperVertex(buffer, matrix, current, col);
			}
			MistRow swap = previous;
			previous = current;
			current = swap;
		}
	}

	private static final MistRow ROW_A = new MistRow();
	private static final MistRow ROW_B = new MistRow();

	private static void fill(MistRow row, Vec3 center, Vec3 relative, Sheet sheet,
			double radius, double front, double opacity, boolean flat) {
		double lift = Mth.clamp((radius - sheet.edge + 3.25) / 3.25, 0, 1);
		double crowd = smooth((radius - 1.6) / 9.6);
		double bend = 0.084 * Math.sin(radius * 0.53 + sheet.seed) * smooth(radius / 8);
		double limit = 1 - smooth((radius - sheet.edge + 0.26) / 0.43);
		for (int col = 0; col <= WIDTH_STEPS; col++) {
			double side = 2.0 * col / WIDTH_STEPS - 1;
			double angle = sheet.angle + bend + side * sheet.width;
			double dx = radius * Math.cos(angle);
			double dz = radius * Math.sin(angle);
			double lobes = 0.5 + 0.28 * Math.sin(radius * 1.71 - front * 1.09 + 3.9 * side + sheet.seed)
					+ 0.22 * Math.sin(radius * 3.17 - 5.7 * side + sheet.seed * 0.61);
			double peak = sheet.peak * (0.89 + 0.18 * lobes - 0.13 * side * side);
			double height = peak * lift * lift * lift;
			double behind = front - radius - height * 0.34 + 0.64 * (lobes - 0.5);
			// 前沿和两侧保留短过渡，内侧拖尾随距离柔和退淡。
			double body = smooth((behind + 0.25) / 0.18) * (1 - smooth((behind - 1.30) / 5.45));
			double sideLimit = 0.76 + 0.22 * (lobes - 0.5);
			double edge = smooth((sideLimit - Math.abs(side)) / 0.14);
			if (col == 0 || col == WIDTH_STEPS) edge = 0;
			double thickness = 0.11 + 0.13 * crowd + 0.09 * lift;
			double ripple = thickness * (lobes - 0.28) * (0.4 + 0.6 * lift);
			double launch = 0.24 * (1 - smooth((front - 1.5) / 5.0));
			double density = opacity * body * edge * limit * (0.95 + launch + 0.47 * crowd + 0.21 * lift);
			int alpha = (int) Math.min(208, 220 * density * (0.52 + 0.48 * smooth(lobes)));
			double tint = smooth(lobes) * (0.80 + 0.20 * lift);
			int red = (int) Mth.lerp(tint, 111, 226);
			int green = (int) Mth.lerp(tint, 34, 146);
			int blue = (int) Mth.lerp(tint, 175, 255);
			row.x[col] = (float) (relative.x + dx);
			double ground = flat ? relative.y : surface(center, dx, dz) - center.y + relative.y;
			double lower = 0.11 + height + ripple;
			double upper = lower + thickness * (0.55 + 0.80 * lobes);
			row.y[col] = (float) (ground + Math.min(MAX_CREST_HEIGHT - 0.08, lower));
			row.upper[col] = (float) (ground + Math.min(MAX_CREST_HEIGHT, upper));
			row.z[col] = (float) (relative.z + dz);
			row.argb[col] = alpha << 24 | red << 16 | green << 8 | blue;
		}
	}

	private static double surface(Vec3 center, double dx, double dz) {
		double x = center.x + dx - 0.5;
		double z = center.z + dz - 0.5;
		int left = Mth.floor(x);
		int near = Mth.floor(z);
		double a = Mth.lerp(x - left, column(center, left, near), column(center, left + 1, near));
		double b = Mth.lerp(x - left, column(center, left, near + 1), column(center, left + 1, near + 1));
		return Mth.lerp(z - near, a, b);
	}

	private static double column(Vec3 center, int x, int z) {
		long key = BlockPos.asLong(x, 0, z);
		double cached = SURFACE.getOrDefault(key, Double.NaN);
		if (!Double.isNaN(cached)) return cached;
		double height = sampleColumn(center.y, x, z);
		SURFACE.put(key, height);
		return height;
	}

	private static double sampleColumn(double originY, int x, int z) {
		int base = Mth.floor(originY);
		double maximum = originY + 1.0;
		for (int y = base + 1; y >= base - 4; y--) {
			SAMPLE_POS.set(x, y, z);
			var fluid = level.getFluidState(SAMPLE_POS);
			if (fluid.is(FluidTags.WATER) && !level.getFluidState(SAMPLE_POS.above()).is(FluidTags.WATER)) {
				double water = y + fluid.getHeight(level, SAMPLE_POS);
				if (water <= maximum) return water + 0.025;
			}
			VoxelShape shape = level.getBlockState(SAMPLE_POS).getCollisionShape(level, SAMPLE_POS);
			if (!shape.isEmpty()) {
				double ground = y + shape.bounds().maxY;
				if (ground <= maximum) return ground;
			}
		}
		return originY;
	}

	private static double smooth(double value) {
		double x = Mth.clamp(value, 0, 1);
		return x * x * (3 - 2 * x);
	}

	private static void vertex(VertexConsumer buffer, Matrix4f matrix, MistRow row, int point) {
		vertex(buffer, matrix, row, point, row.y[point], row.argb[point]);
	}

	private static void upperVertex(VertexConsumer buffer, Matrix4f matrix, MistRow row, int point) {
		int alpha = (int) ((row.argb[point] >>> 24) * 0.32);
		vertex(buffer, matrix, row, point, row.upper[point], alpha << 24 | 0xC181EE);
	}

	private static void vertex(VertexConsumer buffer, Matrix4f matrix, MistRow row, int point, float y, int color) {
		buffer.vertex(matrix, row.x[point], y, row.z[point])
				.color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).endVertex();
	}

	private static final class MistRow {
		final float[] x = new float[WIDTH_STEPS + 1];
		final float[] y = new float[WIDTH_STEPS + 1];
		final float[] upper = new float[WIDTH_STEPS + 1];
		final float[] z = new float[WIDTH_STEPS + 1];
		final int[] argb = new int[WIDTH_STEPS + 1];
	}

	private record Sheet(double birth, double angle, double width, double edge, double peak,
			double travel, double dissolve, double strength, double seed) {
		static Sheet create(int sector, double birth) {
			return create(sector, birth, RANDOM);
		}

		static Sheet create(int sector, double birth, RandomSource random) {
			return new Sheet(birth, TURN * sector / SECTORS + (random.nextDouble() - 0.5) * 0.39,
					0.22 + random.nextDouble() * 0.20, DemonShadow.RETREAT_RADIUS - 0.52 + random.nextDouble() * 1.02,
					0.82 + random.nextDouble() * 0.32, 17.8 + random.nextDouble() * 7,
					8.4 + random.nextDouble() * 7.5, 0.61 + random.nextDouble() * 0.39, random.nextDouble() * 48);
		}
	}
}
