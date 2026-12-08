#version 150

#moj_import <summy_reliquary_palette.glsl>

uniform sampler2D SceneDepth;
uniform mat4 InverseClip;
uniform vec3 Center;
uniform vec3 Normal;
uniform vec3 RightAxis;
uniform vec3 UpAxis;
uniform vec4 Shape;
uniform vec3 Timing;
uniform vec4 Impact0;
uniform vec4 Impact1;
uniform vec4 Impact2;
uniform vec4 Impact3;

in vec2 screenUv;
out vec4 fragColor;

const vec3 gold = vec3(1.0, 0.73, 0.29);
const vec3 ivory = vec3(1.0, 0.93, 0.72);
const float rimHalfDepth = .025;
const float rimHalfWidth = .016;
const float rayFar = 1.0e20;
const vec2 emptySpan = vec2(rayFar, -rayFar);

float hash(vec2 p) {
  vec3 seed = fract(vec3(p.xyx) * .1031);
  seed += dot(seed, seed.yzx + 33.33);
  return fract((seed.x + seed.y) * seed.z);
}

float noise(vec2 p) {
  vec2 cell = floor(p), f = fract(p);
  f = f * f * (3. - 2. * f);
  return mix(mix(hash(cell), hash(cell + vec2(1, 0)), f.x),
             mix(hash(cell + vec2(0, 1)), hash(cell + 1.), f.x), f.y);
}

float roundedRectangle(vec2 p, vec2 extent, float corner) {
  vec2 q = abs(p) - extent + corner;
  return length(max(q,0.)) + min(max(q.x,q.y),0.) - corner;
}

float ellipseDistance(vec2 p, vec2 radii) {
  float position = length(p / radii);
  float gradient = length(p / (radii * radii));
  if (gradient < .00001) return -min(radii.x, radii.y);
  return position * (position - 1.) / gradient;
}

vec3 unproject(float depth) {
    vec4 world = InverseClip * vec4(screenUv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return world.xyz / world.w;
}

vec2 intersectSpans(vec2 first, vec2 second) {
    return vec2(max(first.x, second.x), min(first.y, second.y));
}

vec2 boundedAxis(float origin, float ray, float lower, float upper) {
    if (abs(ray) < 1.0e-8) {
        return origin >= lower && origin <= upper ? vec2(-rayFar, rayFar) : emptySpan;
    }
    vec2 distances = (vec2(lower, upper) - origin) / ray;
    return vec2(min(distances.x, distances.y), max(distances.x, distances.y));
}

vec2 quadraticSpan(float a, float b, float c) {
    if (a < 1.0e-8) {
        if (abs(b) < 1.0e-8) return c <= 0.0 ? vec2(-rayFar, rayFar) : emptySpan;
        float hit = -c / b;
        return b > 0.0 ? vec2(-rayFar, hit) : vec2(hit, rayFar);
    }
    float discriminant = b * b - 4.0 * a * c;
    if (discriminant < 0.0) return emptySpan;
    if (discriminant == 0.0) return vec2(-0.5 * b / a);
    float root = sqrt(discriminant);
    float q = -0.5 * (b + (b >= 0.0 ? root : -root));
    float first = q / a;
    float second = c / q;
    return vec2(min(first, second), max(first, second));
}

// 以服务端曲面为中面，使用同心圆柱求边框内外表面的交点。
vec2 cylinderSpan(vec3 origin, vec3 ray, float offset) {
    float curvature = Shape.w;
    float a = curvature * dot(ray.xz, ray.xz);
    float b = 2.0 * (curvature * dot(origin.xz, ray.xz) + ray.z);
    float c = curvature * dot(origin.xz, origin.xz) + 2.0 * origin.z
            - offset * (2.0 + curvature * offset);
    return quadraticSpan(a, b, c);
}

vec2 ellipseSpan(vec2 origin, vec2 ray, vec2 radii) {
    vec2 position = origin / radii;
    vec2 slope = ray / radii;
    return quadraticSpan(dot(slope, slope), 2.0 * dot(position, slope), dot(position, position) - 1.0);
}

vec2 roundedRectangleSpan(vec2 origin, vec2 ray, vec2 extent, float corner) {
    vec2 width = boundedAxis(origin.x, ray.x, -extent.x, extent.x);
    vec2 height = boundedAxis(origin.y, ray.y, -extent.y, extent.y);
    if (max(width.x, height.x) > min(width.y, height.y)) return emptySpan;

    // 两条矩形带和四个角圆的并集构成凸圆角矩形。
    vec2 middle = extent - corner;
    vec2 horizontal = intersectSpans(width, boundedAxis(origin.y, ray.y, -middle.y, middle.y));
    vec2 vertical = intersectSpans(height, boundedAxis(origin.x, ray.x, -middle.x, middle.x));
    vec2 span = horizontal.x <= horizontal.y ? horizontal : emptySpan;
    if (vertical.x <= vertical.y) span = vec2(min(span.x, vertical.x), max(span.y, vertical.y));
    float slopeSquared = dot(ray, ray);
    for (int i = 0; i < 4; ++i) {
        vec2 quadrant = vec2(i < 2 ? -1.0 : 1.0, i % 2 == 0 ? -1.0 : 1.0);
        vec2 relative = origin - quadrant * middle;
        vec2 circle = quadraticSpan(slopeSquared, 2.0 * dot(relative, ray),
                dot(relative, relative) - corner * corner);
        if (circle.x <= circle.y) span = vec2(min(span.x, circle.x), max(span.y, circle.y));
    }
    return span;
}

vec2 growingEllipse(float phase) {
    vec2 fullEllipse = Shape.xy * vec2(3.10 / 3.0, 2.40 / 2.125);
    return fullEllipse * max(.001, smoothstep(0.0, 7.0, phase));
}

vec2 outlineSpan(vec2 origin, vec2 ray, float phase, float offset) {
    vec2 extent = Shape.xy + offset;
    if (min(extent.x, extent.y) <= 0.0) return emptySpan;
    vec2 span = roundedRectangleSpan(origin, ray, extent, max(.001, Shape.z + offset));
    if (phase >= 7.0 || span.x > span.y) return span;
    vec2 radii = growingEllipse(phase) + offset;
    if (min(radii.x, radii.y) <= 0.0) return emptySpan;
    return intersectSpans(span, ellipseSpan(origin, ray, radii));
}

vec3 rimHits(vec3 origin, vec3 ray, float phase, vec2 visible) {
    vec2 shell = intersectSpans(visible, cylinderSpan(origin, ray, rimHalfDepth));
    if (shell.x >= shell.y) return vec3(rayFar);

    // 从可见区间扣去内轮廓和内圆柱。掠射时也能命中两面之间的侧壁。
    vec2 outer = intersectSpans(shell, outlineSpan(origin.xy, ray.xy, phase, rimHalfWidth));
    if (outer.x >= outer.y) return vec3(rayFar);
    vec2 inset = intersectSpans(outer, outlineSpan(origin.xy, ray.xy, phase, -rimHalfWidth));
    vec2 inner = intersectSpans(outer, cylinderSpan(origin, ray, -rimHalfDepth));
    if (inset.x >= inset.y) inset = vec2(outer.y);
    if (inner.x >= inner.y) inner = vec2(outer.y);
    if (inset.x > inner.x) {
        vec2 swap = inset;
        inset = inner;
        inner = swap;
    }
    // 按深度保留各段，以便近远两翼重合时仍可透出远侧边框。
    float lastExit = max(inset.y, inner.y);
    return vec3(outer.x < inset.x ? outer.x : rayFar,
            inset.y < inner.x ? inset.y : rayFar,
            lastExit < outer.y ? lastExit : rayFar);
}

float ring(vec2 p, vec2 center, float age, float velocity, float width) {
  float radius = .055 + age * velocity;
  float spread = width + .008 * age;
  return exp(-pow((length(p-center) - radius) / spread,2.))
         * smoothstep(0.,1.15,age) * (1. - smoothstep(3.,10.,age));
}

float flash(vec2 p, vec2 center, float age, float radius) {
  float fall = smoothstep(0.,.65,age) * (1. - smoothstep(.65,4.8,age));
  return fall * exp(-length(p-center) / radius);
}

float sparks(vec2 p, vec2 center, float age, float pitch) {
  if (age <= 0. || age >= 10.) return 0.;
  float shine = 0.;
  for (int i = 0; i < 9; ++i) {
    float index = float(i);
    float angle = index * 2.39996 + pitch;
    float speed = mix(.032,.097,hash(vec2(index,6.)));
    vec2 delta = vec2(cos(angle),sin(angle)) * speed;
    vec2 offset = p - center - delta * age + vec2(0,.0052 * age * age);
    float taper = exp(-dot(offset,offset) / (.0013 + .00006 * age));
    shine += taper * smoothstep(0.,.8,age) * (1. - smoothstep(2.,10.,age));
  }
  return shine;
}

vec2 impactLight(vec2 position, vec4 impact) {
    float age = impact.z;
    if (impact.w == 0.0 || age <= 0.0 || age >= 10.0) return vec2(0.0);
    bool boost = impact.w > 0.0;
    float ripple = boost
        ? 0.59 * ring(position, impact.xy, age, 0.112, 0.025) + 0.68 * flash(position, impact.xy, age, 0.11)
        : 0.92 * ring(position, impact.xy, age, 0.254, 0.026) + flash(position, impact.xy, age, 0.17);
    float scatter = sparks(position, impact.xy, age, boost ? 2.0 : 0.8);
    return vec2(ripple, scatter * (boost ? 0.17 : 0.35));
}

float outlineDistance(vec2 p, float phase) {
    // 椭圆与固定圆角范围取交集，先触边的轮廓留在边界上。
    float boundary = roundedRectangle(p, Shape.xy, Shape.z);
    if (phase >= 7.0) return boundary;
    return max(boundary, ellipseDistance(p, growingEllipse(phase)));
}

bool visibleHit(float hit, vec3 point, float outline, float nearPlane, float sceneLimit) {
    return hit >= nearPlane && hit <= sceneLimit && hit < rayFar
            && 1.0 + Shape.w * point.z > 0.0 && outline <= .20;
}

vec4 over(vec4 front, vec4 back) {
    return front + back * (1.0 - front.a);
}

vec4 shadeSurface(vec2 p, float phase, float outline, float softPixel, float lod) {
    float tick = Timing.x;
    float appears = smoothstep(0.,2.1,phase);
    float membrane = smoothstep(7.,12.,phase);
    float halo = exp(-abs(outline) / .043);
    float distanceFromEdge = -outline;
    float inside = smoothstep(-softPixel,.016,distanceFromEdge);

    // 低频噪声带动细颗粒的明暗，越往屏障中央越稀薄。
    float drift = 1. - smoothstep(0.,12.,phase);
    float motion = mix(tick,0.,drift);
    vec2 flow = p * vec2(3.25,3.7);
    float roll = noise(flow + vec2(.10 * motion,-.029 * motion));
    float clouds = noise(flow * .61 + vec2(-.028 * motion,.061 * motion));
    float borderWidth = .43 + .44 * roll + .21 * clouds;
    float density = inside * (1. - smoothstep(.018,borderWidth,distanceFromEdge));
    density *= .25 + .75 * smoothstep(.13,.83, .57 * clouds + .43 * roll);
    vec2 seed = p * 53.;
    vec2 offset = fract(seed) - vec2(.5);
    float grain = hash(floor(seed));
    float dotSize = 1. - smoothstep(.09,.34 + min(.17,.11 * lod),length(offset));
    float glint = .73 + .27 * sin(tick * .24 + grain * 59.);
    float grit = dotSize * smoothstep(.34,.93,grain) * glint;
    float detail = 1. - smoothstep(.98,2.1,lod);
    grit = mix(.24, grit * 2.6, detail);
    float film = density * (.09 + grit * .83) * membrane;
    float tintAlpha = min(.19,film * .37);
    float filament = pow(max(0.,sin(1.9 + p.x * 11. + p.y * 8.2 - motion * .41)),18.);
    float flicker = smoothstep(.52,.87,noise(vec2(p.x * 2.5 + p.y * 4.,tick * .10)));
    float rimSpark = membrane * filament * flicker * exp(-abs(outline) * 23.);
    float edgeLight = appears * halo * .22;
    vec2 impact = impactLight(p, Impact0) + impactLight(p, Impact1)
                + impactLight(p, Impact2) + impactLight(p, Impact3);
    vec3 light = mix(gold, ivory, .43) * film * .65;
    light += gold * (halo * appears * .10 + rimSpark * .48);
    light += ivory * (edgeLight + inside * (.48 * impact.x + impact.y)) * Timing.z;
    light += gold * halo * impact.x * .16 * Timing.z;
    return palettePremultiplied(vec4(vec3(.53,.40,.22) * tintAlpha + light, tintAlpha));
}

void main() {
    float phase = Timing.y;
    if (phase <= 0.0) discard;
    vec3 nearPlane = unproject(0.0);
    vec3 ray = normalize(nearPlane);
    vec3 localOrigin = -vec3(dot(Center, RightAxis), dot(Center, UpAxis), dot(Center, Normal));
    vec3 localRay = vec3(dot(ray, RightAxis), dot(ray, UpAxis), dot(ray, Normal));
    vec2 hits = cylinderSpan(localOrigin, localRay, 0.0);
    // 无交点时以相机位置计算导数，避免极大距离污染掠射边缘。
    vec2 surface = vec2(abs(hits.x) < rayFar ? hits.x : 0.0, abs(hits.y) < rayFar ? hits.y : 0.0);
    vec3 nearPoint = localOrigin + localRay * surface.x;
    vec3 farPoint = localOrigin + localRay * surface.y;
    float nearOutline = outlineDistance(nearPoint.xy, phase);
    float farOutline = outlineDistance(farPoint.xy, phase);
    // 在逐片元分支前计算各层导数，保证掠射边缘的平滑宽度。
    vec2 softPixel = clamp(.60 * fwidth(vec2(nearOutline, farOutline)), .006, .048);
    vec2 nearLod = fwidth(nearPoint.xy * 53.);
    vec2 farLod = fwidth(farPoint.xy * 53.);
    float depth = texelFetch(SceneDepth, ivec2(gl_FragCoord.xy), 0).r;
    float sceneLimit = depth < 1.0 ? dot(ray, unproject(depth)) + .002 : rayFar;
    float cameraLimit = length(nearPlane);
    bool showNear = visibleHit(hits.x, nearPoint, nearOutline, cameraLimit, sceneLimit);
    bool showFar = hits.y > hits.x && visibleHit(hits.y, farPoint, farOutline, cameraLimit, sceneLimit);
    vec2 visible = intersectSpans(vec2(cameraLimit, sceneLimit),
            boundedAxis(localOrigin.z, localRay.z, -1.0 / max(Shape.w, 1.0e-8), rayFar));
    vec3 edgeHits = rimHits(localOrigin, localRay, phase, visible);
    if (!showNear && !showFar && all(equal(edgeHits, vec3(rayFar)))) discard;

    // 两翼投影重叠时也绘制远翼，使用预乘透明度将近翼叠在远翼上。
    vec4 nearColor = showNear ? shadeSurface(nearPoint.xy, phase, nearOutline, softPixel.x,
            max(nearLod.x, nearLod.y)) : vec4(0.0);
    vec4 farColor = showFar ? shadeSurface(farPoint.xy, phase, farOutline, softPixel.y,
            max(farLod.x, farLod.y)) : vec4(0.0);
    vec4 behindNear = vec4(0.0);
    vec4 behindFar = vec4(0.0);
    vec4 nearest = vec4(0.0);
    for (int i = 2; i >= 0; --i) {
        float rimHit = edgeHits[i];
        if (rimHit == rayFar) continue;
        vec2 rimPoint = (localOrigin + localRay * rimHit).xy;
        float edgeNoise = noise(rimPoint * 4.6 + Timing.x * .052);
        float glow = smoothstep(0.0, 2.1, phase) * Timing.z;
        vec4 rim = palettePremultiplied(vec4(mix(gold, ivory, .61) * (.52 + .16 * edgeNoise) * glow, .13 * glow));
        if (showFar && rimHit >= hits.y) {
            behindFar = over(rim, behindFar);
        } else if (showNear && rimHit >= hits.x) {
            behindNear = over(rim, behindNear);
        } else {
            nearest = over(rim, nearest);
        }
    }
    fragColor = over(nearest, over(nearColor, over(behindNear, over(farColor, behindFar))));
}
