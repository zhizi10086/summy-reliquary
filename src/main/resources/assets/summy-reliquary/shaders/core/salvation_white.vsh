#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;

uniform mat4 SceneClip;

out vec2 texCoord;
out float opacity;

out vec3 cameraRelative;

void main() {
    cameraRelative = Position;
    gl_Position = SceneClip * vec4(Position, 1.0);
    // ??????????????????
    gl_Position.z -= 0.0015 / max(1.0, gl_Position.w);
    texCoord = UV0;
    opacity = Color.a;
}
