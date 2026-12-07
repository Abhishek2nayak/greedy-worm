class_name SkinDef
extends RefCounted
## One skin as loaded by SkinLibrary from res://skins/<name>/skin.json (written by tools/skin_build.py).

var id := 0
var name := ""
var title := ""
var rarity := "common"
var price := 0
var bot_eligible := true
var glow := Color.WHITE
var strip_widths := 4.0
## Strip margin past the body edge for spikes / legs, as a share of the body width (SKIN_STANDARD §3).
var fringe := 0.0
## Stamped body (SKIN_STANDARD §3b): [cells, stride, len, across, tail cell, pattern...]; `body` is then the plate atlas.
## Empty = the bending strip. Code worms are a chain of balls; premium skins opt in with `body: stamp` in skin.yaml.
var stamp := PackedFloat32Array()
var body: Texture2D
var face: Texture2D
## Shared by every worm wearing this skin: its material preset with the skin's params and mask.
var material: ShaderMaterial
var mask: Texture2D
## Shop / Skins screen picture (any aspect), or null.
var card: Texture2D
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
