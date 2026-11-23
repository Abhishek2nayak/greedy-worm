class_name HomeDaily
extends HomePopup
## Today's challenge: the task, a progress bar, the coin reward and the streak, with a PLAY button until it is done.
## Port of showDaily/openDaily in HomeActivity.kt and the dailySheet in activity_home.xml. `play` asks Home to open
## the mode picker.

signal play


func _init() -> void:
	super("DAILY", "ribbon_pink", 460.0)
	var task := Game.daily_task()
	var goal := Game.daily_goal(task)
	var done := Game.daily_done()
	var shown := goal if done else mini(Game.daily_progress(), goal)

	var text := _sticker(_task_text(task, Game.daily_progress()), 20.0, 2.0)
	text.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	text.custom_minimum_size.x = 400.0 * UI.dp()
	body.add_child(text)

	body.add_child(UI.spacer(14.0))
	var bar := HomeBar.new("bar_xp", 22.0)
	bar.progress = float(shown) / maxf(goal, 1)
	bar.font_sp = 12.0
	bar.text = "DONE ✓" if done else "%s / %s" % [Score.indian(shown), Score.indian(goal)]
	body.add_child(bar)

	body.add_child(UI.spacer(14.0))
	var row := UI.hbox(6.0)
	row.alignment = BoxContainer.ALIGNMENT_CENTER
	row.add_child(_icon("coin", 34.0))
	var reward := _sticker("+%d" % Game.daily_reward(), 26.0, 3.0)
	reward.label_settings.font_color = UI.SUN
	row.add_child(reward)
	row.add_child(UI.spacer(0.0, 16.0))
	row.add_child(_icon("icon_streak", 30.0))
	row.add_child(_sticker("%d-day streak" % Game.daily_streak(), 16.0, 3.0))
	body.add_child(row)

	if not done:
		body.add_child(UI.spacer(18.0))
		var go := DButton.new("btn_green", "PLAY", 26.0, 62.0, 220.0)
		go.shadow_color = UI.INK
		go.shadow_dy = 3.0
		go.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
		go.pressed.connect(func() -> void:
			close()
			play.emit())
		body.add_child(go)


## Heavy cream text with the hard ink drop of the Kotlin StickerText style.
static func _sticker(s: String, sp: float, dy: float) -> Label:
	var l := UI.label(s, sp, UI.TEXT_MAIN, true)
	UI.shadow(l, UI.INK, dy, 1.0)
	return l


static func _icon(res: String, dp: float) -> TextureRect:
	var t := TextureRect.new()
	t.texture = load("res://assets/res/%s.png" % res if res == "coin" else "res://assets/res/%s.webp" % res)
	t.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	t.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	t.custom_minimum_size = Vector2.ONE * dp * UI.dp()
	t.mouse_filter = Control.MOUSE_FILTER_IGNORE
	return t


## The task as the Kotlin daily_* strings word it, with progress where it counts.
static func _task_text(task: Array, progress: int) -> String:
	var t: int = task[1]
	match task[0]:
		Game.DailyKind.LENGTH: return "Reach %s length in a round (%s)" % [Score.indian(t), Score.indian(progress)]
		Game.DailyKind.TAKEDOWNS: return "Take down %d worms (%d/%d)" % [t, mini(progress, t), t]
		Game.DailyKind.ROUNDS: return "Play %d rounds (%d/%d)" % [t, mini(progress, t), t]
		Game.DailyKind.COINS: return "Collect %d coins in rounds (%d/%d)" % [t, mini(progress, t), t]
		Game.DailyKind.TIME_RUSH_TOP: return "Finish top %d in Time Rush" % t
		Game.DailyKind.ZONE_TOP: return "Finish top %d in Zone Royale" % t
		_: return "Take down a BOSS worm in Classic"
