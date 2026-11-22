extends SceneTree
## Loads every GDScript in the project so parse errors for all of them show in one run.

func _initialize() -> void:
	var bad := 0
	for path in _walk("res://"):
		var s: Script = load(path)
		if s == null or not s.can_instantiate():
			bad += 1
			printerr("BAD ", path)
	print("checked, bad=", bad)
	quit(bad)


func _walk(dir: String) -> Array:
	var out := []
	for d in DirAccess.get_directories_at(dir):
		if d.begins_with(".") or d == "native" or d == "assets" or d == "bin":
			continue
		out.append_array(_walk(dir.path_join(d)))
	for f in DirAccess.get_files_at(dir):
		if f.ends_with(".gd"):
			out.append(dir.path_join(f))
	return out
