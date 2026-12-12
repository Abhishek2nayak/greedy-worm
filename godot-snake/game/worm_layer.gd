class_name WormLayer
extends Node2D
## Renderer v2 (docs/ARCHITECTURE.md §3). This node is the world: its transform is the camera, so the native code
## builds every worm in world units and nothing is rebuilt just because the camera moved. Children, bottom to top:
## all shadows (one item), all glows (one additive item), then one canvas item per drawn worm in draw order.
## Names, crowns and shield bubbles go on a separate screen-space `tags` node.

const ITEMS := 56
const NAME_MASS := 2000.0

var sim: WormSim
var view: WormView
var shadow := Node2D.new()
var glow := Node2D.new()
var bodies := Node2D.new()
var tags := Node2D.new()
## Ad recording (tools/ugc/director.gd) turns names off; crowns and bubbles stay.
var show_names := true
var pool: Array[Node2D] = []
## Per drawn live worm: [index, hx, hy, heading, radius, lod, item] from the last render.
var info := PackedFloat32Array()
var time := 0.0
var _lead := -1
var _boss := -1
var _dt := 0.0
## The crown sits behind the King's head, opposite the way it moves; eased so a quick turn doesn't flick it.
var _crown_for := -1
var _crown_ang := 0.0
var _look_for: Callable
## Skin name the player wears (play.gd sets it from Game.skin_v2).
var player_skin := "raja_bagh"
## Accessory the player wears ("" = none).
var player_accessory := ""
## Worm index -> the SkinDef it wears (null = placeholder art), for FxPainter.
var skin_for := {}


func _init(s: WormSim, look_for: Callable) -> void:
	sim = s
	_look_for = look_for
	var add := CanvasItemMaterial.new()
	add.blend_mode = CanvasItemMaterial.BLEND_MODE_ADD
	glow.material = add
	add_child(shadow)
	add_child(glow)
	add_child(bodies)
	var rids: Array[RID] = []
	for i in ITEMS:
		var it := Node2D.new()
		# Each drawn worm gets its skin's material from the native renderer, item by item.
		it.use_parent_material = false
		# Strips repeat their texture along the worm. Set on the node: it re-applies its own mode on entering the tree.
		it.texture_repeat = CanvasItem.TEXTURE_REPEAT_ENABLED
		bodies.add_child(it)
		pool.append(it)
		rids.append(it.get_canvas_item())
	# This round's bot skins and the player's skin load now; skins nobody wears leave memory.
	SkinLibrary.prepare_round(Game.skin_v2)
	# Code skins in every palette colour, built now instead of mid-round.
	SkinLibrary.prewarm_code()
	sim.render_setup(rids, shadow.get_canvas_item(), glow.get_canvas_item(), PlaceholderSkins.soft().get_rid(), PlaceholderSkins.shadow().get_rid())
	tags.draw.connect(_draw_tags)
	_prewarm()


## Draws a nearly invisible speck with every material for the first frames, so shaders compile during the countdown
## instead of hitching the first time a skin comes on screen (GLES3 compiles on first use).
func _prewarm() -> void:
	var tex := PlaceholderSkins.soft()
	for m in SkinLibrary.all_materials():
		var n := Node2D.new()
		n.material = m
		n.draw.connect(func() -> void:
			var at := Vector2(view.cx, view.cy) if view else Vector2.ZERO
			n.draw_texture_rect(tex, Rect2(at, Vector2(2, 2)), false, Color(0, 0, 0.25, 0.004)))
		_warm.append(n)
		add_child(n)


var _warm: Array[Node2D] = []
var _frames := 0


## Gives worms whose look changed their skin: the player wears `player_skin`, bots wear skins from the library.
## Placeholder art from a Look's colours is only the fallback when no skin is built.
func _update_skins() -> void:
	for i in sim.skins_needed():
		var st := sim.snake_state(i)
		if st.size() == 0:
			continue
		var rev := int(st[22])
		var skin: SkinDef = null
		if st[13] > 0.5:
			skin = SkinLibrary.by_name(player_skin)
		else:
			skin = SkinLibrary.for_bot(i, rev)
		skin_for[i] = skin
		if skin:
			sim.set_skin(i, skin.body.get_rid(), skin.head.get_rid() if skin.head else RID(), skin.glow, false, rev, skin.strip_widths,
				skin.face.get_rid(), skin.rects, skin.material.get_rid(), skin.fringe, skin.stamp)
			continue
		var look: Look = _look_for.call(i, rev)
		var tex := PlaceholderSkins.for_look(look)
		sim.set_skin(i, tex[0].get_rid(), tex[1].get_rid(), look.colors[0], false, rev, 4.0, RID(), PackedFloat32Array(),
			SkinLibrary.standard_material().get_rid())


func render(v: WormView, alpha: float, lead: int, boss: int, dt: float) -> void:
	view = v
	_lead = lead
	_boss = boss
	time += dt
	_dt = dt
	_update_skins()
	transform = camera(v)
	info = sim.render(v.cx, v.cy, v.scale, v.screen_w, v.screen_h, alpha)
	_frames += 1
	if _frames <= 3:
		for n in _warm:
			n.queue_redraw()
	elif not _warm.is_empty():
		for n in _warm:
			n.queue_free()
		_warm.clear()
	tags.queue_redraw()


## World-to-screen transform for nodes that draw in world units.
static func camera(v: WormView) -> Transform2D:
	return Transform2D(0.0, Vector2(v.scale, v.scale), 0.0, Vector2(v.screen_w * 0.5 - v.cx * v.scale, v.screen_h * 0.5 - v.cy * v.scale))


func clear() -> void:
	info = PackedFloat32Array()
	sim.render(0.0, 0.0, 1.0, 0.0, 0.0, 0.0)
	tags.queue_redraw()


func drawn() -> int:
	return info.size() / 7


func _draw_tags() -> void:
	if view == null:
		return
	for k in info.size() / 7:
		var o := k * 7
		var i := int(info[o])
		var sr := info[o + 4] * view.scale
		if sr < 3.0:
			continue
		var hx := view.sx(info[o + 1])
		var hy := view.sy(info[o + 2])
		var st := sim.snake_state(i)
		if st.size() == 0:
			continue
		if i == 0 and player_accessory != "":
			Accessories.draw(tags, player_accessory, SkinLibrary.by_name(player_skin), Vector2(hx, hy), sr, info[o + 3])
		if st[11] > 0.0 or st[12] > 0.0:
			var perks := sim.snake_perks(i)
			_bubble(hx, hy, sr, st[12], perks[Perk.SHIELD] > 0.0)
		var named := show_names and i != 0 and (i == _lead or st[5] > NAME_MASS or i == _boss) and sr > 5.0
		var tag_size := maxf(22.0, sr * 0.9)
		if named:
			var font := Fonts.medium()
			var y := hy - sr * 2.1
			var label := sim.snake_name(i)
			Fonts.text(tags, font, label, hx, y + 1.0, tag_size, Color(0, 0, 0, 0xAA / 255.0), 0)
			Fonts.text(tags, font, label, hx, y, tag_size, Color(1, 1, 1, 0xE6 / 255.0), 0)
		if i == _lead:
			# Capped so the 160 px crown art never gets blown up past its own size.
			var c := clampf(sr * 1.05, 14.0, 80.0)
			var bob := sin(time * 3.0) * c * 0.1
			# v15: behind the head (on the neck), never in front where it hid the way ahead.
			var h := info[o + 3]
			if _crown_for != i:
				_crown_for = i
				_crown_ang = h
			else:
				_crown_ang = lerp_angle(_crown_ang, h, minf(1.0, _dt * 6.0))
			var back := sr * 1.25 + c * 0.35
			if i == 0 and Accessories.by_id(player_accessory).get("anchor", "") == "head":
				back += sr * 0.9 # clear of the hat
			Art.crown(tags, hx - cos(_crown_ang) * back, hy - sin(_crown_ang) * back + bob, c)


func _bubble(cx: float, cy: float, head_r: float, left: float, shielded: bool) -> void:
	var sr := head_r * 2.1
	var a := minf(1.0, left * 1.5) * (210.0 if shielded else 160.0)
	if shielded and left < 1.5 and sin(time * 22.0) < 0.0:
		a /= 3.0
	var fill := Look.c(0x4FE3FF) if shielded else Look.c(0x80E8FF)
	Art.circle(tags, cx, cy, sr, Color(fill, a / 4.0 / 255.0))
	var ring: Color = Perk.TINT[Perk.SHIELD] if shielded else Look.c(0x9BEBFF)
	tags.draw_arc(Vector2(cx, cy), sr, 0, TAU, 48, Color(ring, a / 255.0), maxf(2.0, sr * (0.1 if shielded else 0.07)))
