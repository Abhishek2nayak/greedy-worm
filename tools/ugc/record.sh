#!/usr/bin/env bash
# Records one staged ad round to video. Usage:
#   tools/ugc/record.sh <scene> [look_id] [out_dir]
# scene: growth | hunt | coil | creatures | king. Output: <out_dir>/<scene>_<look>.mp4 (9:16, 1080x1920, 60 fps)
# plus <scene>_<look>.json with timestamps of kills / perks / catches for editing, and whether the take is clean.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
SCENE="${1:-hunt}"; LOOK="${2:-101}"; OUT="${3:-$ROOT/work/ugc/raw}"
GODOT="${GODOT_BIN:-$HOME/tools/godot/Godot_v4.7.2-stable_linux.x86_64}"
RES="${RES:-1080x1920}"
mkdir -p "$OUT"
# Temporary settings override for this run only (the project caps the window at 960x540).
OVR="$ROOT/godot-snake/override.cfg"
trap 'rm -f "$OVR"' EXIT
W="${RES%x*}"; H="${RES#*x}"
printf '[display]\n\nwindow/size/window_width_override=%s\nwindow/size/window_height_override=%s\nwindow/size/viewport_width=%s\nwindow/size/viewport_height=1080\n' "$W" "$H" "$(( 1080 * W / H ))" > "$OVR"
NAME="${SCENE}_${LOOK}"
AVI="$OUT/$NAME.avi"
XDG_DATA_HOME="$ROOT/work/ugc/.userdata" RES="$RES" SCENE="$SCENE" LOOK="$LOOK" EVENTS="$OUT/$NAME.json" "$GODOT" --path "$ROOT/godot-snake" \
  --resolution "$RES" --write-movie "$AVI" --fixed-fps 60 \
  -s res://../tools/ugc/director.gd 2>&1 | grep -E "EVENT|ERROR|SCRIPT|TAKE" || true
ffmpeg -y -loglevel error -i "$AVI" -c:v libx264 -preset slow -crf 17 -pix_fmt yuv420p -c:a aac -b:a 192k "$OUT/$NAME.mp4"
rm -f "$AVI"
echo "saved $OUT/$NAME.mp4"
# The player is steered round other worms (director.gd _safe_aim); if it still touched one, the clip breaks the game's
# rules on camera (a worm sliding over a worm), so don't use it: record again (each run is a new random round).
if python3 -c "import json,sys; sys.exit(0 if json.load(open('$OUT/$NAME.json')).get('overlap_frames',0) == 0 else 1)"; then
  echo "CLEAN take"
else
  echo "WARNING: the player touched another worm in this take. Record it again."
fi
