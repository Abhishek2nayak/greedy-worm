class_name Analytics
extends RefCounted
## Game events for Firebase Analytics (roadmap phase 0). On Android they go through the WormAndroid plugin
## (Analytics.kt), which drops them silently when Firebase is not set up (no google-services.json in the build). On
## desktop nothing is sent; debug builds print them when GREEDY_ANALYTICS is set.
##
## Event names and parameter keys: lowercase letters, digits and _, at most 40 characters (Firebase rules).
## Values: numbers or short strings (at most 100 characters). Never send names, ids or anything personal.

static var _print := OS.is_debug_build() and OS.get_environment("GREEDY_ANALYTICS") != ""


static func event(name: String, params := {}) -> void:
	var clean := {}
	for k in params:
		var v: Variant = params[k]
		if v is bool:
			v = 1 if v else 0
		elif not (v is int or v is float):
			v = str(v).left(100)
		clean[str(k).left(40)] = v
	if _print:
		print("analytics ", name, " ", clean)
	# The plugin ships in the same APK as this script, so logEvent always exists there (a JNI singleton's methods do not
	# show up in has_method, so it is not checked).
	if Game.android != null:
		Game.android.logEvent(name.left(40), JSON.stringify(clean))


## Readable name of a round mode for the reports.
static func mode_name(mode: int) -> String:
	match mode:
		Arena.Mode.CLASSIC: return "classic"
		Arena.Mode.TIME_RUSH: return "time_rush"
		Arena.Mode.ZONE_ROYALE: return "zone_royale"
	return "mode_%d" % mode
