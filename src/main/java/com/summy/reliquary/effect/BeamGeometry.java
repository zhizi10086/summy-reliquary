package com.summy.reliquary.effect;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 两种射线共用的转向与有限圆柱碰撞。方向参数为单位向量。 */
final class BeamGeometry {
	private static final double EPSILON = 1.0E-9D;
	private static final double MAX_TURN = Math.toRadians(12.0D);
	private static final Direction.Axis[] AXES = Direction.Axis.values();

	private BeamGeometry() {
	}

	static Vec3 turnTowards(Vec3 direction, Vec3 look) {
		Vec3 desired = look.normalize();
		if (desired.lengthSqr() < EPSILON) {
			return direction;
		}
		double cosine = direction.dot(desired);
		if (cosine >= Math.cos(MAX_TURN)) {
			return desired;
		}
		Vec3 tangent = desired.subtract(direction.scale(cosine));
		if (tangent.lengthSqr() < EPSILON * EPSILON) {
			// 正好反向时固定选一个垂直方向，避免回头时的转向不确定。
			Vec3 reference = Math.abs(direction.y) < 0.9D ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
			tangent = direction.cross(reference);
		}
		return direction.scale(Math.cos(MAX_TURN))
				.add(tangent.scale(Math.sin(MAX_TURN) / tangent.length())).normalize();
	}

	static boolean intersects(Vec3 origin, Vec3 direction, double length, double radius, AABB bounds) {
		if (axisIntersects(origin, direction, length, bounds)) {
			return true;
		}

		// 先用两端平面裁剪 AABB，再将裁剪后的凸体投影到轴的法平面。
		// 若轴未穿过盒子，投影离轴最近处在顶点或边上，检查顶点和连线即可。
		Vec3[] corners = new Vec3[8];
		double[] axial = new double[8];
		List<Vec3> projected = new ArrayList<>(8);
		double radiusSquared = (radius + EPSILON) * (radius + EPSILON);
		for (int i = 0; i < corners.length; i++) {
			Vec3 corner = new Vec3((i & 1) == 0 ? bounds.minX : bounds.maxX,
					(i & 2) == 0 ? bounds.minY : bounds.maxY,
					(i & 4) == 0 ? bounds.minZ : bounds.maxZ).subtract(origin);
			corners[i] = corner;
			axial[i] = corner.dot(direction);
			if (axial[i] >= -EPSILON && axial[i] <= length + EPSILON
					&& addProjection(projected, corner, direction, axial[i], radiusSquared)) {
				return true;
			}
		}
		for (int i = 0; i < corners.length; i++) {
			for (int bit = 1; bit < corners.length; bit <<= 1) {
				if ((i & bit) != 0) {
					continue;
				}
				int other = i | bit;
				if (clipEdge(projected, corners[i], corners[other], axial[i], axial[other], direction, 0.0D, radiusSquared)
						|| clipEdge(projected, corners[i], corners[other], axial[i], axial[other], direction, length, radiusSquared)) {
					return true;
				}
			}
		}
		return false;
	}

	/** 求束轴在三个坐标范围内的共同区间，端点和盒面的接触也算命中。 */
	private static boolean axisIntersects(Vec3 origin, Vec3 direction, double length, AABB bounds) {
		double enter = 0.0D;
		double exit = length;
		for (Direction.Axis axis : AXES) {
			double min = bounds.min(axis) - origin.get(axis) - EPSILON;
			double max = bounds.max(axis) - origin.get(axis) + EPSILON;
			double component = direction.get(axis);
			if (component == 0.0D) {
				if (min > 0.0D || max < 0.0D) {
					return false;
				}
				continue;
			}
			double first = min / component;
			double second = max / component;
			enter = Math.max(enter, Math.min(first, second));
			exit = Math.min(exit, Math.max(first, second));
			if (enter > exit) {
				return false;
			}
		}
		return true;
	}

	private static boolean clipEdge(List<Vec3> projected, Vec3 from, Vec3 to, double fromAxial, double toAxial,
			Vec3 direction, double plane, double radiusSquared) {
		if (!(Math.min(fromAxial, toAxial) < plane && plane < Math.max(fromAxial, toAxial))) {
			return false;
		}
		Vec3 point = from.lerp(to, (plane - fromAxial) / (toAxial - fromAxial));
		return addProjection(projected, point, direction, plane, radiusSquared);
	}

	private static boolean addProjection(List<Vec3> projected, Vec3 point, Vec3 direction, double axial,
			double radiusSquared) {
		Vec3 radial = point.subtract(direction.scale(axial));
		if (radial.lengthSqr() <= radiusSquared) {
			return true;
		}
		for (Vec3 old : projected) {
			Vec3 edge = radial.subtract(old);
			double along = -old.dot(edge);
			double lengthSquared = edge.lengthSqr();
			if (along > 0.0D && along < lengthSquared
					&& old.lengthSqr() - along * along / lengthSquared <= radiusSquared) {
				return true;
			}
		}
		projected.add(radial);
		return false;
	}
}
