#version 150

uniform sampler2D SceneDepth;
uniform mat4 InverseClip;
uniform vec3 Origin;
uniform vec3 Axis;
uniform float BeamLength;
uniform float Radius;
uniform float Age;
uniform float Fade;
uniform float Phase;
uniform int Demon;

in vec2 screenUv;
out vec4 fragColor;

vec3 unproject(float depth) {
    vec4 p = InverseClip * vec4(screenUv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

float mask(float distance, float inner, float outer) {
    return 1.0 - smoothstep(inner, outer, distance);
}

// 起点到圆收束口的过渡。短射线也保留主体与末端。
float mouth(float axial, float size, float tip) {
    float p = 1.0 - clamp(axial / size, 0.0, 1.0);
    return sqrt(max(tip * tip, 1.0 - p * p));
}

vec4 holyLight(float axial, float radial) {
    float s = axial / Radius;
    float neck = mouth(axial, min(BeamLength * 0.28, Radius * 0.84), 0.17);
    float r = radial / neck;
    float core = mask(r, 0.36, 0.61);
    float rim = mask(r, 0.73, 0.92);
    float halo = mask(r, 0.84, 1.07);
    float wave = smoothstep(0.74, 1.0, cos(3.35 * s - 0.51 * Age + Phase));
    float mouthLight = exp(-s * 3.2);
    vec3 light = core * vec3(0.97, 0.95, 0.77)
        + (rim - core) * vec3(0.82, 0.72, 0.36)
        + (halo - rim) * vec3(0.30, 0.22, 0.06);
    light += (wave * 0.105 + mouthLight * 0.13) * rim * vec3(1.0, 0.76, 0.38);
    float opacity = 0.83 * rim + 0.13 * halo;
    return vec4(min(light, vec3(1.0)), opacity);
}

vec4 demonLight(float axial, vec3 offset, vec3 right, vec3 up) {
    float s = axial / Radius;
    float progress = axial / BeamLength;
    float r = length(offset) / Radius;
    float theta = atan(dot(offset, up), dot(offset, right) + 0.000001);
    float heat = s * 5.4 - Age * 0.62 + Phase;
    float gust = sin(heat * 0.58 + theta * 3.0) * 0.067 + sin(heat + theta * 5.0) * 0.037;
    float neck = mouth(axial, min(BeamLength * 0.24, Radius * 1.50), 0.25);
    float tongue = pow(0.5 + 0.5 * sin(theta * 7.0 + sin(heat * 0.32) * 1.6 + Phase), 2.8);
    float plume = smoothstep(0.67, 1.0, progress);
    float edge = neck * (0.86 + gust + plume * (0.045 + 0.18 * tongue));
    float shell = mask(r, edge - 0.133, edge + 0.046);
    float halo = mask(r, edge, min(edge + 0.17, 1.19));
    float core = mask(r, 0.16 * neck, (0.44 + 0.06 * sin(heat * 0.8)) * neck);
    float streak = pow(0.5 + 0.5 * sin(heat + 2.5 * sin(2.0 * theta - s)), 4.0);
    float fold = mask(abs(r - (0.52 + 0.11 * sin(heat * 0.45 + theta * 2.0)) * neck), 0.02, 0.14);
    vec3 light = vec3(0.45, 0.013, 0.029) * shell + vec3(0.30, 0.061, 0.022) * core;
    light += vec3(0.27, 0.062, 0.025) * shell * (0.25 * streak + 0.68 * streak * fold + 0.55 * plume * tongue);
    light += vec3(0.20, 0.023, 0.015) * (halo - shell) + core * vec3(0.17, 0.051, 0.015) * exp(-s * 0.60);
    float opacity = 0.88 * shell + 0.10 * halo;
    return vec4(min(light, vec3(1.0)), opacity);
}

void main() {
    vec3 ray = normalize(unproject(0.0));
    float depth = texelFetch(SceneDepth, ivec2(gl_FragCoord.xy), 0).r;
    float surface = depth < 1.0 ? max(0.0, dot(ray, unproject(depth))) : 1.0e6;
    float axialRate = dot(ray, Axis);
    float axialStart = -dot(Origin, Axis);
    vec3 side = ray - Axis * axialRate;
    vec3 lateral = -Origin - Axis * axialStart;
    float cameraRadius = length(lateral);
    // 镜头处于束身或贴近束口时，从前方开始采样，让近处准星和场景仍能辨认。
    float nearView = mask(cameraRadius, Radius * 0.70, Radius * 1.22)
        * smoothstep(-Radius * 1.85, -Radius * 0.15, axialStart)
        * mask(axialStart, BeamLength, BeamLength + Radius);
    float first = mix(0.05, min(BeamLength * 0.66, Radius * 3.0), nearView);
    float last = surface;

    if (abs(axialRate) < 0.00001) {
        if (axialStart < 0.0 || axialStart > BeamLength) discard;
    } else {
        float a = -axialStart / axialRate;
        float b = (BeamLength - axialStart) / axialRate;
        first = max(first, min(a, b));
        last = min(last, max(a, b));
    }

    float sideSpeed = dot(side, side);
    float closest = (first + last) * 0.5;
    float outer = Radius * 1.19;
    if (sideSpeed < 0.0000001) {
        if (cameraRadius > outer) discard;
    } else {
        closest = -dot(lateral, side) / sideSpeed;
        vec3 nearest = lateral + side * closest;
        float chord2 = outer * outer - dot(nearest, nearest);
        if (chord2 <= 0.0) discard;
        float halfChord = sqrt(chord2 / sideSpeed);
        first = max(first, closest - halfChord);
        last = min(last, closest + halfChord);
    }
    if (last <= first) discard;

    vec3 right = normalize(cross(Axis, abs(Axis.y) < 0.89 ? vec3(0, 1, 0) : vec3(1, 0, 0)));
    vec3 up = cross(Axis, right);
    float sampleAt = clamp(closest, first, last);
    float stride = min(Radius * 0.48, (last - first) * 0.34);
    vec4 glow = vec4(0.0);
    for (int i = -1; i <= 1; ++i) {
        float path = clamp(sampleAt + float(i) * stride, first, last);
        float axial = clamp(axialStart + axialRate * path, 0.0, BeamLength);
        vec3 offset = lateral + side * path;
        vec4 light = Demon == 1 ? demonLight(axial, offset, right, up) : holyLight(axial, length(offset) / Radius);
        // 表面前只剩很薄的一段光时逐渐压低强度，避免光穿过方块边缘。
        float depthFade = smoothstep(0.0, min(0.18, Radius * 0.13), surface - path);
        glow = max(glow, depthFade * light);
    }
    float gain = Fade * mix(1.0, Demon == 1 ? 0.54 : 0.36, nearView);
    fragColor = glow * gain;
}
