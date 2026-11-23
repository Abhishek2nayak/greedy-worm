shader_type canvas_item;
// Lagoon floor: grass and sand lit from the top-left using a normal map baked from the height map; inside the ponds
// (fx map R) the water ripples, gets deeper towards the middle (fx map B = height), and a web of sunlight caustics
// drifts over the sandy bottom. A foam line breathes in and out along the shore (fx map G = band around the water).
// Built by tools/prep_floor.py.

uniform sampler2D normal_tex : repeat_enable, filter_linear_mipmap;
uniform sampler2D fx_tex : repeat_enable, filter_linear_mipmap;
uniform vec3 light_dir = vec3(-0.55, -0.65, 0.55);
uniform float relief = 0.6;
uniform float ripple = 0.0025;
uniform float caustic_strength = 0.22;
uniform float caustic_scale = 9.0;
uniform float foam_strength = 0.55;

float hash(vec2 p) {
	return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
	vec2 i = floor(p);
	vec2 f = fract(p);
	vec2 u = f * f * (3.0 - 2.0 * f);
	return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}

// Bright thin lines where two drifting wave fields cross: a cheap look of light focused by the water surface.
float caustics(vec2 p, float t) {
	float c = 0.0;
	vec2 q = p;
	for (int i = 0; i < 3; i++) {
		float fi = float(i);
		q += vec2(sin(q.y * 1.3 + t * (0.6 + fi * 0.2) + fi), cos(q.x * 1.1 - t * (0.5 + fi * 0.15) + fi * 1.7)) * 0.45;
		c += abs(sin(q.x + q.y * 0.6));
	}
	c /= 3.0;
	return pow(1.0 - c, 6.0);
}

void fragment() {
	float water0 = texture(fx_tex, UV).r;
	float t = TIME;
	// Ripples bend what we see through the water; the land stays still.
	vec2 bend = vec2(sin(t * 1.4 + UV.y * 48.0 + noise(UV * 6.0) * 4.0), cos(t * 1.2 + UV.x * 44.0)) * ripple * water0;
	vec2 uv = UV + bend;
	vec4 base = texture(TEXTURE, uv);
	vec3 fx = texture(fx_tex, uv).rgb;
	float water = fx.r;
	vec3 n = normalize(texture(normal_tex, UV).rgb * 2.0 - 1.0);
	vec3 l = normalize(light_dir);
	float shade = 1.0 + relief * (max(dot(n, l), 0.0) - l.z) * (1.0 - water);
	vec3 col = base.rgb * shade;
	// Deeper water (low height) a touch darker and bluer.
	float depth = clamp(1.0 - fx.b * 2.2, 0.0, 1.0) * water;
	col = mix(col, col * vec3(0.8, 0.92, 1.0), depth * 0.2);
	// Caustics, strongest in the shallows.
	float cs = caustics(UV * caustic_scale * 6.2831, t);
	col += vec3(0.85, 1.0, 0.95) * cs * caustic_strength * water * (1.0 - depth * 0.6);
	// A slow sheen sliding across the surface.
	float sheen = smoothstep(0.62, 1.0, noise(UV * 4.0 + vec2(t * 0.06, t * 0.04)));
	col += vec3(0.6, 0.85, 1.0) * sheen * 0.08 * water;
	// Shore foam: a line on the water's edge that laps in and out.
	// fx.g climbs from 0 on dry land to 1 inside the water, about 0.8 right at the shore.
	float lap = 0.74 + 0.1 * sin(t * 1.3 + noise(UV * 5.0) * 6.2831);
	float edge = exp(-pow((fx.g - lap) * 10.0, 2.0));
	col = mix(col, vec3(1.0), edge * foam_strength * (0.6 + 0.4 * noise(UV * 40.0 + t * 0.5)));
	COLOR = vec4(col * COLOR.rgb, base.a * COLOR.a);
}
