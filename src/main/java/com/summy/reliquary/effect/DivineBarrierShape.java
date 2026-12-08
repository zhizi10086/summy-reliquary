package com.summy.reliquary.effect;

import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** 中心固定、两翼沿圆柱面向施法者回弯的圆角屏障。 */
public record DivineBarrierShape(Vec3 center, Vec3 normal, Vec3 right, Vec3 up,
		double halfWidth, double halfHeight, double curvature) {
	private static final double EPSILON = 1.0E-8D;

	public static double curvature(double halfWidth, double distance) {
		// 维持温和的翼缘角度，并让极近的屏障收浅，远端中心位置保持不变。
		double sag = Math.min(0.5D, Math.min(halfWidth / 6.0D, distance * 0.5D));
		return 2.0D * sag / (halfWidth * halfWidth + sag * sag);
	}

	public double cornerRadius() {
		return Math.min(0.36D, Math.min(halfWidth, halfHeight));
	}

	@Nullable
	public Hit intersection(Vec3 from, Vec3 to) {
		Vec3 relative = from.subtract(center);
		Vec3 segment = to.subtract(from);
		double x = relative.dot(right);
		double z = relative.dot(normal);
		double dx = segment.dot(right);
		double dz = segment.dot(normal);

		// 用曲率代替巨大圆半径，令方程能平滑退化为平面。
		double a = curvature * (dx * dx + dz * dz);
		double b = 2.0D * (curvature * (x * dx + z * dz) + dz);
		double c = curvature * (x * x + z * z) + 2.0D * z;
		if (a < EPSILON) {
			return Math.abs(b) < EPSILON ? null : hitAt(from, segment, -c / b);
		}
		double discriminant = b * b - 4.0D * a * c;
		if (discriminant <= 0.0D) {
			return null;
		}
		double q = -0.5D * (b + Math.copySign(Math.sqrt(discriminant), b));
		double first = q / a;
		double second = c / q;
		Hit nearHit = hitAt(from, segment, Math.min(first, second));
		return nearHit != null ? nearHit : hitAt(from, segment, Math.max(first, second));
	}

	@Nullable
	private Hit hitAt(Vec3 from, Vec3 segment, double along) {
		if (along < 0.0D || along > 1.0D) {
			return null;
		}
		Vec3 point = from.add(segment.scale(along));
		Vec3 local = point.subtract(center);
		// 圆柱背面没有屏障，只接受靠法线一侧的壳面。
		if (1.0D + local.dot(normal) * curvature <= 0.0D) {
			return null;
		}
		double horizontal = local.dot(right);
		double vertical = local.dot(up);
		double corner = cornerRadius();
		double x = Math.abs(horizontal) - halfWidth;
		double y = Math.abs(vertical) - halfHeight;
		if (x > EPSILON || y > EPSILON) {
			return null;
		}
		double cornerX = Math.max(0.0D, x + corner);
		double cornerY = Math.max(0.0D, y + corner);
		return cornerX * cornerX + cornerY * cornerY <= corner * corner + EPSILON
				? new Hit(point, horizontal, vertical, along) : null;
	}

	public record Hit(Vec3 point, double horizontal, double vertical, double along) {}
}
