shader_type canvas_item;
// Lava floor: dark basalt lit from the top-left using a normal map baked from the height map, so the rock reads raised
// and the cracks sunken. Only the thin lava cracks (fx map R) glow, pulsing slowly and rippling as if flowing, and
// they warm the rock right beside them (fx map G). Built by tools/prep_floor.py.

uniform sampler2D normal_tex : repeat_enable, filter_linear_mipmap;
uniform sampler2D fx_tex : repeat_enable, filter_linear_mipmap;
uniform vec3 light_dir = vec3(-0.55, -0.65, 0.55);
uniform float relief = 0.95;
uniform float flow = 0.0012;
uniform float pulse_speed = 1.1;
uniform float lava_boost = 0.35;
uniform float halo_warmth = 0.22;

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
	float lava0 = texture(fx_tex, UV).r;
	vec2 wobble = vec2(sin(TIME * 1.2 + UV.y * 60.0), cos(TIME * 1.0 + UV.x * 55.0)) * flow * lava0;
	vec2 uv = UV + wobble;
	vec4 base = texture(TEXTURE, uv);
	vec3 g = texture(fx_tex, uv).rgb;
	vec3 n = normalize(texture(normal_tex, UV).rgb * 2.0 - 1.0);
	vec3 l = normalize(light_dir);
	// 1.0 on flat ground, brighter on slopes facing the light, darker on slopes facing away.
	float shade = 1.0 + relief * (max(dot(n, l), 0.0) - l.z);
	vec3 col = base.rgb * shade;
	// Slow heat waves rolling over the world.
	float wave = 0.5 + 0.5 * sin(TIME * pulse_speed + noise(UV * 3.0 + vec2(TIME * 0.03, -TIME * 0.05)) * 6.2831);
	// Rock beside a crack glows a little red, breathing with the lava.
	col += vec3(0.85, 0.22, 0.04) * g.g * (1.0 - g.r) * halo_warmth * (0.55 + 0.45 * wave);
	// The lava itself brightens towards yellow on each wave.
	col += vec3(1.0, 0.55, 0.14) * g.r * lava_boost * (0.35 + 0.65 * wave);
	COLOR = vec4(col * COLOR.rgb, base.a * COLOR.a);
}
