// Renderer v2: every visible worm becomes one bending textured strip plus a head quad, built here and handed straight
// to the RenderingServer. GDScript only owns the canvas items and the camera transform. See docs/ARCHITECTURE.md.
//
// Vertices are in WORLD units (the parent node carries the camera), interpolated between the last two sim steps.
// Vertex COLOR carries data for the body shader, not tint: r = place along the body (0 head .. 1 tail),
// g = gulp swell, b = per-worm seed, a = fade.

#include "worm_sim.h"
#include <godot_cpp/classes/rendering_server.hpp>
#include <godot_cpp/classes/time.hpp>
#include <algorithm>
#include <cmath>
#include <cstring>

using namespace godot;

namespace {

constexpr float GULP_WIDTH = 2.4f / 0.6f; // in segments
constexpr float GULP_SPEED = 9.0f / 0.6f;
constexpr float GULP_LENGTH_RATE = 0.55f;
constexpr float CHOMP_TIME = 0.24f;       // seconds per chomp on a small worm (slower as it grows)
// v15: the bulge is only for big bites (specials, x5/x10, big drops) and kept slim (was 0.08..0.24).
constexpr float GULP_MIN = 0.06f, GULP_MAX = 0.13f;
// Debounce: a big bite while the newest bulge is still this close to the head (in segments) joins that bulge
// instead of starting another, so steady eating under x5/x10 is one calm wave, not a string of lumps.
constexpr float GULP_JOIN = GULP_WIDTH * 4.0f;
// No swell right behind the head: it ramps in over this many segments, so the head never looks cut off the body.
constexpr float GULP_NECK = GULP_WIDTH * 1.5f;
constexpr int GULPS = 4;
constexpr float GHOST_LIFE = 0.5f;
constexpr int GHOST_COUNT = 8;
constexpr float HEAD_FIT = 1.1f;         // head disc diameter / body width
constexpr float HEAD_DISC = 0.78f;       // disc diameter / head texture size (SKIN_STANDARD: r 200 on 512)
constexpr float STRIP_WIDTHS = 4.0f;     // one strip texture spans 4 body widths
constexpr float TAPER_WIDTHS = 1.6f;     // the tail narrows over this many body widths
constexpr float TAPER_END = 0.5f;        // then closes with a round cap: a blunt round tail, not a needle
constexpr float SHADOW_ALPHA = 0.28f;
constexpr float MAX_POINTS = 1400;
constexpr int LOD0_COUNT = 5;
constexpr float PI_F = 3.14159265358979f;

inline float smooth01(float t) {
	t = std::clamp(t, 0.0f, 1.0f);
	return t * t * (3.0f - 2.0f * t);
}

inline float lerp_angle(float a, float b, float t) {
	float d = std::fmod(b - a + 3.0f * PI_F, 2.0f * PI_F) - PI_F;
	return a + d * t;
}

struct Pts {
	std::vector<float> x, y, s; // position and segment index (for gulps)
	void clear() { x.clear(); y.clear(); s.clear(); }
	void add(float px, float py, float ps) { x.push_back(px); y.push_back(py); s.push_back(ps); }
	int size() const { return (int)x.size(); }
};

// Catmull-Rom on raw samples q (count n) between i and i+1 at t.
inline void catmull(const std::vector<float> &qx, const std::vector<float> &qy, int n, int i, float t, float &ox, float &oy) {
	int i0 = std::max(i - 1, 0), i1 = i, i2 = std::min(i + 1, n - 1), i3 = std::min(i + 2, n - 1);
	float t2 = t * t, t3 = t2 * t;
	auto f = [&](float p0, float p1, float p2, float p3) {
		return 0.5f * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (-p0 + 3 * p1 - 3 * p2 + p3) * t3);
	};
	ox = f(qx[i0], qx[i1], qx[i2], qx[i3]);
	oy = f(qy[i0], qy[i1], qy[i2], qy[i3]);
}

// Output buffers reused across worms (one frame at a time on the main thread). Built in std::vector (cheap appends,
// capacity kept between frames) and copied into Godot packed arrays once per submit.
struct Mesh {
	std::vector<Vector2> pts, uvs;
	std::vector<Color> cols;
	std::vector<int32_t> idx;
	void clear() { pts.clear(); uvs.clear(); cols.clear(); idx.clear(); }
	int add(Vector2 p, Vector2 uv, Color c) {
		pts.push_back(p); uvs.push_back(uv); cols.push_back(c);
		return (int)pts.size() - 1;
	}
	void tri(int a, int b, int c) { idx.push_back(a); idx.push_back(b); idx.push_back(c); }
	void submit(RenderingServer *rs, const RID &item, const RID &tex) const {
		if (idx.empty()) return;
		PackedVector2Array p, u;
		PackedColorArray c;
		PackedInt32Array i;
		p.resize((int64_t)pts.size());
		u.resize((int64_t)uvs.size());
		c.resize((int64_t)cols.size());
		i.resize((int64_t)idx.size());
		memcpy(p.ptrw(), pts.data(), pts.size() * sizeof(Vector2));
		memcpy(u.ptrw(), uvs.data(), uvs.size() * sizeof(Vector2));
		memcpy(c.ptrw(), cols.data(), cols.size() * sizeof(Color));
		memcpy(i.ptrw(), idx.data(), idx.size() * sizeof(int32_t));
		rs->canvas_item_add_triangle_array(item, i, p, c, u, PackedInt32Array(), PackedFloat32Array(), tex);
	}
};

std::vector<float> g_qx, g_qy, g_along, g_rad, g_nx, g_ny, g_swell, g_base;
Pts g_pts;
std::vector<float> g_moved;
// Godot packed arrays can't be built at library load (before the engine interface exists), so the shared meshes
// are created on first use and live for the whole process.
Mesh *g_meshes = nullptr;
inline Mesh &meshes(int k) {
	if (!g_meshes) g_meshes = new Mesh[3];
	return g_meshes[k];
}
#define g_body meshes(0)
#define g_shadow meshes(1)
#define g_glow meshes(2)

} // namespace

// --- Sim-step bookkeeping ---------------------------------------------------------------------------------------

void WormSim::reset_visuals() {
	visuals.clear();
	ghosts.assign(GHOST_COUNT, Ghost());
	next_ghost = 0;
}

void WormSim::pre_step() {
	const auto &snakes = arena->snakes;
	if (visuals.size() < snakes.size()) {
		size_t old = visuals.size();
		visuals.resize(snakes.size());
		for (size_t i = old; i < visuals.size(); i++) {
			visuals[i].seed = (float)((i * 2654435761u) % 1000u) / 1000.0f;
			visuals[i].eaten = snakes[i]->eaten;
			visuals[i].rng = (uint32_t)(i * 2654435761u + 12345u);
			visuals[i].blink_in = 0.5f + visuals[i].seed * 3.5f;
		}
	}
	for (size_t i = 0; i < snakes.size(); i++) {
		worm::Snake *s = snakes[i];
		Visual &v = visuals[i];
		v.palive = s->alive;
		if (!s->alive) continue;
		v.plen = s->length;
		v.px.assign(s->bx, s->bx + s->length);
		v.py.assign(s->by, s->by + s->length);
		v.phx = s->hx;
		v.phy = s->hy;
		v.pheading = s->heading;
	}
}

void WormSim::post_step(float dt) {
	const auto &snakes = arena->snakes;
	if (visuals.size() < snakes.size()) pre_step(); // bots recruited this step start without history
	for (Ghost &g : ghosts) g.age += dt;
	for (size_t i = 0; i < snakes.size(); i++) {
		worm::Snake *s = snakes[i];
		Visual &v = visuals[i];
		if (v.palive && !s->alive && v.plen >= 2) {
			// Fell this step: keep its last pose as a ghost that swells and fades.
			Ghost &g = ghosts[next_ghost];
			next_ghost = (next_ghost + 1) % GHOST_COUNT;
			g.x = v.px;
			g.y = v.py;
			g.r = s->radius();
			g.heading = v.pheading;
			g.age = 0;
			g.seed = v.seed;
			g.skin = v.skin;
		}
		if (!v.palive && s->alive) {
			// Spawned or revived: no history to blend from, no gulps carried over.
			v.plen = 0;
			v.gulps.clear();
			v.eaten = s->eaten;
			v.big_bites = s->big_bites;
			v.hop = v.mouth = 0;
			v.chomp = -1;
			v.chomp_queued = false;
		}
		if (!s->alive) continue;
		float bite = s->eaten - v.eaten;
		v.eaten = s->eaten;
		float big = s->big_bites - v.big_bites;
		v.big_bites = s->big_bites;
		if (bite > 0 || big > 0) {
			if (v.chomp < 0) v.chomp = 0.0f;
			else v.chomp_queued = true;
		}
		if (big > 0) {
			float amp = std::clamp(GULP_MIN + big / std::max(s->mass, 1.0f) * 8.0f, GULP_MIN, GULP_MAX);
			size_t n = v.gulps.size();
			if (n >= 2 && v.gulps[n - 2] < GULP_JOIN) {
				v.gulps[n - 1] = std::min(GULP_MAX, std::max(v.gulps[n - 1], amp) + amp * 0.1f);
			} else {
				if ((int)n >= GULPS * 2) v.gulps.erase(v.gulps.begin(), v.gulps.begin() + 2);
				v.gulps.push_back(0.0f);
				v.gulps.push_back(amp);
			}
		} else if (bite < 0 || big < 0) {
			v.gulps.clear();
		}
		v.gulp_speed = GULP_SPEED + s->length * GULP_LENGTH_RATE;
		size_t w = 0;
		for (size_t k = 0; k + 1 < v.gulps.size(); k += 2) {
			float pos = v.gulps[k] + v.gulp_speed * dt;
			float amp = v.gulps[k + 1] * (1.0f - 0.35f * dt);
			if (pos < s->length + 3.0f) {
				v.gulps[w++] = pos;
				v.gulps[w++] = amp;
			}
		}
		v.gulps.resize(w);
		// One chomp per bite; a bite during a chomp queues exactly one more, so a food flood gives a steady rhythm
		// instead of a restart every step. Big worms chomp slower and smaller (a big face that pumps reads as flicker).
		v.calm = std::clamp((s->girth - 1.0f) * 0.5f, 0.0f, 1.0f);
		if (v.chomp >= 0) {
			v.chomp += dt / (CHOMP_TIME * (1.0f + 0.8f * v.calm));
			if (v.chomp >= 1.0f) {
				v.chomp = v.chomp_queued ? 0.0f : -1.0f;
				v.chomp_queued = false;
			}
		}
		// Moves for the first 80% of the chomp, rests for the last 20% so back-to-back chomps read as separate bites.
		float env = (v.chomp >= 0 && v.chomp < 0.8f) ? std::sin(PI_F * v.chomp / 0.8f) : 0.0f;
		v.hop = env * (1.0f - 0.65f * v.calm);
		v.mouth = std::clamp(env * 1.8f - 0.3f, 0.0f, 1.0f);
		if (v.skin.has_face) update_face(v, s, bite > 0, dt);
	}
}

// Mood for a worm with a face: scared when about to run into someone, angry while boosting, chomping after a bite,
// idle otherwise with blinks. Weights ease so faces blend instead of snapping (TiffinRig's rules, now for all skins).
void WormSim::update_face(Visual &v, worm::Snake *s, bool bit, float dt) {
	v.clock += dt;
	if (bit) v.eat_left = 0.38f + 0.45f * v.calm;
	v.eat_left = std::max(0.0f, v.eat_left - dt);
	auto rnd = [&]() {
		v.rng = v.rng * 1664525u + 1013904223u;
		return (float)((v.rng >> 8) & 0xFFFF) / 65535.0f;
	};
	if (v.blink_left > 0) v.blink_left -= dt;
	else if ((v.blink_in -= dt) <= 0) {
		v.blink_left = 0.13f;
		v.blink_in = rnd() < 0.2f ? 0.25f : 1.8f + rnd() * 2.7f;
	}
	bool danger = false;
	float r = s->radius();
	float ax = s->hx + std::cos(s->heading) * r * 3.5f, ay = s->hy + std::sin(s->heading) * r * 3.5f;
	for (worm::Snake *o : arena->snakes) {
		if (o == s || !o->alive) continue;
		float pad = o->radius();
		if (ax < o->box_min_x - pad || ax > o->box_max_x + pad || ay < o->box_min_y - pad || ay > o->box_max_y + pad) continue;
		float dx = o->hx - s->hx, dy = o->hy - s->hy, near = r * 16.0f + o->radius() * 16.0f;
		if (dx * dx + dy * dy < near * near) { danger = true; break; }
	}
	int mood = danger ? M_DANGER : (s->sprint_glow > 0.35f ? M_BOOST : (v.eat_left > 0 ? M_EAT : M_IDLE));
	// Hold each mood a moment (longer on big worms) so a threshold that flickers doesn't flicker the face. Danger
	// still shows at once: it's a warning.
	float hold = 0.2f + 0.35f * v.calm;
	if (mood != v.mood && (v.mood_age >= hold || mood == M_DANGER)) { v.mood = mood; v.mood_age = 0; }
	else v.mood_age += dt;
	float blend = 1.0f - std::exp(-14.0f * dt);
	for (int m = 0; m < MOODS; m++) v.weight[m] += ((m == mood ? 1.0f : 0.0f) - v.weight[m]) * blend;
}

// --- Setup ------------------------------------------------------------------------------------------------------

void WormSim::render_setup(const TypedArray<RID> &p_items, const RID &p_shadow, const RID &p_glow, const RID &p_soft, const RID &p_shadow_tex) {
	items.clear();
	for (int64_t i = 0; i < p_items.size(); i++) items.push_back(p_items[i]);
	shadow_item = p_shadow;
	glow_item = p_glow;
	soft_tex = p_soft;
	shadow_tex = p_shadow_tex;
	RenderingServer *rs = RenderingServer::get_singleton();
	for (const RID &it : items) rs->canvas_item_set_default_texture_repeat(it, RenderingServer::CANVAS_ITEM_TEXTURE_REPEAT_ENABLED);
}

void WormSim::set_skin(int i, const RID &body_tex, const RID &head_tex, const Color &glow, bool glow_on, int rev,
		float strip_widths, const RID &face_tex, const PackedFloat32Array &face, const RID &material, float fringe,
		const PackedFloat32Array &stamp) {
	if (!arena || i < 0 || i >= (int)arena->snakes.size()) return;
	if (visuals.size() < arena->snakes.size()) pre_step();
	Visual &v = visuals[i];
	v.skin.body_tex = body_tex;
	v.skin.head_tex = head_tex;
	v.skin.face_tex = face_tex;
	v.skin.material = material;
	v.skin.strip_widths = strip_widths > 0.5f ? strip_widths : STRIP_WIDTHS;
	v.skin.fringe = std::clamp(fringe, 0.0f, 0.6f);
	v.skin.has_face = face_tex.is_valid() && face.size() >= FACE_SLOTS * 6;
	for (int k = 0; k < FACE_SLOTS * 6; k++) v.skin.face[k] = k < face.size() ? face[k] : 0.0f;
	v.skin.atlas_scale = face.size() > FACE_SLOTS * 6 ? face[FACE_SLOTS * 6] : 1.0f;
	read_stamp(v.skin, stamp);
	v.glow = glow;
	v.glow_on = glow_on;
	v.rev = rev;
}

void WormSim::read_stamp(SkinRef &s, const PackedFloat32Array &a) {
	s.stamp_cells = 0;
	s.stamp_plen = 0;
	s.taper_end = TAPER_END;
	s.head_fit = HEAD_FIT;
	s.breath = 0.02f;
	if (a.size() < 4 || a[0] < 1.0f) return;
	s.stamp_cells = std::clamp((int)a[0], 1, 16);
	s.stamp_stride = std::clamp((float)a[1], 0.1f, 2.0f);
	s.stamp_len = std::clamp((float)a[2], 0.1f, 4.0f);
	s.stamp_across = std::clamp((float)a[3], 0.1f, 4.0f);
	s.stamp_tail = a.size() > 4 ? (int)a[4] : -1;
	// The pattern runs until the end or a -1 marker; after the marker: tail end width, head size (SKIN_STANDARD §3d).
	int k = 5;
	while (k < a.size() && a[k] >= 0.0f && s.stamp_plen < 16) s.stamp_pattern[s.stamp_plen++] = (int)a[k++];
	if (k < a.size() && a[k] < 0.0f) {
		if (k + 1 < a.size()) s.taper_end = std::clamp((float)a[k + 1], 0.2f, 1.0f);
		if (k + 2 < a.size()) s.head_fit = std::clamp((float)a[k + 2], 0.8f, 1.4f);
		if (k + 3 < a.size()) s.breath = std::clamp((float)a[k + 3], 0.0f, 0.08f);
	}
}

PackedInt32Array WormSim::skins_needed() const {
	PackedInt32Array out;
	if (!arena) return out;
	for (size_t i = 0; i < arena->snakes.size(); i++) {
		int rev = i < visuals.size() ? visuals[i].rev : -1;
		if (arena->snakes[i]->look_rev != rev) out.push_back((int)i);
	}
	return out;
}

void WormSim::set_pixel_scale(float k) { pixel_scale = std::clamp(k, 0.1f, 4.0f); }

Vector2 WormSim::interp_head(int i, float alpha) const {
	worm::Snake *s = at(i);
	if (!s) return Vector2();
	if (i < (int)visuals.size() && visuals[i].plen > 0 && s->alive) {
		const Visual &v = visuals[i];
		float dx = s->hx - v.phx, dy = s->hy - v.phy;
		if (dx * dx + dy * dy < 400.0f * 400.0f) return Vector2(v.phx + dx * alpha, v.phy + dy * alpha);
	}
	return Vector2(s->hx, s->hy);
}

PackedInt32Array WormSim::render_stats() const {
	PackedInt32Array out;
	for (int k = 0; k < 5; k++) out.push_back(stats[k]);
	return out;
}

// --- Building one worm -------------------------------------------------------------------------------------------

namespace {

struct Draw {
	int snake = -1;   // -1 for a ghost
	int ghost = -1;
	float rpx = 0;
	int lod = 1;
};

// Lays the strip (body mesh), and appends its shadow and glow into the shared meshes.
// q: raw samples head first (world). r: unswollen radius. gulps: (pos, amp) pairs.
// Stamped body: plates from an atlas, each its own rotated quad (cells == 0: the bending strip instead).
struct Stamp {
	int cells = 0;
	float stride = 0.5f, len = 1.0f, across = 1.0f;
	const int *pattern = nullptr;
	int plen = 0;
	float breath = 0.02f;
	int tail = -1;
	float taper_end = TAPER_END;
};
struct Part {
	Vector2 p, f, n;
	float rad, base, swell, t;
};
std::vector<Part> g_parts;

void build_worm(int n, float r, float strip_widths, float fringe, float scale, const float *gulps, int gulp_count, float swell_all, float seed, float fade,
		int lod, bool shadow, float glow_amt, Color glow_col, float time, const Stamp &st = Stamp()) {
	g_body.clear();
	float seg_world = r * 0.6f;
	float seg_px = seg_world * scale;
	// Resample by screen pixels: subdivide big worms, skip samples on tiny ones.
	g_pts.clear();
	int sub = 1, stride = 1;
	float target = lod == 2 ? 5.0f : 6.0f;
	if (seg_px > target * 1.2f) sub = std::min(4, (int)std::ceil(seg_px / target));
	else if (seg_px < target * 0.5f) stride = std::max(1, (int)(target / std::max(seg_px, 0.05f)));
	if ((float)(n * sub) > MAX_POINTS) sub = std::max(1, (int)(MAX_POINTS / n));
	for (int i = 0; i < n - 1; i += stride) {
		if (sub == 1) {
			g_pts.add(g_qx[i], g_qy[i], (float)i);
		} else {
			for (int k = 0; k < sub; k++) {
				float t = (float)k / sub, x, y;
				catmull(g_qx, g_qy, n, i, t, x, y);
				g_pts.add(x, y, i + t);
			}
		}
	}
	g_pts.add(g_qx[n - 1], g_qy[n - 1], (float)(n - 1));
	int m = g_pts.size();
	if (m < 2) return;

	g_along.resize(m); g_rad.resize(m); g_nx.resize(m); g_ny.resize(m); g_swell.resize(m); g_base.resize(m);
	g_along[0] = 0;
	for (int k = 1; k < m; k++) {
		float dx = g_pts.x[k] - g_pts.x[k - 1], dy = g_pts.y[k] - g_pts.y[k - 1];
		g_along[k] = g_along[k - 1] + std::sqrt(dx * dx + dy * dy);
	}
	float total = std::max(g_along[m - 1], 1e-3f);
	float taper_len = std::min(TAPER_WIDTHS * 2.0f * r, total * 0.3f);
	float gw = GULP_WIDTH, inv = 1.0f / (gw * gw);
	int win = std::max(1, sub);
	for (int k = 0; k < m; k++) {
		float add = 0;
		if (g_pts.s[k] >= 1.0f) {
			for (int g = 0; g < gulp_count; g++) {
				float d = g_pts.s[k] - gulps[g * 2];
				if (std::fabs(d) < gw * 2.5f) add += gulps[g * 2 + 1] * std::exp(-d * d * inv);
			}
			float neck = std::clamp((g_pts.s[k] - 1.0f) / GULP_NECK, 0.0f, 1.0f);
			add *= neck * neck * (3.0f - 2.0f * neck);
		}
		float tt = std::clamp((total - g_along[k]) / taper_len, 0.0f, 1.0f);
		float taper = st.taper_end + (1.0f - st.taper_end) * (1.0f - (1.0f - tt) * (1.0f - tt));
		g_swell[k] = add;
		// Breathing: a slow, slight swell travelling tailward (not on tiny worms).
		float breath = lod < 2 ? 1.0f + 0.018f * std::sin(time * 3.1f - g_along[k] / (2.0f * r) * 1.3f + seed * 6.0f) : 1.0f;
		g_rad[k] = r * taper * (1.0f + add) * swell_all * breath;
		// Width without gulp and breath: plate spacing uses it, so plates don't slide while food passes.
		g_base[k] = r * taper * swell_all;
		int a = std::max(k - win, 0), b = std::min(k + win, m - 1);
		float fx = g_pts.x[a] - g_pts.x[b], fy = g_pts.y[a] - g_pts.y[b];
		float l = std::sqrt(fx * fx + fy * fy);
		if (l > 1e-4f) { fx /= l; fy /= l; } else { fx = 1; fy = 0; }
		g_nx[k] = -fy;
		g_ny[k] = fx;
	}

	if (st.cells > 0) {
		// Walk the body from the head, one plate every `stride` body widths (of the local, tapered width, so the
		// thin tail stays closed). The pattern counts from the head, so plates keep their place as the worm grows.
		g_parts.clear();
		float stride = st.stride;
		float d = 0.0f;
		int j = 0;
		while (d <= total && g_parts.size() < 4000) {
			while (j < m - 2 && g_along[j + 1] < d) j++;
			float seg = g_along[j + 1] - g_along[j];
			float t = seg > 1e-5f ? std::clamp((d - g_along[j]) / seg, 0.0f, 1.0f) : 0.0f;
			Part pt;
			pt.p = Vector2(g_pts.x[j] + (g_pts.x[j + 1] - g_pts.x[j]) * t, g_pts.y[j] + (g_pts.y[j + 1] - g_pts.y[j]) * t);
			Vector2 nn(g_nx[j] + (g_nx[j + 1] - g_nx[j]) * t, g_ny[j] + (g_ny[j + 1] - g_ny[j]) * t);
			pt.n = nn.length() > 1e-5f ? nn.normalized() : Vector2(g_nx[j], g_ny[j]);
			pt.f = Vector2(pt.n.y, -pt.n.x);
			pt.rad = g_rad[j] + (g_rad[j + 1] - g_rad[j]) * t;
			pt.base = g_base[j] + (g_base[j + 1] - g_base[j]) * t;
			pt.swell = g_swell[j] + (g_swell[j + 1] - g_swell[j]) * t;
			pt.t = d / total;
			g_parts.push_back(pt);
			d += std::max(stride * 2.0f * pt.base, 0.5f);
		}
		// A wave of breath runs down the chain (Worms Zone: 0.95..1.03, more while boosting), tail drawn first.
		float boost = std::clamp(glow_amt / 0.32f, 0.0f, 1.0f);
		// Glow wave by plate number (Little Big Snake style): a bright band every 24 plates runs tailward, kept off
		// the first ~10 plates, stronger while boosting. Sent in vertex COLOR.r (worm_common.gdshaderinc).
		float glow_power = 0.05f + 0.10f * boost, glow_time = time * 7.0f + seed * 24.0f;
		int last_q = (int)g_parts.size() - 1;
		for (int q = last_q; q >= 0; q--) {
			// Small worms: every other plate, but the pattern still counts every plate, so the bands don't jump.
			if (lod == 2 && (q & 1) && q != last_q) continue;
			const Part &pt = g_parts[q];
			int cell = st.plen > 0 ? st.pattern[q % st.plen] : 0;
			if (st.tail >= 0 && q == (int)g_parts.size() - 1 && q > 0) cell = st.tail;
			cell = std::clamp(cell, 0, st.cells - 1);
			float wave = std::sin(time * 5.5f - q * (PI_F / 8.0f) + seed * 6.0f);
			float pulse = lod < 2 ? 1.0f + st.breath * wave + 0.06f * boost * (0.5f + 0.5f * wave) : 1.0f;
			float L = st.len * 2.0f * pt.rad * pulse, A = st.across * 2.0f * pt.rad * pulse;
			float u0 = (float)cell / st.cells, u1 = (float)(cell + 1) / st.cells;
			float ramp = std::min(1.0f, (q + 1) * 0.1f);
			float glow = lod < 2 ? glow_power * (1.0f + std::cos((q - glow_time) * (PI_F / 12.0f))) * 2.0f * ramp : 0.0f;
			Color c(std::min(1.0f, glow), std::min(1.0f, pt.swell * 4.0f), seed * 0.5f, fade);
			Vector2 hf = pt.f * (L * 0.5f), hn = pt.n * (A * 0.5f);
			int i0 = g_body.add(pt.p - hf - hn, Vector2(u0, 0.0f), c);
			int i1 = g_body.add(pt.p + hf - hn, Vector2(u1, 0.0f), c);
			int i2 = g_body.add(pt.p + hf + hn, Vector2(u1, 1.0f), c);
			int i3 = g_body.add(pt.p - hf + hn, Vector2(u0, 1.0f), c);
			g_body.tri(i0, i1, i2);
			g_body.tri(i0, i2, i3);
		}
	} else {
	// Edges, with fold protection: an edge point may not slide backwards past the previous one on its side.
	float period = strip_widths * 2.0f * r;
	Vector2 prev_l, prev_r;
	for (int k = 0; k < m; k++) {
		Vector2 p(g_pts.x[k], g_pts.y[k]);
		Vector2 nrm(g_nx[k], g_ny[k]);
		Vector2 fwd(g_ny[k], -g_nx[k]);
		// The strip may be wider than the body (fringe); its pattern still repeats every strip_widths body widths.
		float half = g_rad[k] * (1.0f + fringe);
		Vector2 el = p - nrm * half;
		Vector2 er = p + nrm * half;
		if (k > 0) {
			if ((prev_l - el).dot(fwd) < 0.0f) el = prev_l;
			if ((prev_r - er).dot(fwd) < 0.0f) er = prev_r;
		}
		prev_l = el;
		prev_r = er;
		float u = -g_along[k] / period;
		Color c(0.0f, std::min(1.0f, g_swell[k] * 4.0f), seed * 0.5f, fade);
		g_body.add(el, Vector2(u, 0.0f), c);
		g_body.add(er, Vector2(u, 1.0f), c);
	}
	// Quads tail first, so where the worm crosses itself the part nearer the head lies on top.
	// A rounded cap closes the tail before them.
	{
		int last = m - 1;
		Vector2 c(g_pts.x[last], g_pts.y[last]);
		Vector2 nrm(g_nx[last], g_ny[last]);
		Vector2 back(-g_ny[last], g_nx[last]);
		float rad = g_rad[last] * (1.0f + fringe);
		float u0 = -g_along[last] / period;
		Color col(0.0f, 0.0f, seed * 0.5f, fade);
		int center = g_body.add(c, Vector2(u0, 0.5f), col);
		const int SEG = 6;
		int prev = -1;
		for (int k = 0; k <= SEG; k++) {
			float ph = PI_F * k / SEG;
			Vector2 d = nrm * std::cos(ph) + back * std::sin(ph);
			int id = g_body.add(c + d * rad, Vector2(u0 - std::sin(ph) * rad / period, 0.5f + 0.5f * std::cos(ph)), col);
			if (prev >= 0) g_body.tri(center, prev, id);
			prev = id;
		}
	}
	for (int q = m - 2; q >= 0; q--) {
		int i = q * 2;
		g_body.tri(i, i + 2, i + 1);
		g_body.tri(i + 1, i + 2, i + 3);
	}
	} // strip

	// Shadow: the same outline nudged down-right (light from the top-left), into the shared shadow mesh.
	if (shadow) {
		Vector2 off(r * 0.22f, r * 0.38f);
		Color sc(0, 0, 0, SHADOW_ALPHA * fade);
		int base = (int)g_shadow.pts.size();
		for (int k = 0; k < m; k++) {
			Vector2 p(g_pts.x[k], g_pts.y[k]);
			Vector2 nrm(g_nx[k], g_ny[k]);
			float rad = g_rad[k] * 1.08f;
			g_shadow.add(p + off - nrm * rad, Vector2(0.5f, 0.0f), sc);
			g_shadow.add(p + off + nrm * rad, Vector2(0.5f, 1.0f), sc);
		}
		for (int q = 0; q < m - 1; q++) {
			int i = base + q * 2;
			g_shadow.tri(i, i + 2, i + 1);
			g_shadow.tri(i + 1, i + 2, i + 3);
		}
	}
	// Boost glow: a soft band just past the body's edge in the skin's glow colour, breathing slowly.
	if (glow_amt > 0.01f) {
		int base = (int)g_glow.pts.size();
		for (int k = 0; k < m; k++) {
			float t = g_along[k] / total;
			float wave = 0.85f + 0.15f * std::sin(g_pts.s[k] * 0.22f - time * 4.2f + seed * 40.0f);
			Color gc(glow_col.r, glow_col.g, glow_col.b, std::min(1.0f, glow_amt * wave * (1.0f - 0.45f * t) * fade));
			Vector2 p(g_pts.x[k], g_pts.y[k]);
			Vector2 nrm(g_nx[k], g_ny[k]);
			float rad = g_rad[k] * 1.45f;
			g_glow.add(p - nrm * rad, Vector2(0.5f, 0.0f), gc);
			g_glow.add(p + nrm * rad, Vector2(0.5f, 1.0f), gc);
		}
		for (int q = 0; q < m - 1; q++) {
			int i = base + q * 2;
			g_glow.tri(i, i + 2, i + 1);
			g_glow.tri(i + 1, i + 2, i + 3);
		}
	}
}

} // namespace

// --- Frame -------------------------------------------------------------------------------------------------------

PackedFloat32Array WormSim::render(float cx, float cy, float scale, float sw, float sh, float alpha) {
	PackedFloat32Array info;
	if (!arena || items.empty()) return info;
	uint64_t t0 = Time::get_singleton()->get_ticks_usec();
	RenderingServer *rs = RenderingServer::get_singleton();
	for (const RID &it : items) rs->canvas_item_clear(it);
	rs->canvas_item_clear(shadow_item);
	rs->canvas_item_clear(glow_item);
	g_shadow.clear();
	g_glow.clear();
	alpha = std::clamp(alpha, 0.0f, 1.0f);
	float hw = sw * 0.5f / scale, hh = sh * 0.5f / scale;
	float left = cx - hw, right = cx + hw, top = cy - hh, bottom = cy + hh;
	float time = arena->clock;
	// Detail decisions use real pixels: the world may render smaller than the screen (play.gd WORLD_HEIGHT).
	float pscale = scale * pixel_scale;
	const auto &snakes = arena->snakes;
	if (visuals.size() < snakes.size()) pre_step();

	// Who is on screen: ghosts first (under everything), then bots, the player last.
	std::vector<Draw> draws;
	for (int g = 0; g < (int)ghosts.size(); g++) {
		const Ghost &gh = ghosts[g];
		if (gh.age >= GHOST_LIFE || gh.x.size() < 2) continue;
		bool seen = false;
		float pad = gh.r * 3.0f;
		for (size_t k = 0; k < gh.x.size(); k += 4)
			if (gh.x[k] + pad >= left && gh.x[k] - pad <= right && gh.y[k] + pad >= top && gh.y[k] - pad <= bottom) { seen = true; break; }
		if (seen) draws.push_back({-1, g, gh.r * pscale, 2});
	}
	std::vector<Draw> live;
	worm::Snake *player = nullptr;
	for (size_t i = 0; i < snakes.size(); i++) {
		worm::Snake *s = snakes[i];
		if (!s->alive || s->length < 2) continue;
		float pad = s->radius() * 2.0f + 40.0f;
		if (s->box_max_x + pad < left || s->box_min_x - pad > right || s->box_max_y + pad < top || s->box_min_y - pad > bottom) continue;
		float rpx = s->radius() * pscale;
		if (rpx < 0.4f) continue;
		if (s->is_player) { player = s; continue; }
		live.push_back({(int)i, -1, rpx, 1});
	}
	int room = (int)items.size() - (int)draws.size() - (player ? 1 : 0);
	if ((int)live.size() > room) {
		std::sort(live.begin(), live.end(), [](const Draw &a, const Draw &b) { return a.rpx > b.rpx; });
		live.resize(std::max(room, 0));
		std::sort(live.begin(), live.end(), [](const Draw &a, const Draw &b) { return a.snake < b.snake; });
	}
	// LOD: the player and the biggest few get everything; tiny worms get the strip only.
	{
		std::vector<int> order(live.size());
		for (size_t k = 0; k < order.size(); k++) order[k] = (int)k;
		std::sort(order.begin(), order.end(), [&](int a, int b) { return live[a].rpx > live[b].rpx; });
		for (size_t k = 0; k < order.size(); k++) {
			Draw &d = live[order[k]];
			d.lod = d.rpx < 5.0f ? 2 : ((int)k < LOD0_COUNT - 1 ? 0 : 1);
		}
	}
	for (const Draw &d : live) draws.push_back(d);
	if (player) draws.push_back({player->id, -1, player->radius() * pscale, 0});

	int vertices = 0, worms = 0, ghost_n = 0;
	int item_i = 0;
	for (const Draw &d : draws) {
		if (item_i >= (int)items.size()) break;
		RID item = items[item_i];
		float r, heading, fade = 1.0f, swell = 1.0f, seed, hop = 0, glow_amt = 0;
		const SkinRef *skin = nullptr;
		const Visual *vis = nullptr;
		float dead_for = -1.0f, aim = 0;
		Color glow_col;
		const float *gulps = nullptr;
		int gulp_count = 0;
		int n;
		if (d.ghost >= 0) {
			const Ghost &gh = ghosts[d.ghost];
			float t = gh.age / GHOST_LIFE;
			n = (int)gh.x.size();
			g_qx.assign(gh.x.begin(), gh.x.end());
			g_qy.assign(gh.y.begin(), gh.y.end());
			r = gh.r;
			heading = gh.heading;
			fade = (1.0f - t) * (1.0f - t) * 0.9f;
			swell = 1.0f + 0.35f * t;
			seed = gh.seed;
			skin = &gh.skin;
			dead_for = gh.age;
			aim = heading;
			ghost_n++;
		} else {
			worm::Snake *s = snakes[d.snake];
			Visual &v = visuals[d.snake];
			n = s->length;
			g_qx.resize(n);
			g_qy.resize(n);
			bool blend = v.plen > 0;
			if (blend) {
				float dx = s->hx - v.phx, dy = s->hy - v.phy;
				if (dx * dx + dy * dy > 400.0f * 400.0f) blend = false; // teleported (revive): don't streak
			}
			for (int k = 0; k < n; k++) {
				if (blend && k < v.plen) {
					g_qx[k] = v.px[k] + (s->bx[k] - v.px[k]) * alpha;
					g_qy[k] = v.py[k] + (s->by[k] - v.py[k]) * alpha;
				} else {
					g_qx[k] = s->bx[k];
					g_qy[k] = s->by[k];
				}
			}
			r = s->radius();
			heading = blend ? lerp_angle(v.pheading, s->heading, alpha) : s->heading;
			seed = v.seed;
			skin = &v.skin;
			vis = &v;
			aim = s->aim;
			hop = v.hop;
			glow_col = v.glow;
			// Boost only: a slim flash in the skin's glow colour. No always-on aura (it washed over the skin art).
			if (d.lod < 2) glow_amt = 0.32f * s->sprint_glow;
			if (d.lod < 2 && !v.gulps.empty()) {
				// Slide the gulps on by the part of a step since the last one.
				g_moved.assign(v.gulps.begin(), v.gulps.end());
				for (size_t k = 0; k < g_moved.size(); k += 2) g_moved[k] += v.gulp_speed * alpha * (1.0f / 60.0f);
				gulps = g_moved.data();
				gulp_count = (int)g_moved.size() / 2;
			}
			worms++;
		}
		Stamp st;
		st.cells = skin->stamp_cells;
		st.stride = skin->stamp_stride;
		st.len = skin->stamp_len;
		st.across = skin->stamp_across;
		st.pattern = skin->stamp_pattern;
		st.plen = skin->stamp_plen;
		st.breath = skin->breath;
		st.tail = skin->stamp_tail;
		st.taper_end = skin->taper_end;
		build_worm(n, r, skin->strip_widths, skin->fringe, pscale, gulps, gulp_count, swell, seed, fade, d.lod, d.ghost < 0 && d.rpx >= 4.0f, glow_amt, glow_col, time, st);
		if (skin->material.is_valid()) rs->canvas_item_set_material(item, skin->material);
		g_body.submit(rs, item, skin->body_tex);
		vertices += (int)g_body.pts.size();
		if (skin->has_face) {
			static const float dead_w[MOODS] = {0, 0, 0, 0, 1};
			static const float idle_w[MOODS] = {1, 0, 0, 0, 0};
			const float *w = vis ? vis->weight : (dead_for >= 0 ? dead_w : idle_w);
			bool blink = vis && vis->blink_left > 0;
			draw_face(item, *skin, Vector2(g_qx[0], g_qy[0]), heading, aim, r * swell, w, vis ? vis->mood_age : dead_for,
					blink, hop, vis ? vis->mouth : 0.0f, vis ? vis->calm : 0.0f, vis ? vis->clock : time, dead_for, fade, seed, d.lod,
					d.ghost < 0 ? snakes[d.snake]->hurt : 0.0f);
		} else if (skin->head_tex.is_valid()) {
			// Placeholder head: a round disc over the strip's front end; pops a little on every bite.
			RID head_tex = skin->head_tex;
			float size = 2.0f * r * skin->head_fit * swell * (1.0f + 0.07f * hop) / HEAD_DISC;
			Vector2 at(g_qx[0], g_qy[0]);
			rs->canvas_item_add_set_transform(item, Transform2D(heading, at));
			rs->canvas_item_add_texture_rect(item, Rect2(-size * 0.5f, -size * 0.5f, size, size), head_tex, false, Color(0.0f, 0.0f, 0.5f + seed * 0.5f, fade));
			rs->canvas_item_add_set_transform(item, Transform2D());
		}
		if (d.ghost < 0) {
			info.push_back((float)d.snake);
			info.push_back(g_qx[0]);
			info.push_back(g_qy[0]);
			info.push_back(heading);
			info.push_back(r);
			info.push_back((float)d.lod);
			info.push_back((float)item_i);
		}
		item_i++;
	}
	g_shadow.submit(rs, shadow_item, shadow_tex);
	g_glow.submit(rs, glow_item, soft_tex);
	vertices += (int)g_shadow.pts.size() + (int)g_glow.pts.size();
	stats[0] = worms;
	stats[1] = ghost_n;
	stats[2] = vertices;
	stats[3] = item_i;
	stats[4] = (int)(Time::get_singleton()->get_ticks_usec() - t0);
	return info;
}

// --- Faces -------------------------------------------------------------------------------------------------------

void WormSim::draw_face(const RID &item, const SkinRef &skin, Vector2 at, float heading, float aim, float r, const float *w,
		float age, bool blink, float hop, float mouth, float calm, float t, float dead_for, float fade, float seed, int lod, float hurt) {
	RenderingServer *rs = RenderingServer::get_singleton();
	constexpr float CANVAS = 512.0f, RAD = 200.0f, PUPIL_REACH = 10.0f;
	bool dead = dead_for >= 0;
	// Squash and stretch: a pop when the mood changes, a chomp while eating, a slow breath otherwise.
	float pop = lod == 0 ? 0.09f * (1.0f - 0.75f * calm) * std::exp(-age * 9.0f) * std::cos(age * 28.0f) : 0.0f;
	float chomp = hop * 0.07f;
	float breath = 0.015f * std::sin(t * 3.1f + seed * 10.0f);
	float k = r * skin.head_fit / RAD;
	float sx = k * (1.0f + pop + chomp + breath), sy = k * (1.0f - pop * 0.6f + chomp * 0.5f + breath);
	Transform2D base = Transform2D(heading, Size2(sx, sy), 0.0f, at) * Transform2D(0.0f, Vector2(-CANVAS * 0.5f, -CANVAS * 0.5f));
	auto layer = [&](int slot, float alpha, const Transform2D &xf) {
		const float *f = skin.face + slot * 6;
		if (alpha <= 0.01f || f[2] <= 0.0f) return false;
		rs->canvas_item_add_set_transform(item, xf);
		if (slot == F_BASE && skin.head_tex.is_valid()) {
			// Code worms: the head disc is its own small texture (one per colour); the face atlas is shared.
			rs->canvas_item_add_texture_rect(item, Rect2(f[4], f[5], f[2], f[3]), skin.head_tex, false,
					Color(hurt, 0.0f, 0.5f + seed * 0.5f, std::min(alpha, 1.0f) * fade));
			return true;
		}
		rs->canvas_item_add_texture_rect_region(item, Rect2(f[4], f[5], f[2], f[3]), skin.face_tex, Rect2(f[0], f[1], f[2] * skin.atlas_scale, f[3] * skin.atlas_scale),
				Color(hurt, 0.0f, 0.5f + seed * 0.5f, std::min(alpha, 1.0f) * fade));
		return true;
	};
	auto has = [&](int slot) { return skin.face[slot * 6 + 2] > 0.0f; };
	// Turns and scales a layer about a pivot on the canvas, then shifts it.
	auto about = [&](Vector2 pivot, float ang, float s, Vector2 shift) {
		return base * Transform2D(ang, Size2(s, s), 0.0f, pivot + shift) * Transform2D(0.0f, -pivot);
	};
	const float *ex = skin.face + F_EXTRA * 6;
	Vector2 extra_pivot(ex[4] + ex[2] * 0.5f, ex[5] + ex[3] * 0.5f);
	layer(F_BASE, 1.0f, base);
	if (lod >= 2) {
		layer(F_EXTRA, 1.0f, base);
		rs->canvas_item_add_set_transform(item, Transform2D());
		return;
	}
	float idle = w[M_IDLE], eat = w[M_EAT], boost = w[M_BOOST], scared = w[M_DANGER], ko = w[M_DEAD];
	if (lod == 1) { idle = 1; eat = boost = scared = 0; ko = dead ? 1.0f : 0.0f; if (dead) idle = 0; }
	// Mouth: chomps while eating, gasps when scared. Without an open-mouth layer the chomp squash does the work.
	float open = std::min(1.0f, scared + (lod == 0 ? mouth : 0.0f) + ko);
	if (has(F_MOUTH_OPEN)) {
		layer(F_MOUTH_OPEN, open, base);
		layer(F_MOUTH_CLOSED, 1.0f - open, base);
	} else {
		layer(F_MOUTH_CLOSED, 1.0f, base);
	}
	if (idle > 0.01f) {
		if (blink && has(F_EYES_CLOSED)) {
			layer(F_EYES_CLOSED, idle, base);
		} else {
			layer(F_EYES_OPEN, idle, base);
			float look = std::remainder(aim - heading, 2.0f * PI_F);
			float reach = PUPIL_REACH * std::min(1.0f, std::fabs(look) * 2.0f + 0.4f);
			Vector2 roam(std::cos(look) * reach + std::sin(t * 0.7f) * 2.0f, std::sin(look) * reach + std::cos(t * 0.9f) * 2.0f);
			layer(F_PUPILS, idle, base * Transform2D(0.0f, roam));
		}
	}
	if (!layer(F_EYES_HAPPY, eat, base)) layer(F_EYES_CLOSED, eat, base);
	if (!layer(F_EYES_ANGRY, boost, base * Transform2D(0.0f, Vector2(0.0f, 2.0f * std::sin(t * 30.0f))))) layer(F_EYES_OPEN, boost, base);
	if (!layer(F_EYES_WIDE, scared, base * Transform2D(0.0f, Vector2(std::sin(t * 47.0f), std::cos(t * 53.0f)) * 2.5f)))
		layer(F_EYES_OPEN, scared, base);
	if (!layer(F_EYES_X, ko, base)) layer(F_EYES_CLOSED, ko, base);
	// The extra (crown, lid...): hops on every bite, rattles while boosting or scared, flies off when knocked out.
	if (dead) {
		float f = std::min(dead_for / 0.5f, 1.0f);
		layer(F_EXTRA, 1.0f - f, about(extra_pivot, f * 5.0f, 1.0f + f * 0.4f, Vector2(-260.0f * f, -140.0f * f + 200.0f * f * f)));
	} else {
		float lift = hop;
		float rattle = std::sin(t * 38.0f) * (0.07f * boost + 0.05f * scared);
		layer(F_EXTRA, 1.0f, about(extra_pivot, rattle, 1.0f + lift * 0.12f, Vector2(-6.0f, -10.0f) * lift));
	}
	rs->canvas_item_add_set_transform(item, Transform2D());
}

void WormSim::render_preview(const RID &item, const PackedVector2Array &pts, float r, const RID &body_tex, float strip_widths,
		const RID &face_tex, const PackedFloat32Array &face, float time, const RID &head_tex, float fringe, const PackedFloat32Array &stamp) {
	RenderingServer *rs = RenderingServer::get_singleton();
	rs->canvas_item_clear(item);
	int n = (int)pts.size();
	if (n < 2) return;
	g_qx.resize(n);
	g_qy.resize(n);
	for (int k = 0; k < n; k++) {
		g_qx[k] = pts[k].x;
		g_qy[k] = pts[k].y;
	}
	// build_worm spaces samples by r * 0.6 world units; the preview points are already in pixels at that spacing.
	g_shadow.clear();
	g_glow.clear();
	SkinRef ps;
	read_stamp(ps, stamp);
	Stamp st;
	st.cells = ps.stamp_cells;
	st.stride = ps.stamp_stride;
	st.len = ps.stamp_len;
	st.across = ps.stamp_across;
	st.pattern = ps.stamp_pattern;
	st.plen = ps.stamp_plen;
	st.breath = ps.breath;
	st.tail = ps.stamp_tail;
	st.taper_end = ps.taper_end;
	build_worm(n, r, strip_widths, std::clamp(fringe, 0.0f, 0.6f), 1.0f, nullptr, 0, 1.0f, 0.37f, 1.0f, 0, false, 0.0f, Color(), time, st);
	g_body.submit(rs, item, body_tex);
	SkinRef skin;
	skin.face_tex = face_tex;
	skin.head_tex = head_tex;
	skin.head_fit = ps.head_fit;
	skin.has_face = face_tex.is_valid() && face.size() >= FACE_SLOTS * 6;
	for (int k = 0; k < FACE_SLOTS * 6 && k < face.size(); k++) skin.face[k] = face[k];
	skin.atlas_scale = face.size() > FACE_SLOTS * 6 ? face[FACE_SLOTS * 6] : 1.0f;
	if (!skin.has_face) return;
	static const float idle_w[MOODS] = {1, 0, 0, 0, 0};
	float heading = std::atan2(g_qy[0] - g_qy[1], g_qx[0] - g_qx[1]);
	bool blink = std::fmod(time, 3.3f) > 3.17f;
	draw_face(item, skin, Vector2(g_qx[0], g_qy[0]), heading, heading + 0.5f * std::sin(time * 0.8f), r, idle_w, 1.0f,
			blink, 0.0f, 0.0f, 0.0f, time, -1.0f, 1.0f, 0.37f, 0);
}

// --- Pellets -----------------------------------------------------------------------------------------------------
// Port of game/pellet_painter.gd's drawing loop (sizes, grow-in/out, bob, halos), batched by texture.

void WormSim::pellet_setup(const TypedArray<RID> &foods, const TypedArray<RID> &flasks, const TypedArray<RID> &treats,
		const RID &coin, const RID &halo, const RID &halo_item, const RID &item_item) {
	pellet_foods.clear();
	pellet_flasks.clear();
	pellet_treats.clear();
	for (int64_t i = 0; i < foods.size(); i++) pellet_foods.push_back(foods[i]);
	for (int64_t i = 0; i < flasks.size(); i++) pellet_flasks.push_back(flasks[i]);
	for (int64_t i = 0; i < treats.size(); i++) pellet_treats.push_back(treats[i]);
	pellet_coin = coin;
	pellet_halo = halo;
	pellet_halo_item = halo_item;
	pellet_item = item_item;
}

namespace {
constexpr float ITEM_FILL = 0.88f;

inline float pellet_size(int kind, float worth) {
	switch (kind) {
		case worm::FOOD: return 46.0f + 6.0f * std::log(worth + 1.0f);
		case worm::DROP: return std::min(104.0f, 48.0f + 11.0f * std::log(worth + 1.0f));
		case worm::COIN: return 72.0f;
		case worm::FLASK: return 88.0f;
		default: return 78.0f;
	}
}

struct Bucket {
	RID tex;
	Mesh mesh;
};
std::vector<Bucket> *g_buckets = nullptr;

// A quad turned by `angle` (art drawn facing down turns to face angle + PI/2).
inline void rquad(Mesh &m, float x, float y, float hw, float hh, float angle, Color c) {
	float cs = std::cos(angle), sn = std::sin(angle);
	auto at = [&](float u, float v) { return Vector2(x + u * cs - v * sn, y + u * sn + v * cs); };
	int a = m.add(at(-hw, -hh), Vector2(0, 0), c);
	m.add(at(hw, -hh), Vector2(1, 0), c);
	m.add(at(hw, hh), Vector2(1, 1), c);
	m.add(at(-hw, hh), Vector2(0, 1), c);
	m.tri(a, a + 1, a + 2);
	m.tri(a, a + 2, a + 3);
}

inline void quad(Mesh &m, float x, float y, float hw, float hh, Color c) {
	int a = m.add(Vector2(x - hw, y - hh), Vector2(0, 0), c);
	m.add(Vector2(x + hw, y - hh), Vector2(1, 0), c);
	m.add(Vector2(x + hw, y + hh), Vector2(1, 1), c);
	m.add(Vector2(x - hw, y + hh), Vector2(0, 1), c);
	m.tri(a, a + 1, a + 2);
	m.tri(a, a + 2, a + 3);
}
} // namespace

int WormSim::render_pellets(float cx, float cy, float scale, float sw, float sh) {
	if (!arena || !pellet_item.is_valid()) return 0;
	RenderingServer *rs = RenderingServer::get_singleton();
	rs->canvas_item_clear(pellet_halo_item);
	rs->canvas_item_clear(pellet_item);
	if (!g_buckets) g_buckets = new std::vector<Bucket>();
	std::vector<Bucket> &buckets = *g_buckets;
	for (Bucket &b : buckets) b.mesh.clear();
	Mesh &halos = meshes(1); // the shadow buffer is free between worm renders
	halos.clear();
	float pad = 160.0f;
	float hw = sw * 0.5f / scale + pad, hh = sh * 0.5f / scale + pad;
	float left = cx - hw, right = cx + hw, top = cy - hh, bottom = cy + hh;
	worm::Pantry &p = arena->pantry;
	float now = arena->clock;
	int drawn = 0;
	// One bucket per texture, found through a (kind, art) table instead of a search per pellet.
	static int slot_of[worm::MORSEL_COUNT * 64];
	for (int &k : slot_of) k = -1;
	auto bucket_for = [&](int kind, int art, const RID &tex) -> Mesh & {
		int &slot = slot_of[kind * 64 + (art & 63)];
		if (slot < 0) {
			for (size_t b = 0; b < buckets.size() && slot < 0; b++)
				if (buckets[b].tex == tex) slot = (int)b;
			if (slot < 0) {
				buckets.push_back(Bucket{tex, Mesh()});
				slot = (int)buckets.size() - 1;
			}
		}
		return buckets[slot].mesh;
	};
	float pscale = scale * pixel_scale;
	const Color white(1, 1, 1, 1), halo_col(1, 1, 1, 200.0f / 255.0f);
	p.for_each_near(cx, cy, std::max(hw, hh), [&](int i) {
		if (!p.live[i]) return;
		float x = p.x[i], y = p.y[i];
		if (x < left || x > right || y < top || y > bottom) return;
		int kind = p.kind[i], art = p.art[i];
		float worth = p.worth[i];
		float grow = std::min(1.0f, (now - p.born_at[i]) / worm::tune::PELLET_GROW_IN);
		float expire = p.expire_at[i] > 1.0e30f ? 1.0e9f : p.expire_at[i];
		float left_t = expire - now;
		if (left_t < 2.0f) grow *= std::max(0.0f, left_t / 2.0f);
		float wob = p.wobble[i];
		float bob = std::sin(now * 2.2f + wob);
		float halo = 0, phase = 0;
		if (kind == worm::DROP) { halo = pellet_size(kind, worth) * 1.5f * grow; phase = now + wob; }
		if (kind == worm::FLASK && art == worm::FEAST10) { halo = 250.0f * grow; phase = now * 2.0f; }
		if (kind == worm::TREAT) { halo = pellet_size(kind, 0.0f) * 1.6f * grow; phase = now + wob; }
		if (halo > 0 && pellet_halo.is_valid()) {
			float s = halo * 0.5f * (0.94f + 0.06f * std::sin(phase * 3.0f));
			if (s * pscale >= 2.5f) quad(halos, x, y, s, s, halo_col);
		}
		RID tex;
		if (kind == worm::FOOD || kind == worm::DROP) { if (art < (int)pellet_foods.size()) tex = pellet_foods[art]; }
		else if (kind == worm::COIN) tex = pellet_coin;
		else if (kind == worm::FLASK) { if (art < (int)pellet_flasks.size()) tex = pellet_flasks[art]; }
		else if (art < (int)pellet_treats.size()) tex = pellet_treats[art];
		if (!tex.is_valid()) return;
		float half = pellet_size(kind, worth) * 0.5f / ITEM_FILL * grow;
		if (half * pscale < 1.2f) return;
		if (kind == worm::FOOD && arena->critters_on && arena->critter_move[art] != worm::Arena::STILL) {
			// Walking food faces where it goes, with a little waddle.
			float ang = p.dir[i] - PI_F * 0.5f + std::sin(now * 14.0f + wob) * 0.12f;
			rquad(bucket_for(kind, art, tex), x, y, half, half, ang, white);
			drawn++;
			return;
		}
		// The wobble is a gentle squash, not a turn, so every pellet of a texture stays in one batch.
		float sq = 1.0f + bob * 6.0f * 0.006f;
		quad(bucket_for(kind, art, tex), x, y + bob * 3.0f, half * sq, half / sq, white);
		drawn++;
	});
	halos.submit(rs, pellet_halo_item, pellet_halo);
	for (Bucket &b : buckets) b.mesh.submit(rs, pellet_item, b.tex);
	return drawn;
}

// --- Placeholder art ---------------------------------------------------------------------------------------------

Ref<Image> WormSim::make_strip(const PackedColorArray &colors, int pattern, int band, int width, int height) {
	Ref<Image> img = Image::create_empty(width, height, false, Image::FORMAT_RGBA8);
	int nc = std::max(1, (int)colors.size());
	// Bands: a whole number of colour cycles per strip so it repeats seamlessly; ~2 bands per body width.
	int bands = nc * std::max(1, (int)std::lround(8.0 / nc));
	(void)band;
	for (int x = 0; x < width; x++) {
		float u = (float)x / width;
		Color base;
		if (pattern == 0 && nc > 1) {
			base = colors[(int)(u * bands) % nc];
		} else {
			// Fade: smooth there-and-back through the colours, seamless at the ends.
			float t = 0.5f - 0.5f * std::cos(u * 2.0f * PI_F);
			float f = t * (nc - 1);
			int a = std::min((int)f, nc - 1), b = std::min(a + 1, nc - 1);
			base = colors[a].lerp(colors[b], f - a);
		}
		for (int y = 0; y < height; y++) {
			// Camera-lit tube: highlight down the middle, darker toward both edges, soft dark outline.
			float v = ((y + 0.5f) / height) * 2.0f - 1.0f;
			float e = std::fabs(v);
			float shade = 1.12f - 0.42f * e * e;
			Color c(base.r * shade, base.g * shade, base.b * shade, 1.0f);
			float hl = std::max(0.0f, 1.0f - std::fabs(v) / 0.22f);
			c = c.lerp(Color(1, 1, 1), 0.22f * hl * hl);
			if (e > 0.86f) c = c.lerp(Color(base.r * 0.45f, base.g * 0.45f, base.b * 0.45f), std::min(1.0f, (e - 0.86f) / 0.05f));
			c.a = std::clamp((1.0f - e) * height * 0.5f, 0.0f, 1.0f);
			img->set_pixel(x, y, c);
		}
	}
	return img;
}

Ref<Image> WormSim::make_head(const Color &a, const Color &b, int size) {
	Ref<Image> img = Image::create_empty(size, size, false, Image::FORMAT_RGBA8);
	float c = size * 0.5f, rad = size * HEAD_DISC * 0.5f;
	Color edge(a.r * 0.45f, a.g * 0.45f, a.b * 0.45f);
	// Eyes near the front (+X), mirrored across the middle line.
	float ex = c + rad * 0.38f, ey = rad * 0.42f, er = rad * 0.3f, pr = er * 0.55f;
	for (int y = 0; y < size; y++) {
		for (int x = 0; x < size; x++) {
			float dx = x + 0.5f - c, dy = y + 0.5f - c;
			float d = std::sqrt(dx * dx + dy * dy);
			if (d > rad + 1.0f) { img->set_pixel(x, y, Color(0, 0, 0, 0)); continue; }
			float e = d / rad;
			float shade = 1.14f - 0.4f * e * e;
			Color col(a.r * shade, a.g * shade, a.b * shade, 1.0f);
			col = col.lerp(b, 0.15f * std::max(0.0f, dx / rad));
			float hl = std::max(0.0f, 1.0f - d / (rad * 0.35f));
			col = col.lerp(Color(1, 1, 1), 0.2f * hl * hl);
			if (e > 0.9f) col = col.lerp(edge, std::min(1.0f, (e - 0.9f) / 0.05f));
			for (int side = -1; side <= 1; side += 2) {
				float ox = x + 0.5f - ex, oy = y + 0.5f - (c + side * ey);
				float de = std::sqrt(ox * ox + oy * oy);
				if (de < er + 1.0f) {
					float k = std::clamp(er + 1.0f - de, 0.0f, 1.0f);
					Color eye = de > er - 1.5f ? edge : Color(1, 1, 1);
					float px = ox - er * 0.35f, py = oy;
					float dp = std::sqrt(px * px + py * py);
					if (dp < pr) eye = Color(0.07f, 0.07f, 0.1f);
					if (std::sqrt((px - pr * 0.3f) * (px - pr * 0.3f) + (py + pr * 0.35f) * (py + pr * 0.35f)) < pr * 0.3f) eye = Color(1, 1, 1);
					col = col.lerp(eye, k);
				}
			}
			col.a = std::clamp(rad + 1.0f - d, 0.0f, 1.0f);
			img->set_pixel(x, y, col);
		}
	}
	return img;
}
