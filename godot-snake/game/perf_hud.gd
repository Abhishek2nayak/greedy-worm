class_name PerfHud
extends Label
## Phase 0 on-device profiler: fps, CPU per frame (sim / render / whole frame), draw calls, worms drawn and memory.
## Turned on from the pause menu (PERF STATS) or by GREEDY_PERF. In bench mode it also logs a summary line every
## two seconds, read from logcat with `adb logcat -s godot`.

const REFRESH := 0.5

var sim_us := 0
var render_us := 0
var native_us := 0
var pellets_us := 0
var hud_us := 0
var worms := 0
var renderer := ""
var _acc := 0.0
var _frames := 0
var _sum_frame := 0.0
var _sum_sim := 0
var _sum_render := 0
var _worst := 0.0
var _last_ticks := 0
var _log_acc := 0.0
var _sum_cpu := 0.0
var _log := {"cpu": 0.0, "frames": 0, "frame": 0.0, "worst": 0.0, "sim": 0, "render": 0, "native": 0, "draws": 0, "worms": 0, "pellets": 0, "hud": 0, "gpu": 0.0, "rcpu": 0.0}
var logging := false


func _init() -> void:
	add_theme_font_size_override("font_size", 22)
	add_theme_color_override("font_color", Color(0.75, 1.0, 0.7))
	add_theme_color_override("font_outline_color", Color.BLACK)
	add_theme_constant_override("outline_size", 6)
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	position = Vector2(12, 150)


## Call once per frame after rendering.
func sample() -> void:
	var now := Time.get_ticks_usec()
	var frame_ms := (now - _last_ticks) / 1000.0 if _last_ticks > 0 else 0.0
	_last_ticks = now
	_frames += 1
	_sum_frame += frame_ms
	_sum_sim += sim_us
	_sum_render += render_us
	var cpu := Performance.get_monitor(Performance.TIME_PROCESS) * 1000.0
	_sum_cpu += cpu
	_worst = maxf(_worst, frame_ms)
	var dt := frame_ms / 1000.0
	_acc += dt
	if logging:
		_log_acc += dt
		_log.frames += 1
		_log.frame += frame_ms
		_log.cpu += cpu
		_log.worst = maxf(_log.worst, frame_ms)
		_log.sim += sim_us
		_log.render += render_us
		_log.native += native_us
		_log.draws += int(Performance.get_monitor(Performance.RENDER_TOTAL_DRAW_CALLS_IN_FRAME))
		_log.worms += worms
		_log.pellets += pellets_us
		_log.hud += hud_us
		var vp := get_viewport().get_viewport_rid()
		_log.gpu += RenderingServer.viewport_get_measured_render_time_gpu(vp)
		_log.rcpu += RenderingServer.viewport_get_measured_render_time_cpu(vp)
		if _log_acc >= 2.0:
			_flush_log()
	if visible and _acc >= REFRESH:
		var n := maxi(_frames, 1)
		text = "%s  %d fps\nframe %.1f ms (worst %.1f)  cpu %.1f\nsim %.2f  render %.2f ms\ndraw calls %d  worms %d\nvram %d MB  objs %d" % [
			renderer, Engine.get_frames_per_second(), _sum_frame / n, _worst, _sum_cpu / n, _sum_sim / 1000.0 / n,
			_sum_render / 1000.0 / n, int(Performance.get_monitor(Performance.RENDER_TOTAL_DRAW_CALLS_IN_FRAME)), worms,
			int(Performance.get_monitor(Performance.RENDER_VIDEO_MEM_USED) / 1048576.0),
			int(Performance.get_monitor(Performance.RENDER_TOTAL_OBJECTS_IN_FRAME))]
		_acc = 0.0
		_frames = 0
		_sum_frame = 0.0
		_sum_cpu = 0.0
		_sum_sim = 0
		_sum_render = 0
		_worst = 0.0


func _flush_log() -> void:
	var n := maxi(int(_log.frames), 1)
	print("PERF %s fps=%.1f frame=%.2fms worst=%.1fms cpu=%.2fms sim=%.2fms render=%.2fms native=%.2fms pellets=%.2fms hud=%.2fms gpu=%.2fms rs_cpu=%.2fms draws=%d worms=%d" % [
		renderer, n / _log_acc, _log.frame / n, _log.worst, _log.cpu / n, _log.sim / 1000.0 / n, _log.render / 1000.0 / n,
		_log.native / 1000.0 / n, _log.pellets / 1000.0 / n, _log.hud / 1000.0 / n, _log.gpu / n, _log.rcpu / n,
		_log.draws / n, _log.worms / n])
	_log_acc = 0.0
	for k in _log:
		_log[k] = 0.0 if k in ["cpu", "frame", "worst", "gpu", "rcpu"] else 0
