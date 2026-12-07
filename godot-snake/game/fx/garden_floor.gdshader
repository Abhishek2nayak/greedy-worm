shader_type canvas_item;
// Wild Garden floor: grass and soil lit from the top-left using a normal map baked from the height map. The grass
// (fx map R) sways in slow gusts of wind, and soft cloud shadows drift across the whole garden, which gives the flat
// floor depth. The tile is toned down a little so worms and food stand out. Built by tools/prep_floor.py.

uniform sampler2D normal_tex : repeat_enable, filter_linear_mipmap;
uniform sampler2D fx_tex : repeat_enable, filter_linear_mipmap;
uniform vec3 light_dir = vec3(-0.55, -0.65, 0.55);
uniform float relief = 0.75;
uniform float sway = 0.0022;
uniform float cloud_strength = 0.16;
uniform float tone = 0.86;

float hash(vec2 p) {
	return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
	vec2 i = floor(p);
	vec2 f = fract(p);
	vec2 u = f * f * (3.0 - 2.0 * f);
	return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}

void fragment() {
	float t = TIME;
	float grass0 = texture(fx_tex, UV).r;
	// Wind: gusts roll across the garden (UV is continuous world space / tile size, so the gusts do not repeat).
	float gust = 0.5 + 0.5 * sin(UV.x * 2.1 + UV.y * 1.3 - t * 1.1 + noise(UV * 1.7) * 3.0);
	vec2 bend = vec2(sin(t * 2.4 + UV.y * 30.0 + UV.x * 9.0), cos(t * 2.0 + UV.x * 26.0) * 0.4) * sway * grass0 * gust;
	vec2 uv = UV + bend;
	vec4 base = texture(TEXTURE, uv);
	vec3 n = normalize(texture(normal_tex, uv).rgb * 2.0 - 1.0);
	vec3 l = normalize(light_dir);
	float shade = 1.0 + relief * (max(dot(n, l), 0.0) - l.z);
	vec3 col = base.rgb * shade * tone;
	// Grass tips catch the light as the gust passes.
	col += vec3(0.10, 0.14, 0.03) * grass0 * gust * 0.35;
	// Cloud shadows: big soft blobs drifting slowly, never pitch dark.
	vec2 cp = UV * 0.35 + vec2(t * 0.012, t * 0.007);
	float cloud = smoothstep(0.45, 0.8, noise(cp) * 0.65 + noise(cp * 2.3) * 0.35);
	col *= 1.0 - cloud * cloud_strength;
	COLOR = vec4(col * COLOR.rgb, base.a * COLOR.a);
}
