extends Node
## Autoload "Game": the player's profile, daily challenge, spin, sound and the Android bridge.
## Port of ui/Profile.kt, ui/Daily.kt, ui/SpinRules.kt, audio/Sfx.kt and audio/Music.kt. On Android every value lives
## in the same SharedPreferences ("greedy_profile") the Kotlin game used, so saves and purchases carry over untouched.

const MAX_AD_COINS_PER_DAY := 5
const AD_COIN_REWARD := 50
const FREE_GIFT := 50
const SPIN_REWARDS := [25, 50, 75, 100, 150, 200, 300, 500]
const SAVE_PATH := "user://greedy_profile.cfg"
enum Cue { MUNCH, COIN, MEGA, TAKEDOWN, FALL, TAP, ARRIVE, RED_WARN, RED_ARMED, RED_BLAST, BURN, FEAST10, SHIELD,
	PERK, BONK, JACKPOT, BOSS, ZONE, GULP }
## Sound of each Cue: [file, pitch, gain]. The pitch lets moments that share a recording still sound different. The gain
## evens out the recordings' loudness and keeps effects under the music; only "game over" (FALL) is meant to stand out.
const CUE_FILE := [["sfx_eat.ogg", 1.0, 0.45], ["sfx_coin.ogg", 1.0, 0.4], ["sfx_win.ogg", 1.0, 0.45],
	["sfx_kill.ogg", 1.0, 0.35], ["sfx_gameover.ogg", 1.0, 1.0], ["sfx_click.ogg", 1.0, 1.0], ["sfx_spawn.wav", 1.0, 0.5],
	["sfx_spawn.wav", 0.7, 0.4], ["sfx_powerup.ogg", 0.75, 0.12], ["sfx_kill.ogg", 0.55, 0.35], ["sfx_demon.ogg", 1.25, 0.35],
	["sfx_win.ogg", 1.25, 0.4], ["sfx_sparkle.ogg", 0.8, 0.35], ["sfx_sparkle.ogg", 1.0, 0.4], ["sfx_coin.ogg", 0.75, 0.35],
	["sfx_win.ogg", 1.1, 0.4], ["sfx_demon.ogg", 0.85, 0.3], ["sfx_spawn.wav", 0.55, 0.4], ["sfx_eat.ogg", 0.75, 0.25]]
## Music loudness per track, so both tracks sound equally loud.
const MUSIC_VOLUME := {"home": 0.35, "game": 0.8}
const MUNCH_GAP_MS := 670

var android: Object = null
var _cfg := ConfigFile.new()
var _cues: Array[AudioStream] = []
var _players: Array[AudioStreamPlayer] = []
var _next_player := 0
var _munch_until := 0
var _music := AudioStreamPlayer.new()
var _music_track := ""
var _duck: Tween

## Set by the mode sheet / results for the next round.
var power_play := false


func _ready() -> void:
	if Engine.has_singleton("WormAndroid"):
		android = Engine.get_singleton("WormAndroid")
	else:
		var path: String = OS.get_environment("GREEDY_WORM_SAVE")
		_cfg.load(path if path != "" else SAVE_PATH)
	for f in CUE_FILE:
		_cues.append(load("res://assets/audio/" + f[0]))
	for i in 8:
		var p := AudioStreamPlayer.new()
		add_child(p)
		_players.append(p)
	add_child(_music)
	bench = OS.get_environment("GREEDY_BENCH") != "" or FileAccess.file_exists("user://bench.txt")
	if bench:
		print("BENCH user dir: ", OS.get_user_data_dir())
	# Test hook: a file user://coins.txt holding a number adds that many coins once, then is deleted.
	# Push it with `adb shell run-as <pkg> sh -c 'echo 100000 > files/coins.txt'` (only a debuggable app allows run-as, so players can't use it).
	if FileAccess.file_exists("user://coins.txt"):
		var add := FileAccess.get_file_as_string("user://coins.txt").strip_edges().to_int()
		DirAccess.remove_absolute(OS.get_user_data_dir().path_join("coins.txt"))
		if add > 0:
			coins += add
			print("TEST coins +", add, " -> ", coins)
	# Test hook: GREEDY_SHOT=path.png[,seconds] saves a frame and quits.
	var shot := OS.get_environment("GREEDY_SHOT")
	if shot != "":
		var parts := shot.split(",")
		var wait := float(parts[1]) if parts.size() > 1 else 6.0
		get_tree().create_timer(wait).timeout.connect(func() -> void:
			get_viewport().get_texture().get_image().save_png(parts[0])
			get_tree().quit())


# --- Storage (SharedPreferences keys) -------------------------------------------------------------------------

func get_int(key: String, def := 0) -> int:
	return android.getInt(key, def) if android else int(_cfg.get_value("p", key, def))


func set_int(key: String, v: int) -> void:
	if android:
		android.putInt(key, v)
	else:
		_cfg.set_value("p", key, v)
		_save()


func get_bool(key: String, def := false) -> bool:
	return android.getBool(key, def) if android else bool(_cfg.get_value("p", key, def))


func set_bool(key: String, v: bool) -> void:
	if android:
		android.putBool(key, v)
	else:
		_cfg.set_value("p", key, v)
		_save()


func get_str(key: String, def := "") -> String:
	return android.getString(key, def) if android else str(_cfg.get_value("p", key, def))


func set_str(key: String, v: String) -> void:
	if android:
		android.putString(key, v)
	else:
		_cfg.set_value("p", key, v)
		_save()


func has_key(key: String) -> bool:
	return android.has(key) if android else _cfg.has_section_key("p", key)


func get_set(key: String) -> PackedStringArray:
	if android:
		return android.getStringSet(key)
	return PackedStringArray(_cfg.get_value("p", key, []))


func _save() -> void:
	var path: String = OS.get_environment("GREEDY_WORM_SAVE")
	_cfg.save(path if path != "" else SAVE_PATH)


# --- Profile ---------------------------------------------------------------------------------------------------

var nickname: String:
	get: return get_str("nickname", "")
	set(v): set_str("nickname", v.strip_edges().substr(0, 16))

var coins: int:
	get: return get_int("coins", 0)
	set(v): set_int("coins", maxi(0, v))

## The skin the player wears, by name from res://skins/.
var skin_v2: String:
	get: return Look.by_id(look_id).skin_name


## The colour the player picked for a code skin (its default until they pick one).
func skin_color(s: SkinDef) -> Color:
	return Color.html(get_str("color_" + s.name, s.color.to_html(false)))


func set_skin_color(skin_name: String, c: Color) -> void:
	set_str("color_" + skin_name, c.to_html(false))


## The skin new players wear: the free skin with the lowest id (skin.yaml `free: true`), else the first built one.
static func default_skin_id() -> int:
	var best := -1
	for sk: SkinDef in SkinLibrary.all():
		if sk.data.get("free", false) and (best < 0 or sk.id < best):
			best = sk.id
	if best < 0 and not SkinLibrary.all().is_empty():
		best = SkinLibrary.all()[0].id
	return best

var perf_hud: bool:
	get: return get_bool("dbg_perf", false) or OS.get_environment("GREEDY_PERF") != ""
	set(v): set_bool("dbg_perf", v)

## Bench mode (GREEDY_BENCH, or a file user://bench.txt on a phone): splash goes straight into a round with a
## shielded, grown, self-steering player, logs PERF lines for the old and the new renderer, then quits.
var bench := false

var sound_on: bool:
	get: return get_bool("sound", true)
	set(v): set_bool("sound", v)

var music_on: bool:
	get: return get_bool("music", sound_on)
	set(v):
		set_bool("music", v)
		if v:
			play_music(_music_track)
		else:
			_music.stop()

var mode: int:
	get: return get_int("mode", 0)
	set(v): set_int("mode", v)

var no_ads: bool:
	get: return get_bool("no_ads", false)

var best_kills: int:
	get: return get_int("best_kills", 0)
	set(v): set_int("best_kills", v)

var has_best_kills: bool:
	get: return has_key("best_kills")

var best_length: int:
	get: return get_int("best_length", 0)
	set(v): set_int("best_length", v)

var takedowns: int:
	get: return get_int("takedowns", 0)
	set(v): set_int("takedowns", v)

var rounds: int:
	get: return get_int("rounds", 0)
	set(v): set_int("rounds", v)

var xp: int:
	get: return get_int("xp", 0)


func display_name() -> String:
	var n := nickname
	return n if n != "" else "Player"


func _owned() -> Array:
	var out := []
	for part in get_str("owned_looks", "").split(","):
		if part.is_valid_int():
			out.append(int(part))
	return out


func owns(look: Look) -> bool:
	return look.price == 0 or _owned().has(look.id)


func buy(look: Look) -> bool:
	if owns(look):
		return true
	if coins < look.price:
		return false
	coins -= look.price
	var list := _owned()
	list.append(look.id)
	set_str("owned_looks", ",".join(list.map(func(i): return str(i))))
	Analytics.event("skin_bought", {"skin": look.skin_name if look.skin_name != "" else str(look.id), "price": look.price})
	return true


var look_id: int:
	get:
		# Old saves may hold a retired look or the old Studio worm: they fall back to the default free skin.
		var look := Look.by_id(get_int("look", -1))
		return look.id if look.skin_name != "" and owns(look) else default_skin_id()
	set(v): set_int("look", v)


var floor_key: String:
	get:
		# Test hook: GREEDY_FLOOR=<key> forces a floor (e.g. LAVA without buying it).
		var forced := OS.get_environment("GREEDY_FLOOR")
		# Phone test hook: a debuggable build reads user://floor.txt (pushed with adb run-as) the same way.
		if forced == "" and OS.is_debug_build() and FileAccess.file_exists("user://floor.txt"):
			forced = FileAccess.get_file_as_string("user://floor.txt").strip_edges()
		if forced != "" and FloorPainter.FLOORS.has(forced):
			return forced
		var k := get_str("arena_background", "CLASSIC")
		return k if FloorPainter.FLOORS.has(k) and owns_floor(k) else "CLASSIC"


## The accessory the player wears ("" = none).
var accessory: String:
	get:
		var id := get_str("accessory", "")
		return id if not Accessories.by_id(id).is_empty() and owns_accessory(id) else ""


func owns_accessory(id: String) -> bool:
	return id == "" or int(Accessories.by_id(id).get("price", 1)) == 0 or get_bool("owns_acc_" + id, false)


func equip_accessory(id: String) -> bool:
	if not owns_accessory(id):
		var price := int(Accessories.by_id(id).get("price", 0))
		if coins < price:
			return false
		coins -= price
		set_bool("owns_acc_" + id, true)
	set_str("accessory", id)
	return true


func owns_floor(k: String) -> bool:
	var f: Array = FloorPainter.FLOORS.get(k, [])
	if f.is_empty():
		return false
	return f[2] == 0 or get_bool("owns_bg_" + k, false) or (k == "CIRCUIT" and get_bool("owns_circuit", false))


func equip_floor(k: String) -> bool:
	if not owns_floor(k):
		var price: int = FloorPainter.FLOORS[k][2]
		if coins < price:
			return false
		coins -= price
		set_bool("owns_bg_" + k, true)
	set_str("arena_background", k)
	return true


func add_xp(amount: int) -> void:
	set_int("xp", maxi(0, xp + amount))


static func xp_to_next(level: int) -> int:
	return 1000 + (level - 1) * 250


## [level, xp inside the level]
func level_and_rest() -> Array:
	var lv := 1
	var left := xp
	while left >= xp_to_next(lv):
		left -= xp_to_next(lv)
		lv += 1
	return [lv, left]


static func round_xp(length: int, kills: int) -> int:
	return length / 10 + kills * 100 + 50


static func today() -> String:
	return Time.get_date_string_from_system()


static func day_stamp(offset_days := 0) -> int:
	var t := Time.get_unix_time_from_system() + offset_days * 86400
	var d := Time.get_datetime_dict_from_unix_time(int(t + Time.get_time_zone_from_system().bias * 60))
	return d.year * 10000 + d.month * 100 + d.day


var can_claim_gift: bool:
	get: return get_str("gift_date", "") != today()


func claim_gift() -> bool:
	if not can_claim_gift:
		return false
	set_str("gift_date", today())
	coins += FREE_GIFT
	return true


var can_spin: bool:
	get: return day_stamp() > get_int("spin_day", 0)

var spin_pending: bool:
	get: return get_bool("spin_pending", false)

var last_spin_index: int:
	get: return clampi(get_int("spin_index", 0), 0, 7)


## Credits and records the spin before its animation; returns the slot index or -1.
func claim_spin() -> int:
	if not can_spin or spin_pending:
		return -1
	var index := randi() % SPIN_REWARDS.size()
	set_int("spin_day", day_stamp())
	set_int("spin_index", index)
	set_bool("spin_pending", true)
	coins += SPIN_REWARDS[index]
	return index


func acknowledge_spin() -> void:
	set_bool("spin_pending", false)


func next_spin_seconds() -> int:
	var now := Time.get_datetime_dict_from_system()
	return maxi(0, 86400 - (now.hour * 3600 + now.minute * 60 + now.second))


var ad_coins_watched_today: int:
	get: return get_int("ad_coin_count", 0) if get_str("ad_coin_date", "") == today() else 0

var can_watch_ad_for_coins: bool:
	get: return ad_coins_watched_today < MAX_AD_COINS_PER_DAY


func record_ad_coin_watch() -> void:
	var count := ad_coins_watched_today
	set_str("ad_coin_date", today())
	set_int("ad_coin_count", count + 1)


# --- Daily challenge (ui/Daily.kt) -----------------------------------------------------------------------------

enum DailyKind { LENGTH, TAKEDOWNS, ROUNDS, COINS, TIME_RUSH_TOP, ZONE_TOP, BOSS }
const DAILY_BASE := 100
const DAILY_STREAK_BONUS := 20
const DAILY_STREAK_CAP := 5


func _daily_roll() -> void:
	var d := day_stamp()
	if get_int("daily_date", 0) == d:
		return
	var rng := RandomNumberGenerator.new()
	rng.seed = d * 31 + 7
	var kind := rng.randi() % 7
	var target := 1
	match kind:
		DailyKind.LENGTH: target = [3000, 5000, 10000][rng.randi() % 3]
		DailyKind.TAKEDOWNS: target = [3, 5, 8][rng.randi() % 3]
		DailyKind.ROUNDS: target = [3, 5][rng.randi() % 2]
		DailyKind.COINS: target = [20, 40][rng.randi() % 2]
		DailyKind.TIME_RUSH_TOP, DailyKind.ZONE_TOP: target = [10, 20][rng.randi() % 2]
	set_int("daily_date", d)
	set_int("daily_kind", kind)
	set_int("daily_target", target)
	set_int("daily_progress", 0)
	set_bool("daily_done", false)


func daily_task() -> Array:
	_daily_roll()
	return [get_int("daily_kind", 0), get_int("daily_target", 1)]


func daily_progress() -> int:
	_daily_roll()
	return get_int("daily_progress", 0)


func daily_done() -> bool:
	_daily_roll()
	return get_bool("daily_done", false)


func daily_streak() -> int:
	var last := get_int("daily_last_done", 0)
	return get_int("daily_streak", 0) if last == day_stamp() or last == day_stamp(-1) else 0


func daily_reward() -> int:
	return DAILY_BASE + mini(DAILY_STREAK_CAP, daily_streak()) * DAILY_STREAK_BONUS


func daily_goal(task: Array) -> int:
	return 1 if task[0] == DailyKind.TIME_RUSH_TOP or task[0] == DailyKind.ZONE_TOP else task[1]


static func daily_text(task: Array) -> String:
	var t: int = task[1]
	match task[0]:
		DailyKind.LENGTH: return "Reach %s length" % Score.indian(t)
		DailyKind.TAKEDOWNS: return "Take down %d worms" % t
		DailyKind.ROUNDS: return "Play %d rounds" % t
		DailyKind.COINS: return "Collect %d coins" % t
		DailyKind.TIME_RUSH_TOP: return "Finish Time Rush in the top %d" % t
		DailyKind.ZONE_TOP: return "Place top %d in Zone Royale" % t
		_: return "Take down a boss"


## Counts a finished round (RunSummary dictionary) toward today's challenge; the coins earned if it completed it.
func daily_record(s: Dictionary) -> int:
	_daily_roll()
	if get_bool("daily_done", false):
		return 0
	var task := daily_task()
	var before := get_int("daily_progress", 0)
	var now := before
	match task[0]:
		DailyKind.LENGTH: now = maxi(before, Score.of(float(s.length)))
		DailyKind.TAKEDOWNS: now = before + s.takedowns
		DailyKind.ROUNDS: now = before + 1
		DailyKind.COINS: now = before + s.coins
		DailyKind.TIME_RUSH_TOP: now = 1 if s.mode == Arena.Mode.TIME_RUSH and s.finished and s.rank <= task[1] else before
		DailyKind.ZONE_TOP: now = 1 if s.mode == Arena.Mode.ZONE_ROYALE and s.rank <= task[1] else before
		DailyKind.BOSS: now = before + s.bosses
	set_int("daily_progress", now)
	if now < daily_goal(task):
		return 0
	var pay := daily_reward()
	var streak := get_int("daily_streak", 0) + 1 if get_int("daily_last_done", 0) == day_stamp(-1) else 1
	set_bool("daily_done", true)
	set_int("daily_streak", streak)
	set_int("daily_last_done", day_stamp())
	return pay


# --- Sound -----------------------------------------------------------------------------------------------------

func play(cue: int, volume := 1.0) -> void:
	if not sound_on or DisplayServer.get_name() == "headless":
		return
	var p := _players[_next_player]
	_next_player = (_next_player + 1) % _players.size()
	p.stream = _cues[cue]
	p.pitch_scale = CUE_FILE[cue][1]
	p.volume_db = linear_to_db(maxf(volume * CUE_FILE[cue][2], 0.001))
	p.play()


func munch(volume: float) -> void:
	var now := Time.get_ticks_msec()
	if now < _munch_until:
		return
	_munch_until = now + MUNCH_GAP_MS
	play(Cue.MUNCH, volume)


func click() -> void:
	play(Cue.TAP, 0.6)


## Starts a looping track ("home" or "game") unless music is off.
func play_music(track: String) -> void:
	_music_track = track
	if track == "" or not music_on or DisplayServer.get_name() == "headless":
		_music.stop()
		return
	var path := "res://assets/audio/music_%s.ogg" % track
	if _music.playing and _music.stream and _music.stream.resource_path == path:
		return
	var s := load(path) as AudioStreamOggVorbis
	s.loop = true
	_music.stream = s
	if _duck:
		_duck.kill()
	_music.volume_db = linear_to_db(MUSIC_VOLUME[track])
	_music.play()


## Dips the music for a moment so a voice is heard clearly, then brings it back.
func duck_music(seconds: float) -> void:
	if not sound_on or not _music.playing:
		return
	var full := linear_to_db(MUSIC_VOLUME[_music_track])
	if _duck:
		_duck.kill()
	_duck = create_tween()
	_duck.tween_property(_music, "volume_db", full - 12.0, 0.08)
	_duck.tween_interval(seconds)
	_duck.tween_property(_music, "volume_db", full, 0.5)


func pause_music(paused: bool) -> void:
	_music.stream_paused = paused


# --- Android services ------------------------------------------------------------------------------------------

var ad_busy := false


func ad_ready(kind: String) -> bool:
	return android != null and android.adReady(kind)


## Shows a rewarded ("revive", "power", "coins") or break ad; true when the reward was earned.
func watch_ad(kind: String) -> bool:
	if android == null or ad_busy:
		return false
	ad_busy = true
	android.requestAd(kind)
	while android.getAdResult() == 0:
		await get_tree().create_timer(0.15).timeout
	ad_busy = false
	Analytics.event("ad_watched", {"kind": kind, "rewarded": android.getAdResult() > 0})
	return android.getAdResult() > 0


## +AD_COIN_REWARD coins for a rewarded ad, up to MAX_AD_COINS_PER_DAY a day; true when the coins were paid.
## On Android the plugin pays them natively (so they count even if the game is paused); callers must not add them
## again. Desktop builds pay straight away, so the flow can be tested without ads.
func watch_coin_ad() -> bool:
	if not can_watch_ad_for_coins:
		return false
	if android == null:
		record_ad_coin_watch()
		coins += AD_COIN_REWARD
		return true
	if not ad_ready("coins"):
		return false
	return await watch_ad("coins")


func round_break() -> void:
	if android != null and not no_ads:
		await watch_ad("break")


func haptic() -> void:
	Input.vibrate_handheld(60)
