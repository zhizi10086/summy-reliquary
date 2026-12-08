uniform int UsePalette;
uniform float NearLightProtection;
uniform vec3 PaletteMain;
uniform vec3 PaletteAccent;
uniform vec3 OriginalPaletteMain;
uniform vec3 OriginalPaletteAccent;
uniform float PaletteStrength;
uniform int PaletteAttenuationPass;

// 亮度用于取色，形状覆盖率独立计算，黑色仍能盖住背景。
float paletteEnergy(vec3 light) {
    return max(light.r, max(light.g, light.b));
}

vec3 paletteRamp(vec3 mainColor, vec3 accentColor, float energy) {
    float weight = smoothstep(.07, .92, energy);
    return sqrt(mix(accentColor * accentColor, mainColor * mainColor, weight));
}

vec3 paletteColor(float energy) {
    return paletteRamp(PaletteMain, PaletteAccent, energy);
}

// 用预设色阶作基准，微调只改变对应的颜色，偏离预设后逐步转为双色。
vec3 paletteLimitLight(vec3 color, float coverage, float protection);

vec3 paletteAdjust(vec3 original, float energy, float coverage, float protection) {
    vec3 desired = paletteColor(energy);
    vec3 reference = paletteRamp(OriginalPaletteMain, OriginalPaletteAccent, energy);
    vec3 shifted = max(original + (desired - reference) * coverage, vec3(0.0));
    vec3 tinted = paletteLimitLight(desired, coverage, protection) * coverage;
    return mix(shifted, tinted, PaletteStrength);
}

// 换色完成后才限制亮部，避免高亮自定义色绕过近端保护。透明和双黑仍有独立覆盖率。
float paletteProtectionAt(float distance) {
    return NearLightProtection * (1.0 - smoothstep(2.0, 12.0, distance));
}

vec3 paletteLimitLight(vec3 color, float coverage, float protection) {
    if (protection <= 0.0) return color;
    float luminance = sqrt(dot(color * color, vec3(0.2126, 0.7152, 0.0722)));
    float bright = smoothstep(.52, .92, luminance);
    float visible = smoothstep(.035, .65, coverage);
    return color * (1.0 - .60 * protection * bright * visible);
}

vec4 palettePremultiplied(vec4 original, float protection) {
    if (UsePalette == 0) return original;
    float energy = paletteEnergy(original.rgb);
    float coverage = clamp(max(energy, original.a), 0.0, 1.0);
    return vec4(paletteAdjust(original.rgb, energy, coverage, protection),
                mix(original.a, coverage, PaletteStrength));
}

vec4 palettePremultiplied(vec4 original) {
    return palettePremultiplied(original, NearLightProtection);
}

vec4 paletteStraight(vec4 original, float energy, float distance) {
    if (UsePalette == 0) return original;
    vec3 desired = paletteColor(energy);
    vec3 reference = paletteRamp(OriginalPaletteMain, OriginalPaletteAccent, energy);
    vec3 shifted = clamp(original.rgb + desired - reference, 0.0, 1.0);
    vec3 tinted = paletteLimitLight(desired, original.a, paletteProtectionAt(distance));
    return vec4(mix(shifted, tinted, PaletteStrength), original.a);
}

vec4 paletteScreen(vec3 original, float protection) {
    if (UsePalette == 0) return vec4(original, 0.0);
    float energy = paletteEnergy(original);
    vec3 light = clamp(paletteAdjust(original, energy, energy, protection), 0.0, 1.0);
    if (PaletteAttenuationPass != 0) {
        // 滤色本身会吸收 light 比例的背景，只补足到目标遮蔽所需的差额。
        vec3 loss = mix(light, vec3(energy), PaletteStrength);
        return vec4(max(loss - light, vec3(0.0)) / max(1.0 - light, vec3(0.00001)), 0.0);
    }
    return vec4(light, 0.0);
}
