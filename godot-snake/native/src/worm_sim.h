#pragma once
#include <godot_cpp/classes/ref_counted.hpp>
#include <godot_cpp/classes/image.hpp>
#include <godot_cpp/variant/packed_float32_array.hpp>
#include <godot_cpp/variant/packed_int32_array.hpp>
#include <godot_cpp/variant/packed_string_array.hpp>
#include <godot_cpp/variant/packed_vector2_array.hpp>
#include <godot_cpp/variant/packed_color_array.hpp>
#include <godot_cpp/variant/typed_array.hpp>
#include <godot_cpp/variant/rid.hpp>
#include <vector>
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
	void debug_director(bool immortal, bool lure);
	void debug_creature(int kind);
	// Biome critters, applied from the next start(): per food art slot a move (0 still, 1 crawl, 2 hop away,
	// 3 flutter, 4 run away), a worth multiplier and a keep chance (rare foods). Empty arrays turn them off.
	void set_critters(const PackedInt32Array &moves, const PackedFloat32Array &worth, const PackedFloat32Array &keep);
	// Deadly walls (maze maps), applied from the next start(): capsules, 5 floats each (ax, ay, bx, by, radius).
	void set_walls(const PackedFloat32Array &walls);
	bool lost_to_wall() const;
	// Bench only: moves up to `count` live bots into a ring round the player so the screen is crowded.
	void debug_gather(int count, float radius);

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
	PackedFloat32Array creatures(float alpha) const;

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

	// --- Renderer v2 (worm_render.cpp) ----------------------------------------------------------------------
	// Pool of canvas items (one per drawn worm, in draw order), the shared shadow / glow items and a soft
	// across-the-strip gradient texture for them.
	void render_setup(const TypedArray<RID> &items, const RID &shadow_item, const RID &glow_item, const RID &soft_tex, const RID &shadow_tex);
	// Skin for worm i; worms whose look changed since are listed by skins_needed(). With a face atlas, `face` holds
	// FACE_SLOTS × [atlas x, y, w, h, canvas x, y] (w = 0: layer missing) on a 512 head canvas; otherwise head_tex
	// is drawn as one quad (placeholder art).
	void set_skin(int i, const RID &body_tex, const RID &head_tex, const Color &glow, bool glow_on, int rev,
			float strip_widths, const RID &face_tex, const PackedFloat32Array &face, const RID &material, float fringe = 0.0f,
			const PackedFloat32Array &stamp = PackedFloat32Array());
	PackedInt32Array skins_needed() const;
	// Real pixels per screen unit for the world (it may render smaller than the screen); drives detail and LOD.
	void set_pixel_scale(float k);
	// Head position interpolated between the last two sim steps.
	Vector2 interp_head(int i, float alpha) const;
	// Builds and submits every visible worm. Returns per drawn live worm:
	// [index, hx, hy, heading, radius, lod, item] (world units, interpolated).
	PackedFloat32Array render(float cx, float cy, float scale, float screen_w, float screen_h, float alpha);
	// Pellets in world units: halos on one canvas item, items on another, one batch per texture.
	void pellet_setup(const TypedArray<RID> &foods, const TypedArray<RID> &flasks, const TypedArray<RID> &treats,
			const RID &coin, const RID &halo, const RID &halo_item, const RID &item_item);
	// Returns how many pellets were drawn.
	int render_pellets(float cx, float cy, float scale, float screen_w, float screen_h);
	// Menus: draws a worm from screen points (head first) with a skin into `item`, its face idling and blinking on
	// `time`. Needs no round. The item must carry a worm material (game/fx/worm_*.gdshader) and repeat textures.
	void render_preview(const RID &item, const PackedVector2Array &pts, float r, const RID &body_tex, float strip_widths,
			const RID &face_tex, const PackedFloat32Array &face, float time, const RID &head_tex = RID(), float fringe = 0.0f,
			const PackedFloat32Array &stamp = PackedFloat32Array());
	// Counters from the last render: [worms, ghosts, vertices, items_used, usec].
	PackedInt32Array render_stats() const;
	// Placeholder skin art until the skin engine lands: a seamless strip and a round head with eyes.
	static Ref<Image> make_strip(const PackedColorArray &colors, int pattern, int band, int width, int height);
	static Ref<Image> make_head(const Color &a, const Color &b, int size);
	// Code skins (src/code_skin.cpp): plain worms in any colour. The face rects carry one extra float, the atlas scale
	// (canvas px -> atlas px). A code worm passes its head disc as head_tex: the face's base layer draws it.
	static Ref<Image> make_code_strip(const PackedColorArray &colors);
	static Ref<Image> make_code_head(const Color &color);
	// One glossy ball for stamped code worms (Worms Zone style: a chain of overlapping discs), 128x128.
	static Ref<Image> make_code_ball(const Color &color);
	static Array make_code_face();

private:
	std::unique_ptr<worm::Arena> arena;
	PackedInt32Array critter_moves;
	PackedFloat32Array critter_worth, critter_keep;
	PackedFloat32Array wall_list;
	worm::Snake *at(int i) const;

public:
	// Face layer slots (SKIN_STANDARD.md §5), matched by name in game/skin_library.gd.
	enum FaceSlot { F_BASE, F_MOUTH_CLOSED, F_MOUTH_OPEN, F_EYES_OPEN, F_PUPILS, F_EYES_CLOSED, F_EYES_HAPPY,
		F_EYES_ANGRY, F_EYES_WIDE, F_EYES_X, F_EXTRA, FACE_SLOTS };
	enum Mood { M_IDLE, M_EAT, M_BOOST, M_DANGER, M_DEAD, MOODS };

private:
	struct SkinRef {
		RID body_tex, head_tex, face_tex, material;
		float strip_widths = 4.0f;
		// Extra strip width past the body edge, as a share of the body width, for spikes / legs / fins drawn into the
		// strip's transparent margin (SKIN_STANDARD §3). Collision and the head keep the body size.
		float fringe = 0.0f;
		bool has_face = false;
		float face[FACE_SLOTS * 6] = {};
		// Atlas pixels per canvas pixel: 1 for built skins, 0.5 for code skins (face rects' optional last float).
		float atlas_scale = 1.0f;
		// Stamped body (SKIN_STANDARD §3b): body_tex is then an atlas of `stamp_cells` plates side by side, each
		// drawn as its own rotated quad along the body, tail first. 0 cells = the bending strip.
		int stamp_cells = 0;
		float stamp_stride = 0.5f;               // spacing between plates, in body widths
		float stamp_len = 1.0f, stamp_across = 1.0f; // plate quad size, in body widths
		int stamp_pattern[16] = {};
		int stamp_plen = 0;
		int stamp_tail = -1;                     // atlas cell for the last part (-1: none)
		float taper_end = 0.5f;                  // tail end width / body width (1: no thinning)
		float head_fit = 1.1f;                   // head disc diameter / body width
		float breath = 0.02f;                    // plate size wave down the chain (worms: 0.04, Worms Zone 0.95..1.03)
	};
	// stamp: [cells, stride, len, across, tail cell (-1 none), pattern..., (-1, tail end width, head size, breath)] (empty = strip).
	static void read_stamp(SkinRef &s, const PackedFloat32Array &a);
	struct Visual {
		std::vector<float> px, py;
		int plen = 0;
		float phx = 0, phy = 0, pheading = 0;
		bool palive = false;
		SkinRef skin;
		Color glow;
		bool glow_on = false;
		int rev = -1;
		float eaten = 0, big_bites = 0, hop = 0, gulp_speed = 0;
		std::vector<float> gulps; // (position in segments, amplitude) pairs
		float seed = 0;
		// Face: mood weights eased so expressions blend, blinks, how long the current mood has shown.
		float weight[MOODS] = {1, 0, 0, 0, 0};
		int mood = M_IDLE;
		float mood_age = 1, eat_left = 0, blink_in = 2, blink_left = 0, clock = 0;
		// Chomp: one per bite, timed from the bite. Bites during a chomp merge into one queued chomp (debounce).
		// chomp = phase 0..1 (-1 = none); hop = squash envelope; mouth = how open; calm = 0 small .. 1 big worm.
		float chomp = -1, mouth = 0, calm = 0;
		bool chomp_queued = false;
		uint32_t rng = 1;
	};
	struct Ghost {
		std::vector<float> x, y;
		float r = 0, heading = 0, age = 1, seed = 0;
		SkinRef skin;
	};
	std::vector<Visual> visuals;
	std::vector<Ghost> ghosts;
	int next_ghost = 0;
	std::vector<RID> items;
	RID shadow_item, glow_item, soft_tex, shadow_tex;
	int stats[5] = {0, 0, 0, 0, 0};
	float pixel_scale = 1.0f;
	std::vector<RID> pellet_foods, pellet_flasks, pellet_treats;
	RID pellet_coin, pellet_halo, pellet_halo_item, pellet_item;
	void pre_step();
	void post_step(float dt);
	void reset_visuals();
	void update_face(Visual &v, worm::Snake *s, bool bit, float dt);
	// Face layers over the head: `w` mood weights, `dead_for` >= 0 for ghosts (X eyes, the extra flies off).
	void draw_face(const RID &item, const SkinRef &skin, Vector2 at, float heading, float aim, float r, const float *w,
			float mood_age, bool blink, float hop, float mouth, float calm, float t, float dead_for, float fade, float seed, int lod, float hurt = 0.0f);
};

} // namespace godot
