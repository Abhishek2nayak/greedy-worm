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
