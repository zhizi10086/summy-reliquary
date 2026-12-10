#version 150

in vec3 Position;
in vec4 Color;

uniform mat4 SceneClip;

out vec4 vertexColor;

out vec3 cameraRelative;

void main() {
    cameraRelative = Position;
    gl_Position = SceneClip * vec4(Position, 1.0);
    vertexColor = Color;
}
