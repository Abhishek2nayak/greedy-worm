shader_type canvas_item;
// Worm material preset: glowing tubes: emission in the mask's R channel (bright parts without a mask), glowing edges. See worm_common.gdshaderinc.
#include "res://game/fx/worm_common.gdshaderinc"
uniform vec3 neon_color : source_color = vec3(0.2, 0.85, 1.0);
uniform float emission_strength = 1.2;
void preset(inout vec3 rgb, inout float a, vec4 m, vec3 N, vec2 uv, vec2 sp) {
	float lum = dot(rgb, vec3(0.299, 0.587, 0.114));
	float e = has_mask > 0.5 ? m.r : smoothstep(0.65, 0.9, lum);
	float pulse = 0.7 + 0.3 * sin(TIME * 4.0 - uv.x * 6.0 + worm_seed() * 20.0);
	rgb += neon_color * e * pulse * emission_strength;
	rgb += neon_color * pow(1.0 - N.z, 3.0) * 0.6 * pulse;
}
#include "res://game/fx/worm_fragment.gdshaderinc"
