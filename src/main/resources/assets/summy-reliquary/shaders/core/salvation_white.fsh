#version 150

#moj_import <summy_reliquary_palette.glsl>

uniform sampler2D Skin;
uniform vec4 ColorModulator;

in vec2 texCoord;
in float opacity;
in vec3 cameraRelative;

out vec4 fragColor;

void main() {
    float coverage = texture(Skin, texCoord).a;
    if (coverage < 0.1) discard;
    fragColor = paletteStraight(vec4(1.0, 1.0, 1.0, coverage * opacity * ColorModulator.a), opacity, length(cameraRelative));
}
