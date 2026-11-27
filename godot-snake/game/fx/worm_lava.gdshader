shader_type canvas_item;
// Worm material preset: molten glow in the mask's R channel (dark parts without a mask). See worm_common.gdshaderinc.
#include "res://game/fx/worm_common.gdshaderinc"
uniform vec3 emission_color : source_color = vec3(1.0, 0.45, 0.08);
uniform float emission_strength = 1.4;
void preset(inout vec3 rgb, inout float a, vec4 m, vec3 N, vec2 uv, vec2 sp) {
	float lum = dot(rgb, vec3(0.299, 0.587, 0.114));
	float e = has_mask > 0.5 ? m.r : smoothstep(0.32, 0.12, lum);
	float flow = noise2(uv * vec2(4.0, 2.0) + vec2(-TIME * 0.5, TIME * 0.1));
	float flick = 0.85 + 0.15 * sin(TIME * 7.0 + worm_seed() * 30.0);
	rgb += emission_color * e * (0.4 + 0.9 * flow) * flick * emission_strength;
}
#include "res://game/fx/worm_fragment.gdshaderinc"
