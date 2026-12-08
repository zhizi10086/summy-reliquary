uniform int UsePalette;
uniform float NearLightProtection;
uniform vec3 PaletteMain;
uniform vec3 PaletteAccent;

// 亮度用于取色，形状覆盖率独立计算，黑色仍能盖住背景。
float paletteEnergy(vec3 light) {
    return max(light.r, max(light.g, light.b));
}

vec3 paletteColor(float energy) {
    float weight = smoothstep(.07, .92, energy);
    return sqrt(mix(PaletteAccent * PaletteAccent, PaletteMain * PaletteMain, weight));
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
    vec3 color = paletteLimitLight(paletteColor(energy), coverage, protection);
    return vec4(color * coverage, coverage);
}

vec4 palettePremultiplied(vec4 original) {
    return palettePremultiplied(original, NearLightProtection);
}

vec4 paletteStraight(vec4 original, float energy, float distance) {
    if (UsePalette == 0) return original;
    return vec4(paletteLimitLight(paletteColor(energy), original.a, paletteProtectionAt(distance)), original.a);
}
