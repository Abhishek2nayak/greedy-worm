// The fragment every preset shares; see worm_common.gdshaderinc.
void fragment() {
	vec4 t = texture(TEXTURE, UV);
	// Derivatives first, in uniform control flow.
	vec3 N = body_normal(UV);
	vec3 rgb = hue_rotate(t.rgb, hue_shift);
	float a = t.a;
	bool edge = shadow_tint.a > 0.01 && rgb.r + rgb.g + rgb.b < 0.45 && a < 0.99;
	edge_tint(rgb, a);
	if (is_head()) {
		// Head art is finished art: fade, dissolve, and a red flash on a hit (COLOR.r).
		rgb = mix(rgb, rgb * vec3(1.7, 0.45, 0.45) + vec3(0.25, 0.0, 0.0), data.r * 0.8);
		COLOR = vec4(rgb, a * dissolve(UV));
	} else if (edge) {
		// The outline stays flat: no lighting or glow on it.
		COLOR = vec4(rgb, a * dissolve(UV));
	} else {
		vec4 m = has_mask > 0.5 ? texture(mask_tex, UV) : vec4(0.0);
		rgb = lit(rgb, N);
		rgb *= 1.0 + data.g * 0.18;
		preset(rgb, a, m, N, UV, FRAGCOORD.xy);
		rgb *= 1.0 + data.r * glow_wave;
		if (stamp_body < 0.5) rgb += vec3(sweep(N, UV, has_mask > 0.5 ? max(m.g, 0.35) : 1.0));
		COLOR = vec4(rgb, a * dissolve(UV));
	}
}
