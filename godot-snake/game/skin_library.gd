class_name SkinLibrary
extends RefCounted
## Universal Skin Engine, runtime side (docs/ARCHITECTURE.md §4). Every skin is data built by tools/skin_build.py into
## res://skins/<name>/ (body.png, face.png, skin.json); res://skins/index.json lists them. No skin has code: the
## native renderer draws any skin from its strip, its face atlas and the slot table below.

## Face layer slots, in the order of WormSim's FaceSlot enum. "extra_*" layers go to EXTRA (the first one only).
const SLOTS := ["base", "mouth_closed", "mouth_open", "eyes_open", "pupils", "eyes_closed", "eyes_happy",
	"eyes_angry", "eyes_wide", "eyes_x", "extra"]
## Share of bots that wear a real skin. All of them: placeholder art only shows if no skin is built at all.
const BOT_SHARE := 100


## Material presets (docs/ARCHITECTURE.md §6): one shader each over game/fx/worm_common.gdshaderinc.
const PRESETS := ["standard", "metal", "lava", "ice", "neon", "cosmic", "jelly"]

static var _skins: Array[SkinDef] = []
static var _standard: ShaderMaterial
static var _loaded := false
## Share of bots wearing a code skin (in a random palette colour); the rest wear PNG skins.
const BOT_CODE_SHARE := 50
## Bots wear an effect skin (skin.yaml fx:) only about 1 time in this many.
const FX_BOT_ODDS := 15
## Art skins the bots of one round share (prepare_round): plain ones and effect ones.
const ROUND_PLAIN := 4
const ROUND_FX := 1
## Code worms are a chain of overlapping glossy balls (Worms Zone: one disc every ~0.22 body widths).
const CODE_STAMP := [1.0, 0.32, 1.0, 1.0, -1.0, 0.0]
static var _palette := PackedColorArray()
static var _code_face: Texture2D
static var _code_rects := PackedFloat32Array()
static var _code_material: ShaderMaterial
static var _variants := {}
static var _heads := {}


static func all() -> Array[SkinDef]:
	if not _loaded:
		_loaded = true
		var index := _json("res://skins/index.json")
		for n in index.get("skins", []):
			var s: SkinDef = _load(str(n))
			if s:
				_skins.append(s)
		_load_code_skins()
	return _skins


## A skin by name. Code skins come back in the colour the player picked for them (Game.skin_color).
static func by_name(n: String) -> SkinDef:
	for s in all():
		if s.name == n:
			return code_variant(s, Game.skin_color(s)) if s.code else s
	return null


## The colours a code skin can wear (the Skins screen palette; bots pick from it too).
static func palette() -> PackedColorArray:
	all()
	return _palette


static func _load_code_skins() -> void:
	var d := _json("res://skins/code_skins.json")
	for c in d.get("palette", []):
		_palette.append(Color.html(str(c)))
	var entries: Array = d.get("skins", [])
	if entries.is_empty():
		return
	var face: Array = WormSim.make_code_face()
	_code_face = ImageTexture.create_from_image(face[0])
	_code_rects = face[1]
	# Plain look: the body takes no world lighting or shine sweep, so it matches the head disc exactly.
	_code_material = make_material("standard", {"light_strength": 0.0, "spec_strength": 0.0, "shine_strength": 0.0,
		"stamp_body": 1.0, "glow_wave": 0.0}, null, "code")
	for e: Dictionary in entries:
		var s := SkinDef.new()
		s.code = true
		s.data = e.duplicate()
		s.data["palette"] = {"primary": str(e.get("color", "#ffffff"))}
		s.id = int(e.get("id", 0))
		s.name = str(e.get("name", ""))
		s.title = str(e.get("title", s.name))
		s.rarity = str(e.get("rarity", "common"))
		s.category = str(e.get("category", "worm"))
		s.price = int(e.get("price", 0))
		s.bot_eligible = bool(e.get("bot_eligible", true))
		s.color = Color.html(str(e.get("color", "#ffffff")))
		_fill_code(s, s.color)
		_skins.append(s)


## The same code skin in another colour, built once per colour and cached (strip + head ≈ 0.2 MB).
static func code_variant(base: SkinDef, c: Color) -> SkinDef:
	if not base.code or c.is_equal_approx(base.color):
		return base
	var key := base.name + c.to_html(false)
	if not _variants.has(key):
		var v := SkinDef.new()
		v.code = true
		v.data = base.data
		v.id = base.id
		v.name = base.name
		v.title = base.title
		v.rarity = base.rarity
		v.price = base.price
		v.bot_eligible = base.bot_eligible
		v.color = c
		_fill_code(v, c)
		_variants[key] = v
	return _variants[key]


static func _fill_code(s: SkinDef, c: Color) -> void:
	var hex := c.to_html(false)
	# Every code skin shares one look, so a colour's strip and head are shared between them too.
	if not _heads.has(hex):
		_heads[hex] = [ImageTexture.create_from_image(WormSim.make_code_ball(c)),
			ImageTexture.create_from_image(WormSim.make_code_head(c))]
	s.body = _heads[hex][0]
	s.head = _heads[hex][1]
	s.face = _code_face
	s.rects = _code_rects
	s.atlas_scale = 0.5
	s.strip_widths = 4.0
	s.stamp = PackedFloat32Array(CODE_STAMP)
	s.glow = c
	s.material = _code_material


## Builds every palette colour up front (a few ms each), so no bot's first appearance hitches a round.
static func prewarm_code() -> void:
	for s in all():
		if s.code and s.bot_eligible:
			for c in _palette:
				code_variant(s, c)


## The skin a bot wears, picked from its index and look revision so it stays the same for one life; null = placeholder
## (only when no skin is built).
static func for_bot(i: int, rev: int) -> SkinDef:
	var pool: Array[SkinDef] = []
	for s in all():
		if s.bot_eligible:
			pool.append(s)
	if pool.is_empty():
		return null
	var h := absi(hash(i * 7919 + rev * 104729))
	if h % 100 >= BOT_SHARE:
		return null
	var code := pool.filter(func(s: SkinDef) -> bool: return s.code)
	var art := pool.filter(func(s: SkinDef) -> bool: return not s.code and (_round_art.is_empty() or _round_art.has(s)))
	var use_code := not code.is_empty() and (art.is_empty() or (h / 100) % 100 < BOT_CODE_SHARE)
	var from: Array = code if use_code else art
	var s: SkinDef = from[(h / 10000) % from.size()]
	# Effect skins are rare on bots (about 1 in FX_BOT_ODDS), so a glowing worm still means someone paid.
	if not s.data.get("fx", {}).is_empty() and (h / 1000) % FX_BOT_ODDS != 0:
		var plain := from.filter(func(x: SkinDef) -> bool: return x.data.get("fx", {}).is_empty())
		if not plain.is_empty():
			s = plain[(h / 10000) % plain.size()]
	if s.code and not _palette.is_empty():
		return code_variant(s, _palette[(h / 7) % _palette.size()])
	return s


static func _json(path: String) -> Dictionary:
	if not FileAccess.file_exists(path):
		return {}
	var parsed: Variant = JSON.parse_string(FileAccess.get_file_as_string(path))
	return parsed if parsed is Dictionary else {}


static func _load(n: String) -> SkinDef:
	var dir := "res://skins/%s/" % n
	var d := _json(dir + "skin.json")
	if d.is_empty():
		push_warning("skin %s: no skin.json" % n)
		return null
	var s := SkinDef.new()
	s.data = d
	s.id = int(d.get("id", 0))
	s.name = n
	s.title = str(d.get("title", n))
	s.rarity = str(d.get("rarity", "common"))
	s.category = str(d.get("category", "snake"))
	s.price = int(d.get("price", 0))
	s.bot_eligible = bool(d.get("bot_eligible", true))
	s.strip_widths = float(d.get("strip_widths", 4.0))
	s.fringe = float(d.get("fringe", 0.0))
	var st: Dictionary = d.get("stamp", {})
	if not st.is_empty() and ResourceLoader.exists(dir + str(st.get("atlas", ""))):
		s.stamp = PackedFloat32Array([float(st.get("cells", 1)), float(st.get("stride", 0.5)), float(st.get("len", 1.0)),
			float(st.get("across", 1.0)), float(st.get("tail", -1))])
		for k in st.get("pattern", [0]):
			s.stamp.append(float(k))
		# Scale skins (SKIN_STANDARD §3d): tail end width and head size, after a -1 marker.
		if st.has("taper") or st.has("head") or st.has("breath"):
			s.stamp.append_array(PackedFloat32Array([-1.0, float(st.get("taper", 0.5)), float(st.get("head", 1.1)),
				float(st.get("breath", 0.02))]))
	var pal: Dictionary = d.get("palette", {})
	s.glow = Color.html(str(pal.get("glow", pal.get("primary", "#ffffff"))))
	s.dir = dir
	s.card_file = str(d.get("card", ""))
	if not ResourceLoader.exists(dir + _body_file(s)) or not ResourceLoader.exists(dir + "face.png"):
		push_warning("skin %s: textures missing" % n)
		return null
	# Textures load on first use (load_textures), so startup costs only this JSON.
	s._ready_tex = false
	s.rects.resize(SLOTS.size() * 6)
	var face: Dictionary = d.get("face", {})
	for key in face:
		var slot := SLOTS.find("extra" if str(key).begins_with("extra_") else str(key))
		if slot < 0:
			continue
		var r: Array = face[key]
		for k in 6:
			s.rects[slot * 6 + k] = float(r[k])
	return s


static func _body_file(s: SkinDef) -> String:
	return str(s.data["stamp"]["atlas"]) if not s.stamp.is_empty() else "body.png"


## Loads a PNG skin's textures and builds its material (SkinDef calls this on first use).
static func load_textures(s: SkinDef) -> void:
	var d := s.data
	s.body = load(s.dir + _body_file(s))
	s.face = load(s.dir + "face.png")
	var mask_file := str(d.get("stamp", {}).get("mask", "")) if not s.stamp.is_empty() else str(d.get("mask", ""))
	s.mask = load(s.dir + mask_file) if mask_file != "" else null
	var m := make_material(str(d.get("material", "standard")), d.get("material_params", {}), s.mask, s.name)
	m.set_shader_parameter("fringe", s.fringe)
	if not s.stamp.is_empty():
		m.set_shader_parameter("stamp_body", 1.0)
	m.set_shader_parameter("shadow_tint", shadow_tint(d, not s.stamp.is_empty()))
	s.material = m
	if s.body == null or s.face == null:
		push_error("skin %s: textures failed to load" % s.name)


## The dark edge tint (SKIN_STANDARD §7c): skin.json "shadow" is "#rrggbb" or {color, strength}; strength 0 turns it
## off. Stamped skins without one get the primary colour, much darker; strip skins get none.
static func shadow_tint(d: Dictionary, stamped: bool) -> Color:
	var sh: Variant = d.get("shadow", null)
	var strength := 0.85
	var col: Color
	if sh is Dictionary:
		strength = float(sh.get("strength", strength))
		sh = sh.get("color", null)
	if sh is String and str(sh).begins_with("#"):
		col = Color.html(sh)
	elif stamped:
		var pal: Dictionary = d.get("palette", {})
		col = Color.html(str(pal.get("primary", "#404040"))).darkened(0.72)
	else:
		return Color(0, 0, 0, 0)
	col.a = strength
	return col


## A preset material with a skin's parameters. Unknown presets fall back to standard; unknown parameter names are
## reported, since skin.yaml may only use what the preset declares.
static func make_material(preset: String, params: Dictionary, mask: Texture2D, who := "") -> ShaderMaterial:
	if not PRESETS.has(preset):
		push_warning("skin %s: unknown material '%s', using standard" % [who, preset])
		preset = "standard"
	var m := ShaderMaterial.new()
	m.shader = load("res://game/fx/worm_%s.gdshader" % preset)
	var known := {}
	for u in m.shader.get_shader_uniform_list():
		known[u.name] = true
	for k in params:
		if not known.has(k):
			push_warning("skin %s: material '%s' has no parameter '%s'" % [who, preset, k])
			continue
		var v: Variant = params[k]
		if v is String and str(v).begins_with("#"):
			v = Color.html(v)
		elif v is Array and v.size() == 3:
			v = Vector3(v[0], v[1], v[2])
		m.set_shader_parameter(k, v)
	if mask:
		m.set_shader_parameter("mask_tex", mask)
		m.set_shader_parameter("has_mask", 1.0)
	return m


## The plain material, for placeholder worms.
static func standard_material() -> ShaderMaterial:
	if _standard == null:
		_standard = make_material("standard", {}, null)
	return _standard


## Every material a round can use, so the renderer can compile them before play starts: the skins in memory (after
## prepare_round: the player's skin and the round's bot skins) plus the code-worm and plain materials.
static func all_materials() -> Array[ShaderMaterial]:
	var out: Array[ShaderMaterial] = [standard_material()]
	for s in all():
		if (s.code or s.loaded()) and s.material and not out.has(s.material):
			out.append(s.material)
	return out


## Art skins bots may wear in this round's scene; empty = every bot-eligible art skin (before prepare_round).
static var _round_art: Array[SkinDef] = []


## Called as a round's scene starts (no other worm is on screen then). Picks the few art skins the bots wear this time
## (ROUND_PLAIN plain + ROUND_FX effect skins), loads them and the player's skin now so nothing loads mid-round, and
## releases every other art skin's textures. Memory then stays about the same however many skins exist.
static func prepare_round(player_skin: String) -> void:
	var plain: Array[SkinDef] = []
	var fx: Array[SkinDef] = []
	for s in all():
		if not s.code and s.bot_eligible:
			(plain if s.data.get("fx", {}).is_empty() else fx).append(s)
	plain.shuffle()
	fx.shuffle()
	_round_art.assign(plain.slice(0, ROUND_PLAIN) + fx.slice(0, ROUND_FX))
	for s in all():
		if s.code:
			continue
		if s.name == player_skin or _round_art.has(s):
			s.load_now()
		else:
			s.release()
	if OS.is_debug_build() and OS.get_environment("GREEDY_SKINLOG") != "":
		print("round skins: player ", player_skin, ", bots ", _round_art.map(func(x: SkinDef) -> String: return x.name),
			", in memory ", all().filter(func(x: SkinDef) -> bool: return not x.code and x.loaded()).map(func(x: SkinDef) -> String: return x.name))
