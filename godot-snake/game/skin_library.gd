class_name SkinLibrary
extends RefCounted
## Universal Skin Engine, runtime side (docs/ARCHITECTURE.md §4). Every skin is data built by tools/skin_build.py into
## res://skins/<name>/ (body.png, face.png, skin.json); res://skins/index.json lists them. No skin has code: the
## native renderer draws any skin from its strip, its face atlas and the slot table below.

## Face layer slots, in the order of WormSim's FaceSlot enum. "extra_*" layers go to EXTRA (the first one only).
const SLOTS := ["base", "mouth_closed", "mouth_open", "eyes_open", "pupils", "eyes_closed", "eyes_happy",
	"eyes_angry", "eyes_wide", "eyes_x", "extra"]
## Share of bots that wear a real skin (the rest keep placeholder colours until there are enough skins).
const BOT_SHARE := 35


## Material presets (docs/ARCHITECTURE.md §6): one shader each over game/fx/worm_common.gdshaderinc.
const PRESETS := ["standard", "metal", "lava", "ice", "neon", "cosmic", "jelly"]

static var _skins: Array[SkinDef] = []
static var _standard: ShaderMaterial
static var _loaded := false


static func all() -> Array[SkinDef]:
	if not _loaded:
		_loaded = true
		var index := _json("res://skins/index.json")
		for n in index.get("skins", []):
			var s: SkinDef = _load(str(n))
			if s:
				_skins.append(s)
	return _skins


static func by_name(n: String) -> SkinDef:
	for s in all():
		if s.name == n:
			return s
	return null


## The skin a bot wears, picked from its index and look revision so it stays the same for one life; null = placeholder.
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
	return pool[(h / 100) % pool.size()]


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
	s.price = int(d.get("price", 0))
	s.bot_eligible = bool(d.get("bot_eligible", true))
	s.strip_widths = float(d.get("strip_widths", 4.0))
	var pal: Dictionary = d.get("palette", {})
	s.glow = Color.html(str(pal.get("glow", pal.get("primary", "#ffffff"))))
	s.body = load(dir + "body.png")
	s.face = load(dir + "face.png")
	if str(d.get("card", "")) != "":
		s.card = load(dir + str(d["card"]))
	s.rects.resize(SLOTS.size() * 6)
	var face: Dictionary = d.get("face", {})
	for key in face:
		var slot := SLOTS.find("extra" if str(key).begins_with("extra_") else str(key))
		if slot < 0:
			continue
		var r: Array = face[key]
		for k in 6:
			s.rects[slot * 6 + k] = float(r[k])
	if str(d.get("mask", "")) != "":
		s.mask = load(dir + str(d["mask"]))
	s.material = make_material(str(d.get("material", "standard")), d.get("material_params", {}), s.mask, s.name)
	if s.body == null or s.face == null:
		push_warning("skin %s: textures missing" % n)
		return null
	return s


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


## Every material a round can use, so the renderer can compile them before play starts.
static func all_materials() -> Array[ShaderMaterial]:
	var out: Array[ShaderMaterial] = [standard_material()]
	for s in all():
		out.append(s.material)
	return out
