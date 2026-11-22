#pragma once
#include <godot_cpp/classes/ref_counted.hpp>
#include <godot_cpp/classes/image.hpp>
#include <godot_cpp/variant/packed_float32_array.hpp>
#include <godot_cpp/variant/packed_int32_array.hpp>
#include <godot_cpp/variant/packed_string_array.hpp>
#include <memory>
#include "sim.h"

namespace godot {

// The Kotlin game rules (worm::Arena) behind a small Godot API. Getters hand back packed arrays so the renderer
// reads a whole round's state in a handful of calls.
class WormSim : public RefCounted {
	GDCLASS(WormSim, RefCounted)

protected:
	static void _bind_methods();

public:
	int ping(int v) { return v * 2; }

	// Skin Studio recolouring (paint/Recolor.kt): an image's main hue in degrees, and a luminance-keeping hue turn.
	static float dominant_hue(const Ref<Image> &image);
	static Ref<Image> hue_rotate(const Ref<Image> &image, float degrees);

	void start(const String &name, int look_id, int mode, int aura, int64_t seed, bool warmup, float custom_snout);
	void step(float dt, bool hold_player);
	void set_player_input(float aim, bool has_aim, bool sprint);
	void give_perk(int perk, float seconds);
	void revive_player();
	void debug_skip(float seconds);
	void debug_resize(float factor);

	// Round state.
	float clock() const;
	float play_time() const;
	float time_left() const;
	bool over() const;
	bool won() const;
	int mode() const;
	int boss_id() const;
	int boss_kills() const;
	int mega_flask() const;
	String killer_name() const;
	bool lost_to_zone() const;
	bool lost_to_red() const;
	int place_at_death() const;
	int player_rank() const;
	int survivors() const;
	int snake_count() const;
	PackedInt32Array ranking() const;
	// [x, y, r, next_x, next_y, next_r, shrinking, phase_left, stage, closed]
	PackedFloat32Array zone() const;
	// [phase, x, y, r, left]
	PackedFloat32Array red_zone() const;

	// One worm. [alive, hx, hy, heading, aim, mass, girth, radius, length, sprint_glow, alive_for, guard, shield_left,
	//  is_player, aura, kills, coins, morsels, eaten, spent, peak_mass, pulse, look_rev, box_min_x, box_max_x, box_min_y, box_max_y]
	PackedFloat32Array snake_state(int i) const;
	// Body points, x and y interleaved, head first.
	PackedFloat32Array snake_body(int i) const;
	PackedFloat32Array snake_perks(int i) const;
	String snake_name(int i) const;
	// [id, a, b, pattern, band, marks]: a catalog id, or -1 with two ARGB colours for a wild worm.
	PackedInt32Array snake_look(int i) const;
	// Per alive worm: [index, hx, hy, radius, box_min_x, box_max_x, box_min_y, box_max_y]
	PackedFloat32Array alive_boxes() const;

	// Pellets near a rectangle: [x, y, kind, art, worth, born_at, expire_at, wobble] per pellet.
	PackedFloat32Array pellets_in(float left, float top, float right, float bottom) const;
	bool pellet_live(int i) const;
	Vector2 pellet_pos(int i) const;

	// This step's happenings: [beat, who, other, x, y, morsel, art, amount, perk] each; labels separately.
	PackedFloat32Array feed() const;
	PackedStringArray feed_labels() const;

private:
	std::unique_ptr<worm::Arena> arena;
	worm::Snake *at(int i) const;
};

} // namespace godot
