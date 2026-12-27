#version 150

in vec3 Position;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
// Columns 0-2 turn the frame of the face of the layer into the cube frame. Column 3 is the direction toward the sun.
uniform mat4 CubeFrame;
// The camera in the frame of the face, from the center of the cube.
uniform vec3 CameraInFace;
// Where the grid of the layer starts in the frame of the face.
uniform vec3 LayerOffset;
// x how far the camera is into orbit, y the half size of the rounded core of the cube.
uniform vec2 CloudInfo;
uniform vec4 CloudColor;

out float vertexDistance;
out vec4 vertexColor;
// The position in the frame of the face of the layer.
out vec3 cubeClip;

// The light of the sun at a point of the face frame, over the rounded cube.
vec3 cubeDay(vec3 local) {
    vec3 cube = mat3(CubeFrame) * local;
    vec3 beyond = cube - clamp(cube, -CloudInfo.y, CloudInfo.y);
    // Deep under the surface a point is inside the core, and takes the direction from the center.
    vec3 normal = normalize(dot(beyond, beyond) > 1.0e-6 ? beyond : cube);
    return mix(vec3(0.08, 0.09, 0.13), vec3(1.0), smoothstep(-0.15, 0.35, dot(normal, CubeFrame[3].xyz)));
}

void main() {
    cubeClip = LayerOffset + Position;
    vec3 pos = cubeClip - CameraInFace;
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);
    vertexDistance = length(pos);
    vertexColor = Color * CloudColor;
    // The day and night of the cloud follow the sun at its place on the rounded cube. On the ground the color of the
    // camera keeps its tint and weather, and turns by the sun at the cloud against the sun at the camera, so a cloud
    // over another face is as bright as its local time. From orbit the sun alone lights it.
    vec3 day = cubeDay(cubeClip);
    vec3 ground = min(vertexColor.rgb * day / cubeDay(CameraInFace), vec3(1.0));
    vertexColor.rgb = mix(ground, Color.rgb * day, CloudInfo.x);
}
