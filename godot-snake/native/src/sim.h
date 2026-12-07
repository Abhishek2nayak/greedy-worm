// The game rules, ported line for line from the Kotlin sim package (Tune, Snake, Pilot, Pantry, BodyIndex, Feed,
// Zone, RedZone, Arena). Plain C++ with no Godot types, so it stays a faithful copy of the Kotlin and is easy to test.
#pragma once
#include <cmath>
#include <cstdint>
#include <string>
#include <vector>
#include <algorithm>

namespace worm {

constexpr float PI_F = 3.1415927f;
constexpr float TAU_F = 6.2831855f;

namespace tune {
constexpr float STEP = 1.0f / 60.0f;
constexpr float ARENA_RADIUS = 15000.0f;
constexpr float CENTER = ARENA_RADIUS;
constexpr float ARENA_SIZE = ARENA_RADIUS * 2.0f;
constexpr float BASE_RADIUS = 17.0f;
constexpr float MAX_GIRTH = 8.0f;
constexpr int MIN_SEGMENTS = 8;
constexpr int MAX_SEGMENTS = 320;
constexpr int TRAIL_CAPACITY = 2048;
constexpr float CRUISE_SPEED = 215.0f;
constexpr float SPRINT_SPEED = 470.0f;
constexpr float SPRINT_MIN_MASS = 30.0f;
constexpr float TURN_BASE = 5.4f;
constexpr float HIT_FACTOR = 0.9f;
constexpr float SNOUT = 0.3f;
constexpr float EAT_REACH = 2.5f;
// v15: food worth at least this (or anything eaten under x5/x10) counts as a big bite and shows a swallow bulge.
constexpr float BIG_BITE = 8.0f;
constexpr float BOT_EAT_REACH = 1.6f;
constexpr float SPAWN_GUARD = 2.5f;
constexpr float DROP_SHARE = 0.7f;
constexpr float DROP_LIFE_MIN = 30.0f;
constexpr float DROP_LIFE_SPREAD = 15.0f;
constexpr float PELLET_GROW_IN = 0.5f;
constexpr float PELLET_EDIBLE_AFTER = 0.35f;
// Ambient food on the map (was 32200, then 22000; cut to 13500 in v15 so big worms don't snowball).
constexpr int FOOD_TARGET = 13500;
constexpr int COIN_TARGET = 400;
constexpr int FLASK_TARGET = 290;
constexpr int TREAT_TARGET = 200;
constexpr int CLUSTER_MIN = 2;
constexpr int CLUSTER_SPREAD = 3;
constexpr float CLUSTER_RADIUS = 150.0f;
constexpr float CLUSTER_CLEARANCE = 700.0f;
constexpr int CLUSTERS_PER_STEP = 16;
constexpr int BOTS_LOW = 150;
constexpr int BOTS_HIGH = 170;
constexpr float BOT_RESPAWN_MIN = 2.0f;
constexpr float BOT_RESPAWN_SPREAD = 4.0f;
constexpr float CROWD_REROLL = 30.0f;
constexpr int CHASERS_MAX = 2;
constexpr float CHASE_GRACE = 20.0f;
constexpr float PLAYER_ROOM = 900.0f;
constexpr float SPAWN_OUT_OF_SIGHT = 1800.0f;
constexpr float FOOD_OUT_OF_SIGHT = 750.0f;
constexpr int BOX_EVERY = 5;
constexpr float BOT_DROP_SEEK = 600.0f;   // v15 bots 25% less sharp (was 800)
constexpr float BOT_LOOT_SEEK = 300.0f;   // was 400
constexpr float BOT_FOOD_SEEK = 4.5f;     // was 6
constexpr float GLUTTON_SEEK = 1.5f;
constexpr float PERK_SEEK = 2.0f;
constexpr float BOT_RECHECK = 0.5f;
constexpr float BOT_WANDER_SPAN = 0.9f;
constexpr float BOT_WANDER_ARRIVE = 60.0f;
constexpr float BOT_WANDER_REST = 60.0f;
constexpr float BOT_WANDER_REST_SPREAD = 30.0f;
constexpr float BOT_PUSH = 70.0f;
constexpr float BOT_RIM_MARGIN = 150.0f;
constexpr float BOT_RIM_PUSH = 30.0f;
constexpr float BOT_FOCUS_RANGE = 1125.0f; // was 1500
constexpr int BOT_CADENCE = 4;
constexpr int BOT_ALWAYS_ALERT = 5;
constexpr float BOT_SPRINT_MASS = 300.0f;
constexpr float BOT_SPRINT_NEAR_MASS = 2000.0f;
constexpr float BOT_SPRINT_CUT = 0.3f;
constexpr float SHARP_SHARE = 0.22f;      // was 0.3
constexpr float SHARP_LOOKAHEAD = 0.34f;  // was 0.45
constexpr float SHARP_PUSH = 120.0f;
constexpr float SHARP_SEEK = 1.5f;
constexpr float SHARP_CUT_MASS = 150.0f;
constexpr float HUNT_CLOSE = 500.0f;
constexpr float HUNT_LEAD = 150.0f;
constexpr float HUNT_LEAD_SCALE = 0.22f;  // was 0.3
constexpr float HUNT_LEAD_MAX = 450.0f;   // was 600
constexpr float HUNT_RECRUIT_EVERY = 1.0f;
constexpr float CORPSE_CALL = 1000.0f;
constexpr int CORPSE_CALLED = 3;
constexpr float REVENGE_RANGE = 1500.0f;
constexpr float REVENGE_SECONDS = 10.0f;
constexpr int REVENGE_EXTRA = 1;
constexpr float MEGA_FLASK_EVERY = 120.0f;
constexpr float MEGA_FLASK_NEAR = 1200.0f;
constexpr float MEGA_FLASK_FAR = 2500.0f;
constexpr int REVIVE_COST = 300;
constexpr float REVIVE_KEEP = 0.4f;
constexpr float RANK_REFRESH = 0.5f;
constexpr float MAGNET_PULL_RANGE = 6.0f;
constexpr float MAGNET_PULL_SPEED = 420.0f;
constexpr float MAGNET_REACH = 1.8f;
constexpr float TURBO_FACTOR = 1.35f;
constexpr float AGILITY_FACTOR = 1.6f;
constexpr float TAIL_GROW = 0.55f;
constexpr float TAIL_GROW_MIN = 1.5f;
// v16 treasure creatures: first one this long into a round, then one every EVERY..EVERY+SPREAD seconds,
// at most CREATURES_AT_ONCE roaming (crab and slime bits not counted). Bots within BOT_CREATURE_SEEK give chase.
// Kept rare on purpose: the map already has plenty of food, so a creature should feel like an event.
constexpr float CREATURE_FIRST = 90.0f;
constexpr float CREATURE_EVERY = 150.0f;
constexpr float CREATURE_SPREAD = 60.0f;
constexpr int CREATURES_AT_ONCE = 1;
constexpr float CREATURE_LIFE = 45.0f;
constexpr float CREATURE_FLEE = 650.0f;     // runs from any head this close (plus its own radius)
constexpr float CREATURE_DRAIN = 0.11f;     // stamina lost per second of running
constexpr float CREATURE_REST = 0.2f;       // stamina regained per second of calm
constexpr float BOT_CREATURE_SEEK = 900.0f;
constexpr float CREATURE_DASH = 1.0f;       // seconds of panic dash after each bump
// Food Truck (roadmap 3.4): drives a curvy route for TRUCK_LIFE seconds, dropping food behind it. Never deadly:
// worms pass under it. First one TRUCK_FIRST into a round, then every TRUCK_EVERY..+SPREAD seconds.
constexpr float TRUCK_FIRST = 50.0f;
constexpr float TRUCK_EVERY = 130.0f;
constexpr float TRUCK_SPREAD = 50.0f;
constexpr float TRUCK_LIFE = 28.0f;
constexpr float TRUCK_SPEED = 0.85f;      // share of the cruise speed: a cruising worm keeps up, just
constexpr float TRUCK_DROP_GAP = 0.08f;   // seconds between drops
constexpr float TRUCK_DROP_WORTH = 3.0f;
constexpr float TRUCK_COIN_GAP = 2.0f;    // a coin now and then
constexpr float TRUCK_SPAWN = 1500.0f;    // spawns this far from the player, driving across their area
// v15: bots keep 75% of their old dodging distance.
constexpr float BOT_WITS = 0.75f;

inline float girth(float mass) { return std::min(MAX_GIRTH, 1.0f + 0.022f * std::pow(std::max(mass, 0.0f), 0.59f)); }
inline float slim_girth(float mass) { return std::min(6.5f, 1.0f + 0.85f * std::log(1.0f + mass / 300.0f)); }
inline float segments_for_f(float mass) {
	float v = MIN_SEGMENTS + std::sqrt(std::max(mass, 0.0f)) * 1.45f * slim_girth(mass) / girth(mass);
	return std::clamp(v, (float)MIN_SEGMENTS, (float)MAX_SEGMENTS);
}
inline int segments_for(float mass) { return std::clamp((int)segments_for_f(mass), MIN_SEGMENTS, MAX_SEGMENTS); }
inline float spacing(float radius) { return radius * 0.6f; }
inline float turn_rate(float mass) { return TURN_BASE / (0.7f + 0.3f * slim_girth(mass)); }
inline float sprint_burn(float mass) { return 3.0f + mass * 0.006f; }
} // namespace tune

namespace mathx {
inline float wrap(float a) {
	float r = std::fmod(a, TAU_F);
	if (r > PI_F) r -= TAU_F; else if (r <= -PI_F) r += TAU_F;
	return r;
}
inline float turn_toward(float from, float to, float max_step) {
	float d = wrap(to - from);
	if (d > max_step) return wrap(from + max_step);
	if (d < -max_step) return wrap(from - max_step);
	return wrap(to);
}
inline float heading(float x0, float y0, float x1, float y1) { return std::atan2(y1 - y0, x1 - x0); }
inline float d2(float ax, float ay, float bx, float by) { float dx = ax - bx, dy = ay - by; return dx * dx + dy * dy; }
inline float dist(float ax, float ay, float bx, float by) { return std::sqrt(d2(ax, ay, bx, by)); }
inline float clamp(float v, float lo, float hi) { return v < lo ? lo : (v > hi ? hi : v); }
inline float approach(float cur, float target, float step) { return cur < target ? std::min(target, cur + step) : std::max(target, cur - step); }
inline float ease(float cur, float target, float rate, float dt) { float t = std::min(rate * dt, 1.0f); return cur + (target - cur) * t; }
} // namespace mathx

// Kotlin's Random gives nextFloat() in [0,1) and nextInt(n) in [0,n). Any good generator plays the same.
struct Rng {
	uint64_t s;
	explicit Rng(uint64_t seed = 1) { reseed(seed); }
	void reseed(uint64_t seed) { s = seed ? seed : 0x9E3779B97F4A7C15ull; for (int i = 0; i < 4; i++) next(); }
	uint64_t next() { s ^= s << 13; s ^= s >> 7; s ^= s << 17; return s; }
	float next_float() { return (float)((next() >> 40) * (1.0 / 16777216.0)); }
	int next_int(int n) { return n <= 0 ? 0 : (int)(next() % (uint64_t)n); }
	bool next_bool() { return (next() >> 63) != 0; }
};

enum Perk { MAGNET, FEAST5, TURBO, EAGLE_EYE, RADAR, AGILITY, FEAST10, SHIELD, PERK_COUNT };
extern const float PERK_SECONDS[PERK_COUNT];
int random_perk(Rng &rng);

enum { TREAT_COUNT = 15, TREAT_MYSTERY = 8, TREAT_CHILI_BOMB = 14 };
extern const float TREAT_WORTH[TREAT_COUNT];
extern const int TREAT_PERK[TREAT_COUNT];
extern const float TREAT_PERK_SECONDS[TREAT_COUNT];
extern const int TREAT_COINS[TREAT_COUNT];
int random_treat(Rng &rng);

enum Morsel { FOOD, DROP, COIN, FLASK, TREAT, MORSEL_COUNT };

// Treasure creatures (v16): roam the map, run from worms, and burst into coins and food when caught.
// PIGGY breaks after 3 bumps, SLIME splits into 3 BITs, CRAB (legendary, once a round) needs 3 bumps and hides.
enum CreatureKind { PIGGY, SLIME, SLIME_BIT, CRAB, TRUCK, CREATURE_KINDS };
struct Creature {
	int kind = PIGGY;
	bool alive = false;
	float x = 0, y = 0, px = 0, py = 0; // position now and at the start of the step (for render interpolation)
	float heading = 0, speed = 0;
	float stamina = 1;    // 1 fresh .. 0 worn out: running drains it, calm refills it
	float life = 0;       // seconds left before it escapes
	float scared = 0;     // eased 0..1, for the face
	float hide = 0;       // crab: seconds left shut in its chest
	float hit_cool = 0;   // seconds before it can be bumped again
	float hurt = 0;       // seconds since the last bump shows (face)
	float dash = 0;       // seconds of panic dash left after a bump (faster than a sprinting worm)
	float phase = 0;      // animation clock (hop, waddle)
	float wander_x = 0, wander_y = 0;
	float drop_clock = 0, coin_clock = 0; // truck: seconds to the next drop / coin
	int hits = 0;
	float radius() const;
	int needs() const { return kind == PIGGY || kind == CRAB ? 3 : 1; }
};

// A worm's look as the sim knows it: a catalog id, or a "wild" two-colour worm (id -1).
struct LookRef {
	int id = 0;
	uint32_t a = 0, b = 0;
	int pattern = 0, band = 3, marks = 1;
	float snout = 0.0f;
};
float look_snout(int id);
extern float g_custom_snout;
LookRef look_by_id(int id);
LookRef look_wild(Rng &rng);
extern const int BOSS_LOOKS[5];
std::string nickname(Rng &rng);

class Arena;
class Snake;

class Pilot {
public:
	enum Kind { COMMON, GLUTTON, BULLY };
	explicit Pilot(Rng *rng);
	Kind kind = COMMON;
	bool sharp = false;
	bool hunting = false;
	void roll_personality();
	void respawn();
	void drop(Arena &arena);
	void hunt(Arena &arena, float seconds);
	void ate() { need_target = true; }
	void rush_to(Snake &me, float x, float y) { aim_at(me, x, y, -1); }
	void steer(Arena &arena, Snake &me, float dt);

private:
	Rng *rng;
	float hunt_left = 0;
	float trait[3] = {0, 0, 0};
	float trait_max[3] = {0, 0, 0};
	int trait_cursor = 0;
	bool need_target = true, wandering = false, chasing = false;
	float rest_left = 0, wander_x = tune::CENTER, wander_y = tune::CENTER, sprint_left = 0;
	int goal_pellet = -1;
	int goal_creature = -1;
	float goal_x = 0, goal_y = 0, recheck_left = 0;
	float force_x = 0, force_y = 0;
	bool force_on = false;

	void roll(float a0, float a1, float b0, float b1, float c0, float c1);
	void stop_hunting(Arena &arena);
	bool alert(Arena &arena, Snake &me);
	void aim_at(Snake &me, float x, float y, int pellet);
	void pick_target(Arena &arena, Snake &me);
	bool seek(Arena &arena, Snake &me, float range, int look);
	bool seek_creature(Arena &arena, Snake &me);
	int random_food(Arena &arena);
	void far_side(Snake &me);
	bool move_to_player(Arena &arena, Snake &me);
	void sprint(Arena &arena, Snake &me, float dt);
	bool can_sprint(Arena &arena, Snake &me);
	void bounce_bodies(Arena &arena, Snake &me);
	void dodge_ahead(Arena &arena, Snake &me);
	void bounce_rim(Arena &arena, Snake &me);
	void flee_red_zone(Arena &arena, Snake &me);
	void avoid_walls(Arena &arena, Snake &me);
	void apply_force(Snake &me, float dt);
};

class Snake {
public:
	Snake(int id, std::string name, LookRef look, bool player);
	int id;
	std::string name;
	LookRef look;
	int look_rev = 0;
	bool is_player;
	bool alive = false;
	float hx = 0, hy = 0, heading = 0, aim = 0;
	bool wants_sprint = false;
	float mass = 0, girth = 1;
	float radius() const { return tune::BASE_RADIUS * girth; }
	float bx[tune::MAX_SEGMENTS];
	float by[tune::MAX_SEGMENTS];
	int length = 0;
	float tail_t = 1;
	float box_min_x = 0, box_max_x = 0, box_min_y = 0, box_max_y = 0;
	float perks[PERK_COUNT];
	float guard = 0;
	bool immortal = false; // recording only (WormSim::debug_director): never dies, no shield bubble
	bool lure = false;     // recording only: bots do not steer round this body
	int kills = 0, coins = 0, morsels = 0;
	float eaten = 0, spent = 0, alive_for = 0, peak_mass = 0;
	float big_bites = 0; // running worth of big bites (specials, x5/x10, big drops): drives the swallow bulge
	Pilot *pilot = nullptr;
	int aura = 0;
	float respawn_in = 0, sprint_glow = 0, pulse = 0;
	float hurt = 0;     // 1 on a hit that didn't kill (red-zone burn, shield bounce), fades out; render only

	~Snake() { delete pilot; }
	bool has(int p) const { return perks[p] > 0.0f; }
	bool guarded() const { return guard > 0.0f || has(SHIELD); }
	float shield_left() const { return std::max(guard, perks[SHIELD]); }
	float nose_x() const { return hx + std::cos(heading) * radius() * tune::SNOUT; }
	float nose_y() const { return hy + std::sin(heading) * radius() * tune::SNOUT; }
	bool sprinting() const { return alive && wants_sprint && mass > tune::SPRINT_MIN_MASS; }
	float speed() const;
	float eat_reach() const;
	void set_look(const LookRef &l) { look = l; look_rev++; }
	void spawn(float x, float y, float dir, float start_mass);
	void revive(float x, float y, float dir, float kept_mass);
	void perish() { alive = false; wants_sprint = false; }
	void push_inside(float limit);
	void bounce_off_walls(const Arena &arena);
	float cut_by(float share); // loses this share of its mass off the tail at once, returns the mass lost
	float advance(float dt);

private:
	float length_f = 0;
	int box_tick = 0;
	std::vector<float> tx, ty;
	int newest = 0, stored = 0;
	void grow_tail(float moved, float dt);
	void rebuild_box();
	void lay_trail();
	void push(float x, float y);
	void rebuild_body();
};

class Pantry {
public:
	explicit Pantry(int capacity = 60000);
	int capacity;
	std::vector<float> x, y, worth, born_at, expire_at, wobble;
	std::vector<float> dir; // heading of food that walks (biome critters); starts at the wobble phase
	std::vector<int> art;
	std::vector<uint8_t> live;
	std::vector<int> kind;
	int size = 0;
	int count(int k) const { return counts[k]; }
	void clear();
	int add(float px, float py, int k, int art_index, float value, float now, float life, float phase);
	void remove(int i);
	void relocate(int i, float nx, float ny);
	void sweep_expired(float now);
	bool edible(int i, float now) const { return live[i] && now - born_at[i] >= tune::PELLET_EDIBLE_AFTER; }
	int col(float v) const { int g = (int)(v / CELL); return g < 0 ? 0 : (g >= cols ? cols - 1 : g); }
	template <typename F> void for_each_near(float cx, float cy, float r, F action) {
		int c0 = col(cx - r), c1 = col(cx + r), r0 = col(cy - r), r1 = col(cy + r);
		for (int row = r0; row <= r1; row++)
			for (int c = c0; c <= c1; c++) {
				int k = first_in[row * cols + c];
				while (k != -1) { int nk = next[k]; action(k); k = nk; }
			}
	}

private:
	static constexpr float CELL = 160.0f;
	int cols;
	std::vector<int> first_in, cell_of, next, prev, free_list, expiring;
	int free_top = 0, expiring_count = 0;
	int counts[MORSEL_COUNT] = {0};
	int cell_index(float px, float py) const { return col(py) * cols + col(px); }
	void link(int i, int c);
	void unlink(int i);
};

class BodyIndex {
public:
	BodyIndex();
	std::vector<float> px, py, pr;
	std::vector<Snake *> owner;
	std::vector<int> part, next;
	float widest = tune::BASE_RADIUS;
	void rebuild(const std::vector<Snake *> &snakes);
	int col(float v) const { int g = (int)(v / CELL); return g < 0 ? 0 : (g >= cols ? cols - 1 : g); }
	template <typename F> void for_each_near(float cx, float cy, float r, F action) {
		int c0 = col(cx - r), c1 = col(cx + r), r0 = col(cy - r), r1 = col(cy + r);
		for (int row = r0; row <= r1; row++)
			for (int c = c0; c <= c1; c++) {
				int k = first_in[row * cols + c];
				while (k != -1) { action(k); k = next[k]; }
			}
	}

private:
	static constexpr float CELL = 128.0f;
	int cols;
	std::vector<int> first_in, touched;
	int touched_count = 0, used = 0;
	void insert(Snake *s, int k, float x, float y, float r);
};

enum Beat { ATE, COIN_BEAT, PERK_BEAT, TREAT_BEAT, PLAYER_KILL, PLAYER_FELL, FELL, MEGA_FLASK, ZONE_SHRINK, RED_WARN, RED_ARMED, RED_BLAST, BOSS_IN, BOSS_DOWN, RED_CUT, CREATURE_IN, CREATURE_HIT, CREATURE_CAUGHT };

struct Happening {
	int beat = 0, who = -1, other = -1;
	float x = 0, y = 0;
	int morsel = 0, art = 0;
	float amount = 0;
	std::string label;
	int perk = -1;
};

class Feed {
public:
	std::vector<Happening> pool;
	int size = 0;
	void clear() { size = 0; }
	Happening &post(int beat, int who);
};

class Zone {
public:
	static const float RADII[8];
	static const float HOLD[7];
	static const float SHRINK[7];
	static constexpr float DRAIN_BASE = 8.0f, DRAIN_SHARE = 0.09f, DEAD_BELOW = 8.0f;
	explicit Zone(Rng *rng) : rng(rng) {}
	float x = tune::CENTER, y = tune::CENTER, r = tune::ARENA_RADIUS;
	float next_x = tune::CENTER, next_y = tune::CENTER, next_r = tune::ARENA_RADIUS;
	bool shrinking = false;
	float phase_left = 0;
	int stage = 0;
	bool closed() const { return stage >= 7; }
	void reset();
	bool step(float dt);
	float outside(float px, float py) const { return std::sqrt(mathx::d2(px, py, x, y)) - r; }

private:
	Rng *rng;
	float from_x = 0, from_y = 0, from_r = 0;
	void plan_next();
};

class RedZone {
public:
	enum Phase { IDLE, WARN, ARMED };
	enum Event { NONE, WARNED, ARMED_EV, BLAST };
	static constexpr float FIRST_AFTER = 35.0f, EVERY_MIN = 60.0f, EVERY_SPREAD = 30.0f, WARN_SECONDS = 3.0f,
		ARMED_SECONDS = 7.0f, R_MIN = 450.0f, R_MAX = 650.0f, R_PER_RADIUS = 8.0f, BAIT_WORTH = 5.0f;
	static constexpr int BAIT_PIECES = 40;
	explicit RedZone(Rng *rng) : rng(rng) {}
	Phase phase = IDLE;
	float x = 0, y = 0, r = 0, left = 0;
	bool showing() const { return phase != IDLE; }
	void reset() { phase = IDLE; left = FIRST_AFTER; }
	bool inside(float px, float py) const { return phase != IDLE && inside_at(px, py); }
	bool inside_at(float px, float py) const { return mathx::d2(px, py, x, y) < r * r; }
	void skip(float s) { left = std::max(0.05f, left - s); }
	Event step(float dt, float px, float py, float player_radius, bool player_alive);

private:
	Rng *rng;
	void place(float px, float py, float player_radius);
};

enum Mode { CLASSIC, TIME_RUSH, ZONE_ROYALE };

class Arena {
public:
	explicit Arena(uint64_t seed);
	~Arena();
	Rng rng;
	std::vector<Snake *> snakes;
	Snake *player = nullptr;
	Pantry pantry;
	BodyIndex bodies;
	Feed feed;
	std::vector<Snake *> ranking;
	float clock = 0;
	int chasers = 0, tick = 0, player_rank = 1;
	std::string killer_name;
	int mega_flask = -1;
	Mode mode = CLASSIC;
	Zone zone;
	RedZone red_zone;
	int boss_id = -1;
	bool lost_to_red = false;
	int boss_kills = 0;
	float play_time = 0;
	bool over = false, won = false, lost_to_zone = false;
	int place_at_death = 0;
	static constexpr int CREATURE_SLOTS = 8;
	Creature creatures[CREATURE_SLOTS];
	void debug_creature(int kind);

	float mode_seconds() const { return mode == TIME_RUSH ? 180.0f : 0.0f; }
	float time_left() const { return std::max(0.0f, mode_seconds() - play_time); }
	float safe_x() const { return mode == ZONE_ROYALE ? zone.x : tune::CENTER; }
	float safe_y() const { return mode == ZONE_ROYALE ? zone.y : tune::CENTER; }
	float safe_r() const { return mode == ZONE_ROYALE ? std::min(zone.r, tune::ARENA_RADIUS) : tune::ARENA_RADIUS; }

	void start(const std::string &name, LookRef look, bool warmup, Mode mode, int aura);
	void step(float dt, bool hold_player = false);
	void debug_skip(float seconds);
	int survivors() const;
	void revive_player();
	Snake *leader() const { return ranking.empty() ? nullptr : ranking[0]; }
	void refresh_ranking();

	static constexpr int FOOD_ART = 20;
	// Biome critters (Wild Garden): per food art slot, how that food moves (CRAWL...), how much more it is worth and
	// how often it is kept when picked (rare ones are mostly re-rolled). Off on plain floors: no extra rng calls.
	enum CritterMove { STILL, CRAWL, HOP, FLUTTER, RUN };
	bool critters_on = false;
	int critter_move[FOOD_ART] = {};
	float critter_worth[FOOD_ART] = {};
	float critter_keep[FOOD_ART] = {};
	std::vector<int> critter_near;
	int food_art();
	void run_critters(float dt);

	// Deadly walls inside the arena (maze maps), set before start: capsules, 5 floats each (ax, ay, bx, by, radius).
	// A worm whose nose touches one dies like at the arena edge; bots, creatures and walking food steer round them and
	// no food, coin or spawn lands inside them.
	std::vector<float> walls;
	bool lost_to_wall = false;
	// Distance from (x, y) to the nearest wall surface (negative inside), with that wall's outward normal.
	float wall_gap(float x, float y, float *nx = nullptr, float *ny = nullptr) const;
	bool in_wall(float x, float y, float room) const { return !walls.empty() && wall_gap(x, y) < room; }
	// Turns `heading` round a wall the point is heading into (looks `room` ahead), at up to `rate` rad/s.
	void wall_steer(float x, float y, float &heading, float room, float rate, float dt) const;
	// Pushes a circle of radius r out of any wall it overlaps.
	void wall_push(float &x, float &y, float r) const;

private:
	int next_id = 0, crowd_target = tune::BOTS_LOW;
	float crowd_clock = 0, rank_clock = 0, expiry_clock = 0, mega_clock = 0, hunt_clock = 0, boss_clock = 0;
	int bosses_seen = 0;
	float creature_clock = 0, crab_at = 0, truck_clock = 0;
	bool crab_seen = false;
	std::vector<Snake *> doomed, doomed_by, spared, called;
	std::vector<int> doomed_at;
	std::vector<float> doomed_ram;

	void drain_outsiders(float dt);
	void run_creatures(float dt);
	void run_truck(Creature &c, float dt);
	int spawn_creature(int kind, float x, float y);
	void creature_bumped(Creature &c, Snake *by);
	void creature_loot(float x, float y, float ring, int coins, int food, float worth);
	void run_red_zone(float dt);
	void run_boss(float dt);
	void check_finish();
	Snake *new_bot();
	void spawn_bot(Snake *s, bool first_wave);
	void safe_spot(float away, float room, float &ox, float &oy);
	bool body_within(Snake *s, float x, float y, float room);
	void find_crashes();
	void pair_head_ons();
	bool keeps(Snake *a, int i, Snake *b, int j);
	void settle_crashes();
	void kill(Snake *s, Snake *by);
	void feed_snake(Snake *s, float dt);
	void consume(Snake *s, int i);
	void burst(float x, float y, float radius, int pieces = BURST_PIECES, float worth = BURST_WORTH);
	void drop_along(const float *bx, const float *by, int length, float r, int from, float total, int max_pieces);
	void recruit_hunters(float dt);
	void revenge(Snake *dead);
	Snake *nearest_bot(float x, float y, float range, bool allow_gluttons, Snake *skip = nullptr);
	void call_to_corpse(Snake *dead);
	void upkeep(float dt, bool hold_player);
	void drop_mega_flask();
	void scatter_cluster(bool ignore_heads);
	bool clear_of_heads(float x, float y);
	void random_inside(float scale, float &x, float &y);
	void place_coin();
	void place_treat();
	int place_flask(int perk, float life, float x = NAN, float y = NAN);
	void respawn_bots(float dt);
	static constexpr int BURST_PIECES = 24;
	static constexpr int DEATH_PIECES_MAX = 240;
	static constexpr int MYSTERY_FOOD = 18, MYSTERY_COINS = 5;
	static constexpr float MYSTERY_WORTH = 4.0f;
	static constexpr float BURST_WORTH = 6.0f, BURST_RIM = 60.0f;
	static constexpr int WARMUP_STEPS = 240;
	static constexpr float BOSS_FIRST = 100.0f, BOSS_EVERY = 160.0f, BOSS_HUNT = 75.0f, BOSS_MIN_MASS = 2500.0f,
		BOSS_FACTOR = 5.0f, BOSS_MAX_MASS = 30000.0f;
	static constexpr int BOSS_COINS = 100;
	// Giant bots in Classic: GIANTS_LOW..HIGH of them alive at a time, mass 30000..80000 (score 3..8 lakh).
	static constexpr int GIANTS_LOW = 4, GIANTS_HIGH = 6;
	static constexpr float GIANT_MIN_MASS = 30000.0f, GIANT_MAX_MASS = 80000.0f;
	int giants_target = GIANTS_LOW;
	int giants_alive() const;
	friend class Pilot;
};

} // namespace worm
