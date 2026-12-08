#version 150

#moj_import <summy_reliquary_palette.glsl>

uniform sampler2D SceneDepth;
uniform mat4 InverseClip;
uniform vec3 Center;
uniform vec3 Right;
uniform vec3 Up;
uniform float Radius;
uniform float Age;
uniform float HotGain;
uniform float ShellGain;
uniform int Seed;

in vec2 screenUv;
in vec2 sparkUv;
flat in vec4 sparkColor;
flat in float sparkDepth;
out vec4 fragColor;

const float tau = 6.28318530718;
const vec4 spokes[22] = vec4[22](
    vec4(-2.93, .078, 11.5, .58), vec4(-2.76, .032, 13.2, .81),
    vec4(-2.53, .080, 16.4, .85), vec4(-2.38, .046, 13.0, .61),
    vec4(-2.17, .039, 11.8, .43), vec4(-1.83, .038, 12.5, .74),
    vec4(-1.48, .060, 9.8, .52), vec4(-1.21, .033, 13.8, .58),
    vec4(-.80, .074, 10.7, .68), vec4(-.51, .026, 14.5, .72),
    vec4(-.31, .061, 16.3, .75), vec4(.10, .068, 9.6, .49),
    vec4(.41, .048, 15.2, .74), vec4(.56, .021, 13.0, .60),
    vec4(.91, .086, 8.9, .72), vec4(1.32, .046, 10.8, .37),
    vec4(1.55, .052, 12.0, .62), vec4(1.91, .080, 11.8, .71),
    vec4(2.15, .034, 9.2, .63), vec4(2.46, .059, 13.5, .70),
    vec4(2.60, .020, 12.0, .64), vec4(2.80, .070, 8.8, .51)
);

float randomAt(int index) {
    uint value = (uint(Seed) ^ uint(index) * 747796405u);
    value = (value ^ (value >> 16u)) * 2246822519u;
    return float((value ^ (value >> 13u)) >> 8u) / 16777216.0;
}

vec3 unproject(float depth) {
    vec4 position = InverseClip * vec4(screenUv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return position.xyz / position.w;
}

// 正球外弦减去内弦，分别用几何表面的深度截断。
float spherePath(float radius, float lateralSquared, float along, float surface) {
    if (lateralSquared >= radius * radius) return 0.0;
    float chord = sqrt(radius * radius - lateralSquared);
    return max(0.0, min(surface, along + chord) - max(0.0, along - chord));
}

float lobe(vec2 point, vec2 center, vec2 size, float angle, float gain) {
    vec2 offset = point - center;
    float c = cos(angle);
    float s = sin(angle);
    vec2 ellipse = mat2(c, s, -s, c) * offset / size;
    float boundary = 1.0 + 0.07 * cos(6.2 * ellipse.x - 4.7 * ellipse.y);
    return gain * (1.0 - smoothstep(0.62, boundary + 0.22, length(ellipse)));
}

vec3 sparkLight() {
    vec2 uv = abs(sparkUv);
    float distance = length(uv);
    float inner = 1.0 - smoothstep(0.23, 1.05, distance);
    float halo = 1.0 - smoothstep(0.35, 2.40, distance);
    float flare = (1.0 - smoothstep(0.06, 0.31, min(uv.x, uv.y)))
        * (1.0 - smoothstep(0.60, 2.28, max(uv.x, uv.y)));
    float light = sparkColor.a * (0.96 * inner + 0.34 * halo * halo + 0.34 * sparkColor.g * flare);
    return light * vec3(1.15, 0.97 - 0.18 * sparkColor.r, 0.90 - 0.39 * sparkColor.r);
}

// 负时间表示前摇。预备光集中在爆点，短线向内收拢后接上主爆闪。
vec3 windupLight(vec2 plane, float distance, float obstruction, float pixel) {
    float age = Age + 8.0;
    float clip = 1.0 - smoothstep(0.07, 0.45, obstruction);
    float charge = 0.6 * smoothstep(0.0, 2.0, age) + 0.4 * smoothstep(3.8, 7.9, age);
    float pinRadius = mix(0.22, 0.15, smoothstep(4.3, 7.9, age));
    float pin = 1.0 - smoothstep(pinRadius * 0.45, pinRadius + pixel, distance);
    float halo = 1.0 - smoothstep(0.12, 0.95, distance);
    float gather = charge * (0.49 * pin + 0.18 * halo * halo);
    float rotation = randomAt(0) * tau;
    for (int i = 0; i < 9; ++i) {
        int index = 150 + i * 5;
        float local = age - randomAt(index) * 1.05;
        float pulse = smoothstep(1.85, 3.15, local) * (1.0 - smoothstep(6.15, 7.25, local));
        if (pulse <= 0.0) continue;
        float theta = rotation + (float(i) + randomAt(index + 1) * 0.55) * tau / 9.0;
        vec2 axis = vec2(cos(theta), sin(theta));
        float travel = 1.0 - smoothstep(1.7, 7.4, local);
        float end = 0.37 + (1.65 + 1.65 * randomAt(index + 2)) * travel;
        float length = (0.4 + 0.48 * randomAt(index + 3)) * mix(0.34, 1.0, travel);
        float start = end - length;
        float along = dot(plane, axis);
        float edge = length * 0.30;
        float taper = smoothstep(start, start + edge, along) * (1.0 - smoothstep(end - edge, end, along));
        float across = abs(dot(plane, vec2(-axis.y, axis.x)));
        float width = max(0.034, pixel * 0.63);
        gather += 0.78 * pulse * taper * (1.0 - smoothstep(width * 0.42, width * 1.65, across));
    }
    float kindle = smoothstep(6.25, 7.9, age) * (1.0 - smoothstep(0.12, 0.44, distance));
    return clamp(clip * (gather * vec3(1.0, 0.69, 0.24) + kindle * vec3(0.31, 0.25, 0.14)), 0.0, 1.0);
}

void main() {
    float sceneDepth = texelFetch(SceneDepth, ivec2(gl_FragCoord.xy), 0).r;
    if (sparkDepth >= -1.0) {
        if (sparkDepth * 0.5 + 0.5 >= sceneDepth) discard;
        float protection = paletteProtectionAt(length(unproject(sparkDepth * 0.5 + 0.5)));
        fragColor = palettePremultiplied(vec4(clamp(sparkLight(), 0.0, 1.0), 0.0), protection);
        return;
    }

    vec3 ray = normalize(unproject(0.0));
    float scale = Radius / 8.0;
    float along = dot(Center, ray);
    vec3 offset = (ray * along - Center) / scale;
    float lateralSquared = dot(offset, offset);
    if (lateralSquared > 361.0) discard;
    float distance = sqrt(lateralSquared);
    float surface = sceneDepth < 1.0 ? max(0.0, dot(ray, unproject(sceneDepth))) : 1.0e7;
    float obstruction = max(0.0, along - surface) / scale;
    vec2 plane = vec2(dot(offset, Right), -dot(offset, Up));
    if (Age < 0.0) {
        if (along <= 0.0 || distance > 4.0 || obstruction >= 0.45) discard;
        float pixel = length(dFdx(ray)) * along / scale;
        fragColor = palettePremultiplied(vec4(windupLight(plane, distance, obstruction, pixel), 0.0));
        return;
    }
    float white = 0.0;
    float gold = 0.0;
    float cool = 0.0;

    float wave = smoothstep(1.12, 1.58, Age) * (1.0 - smoothstep(4.15, 9.75, Age));
    float front = 8.0 * (0.30 + 0.90 * (1.0 - pow(1.0 - clamp((Age - 1.19) / 8.4, 0.0, 1.0), 2.23)));
    float innerFront = front * (0.88 + 0.05 * smoothstep(4.2, 8.8, Age));
    if (wave > 0.0 && distance < front) {
        float path = spherePath(front, lateralSquared, along / scale, surface / scale)
            - spherePath(innerFront, lateralSquared, along / scale, surface / scale);
        float peakPath = 2.0 * sqrt(front * front - innerFront * innerFront);
        float opacity = pow(clamp(path / peakPath, 0.0, 1.0), 1.42);
        white += wave * opacity * 0.74 * ShellGain;
        cool += wave * opacity * 0.085 * ShellGain;
    }

    if (HotGain > 0.0 && Age < 6.54 && along > 0.0 && obstruction < 0.69 + 0.12 * distance) {
        float gap = 0.32 + 4.7 * smoothstep(2.65, 6.05, Age);
        float fromCenter = smoothstep(gap, gap + 1.8, distance);
        float angle = atan(plane.y, plane.x) - randomAt(0) * tau;
        float edgePixels = length(dFdx(ray)) * along / (scale * max(distance, 0.35));
        float clip = 1.0 - smoothstep(0.33 + 0.09 * distance, 0.69 + 0.12 * distance, obstruction);
        float rayWhite = 0.0;
        for (int i = 0; i < 22; ++i) {
            int seedAt = i * 6 + 1;
            if (i % 5 != 2 && randomAt(seedAt) < 0.15) continue;
            float axis = spokes[i].x + (randomAt(seedAt + 1) - 0.5) * 0.18;
            float halfWidth = spokes[i].y * (0.80 + randomAt(seedAt + 2) * 0.42);
            float delta = abs(mod(angle - axis + tau * 0.5, tau) - tau * 0.5);
            if (delta > 2.68 * halfWidth + edgePixels) continue;
            float local = Age - randomAt(seedAt + 5) * 0.24;
            float reach = spokes[i].z * (0.82 + randomAt(seedAt + 3) * 0.32)
                * (0.61 + 0.39 * smoothstep(0.98, 2.24, local));
            if (distance >= reach) continue;
            float gain = spokes[i].w * (0.84 + randomAt(seedAt + 4) * 0.32)
                * smoothstep(0.91, 1.24, local) * (1.0 - smoothstep(2.47, 6.30, local));
            float narrow = halfWidth * (0.60 + 0.40 * smoothstep(0.60, 4.1, distance));
            float feather = max(narrow * 0.50, edgePixels);
            float beam = 1.0 - smoothstep(narrow * 0.44, narrow + feather, delta);
            float fringe = 1.0 - smoothstep(narrow, narrow * 2.18 + feather, delta);
            float strength = gain * fromCenter * (1.0 - smoothstep(reach * 0.73, reach, distance)) * clip;
            rayWhite += strength * (0.78 * beam + 0.18 * fringe);
            cool += strength * (0.055 * beam + 0.025 * fringe) * HotGain;
        }
        white += clamp(rayWhite, 0.0, 1.0) * HotGain;
    }

    float core = smoothstep(0.89, 2.05, Age) * (1.0 - smoothstep(2.58, 5.95, Age)) * HotGain;
    if (core > 0.0 && distance < 6.7 && along > 0.0) {
        float coreScale = 0.65 + 0.43 * smoothstep(1.56, 2.50, Age);
        vec2 p = plane / coreScale;
        float clip = 1.0 - smoothstep(0.64, 2.5, obstruction);
        float centerGlow = 1.0 - smoothstep(0.76, 3.1, length(vec2(distance, obstruction * 1.6)));
        float glare = 0.90 * centerGlow
            + lobe(p, vec2(-.58, -.18), vec2(2.85, 2.16), -.55, .77)
            + lobe(p, vec2(.62, .53), vec2(2.15, 3.34), -.37, .86)
            + lobe(p, vec2(1.87, .24), vec2(2.95, 1.05), .43, .78)
            + lobe(p, vec2(-1.69, -.66), vec2(3.76, 1.18), .71, .62)
            + lobe(p, vec2(1.38, -1.30), vec2(3.16, 1.06), -.80, .65);
        white += core * clamp(clip * glare, 0.0, 1.0);
        gold += core * clip * (0.28 * centerGlow + 0.11 * clamp(glare, 0.0, 1.0));
    }
    if (sceneDepth < 1.0 && core > 0.0) {
        float hitRadius = length(vec2(distance, (surface - along) / scale));
        float spill = 1.0 - smoothstep(0.45, 9.6, hitRadius);
        gold += 0.38 * core * pow(spill, 1.75);
    }

    if (white <= 0.0 && gold <= 0.0) discard;
    vec3 hot = clamp(white, 0.0, 1.0) * vec3(1.0, 1.0, 0.997);
    vec3 warm = clamp(gold, 0.0, 1.0) * vec3(1.0, 0.78, 0.50);
    vec3 cold = clamp(cool, 0.0, 1.0) * vec3(0.0, 0.30, 1.0);
    fragColor = palettePremultiplied(vec4(1.0 - (1.0 - hot) * (1.0 - warm) * (1.0 - cold), 0.0));
}
