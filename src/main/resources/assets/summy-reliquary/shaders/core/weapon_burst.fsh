#version 150

#moj_import <summy_reliquary_palette.glsl>

uniform sampler2D SceneDepth;
uniform mat4 InverseClip;
uniform vec3 Center;
uniform vec3 Normal;
uniform vec4 Timing; // 经过刻数、实际半径、施法者第一人称、随机种子
uniform int Effect;

in vec2 screenUv;
out vec4 fragColor;

const float PI = 3.14159265359;
const vec3 gold = vec3(1., .69, .27);
const vec3 purple = vec3(.64, .31, .97);
vec2 resolution;
vec3 eye, ray, color;
float depth, tick, radius, opacity;
bool firstPerson;

vec3 unproject(float distance) {
    vec4 p = InverseClip * vec4(screenUv * 2. - 1., distance * 2. - 1., 1.);
    return p.xyz / p.w;
}

void tint(vec3 pigment, float coverage) {
    coverage = clamp(coverage, 0., 1.);
    color = mix(color, pigment, coverage);
    opacity = coverage + opacity * (1. - coverage);
}

float hash(vec2 p) {
    vec3 seed = fract(vec3(p.xyx + Timing.w) * .1031);
    seed += dot(seed, seed.yzx + 33.33);
    return fract((seed.x + seed.y) * seed.z);
}

float noise(vec2 p) {
    vec2 cell = floor(p), f = fract(p);
    f = f * f * (3. - 2. * f);
    return mix(mix(hash(cell), hash(cell + vec2(1, 0)), f.x),
               mix(hash(cell + vec2(0, 1)), hash(cell + 1.), f.x), f.y);
}

vec2 sphereHits(vec3 center, vec3 scale) {
    vec3 start = (eye - center) / scale;
    vec3 direction = ray / scale;
    float a = dot(direction, direction);
    float b = dot(start, direction);
    float discriminant = b * b - a * (dot(start, start) - 1.);
    if (discriminant <= 0.) return vec2(-1.);
    return (-b + vec2(-1.,1.) * sqrt(discriminant)) / a;
}

bool visible(float hit) {
    return hit > .05 && hit <= depth + .018;
}

// 在相机与场景表面之间，取视线到有限线段的最近点。
float segmentDistance(vec3 start, vec3 end, vec2 viewSpan, out float along, out float part) {
    vec3 axis = end - start;
    vec3 offset = start - eye;
    vec3 across = axis - ray * dot(ray, axis);
    vec3 lateral = offset - ray * dot(ray, offset);
    part = clamp(-dot(lateral, across) / max(1.e-7, dot(across, across)), 0., 1.);
    float closest = dot(offset + part * axis, ray);
    along = clamp(closest, viewSpan.x, viewSpan.y);
    if (along != closest) {
        part = clamp(dot(ray * along - offset, axis) / max(1.e-7, dot(axis, axis)), 0., 1.);
    }
    return length(offset + part * axis - ray * along);
}

float bloom(vec3 point, float width) {
    vec3 delta = point - eye;
    float along = dot(delta, ray);
    if (!visible(along)) return 0.;
    vec3 miss = delta - along * ray;
    return exp(-dot(miss, miss) / (width * width));
}

float slashCurve(float angle, float span, float reach, float index) {
    float angular = abs(angle) / span;
    return reach - radius * (.052 + .14 * angular * angular)
         + radius * .018 * sin(angle * 4.1 + index);
}

vec3 slashPoint(float angle, float span, float reach, float index, vec2 axis, vec2 tilt, float height) {
    vec2 local = mat2(axis, vec2(-axis.y, axis.x)) * vec2(cos(angle), sin(angle));
    local *= max(.016, slashCurve(angle, span, reach, index));
    return vec3(local.x, height + dot(local, tilt), local.y);
}

// 薄刃用连续线段的圆截面绘制。刃心厚 0.05 格，尖端逐渐收细。
float slashVolume(vec3 origin, vec3 normal, vec2 axis, vec2 tilt, float span,
                  float reach, float index, out float light) {
    light = 0.;
    vec2 trace = sphereHits(origin, vec3(reach + .24));
    trace = vec2(max(.06, trace.x), min(depth + .004, trace.y));
    if (trace.x >= trace.y) return 0.;
    vec2 planeDistance = dot(eye - origin, normal) + trace * dot(ray, normal);
    if (min(planeDistance.x, planeDistance.y) > .17 || max(planeDistance.x, planeDistance.y) < -.17) return 0.;

    float glow = 0.;
    const int segments = 24;
    vec3 start = slashPoint(-span, span, reach, index, axis, tilt, origin.y);
    for (int i = 1; i <= segments; i++) {
        float progress = float(i) / float(segments);
        vec3 end = slashPoint(mix(-span, span, progress), span, reach, index, axis, tilt, origin.y);
        float along, part;
        float miss = segmentDistance(start, end, trace, along, part);
        start = end;
        float fraction = (float(i) - 1. + part) / float(segments);
        float tapered = smoothstep(0., .18, min(fraction, 1. - fraction));
        float halfWidth = mix(.005, .025, tapered);
        float pixelWidth = clamp(.62 * along / resolution.y, .003, .035);
        float near = firstPerson ? smoothstep(.43, 1.08, along) : 1.;
        light = max(light, near * (1. - smoothstep(halfWidth * .65, halfWidth + pixelWidth, miss)));
        glow = max(glow, near * (.35 + .65 * tapered) * exp(-pow(miss / .078, 2.)));
    }
    return glow;
}

// 暗雾沿着弧面退光，掠视时仍有独立的体积刃边。
void shadowFinisher() {
    float age = tick;
    if (age >= 9.5) return;
    float reach = radius * mix(.18, .999, 1. - pow(1. - clamp(age / 3.25, 0., 1.), 2.1));
    float bladeFade = 1. - smoothstep(2.65, 7.8, age);
    float mistFade = 1. - smoothstep(3.9, 9.5, age);
    float nearDimming = NearLightProtection <= 0.0 ? 1.0
        : (firstPerson ? .51 : mix(.73, 1., smoothstep(1.5, 5., length(eye))));
    for (int i = 0; i < 3; i++) {
        float n = float(i);
        float heading = n * (2. * PI / 3.) - .84 + .36 * (1. - exp(-age * .48));
        vec2 axis = vec2(cos(heading), sin(heading));
        vec2 crossAxis = vec2(-axis.y, axis.x);
        vec2 tilt = axis * (.12 + n * .018) + crossAxis * ((i == 1 ? -1. : 1.) * .16);
        vec3 normal = normalize(vec3(-tilt.x,1.,-tilt.y));
        vec3 origin = vec3(0., .78 + .18 * n, 0.);
        float span = .94 + .12 * sin(n * 2.37);
        float brightEdge;
        float glow = slashVolume(origin, normal, axis, tilt, span, reach, n, brightEdge);
        vec3 edgeLight = (purple * .46 * glow + mix(purple, vec3(.90,.71,1.), .62) * .94 * brightEdge)
                       * bladeFade * nearDimming;
        float plane = dot(ray, normal);
        if (abs(plane) >= .00004) {
            float hit = dot(origin - eye, normal) / plane;
            if (visible(hit)) {
                vec2 local = (eye + ray * hit).xz;
                float angle = atan(dot(local, crossAxis), dot(local, axis));
                float angular = abs(angle) / span;
                float taper = pow(max(0., 1. - angular * angular), .60);
                float slice = 1. - smoothstep(.80, 1.01, angular);
                float inset = slashCurve(angle, span, reach, n) - length(local);
                float trailWidth = mix(.13,.74,taper) * (.45 + .55 * smoothstep(0.,3.6,age)) * radius / 3.;
                float shear = .77 + .23 * noise(vec2(angle * 19. - age * .28, n * 6.7));
                float ink = smoothstep(-.05,.035,inset) * (1. - smoothstep(.16,trailWidth * shear + .17,inset));
                ink *= .76 + .24 * noise(local * 3.7 + vec2(age * .33,n * 4.));
                tint(vec3(.067,.029,.109), ink * slice * .78 * mistFade);
                float rip = pow(max(0., sin(10. * angle + n * 2.7 + age * .52)), 6.);
                edgeLight += purple * .28 * slice * nearDimming * bladeFade * rip * ink
                           * exp(-abs(inset - trailWidth * .6) / .036);
            }
        }
        color += edgeLight;
    }
}

vec3 burstAxis(float angle, float pitch, vec3 side, vec3 up, vec3 normal) {
    return normalize(side * cos(angle) + up * sin(angle) + normal * pitch);
}

float lightStroke(vec3 start, vec3 end, float width) {
    float along, part;
    float miss = segmentDistance(start, end, vec2(.06, max(.06, depth + .002)), along, part);
    float thickness = width * mix(.74, .30, part) + min(.035, .55 * along / resolution.y);
    return (1. - smoothstep(thickness * .44, thickness, miss))
         * smoothstep(0., .11, part) * (1. - smoothstep(.74, 1., part));
}

void impactBurst(float age, float eyeLight) {
    bool entityContact = Effect == 2;
    vec3 normal = dot(Normal, Normal) > .5 ? normalize(Normal) : vec3(0,1,0);
    vec3 center = vec3(0.);
    vec3 side = normalize(cross(abs(normal.y) > .9 ? vec3(1,0,0) : vec3(0,1,0), normal));
    vec3 up = cross(normal, side);
    vec3 origin = center + normal * .085;
    vec3 hot = vec3(1., .985, .945);
    float firstFlash = 1. - smoothstep(.54, 2.85, age);
    if (firstFlash > 0.) {
        // 暖白撞闪先出现，偏心光瓣在首闪内部快速打开后退光。
        vec3 surface = eye + ray * depth;
        float spillRadius = .73 + .32 * age;
        float spill = exp(-pow(distance(center, surface) / spillRadius, 2.6));
        color += eyeLight * firstFlash * (hot * bloom(origin, .125 + .051 * age) * 1.06
               + gold * (.32 * bloom(origin, .30 + .11 * age) + .34 * spill));
        for (int i = 0; i < 5; i++) {
            float n = float(i);
            vec3 axis = burstAxis(n * 2.39996 + .13, .25 + .66 * hash(vec2(n, 4.)), side, up, normal);
            float reach = mix(.29, .82, hash(vec2(n, 5.))) * (1. + .24 * age);
            vec3 end = origin + axis * reach;
            color += firstFlash * eyeLight * (hot * .44 * lightStroke(origin, end, .16 + .026 * age)
                   + gold * .12 * lightStroke(origin, end, .31 + .039 * age));
        }
    }

    if (age < 5.9) {
        // 放射束错开出射，前端先冲开，根部随后离开撞点，留下清楚的退光节奏。
        for (int i = 0; i < 18; i++) {
            float n = float(i);
            float phase = .61 + hash(vec2(n, 11.)) * 1.06;
            float local = age - phase;
            float pulse = smoothstep(0., .56, local) * (1. - smoothstep(1.10, 3.88, local));
            if (pulse <= 0.) continue;
            float angle = n * 2.39996 + .66 * hash(vec2(n, 12.)) + .22 * float(Effect);
            float spread = hash(vec2(n, 13.));
            float pitch = entityContact ? (spread * 2. - .93) * 1.22 : mix(.025, 1.33, spread * spread);
            vec3 axis = burstAxis(angle, pitch, side, up, normal);
            float reach = radius * mix(.29, 1., hash(vec2(n, 14.)));
            float lead = reach * mix(.27, 1., 1. - exp(-local * 1.47));
            float back = lead * mix(.09, .84, smoothstep(.28, 3.75, local));
            float width = mix(.039, .112, hash(vec2(n, 15.))) * mix(1., .58, smoothstep(.3, 3., local));
            float beam = lightStroke(origin + axis * back, origin + axis * lead, width);
            float gain = mix(.50, .98, hash(vec2(n, 16.)));
            color += mix(gold, hot, .44 + .51 * spread) * beam * pulse * eyeLight * gain;
        }
    }

    // 余光分散成金粒，拖到第 11 刻附近再独立熄灭。
    for (int i = 0; i < 24; i++) {
        float n = float(i);
        float local = age - mix(.52, 2.54, hash(vec2(n, 20.)));
        float duration = mix(5.05, 9.2, hash(vec2(n, 21.)));
        if (local <= 0. || local >= duration) continue;
        float angle = n * 2.39996 + .41 * float(Effect);
        float lift = hash(vec2(n, 22.));
        float pitch = entityContact ? lift * 2. - 1. : .09 + lift * .85;
        vec3 axis = burstAxis(angle, pitch, side, up, normal);
        float drift = 1. - exp(-local * mix(.32, .72, lift));
        vec3 shard = origin + axis * radius * mix(.25, .95, hash(vec2(n, 23.))) * drift;
        shard.y -= .007 * local * local;
        if (!entityContact && normal.y > .99) shard.y = max(.045, shard.y);
        float fade = smoothstep(0., .72, local) * (1. - smoothstep(duration * .59, duration, local));
        float twinkle = .32 + .68 * pow(.5 + .5 * cos(age * mix(1.6, 3.15, lift) + n * 2.8), 1.9);
        float size = mix(.027, .067, hash(vec2(n, 24.)));
        float point = bloom(shard, size);
        color += eyeLight * fade * twinkle * (mix(gold, hot, .74) * point * .94
               + gold * .24 * bloom(shard, size * 1.95));
    }
}


void main() {
    resolution = vec2(textureSize(SceneDepth, 0));
    float sceneDepth = texelFetch(SceneDepth, ivec2(gl_FragCoord.xy), 0).r;
    ray = normalize(unproject(0.));
    depth = sceneDepth < 1. ? max(0., dot(unproject(sceneDepth), ray)) : 1.e7;
    eye = -Center;
    radius = Timing.y;
    tick = Timing.x;
    firstPerson = Timing.z > .5;
    vec2 trace = sphereHits(vec3(0., Effect == 0 ? .9 : 0., 0.), vec3(radius + 1.45));
    if (trace.y < .05 || trace.x > depth + .02) discard;

    color = vec3(0.);
    opacity = 0.;
    if (Effect == 0) {
        shadowFinisher();
    } else {
        float eyeLight = mix(.24, 1., smoothstep(.8, 4.5, length(eye)));
        impactBurst(tick, NearLightProtection <= 0.0 ? 1.0 : eyeLight * (firstPerson ? .75 : 1.));
    }
    color /= 1. + .37 * max(color - .67, vec3(0.));
    fragColor = palettePremultiplied(vec4(clamp(color, 0., 1.), opacity));
}
