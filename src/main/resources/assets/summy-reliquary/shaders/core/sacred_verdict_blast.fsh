#version 150

uniform sampler2D SceneDepth;
uniform sampler2D DensityAtlas;
uniform mat4 InverseClip;
uniform vec3 Center;
uniform float Radius;
uniform float Age;

in vec2 screenUv;
out vec4 fragColor;

float expandSegment(float age, vec4 ends, vec2 slopes) {
    float span = ends.y - ends.x;
    float u = (age - ends.x) / span;
    float v = 1.0 - u;
    return mix(ends.z, ends.w, u * u * (3.0 - 2.0 * u))
        + span * (slopes.x * u * v * v - slopes.y * u * u * v);
}

float expansion(float age) {
    if (age < 1.0) return expandSegment(age, vec4(0, 1, 0.04, 0.40), vec2(0.38, 0.30));
    if (age < 3.0) return expandSegment(age, vec4(1, 3, 0.40, 0.80), vec2(0.30, 0.104));
    if (age < 6.0) return expandSegment(age, vec4(3, 6, 0.80, 0.97), vec2(0.104, 0.023));
    if (age < 9.0) return expandSegment(age, vec4(6, 9, 0.97, 1), vec2(0.023, 0));
    return 1.0;
}

float sliceDensity(vec2 position, float slice) {
    vec2 cell = vec2(mod(slice, 8.0), floor(slice / 8.0));
    return texture(DensityAtlas, (cell * 48.0 + position + 0.5) / vec2(384, 288)).r;
}

float densityAt(vec3 position) {
    vec3 p = clamp(position, 0.0, 47.0);
    float lower = floor(p.z);
    return mix(sliceDensity(p.xy, lower), sliceDensity(p.xy, min(lower + 1.0, 47.0)), fract(p.z));
}

vec3 unproject(float depth) {
    vec4 position = InverseClip * vec4(screenUv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return position.xyz / position.w;
}

void main() {
    float sceneDepth = texelFetch(SceneDepth, ivec2(gl_FragCoord.xy), 0).r;
    vec3 ray = normalize(unproject(0.0));
    float surface = sceneDepth < 1.0 ? max(0.0, dot(ray, unproject(sceneDepth))) : 1.0e7;
    float along = dot(Center, ray);
    vec3 offset = Center - ray * along;
    float missSquared = dot(offset, offset);

    float frontRadius = Radius * expansion(Age);
    float middleRadius = Radius * expansion(max(0.0, Age - 0.32)) * 0.94;
    float innerRadius = Radius * (0.13 + 0.57 * expansion(max(0.0, Age - 0.87)));
    float frontGain = smoothstep(0.45, 1.5, Age) * (1.0 - smoothstep(8.85, 13.1, Age));
    float middleGain = smoothstep(0.55, 2.55, Age) * (1.0 - smoothstep(8.9, 14.7, Age));
    float innerGain = smoothstep(0.50, 1.85, Age) * (1.0 - smoothstep(7.7, 13.9, Age));
    float envelope = frontRadius * 1.20;
    float gold = 0.0;
    float white = 0.0;
    if ((frontGain > 0.0 || middleGain > 0.0 || innerGain > 0.0) && missSquared < envelope * envelope) {
        float halfChord = sqrt(envelope * envelope - missSquared);
        float start = max(0.0, along - halfChord);
        float end = min(surface, along + halfChord);
        if (end > start) {
            const int samples = 15;
            float stepSize = (end - start) / float(samples);
            float travel = start + stepSize * 0.5;
            float gridScale = (16.9 - 1.6 * smoothstep(2.0, 10.0, Age)) / max(0.0625 * Radius, envelope);
            float interiorHeat = 0.27 + 0.44 * (1.0 - smoothstep(2.2, 6.0, Age));
            float breakup = smoothstep(8.9, 13.9, Age);
            float transmission = 1.0;
            float normalizedStep = stepSize / frontRadius;
            // 从镜头侧往后积分，稀薄处留暗隙，内层提供连续厚度。
            for (int i = 0; i < samples; ++i, travel += stepSize) {
                float shift = travel - along;
                float distance = sqrt(missSquared + shift * shift);
                float cloud = densityAt((ray * travel - Center) * gridScale + 23.5);
                float clump = smoothstep(0.40, 0.67, cloud);
                float hotFold = smoothstep(0.55, 0.68, cloud);
                float survival = 1.0 - breakup * (1.0 - clump) * 0.83;
                float foldedRadius = distance / frontRadius + (0.48 - cloud) * 0.53;
                float outer = frontGain * smoothstep(0.884, 0.975, foldedRadius)
                    * (1.0 - smoothstep(0.99, 1.075, foldedRadius)) * clump * survival;
                float mainOffset = distance / middleRadius + (0.45 - cloud) * 0.58;
                float body = middleGain * (0.10 + 0.90 * clump) * survival
                    * smoothstep(0.13, 0.49, mainOffset) * (1.0 - smoothstep(0.77, 1.00, mainOffset));
                float innerOffset = distance / innerRadius + (0.50 - cloud) * 0.34;
                float inner = innerGain * (0.30 + 0.70 * smoothstep(0.30, 0.68, cloud))
                    * (1.0 - smoothstep(0.49, 1.0, innerOffset));
                float crest = smoothstep(0.66, 0.78, mainOffset) * (1.0 - smoothstep(0.83, 0.92, mainOffset));
                float strength = normalizedStep * transmission;
                gold += strength * (outer * 0.59 + body * 0.88 + inner * 0.59);
                white += strength * (outer * hotFold * 0.32 + body * hotFold * (0.92 + crest * 0.81)
                    + inner * (interiorHeat + hotFold * 0.12));
                transmission *= 1.0 - min(0.36, normalizedStep * (body * 0.88 + inner * 0.42));
            }
        }
    }

    float flashGain = (0.57 + 0.43 * smoothstep(0.0, 0.52, Age)) * (1.0 - smoothstep(0.78, 2.65, Age));
    if (flashGain > 0.0 && along > 0.0) {
        float flashRadius = Radius / 8.0 * (0.60 + 1.31 * smoothstep(0.0, 0.72, Age)
            + 0.28 * smoothstep(0.72, 1.10, Age));
        float clipOffset = min(0.0, surface - along);
        float nearest = sqrt(missSquared + clipOffset * clipOffset);
        float core = 1.0 - smoothstep(flashRadius * 0.38, flashRadius, nearest);
        float halo = 1.0 - smoothstep(flashRadius * 0.45, flashRadius * 2.18, nearest);
        white += flashGain * core * 3.15;
        gold += flashGain * halo * halo * 0.82;
        if (surface < 1.0e6) {
            float surfaceDistance = length(ray * surface - Center);
            float spill = 1.0 - smoothstep(0.0, flashRadius * 2.84, surfaceDistance);
            gold += (1.0 - smoothstep(0.80, 3.20, Age)) * 0.38 * spill * spill;
        }
    }
    if (gold <= 0.0 && white <= 0.0) discard;
    vec3 warm = (1.0 - exp(-gold)) * vec3(1.0, 0.72, 0.32);
    vec3 hot = (1.0 - exp(-white * 1.36)) * vec3(1.0, 0.99, 0.93);
    fragColor = vec4(1.0 - (1.0 - warm) * (1.0 - hot), 0.0);
}
