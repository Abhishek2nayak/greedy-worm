#include "worm_sim.h"
#include <cmath>
#include <algorithm>
#include <godot_cpp/core/class_db.hpp>

using namespace godot;

static std::string to_std(const String &s) {
	CharString c = s.utf8();
	return std::string(c.get_data(), c.length());
}

static String to_godot(const std::string &s) { return String::utf8(s.c_str(), (int64_t)s.size()); }

worm::Snake *WormSim::at(int i) const {
	if (!arena || i < 0 || i >= (int)arena->snakes.size()) return nullptr;
	return arena->snakes[i];
}

void WormSim::start(const String &name, int look_id, int mode, int aura, int64_t seed, bool warmup, float custom_snout) {
	worm::g_custom_snout = custom_snout;
	arena = std::make_unique<worm::Arena>((uint64_t)seed);
	if (critter_moves.size() >= worm::Arena::FOOD_ART) {
		arena->critters_on = true;
		for (int k = 0; k < worm::Arena::FOOD_ART; k++) {
			arena->critter_move[k] = critter_moves[k];
			arena->critter_worth[k] = k < critter_worth.size() ? critter_worth[k] : 1.0f;
			arena->critter_keep[k] = k < critter_keep.size() ? critter_keep[k] : 1.0f;
		}
	}
	arena->walls.assign(wall_list.ptr(), wall_list.ptr() + wall_list.size());
	arena->start(to_std(name), worm::look_by_id(look_id), warmup, (worm::Mode)mode, aura);
	reset_visuals();
}

void WormSim::step(float dt, bool hold_player) {
	if (!arena) return;
	pre_step();
	arena->step(dt, hold_player);
	post_step(dt);
}

void WormSim::set_player_input(float aim, bool has_aim, bool sprint) {
	if (!arena || !arena->player->alive) return;
	if (has_aim) arena->player->aim = aim;
	arena->player->wants_sprint = sprint;
}

void WormSim::give_perk(int perk, float seconds) {
	if (arena && perk >= 0 && perk < worm::PERK_COUNT) arena->player->perks[perk] = seconds;
}

void WormSim::revive_player() {
	if (arena) arena->revive_player();
}

void WormSim::debug_skip(float seconds) {
	if (arena) arena->debug_skip(seconds);
}

void WormSim::debug_resize(float factor) {
	if (arena && arena->player->alive) arena->player->mass = std::clamp(arena->player->mass * factor, 10.0f, 200000.0f);
}

// Ad recording (tools/ugc/director.gd): the player cannot die and shows no shield; lure stops bots dodging its body.
void WormSim::debug_director(bool immortal, bool lure) {
	if (!arena) return;
	arena->player->immortal = immortal;
	arena->player->lure = lure;
	if (immortal) arena->player->guard = 0; // no spawn bubble on camera
}

void WormSim::debug_gather(int count, float radius) {
	if (!arena || !arena->player->alive) return;
	worm::Snake *p = arena->player;
	int moved = 0;
	for (size_t i = 0; i < arena->snakes.size() && moved < count; i++) {
		worm::Snake *s = arena->snakes[i];
		if (s->is_player || !s->alive) continue;
		float a = (float)moved / count * 6.2831853f;
		float d = radius * (0.45f + 0.55f * (float)((i * 7919) % 100) / 100.0f);
		s->spawn(p->hx + std::cos(a) * d, p->hy + std::sin(a) * d, a + 1.9f, std::min(s->mass, 3000.0f));
		moved++;
	}
}

float WormSim::clock() const { return arena ? arena->clock : 0; }
float WormSim::play_time() const { return arena ? arena->play_time : 0; }
float WormSim::time_left() const { return arena ? arena->time_left() : 0; }
bool WormSim::over() const { return arena && arena->over; }
bool WormSim::won() const { return arena && arena->won; }
int WormSim::mode() const { return arena ? (int)arena->mode : 0; }
int WormSim::boss_id() const { return arena ? arena->boss_id : -1; }
int WormSim::boss_kills() const { return arena ? arena->boss_kills : 0; }
int WormSim::mega_flask() const { return arena ? arena->mega_flask : -1; }
String WormSim::killer_name() const { return arena ? to_godot(arena->killer_name) : String(); }
bool WormSim::lost_to_zone() const { return arena && arena->lost_to_zone; }
bool WormSim::lost_to_red() const { return arena && arena->lost_to_red; }
bool WormSim::lost_to_wall() const { return arena && arena->lost_to_wall; }

void WormSim::set_walls(const PackedFloat32Array &walls) { wall_list = walls; }
int WormSim::place_at_death() const { return arena ? arena->place_at_death : 0; }
int WormSim::player_rank() const { return arena ? arena->player_rank : 1; }
int WormSim::survivors() const { return arena ? arena->survivors() : 0; }
int WormSim::snake_count() const { return arena ? (int)arena->snakes.size() : 0; }

PackedInt32Array WormSim::ranking() const {
	PackedInt32Array out;
	if (!arena) return out;
	out.resize((int64_t)arena->ranking.size());
	for (size_t i = 0; i < arena->ranking.size(); i++) out.set((int64_t)i, arena->ranking[i]->id);
	return out;
}

PackedFloat32Array WormSim::zone() const {
	PackedFloat32Array out;
	if (!arena) return out;
	const worm::Zone &z = arena->zone;
	float v[] = {z.x, z.y, z.r, z.next_x, z.next_y, z.next_r, z.shrinking ? 1.0f : 0.0f, z.phase_left, (float)z.stage, z.closed() ? 1.0f : 0.0f};
	out.resize(10);
	for (int i = 0; i < 10; i++) out.set(i, v[i]);
	return out;
}

void WormSim::set_critters(const PackedInt32Array &moves, const PackedFloat32Array &worth, const PackedFloat32Array &keep) {
	critter_moves = moves;
	critter_worth = worth;
	critter_keep = keep;
}

void WormSim::debug_creature(int kind) {
	if (arena && kind >= 0 && kind < worm::CREATURE_KINDS) arena->debug_creature(kind);
}

// Live treasure creatures, CREATURE_STRIDE floats each:
// kind, x, y (interpolated by alpha), heading, radius, scared, hits, hide, hurt, phase, speed, life.
PackedFloat32Array WormSim::creatures(float alpha) const {
	PackedFloat32Array out;
	if (!arena) return out;
	for (const worm::Creature &c : arena->creatures) {
		if (!c.alive) continue;
		float v[] = {(float)c.kind, c.px + (c.x - c.px) * alpha, c.py + (c.y - c.py) * alpha, c.heading, c.radius(), c.scared,
			(float)c.hits, c.hide, c.hurt, c.phase, c.speed, c.life};
		for (float f : v) out.push_back(f);
	}
	return out;
}

PackedFloat32Array WormSim::red_zone() const {
	PackedFloat32Array out;
	if (!arena) return out;
	const worm::RedZone &z = arena->red_zone;
	float v[] = {(float)z.phase, z.x, z.y, z.r, z.left};
	out.resize(5);
	for (int i = 0; i < 5; i++) out.set(i, v[i]);
	return out;
}

PackedFloat32Array WormSim::snake_state(int i) const {
	PackedFloat32Array out;
	worm::Snake *s = at(i);
	if (!s) return out;
	float v[] = {s->alive ? 1.0f : 0.0f, s->hx, s->hy, s->heading, s->aim, s->mass, s->girth, s->radius(), (float)s->length,
		s->sprint_glow, s->alive_for, s->guard, s->shield_left(), s->is_player ? 1.0f : 0.0f, (float)s->aura, (float)s->kills,
		(float)s->coins, (float)s->morsels, s->eaten, s->spent, s->peak_mass, s->pulse, (float)s->look_rev,
		s->box_min_x, s->box_max_x, s->box_min_y, s->box_max_y};
	const int n = (int)(sizeof(v) / sizeof(v[0]));
	out.resize(n);
	float *w = out.ptrw();
	for (int k = 0; k < n; k++) w[k] = v[k];
	return out;
}

PackedFloat32Array WormSim::snake_body(int i) const {
	PackedFloat32Array out;
	worm::Snake *s = at(i);
	if (!s) return out;
	out.resize(s->length * 2);
	float *w = out.ptrw();
	for (int k = 0; k < s->length; k++) {
		w[k * 2] = s->bx[k];
		w[k * 2 + 1] = s->by[k];
	}
	return out;
}

PackedFloat32Array WormSim::snake_perks(int i) const {
	PackedFloat32Array out;
	worm::Snake *s = at(i);
	if (!s) return out;
	out.resize(worm::PERK_COUNT);
	for (int k = 0; k < worm::PERK_COUNT; k++) out.set(k, s->perks[k]);
	return out;
}

String WormSim::snake_name(int i) const {
	worm::Snake *s = at(i);
	return s ? to_godot(s->name) : String();
}

PackedInt32Array WormSim::snake_look(int i) const {
	PackedInt32Array out;
	worm::Snake *s = at(i);
	if (!s) return out;
	out.resize(6);
	out.set(0, s->look.id);
	out.set(1, (int32_t)s->look.a);
	out.set(2, (int32_t)s->look.b);
	out.set(3, s->look.pattern);
	out.set(4, s->look.band);
	out.set(5, s->look.marks);
	return out;
}

PackedFloat32Array WormSim::alive_boxes() const {
	PackedFloat32Array out;
	if (!arena) return out;
	int n = 0;
	for (worm::Snake *s : arena->snakes) if (s->alive) n++;
	out.resize(n * 8);
	float *w = out.ptrw();
	int k = 0;
	for (worm::Snake *s : arena->snakes) {
		if (!s->alive) continue;
		w[k++] = (float)s->id;
		w[k++] = s->hx;
		w[k++] = s->hy;
		w[k++] = s->radius();
		w[k++] = s->box_min_x;
		w[k++] = s->box_max_x;
		w[k++] = s->box_min_y;
		w[k++] = s->box_max_y;
	}
	return out;
}

PackedFloat32Array WormSim::pellets_in(float left, float top, float right, float bottom) const {
	PackedFloat32Array out;
	if (!arena) return out;
	worm::Pantry &p = arena->pantry;
	float cx = (left + right) * 0.5f, cy = (top + bottom) * 0.5f;
	float r = std::max(right - left, bottom - top) * 0.5f;
	std::vector<float> buf;
	buf.reserve(4096);
	p.for_each_near(cx, cy, r, [&](int i) {
		if (!p.live[i]) return;
		float x = p.x[i], y = p.y[i];
		if (x < left || x > right || y < top || y > bottom) return;
		buf.push_back(x);
		buf.push_back(y);
		buf.push_back((float)p.kind[i]);
		buf.push_back((float)p.art[i]);
		buf.push_back(p.worth[i]);
		buf.push_back(p.born_at[i]);
		buf.push_back(p.expire_at[i] > 1.0e30f ? 1.0e9f : p.expire_at[i]);
		buf.push_back(p.wobble[i]);
	});
	out.resize((int64_t)buf.size());
	if (!buf.empty()) std::copy(buf.begin(), buf.end(), out.ptrw());
	return out;
}

bool WormSim::pellet_live(int i) const {
	return arena && i >= 0 && i < arena->pantry.capacity && arena->pantry.live[i];
}

Vector2 WormSim::pellet_pos(int i) const {
	if (!pellet_live(i)) return Vector2();
	return Vector2(arena->pantry.x[i], arena->pantry.y[i]);
}

PackedFloat32Array WormSim::feed() const {
	PackedFloat32Array out;
	if (!arena) return out;
	const worm::Feed &f = arena->feed;
	out.resize(f.size * 9);
	float *w = out.ptrw();
	for (int i = 0; i < f.size; i++) {
		const worm::Happening &h = f.pool[i];
		float *o = w + i * 9;
		o[0] = (float)h.beat;
		o[1] = (float)h.who;
		o[2] = (float)h.other;
		o[3] = h.x;
		o[4] = h.y;
		o[5] = (float)h.morsel;
		o[6] = (float)h.art;
		o[7] = h.amount;
		o[8] = (float)h.perk;
	}
	return out;
}

PackedStringArray WormSim::feed_labels() const {
	PackedStringArray out;
	if (!arena) return out;
	for (int i = 0; i < arena->feed.size; i++) out.push_back(to_godot(arena->feed.pool[i].label));
	return out;
}

float WormSim::dominant_hue(const Ref<Image> &image) {
	if (image.is_null()) return 0.0f;
	Ref<Image> small = image->duplicate();
	if (small->is_compressed()) small->decompress();
	small->convert(Image::FORMAT_RGBA8);
	small->resize(32, 32, Image::INTERPOLATE_BILINEAR);
	double x = 0, y = 0;
	for (int py = 0; py < 32; py++) {
		for (int px = 0; px < 32; px++) {
			Color c = small->get_pixel(px, py);
			if (c.a < 0.5f) continue;
			float w = c.get_s() * c.get_v();
			double a = c.get_h() * 2.0 * 3.14159265358979323846;
			x += std::cos(a) * w;
			y += std::sin(a) * w;
		}
	}
	double deg = std::atan2(y, x) * 180.0 / 3.14159265358979323846;
	return (float)std::fmod(deg + 360.0, 360.0);
}

Ref<Image> WormSim::hue_rotate(const Ref<Image> &image, float degrees) {
	if (image.is_null()) return image;
	Ref<Image> out = image->duplicate();
	if (out->is_compressed()) out->decompress();
	out->clear_mipmaps();
	out->convert(Image::FORMAT_RGBA8);
	double a = degrees * 3.14159265358979323846 / 180.0;
	float c = (float)std::cos(a), s = (float)std::sin(a);
	float m[9] = {
		0.213f + c * 0.787f - s * 0.213f, 0.715f - c * 0.715f - s * 0.715f, 0.072f - c * 0.072f + s * 0.928f,
		0.213f - c * 0.213f + s * 0.143f, 0.715f + c * 0.285f + s * 0.140f, 0.072f - c * 0.072f - s * 0.283f,
		0.213f - c * 0.213f - s * 0.787f, 0.715f - c * 0.715f + s * 0.715f, 0.072f + c * 0.928f + s * 0.072f};
	PackedByteArray data = out->get_data();
	uint8_t *p = data.ptrw();
	int64_t n = data.size() / 4;
	for (int64_t i = 0; i < n; i++) {
		float r = p[i * 4], g = p[i * 4 + 1], b = p[i * 4 + 2];
		float nr = m[0] * r + m[1] * g + m[2] * b;
		float ng = m[3] * r + m[4] * g + m[5] * b;
		float nb = m[6] * r + m[7] * g + m[8] * b;
		p[i * 4] = (uint8_t)std::clamp(nr, 0.0f, 255.0f);
		p[i * 4 + 1] = (uint8_t)std::clamp(ng, 0.0f, 255.0f);
		p[i * 4 + 2] = (uint8_t)std::clamp(nb, 0.0f, 255.0f);
	}
	return Image::create_from_data(out->get_width(), out->get_height(), false, Image::FORMAT_RGBA8, data);
}

void WormSim::_bind_methods() {
	ClassDB::bind_static_method("WormSim", D_METHOD("dominant_hue", "image"), &WormSim::dominant_hue);
	ClassDB::bind_static_method("WormSim", D_METHOD("hue_rotate", "image", "degrees"), &WormSim::hue_rotate);
	ClassDB::bind_method(D_METHOD("ping", "v"), &WormSim::ping);
	ClassDB::bind_method(D_METHOD("start", "name", "look_id", "mode", "aura", "seed", "warmup", "custom_snout"), &WormSim::start);
	ClassDB::bind_method(D_METHOD("step", "dt", "hold_player"), &WormSim::step);
	ClassDB::bind_method(D_METHOD("set_player_input", "aim", "has_aim", "sprint"), &WormSim::set_player_input);
	ClassDB::bind_method(D_METHOD("give_perk", "perk", "seconds"), &WormSim::give_perk);
	ClassDB::bind_method(D_METHOD("revive_player"), &WormSim::revive_player);
	ClassDB::bind_method(D_METHOD("debug_skip", "seconds"), &WormSim::debug_skip);
	ClassDB::bind_method(D_METHOD("debug_resize", "factor"), &WormSim::debug_resize);
	ClassDB::bind_method(D_METHOD("clock"), &WormSim::clock);
	ClassDB::bind_method(D_METHOD("play_time"), &WormSim::play_time);
	ClassDB::bind_method(D_METHOD("time_left"), &WormSim::time_left);
	ClassDB::bind_method(D_METHOD("over"), &WormSim::over);
	ClassDB::bind_method(D_METHOD("won"), &WormSim::won);
	ClassDB::bind_method(D_METHOD("mode"), &WormSim::mode);
	ClassDB::bind_method(D_METHOD("boss_id"), &WormSim::boss_id);
	ClassDB::bind_method(D_METHOD("boss_kills"), &WormSim::boss_kills);
	ClassDB::bind_method(D_METHOD("mega_flask"), &WormSim::mega_flask);
	ClassDB::bind_method(D_METHOD("killer_name"), &WormSim::killer_name);
	ClassDB::bind_method(D_METHOD("lost_to_zone"), &WormSim::lost_to_zone);
	ClassDB::bind_method(D_METHOD("lost_to_red"), &WormSim::lost_to_red);
	ClassDB::bind_method(D_METHOD("lost_to_wall"), &WormSim::lost_to_wall);
	ClassDB::bind_method(D_METHOD("set_walls", "walls"), &WormSim::set_walls);
	ClassDB::bind_method(D_METHOD("place_at_death"), &WormSim::place_at_death);
	ClassDB::bind_method(D_METHOD("player_rank"), &WormSim::player_rank);
	ClassDB::bind_method(D_METHOD("survivors"), &WormSim::survivors);
	ClassDB::bind_method(D_METHOD("snake_count"), &WormSim::snake_count);
	ClassDB::bind_method(D_METHOD("ranking"), &WormSim::ranking);
	ClassDB::bind_method(D_METHOD("zone"), &WormSim::zone);
	ClassDB::bind_method(D_METHOD("red_zone"), &WormSim::red_zone);
	ClassDB::bind_method(D_METHOD("creatures", "alpha"), &WormSim::creatures);
	ClassDB::bind_method(D_METHOD("debug_creature", "kind"), &WormSim::debug_creature);
	ClassDB::bind_method(D_METHOD("set_critters", "moves", "worth", "keep"), &WormSim::set_critters);
	ClassDB::bind_method(D_METHOD("snake_state", "i"), &WormSim::snake_state);
	ClassDB::bind_method(D_METHOD("debug_gather", "count", "radius"), &WormSim::debug_gather);
	ClassDB::bind_method(D_METHOD("debug_director", "immortal", "lure"), &WormSim::debug_director);
	ClassDB::bind_method(D_METHOD("render_setup", "items", "shadow_item", "glow_item", "soft_tex", "shadow_tex"), &WormSim::render_setup);
	ClassDB::bind_method(D_METHOD("set_skin", "i", "body_tex", "head_tex", "glow", "glow_on", "rev", "strip_widths", "face_tex", "face", "material", "fringe", "stamp"), &WormSim::set_skin, DEFVAL(0.0f), DEFVAL(PackedFloat32Array()));
	ClassDB::bind_method(D_METHOD("skins_needed"), &WormSim::skins_needed);
	ClassDB::bind_method(D_METHOD("interp_head", "i", "alpha"), &WormSim::interp_head);
	ClassDB::bind_method(D_METHOD("render", "cx", "cy", "scale", "screen_w", "screen_h", "alpha"), &WormSim::render);
	ClassDB::bind_method(D_METHOD("render_stats"), &WormSim::render_stats);
	ClassDB::bind_method(D_METHOD("set_pixel_scale", "k"), &WormSim::set_pixel_scale);
	ClassDB::bind_method(D_METHOD("render_preview", "item", "pts", "r", "body_tex", "strip_widths", "face_tex", "face", "time", "head_tex", "fringe", "stamp"), &WormSim::render_preview, DEFVAL(RID()), DEFVAL(0.0f), DEFVAL(PackedFloat32Array()));
	ClassDB::bind_method(D_METHOD("pellet_setup", "foods", "flasks", "treats", "coin", "halo", "halo_item", "item_item"), &WormSim::pellet_setup);
	ClassDB::bind_method(D_METHOD("render_pellets", "cx", "cy", "scale", "screen_w", "screen_h"), &WormSim::render_pellets);
	ClassDB::bind_static_method("WormSim", D_METHOD("make_strip", "colors", "pattern", "band", "width", "height"), &WormSim::make_strip);
	ClassDB::bind_static_method("WormSim", D_METHOD("make_head", "a", "b", "size"), &WormSim::make_head);
	ClassDB::bind_static_method("WormSim", D_METHOD("make_code_strip", "colors"), &WormSim::make_code_strip);
	ClassDB::bind_static_method("WormSim", D_METHOD("make_code_head", "color"), &WormSim::make_code_head);
	ClassDB::bind_static_method("WormSim", D_METHOD("make_code_ball", "color"), &WormSim::make_code_ball);
	ClassDB::bind_static_method("WormSim", D_METHOD("make_code_face"), &WormSim::make_code_face);
	ClassDB::bind_method(D_METHOD("snake_body", "i"), &WormSim::snake_body);
	ClassDB::bind_method(D_METHOD("snake_perks", "i"), &WormSim::snake_perks);
	ClassDB::bind_method(D_METHOD("snake_name", "i"), &WormSim::snake_name);
	ClassDB::bind_method(D_METHOD("snake_look", "i"), &WormSim::snake_look);
	ClassDB::bind_method(D_METHOD("alive_boxes"), &WormSim::alive_boxes);
	ClassDB::bind_method(D_METHOD("pellets_in", "left", "top", "right", "bottom"), &WormSim::pellets_in);
	ClassDB::bind_method(D_METHOD("pellet_live", "i"), &WormSim::pellet_live);
	ClassDB::bind_method(D_METHOD("pellet_pos", "i"), &WormSim::pellet_pos);
	ClassDB::bind_method(D_METHOD("feed"), &WormSim::feed);
	ClassDB::bind_method(D_METHOD("feed_labels"), &WormSim::feed_labels);
}
