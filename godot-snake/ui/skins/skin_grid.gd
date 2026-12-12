class_name SkinGrid
extends GridContainer
## A responsive grid of cards: as many columns as fit `min_cell_dp`, each cell `ratio` times as tall as it is wide,
## so cards keep their proportions on a phone, a wide phone and the desktop window.

var min_cell_dp := 120.0
var ratio := 1.4
var max_columns := 5


func _init(min_cell_dp_ := 120.0, ratio_ := 1.4) -> void:
	min_cell_dp = min_cell_dp_
	ratio = ratio_
	var gap := roundi(12.0 * UI.dp())
	add_theme_constant_override("h_separation", gap)
	add_theme_constant_override("v_separation", gap)
	size_flags_horizontal = Control.SIZE_EXPAND_FILL


func _notification(what: int) -> void:
	if what == NOTIFICATION_RESIZED or what == NOTIFICATION_SORT_CHILDREN:
		_fit()


func _fit() -> void:
	var gap := get_theme_constant("h_separation")
	var cols := clampi(floori((size.x + gap) / (min_cell_dp * UI.dp() + gap)), 2, max_columns)
	if cols != columns:
		columns = cols
	var w := (size.x - gap * (cols - 1)) / cols
	for child in get_children():
		if child is Control:
			child.size_flags_horizontal = Control.SIZE_EXPAND_FILL
			child.custom_minimum_size.y = roundf(w * ratio)


## Replaces the cards shown (they stay alive, only their place in the grid changes).
func show_cards(cards: Array) -> void:
	for child in get_children():
		remove_child(child)
	for c in cards:
		add_child(c)
