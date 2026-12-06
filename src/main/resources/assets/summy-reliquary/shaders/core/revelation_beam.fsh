#version 150

uniform sampler2D SceneDepth;
uniform mat4 InverseClip;
uniform vec3 Origin;
uniform vec3 Axis;
uniform vec3 Feet;
uniform float BodyHeight;
uniform float BeamLength;
uniform float Radius;
uniform float Age;
uniform float Remaining;
uniform float Flash;
uniform int View;
uniform int Charging;
uniform int Demon;

in vec2 screenUv;
out vec4 fragColor;

const float tau = 6.2831853;
const vec3 gold = vec3(1.0, 0.71, 0.31);
const vec3 fire = vec3(1.0, 0.14, 0.035);

vec3 unproject(float depth) {
    vec4 point = InverseClip * vec4(screenUv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return point.xyz / point.w;
}

vec3 frameRight() {
    vec3 reference = abs(Axis.y) < 0.98 ? vec3(0, 1, 0) : vec3(1, 0, 0);
    return normalize(cross(reference, Axis));
}

float pixelNoise(vec2 point) {
    return fract(52.9829189 * fract(dot(point, vec2(0.06711056, 0.00583715))));
}

float beamFront() {
    return BeamLength * smoothstep(-0.20, Demon == 1 ? 3.0 : 1.65, Age);
}

// 本机第三人称用身体范围裁掉身后的光，隐身时也保留这层遮挡。
float bodySurface(vec3 ray, float surface) {
    if (BodyHeight <= 0.0) return surface;
    vec3 inverse = 1.0 / (ray + vec3(0.0000001));
    vec3 a = (Feet + vec3(-0.23, 0.02, -0.23)) * inverse;
    vec3 b = (Feet + vec3(0.23, BodyHeight, 0.23)) * inverse;
    vec3 lo = min(a, b);
    vec3 hi = max(a, b);
    float front = max(max(lo.x, lo.y), lo.z);
    float back = min(min(hi.x, hi.y), hi.z);
    return front > 0.055 && back > front ? min(surface, front) : surface;
}

bool cylinder(vec3 ro, vec3 rd, float radius, float end, out vec2 span) {
  vec3 rel = ro - Origin;
  float base = dot(rel,Axis);
  float velocity = dot(rd,Axis);
  vec3 r = rel - base*Axis;
  vec3 d = rd - velocity*Axis;
  float a = dot(d,d);
  float c = dot(r,r)-radius*radius;
  span = vec2(0.045, 140.0);
  if (a > 0.000001) {
    float b = dot(r,d);
    float discriminant = b*b-a*c;
    if (discriminant < 0.0) return false;
    vec2 roots = (-b + vec2(-1,1)*sqrt(discriminant))/a;
    span = vec2(max(span.x,roots.x),min(span.y,roots.y));
  } else if (c > 0.0) return false;
  if (abs(velocity) > 0.00001) {
    vec2 ends = vec2(-base,end-base)/velocity;
    span = vec2(max(span.x,min(ends.x,ends.y)),min(span.y,max(ends.x,ends.y)));
  } else if (base < 0.0 || base > end) return false;
  return span.y > span.x;
}

vec4 beam(vec3 ro, vec3 rd, float depth, vec2 frame) {
  if (Age < 0.0 || Age > (Age + Remaining)) return vec4(0);
  bool demon = Demon == 1;
  float front = beamFront();
  float endLife = smoothstep((Age + Remaining)-(demon ? 8.0 : 7.0),(Age + Remaining),Age);
  float shrink = demon ? mix(0.70,0.075,endLife) : mix(0.65,0.35,endLife);
  float size = Radius * shrink * mix(0.72,1.0,smoothstep(0.0,3.0,Age));
  float intensity = (1.0-endLife) * mix(0.66,1.0,smoothstep(0.0,2.0,Age));
  vec2 span;
  if (!cylinder(ro,rd,size*(demon ? 1.50 : 1.40),front,span)) return vec4(0);
  span.y = min(span.y,depth-0.016);
  if (span.y <= span.x) return vec4(0);
  vec3 lateral = frameRight();
  vec3 high = cross(Axis,lateral);
  float stepSize = (span.y-span.x)/22.0;
  float offset = mix(0.44,0.56,pixelNoise(floor(gl_FragCoord.xy)));
  vec3 light = vec3(0);
  float opticalDepth = 0.0;
  float haloLight = 0.0;
  float centre = smoothstep(0.012,0.144,length(frame*vec2(0.90,1.0)));
  for (int i=0; i<22; ++i) {
    float distanceAlongView = span.x+(float(i)+offset)*stepSize;
    vec3 delta = ro + distanceAlongView*rd-Origin;
    float z = dot(delta,Axis);
    vec2 uv = vec2(dot(delta,lateral),dot(delta,high));
    float theta = atan(uv.y,uv.x+0.000001);
    float opening = mix(0.49,1.0,smoothstep(0.0,demon ? 2.0 : 1.7,z));
    float phase = z*(demon ? 2.75 : 3.5)-Age*(demon ? 2.12 : 2.50);
    float edge = demon ? (0.89+0.11*sin(4.0*theta+phase)+0.065*sin(7.0*theta-0.64*phase)) : 1.0;
    float r = length(uv)/(size*opening*edge);
    if (View==0) {
      // 近端先淡入，并给中央准星与中远目标保留对比度。
      float nearShape = mix(0.68,1.0,smoothstep(2.3,11.0,distanceAlongView));
      r /= nearShape;
    }
    float near = View==0 ? smoothstep(1.52,9.8,distanceAlongView)*mix(0.11,0.62,centre)
        : (View==2 ? smoothstep(1.2,4.8,distanceAlongView)*mix(0.32,0.81,centre) : 1.0);
    float axial = smoothstep(0.0,0.35,z);
    if (demon) {
      float endFade = min(front,mix(1.15,3.20,endLife));
      axial *= 1.0-smoothstep(front-endFade,front,z);
      // 束芯、束身、内侧光丝和外侧火纹各用独立的径向分布。
      float compression = phase+sin(theta*3.0+z*0.48)*1.2;
      float body = (1.0-smoothstep(0.70,1.0,r))*(0.76+0.24*sin(compression));
      float core = (1.0-smoothstep(0.12,0.40,r))*(0.78+0.22*sin(phase*0.74));
      if (View==0) core *= 0.52;
      if (View==2) core *= 0.72;
      float innerPath = 0.48+0.08*sin(theta*3.0+phase);
      float filament = (1.0-smoothstep(0.02,0.16,abs(r-innerPath)))
          *pow(0.5+0.5*sin(theta*3.0-compression),6.0);
      float tongue = (1.0-smoothstep(0.04,0.22,abs(r-0.87)))
          *pow(0.5+0.5*sin(theta*5.0-phase*0.73+sin(z*0.58)),5.0);
      float halo = exp(-2.9*r*r)*(1.0-smoothstep(0.95,1.43,r));
      vec3 red = vec3(0.73,0.024,0.034)*body*0.38 + vec3(1.0,0.50,0.21)*core*1.18
          + vec3(1.0,0.27,0.098)*filament*0.85 + fire*tongue*0.68 + fire*halo*0.15;
      float density = near*axial*stepSize;
      light += red*density*0.95;
      opticalDepth += body*density*1.17;
    } else {
      float endFade = min(front, mix(1.35,3.7,endLife));
      axial *= 1.0-smoothstep(front-endFade,front,z);
      float tracer = pow(0.5+0.5*sin(3.0*theta + phase + 0.65*sin(1.2*z)),15.0);
      float filament = tracer * pow(max(0.0,1.0-abs(r-0.55)*5.0),2.0);
      float shell = 1.0-smoothstep(0.67,1.0,r);
      float core = (1.0-smoothstep(0.21,0.54,r))*0.96;
      if (View==0) core *= 0.34;
      if (View==2) core *= 0.60;
      float halo = exp(-4.1*r*r)*(1.0-smoothstep(1.02,1.40,r));
      vec3 whiteGold = vec3(1.0,0.97,0.76)*core + gold*(0.25*shell + 0.61*filament + 0.14*halo);
      light += whiteGold*near*axial*stepSize*0.89;
    }
    if (View==0) {
      float fringe = smoothstep(0.24,0.60,r)*(1.0-smoothstep(0.62,1.39,r));
      haloLight += fringe*near*axial*stepSize;
    }
  }
  // 沿轴观察时限制整束的叠加，亮纹和外缘仍保留独立对比度。
  float cap = View==0 ? mix(0.14,0.45,centre) : (View==2 ? mix(0.17,0.43,centre) : 1.52);
  float headroom = max(max(light.r,light.g),light.b);
  float opacityLimit = View==0 ? mix(0.06,0.32,centre) : (View==2 ? 0.46 : 0.81);
  // 只增强第一人称束身外侧的光晕，随射线展开淡入并避开准星。
  vec3 haloColor = demon ? vec3(1.0,0.22,0.070) : vec3(1.0,0.79,0.44);
  float halo = 0.32*centre*smoothstep(0.0,2.0,Age)*haloLight/(1.0+haloLight);
  return vec4((light * (cap/(cap+headroom)) + haloColor*halo) * intensity,
      (1.0-exp(-opticalDepth))*opacityLimit*intensity);
}

float streak(vec3 ro, vec3 rd, float depth, vec3 a, vec3 b, float width) {
  vec3 rel = ro-a;
  vec3 d = b-a;
  vec3 crossAxis = d-rd*dot(rd,d);
  vec3 projected = rel-rd*dot(rd,rel);
  float side = clamp(dot(projected,crossAxis)/max(0.0001,dot(crossAxis,crossAxis)),0.0,1.0);
  vec3 p = a+d*side-ro;
  float t = dot(p,rd);
  if (t < 0.10 || t >= depth) return 0.0;
  float r = length(p-rd*t)/width;
  return (1.0-smoothstep(0.20,1.0,r))*mix(1.0,0.48,side);
}

// 沿束轴移动的短光纹在第一人称下依次掠向远处，近端细且暗。
vec3 forwardFlow(vec3 ro, vec3 rd, float depth, vec2 frame) {
  if (View>1 || Age<=0.0 || Age>=(Age + Remaining)) return vec3(0);
  bool demon = Demon==1;
  float grow = beamFront();
  float retreat = smoothstep((Age + Remaining)-(demon ? 8.0 : 7.0),(Age + Remaining),Age);
  vec3 lateral = frameRight();
  vec3 high = cross(Axis,lateral);
  float sum = 0.0;
  for(int i=0;i<12;++i) {
    float index = float(i);
    float phase = fract(index*0.173 + Age*(demon ? 0.087 : 0.107));
    float z = mix(1.8,BeamLength-0.55,phase);
    float span = 0.65+0.70*mod(index,4.0);
    float aZ = max(1.72,z-span);
    float bZ = min(z+0.22,grow);
    if (bZ <= aZ) continue;
    float angle = 2.39996*index + (demon ? 0.16*Age : 0.006*z);
    float r = mix(0.60,1.66,fract(index*0.618))*mix(1.0,demon ? 0.17 : 0.62,retreat);
    vec3 a = Origin+Axis*aZ+r*(lateral*cos(angle)+high*sin(angle));
    angle += demon ? (0.40+0.22*sin(index+Age*0.6)) : 0.035;
    vec3 b = Origin+Axis*bZ+r*(lateral*cos(angle)+high*sin(angle));
    float width = (demon ? 0.044 : 0.025) + bZ*(demon ? 0.0048 : 0.0027);
    float gate = smoothstep(1.75,4.3,aZ) * (1.0-smoothstep(BeamLength-3.7,BeamLength-0.5,bZ));
    sum += streak(ro,rd,depth,a,b,width)*gate*(0.67+0.33*sin(index*3.0+1.1));
  }
  float protectCentre = View==0 ? smoothstep(0.025,0.108,length(frame)) : 0.55;
  return (demon ? vec3(1.0,0.09,0.029) : vec3(1.0,0.84,0.48))
      * (sum/(0.85+sum))*protectCentre*(1.0-retreat)*(demon ? 0.98 : 0.80);
}

vec3 gatherLight(vec3 ro, vec3 rd, float depth, float progress, vec3 lateral, vec3 high) {
  bool demon = Demon==1;
  bool first = View==0;
  float sharpLight = 0.0;
  float softLight = 0.0;
  // 各方向按不同时间起跑。后两批的起点更靠内，线头加速追向球心。
  for (int i=0; i<30; ++i) {
    float index = float(i);
    float group = floor(index/10.0);
    float local = mod(index,10.0);
    float angle = index*2.39996;
    float y = 1.0-2.0*(local+0.5)/10.0;
    float horizontal = sqrt(1.0-y*y);
    float reach = mix(3.83,2.03,group*0.5)*mix(0.78,1.20,fract(index*0.619));
    vec3 outward = (lateral*cos(angle)+Axis*sin(angle))*horizontal + high*y;
    vec3 start = (Origin - Axis * 0.80) + outward*reach + vec3(0,-0.32,0);
    float startTime = 0.035+group*0.207+0.16*fract(index*0.421);
    float arrive = 0.59+group*0.175+0.11*fract(index*0.367);
    float phase = (progress-startTime)/(arrive-startTime);
    if (phase <= 0.0 || phase >= 1.0) continue;
    float head = 1.0-pow(phase,1.60);
    float tail = min(1.0,head+mix(0.18,0.34,smoothstep(0.20,0.85,phase)));
    vec3 offset = start-Origin;
    vec3 bend = (lateral*sin(angle)-Axis*cos(angle))*reach*(demon ? 0.103 : 0.037);
    vec3 a = Origin+offset*head+bend*sin(head*3.14159265);
    vec3 b = Origin+offset*tail+bend*sin(tail*3.14159265);
    // 第一人称按视距限制线宽，近裁剪面和准星附近仍能辨认场景。
    float viewDistance = max(0.06,dot((a+b)*0.5-ro,rd));
    float width = first ? mix(0.009,0.025,progress)*min(1.0,viewDistance*0.75)
        : mix(0.022,0.056,progress);
    width = max(width,1.1*viewDistance/float(textureSize(SceneDepth, 0).y));
    float envelope = smoothstep(0.0,0.16,phase)*(1.0-smoothstep(0.86,1.0,phase));
    float intensity = envelope*mix(0.38,0.98,progress);
    sharpLight += streak(ro,rd,depth,a,b,width)*intensity;
    softLight += streak(ro,rd,depth,a,b,width*2.2)*intensity;
  }
  vec3 strand = demon ? vec3(1.0,0.34,0.11) : vec3(1.0,0.92,0.66);
  vec3 fringe = demon ? fire : gold;
  float cap = first ? 0.59 : 0.98;
  return cap*(strand*sharpLight + fringe*softLight*0.23)/(0.88+sharpLight+softLight*0.23);
}

vec3 chargeOrb(vec3 ro, vec3 rd, float depth, float progress, vec2 frame) {
  bool demon = Demon==1;
  float formed = smoothstep(0.21,0.995,progress);
  float launchAge = Charging == 1 ? -1.0 : Age;
  float bursting = smoothstep(0.0,0.48,launchAge)*(1.0-smoothstep(0.54,1.82,launchAge));
  float radius = mix(0.021,0.096,formed)*(1.0+0.44*bursting);
  float stretch = 1.0+1.95*bursting;
  vec3 center = Origin + Axis*0.16*bursting;
  // 光球发射时先沿束轴拉长，前沿与刚生成的束芯连成一体。
  vec3 relative = ro-center;
  float squash = 1.0-1.0/stretch;
  vec3 scaledOrigin = relative-Axis*dot(relative,Axis)*squash;
  vec3 scaledDirection = rd-Axis*dot(rd,Axis)*squash;
  float speed = length(scaledDirection);
  vec3 direction = scaledDirection/speed;
  float closest = -dot(scaledOrigin,direction);
  if (closest <= 0.055*speed) return vec3(0);
  float radial = length(scaledOrigin+direction*closest)/radius;
  float chord = radius*sqrt(max(0.0,1.0-radial*radial));
  float visible = 1.0-smoothstep(0.0,0.17,(closest-chord)-depth*speed);
  float centerGlow = 1.0-smoothstep(0.08,0.94,radial);
  float edgeGlow = 1.0-smoothstep(0.52,1.08,radial);
  vec3 core = demon ? vec3(1.0,0.63,0.29) : vec3(1.0,0.97,0.79);
  vec3 outer = demon ? vec3(1.0,0.085,0.031) : vec3(1.0,0.67,0.26);
  float level = View==0 ? mix(0.26,0.58,smoothstep(0.025,0.135,length(frame))) : 1.14;
  float lifeline = (formed+0.38*bursting*Flash)*(1.0-smoothstep(0.24,1.75,launchAge));
  return visible*level*lifeline*(core*centerGlow*0.94+outer*edgeGlow*0.29);
}

vec3 launchLight(vec3 ro, vec3 rd, float depth, vec3 lateral, vec3 high) {
  if (Flash <= 0.0 || Age < 0.0 || Age >= 2.35) return vec3(0);
  bool demon = Demon==1;
  float wave = 1.0-pow(1.0-clamp((Age+0.08)/2.35,0.0,1.0),2.0);
  float fade = 1.0-smoothstep(0.44,2.35,Age);
  float spokes = 0.0;
  for (int i=0; i<8; ++i) {
    float index = float(i);
    float angle = tau*index/8.0 + 0.36 + 0.34*fract(index*0.419);
    vec3 outwards = lateral*cos(angle)+high*sin(angle);
    float reach = mix(0.34,0.92,fract(index*0.659));
    vec3 direction = normalize(Axis*(demon ? 1.45 : 2.0)+outwards*reach);
    vec3 tip = Origin+direction*(0.25+(1.53+reach)*wave);
    vec3 tail = Origin+direction*(0.065+0.94*wave*wave);
    spokes += streak(ro,rd,depth,tip,tail,View==0 ? 0.019 : 0.035);
  }
  vec3 color = demon ? vec3(1.0,0.33,0.094) : vec3(1.0,0.84,0.51);
  return color*fade*spokes/(1.0+spokes)*Flash*(View==0 ? 0.24 : 0.83);
}

void main() {
    vec3 ray = normalize(unproject(0.0));
    float depth = texelFetch(SceneDepth, ivec2(gl_FragCoord.xy), 0).r;
    float surface = depth < 1.0 ? max(0.0, dot(ray, unproject(depth))) : 1.0e6;
    surface = bodySurface(ray, surface);
    vec2 size = vec2(textureSize(SceneDepth, 0));
    vec2 frame = (screenUv * 2.0 - 1.0) * vec2(size.x / size.y, 1.0);
    vec3 lateral = frameRight();
    vec3 high = cross(Axis, lateral);
    vec3 light = vec3(0.0);
    float opacity = 0.0;
    if (Charging == 1) {
        light = chargeOrb(vec3(0), ray, surface, Age, frame)
            + gatherLight(vec3(0), ray, surface, Age, lateral, high);
    } else {
        vec4 body = beam(vec3(0), ray, surface, frame);
        opacity = body.a;
        light = body.rgb + forwardFlow(vec3(0), ray, surface, frame);
        if (Age < 2.35) {
            light += chargeOrb(vec3(0), ray, surface, 1.0, frame)
                + launchLight(vec3(0), ray, surface, lateral, high);
        }
    }
    // 用发光量压低对应背景权重，避免亮天空和束芯直接相加后裁成整片白色。
    vec3 emission = 1.0 - exp(-1.55 * light);
    float brightest = max(max(emission.r, emission.g), emission.b);
    float coverage = brightest * (View == 0 ? 1.0 : 0.84);
    vec3 flame = opacity * vec3(0.39, 0.014, 0.026);
    fragColor = vec4(emission + (1.0 - coverage) * flame, coverage + (1.0 - coverage) * opacity);
}
