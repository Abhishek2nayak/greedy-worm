// Shared code for every worm material preset (docs/ARCHITECTURE.md §6). A preset shader is:
//   shader_type canvas_item;
//   #include "res://game/fx/worm_common.gdshaderinc"
//   void preset(inout vec3 rgb, inout float a, vec4 m, vec3 N, vec2 uv, vec2 sp) { ... }   (sp = screen pixel)
//   #include "res://game/fx/worm_fragment.gdshaderinc"
//
// Vertex COLOR is data from the native renderer: r = place along the body (0 head .. 1 tail), g = gulp swell,
// b = kind + seed (body: seed * 0.5, head layers: 0.5 + seed * 0.5), a = fade (ghosts < 1).
// The optional mask follows the body strip: R emission, G shine/metal, B height, A translucency.

uniform sampler2D mask_tex : hint_default_black, repeat_enable, filter_linear_mipmap;
uniform float has_mask = 0.0;
// Light from the top-left of the screen, as everywhere in the game (worm shadows fall down-right).
uniform vec3 light_dir = vec3(-0.45, 0.62, 0.64);
uniform float light_strength = 0.35;
uniform float spec_strength = 0.28;
uniform float shine_strength = 0.18;
uniform float shine_speed = 0.35;
uniform float hue_shift = 0.0;

varying vec4 data;

void vertex() {
	data = COLOR;
}

bool is_head() { return data.b >= 0.5; }
float worm_seed() { return fract(data.b * 2.0); }

float hash21(vec2 p) {
	p = fract(p * vec2(123.34, 456.21));
	p += dot(p, p + 45.32);
	return fract(p.x * p.y);
}

float noise2(vec2 p) {
	vec2 i = floor(p), f = fract(p);
	vec2 u = f * f * (3.0 - 2.0 * f);
	return mix(mix(hash21(i), hash21(i + vec2(1, 0)), u.x), mix(hash21(i + vec2(0, 1)), hash21(i + vec2(1, 1)), u.x), u.y);
}

// The body as a cylinder: its across-direction on screen comes from how UV.y changes between pixels, so the light
// stays put in the world however the worm turns (baked art only carries camera-lit shading).
vec3 body_normal(vec2 uv) {
	vec2 g = vec2(dFdx(uv.y), dFdy(uv.y));
	vec2 n2 = length(g) > 1e-6 ? normalize(g) : vec2(0.0, 1.0);
	float c = clamp(uv.y * 2.0 - 1.0, -1.0, 1.0);
	return normalize(vec3(n2 * c, sqrt(max(0.0, 1.0 - c * c))));
}

vec3 lit(vec3 base, vec3 N) {
	vec3 L = normalize(light_dir);
	float d = dot(N, L);
	vec3 rgb = base * (1.0 - light_strength * 0.5 + light_strength * d);
	vec3 R = reflect(-L, N);
	rgb += vec3(pow(max(R.z, 0.0), 24.0)) * spec_strength;
	return rgb;
}

// A soft highlight band sliding down the body.
float sweep(vec3 N, vec2 uv, float region) {
	float x = fract(uv.x * 0.5 - TIME * shine_speed + worm_seed());
	return exp(-pow((x - 0.5) * 9.0, 2.0)) * shine_strength * (0.4 + 0.6 * N.z) * region;
}

// Ghosts melt away in noisy patches instead of just fading.
float dissolve(vec2 uv) {
	float f = data.a;
	if (f > 0.97) return f;
	float n = noise2(uv * vec2(9.0, 3.0) + worm_seed() * 17.0);
	return f * smoothstep(n - 0.05, n + 0.15, f * 1.2);
}

vec3 hue_rotate(vec3 c, float a) {
	if (abs(a) < 0.001) return c;
	const vec3 k = vec3(0.57735);
	float ca = cos(a);
	return c * ca + cross(k, c) * sin(a) + k * dot(k, c) * (1.0 - ca);
}
