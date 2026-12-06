#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;
out vec2 effectUv;
out vec4 effectColor;

void main() {
    gl_Position = vec4(Position, 1.0);
    effectUv = UV0;
    effectColor = Color;
}
