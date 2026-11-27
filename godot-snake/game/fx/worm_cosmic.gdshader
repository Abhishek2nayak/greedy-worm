shader_type canvas_item;
// Worm material preset: a starfield seen through the body (the mask's R channel, whole body without a mask). See worm_common.gdshaderinc.
#include "res://game/fx/worm_common.gdshaderinc"
uniform vec3 deep_color : source_color = vec3(0.12, 0.04, 0.3);
uniform float star_density = 0.94;
void preset(inout vec3 rgb, inout float a, vec4 m, vec3 N, vec2 uv, vec2 sp) {
	float k = has_mask > 0.5 ? m.r : 0.85;
	vec3 sky = deep_color * (0.6 + 0.6 * noise2(sp * 0.004 + TIME * 0.02));
	float stars = 0.0;
	for (int l = 0; l < 2; l++) {
		vec2 p = sp / (5.0 + float(l) * 4.0) + vec2(TIME * (0.6 + float(l)), 0.0);
		float h = hash21(floor(p));
		stars += step(star_density, h) * (0.5 + 0.5 * sin(TIME * 3.0 + h * 50.0)) * smoothstep(0.5, 0.0, length(fract(p) - 0.5));
	}
	rgb = mix(rgb, sky + vec3(stars), k * (0.4 + 0.6 * N.z));
}
#include "res://game/fx/worm_fragment.gdshaderinc"
