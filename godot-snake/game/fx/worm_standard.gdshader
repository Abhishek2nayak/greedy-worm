shader_type canvas_item;
// Worm material preset: glossy cartoon: shared lighting and shine only. See worm_common.gdshaderinc.
#include "res://game/fx/worm_common.gdshaderinc"
void preset(inout vec3 rgb, inout float a, vec4 m, vec3 N, vec2 uv, vec2 sp) {}
#include "res://game/fx/worm_fragment.gdshaderinc"
