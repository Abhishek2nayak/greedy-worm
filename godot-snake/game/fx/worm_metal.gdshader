shader_type canvas_item;
// Worm material preset: chrome / gold / steel on the mask's G channel (whole body without a mask). See worm_common.gdshaderinc.
#include "res://game/fx/worm_common.gdshaderinc"
uniform float metal = 1.0;
uniform vec3 metal_tint = vec3(1.0);
void preset(inout vec3 rgb, inout float a, vec4 m, vec3 N, vec2 uv, vec2 sp) {
	float k = (has_mask > 0.5 ? m.g : 1.0) * metal;
	// A procedural environment band: bright sky above, dark ground below, read by the surface direction.
	float env = smoothstep(-0.2, 0.9, N.y * 0.8 + N.z * 0.5 - N.x * 0.3);
	vec3 refl = rgb * metal_tint * (0.55 + 1.15 * env);
	vec3 L = normalize(light_dir);
	float spec = pow(max(reflect(-L, N).z, 0.0), 60.0) * 1.4;
	float glint = exp(-pow((fract(uv.x * 0.5 - TIME * 0.6) - 0.5) * 18.0, 2.0)) * 0.9;
	rgb = mix(rgb, refl + vec3(spec + glint * N.z), k);
}
#include "res://game/fx/worm_fragment.gdshaderinc"
