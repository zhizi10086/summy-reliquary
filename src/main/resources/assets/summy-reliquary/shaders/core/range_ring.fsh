#version 150

#moj_import <summy_reliquary_palette.glsl>

uniform sampler2D TranslucentDepth;
uniform int BehindTerrain;

in vec4 vertexColor;

in vec3 cameraRelative;

out vec4 fragColor;

void main() {
    if (BehindTerrain != 0) {
        float depth = texelFetch(TranslucentDepth, ivec2(gl_FragCoord.xy), 0).r;
        if (gl_FragCoord.z <= depth) discard;
    }
    fragColor = paletteStraight(vertexColor, paletteEnergy(vertexColor.rgb) * sqrt(vertexColor.a), length(cameraRelative));
}
