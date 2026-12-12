#!/usr/bin/env bash
# Slim Godot 4.7.2 Android template for Worm Clash: 2D only, GL Compatibility, no physics/nav/XR/networking.
set -euo pipefail
cd "$(dirname "$0")/godot"
ARCH="$1"
export ANDROID_HOME=$HOME/Android/Sdk
export PATH=$HOME/.local/bin:$PATH
scons platform=android arch="$ARCH" target=template_release production=yes optimize=size_extra lto=full \
  disable_3d=yes disable_physics_2d=yes disable_physics_3d=yes disable_navigation_2d=yes disable_navigation_3d=yes \
  disable_xr=yes disable_advanced_gui=yes vulkan=no use_volk=no angle=no brotli=no minizip=no \
  modules_enabled_by_default=no module_gdscript_enabled=yes module_freetype_enabled=yes module_text_server_fb_enabled=yes \
  module_ogg_enabled=yes module_vorbis_enabled=yes module_webp_enabled=yes module_svg_enabled=yes \
  -j10 "${@:2}"
