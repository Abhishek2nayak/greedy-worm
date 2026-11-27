shader_type canvas_item;
// Renderer v2 worm body (Phase 1 base; the material presets of docs/ARCHITECTURE.md §6 build on this).
// Vertex COLOR is data, not tint: r = place along the body (0 head .. 1 tail), g = gulp swell, b = worm seed,
// a = fade. The head quad sends r = 0, g = 0.

varying vec4 data;

void vertex() {
	data = COLOR;
}

void fragment() {
	vec4 t = texture(TEXTURE, UV);
	// A gulp passing through brightens the stretched skin a little.
	vec3 rgb = t.rgb * (1.0 + data.g * 0.18);
	COLOR = vec4(rgb, t.a * data.a);
}
