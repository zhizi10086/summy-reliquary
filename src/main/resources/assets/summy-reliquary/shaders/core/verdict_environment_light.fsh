#version 150

uniform sampler2D SceneColor;
uniform sampler2D SceneDepth;
uniform sampler2D WorldLight;
uniform sampler2D LightField0;
uniform sampler2D LightField1;
uniform sampler2D LightField2;
uniform sampler2D LightField3;
uniform mat4 InverseClip;
uniform int LightCount;
uniform float ProtectedExposure;
uniform vec4 LightCenter0;
uniform vec4 LightCenter1;
uniform vec4 LightCenter2;
uniform vec4 LightCenter3;
uniform vec3 LightColor0;
uniform vec3 LightColor1;
uniform vec3 LightColor2;
uniform vec3 LightColor3;
uniform vec4 FieldOrigin0;
uniform vec4 FieldOrigin1;
uniform vec4 FieldOrigin2;
uniform vec4 FieldOrigin3;
uniform int FieldSize0;
uniform int FieldSize1;
uniform int FieldSize2;
uniform int FieldSize3;
uniform vec3 LightFace0;
uniform vec3 LightFace1;
uniform vec3 LightFace2;
uniform vec3 LightFace3;
uniform vec3 NearOrigin0;
uniform vec3 NearOrigin1;
uniform vec3 NearOrigin2;
uniform vec3 NearOrigin3;

in vec2 screenUv;
out vec4 fragColor;

vec3 positionAt(vec2 uv) {
    float depth = texture(SceneDepth, uv).r;
    vec4 point = InverseClip * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return point.xyz / point.w;
}

const int SLICES_PER_ROW = 8;
const int NEAR_SIZE = 25;
const float GRID_EPSILON = .0001;

struct Grid {
    vec3 origin;
    float stepSize;
    int size;
    int rowOffset;
};

vec3 fieldAt(sampler2D field, ivec3 cell, Grid grid) {
    if (any(lessThan(cell, ivec3(0))) || any(greaterThanEqual(cell, ivec3(grid.size)))) return vec3(0.0);
    ivec2 texel = ivec2(cell.z % SLICES_PER_ROW * grid.size + cell.x,
            grid.rowOffset + cell.z / SLICES_PER_ROW * grid.size + cell.y);
    return texelFetch(field, texel, 0).rgb;
}

bool containsPoint(Grid grid, vec3 point) {
    vec3 local = point - grid.origin;
    return all(greaterThanEqual(local, vec3(0.0))) && all(lessThan(local, vec3(grid.size * grid.stepSize)));
}

// 只检查线段实际经过的体素，跳过正好相切的棱和角。
bool occluded(sampler2D field, Grid grid, vec3 start, vec3 direction, float reach) {
    if (reach <= GRID_EPSILON) return false;
    vec3 local = (start - grid.origin) / grid.stepSize;
    ivec3 cell = ivec3(floor(local + direction * GRID_EPSILON));
    ivec3 step = ivec3(sign(direction));
    vec3 delta = grid.stepSize / max(abs(direction), vec3(.000001));
    vec3 edge = vec3(cell) + max(vec3(step), vec3(0.0));
    vec3 next = abs(edge - local) * delta;
    if (step.x == 0) next.x = 1e20;
    if (step.y == 0) next.y = 1e20;
    if (step.z == 0) next.z = 1e20;
    float entry = 0.0;
    // 最长对角线每轴最多跨一个网格宽度，加上两个端点。
    for (int i = 0; i < 231; i++) {
        float exitDistance = min(next.x, min(next.y, next.z));
        if (min(exitDistance, reach) > entry + GRID_EPSILON && fieldAt(field, cell, grid).r > .5) return true;
        if (exitDistance >= reach - GRID_EPSILON) break;
        entry = exitDistance;
        // 同时进入所有相交轴，避免单独检查只擦到一个角的格子。
        if (next.x <= entry + GRID_EPSILON) { next.x += delta.x; cell.x += step.x; }
        if (next.y <= entry + GRID_EPSILON) { next.y += delta.y; cell.y += step.y; }
        if (next.z <= entry + GRID_EPSILON) { next.z += delta.z; cell.z += step.z; }
    }
    return false;
}

float visibility(sampler2D field, Grid coarse, Grid nearGrid, vec3 start, vec3 end) {
    vec3 ray = end - start;
    float reach = length(ray);
    if (reach <= GRID_EPSILON) return 1.0;
    vec3 direction = ray / reach;
    if (coarse.stepSize == 1.0) {
        return occluded(field, coarse, start, direction, reach) ? 0.0 : 1.0;
    }

    // 光源和柔化样本都在细网格内。进入细网格后只读取整格遮挡。
    vec3 nearMax = nearGrid.origin + vec3(float(nearGrid.size));
    vec3 enter = vec3(0.0);
    if (start.x < nearGrid.origin.x) enter.x = (nearGrid.origin.x - start.x) / direction.x;
    if (start.y < nearGrid.origin.y) enter.y = (nearGrid.origin.y - start.y) / direction.y;
    if (start.z < nearGrid.origin.z) enter.z = (nearGrid.origin.z - start.z) / direction.z;
    if (start.x > nearMax.x) enter.x = (nearMax.x - start.x) / direction.x;
    if (start.y > nearMax.y) enter.y = (nearMax.y - start.y) / direction.y;
    if (start.z > nearMax.z) enter.z = (nearMax.z - start.z) / direction.z;
    float boundary = clamp(max(enter.x, max(enter.y, enter.z)), 0.0, reach);
    if (occluded(field, coarse, start, direction, boundary)) return 0.0;
    return occluded(field, nearGrid, start + direction * boundary, direction, reach - boundary) ? 0.0 : 1.0;
}

vec3 illuminate(sampler2D field, vec4 light, vec3 color, vec4 origin, int size,
        vec3 face, vec3 nearOrigin, vec3 surface, vec3 normal, vec3 scene) {
    vec3 delta = light.xyz - surface;
    float distance = length(delta);
    float relative = distance / max(.01, light.w);
    if (relative >= 1.0) return vec3(0.0);
    float facing = max(0.0, dot(normal, delta / max(distance, .001)));
    float falloff = pow(1.0 - relative * relative, 2.0) / (1.0 + 4.0 * relative * relative);
    Grid coarse = Grid(origin.xyz, origin.w, size, 0);
    Grid nearGrid = Grid(nearOrigin, 1.0, NEAR_SIZE, size * ((size + SLICES_PER_ROW - 1) / SLICES_PER_ROW));
    vec3 start = surface + normal * .06;
    float visible = visibility(field, coarse, nearGrid, start, light.xyz);
    if (dot(face, face) > .5) {
        // 光源在命中面的切平面上取样，保留墙后的遮挡并柔化坑壁阴影。
        vec3 tangent = abs(face.y) < .5 ? normalize(cross(face, vec3(0, 1, 0))) : vec3(1, 0, 0);
        vec3 bitangent = cross(face, tangent);
        visible *= .40;
        visible += .15 * visibility(field, coarse, nearGrid, start, light.xyz + .34 * tangent);
        visible += .15 * visibility(field, coarse, nearGrid, start, light.xyz - .34 * tangent);
        visible += .15 * visibility(field, coarse, nearGrid, start, light.xyz + .34 * bitangent);
        visible += .15 * visibility(field, coarse, nearGrid, start, light.xyz - .34 * bitangent);
    }
    if (visible == 0.0) return vec3(0.0);
    Grid ambientGrid = coarse;
    if (coarse.stepSize > 1.0 && containsPoint(nearGrid, start)) ambientGrid = nearGrid;
    vec3 ambient = fieldAt(field, ivec3(floor((start - ambientGrid.origin) / ambientGrid.stepSize)), ambientGrid);
    vec2 lightUv = (ambient.gb * 15.0 + .5) / 16.0;
    vec3 baseLight = texture(WorldLight, lightUv).rgb;
    // 按原版光照估算材质响应，保留方块和装备的纹理明暗。
    float faceShade = .6 + .4 * abs(normal.y);
    vec3 material = clamp(scene / max(vec3(.055), baseLight * faceShade), 0.0, 1.0);
    return material * color * falloff * (.18 + .82 * facing) * visible;
}

void main() {
    vec4 scene = texture(SceneColor, screenUv);
    float depth = texture(SceneDepth, screenUv).r;
    if (depth >= .999999) {
        fragColor = scene;
        return;
    }
    vec3 surface = positionAt(screenUv);
    vec2 pixel = 1.0 / vec2(textureSize(SceneDepth, 0));
    vec3 xp = positionAt(screenUv + vec2(pixel.x, 0.0)) - surface;
    vec3 xm = surface - positionAt(screenUv - vec2(pixel.x, 0.0));
    vec3 yp = positionAt(screenUv + vec2(0.0, pixel.y)) - surface;
    vec3 ym = surface - positionAt(screenUv - vec2(0.0, pixel.y));
    vec3 dx = dot(xp, xp) < dot(xm, xm) ? xp : xm;
    vec3 dy = dot(yp, yp) < dot(ym, ym) ? yp : ym;
    vec3 crossed = cross(dx, dy);
    vec3 normal = crossed * inversesqrt(max(dot(crossed, crossed), 1e-20));
    if (dot(normal, -surface) < 0.0) normal = -normal;
    vec3 energy = illuminate(LightField0, LightCenter0, LightColor0, FieldOrigin0, FieldSize0, LightFace0, NearOrigin0, surface, normal, scene.rgb);
    if (LightCount > 1) energy += illuminate(LightField1, LightCenter1, LightColor1, FieldOrigin1, FieldSize1, LightFace1, NearOrigin1, surface, normal, scene.rgb);
    if (LightCount > 2) energy += illuminate(LightField2, LightCenter2, LightColor2, FieldOrigin2, FieldSize2, LightFace2, NearOrigin2, surface, normal, scene.rgb);
    if (LightCount > 3) energy += illuminate(LightField3, LightCenter3, LightColor3, FieldOrigin3, FieldSize3, LightFace3, NearOrigin3, surface, normal, scene.rgb);
    float exposure = mix(1.7, 1.6, ProtectedExposure);
    vec3 received = vec3(1.0) - exp(-energy * exposure);
    fragColor = vec4(scene.rgb + (1.0 - scene.rgb) * received, scene.a);
}
