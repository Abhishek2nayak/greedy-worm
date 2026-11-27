// The fragment every preset shares; see worm_common.gdshaderinc.
void fragment() {
	vec4 t = texture(TEXTURE, UV);
	// Derivatives first, in uniform control flow.
	vec3 N = body_normal(UV);
	vec3 rgb = hue_rotate(t.rgb, hue_shift);
	float a = t.a;
	if (is_head()) {
		// Head art is finished art: only fade and dissolve.
		COLOR = vec4(rgb, a * dissolve(UV));
	} else {
		vec4 m = has_mask > 0.5 ? texture(mask_tex, UV) : vec4(0.0);
		rgb = lit(rgb, N);
		rgb *= 1.0 + data.g * 0.18;
		preset(rgb, a, m, N, UV, FRAGCOORD.xy);
		rgb += vec3(sweep(N, UV, has_mask > 0.5 ? max(m.g, 0.35) : 1.0));
		COLOR = vec4(rgb, a * dissolve(UV));
	}
}
