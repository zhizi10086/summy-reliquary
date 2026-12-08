#version 150

#moj_import <summy_reliquary_palette.glsl>

uniform sampler2D SceneDepth;
uniform sampler2D SceneColor;
uniform vec2 Size;
uniform mat4 InverseClip;
uniform int Pass;
uniform float Tint;
uniform float Distortion;
uniform float Time;
in vec2 effectUv;
in vec4 effectColor;
out vec4 fragColor;

void main() {
    if (Pass == 2) {
        fragColor = vec4(0.0);
        return;
    }
    vec2 screen = gl_FragCoord.xy / Size;
    if (Pass == 1) {
        vec2 d = screen - 0.5;
        float radius = length(d * vec2(Size.x / Size.y, 1.0));
        float ripple = sin(29.0 * radius - 2.5 * Time) * (1.0 - smoothstep(0.13, 0.67, radius));
        vec2 warped = clamp(screen + d * (0.021 * Distortion * ripple), vec2(0.001), vec2(0.999));
        vec4 scene = texture(SceneColor, warped);
        vec3 shaded = scene.rgb * mix(vec3(1.0), vec3(0.53, 0.40, 0.75), Tint);
        shaded = mix(shaded, vec3(0.13, 0.055, 0.24), Tint * 0.31);
        float vignette = smoothstep(0.27, 1.0, length(d * vec2(1.25, 1.55)));
        shaded = mix(shaded, vec3(0.085, 0.021, 0.15), Tint * vignette * 0.50);
        if (UsePalette != 0) {
            float energy = .22 + .27 * Tint;
            vec3 reference = paletteRamp(OriginalPaletteMain, OriginalPaletteAccent, energy);
            vec3 desired = paletteColor(energy);
            vec3 shifted = clamp(shaded + (desired - reference) * .24 * Tint, 0.0, 1.0);
            vec3 dye = paletteLimitLight(desired, Tint, NearLightProtection);
            vec3 dyed = scene.rgb * mix(vec3(1.0), vec3(.32) + .26 * dye, Tint);
            dyed = mix(dyed, .24 * dye, Tint * (.31 + .35 * vignette));
            shaded = mix(shifted, dyed, PaletteStrength);
        }
        fragColor = vec4(shaded, scene.a);
        return;
    }
    if (gl_FragCoord.z > texture(SceneDepth, screen).r + 0.000004) discard;
    float intensity = effectColor.a;
    if (effectUv.x > 0.0) {
        float radius = length(vec2(effectUv.x - 2.0, effectUv.y));
        intensity *= 1.0 - smoothstep(0.0, 1.0, radius);
    }
    float protection = 0.0;
    if (UsePalette != 0 && NearLightProtection > 0.0) {
        vec4 position = InverseClip * vec4(screen * 2.0 - 1.0, gl_FragCoord.z * 2.0 - 1.0, 1.0);
        protection = paletteProtectionAt(length(position.xyz) / max(abs(position.w), .00001));
    }
    fragColor = paletteScreen(effectColor.rgb * intensity, protection);
}
