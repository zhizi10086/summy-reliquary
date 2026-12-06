package com.summy.reliquary.client;

import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 厄咒的膜、光丝及屏幕等宽光带，均从同一锥轴生成。 */
final class HexSealCastGeometry {
	private static final double TAU = 2 * Math.PI;
	private static final int BLUE = 0x528cff, CYAN = 0x65e8fa, VIOLET = 0x8752f7;
	private static final int PINK = 0xd991f5, WHITE = 0xe5edff, GOLD = 0xffd192;
	private static final int[] COLORS = {BLUE, VIOLET, CYAN, PINK, BLUE, 0x83f2d7, GOLD};
	private final float angle;
	private final float range;
	private final List<Thread> threads = new ArrayList<>();
	private final float end;

	HexSealCastGeometry(int seed, float angle, float range) {
		this.angle = angle;
		this.range = range;
		Random random = new Random(seed);
		float last = 0;
		for (int i = 0; i < 36; i++) {
			float polar = angle * (0.16F + 0.24F * (i % 4) + (random.nextFloat() - 0.5F) * 0.16F);
			float onset = 0.18F + random.nextFloat() * 1.17F;
			float life = i == 0 ? 23.7F : 10 + random.nextFloat() * 13.7F;
			threads.add(new Thread(i * 2.40 + random.nextDouble() * 0.44, polar, random.nextDouble() * TAU,
					(random.nextDouble() - 0.5) * 1.4, onset, life, 0.80F + random.nextFloat() * 0.22F,
					0.28F + random.nextFloat() * 0.18F, 0.75F + random.nextFloat() * 0.75F, COLORS[i % COLORS.length]));
			last = Math.max(last, life);
		}
		end = last;
	}

	float end() { return end; }

	void draw(Mesh mesh, Vec3 origin, Vec3 axis, float age, boolean first) {
		var cone = new Cone(origin, axis);
		float exposure = first ? 0.42F : 0.95F;
		if (age < 0) {
			prepare(mesh, cone, age, exposure, first);
			return;
		}
		float reach = range * mix(0.66F, 1, smooth(0, 0.38F, age));
		float film = mix(0.68F, 1, smooth(0, 0.75F, age)) * (1 - smooth(1.46F, 5.3F, age));
		float flash = smooth(0, 0.34F, age) * (1 - smooth(0.78F, 2.23F, age));
		if (flash > 0.002F) {
			Vec3 mouth = cone.point(first ? 4.25 : 0.72, 0, 0);
			float core = flash * exposure * (first ? 0.50F : 1);
			mesh.glow(mouth, first ? 0.063F : 0.085F, VIOLET, core * 0.79F);
			mesh.glow(mouth, first ? 0.031F : 0.041F, CYAN, core * 0.93F);
			mesh.glow(mouth, first ? 0.010F : 0.016F, WHITE, core);
			mesh.glow(cone.point(reach * 0.55, angle * 0.23, age * 0.72), 0.072F, BLUE, core * 0.38F);
		}
		if (film > 0.002F) membrane(mesh, cone, age, reach, film * exposure, first);
		float launch = smooth(0, 0.25F, age) * (1 - smooth(0.65F, 2.65F, age));
		if (launch > 0.002F) launch(mesh, cone, age, reach, launch * exposure, first);
		filaments(mesh, cone, age, reach, exposure, first);
	}

	private void prepare(Mesh mesh, Cone cone, float age, float light, boolean first) {
		float ready = smooth(-5, -3.9F, age) * (1 - smooth(-2.15F, -0.65F, age));
		float line = smooth(-0.90F, -0.54F, age) * (1 - smooth(-0.12F, 0, age));
		if (ready > 0.002F) {
			mesh.glow(cone.point(first ? 4.25 : 0.84, angle * 0.18, 4.71), 0.072F, VIOLET, ready * light * 0.69F);
			for (int band = 0; band < 3; band++) {
				double radius = Math.min(range * 0.65, 1.65 + band * 0.60);
				float opacity = ready * light * (0.53F - band * 0.09F);
				for (int i = 0; i < 28; i++) {
					double az = i * TAU / 28 + age * 0.25 + band;
					mesh.line(cone.point(radius, angle * 0.55, az), cone.point(radius, angle * 0.55, az + 0.18),
							0.00135F, band == 1 ? BLUE : VIOLET, opacity);
				}
			}
			// 预备范围用世界坐标绘制，边缘和生效角度共用服务端数据。
			if (angle < Math.PI - 0.01) {
				for (int i = 0; i < 48; i++) {
					double azimuth = i * TAU / 48;
					mesh.line(cone.point(range, angle, azimuth), cone.point(range, angle, azimuth + TAU / 48),
							0.00085F, BLUE, ready * light * 0.26F);
				}
			}
		}
		if (line > 0.002F) {
			Vec3 anchor = cone.point(first ? 4.25 : 0.72, 0, 0);
			mesh.flashLine(anchor, first ? 0.23F : 0.174F, 0.0032F, BLUE, line * light * 0.85F);
			mesh.flashLine(anchor, first ? 0.19F : 0.145F, 0.0014F, WHITE, line * light);
		}
	}

	private void membrane(Mesh mesh, Cone cone, float age, float reach, float light, boolean first) {
		float start = first ? 0.30F : 0.075F;
		for (int strip = 0; strip < 18; strip++) {
			float u = mix(start, 1, strip / 18F), v = mix(start, 1, (strip + 1) / 18F);
			for (int sector = 0; sector < 32; sector++) {
				double a = sector * TAU / 32, b = (sector + 1) * TAU / 32;
				float wave = (float) (0.5 + 0.5 * Math.sin(17 * u - 3.7 * age + 2.4 * Math.sin(2 * a + 0.65)));
				int color = COLORS[(sector / 4 + strip / 5) % COLORS.length];
				float opacity = light * (0.023F + 0.062F * wave * wave) * smooth(start, start + 0.15F, u);
				mesh.surface(wave(cone, u, a, 1, age, reach), wave(cone, v, a, 1, age, reach),
						wave(cone, v, b, 1, age, reach), wave(cone, u, b, 1, age, reach), color, opacity);
			}
		}
		// 亮褶从外缘折向锥体内部，并沿轴前进。
		for (int fold = 0; fold < 18; fold++) {
			double az = (fold % 9) * TAU / 9 + 0.25 * Math.sin(fold * 3.15 + 0.78);
			float center = (0.30F * age + 0.235F * (fold % 9) + 0.50F * (fold / 9)) % 1.17F;
			float strength = light * smooth(start, start + 0.25F, center) * (1 - smooth(0.91F, 1.07F, center));
			Vec3 previous = null, previousEdge = null;
			for (int j = 0; j <= 20; j++) {
				float radial = mix(0.12F, 0.99F, j / 20F);
				float along = clamp(center + (float) (0.14 * Math.cos(radial * 4.8 + fold * 0.68)
						+ 0.087 * Math.sin(radial * 8.2 - age * 0.91F)));
				double direction = az + 0.17 * Math.sin(radial * 4 + age * 1.15F);
				Vec3 point = wave(cone, along, direction, radial, age, reach);
				Vec3 edge = wave(cone, Math.min(1, along + 0.065F), direction + 0.10, radial, age, reach);
				if (previous != null) {
					int color = COLORS[fold % COLORS.length];
					mesh.surface(previous, point, edge, previousEdge, color, strength * 0.054F);
					mesh.line(previous, point, 0.0016F, color, strength * 0.43F);
				}
				previous = point;
				previousEdge = edge;
			}
		}
	}

	private Vec3 wave(Cone cone, float u, double az, float radial, float age, float reach) {
		double ripple = 0.78 * (0.042 * Math.sin(17 * u - 3.7 * age + 2.4 * Math.sin(2 * az + 0.65))
				+ 0.024 * Math.sin(33 * u - 5 * age + 5 * az));
		return cone.point(reach * (u + u * ripple * 0.7), angle * radial * (1 + ripple), az);
	}

	private void launch(Mesh mesh, Cone cone, float age, float reach, float light, boolean first) {
		for (int i = 0; i < 11; i++) {
			Thread thread = threads.get(i * 3);
			float lo = (first ? 0.32F : 0.09F) + 0.20F * smooth(0.5F, 2.4F, age);
			float hi = 0.50F + 0.48F * smooth(0, 0.86F, age);
			Vec3 previous = null;
			for (int j = 0; j <= 16; j++) {
				float f = j / 16F;
				float u = mix(lo, hi, f);
				Vec3 next = cone.point(reach * u, thread.polar() + angle * 0.14 * u,
						thread.azimuth() + 0.19 * Math.sin(6 * u + thread.phase()));
				if (previous != null) {
					float weight = (float) Math.sin(Math.PI * (j - 0.5) / 16);
					mesh.line(previous, next, 0.0062F * weight, thread.color(), light * weight * 0.50F);
					mesh.line(previous, next, 0.0017F * weight, WHITE, light * weight * 0.78F);
				}
				previous = next;
			}
		}
	}

	private void filaments(Mesh mesh, Cone cone, float age, float reach, float exposure, boolean first) {
		for (int i = 0; i < threads.size(); i++) {
			Thread r = threads.get(i);
			float alpha = smooth(r.onset(), r.onset() + 1.7F, age)
					* (1 - smooth(r.end() * 0.41F, r.end(), age)) * exposure;
			if (alpha < 0.003F) continue;
			float carry = Math.max(0, age - r.onset() - 2) * r.velocity();
			float tail = mix(0.11F + 0.03F * (i % 4), r.tip() - 0.23F, smooth(3, r.end() * 0.84F, age));
			Vec3 previous = null;
			for (int j = 0; j <= 32; j++) {
				float f = j / 32F;
				float u = mix(tail, r.tip(), f);
				double az = r.azimuth() + r.spin() * u + 0.47 * Math.sin(u * 8.2 + r.phase() - age * 0.31)
						+ 0.18 * Math.sin(u * 19.7 + r.phase() - age * 0.38);
				double polar = Math.max(0, Math.min(angle, r.polar() + angle * 0.10 * Math.sin(u * 8.9 + r.phase() - age * 0.36)));
				// 光丝脱离膜后继续向前，不在判定边界急停。
				Vec3 point = cone.point(reach * u, polar, az).add(cone.axis.scale(carry));
				if (previous != null) {
					float mid = (j - 0.5F) / 32;
					float edge = smooth(0, 0.29F, mid) * (1 - smooth(0.68F, 1, mid));
					float pulse = (float) (0.78 + 0.22 * Math.cos(mid * 8.2 + r.phase() - age * 0.47));
					float distance = (float) mesh.camera.distanceTo(point);
					float beam = alpha * edge * pulse * smooth(0.35F, first ? 4 : 2.4F, distance);
					float width = r.width() * edge;
					mesh.line(previous, point, width * 0.0040F, r.color(), beam * 0.22F);
					mesh.line(previous, point, width * 0.0017F, r.color(), beam * 0.68F);
					mesh.line(previous, point, width * 0.0008F, WHITE, beam * 0.62F);
				}
				previous = point;
			}
		}
	}

	static void body(Mesh mesh, Vec3 base, float yaw, float height, boolean crouched) {
		// 独立遮罩按原版身体各部位宽度建立，避免半透明层漏出身后的强光。
		double r = Math.toRadians(-yaw);
		double scale = height / (crouched ? 1.50 : 1.80);
		mesh.box(base, r, scale, -0.25, -0.25, crouched ? 1.25 : 1.47, 0.25, 0.25, crouched ? 1.73 : 1.97);
		mesh.box(base, r, scale, -0.25, -0.14, 0.76, 0.25, 0.14, crouched ? 1.49 : 1.50);
		mesh.box(base, r, scale, -0.48, -0.15, 0.73, -0.24, 0.15, crouched ? 1.43 : 1.50);
		mesh.box(base, r, scale, 0.24, -0.15, 0.73, 0.48, 0.15, crouched ? 1.43 : 1.50);
		mesh.box(base, r, scale, -0.25, -0.14, 0, -0.01, 0.14, 0.78);
		mesh.box(base, r, scale, 0.01, -0.14, 0, 0.25, 0.14, 0.78);
	}

	static float smooth(float a, float b, float x) {
		float t = clamp((x - a) / (b - a));
		return t * t * (3 - 2 * t);
	}

	private static float clamp(float value) { return Math.max(0, Math.min(1, value)); }
	private static float mix(float a, float b, float progress) { return a + (b - a) * progress; }

	private record Thread(double azimuth, float polar, double phase, double spin, float onset, float end,
			float tip, float velocity, float width, int color) {}

	private static final class Cone {
		private final Vec3 origin, axis, right, up;

		private Cone(Vec3 origin, Vec3 axis) {
			this.origin = origin;
			this.axis = axis.normalize();
			Vec3 reference = Math.abs(this.axis.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
			right = this.axis.cross(reference).normalize();
			up = right.cross(this.axis).normalize();
		}

		private Vec3 point(double radius, double polar, double azimuth) {
			double radial = radius * Math.sin(polar);
			return origin.add(axis.scale(radius * Math.cos(polar)))
					.add(right.scale(radial * Math.cos(azimuth))).add(up.scale(radial * Math.sin(azimuth)));
		}
	}

	@FunctionalInterface
	interface VertexSink {
		void vertex(float x, float y, float z, float u, float v, int red, int green, int blue, int alpha);
	}

	static final class Mesh {
		private static final float NEAR_SKIN = 0.00001F;
		private static final int[] FACES = {0, 1, 3, 2, 4, 5, 7, 6, 0, 2, 6, 4, 1, 3, 7, 5, 0, 1, 5, 4, 2, 3, 7, 6};
		private final Matrix4f clip;
		private final Vec3 camera;
		private final float ratio;
		private final List<Vertex> vertices = new ArrayList<>();

		Mesh(Matrix4f clip, Vec3 camera, int width, int height) {
			this.clip = clip;
			this.camera = camera;
			this.ratio = width / (float) Math.max(1, height);
		}

		static Mesh screen() {
			var mesh = new Mesh(null, Vec3.ZERO, 1, 1);
			mesh.quad(new Vector4f(-1, -1, 0, 1), new Vector4f(1, -1, 0, 1),
					new Vector4f(1, 1, 0, 1), new Vector4f(-1, 1, 0, 1), WHITE, 1, -4);
			return mesh;
		}

		boolean isEmpty() { return vertices.isEmpty(); }

		void emit(VertexSink sink) {
			for (Vertex vertex : vertices) {
				int c = vertex.color();
				sink.vertex(vertex.x(), vertex.y(), vertex.z(), vertex.u(), vertex.v(),
						(c >> 16) & 255, (c >> 8) & 255, c & 255, vertex.alpha());
			}
		}

		void line(Vec3 from, Vec3 to, float width, int color, float alpha) {
			if (alpha < 0.004F || width <= 0) return;
			Vector4f a = project(from), b = project(to);
			if (!front(a) && !front(b)) return;
			if (!front(a)) a = near(a, b);
			if (!front(b)) b = near(b, a);
			a.div(a.w);
			b.div(b.w);
			float dx = b.x - a.x, dy = (b.y - a.y) / ratio;
			float length = (float) Math.hypot(dx, dy);
			if (length < 0.00001F) return;
			float nx = -dy * width / length, ny = dx * ratio * width / length;
			quad(offset(a, nx, ny), offset(b, nx, ny), offset(b, -nx, -ny), offset(a, -nx, -ny), color, alpha, 0);
		}

		void flashLine(Vec3 anchor, float halfWidth, float halfHeight, int color, float alpha) {
			Vector4f p = project(anchor);
			if (!front(p) || alpha < 0.004F) return;
			p.div(p.w);
			float vertical = halfHeight * ratio;
			quad(offset(p, -halfWidth, -vertical), offset(p, halfWidth, -vertical),
					offset(p, halfWidth, vertical), offset(p, -halfWidth, vertical), color, alpha, 2);
		}

		void glow(Vec3 point, float size, int color, float alpha) {
			Vector4f p = project(point);
			if (!front(p) || alpha < 0.004F) return;
			p.div(p.w);
			float vertical = size * ratio;
			quad(offset(p, -size, -vertical), offset(p, size, -vertical),
					offset(p, size, vertical), offset(p, -size, vertical), color, alpha, 2);
		}

		void surface(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color, float alpha) {
			if (alpha < 0.002F) return;
			Vector4f[] points = {project(a), project(b), project(c), project(d)};
			var polygon = new ArrayList<Vector4f>(5);
			Vector4f previous = points[3];
			for (Vector4f point : points) {
				if (front(previous) != front(point)) polygon.add(near(previous, point));
				if (front(point)) polygon.add(point);
				previous = point;
			}
			for (Vector4f vertex : polygon) vertex.div(vertex.w);
			for (int i = 1; i + 1 < polygon.size(); i++) {
				put(polygon.get(0), -4, 0, color, alpha);
				put(polygon.get(i), -4, 0, color, alpha);
				put(polygon.get(i + 1), -4, 0, color, alpha);
			}
		}

		void box(Vec3 base, double rotation, double scale, double x0, double z0, double y0,
				double x1, double z1, double y1) {
			Vec3[] p = new Vec3[8];
			double sin = Math.sin(rotation), cos = Math.cos(rotation);
			for (int i = 0; i < p.length; i++) {
				double x = (i & 1) == 0 ? x0 : x1;
				double z = (i & 2) == 0 ? z0 : z1;
				double y = (i & 4) == 0 ? y0 : y1;
				p[i] = base.add((x * cos + z * sin) * scale, y * scale, (z * cos - x * sin) * scale);
			}
			for (int i = 0; i < FACES.length; i += 4) {
				surface(p[FACES[i]], p[FACES[i + 1]], p[FACES[i + 2]], p[FACES[i + 3]], WHITE, 1);
			}
		}

		private Vector4f project(Vec3 p) {
			return new Vector4f((float) (p.x - camera.x), (float) (p.y - camera.y), (float) (p.z - camera.z), 1).mul(clip);
		}

		private static boolean front(Vector4f p) { return p.z + p.w >= NEAR_SKIN; }

		private static Vector4f near(Vector4f a, Vector4f b) {
			return new Vector4f(a).lerp(b, (NEAR_SKIN - a.z - a.w) / (b.z + b.w - a.z - a.w));
		}

		private static Vector4f offset(Vector4f p, float x, float y) { return new Vector4f(p.x + x, p.y + y, p.z, 1); }

		private void quad(Vector4f a, Vector4f b, Vector4f c, Vector4f d, int color, float alpha, float mode) {
			float low = mode == 2 ? 1 : mode, high = mode == 2 ? 3 : mode;
			put(a, low, 1, color, alpha);
			put(b, high, 1, color, alpha);
			put(c, high, -1, color, alpha);
			put(a, low, 1, color, alpha);
			put(c, high, -1, color, alpha);
			put(d, low, -1, color, alpha);
		}

		private void put(Vector4f p, float u, float v, int color, float alpha) {
			vertices.add(new Vertex(p.x, p.y, p.z, u, v, color, Math.round(clamp(alpha) * 255)));
		}

		private record Vertex(float x, float y, float z, float u, float v, int color, int alpha) {}
	}
}
