shader_type canvas_item;
// Worm material preset: gummy and see-through, with the swallowed food glowing as it travels. See worm_common.gdshaderinc.
#include "res://game/fx/worm_common.gdshaderinc"
uniform vec3 jelly_color : source_color = vec3(1.0, 0.5, 0.75);
uniform float clarity = 0.25;
void preset(inout vec3 rgb, inout float a, vec4 m, vec3 N, vec2 uv, vec2 sp) {
	a *= 1.0 - clarity * (1.0 - pow(1.0 - N.z, 2.0));
	rgb += jelly_color * data.g * 1.3;
	vec3 L = normalize(light_dir);
	rgb += vec3(pow(max(reflect(-L, N).z, 0.0), 12.0)) * 0.5;
}
#include "res://game/fx/worm_fragment.gdshaderinc"
