class_name SkinDef
extends RefCounted
## One skin as loaded by SkinLibrary from res://skins/<name>/skin.json (written by tools/skin_build.py).

var id := 0
var name := ""
var title := ""
var rarity := "common"
## "snake" or "worm" (skin.json `category`; code skins are plain-ball worms). The Skins screen groups by it.
var category := "snake"
var price := 0
var bot_eligible := true
var glow := Color.WHITE
var strip_widths := 4.0
## Strip margin past the body edge for spikes / legs, as a share of the body width (SKIN_STANDARD §3).
var fringe := 0.0
## Stamped body (SKIN_STANDARD §3b): [cells, stride, len, across, tail cell, pattern...]; `body` is then the plate atlas.
## Empty = the bending strip. Code worms are a chain of balls; premium skins opt in with `body: stamp` in skin.yaml.
var stamp := PackedFloat32Array()
## Textures load on first use and can be released again (SERVER_PLAN step 1): startup reads only skin.json, so memory
## grows with the skins actually worn, not with the size of the catalog. Code skins set these directly.
var body: Texture2D:
	get:
		_ensure()
		return _body
	set(v):
		_body = v
var face: Texture2D:
	get:
		_ensure()
		return _face
	set(v):
		_face = v
## Shared by every worm wearing this skin: its material preset with the skin's params and mask.
var material: ShaderMaterial:
	get:
		_ensure()
		return _material
	set(v):
		_material = v
var mask: Texture2D:
	get:
		_ensure()
		return _mask
	set(v):
		_mask = v
## Shop / Skins screen picture (any aspect), or null. Loaded on first use and kept (it is small).
var card: Texture2D:
	get:
		if _card == null and card_file != "":
			_card = load(dir + card_file)
		return _card
	set(v):
		_card = v
## res://skins/<name>/ for PNG skins; "" for code skins (nothing to load).
var dir := ""
var card_file := ""
var _body: Texture2D
var _face: Texture2D
var _material: ShaderMaterial
var _mask: Texture2D
var _card: Texture2D
var _ready_tex := true
## SkinLibrary.SLOTS.size() × [atlas x, y, w, h, canvas x, y].
var rects := PackedFloat32Array()
var data := {}
## Code skins (res://skins/code_skins.json): drawn by WormSim.make_code_*, one plain colour. `head` is the head disc the
## face's base layer draws (PNG skins have it inside `face` and leave this null); `face` is shared by every code skin.
var code := false
var color := Color.WHITE
var head: Texture2D
## Atlas pixels per head-canvas pixel (0.5 for the shared code-skin face atlas).
var atlas_scale := 1.0


## Loads the textures now (to avoid a hitch at first use).
func load_now() -> void:
	_ensure()


## True when the textures are in memory.
func loaded() -> bool:
	return _ready_tex


## Drops the textures and material; the next use loads them again. Only call it when no worm or preview on screen is
## drawing this skin (SkinLibrary.prepare_round does it as a round's scene starts).
func release() -> void:
	if dir == "" or not _ready_tex:
		return
	_body = null
	_face = null
	_mask = null
	_material = null
	_ready_tex = false


func _ensure() -> void:
	if not _ready_tex:
		_ready_tex = true
		SkinLibrary.load_textures(self)
