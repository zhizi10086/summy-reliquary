#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

out vec2 screenUv;
out vec2 sparkUv;
flat out vec4 sparkColor;
flat out float sparkDepth;

void main() {
    screenUv = Position.xy * 0.5 + 0.5;
    sparkUv = UV0;
    sparkColor = Color;
    sparkDepth = Position.z;
    gl_Position = vec4(Position.xy, 0.0, 1.0);
}
