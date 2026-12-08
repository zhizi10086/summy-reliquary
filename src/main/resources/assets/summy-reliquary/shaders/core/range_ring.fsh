#version 150

uniform sampler2D TranslucentDepth;
uniform int BehindTerrain;

in vec4 vertexColor;

out vec4 fragColor;

void main() {
    if (BehindTerrain != 0) {
        float depth = texelFetch(TranslucentDepth, ivec2(gl_FragCoord.xy), 0).r;
        if (gl_FragCoord.z <= depth) discard;
    }
    fragColor = vertexColor;
}
