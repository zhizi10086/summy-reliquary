#version 150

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

// 使用与 DivineBarrierShape 相同的曲率和圆柱前壳。
float surfaceHit(vec3 origin, vec3 ray, float curvature) {
    float a = curvature * dot(ray.xz, ray.xz);
    float b = 2.0 * (curvature * dot(origin.xz, ray.xz) + ray.z);
    float c = curvature * dot(origin.xz, origin.xz) + 2.0 * origin.z;
    if (a < 0.00000001) return abs(b) < 0.00000001 ? -1.0 : -c / b;
    float discriminant = b * b - 4.0 * a * c;
    if (discriminant <= 0.0) return -1.0;
    float root = sqrt(discriminant);
    float q = -0.5 * (b + (b >= 0.0 ? root : -root));
    float first = min(q / a, c / q);
    float last = max(q / a, c / q);
    if (first > 0.0 && 1.0 + curvature * (origin.z + ray.z * first) > 0.0) return first;
    if (last > 0.0 && 1.0 + curvature * (origin.z + ray.z * last) > 0.0) return last;
    return -1.0;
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

void main() {
    float phase = Timing.y;
    if (phase <= 0.0) discard;
    vec3 ray = normalize(unproject(0.0));
    vec3 localOrigin = -vec3(dot(Center, RightAxis), dot(Center, UpAxis), dot(Center, Normal));
    vec3 localRay = vec3(dot(ray, RightAxis), dot(ray, UpAxis), dot(ray, Normal));
    float hit = surfaceHit(localOrigin, localRay, Shape.w);
    float depth = texelFetch(SceneDepth, ivec2(gl_FragCoord.xy), 0).r;
    if (hit <= 0.0 || (depth < 1.0 && hit > dot(ray, unproject(depth)) + 0.002)) discard;
    vec2 p = (localOrigin + localRay * hit).xy;
    vec2 halfSize = Shape.xy;
    float cornerRadius = Shape.z;
    vec2 fullEllipse = halfSize * vec2(3.10 / 3.0, 2.40 / 2.125);
    float tick = Timing.x;

    // 椭圆与固定圆角范围取交集，先触边的轮廓留在边界上。
    float growth = smoothstep(0.,7.,phase);
    float appears = smoothstep(0.,2.1,phase);
    float membrane = smoothstep(7.,12.,phase);
    float boundary = roundedRectangle(p, halfSize, cornerRadius);
    float outline = boundary;
    if (phase < 7.) outline = max(boundary, ellipseDistance(p, fullEllipse * max(.001, growth)));
    float softPixel = clamp(.60 * fwidth(outline), .006, .048);
    if (outline > .20) discard;
    float core = 1. - smoothstep(.008,.018 + softPixel,abs(outline));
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
    float lod = max(fwidth(seed.x),fwidth(seed.y));
    float dotSize = 1. - smoothstep(.09,.34 + min(.17,.11 * lod),length(offset));
    float glint = .73 + .27 * sin(tick * .24 + grain * 59.);
    float grit = dotSize * smoothstep(.34,.93,grain) * glint;
    float detail = 1. - smoothstep(.98,2.1,lod);
    grit = mix(.24, grit * 2.6, detail);
    float film = density * (.09 + grit * .83) * membrane;
    float tintAlpha = min(.19,film * .37);
    vec2 cornerMidpoint = halfSize - vec2(cornerRadius * (1. - sqrt(.5)));
    float cornerLight = exp(-length(abs(p) - cornerMidpoint) * 8.);
    float edgeNoise = noise(p * 4.6 + tick * .052);
    float filament = pow(max(0.,sin(1.9 + p.x * 11. + p.y * 8.2 - motion * .41)),18.);
    float flicker = smoothstep(.52,.87,noise(vec2(p.x * 2.5 + p.y * 4.,tick * .10)));
    float rimSpark = membrane * filament * flicker * exp(-abs(outline) * 23.);
    float edgeLight = appears * (core * (.55 + .20 * edgeNoise + .05 * cornerLight) + halo * .22);
    vec2 impact = impactLight(p, Impact0) + impactLight(p, Impact1)
                + impactLight(p, Impact2) + impactLight(p, Impact3);
    vec3 light = mix(gold, ivory, .43) * film * .65;
    light += gold * (halo * appears * .10 + rimSpark * .48);
    light += ivory * (edgeLight + inside * (.48 * impact.x + impact.y)) * Timing.z;
    light += gold * halo * impact.x * .16 * Timing.z;
    // 在已完成的世界颜色上叠加发光，再以预乘透明度加入贴边的暖色光膜。
    fragColor = vec4(vec3(.53,.40,.22) * tintAlpha + light, tintAlpha);
}
