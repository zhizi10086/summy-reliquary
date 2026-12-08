#version 150

#moj_import <summy_reliquary_palette.glsl>

uniform sampler2D SceneDepth;
uniform mat4 InverseClip;
uniform vec3 Origin;
uniform float Tick;
uniform float Spirit;
uniform float Seed;

in vec2 screenUv;
out vec4 fragColor;

float hash(vec2 p) {
    vec3 seed = fract(vec3(p.xyx) * .1031);
    seed += dot(seed, seed.yzx + 33.33);
    return fract((seed.x + seed.y) * seed.z);
}

float noise(vec2 p) {
    vec2 cell = floor(p);
    vec2 f = smoothstep(0.0, 1.0, fract(p));
    return mix(mix(hash(cell), hash(cell + vec2(1.0, 0.0)), f.x),
               mix(hash(cell + vec2(0.0, 1.0)), hash(cell + 1.0), f.x), f.y);
}

vec3 unproject(float depth) {
    vec4 point = InverseClip * vec4(screenUv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return point.xyz / point.w;
}

vec4 flame(vec3 p, float time, float reach) {
    // 同一扰动先到火身、后到火尖。火根收窄，低处白芯保持稳定。
    float y = (p.y - .065) / .67;
    float rising = time - 2.35 * y;
    float pulse = noise(vec2(rising, 3.17 + Seed * 7.31));
    float crossPulse = noise(vec2(rising * 1.16, 8.19 + Seed * 5.29));
    float tipWeight = smoothstep(.15, .98, y);
    vec2 bend = (vec2(pulse, crossPulse) - .5) * .28 * tipWeight;
    vec2 local = p.xz - bend;
    float grain = noise(vec2(local.x * 16.0 + local.y * 11.0, time * 1.3 - y * 4.9 + Seed * 5.0));

    float shoulder = smoothstep(-.02, .21, y);
    float taper = pow(1.0 - smoothstep(.18, reach, y), .86);
    float neck = 1.0 - .26 * smoothstep(.51, .76, y) * pulse;
    float width = .024 + .177 * shoulder * taper * neck;
    float edge = (grain - .5) * mix(.10, .30, tipWeight);
    float plume = 1.0 - smoothstep(.73, 1.08, length(local) / width + edge);
    plume *= smoothstep(-.04, .10, y) * (1.0 - smoothstep(reach - .14, reach, y));

    // 次火舌从主焰侧缘卷起，随上升的扰动短暂显露并收回。
    float split = smoothstep(.57, .81, crossPulse);
    float forkAngle = 2.3 * Seed + (pulse - .5) * 2.0;
    vec2 forkDirection = vec2(cos(forkAngle), sin(forkAngle));
    float forkReach = min(reach - .06, .57 + .33 * crossPulse);
    vec2 fork = forkDirection * (.055 + .090 * smoothstep(.28, .82, y));
    float forkWidth = mix(.104, .018, smoothstep(.30, forkReach, y));
    float tongue = 1.0 - smoothstep(.62, 1.05, length(local - fork) / forkWidth + edge);
    tongue *= smoothstep(.21, .45, y) * (1.0 - smoothstep(forkReach - .13, forkReach, y));
    float body = max(plume, .79 * split * tongue);

    float baseShape = length(vec3(p.xz / .192, (p.y - .174) / .134));
    float base = (1.0 - smoothstep(.65, 1.08, baseShape)) * .8;
    float coreShape = length(vec3((p.xz - bend * .24) / .112, (p.y - .209) / .140));
    float core = (1.0 - smoothstep(.34, 1.0, coreShape)) * (.94 + .06 * pulse);
    float heat = body * (.46 + .54 * smoothstep(.24, .83, grain));
    return vec4(body, core, heat, base);
}

void main() {
    vec3 ray = normalize(unproject(0.0));
    vec3 direction = sign(ray + vec3(1e-8)) * max(abs(ray), vec3(1e-7));
    vec3 a = (Origin + vec3(-.34, .03, -.34)) / direction;
    vec3 b = (Origin + vec3(.34, .88, .34)) / direction;
    vec3 nearSide = min(a, b);
    vec3 farSide = max(a, b);
    float first = max(.01, max(nearSide.x, max(nearSide.y, nearSide.z)));
    float last = min(farSide.x, min(farSide.y, farSide.z));
    if (last <= first) discard;

    float scene = texelFetch(SceneDepth, ivec2(gl_FragCoord.xy), 0).r;
    if (scene < 1.0) last = min(last, dot(ray, unproject(scene)));
    if (last <= first) discard;

    float time = Tick * (.19 + .013 * Spirit);
    float reach = .85 + .34 * noise(vec2(time - 2.35, 3.17 + Seed * 7.31));
    const int steps = 32;
    float stepSize = (last - first) / float(steps);
    float absorption = stepSize / .024;
    vec4 total = vec4(0.0);
    float peakCore = 0.0;
    for (int i = 0; i < steps; i++) {
        vec4 energy = flame(ray * (first + (float(i) + .5) * stepSize) - Origin, time, reach);
        float base = energy.w * .20;
        float body = energy.x * .22;
        float core = energy.y * .19;
        vec3 red = mix(vec3(.72, .035, .075), vec3(1.0, .17, .17), energy.z);
        vec3 color = mix(mix(vec3(.22, .013, .025) * base, red, body), vec3(1.0, .48, .49), core);
        float alpha = 1.0 - (1.0 - base) * (1.0 - body) * (1.0 - core);
        float weight = 1.0 - pow(1.0 - alpha, absorption);
        total += vec4(color * (weight / max(alpha, .001)), weight) * (1.0 - total.a);
        peakCore = max(peakCore, energy.y);
    }
    float white = smoothstep(.23, .89, peakCore) * .76;
    fragColor = palettePremultiplied(mix(total, vec4(1.0, .93, .93, 1.0), white));
}
