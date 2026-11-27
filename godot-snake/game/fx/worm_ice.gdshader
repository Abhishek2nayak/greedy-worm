shader_type canvas_item;
// Worm material preset: frozen glass: frosty edges, twinkles, slightly see-through rims. See worm_common.gdshaderinc.
#include "res://game/fx/worm_common.gdshaderinc"
uniform vec3 ice_color : source_color = vec3(0.75, 0.95, 1.0);
uniform float frost = 0.6;
void preset(inout vec3 rgb, inout float a, vec4 m, vec3 N, vec2 uv, vec2 sp) {
	float fres = pow(1.0 - N.z, 2.5);
	rgb = mix(rgb, ice_color, fres * frost);
	vec2 cell = floor(uv * vec2(20.0, 7.0));
	float h = hash21(cell);
	float tw = step(0.93, h) * pow(max(0.0, sin(TIME * (2.0 + h * 3.0) + h * 40.0)), 8.0);
	rgb += vec3(tw) * 1.2 * N.z;
	a *= mix(1.0, 0.82 + 0.18 * N.z, has_mask > 0.5 ? m.a : 1.0);
}
#include "res://game/fx/worm_fragment.gdshaderinc"
