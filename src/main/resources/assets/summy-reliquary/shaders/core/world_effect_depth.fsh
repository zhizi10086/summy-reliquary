#version 150

uniform sampler2D TranslucentDepth;

out vec4 fragColor;

void main() {
    gl_FragDepth = texelFetch(TranslucentDepth, ivec2(gl_FragCoord.xy), 0).r;
    fragColor = vec4(0.0);
}
