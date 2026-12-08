uniform int UsePalette;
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

vec4 palettePremultiplied(vec4 original) {
    if (UsePalette == 0) return original;
    float energy = paletteEnergy(original.rgb);
    float coverage = clamp(max(energy, original.a), 0.0, 1.0);
    return vec4(paletteColor(energy) * coverage, coverage);
}

vec4 paletteStraight(vec4 original, float energy) {
    if (UsePalette == 0) return original;
    return vec4(paletteColor(energy), original.a);
}
