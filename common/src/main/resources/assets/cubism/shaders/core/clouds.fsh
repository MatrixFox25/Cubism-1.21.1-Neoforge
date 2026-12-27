#version 150

in float vertexDistance;
in vec4 vertexColor;
in vec3 cubeClip;

uniform float CloudsEnd;

out vec4 fragColor;

void main() {
    // Each layer ends at the wedge of its face.
    if (max(abs(cubeClip.x), abs(cubeClip.z)) > cubeClip.y) {
        discard;
    }
    vec4 color = vertexColor;
    color.a *= 1.0 - clamp(vertexDistance / CloudsEnd, 0.0, 1.0);
    if (color.a < 0.01) {
        discard;
    }
    fragColor = color;
}
