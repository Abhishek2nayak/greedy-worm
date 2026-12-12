// Line-for-line port of the Kotlin sim package. Comments that explain a rule live in the Kotlin source.
#include "sim.h"

namespace worm {

using namespace tune;
using mathx::d2;
using mathx::dist;

// --- Perk / Treat ----------------------------------------------------------------------------------------------

const float PERK_SECONDS[PERK_COUNT] = {12, 8, 6, 15, 20, 9, 6, 6};
static const int PERK_ROLL[PERK_COUNT] = {6, 5, 6, 3, 2, 3, 0, 4};

int random_perk(Rng &rng) {
	int total = 0;
	for (int r : PERK_ROLL) total += r;
	int pick = rng.next_int(total);
	for (int p = 0; p < PERK_COUNT; p++) {
		if (pick < PERK_ROLL[p]) return p;
		pick -= PERK_ROLL[p];
	}
	return MAGNET;
}

const float TREAT_WORTH[TREAT_COUNT] = {30, 12, 6, 8, 8, 8, 4, 6, 5, 60, 6, 6, 6, 10, 4};
const int TREAT_PERK[TREAT_COUNT] = {-1, AGILITY, TURBO, MAGNET, -1, TURBO, FEAST5, EAGLE_EYE, -1, -1, RADAR, MAGNET, SHIELD, -1, -1};
const float TREAT_PERK_SECONDS[TREAT_COUNT] = {0, 6, 4, 6, 0, 5, 6, 10, 0, 0, 10, 8, 4, 0, 0};
const int TREAT_COINS[TREAT_COUNT] = {0, 0, 0, 0, 5, 0, 0, 0, 0, 0, 0, 0, 0, 3, 0};
static const int TREAT_ROLL[TREAT_COUNT] = {4, 4, 3, 3, 2, 1, 2, 2, 2, 2, 2, 2, 2, 3, 1};

int random_treat(Rng &rng) {
	int total = 0;
	for (int r : TREAT_ROLL) total += r;
	int pick = rng.next_int(total);
	for (int t = 0; t < TREAT_COUNT; t++) {
		if (pick < TREAT_ROLL[t]) return t;
		pick -= TREAT_ROLL[t];
	}
	return 0;
}

// --- Looks -----------------------------------------------------------------------------------------------------

static const float SNOUTS[53] = {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1.2f, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
	0, 0, 0, 0.9f, 0.73f, 0.4f, 0.9f, 0.53f, 0.9f, 0.32f, 0.9f, 0.53f, 0.9f, 0.9f, 1.16f, 1.41f, 0.61f, 0, 0,
	0, 0, 0, 0, 0, 0};
float g_custom_snout = 0.0f;
static const int READY[15] = {32, 46, 33, 31, 36, 40, 43, 0, 1, 47, 48, 49, 50, 51, 52};
const int BOSS_LOOKS[5] = {40, 43, 44, 45, 36};
static const uint32_t WILD[12] = {0xFFFF6B6B, 0xFFFFA94D, 0xFFFFD43B, 0xFF8CE99A, 0xFF38D9A9, 0xFF4DABF7, 0xFF748FFC,
	0xFFDA77F2, 0xFFF783AC, 0xFFE9ECEF, 0xFF495057, 0xFF20C997};
static const int WILD_MARKS[6] = {1, 1, 2, 3, 4, 0};

float look_snout(int id) {
	if (id == 100) return g_custom_snout;
	return (id >= 0 && id < 53) ? SNOUTS[id] : 0.0f;
}

LookRef look_by_id(int id) {
	LookRef l;
	l.id = (id == 100 || (id >= 0 && id < 53)) ? id : 0;
	l.snout = look_snout(l.id);
	return l;
}

LookRef look_wild(Rng &rng) {
	if (rng.next_float() < 0.35f) return look_by_id(READY[rng.next_int(15)]);
	uint32_t a = WILD[rng.next_int(12)];
	uint32_t b = WILD[rng.next_int(12)];
	if (b == a) {
		int ia = 0;
		for (int i = 0; i < 12; i++) if (WILD[i] == a) { ia = i; break; }
		b = WILD[(ia + 3) % 12];
	}
	LookRef l;
	l.id = -1;
	l.a = a;
	l.b = b;
	l.marks = WILD_MARKS[rng.next_int(6)];
	if (rng.next_bool()) {
		l.pattern = 0;
		l.band = 2 + rng.next_int(3);
	} else {
		l.pattern = 1;
		l.band = 3;
	}
	l.snout = 0;
	return l;
}

static const char *MOODS[] = {"Zesty", "Sneaky", "Hungry", "Wobbly", "Turbo", "Sleepy", "Crispy", "Jolly", "Spicy", "Fuzzy",
	"Mighty", "Lucky", "Grumpy", "Sparkly", "Cosmic", "Silent", "Bouncy", "Rusty", "Swift", "Tiny"};
static const char *CRITTERS[] = {"Noodle", "Pretzel", "Comet", "Pickle", "Taco", "Wiggle", "Mango", "Biscuit", "Pebble",
	"Dumpling", "Rocket", "Waffle", "Nugget", "Bean", "Sprout", "Zigzag", "Muffin", "Pepper", "Gecko", "Ribbon"};
static const char *TITLES[] = {"Captain", "Lord", "Agent", "Doctor", "Professor", "Sir", "Lady", "Chef"};
static const char *STARTS[] = {"Zor", "Kip", "Mo", "Lu", "Ra", "Vee", "Tam", "Jo", "Nix", "Bo", "Sa", "Ki"};
static const char *ENDS[] = {"bo", "zy", "ra", "lix", "mo", "ni", "tek", "va", "rp", "lo", "ki", "dan"};

std::string nickname(Rng &rng) {
	switch (rng.next_int(10)) {
		case 0: case 1: case 2: case 3:
			return std::string(MOODS[rng.next_int(20)]) + " " + CRITTERS[rng.next_int(20)];
		case 4: case 5:
			return std::string(TITLES[rng.next_int(8)]) + " " + CRITTERS[rng.next_int(20)];
		case 6: case 7: {
			std::string n = std::string(STARTS[rng.next_int(12)]) + ENDS[rng.next_int(12)];
			return rng.next_bool() ? n : n + "_" + std::to_string(10 + rng.next_int(90));
		}
		default:
			return std::string(CRITTERS[rng.next_int(20)]) + "Lord" + std::to_string(rng.next_int(9) + 1);
	}
}

// --- Snake -----------------------------------------------------------------------------------------------------

Snake::Snake(int id, std::string name, LookRef look, bool player)
	: id(id), name(std::move(name)), look(look), is_player(player), tx(TRAIL_CAPACITY), ty(TRAIL_CAPACITY) {
	std::fill(std::begin(perks), std::end(perks), 0.0f);
	std::fill(std::begin(bx), std::end(bx), 0.0f);
	std::fill(std::begin(by), std::end(by), 0.0f);
}

float Snake::speed() const {
	float v = sprinting() ? SPRINT_SPEED : CRUISE_SPEED;
	if (has(TURBO)) v *= TURBO_FACTOR;
	return v;
}

float Snake::eat_reach() const {
	return BASE_RADIUS * std::min(girth, slim_girth(mass)) * (is_player ? EAT_REACH : BOT_EAT_REACH) * (has(MAGNET) ? MAGNET_REACH : 1.0f);
}

void Snake::spawn(float x, float y, float dir, float start_mass) {
	alive = true;
	hx = x;
	hy = y;
	heading = dir;
	aim = dir;
	wants_sprint = false;
	mass = start_mass;
	girth = tune::girth(mass);
	length_f = segments_for_f(mass);
	length = segments_for(mass);
	tail_t = 1.0f;
	std::fill(std::begin(perks), std::end(perks), 0.0f);
	guard = SPAWN_GUARD;
	kills = coins = morsels = 0;
	eaten = spent = alive_for = 0;
	big_bites = 0;
	peak_mass = mass;
	sprint_glow = 0;
	hurt = 0;
	lay_trail();
	rebuild_body();
	rebuild_box();
	box_tick = 1;
}

void Snake::revive(float x, float y, float dir, float kept_mass) {
	int k = kills, c = coins, m = morsels;
	float t = alive_for, best = peak_mass;
	spawn(x, y, dir, kept_mass);
	kills = k;
	coins = c;
	morsels = m;
	alive_for = t;
	peak_mass = std::max(best, kept_mass);
}

float Snake::cut_by(float share) {
	share = mathx::clamp(share, 0.0f, 1.0f);
	float kept = std::max(10.0f, mass * (1.0f - share));
	float lost = std::max(0.0f, mass - kept);
	if (lost <= 0) return 0.0f;
	mass = kept;
	length_f = segments_for_f(mass);
	length = segments_for(mass);
	tail_t = 1.0f;
	rebuild_body();
	rebuild_box();
	return lost;
}

void Snake::push_inside(float limit) {
	float dx = hx - CENTER, dy = hy - CENTER;
	float d = std::sqrt(dx * dx + dy * dy);
	if (d <= limit || d < 1e-3f) return;
	float nx = dx / d, ny = dy / d;
	hx = CENTER + nx * limit;
	hy = CENTER + ny * limit;
	float vx = std::cos(heading), vy = std::sin(heading);
	float out = vx * nx + vy * ny;
	if (out > 0) {
		vx -= 2 * out * nx;
		vy -= 2 * out * ny;
		heading = std::atan2(vy, vx);
		aim = heading;
	}
}

float Snake::advance(float dt) {
	alive_for += dt;
	if (guard > 0) guard = std::max(0.0f, guard - dt);
	for (float &p : perks) if (p > 0) p = std::max(0.0f, p - dt);

	float agile = has(AGILITY) ? AGILITY_FACTOR : 1.0f;
	heading = mathx::turn_toward(heading, aim, turn_rate(mass) * agile * dt);

	float v = speed();
	hx += std::cos(heading) * v * dt;
	hy += std::sin(heading) * v * dt;

	float burned = 0;
	if (sprinting()) {
		burned = std::max(0.0f, std::min(mass - SPRINT_MIN_MASS * 0.5f, sprint_burn(mass) * dt));
		mass -= burned;
		spent += burned;
	}
	sprint_glow = mathx::approach(sprint_glow, sprinting() ? 1.0f : 0.0f, dt * 4.0f);
	pulse = std::fmod(pulse + dt * (sprinting() ? 9.0f : 4.0f), TAU_F);

	girth = mathx::ease(girth, tune::girth(mass), 3.0f, dt);
	grow_tail(v * dt, dt);

	float step = spacing(radius()) * 0.5f;
	if (d2(hx, hy, tx[newest], ty[newest]) >= step * step) push(hx, hy);
	rebuild_body();
	if (box_tick == 0) rebuild_box();
	box_tick = (box_tick + 1) % BOX_EVERY;
	if (mass > peak_mass) peak_mass = mass;
	return burned;
}

void Snake::grow_tail(float moved, float dt) {
	float gap = spacing(radius());
	float want = segments_for_f(mass);
	float cap = moved / gap * TAIL_GROW + TAIL_GROW_MIN * dt;
	length_f += mathx::clamp(want - length_f, -cap, cap);
	int whole = std::clamp((int)length_f, MIN_SEGMENTS, MAX_SEGMENTS);
	float frac = length_f - whole;
	if (frac > 1e-3f && whole < MAX_SEGMENTS) {
		length = whole + 1;
		tail_t = frac;
	} else {
		length = whole;
		tail_t = 1.0f;
	}
}

void Snake::rebuild_box() {
	float x0 = bx[0], x1 = x0, y0 = by[0], y1 = y0;
	for (int i = 1; i < length; i++) {
		float px = bx[i], py = by[i];
		if (px < x0) x0 = px; else if (px > x1) x1 = px;
		if (py < y0) y0 = py; else if (py > y1) y1 = py;
	}
	float r = radius();
	box_min_x = x0 - r;
	box_max_x = x1 + r;
	box_min_y = y0 - r;
	box_max_y = y1 + r;
}

void Snake::lay_trail() {
	float step = spacing(radius()) * 0.5f;
	int count = std::min(TRAIL_CAPACITY, length * 2 + 8);
	float cx = std::cos(heading), cy = std::sin(heading);
	for (int j = 0; j < count; j++) {
		int slot = count - 1 - j;
		tx[slot] = hx - cx * step * j;
		ty[slot] = hy - cy * step * j;
	}
	newest = count - 1;
	stored = count;
}

void Snake::push(float x, float y) {
	newest = (newest + 1) % TRAIL_CAPACITY;
	tx[newest] = x;
	ty[newest] = y;
	if (stored < TRAIL_CAPACITY) stored++;
}

void Snake::rebuild_body() {
	float gap = spacing(radius());
	int last = length - 1;
	bx[0] = hx;
	by[0] = hy;
	int placed = 1;
	float need = placed == last ? gap * tail_t : gap;
	float ax = hx, ay = hy;
	int used = 0;
	float back_x = -std::cos(heading), back_y = -std::sin(heading);
	while (used < stored && placed < length) {
		int slot = (newest - used + TRAIL_CAPACITY) % TRAIL_CAPACITY;
		float qx = tx[slot], qy = ty[slot];
		float run = std::sqrt(d2(ax, ay, qx, qy));
		if (run > 1e-3f) {
			back_x = (qx - ax) / run;
			back_y = (qy - ay) / run;
		}
		while (run >= need && placed < length) {
			float t = need / run;
			ax += (qx - ax) * t;
			ay += (qy - ay) * t;
			bx[placed] = ax;
			by[placed] = ay;
			placed++;
			run -= need;
			need = placed == last ? gap * tail_t : gap;
		}
		if (placed < length) {
			need -= run;
			ax = qx;
			ay = qy;
		}
		used++;
	}
	if (placed < length && placed >= 2) {
		float dx = bx[placed - 2] - bx[placed - 1], dy = by[placed - 2] - by[placed - 1];
		float d = std::sqrt(dx * dx + dy * dy);
		if (d > 1e-3f) {
			back_x = -dx / d;
			back_y = -dy / d;
		}
	}
	while (placed < length) {
		ax += back_x * need;
		ay += back_y * need;
		bx[placed] = ax;
		by[placed] = ay;
		placed++;
		need = placed == last ? gap * tail_t : gap;
	}
}

// --- Pantry ----------------------------------------------------------------------------------------------------

Pantry::Pantry(int cap)
	: capacity(cap), x(cap), y(cap), worth(cap), born_at(cap), expire_at(cap), wobble(cap), dir(cap), art(cap), live(cap), kind(cap) {
	cols = (int)(ARENA_SIZE / CELL) + 1;
	first_in.assign(cols * cols, -1);
	cell_of.assign(cap, 0);
	next.assign(cap, -1);
	prev.assign(cap, -1);
	free_list.assign(cap, 0);
	expiring.assign(cap, 0);
	clear();
}

void Pantry::clear() {
	std::fill(first_in.begin(), first_in.end(), -1);
	std::fill(live.begin(), live.end(), 0);
	std::fill(std::begin(counts), std::end(counts), 0);
	for (int i = 0; i < capacity; i++) free_list[i] = capacity - 1 - i;
	free_top = capacity;
	expiring_count = 0;
	size = 0;
}

int Pantry::add(float px, float py, int k, int art_index, float value, float now, float life, float phase) {
	if (free_top == 0) return -1;
	int i = free_list[--free_top];
	x[i] = px;
	y[i] = py;
	kind[i] = k;
	art[i] = art_index;
	worth[i] = value;
	born_at[i] = now;
	expire_at[i] = life <= 0 ? 3.0e38f : now + life;
	wobble[i] = phase;
	dir[i] = phase;
	live[i] = 1;
	link(i, cell_index(px, py));
	counts[k]++;
	size++;
	if (life > 0) expiring[expiring_count++] = i;
	return i;
}

void Pantry::remove(int i) {
	if (!live[i]) return;
	unlink(i);
	live[i] = 0;
	counts[kind[i]]--;
	size--;
	free_list[free_top++] = i;
}

void Pantry::relocate(int i, float nx, float ny) {
	x[i] = nx;
	y[i] = ny;
	int c = cell_index(nx, ny);
	if (c != cell_of[i]) {
		unlink(i);
		link(i, c);
	}
}

void Pantry::sweep_expired(float now) {
	int w = 0;
	for (int r = 0; r < expiring_count; r++) {
		int i = expiring[r];
		if (!live[i]) continue;
		if (expire_at[i] <= now) remove(i); else expiring[w++] = i;
	}
	expiring_count = w;
}

void Pantry::link(int i, int c) {
	cell_of[i] = c;
	int h = first_in[c];
	next[i] = h;
	prev[i] = -1;
	if (h != -1) prev[h] = i;
	first_in[c] = i;
}

void Pantry::unlink(int i) {
	int c = cell_of[i], p = prev[i], n = next[i];
	if (p != -1) next[p] = n; else first_in[c] = n;
	if (n != -1) prev[n] = p;
}

// --- BodyIndex -------------------------------------------------------------------------------------------------

BodyIndex::BodyIndex() {
	cols = (int)(ARENA_SIZE / CELL) + 1;
	first_in.assign(cols * cols, -1);
	touched.assign(cols * cols, 0);
	int cap = 4096;
	px.resize(cap); py.resize(cap); pr.resize(cap); owner.resize(cap); part.resize(cap); next.resize(cap);
}

void BodyIndex::rebuild(const std::vector<Snake *> &snakes) {
	for (int t = 0; t < touched_count; t++) first_in[touched[t]] = -1;
	touched_count = 0;
	used = 0;
	widest = BASE_RADIUS;
	for (Snake *s : snakes) {
		if (!s->alive) continue;
		float r = s->radius();
		if (r > widest) widest = r;
		for (int k = 0; k < s->length; k++) insert(s, k, s->bx[k], s->by[k], r);
	}
}

void BodyIndex::insert(Snake *s, int k, float x, float y, float r) {
	if (used == (int)px.size()) {
		size_t cap = px.size() * 2;
		px.resize(cap); py.resize(cap); pr.resize(cap); owner.resize(cap); part.resize(cap); next.resize(cap);
	}
	int i = used++;
	px[i] = x;
	py[i] = y;
	pr[i] = r;
	owner[i] = s;
	part[i] = k;
	int c = col(y) * cols + col(x);
	if (first_in[c] == -1) touched[touched_count++] = c;
	next[i] = first_in[c];
	first_in[c] = i;
}

// --- Feed ------------------------------------------------------------------------------------------------------

Happening &Feed::post(int beat, int who) {
	if (size == (int)pool.size()) pool.emplace_back();
	Happening &h = pool[size++];
	h.beat = beat;
	h.who = who;
	h.other = -1;
	h.amount = 0;
	h.label.clear();
	h.perk = -1;
	return h;
}

// --- Zone / RedZone --------------------------------------------------------------------------------------------

const float Zone::RADII[8] = {ARENA_RADIUS, 9500, 6000, 3600, 2000, 1000, 450, 0};
const float Zone::HOLD[7] = {25, 20, 18, 15, 14, 12, 10};
const float Zone::SHRINK[7] = {25, 22, 20, 18, 15, 14, 18};

void Zone::reset() {
	x = CENTER;
	y = CENTER;
	r = RADII[0];
	stage = 0;
	shrinking = false;
	phase_left = HOLD[0];
	plan_next();
}

bool Zone::step(float dt) {
	if (closed()) return false;
	phase_left -= dt;
	if (shrinking) {
		float t = mathx::clamp(1.0f - phase_left / SHRINK[stage], 0.0f, 1.0f);
		x = from_x + (next_x - from_x) * t;
		y = from_y + (next_y - from_y) * t;
		r = from_r + (next_r - from_r) * t;
		if (phase_left <= 0) {
			x = next_x;
			y = next_y;
			r = next_r;
			stage++;
			shrinking = false;
			if (!closed()) {
				phase_left = HOLD[stage];
				plan_next();
			}
		}
		return false;
	}
	if (phase_left > 0) return false;
	shrinking = true;
	from_x = x;
	from_y = y;
	from_r = r;
	phase_left = SHRINK[stage];
	return true;
}

void Zone::plan_next() {
	next_r = RADII[stage + 1];
	float room = (r - next_r) * 0.75f;
	float a = rng->next_float() * TAU_F;
	float d = std::sqrt(rng->next_float()) * room;
	next_x = x + std::cos(a) * d;
	next_y = y + std::sin(a) * d;
}

RedZone::Event RedZone::step(float dt, float px, float py, float player_radius, bool player_alive) {
	left -= dt;
	if (left > 0) return NONE;
	switch (phase) {
		case IDLE:
			if (!player_alive) {
				left = 5.0f;
				return NONE;
			}
			place(px, py, player_radius);
			phase = WARN;
			left = WARN_SECONDS;
			return WARNED;
		case WARN:
			phase = ARMED;
			left = ARMED_SECONDS;
			return ARMED_EV;
		default:
			phase = IDLE;
			left = EVERY_MIN + rng->next_float() * EVERY_SPREAD;
			return BLAST;
	}
}

void RedZone::place(float px, float py, float player_radius) {
	r = R_MIN + rng->next_float() * (R_MAX - R_MIN) + player_radius * R_PER_RADIUS;
	// v16: it used to be centred 0.45..1.05 radii from the player, so the player nearly always started inside it.
	// Now it lands at a random spot nearby with its edge 250..1500 away: on or near screen (the bait is a choice),
	// never on top of the player.
	float cx = px, cy = py;
	for (int attempt = 0; attempt < 8; attempt++) {
		float a = rng->next_float() * TAU_F;
		float d = r + 250.0f + rng->next_float() * 1250.0f;
		cx = px + std::cos(a) * d;
		cy = py + std::sin(a) * d;
		// Kept inside the arena; near the wall that can pull it back towards the player, so then try another side.
		float lim = ARENA_RADIUS - r - 200.0f;
		float dx = cx - CENTER, dy = cy - CENTER;
		float dd = std::sqrt(dx * dx + dy * dy);
		if (dd > lim && dd > 1.0f) {
			cx = CENTER + dx / dd * lim;
			cy = CENTER + dy / dd * lim;
		}
		if (mathx::dist(cx, cy, px, py) > r + 150.0f) break;
	}
	x = cx;
	y = cy;
}

// --- Pilot -----------------------------------------------------------------------------------------------------

static const float TRAIT_STEP[3] = {10, 5, 5};
enum { LOOK_DROPS, LOOK_LOOT, LOOK_FOOD };
static constexpr float ZONE_MARGIN = 250.0f, GLUTTON_STAYS = 2.2f, ZONE_OUTSIDE_PUSH = 4.0f;

Pilot::Pilot(Rng *rng) : rng(rng) { roll_personality(); }

void Pilot::roll_personality() {
	float u = rng->next_float();
	kind = u < 0.6f ? COMMON : (u < 0.85f ? GLUTTON : BULLY);
	switch (kind) {
		case COMMON: roll(100, 300, 100, 150, 35, 60); break;
		case GLUTTON: roll(100, 300, 80, 120, 35, 60); break;
		case BULLY: roll(150, 300, 100, 150, 45, 60); break;
	}
	sharp = rng->next_float() < SHARP_SHARE;
	if (sharp) {
		trait[0] = std::max(trait[0], 250.0f);
		trait_max[0] = std::max(trait_max[0], 400.0f);
		trait[1] = std::max(trait[1], 130.0f);
		trait_max[1] = std::max(trait_max[1], 180.0f);
	}
	trait_cursor = 0;
	respawn();
}

void Pilot::roll(float a0, float a1, float b0, float b1, float c0, float c1) {
	trait[0] = a0 + rng->next_float() * (a1 - a0);
	trait[1] = b0 + rng->next_float() * (b1 - b0);
	trait[2] = c0 + rng->next_float() * (c1 - c0);
	trait_max[0] = a1;
	trait_max[1] = b1;
	trait_max[2] = c1;
}

void Pilot::respawn() {
	need_target = true;
	wandering = chasing = false;
	rest_left = sprint_left = 0;
	goal_pellet = -1;
	recheck_left = 0;
	force_on = false;
	force_x = force_y = 0;
}

void Pilot::drop(Arena &arena) {
	stop_hunting(arena);
	int k = trait_cursor;
	trait[k] = std::min(trait_max[k], trait[k] + 1.0f + rng->next_float() * (TRAIT_STEP[k] - 1.0f));
	trait_cursor = (k + 1) % 3;
}

void Pilot::hunt(Arena &arena, float seconds) {
	if (!hunting) {
		hunting = true;
		arena.chasers++;
	}
	hunt_left = seconds;
}

void Pilot::stop_hunting(Arena &arena) {
	if (!hunting) return;
	hunting = false;
	arena.chasers--;
}

void Pilot::steer(Arena &arena, Snake &me, float dt) {
	if (hunting) {
		hunt_left -= dt;
		if (hunt_left <= 0) stop_hunting(arena);
	}
	recheck_left -= dt;
	if (recheck_left <= 0) {
		recheck_left = BOT_RECHECK;
		Pantry &p = arena.pantry;
		int g = goal_pellet;
		if (g >= 0 && (!p.live[g] || p.x[g] != goal_x || p.y[g] != goal_y)) need_target = true;
	}
	if (need_target) {
		pick_target(arena, me);
		need_target = false;
	}
	if (goal_creature >= 0 && !hunting) {
		// Chasing a treasure creature: lead it a little, give up when it is gone or got away.
		const Creature &c = arena.creatures[goal_creature];
		float range = BOT_CREATURE_SEEK * 1.6f;
		if (!c.alive || d2(me.hx, me.hy, c.x, c.y) > range * range) {
			goal_creature = -1;
			need_target = true;
		} else {
			// Lead a fleeing creature; trail a Food Truck (its food falls out of the back).
			float lead = c.kind == TRUCK ? -c.radius() * 2.0f : std::min(250.0f, c.speed * 0.5f);
			me.aim = mathx::heading(me.hx, me.hy, c.x + std::cos(c.heading) * lead, c.y + std::sin(c.heading) * lead);
		}
	}
	bool is_alert = sharp || alert(arena, me);
	if (hunting) {
		if (!move_to_player(arena, me)) need_target = true;
		is_alert = true;
	} else if (!wandering) {
		rest_left -= dt;
		if (rest_left <= 0) {
			wandering = true;
			float a = rng->next_float() * TAU_F;
			float r = std::sqrt(rng->next_float()) * arena.safe_r() * BOT_WANDER_SPAN;
			wander_x = arena.safe_x() + std::cos(a) * r;
			wander_y = arena.safe_y() + std::sin(a) * r;
			if (arena.in_wall(wander_x, wander_y, 200.0f)) {
				wander_x = arena.safe_x();
				wander_y = arena.safe_y();
				arena.wall_push(wander_x, wander_y, 300.0f);
			}
			aim_at(me, wander_x, wander_y, -1);
		}
	} else if (d2(me.hx, me.hy, wander_x, wander_y) <= BOT_WANDER_ARRIVE * BOT_WANDER_ARRIVE) {
		wandering = false;
		rest_left = BOT_WANDER_REST + rng->next_float() * BOT_WANDER_REST_SPREAD;
	}
	if (is_alert) bounce_bodies(arena, me);
	if (sharp) dodge_ahead(arena, me);
	sprint(arena, me, dt);
	bounce_rim(arena, me);
	flee_red_zone(arena, me);
	avoid_walls(arena, me);
	apply_force(me, dt);
}

bool Pilot::alert(Arena &arena, Snake &me) {
	if (me.id <= BOT_ALWAYS_ALERT) return true;
	if (me.id % BOT_CADENCE == arena.tick % BOT_CADENCE) return true;
	Snake *p = arena.player;
	return p->alive && d2(me.hx, me.hy, p->hx, p->hy) < BOT_FOCUS_RANGE * BOT_FOCUS_RANGE;
}

void Pilot::aim_at(Snake &me, float x, float y, int pellet) {
	me.aim = mathx::heading(me.hx, me.hy, x, y);
	goal_pellet = pellet;
	goal_creature = -1;
	goal_x = x;
	goal_y = y;
}

void Pilot::pick_target(Arena &arena, Snake &me) {
	float sense = sharp ? SHARP_SEEK : 1.0f;
	if (seek_creature(arena, me)) return;
	if (seek(arena, me, BOT_DROP_SEEK * sense, LOOK_DROPS)) return;
	if (seek(arena, me, BOT_LOOT_SEEK, LOOK_LOOT)) return;
	float reach = me.radius() * BOT_FOOD_SEEK * sense;
	if (kind == GLUTTON) reach *= GLUTTON_SEEK;
	if (me.has(MAGNET) || me.has(FEAST5) || me.has(FEAST10)) reach *= PERK_SEEK;
	if (seek(arena, me, reach, LOOK_FOOD)) return;
	if (wandering) {
		aim_at(me, wander_x, wander_y, -1);
		return;
	}
	int i = random_food(arena);
	if (i >= 0) aim_at(me, arena.pantry.x[i], arena.pantry.y[i], i); else far_side(me);
}

bool Pilot::seek(Arena &arena, Snake &me, float range, int look) {
	Pantry &pantry = arena.pantry;
	float best_d = range * range;
	int best = -1;
	pantry.for_each_near(me.hx, me.hy, range, [&](int i) {
		if (!pantry.live[i]) return;
		int k = pantry.kind[i];
		bool wanted = look == LOOK_DROPS ? k == DROP : (look == LOOK_LOOT ? (k == COIN || k == FLASK || k == TREAT) : k == FOOD);
		if (!wanted) return;
		float d = d2(me.hx, me.hy, pantry.x[i], pantry.y[i]);
		if (d < best_d) {
			best_d = d;
			best = i;
		}
	});
	if (best < 0) return false;
	aim_at(me, pantry.x[best], pantry.y[best], best);
	return true;
}

bool Pilot::seek_creature(Arena &arena, Snake &me) {
	float range = BOT_CREATURE_SEEK * (sharp ? 1.25f : 1.0f);
	float best_d = range * range;
	int best = -1;
	for (int i = 0; i < Arena::CREATURE_SLOTS; i++) {
		const Creature &c = arena.creatures[i];
		if (!c.alive) continue;
		float d = d2(me.hx, me.hy, c.x, c.y);
		if (d < best_d) {
			best_d = d;
			best = i;
		}
	}
	if (best < 0) return false;
	const Creature &c = arena.creatures[best];
	if (c.kind == TRUCK) {
		// Follow the food trail just behind the truck.
		float back = c.radius() * 2.0f;
		aim_at(me, c.x - std::cos(c.heading) * back, c.y - std::sin(c.heading) * back, -1);
		goal_creature = best;
		return true;
	}
	aim_at(me, c.x, c.y, -1);
	goal_creature = best;
	return true;
}

int Pilot::random_food(Arena &arena) {
	Pantry &p = arena.pantry;
	for (int n = 0; n < 8; n++) {
		int i = rng->next_int(p.capacity);
		if (p.live[i] && p.kind[i] == FOOD) return i;
	}
	return -1;
}

void Pilot::far_side(Snake &me) {
	float a = mathx::heading(CENTER, CENTER, me.hx, me.hy) + PI_F + (rng->next_float() - 0.5f) * 1.2f;
	float r = ARENA_RADIUS * (0.3f + rng->next_float() * 0.5f);
	aim_at(me, CENTER + std::cos(a) * r, CENTER + std::sin(a) * r, -1);
}

bool Pilot::move_to_player(Arena &arena, Snake &me) {
	chasing = false;
	Snake *p = arena.player;
	if (!p->alive || p->guarded()) return false;
	float d = dist(me.hx, me.hy, p->hx, p->hy);
	if (d <= HUNT_CLOSE) return false;
	chasing = true;
	float lead = std::min(HUNT_LEAD + d * HUNT_LEAD_SCALE, HUNT_LEAD_MAX);
	aim_at(me, p->hx + std::cos(p->heading) * lead, p->hy + std::sin(p->heading) * lead, -1);
	return true;
}

void Pilot::sprint(Arena &arena, Snake &me, float dt) {
	bool can = can_sprint(arena, me);
	if (sprint_left > 0) {
		float t = sprint_left - dt;
		if (!can) t = std::min(t, BOT_SPRINT_CUT);
		sprint_left = t;
		me.wants_sprint = t > 0;
	} else {
		me.wants_sprint = false;
		if (can) sprint_left = kind == BULLY ? 1.5f + rng->next_float() : 1.0f + rng->next_float();
	}
}

bool Pilot::can_sprint(Arena &arena, Snake &me) {
	if (me.mass <= BOT_SPRINT_MASS) return false;
	if (chasing) return true;
	Snake *p = arena.player;
	float heavy = sharp ? SHARP_CUT_MASS : (kind == BULLY ? BOT_SPRINT_NEAR_MASS * 0.5f : BOT_SPRINT_NEAR_MASS);
	if (!p->alive || p->mass <= heavy) return false;
	float reach = trait[0];
	if (d2(me.hx, me.hy, p->hx, p->hy) >= reach * reach) return false;
	float ax = me.hx + std::cos(me.heading) * reach, ay = me.hy + std::sin(me.heading) * reach;
	float best = 3.0e38f;
	for (int i = 0; i < p->length; i += 2) {
		float d = d2(ax, ay, p->bx[i], p->by[i]);
		if (d < best) best = d;
	}
	float far = reach * 2.0f;
	return best < far * far && best > reach * reach;
}

void Pilot::bounce_bodies(Arena &arena, Snake &me) {
	float hx = me.hx, hy = me.hy;
	float margin = me.radius() + trait[1] * BOT_WITS * std::max(1.0f, me.girth / slim_girth(me.mass));
	float k = hunting ? trait[2] : BOT_PUSH;
	BodyIndex &b = arena.bodies;
	b.for_each_near(hx, hy, margin + b.widest, [&](int idx) {
		Snake *o = b.owner[idx];
		if (o == nullptr || o == &me || !o->alive || o->guarded() || o->lure) return;
		float r = margin + b.pr[idx];
		float r2 = r * r;
		float dd = d2(hx, hy, b.px[idx], b.py[idx]);
		if (dd < r2 && dd > 0) {
			float d = std::sqrt(dd);
			float s = (1.0f - dd / r2) * k;
			force_x += (hx - b.px[idx]) / d * s;
			force_y += (hy - b.py[idx]) / d * s;
			force_on = true;
		}
	});
}

void Pilot::dodge_ahead(Arena &arena, Snake &me) {
	BodyIndex &b = arena.bodies;
	float cx = std::cos(me.heading), cy = std::sin(me.heading);
	float look = me.speed() * SHARP_LOOKAHEAD + me.radius() * 2.0f;
	float room = me.radius() * 1.6f;
	for (int step = 1; step <= 3; step++) {
		float f = look * step / 3.0f;
		float px = me.hx + cx * f, py = me.hy + cy * f;
		b.for_each_near(px, py, room + b.widest, [&](int k) {
			Snake *o = b.owner[k];
			if (o == nullptr || o == &me || !o->alive || o->guarded() || o->lure) return;
			float lim = room + b.pr[k];
			float dx = px - b.px[k], dy = py - b.py[k];
			float dd = dx * dx + dy * dy;
			if (dd < lim * lim) {
				float side = -cy * (b.px[k] - me.hx) + cx * (b.py[k] - me.hy);
				float away = side > 0 ? -1.0f : 1.0f;
				float s = (1.0f - std::sqrt(dd) / lim) * SHARP_PUSH / step;
				force_x += -cy * away * s;
				force_y += cx * away * s;
				force_on = true;
			}
		});
	}
}

void Pilot::bounce_rim(Arena &arena, Snake &me) {
	float dx = me.hx - arena.safe_x(), dy = me.hy - arena.safe_y();
	float d = std::sqrt(dx * dx + dy * dy);
	bool zoned = arena.mode == ZONE_ROYALE;
	float margin = BOT_RIM_MARGIN * me.speed() / CRUISE_SPEED;
	if (zoned) margin += ZONE_MARGIN + me.radius() * 4.0f;
	float edge = arena.safe_r();
	if (d < edge - margin || d < 1.0f) return;
	float push = (zoned && d > edge) ? BOT_RIM_PUSH * ZONE_OUTSIDE_PUSH : BOT_RIM_PUSH;
	force_x -= dx / d * push;
	force_y -= dy / d * push;
	force_on = true;
	if (zoned && d > edge && wandering) {
		wander_x = arena.safe_x();
		wander_y = arena.safe_y();
	}
}

void Pilot::flee_red_zone(Arena &arena, Snake &me) {
	RedZone &z = arena.red_zone;
	if (!z.showing()) return;
	if (kind == GLUTTON && !sharp && (z.phase == RedZone::WARN || z.left > GLUTTON_STAYS)) return;
	float dx = me.hx - z.x, dy = me.hy - z.y;
	float d = std::sqrt(dx * dx + dy * dy);
	if (d > z.r + me.radius() * 3.0f + 150.0f || d < 1.0f) return;
	force_x += dx / d * BOT_RIM_PUSH * 2.0f;
	force_y += dy / d * BOT_RIM_PUSH * 2.0f;
	force_on = true;
	if (wandering) {
		wander_x = me.hx + dx / d * (z.r + 600.0f);
		wander_y = me.hy + dy / d * (z.r + 600.0f);
	}
}

void Pilot::apply_force(Snake &me, float dt) {
	if (!force_on) return;
	force_on = false;
	float agile = me.has(AGILITY) ? AGILITY_FACTOR : 1.0f;
	float turn = turn_rate(me.mass) * agile;
	me.aim = std::atan2(std::sin(me.heading) + force_y * turn * dt, std::cos(me.heading) + force_x * turn * dt);
	force_x = force_y = 0;
}

// Walls: look ahead along the heading and a little to each side; near a wall, push away from it and along it (to the
// side the worm already leans), harder the closer it is. Every bot does this every step: a wall is never forgiving.
void Pilot::avoid_walls(Arena &arena, Snake &me) {
	if (arena.walls.empty()) return;
	float r = me.radius();
	float reach = r * 2.0f + me.speed() * 0.8f;
	float margin = r * 1.2f + 60.0f;
	const float spread[3] = {0.0f, 0.45f, -0.45f};
	for (int k = 0; k < 3; k++) {
		float a = me.heading + spread[k];
		for (int step = 1; step <= 3; step++) {
			float d = reach * step / 3.0f;
			float nx, ny;
			float gap = arena.wall_gap(me.hx + std::cos(a) * d, me.hy + std::sin(a) * d, &nx, &ny);
			if (gap >= margin) continue;
			float k_near = (1.0f - std::max(gap, 0.0f) / margin) * (1.0f - 0.25f * (step - 1)) * (k == 0 ? 1.0f : 0.6f);
			float tx = -ny, ty = nx;
			if (tx * std::cos(me.heading) + ty * std::sin(me.heading) < 0) { tx = -tx; ty = -ty; }
			force_x += (nx * 1.2f + tx) * BOT_RIM_PUSH * 1.5f * k_near;
			force_y += (ny * 1.2f + ty) * BOT_RIM_PUSH * 1.5f * k_near;
			force_on = true;
			break;
		}
	}
	if (force_on && !wandering && goal_pellet >= 0 && arena.in_wall(goal_x, goal_y, r)) need_target = true;
}

// --- Arena -----------------------------------------------------------------------------------------------------

float Arena::wall_gap(float x, float y, float *nx, float *ny) const {
	float best = 3.0e38f, bx = 0, by = 1;
	for (size_t i = 0; i + 4 < walls.size(); i += 5) {
		float ax = walls[i], ay = walls[i + 1], ex = walls[i + 2] - ax, ey = walls[i + 3] - ay, wr = walls[i + 4];
		float px = x - ax, py = y - ay;
		float ll = ex * ex + ey * ey;
		float h = ll > 1e-6f ? mathx::clamp((px * ex + py * ey) / ll, 0.0f, 1.0f) : 0.0f;
		float dx = px - ex * h, dy = py - ey * h;
		float d = std::sqrt(dx * dx + dy * dy);
		if (d - wr < best) {
			best = d - wr;
			if (d > 1e-4f) { bx = dx / d; by = dy / d; }
		}
	}
	if (nx) *nx = bx;
	if (ny) *ny = by;
	return best;
}

void Arena::wall_steer(float x, float y, float &heading, float room, float rate, float dt) const {
	if (walls.empty()) return;
	float nx, ny;
	float gap = wall_gap(x + std::cos(heading) * room, y + std::sin(heading) * room, &nx, &ny);
	if (gap >= room * 0.5f) return;
	float tx = -ny, ty = nx;
	if (tx * std::cos(heading) + ty * std::sin(heading) < 0) { tx = -tx; ty = -ty; }
	heading = mathx::turn_toward(heading, std::atan2(ty + ny * 0.6f, tx + nx * 0.6f), rate * dt);
}

// A shielded worm cannot die on a wall: its head slides out and its heading bounces off like at the arena edge.
void Snake::bounce_off_walls(const Arena &arena) {
	float nx, ny;
	float gap = arena.wall_gap(hx, hy, &nx, &ny);
	float r = radius();
	if (gap >= r) return;
	hx += nx * (r - gap);
	hy += ny * (r - gap);
	float vx = std::cos(heading), vy = std::sin(heading);
	float in = vx * nx + vy * ny;
	if (in < 0) {
		vx -= 2 * in * nx;
		vy -= 2 * in * ny;
		heading = std::atan2(vy, vx);
		aim = heading;
	}
}

void Arena::wall_push(float &x, float &y, float r) const {
	if (walls.empty()) return;
	for (int n = 0; n < 3; n++) {
		float nx, ny;
		float gap = wall_gap(x, y, &nx, &ny);
		if (gap >= r) return;
		x += nx * (r - gap + 1.0f);
		y += ny * (r - gap + 1.0f);
	}
}

static const char *BOSS_NAMES[5] = {"BOSS Kaal", "BOSS Raavan", "BOSS Titan", "BOSS Bhaukaal", "BOSS Dracula"};

Arena::Arena(uint64_t seed) : rng(seed), zone(&rng), red_zone(&rng) {}

Arena::~Arena() {
	for (Snake *s : snakes) delete s;
}

void Arena::start(const std::string &name, LookRef look, bool warmup, Mode m, int aura) {
	mode = m;
	zone.reset();
	red_zone.reset();
	boss_id = -1;
	boss_clock = 0;
	bosses_seen = 0;
	boss_kills = 0;
	lost_to_red = false;
	lost_to_wall = false;
	play_time = 0;
	over = won = lost_to_zone = false;
	for (Snake *s : snakes) delete s;
	snakes.clear();
	ranking.clear();
	pantry.clear();
	feed.clear();
	clock = 0;
	chasers = 0;
	tick = 0;
	hunt_clock = 0;
	mega_flask = -1;
	mega_clock = 0;
	killer_name.clear();
	next_id = 0;
	for (Creature &c : creatures) c.alive = false;
	creature_clock = CREATURE_FIRST;
	truck_clock = TRUCK_FIRST + rng.next_float() * 20.0f;
	crab_seen = false;
	crab_at = mode == TIME_RUSH ? 90.0f + rng.next_float() * 40.0f : 200.0f + rng.next_float() * 120.0f;

	player = new Snake(next_id++, name, look, true);
	player->aura = aura;
	snakes.push_back(player);
	crowd_target = mode == ZONE_ROYALE ? 90 : BOTS_LOW + rng.next_int(BOTS_HIGH - BOTS_LOW + 1);
	giants_target = GIANTS_LOW + rng.next_int(GIANTS_HIGH - GIANTS_LOW + 1);
	for (int i = 0; i < crowd_target; i++) spawn_bot(new_bot(), true);
	float sx, sy;
	safe_spot(0, PLAYER_ROOM, sx, sy);
	player->spawn(sx, sy, rng.next_float() * TAU_F, 10.0f);

	while (pantry.count(FOOD) < FOOD_TARGET) scatter_cluster(true);
	while (pantry.count(COIN) < COIN_TARGET) place_coin();
	while (pantry.count(FLASK) < FLASK_TARGET) place_flask(random_perk(rng), 0);
	while (pantry.count(TREAT) < TREAT_TARGET) place_treat();

	if (warmup) for (int i = 0; i < WARMUP_STEPS; i++) step(STEP, true);
	feed.clear();
	refresh_ranking();
}

void Arena::step(float dt, bool hold_player) {
	feed.clear();
	if (over) return;
	clock += dt;
	tick++;
	if (!hold_player) {
		play_time += dt;
		if (mode == ZONE_ROYALE && zone.step(dt)) feed.post(ZONE_SHRINK, player->id);
	}
	recruit_hunters(dt);
	for (size_t n = 0; n < snakes.size(); n++) {
		Snake *s = snakes[n];
		s->hurt = std::max(0.0f, s->hurt - dt * 1.6f);
		if (!s->alive) continue;
		if (s->pilot) s->pilot->steer(*this, *s, dt);
		if (hold_player && s->is_player) continue;
		s->advance(dt);
	}
	bodies.rebuild(snakes);
	find_crashes();
	for (size_t n = 0; n < snakes.size(); n++) if (snakes[n]->alive) feed_snake(snakes[n], dt);
	settle_crashes();
	if (!hold_player) run_creatures(dt);
	if (!hold_player) run_critters(dt);
	if (mode == ZONE_ROYALE && !hold_player) drain_outsiders(dt);
	if (mode == CLASSIC && !hold_player) {
		run_red_zone(dt);
		run_boss(dt);
	}
	upkeep(dt, hold_player);
	if (mode != ZONE_ROYALE) respawn_bots(dt);
	if (!hold_player) check_finish();
	rank_clock -= dt;
	if (rank_clock <= 0) {
		rank_clock = RANK_REFRESH;
		refresh_ranking();
	}
}

void Arena::drain_outsiders(float dt) {
	for (size_t n = 0; n < snakes.size(); n++) {
		Snake *s = snakes[n];
		if (!s->alive || zone.outside(s->hx, s->hy) <= 0) continue;
		s->mass -= (Zone::DRAIN_BASE + s->mass * Zone::DRAIN_SHARE) * dt;
		if (s->mass < Zone::DEAD_BELOW) {
			if (s->is_player) lost_to_zone = true;
			kill(s, nullptr);
		}
	}
}

void Arena::run_red_zone(float dt) {
	RedZone &z = red_zone;
	RedZone::Event ev = z.step(dt, player->hx, player->hy, player->radius(), player->alive);
	switch (ev) {
		case RedZone::NONE: break;
		case RedZone::WARNED: {
			Happening &h = feed.post(RED_WARN, player->id);
			h.x = z.x;
			h.y = z.y;
			break;
		}
		case RedZone::ARMED_EV:
			for (int k = 0; k < RedZone::BAIT_PIECES; k++) {
				float a = rng.next_float() * TAU_F;
				float d = std::sqrt(rng.next_float()) * z.r * 0.85f;
				pantry.add(z.x + std::cos(a) * d, z.y + std::sin(a) * d, DROP, rng.next_int(FOOD_ART), RedZone::BAIT_WORTH,
					clock, RedZone::ARMED_SECONDS + 20.0f, rng.next_float() * TAU_F);
			}
			feed.post(RED_ARMED, player->id);
			break;
		case RedZone::BLAST: {
			int caught = 0;
			for (size_t n = 0; n < snakes.size(); n++) {
				Snake *s = snakes[n];
				if (!s->alive || s->guarded() || s->immortal) continue;
				if (z.inside_at(s->hx, s->hy)) {
					if (s->is_player) lost_to_red = true;
					kill(s, nullptr);
					caught++;
					continue;
				}
				// v15: head escaped but some body didn't: the worm loses as many segments as were inside the blast
				// (taken off the tail), and the burnt part is left as food where it lay.
				int inside = 0;
				float burnt_x[MAX_SEGMENTS], burnt_y[MAX_SEGMENTS];
				for (int k = 1; k < s->length; k++) {
					if (z.inside_at(s->bx[k], s->by[k])) {
						burnt_x[inside] = s->bx[k];
						burnt_y[inside] = s->by[k];
						inside++;
					}
				}
				if (inside == 0) continue;
				float r = s->radius();
				float lost = s->cut_by((float)inside / (float)s->length);
				if (lost <= 0) continue;
				int pieces = std::min(inside, DEATH_PIECES_MAX);
				float each = std::max(1.0f, lost * DROP_SHARE / pieces);
				for (int n = 0; n < pieces; n++) {
					int k = n * inside / pieces;
					pantry.add(burnt_x[k] + (rng.next_float() - 0.5f) * r * 0.3f, burnt_y[k] + (rng.next_float() - 0.5f) * r * 0.3f, DROP,
						rng.next_int(FOOD_ART), each, clock, DROP_LIFE_MIN + rng.next_float() * DROP_LIFE_SPREAD, rng.next_float() * TAU_F);
				}
				s->hurt = 1.0f;
				Happening &c = feed.post(RED_CUT, s->id);
				c.amount = lost;
				c.x = s->hx;
				c.y = s->hy;
			}
			Happening &h = feed.post(RED_BLAST, player->id);
			h.x = z.x;
			h.y = z.y;
			h.amount = (float)caught;
			break;
		}
	}
}

void Arena::run_boss(float dt) {
	Snake *boss = (boss_id >= 0 && boss_id < (int)snakes.size()) ? snakes[boss_id] : nullptr;
	if (boss && !boss->alive) boss_id = -1;
	if (boss_id >= 0 || !player->alive) return;
	boss_clock += dt;
	if (boss_clock < (bosses_seen == 0 ? BOSS_FIRST : BOSS_EVERY)) return;
	boss_clock = 0;
	Snake *s = nullptr;
	for (Snake *o : snakes) if (!o->is_player && !o->alive) { s = o; break; }
	if (!s) s = new_bot();
	float x = player->hx, y = player->hy;
	for (int attempt = 0; attempt < 12; attempt++) {
		float a = rng.next_float() * TAU_F;
		float d = SPAWN_OUT_OF_SIGHT + rng.next_float() * 700.0f;
		x = player->hx + std::cos(a) * d;
		y = player->hy + std::sin(a) * d;
		if (dist(x, y, CENTER, CENTER) < ARENA_RADIUS * 0.85f) break;
	}
	s->name = BOSS_NAMES[rng.next_int(5)];
	s->set_look(look_by_id(BOSS_LOOKS[rng.next_int(5)]));
	if (s->pilot) s->pilot->respawn();
	s->spawn(x, y, std::atan2(player->hy - y, player->hx - x), std::min(BOSS_MAX_MASS, std::max(BOSS_MIN_MASS, player->mass * BOSS_FACTOR)));
	if (s->pilot) s->pilot->hunt(*this, BOSS_HUNT);
	boss_id = s->id;
	bosses_seen++;
	feed.post(BOSS_IN, s->id).label = s->name;
}

void Arena::check_finish() {
	if (mode == TIME_RUSH) {
		if (play_time >= mode_seconds()) {
			refresh_ranking();
			over = true;
			won = player->alive && player_rank == 1;
		}
	} else if (mode == ZONE_ROYALE) {
		int bots = 0;
		for (Snake *s : snakes) if (s->alive && !s->is_player) bots++;
		if (player->alive && bots == 0) {
			refresh_ranking();
			over = true;
			won = true;
		}
	}
}

void Arena::debug_skip(float seconds) {
	if (mode == CLASSIC) {
		red_zone.skip(seconds);
		boss_clock += seconds;
	}
	float left = seconds;
	while (left > 0) {
		float d = std::min(left, 0.5f);
		play_time += d;
		if (mode == ZONE_ROYALE && zone.step(d)) feed.post(ZONE_SHRINK, player->id);
		left -= d;
	}
}

int Arena::survivors() const {
	int n = 0;
	for (Snake *s : snakes) if (s->alive) n++;
	return n;
}

void Arena::revive_player() {
	float keep = player->mass * REVIVE_KEEP;
	float sx, sy;
	safe_spot(0, PLAYER_ROOM, sx, sy);
	player->revive(sx, sy, rng.next_float() * TAU_F, keep);
	killer_name.clear();
	lost_to_zone = lost_to_red = lost_to_wall = false;
	refresh_ranking();
}

Snake *Arena::new_bot() {
	Snake *s = new Snake(next_id++, nickname(rng), look_wild(rng), false);
	s->pilot = new Pilot(&rng);
	snakes.push_back(s);
	return s;
}

void Arena::spawn_bot(Snake *s, bool first_wave) {
	float sx, sy;
	safe_spot(first_wave ? 0 : SPAWN_OUT_OF_SIGHT, 0, sx, sy);
	float u = rng.next_float();
	float m;
	if (mode != CLASSIC) m = 10.0f + u * u * 40.0f;
	else if (giants_alive() < giants_target) m = GIANT_MIN_MASS + u * (GIANT_MAX_MASS - GIANT_MIN_MASS);
	else if (first_wave) m = 10.0f + u * u * u * 12000.0f;
	else m = 10.0f + u * u * u * u * 3000.0f;
	s->name = nickname(rng);
	s->set_look(look_wild(rng));
	s->aura = rng.next_float() < 0.12f ? 1 + rng.next_int(7) : 0;
	if (s->pilot) s->pilot->respawn();
	s->spawn(sx, sy, rng.next_float() * TAU_F, m);
}

// v16: a few giant worms (score 3..8 lakh) always roam a Classic round, so the King's crown has to be earned instead
// of being reached in a few minutes. A dead giant is replaced by the next bot that respawns (out of sight).
int Arena::giants_alive() const {
	int n = 0;
	for (Snake *s : snakes) if (s->alive && !s->is_player && s->mass >= GIANT_MIN_MASS * 0.8f) n++;
	return n;
}

void Arena::safe_spot(float away, float room, float &ox, float &oy) {
	for (int n = 0; n < 24; n++) {
		float a = rng.next_float() * TAU_F;
		float r = std::sqrt(rng.next_float()) * safe_r() * 0.85f;
		float x = safe_x() + std::cos(a) * r, y = safe_y() + std::sin(a) * r;
		ox = x;
		oy = y;
		bool ok = !in_wall(x, y, 800.0f);
		for (Snake *s : snakes) {
			if (!s->alive) continue;
			if (d2(x, y, s->hx, s->hy) < 500.0f * 500.0f) { ok = false; break; }
			if (room > 0 && body_within(s, x, y, room)) { ok = false; break; }
		}
		if (ok && away > 0 && player && player->alive && d2(x, y, player->hx, player->hy) < away * away) ok = false;
		if (ok) return;
	}
}

bool Arena::body_within(Snake *s, float x, float y, float room) {
	float lim = room * room;
	for (int i = 0; i < s->length; i += 4) if (d2(x, y, s->bx[i], s->by[i]) < lim) return true;
	return false;
}

void Arena::find_crashes() {
	doomed.clear();
	doomed_by.clear();
	doomed_at.clear();
	doomed_ram.clear();
	spared.clear();
	for (Snake *s : snakes) {
		if (!s->alive) continue;
		float hx = s->nose_x(), hy = s->nose_y();
		bool past_rim = dist(hx, hy, CENTER, CENTER) + s->radius() * 0.2f > ARENA_RADIUS;
		if (s->guarded() || s->immortal) {
			if (past_rim) {
				s->push_inside(ARENA_RADIUS - s->radius() * 0.6f);
				s->hurt = std::max(s->hurt, 0.6f);
			}
			if (!walls.empty() && wall_gap(hx, hy) < 0.0f) s->hurt = std::max(s->hurt, 0.6f);
			if (!walls.empty()) s->bounce_off_walls(*this);
			continue;
		}
		if (past_rim) {
			doomed.push_back(s);
			doomed_by.push_back(nullptr);
			doomed_at.push_back(-1);
			doomed_ram.push_back(0);
			continue;
		}
		if (!walls.empty() && wall_gap(hx, hy) < 0.0f) {
			doomed.push_back(s);
			doomed_by.push_back(nullptr);
			doomed_at.push_back(-2); // a wall
			doomed_ram.push_back(0);
			continue;
		}
		int nearest = -1;
		float nearest_d2 = 3.0e38f;
		float r = s->radius();
		bodies.for_each_near(hx, hy, r + bodies.widest, [&](int k) {
			if (bodies.owner[k] == s) return;
			float lim = (r + bodies.pr[k]) * HIT_FACTOR;
			float dd = d2(hx, hy, bodies.px[k], bodies.py[k]);
			if (dd < lim * lim && dd < nearest_d2) {
				nearest = k;
				nearest_d2 = dd;
			}
		});
		if (nearest < 0) continue;
		doomed.push_back(s);
		doomed_by.push_back(bodies.owner[nearest]);
		doomed_at.push_back(bodies.part[nearest]);
		float d = std::max(std::sqrt(nearest_d2), 1e-3f);
		doomed_ram.push_back(((bodies.px[nearest] - hx) * std::cos(s->heading) + (bodies.py[nearest] - hy) * std::sin(s->heading)) / d);
	}
	pair_head_ons();
	for (size_t i = 0; i < doomed.size(); i++) {
		Snake *s = doomed[i];
		Snake *by = doomed_by[i];
		if (!by) continue;
		auto it = std::find(doomed.begin(), doomed.end(), by);
		if (it == doomed.end()) continue;
		int j = (int)(it - doomed.begin());
		if (doomed_by[j] == s && keeps(s, (int)i, by, j)) spared.push_back(s);
	}
}

void Arena::pair_head_ons() {
	size_t n = doomed.size();
	for (size_t i = 0; i < n; i++) {
		if (doomed_at[i] != 0) continue;
		Snake *s = doomed[i];
		Snake *o = doomed_by[i];
		if (!o || !o->alive || o->guarded() || o->immortal || std::find(doomed.begin(), doomed.end(), o) != doomed.end()) continue;
		float lim = (s->radius() + o->radius()) * HIT_FACTOR + std::fabs(s->radius() - o->radius()) * SNOUT;
		float dd = d2(o->nose_x(), o->nose_y(), s->hx, s->hy);
		if (dd >= lim * lim) continue;
		float d = std::max(std::sqrt(dd), 1e-3f);
		doomed.push_back(o);
		doomed_by.push_back(s);
		doomed_at.push_back(0);
		doomed_ram.push_back(((s->hx - o->nose_x()) * std::cos(o->heading) + (s->hy - o->nose_y()) * std::sin(o->heading)) / d);
	}
}

bool Arena::keeps(Snake *a, int i, Snake *b, int j) {
	if (doomed_at[i] != doomed_at[j]) return doomed_at[i] < doomed_at[j];
	if (doomed_ram[i] != doomed_ram[j]) return doomed_ram[i] < doomed_ram[j];
	if (a->mass != b->mass) return a->mass > b->mass;
	return a->id < b->id;
}

void Arena::settle_crashes() {
	for (size_t i = 0; i < doomed.size(); i++) {
		Snake *s = doomed[i];
		if (!s->alive || std::find(spared.begin(), spared.end(), s) != spared.end()) continue;
		if (s->is_player) lost_to_wall = doomed_at[i] == -2;
		kill(s, doomed_by[i]);
	}
}

void Arena::kill(Snake *s, Snake *by) {
	drop_along(s->bx, s->by, s->length, s->radius(), 0, s->mass * DROP_SHARE, DEATH_PIECES_MAX);
	Happening &f = feed.post(FELL, s->id);
	f.other = by ? by->id : -1;
	f.x = s->hx;
	f.y = s->hy;
	f.amount = s->mass;

	if (s->id == boss_id) {
		boss_id = -1;
		if (by && by->is_player) {
			by->coins += BOSS_COINS;
			boss_kills++;
			feed.post(BOSS_DOWN, by->id).label = s->name;
		}
	}
	if (by) {
		by->kills++;
		if (by->is_player) {
			Happening &h = feed.post(PLAYER_KILL, by->id);
			h.other = s->id;
			h.label = s->name;
			h.amount = s->mass;
		}
	}
	if (s->is_player) {
		place_at_death = survivors();
		if (by) {
			lost_to_zone = false;
			lost_to_red = false;
		}
		killer_name = by ? by->name : "";
		feed.post(PLAYER_FELL, s->id).label = by ? by->name : "";
	}
	call_to_corpse(s);
	if (by && by->is_player && !s->is_player) revenge(s);
	s->perish();
	if (s->pilot) s->pilot->drop(*this);
	if (!s->is_player) s->respawn_in = BOT_RESPAWN_MIN + rng.next_float() * BOT_RESPAWN_SPREAD;
}

// Lays `total` worth of food evenly along the body from segment `from` to the tail, hugging the body line
// (v15: was one pellet per two segments with a wide random scatter, so big worms left a loose spray).
void Arena::drop_along(const float *bx, const float *by, int length, float r, int from, float total, int max_pieces) {
	int last = length - 1;
	if (from >= last || total <= 0) return;
	float run = 0;
	for (int k = from; k < last; k++) run += dist(bx[k], by[k], bx[k + 1], by[k + 1]);
	// About one pellet every 0.75 body radii, so the pellets touch and read as one glowing line.
	int pieces = std::clamp((int)(run / (r * 0.75f)) + 1, 4, max_pieces);
	float each = std::max(1.0f, total / pieces);
	float gap = run / std::max(1, pieces - 1);
	int seg = from;
	float into = 0, at = 0;
	for (int n = 0; n < pieces; n++) {
		float want = n * gap;
		while (seg < last - 1) {
			float len = dist(bx[seg], by[seg], bx[seg + 1], by[seg + 1]);
			if (at + len >= want) break;
			at += len;
			seg++;
		}
		float len = dist(bx[seg], by[seg], bx[seg + 1], by[seg + 1]);
		into = len > 1e-3f ? mathx::clamp((want - at) / len, 0.0f, 1.0f) : 0.0f;
		float x = bx[seg] + (bx[seg + 1] - bx[seg]) * into;
		float y = by[seg] + (by[seg + 1] - by[seg]) * into;
		float jit = r * 0.3f;
		x += (rng.next_float() - 0.5f) * jit;
		y += (rng.next_float() - 0.5f) * jit;
		pantry.add(x, y, DROP, rng.next_int(FOOD_ART), each, clock, DROP_LIFE_MIN + rng.next_float() * DROP_LIFE_SPREAD,
			rng.next_float() * TAU_F);
	}
}

void Arena::feed_snake(Snake *s, float dt) {
	float hx = s->hx, hy = s->hy;
	if (s->has(MAGNET)) {
		float pull = s->radius() * MAGNET_PULL_RANGE;
		float move = MAGNET_PULL_SPEED * dt;
		pantry.for_each_near(hx, hy, pull, [&](int i) {
			if (pantry.live[i] && pantry.kind[i] != FLASK) {
				float d = dist(hx, hy, pantry.x[i], pantry.y[i]);
				if (d < pull && d > 1.0f) {
					float t = std::min(1.0f, move / d);
					pantry.relocate(i, pantry.x[i] + (hx - pantry.x[i]) * t, pantry.y[i] + (hy - pantry.y[i]) * t);
				}
			}
		});
	}
	float reach = s->eat_reach();
	float snout = s->look.snout * s->radius();
	float fx = std::cos(s->heading), fy = std::sin(s->heading);
	pantry.for_each_near(hx + fx * snout * 0.5f, hy + fy * snout * 0.5f, reach + snout * 0.5f, [&](int i) {
		if (!pantry.edible(i, clock)) return;
		float px = pantry.x[i] - hx, py = pantry.y[i] - hy;
		float along = snout > 0 ? mathx::clamp(px * fx + py * fy, 0.0f, snout) : 0.0f;
		float dx = px - fx * along, dy = py - fy * along;
		if (dx * dx + dy * dy < reach * reach) consume(s, i);
	});
}

void Arena::consume(Snake *s, int i) {
	int k = pantry.kind[i];
	switch (k) {
		case FOOD:
		case DROP: {
			float factor = s->has(FEAST10) ? 10.0f : (s->has(FEAST5) ? 5.0f : 1.0f);
			s->mass += pantry.worth[i] * factor;
			s->eaten += pantry.worth[i] * factor;
			s->morsels++;
			if (factor > 1.0f || pantry.worth[i] >= BIG_BITE) s->big_bites += pantry.worth[i] * factor;
			break;
		}
		case COIN:
			s->coins++;
			s->big_bites += std::max(BIG_BITE, s->mass * 0.02f);
			if (s->is_player) feed.post(COIN_BEAT, s->id);
			break;
		case FLASK: {
			int perk = pantry.art[i];
			s->perks[perk] = PERK_SECONDS[perk];
			s->big_bites += std::max(BIG_BITE, s->mass * 0.03f);
			if (s->is_player) feed.post(PERK_BEAT, s->id).perk = perk;
			if (i == mega_flask) mega_flask = -1;
			break;
		}
		case TREAT: {
			int t = pantry.art[i];
			float factor = s->has(FEAST10) ? 10.0f : (s->has(FEAST5) ? 5.0f : 1.0f);
			s->mass += TREAT_WORTH[t] * factor;
			s->eaten += TREAT_WORTH[t] * factor;
			s->morsels++;
			s->big_bites += std::max(BIG_BITE, TREAT_WORTH[t] * factor);
			s->coins += TREAT_COINS[t];
			if (TREAT_PERK[t] >= 0) s->perks[TREAT_PERK[t]] = std::max(s->perks[TREAT_PERK[t]], TREAT_PERK_SECONDS[t]);
			int surprise = t == TREAT_MYSTERY ? random_perk(rng) : -1;
			if (surprise >= 0) s->perks[surprise] = std::max(s->perks[surprise], PERK_SECONDS[surprise]);
			if (t == TREAT_CHILI_BOMB) burst(pantry.x[i], pantry.y[i], s->radius());
			// v15 surprise box: besides the power, it pops a ring of food and a few coins round the worm.
			if (t == TREAT_MYSTERY) {
				burst(s->hx, s->hy, s->radius() * 0.6f, MYSTERY_FOOD, MYSTERY_WORTH);
				float ring = std::max(140.0f, s->radius() * 2.6f);
				for (int c = 0; c < MYSTERY_COINS; c++) {
					float a = c * TAU_F / MYSTERY_COINS + rng.next_float() * 0.5f;
					float cx = s->hx + std::cos(a) * ring, cy = s->hy + std::sin(a) * ring;
					if (dist(cx, cy, CENTER, CENTER) > ARENA_RADIUS - BURST_RIM || in_wall(cx, cy, 10.0f)) continue;
					pantry.add(cx, cy, COIN, 0, 1.0f, clock, DROP_LIFE_MIN, rng.next_float() * TAU_F);
				}
			}
			if (s->is_player) {
				Happening &h = feed.post(TREAT_BEAT, s->id);
				h.art = t;
				h.perk = surprise;
			}
			break;
		}
	}
	Happening &h = feed.post(ATE, s->id);
	h.x = pantry.x[i];
	h.y = pantry.y[i];
	h.morsel = k;
	h.art = pantry.art[i];
	h.amount = pantry.worth[i];
	pantry.remove(i);
	if (s->pilot) s->pilot->ate();
}

void Arena::burst(float x, float y, float radius, int pieces, float worth) {
	float ring = std::max(160.0f, radius * 4.0f);
	for (int k = 0; k < pieces; k++) {
		float a = k * TAU_F / pieces + rng.next_float() * 0.3f;
		float r = ring * (0.6f + rng.next_float() * 0.6f);
		float px = x + std::cos(a) * r, py = y + std::sin(a) * r;
		if (dist(px, py, CENTER, CENTER) > ARENA_RADIUS - BURST_RIM || in_wall(px, py, 10.0f)) continue;
		pantry.add(px, py, DROP, rng.next_int(FOOD_ART), worth, clock, DROP_LIFE_MIN, rng.next_float() * TAU_F);
	}
}

void Arena::recruit_hunters(float dt) {
	hunt_clock -= dt;
	if (hunt_clock > 0) return;
	hunt_clock = HUNT_RECRUIT_EVERY;
	Snake *p = player;
	if (!p->alive || p->alive_for < CHASE_GRACE) return;
	while (chasers < CHASERS_MAX) {
		Snake *s = nearest_bot(p->hx, p->hy, 3.0e38f, true);
		if (!s) return;
		s->pilot->hunt(*this, 3.0e38f);
	}
}

void Arena::revenge(Snake *dead) {
	if (chasers >= CHASERS_MAX + REVENGE_EXTRA) return;
	Snake *s = nearest_bot(dead->hx, dead->hy, REVENGE_RANGE, false, dead);
	if (!s) return;
	s->pilot->hunt(*this, REVENGE_SECONDS);
}

Snake *Arena::nearest_bot(float x, float y, float range, bool allow_gluttons, Snake *skip) {
	Snake *best = nullptr;
	// Kotlin squares Float.MAX_VALUE to Infinity here; doubles keep that meaning.
	double limit = (double)range * (double)range;
	double best_score = limit;
	for (Snake *s : snakes) {
		Pilot *pilot = s->pilot;
		if (!pilot || !s->alive || s == skip || pilot->hunting) continue;
		if (!allow_gluttons && pilot->kind == Pilot::GLUTTON) continue;
		double score = d2(x, y, s->hx, s->hy);
		if (score > limit) continue;
		if (pilot->kind == Pilot::BULLY) score *= 0.25f;
		if (pilot->sharp) score *= 0.5f;
		if (score < best_score) {
			best_score = score;
			best = s;
		}
	}
	return best;
}

void Arena::call_to_corpse(Snake *dead) {
	float hx = dead->hx, hy = dead->hy;
	float half = CORPSE_CALL;
	called.clear();
	for (Snake *o : snakes) {
		if (!o->alive) continue;
		if (o->box_max_x < hx - half || o->box_min_x > hx + half || o->box_max_y < hy - half || o->box_min_y > hy + half) continue;
		called.push_back(o);
	}
	std::stable_sort(called.begin(), called.end(), [&](Snake *a, Snake *b) { return d2(a->hx, a->hy, hx, hy) < d2(b->hx, b->hy, hx, hy); });
	for (int i = 0; i < std::min(CORPSE_CALLED, (int)called.size()); i++) {
		Snake *o = called[i];
		if (o == dead) continue;
		if (o->pilot) o->pilot->rush_to(*o, hx, hy);
	}
}

void Arena::upkeep(float dt, bool hold_player) {
	expiry_clock -= dt;
	if (expiry_clock <= 0) {
		expiry_clock = 0.25f;
		pantry.sweep_expired(clock);
	}
	int clusters = 0;
	while (clusters < CLUSTERS_PER_STEP && pantry.count(FOOD) < FOOD_TARGET) {
		scatter_cluster(false);
		clusters++;
	}
	if (pantry.count(COIN) < COIN_TARGET) place_coin();
	int flasks = pantry.count(FLASK) - (mega_flask >= 0 ? 1 : 0);
	if (flasks < FLASK_TARGET) place_flask(random_perk(rng), 0);
	if (pantry.count(TREAT) < TREAT_TARGET) place_treat();
	if (!hold_player && player->alive) {
		mega_clock += dt;
		if (mega_clock >= MEGA_FLASK_EVERY) {
			mega_clock = 0;
			drop_mega_flask();
		}
	}
}

void Arena::drop_mega_flask() {
	if (mega_flask >= 0) pantry.remove(mega_flask);
	float x = CENTER, y = CENTER;
	for (int attempt = 0; attempt < 16; attempt++) {
		float a = rng.next_float() * TAU_F;
		float d = MEGA_FLASK_NEAR + rng.next_float() * (MEGA_FLASK_FAR - MEGA_FLASK_NEAR);
		x = player->hx + std::cos(a) * d;
		y = player->hy + std::sin(a) * d;
		if (dist(x, y, CENTER, CENTER) < ARENA_RADIUS * 0.9f) break;
	}
	float r = dist(x, y, CENTER, CENTER);
	float limit = ARENA_RADIUS * 0.9f;
	if (r > limit) {
		x = CENTER + (x - CENTER) * limit / r;
		y = CENTER + (y - CENTER) * limit / r;
	}
	mega_flask = place_flask(FEAST10, 0, x, y);
	Happening &h = feed.post(MEGA_FLASK, player->id);
	h.x = x;
	h.y = y;
}

void Arena::scatter_cluster(bool ignore_heads) {
	float cx = CENTER, cy = CENTER;
	for (int attempt = 0; attempt < 8; attempt++) {
		float a = rng.next_float() * TAU_F;
		float r = std::sqrt(rng.next_float()) * ARENA_RADIUS * 0.95f;
		cx = CENTER + std::cos(a) * r;
		cy = CENTER + std::sin(a) * r;
		if (in_wall(cx, cy, CLUSTER_RADIUS + 40.0f)) continue;
		if (ignore_heads || clear_of_heads(cx, cy)) break;
	}
	int n = CLUSTER_MIN + rng.next_int(CLUSTER_SPREAD);
	for (int j = 0; j < n; j++) {
		float a = rng.next_float() * TAU_F;
		float r = std::sqrt(rng.next_float()) * CLUSTER_RADIUS;
		float roll = rng.next_float();
		float worth = roll < 0.6f ? 1.0f : (roll < 0.9f ? 2.0f : 4.0f);
		int art = food_art();
		if (critters_on) worth *= critter_worth[art];
		float fx = cx + std::cos(a) * r, fy = cy + std::sin(a) * r;
		if (in_wall(fx, fy, 25.0f)) continue;
		pantry.add(fx, fy, FOOD, art, worth, clock, 0, rng.next_float() * TAU_F);
	}
}

bool Arena::clear_of_heads(float x, float y) {
	float lim = CLUSTER_CLEARANCE * CLUSTER_CLEARANCE;
	for (Snake *s : snakes) if (s->alive && d2(x, y, s->hx, s->hy) < lim) return false;
	float sight = FOOD_OUT_OF_SIGHT;
	return !player->alive || d2(x, y, player->hx, player->hy) >= sight * sight;
}

void Arena::random_inside(float scale, float &x, float &y) {
	for (int n = 0; n < 8; n++) {
		float a = rng.next_float() * TAU_F;
		float r = std::sqrt(rng.next_float()) * ARENA_RADIUS * scale;
		x = CENTER + std::cos(a) * r;
		y = CENTER + std::sin(a) * r;
		if (!in_wall(x, y, 60.0f)) return;
	}
}

void Arena::place_coin() {
	float x, y;
	random_inside(0.92f, x, y);
	pantry.add(x, y, COIN, 0, 0, clock, 0, rng.next_float() * TAU_F);
}

void Arena::place_treat() {
	int t = random_treat(rng);
	float x, y;
	random_inside(0.92f, x, y);
	pantry.add(x, y, TREAT, t, TREAT_WORTH[t], clock, 0, rng.next_float() * TAU_F);
}

int Arena::place_flask(int perk, float life, float x, float y) {
	float px = x, py = y;
	if (std::isnan(x)) random_inside(0.9f, px, py);
	return pantry.add(px, py, FLASK, perk, 0, clock, life, rng.next_float() * TAU_F);
}

void Arena::respawn_bots(float dt) {
	crowd_clock += dt;
	if (crowd_clock >= CROWD_REROLL) {
		crowd_clock = 0;
		crowd_target = BOTS_LOW + rng.next_int(BOTS_HIGH - BOTS_LOW + 1);
	}
	int living = 0;
	for (Snake *s : snakes) if (!s->is_player && s->alive) living++;
	for (size_t n = 0; n < snakes.size(); n++) {
		Snake *s = snakes[n];
		if (s->is_player || s->alive) continue;
		s->respawn_in -= dt;
		if (s->respawn_in <= 0 && living < crowd_target) {
			spawn_bot(s, false);
			living++;
		}
	}
	int total = (int)snakes.size() - 1;
	while (total < crowd_target) {
		Snake *s = new_bot();
		s->respawn_in = rng.next_float() * 2.0f;
		total++;
	}
}

void Arena::refresh_ranking() {
	ranking.clear();
	for (Snake *s : snakes) if (s->alive) ranking.push_back(s);
	std::stable_sort(ranking.begin(), ranking.end(), [](Snake *a, Snake *b) { return a->mass > b->mass; });
	auto it = std::find(ranking.begin(), ranking.end(), player);
	player_rank = it != ranking.end() ? (int)(it - ranking.begin()) + 1 : (int)ranking.size() + 1;
}

// --- Treasure creatures (v16) ---------------------------------------------------------------------------------

float Creature::radius() const {
	switch (kind) {
		case PIGGY: return 58.0f;
		case SLIME: return 52.0f;
		case SLIME_BIT: return 28.0f;
		case TRUCK: return 95.0f;
		default: return 85.0f;
	}
}

namespace {
// How fast each kind runs, as a share of the run speed; the slime moves in hops.
const float CREATURE_PACE[CREATURE_KINDS] = {1.0f, 1.08f, 1.2f, 0.92f, 1.0f};
} // namespace

int Arena::spawn_creature(int kind, float x, float y) {
	for (int i = 0; i < CREATURE_SLOTS; i++) {
		Creature &c = creatures[i];
		if (c.alive) continue;
		c = Creature();
		c.kind = kind;
		c.alive = true;
		c.x = c.px = c.wander_x = x;
		c.y = c.py = c.wander_y = y;
		c.heading = rng.next_float() * TAU_F;
		c.life = kind == SLIME_BIT ? 18.0f : kind == CRAB ? CREATURE_LIFE * 1.4f : kind == TRUCK ? TRUCK_LIFE : CREATURE_LIFE;
		c.phase = rng.next_float() * 10.0f;
		return i;
	}
	return -1;
}

void Arena::debug_creature(int kind) {
	// Test hook: on screen just ahead of the player, spread out by kind.
	float d = 300.0f;
	float side = (kind - 1.5f) * 0.6f;
	int i = spawn_creature(kind, player->hx + std::cos(player->heading + side) * d, player->hy + std::sin(player->heading + side) * d);
	if (i >= 0) {
		Happening &h = feed.post(CREATURE_IN, player->id);
		h.art = kind;
		h.x = creatures[i].x;
		h.y = creatures[i].y;
	}
}

void Arena::creature_loot(float x, float y, float ring, int coins, int food, float worth) {
	for (int k = 0; k < coins + food; k++) {
		bool coin = k < coins;
		int n = coin ? coins : food;
		int j = coin ? k : k - coins;
		float a = j * TAU_F / std::max(1, n) + rng.next_float() * 0.5f + (coin ? 0.0f : 0.3f);
		float r = ring * (0.45f + rng.next_float() * 0.75f);
		float px = x + std::cos(a) * r, py = y + std::sin(a) * r;
		if (dist(px, py, CENTER, CENTER) > ARENA_RADIUS - BURST_RIM || in_wall(px, py, 10.0f)) continue;
		if (coin) pantry.add(px, py, COIN, 0, 0, clock, 30.0f, rng.next_float() * TAU_F);
		else pantry.add(px, py, DROP, rng.next_int(FOOD_ART), worth, clock, DROP_LIFE_MIN, rng.next_float() * TAU_F);
	}
}

void Arena::creature_bumped(Creature &c, Snake *by) {
	c.hits++;
	c.hit_cool = 0.8f;
	c.hurt = 0.6f;
	c.hide = 0;
	c.dash = CREATURE_DASH;
	int kind = c.kind;
	float cx0, cy0;
	// Knocked away from the head that hit it, so a bump reads as a bump and the next one takes a chase.
	float a = mathx::heading(by->hx, by->hy, c.x, c.y);
	float push = by->radius() + c.radius() + 70.0f;
	c.x = by->hx + std::cos(a) * push;
	c.y = by->hy + std::sin(a) * push;
	c.heading = a;
	c.stamina = std::max(c.stamina, 0.45f);
	cx0 = c.x;
	cy0 = c.y;
	float ring = std::max(140.0f, c.radius() * 2.4f);
	if (c.hits < c.needs()) {
		// v16: coins cut ~60% (players got far too many); the rest of the loot is food, so the burst looks as big.
		if (c.kind == CRAB) creature_loot(c.x, c.y, ring, 2, 6, 5.0f);
		else creature_loot(c.x, c.y, ring, 1, 3, 4.0f);
		Happening &h = feed.post(CREATURE_HIT, by->id);
		h.art = c.kind;
		h.x = c.x;
		h.y = c.y;
		h.amount = (float)c.hits;
		return;
	}
	c.alive = false;
	switch (c.kind) {
		case PIGGY: creature_loot(c.x, c.y, ring * 1.3f, 10, 20, 5.0f); break;
		case SLIME:
			creature_loot(c.x, c.y, ring, 2, 5, 4.0f);
			for (int k = 0; k < 3; k++) {
				float ba = a + (k - 1) * 1.6f;
				int j = spawn_creature(SLIME_BIT, c.x + std::cos(ba) * 70.0f, c.y + std::sin(ba) * 70.0f);
				if (j >= 0) {
					creatures[j].heading = ba;
					creatures[j].scared = 1.0f;
					creatures[j].hit_cool = 0.6f;
				}
			}
			break;
		case SLIME_BIT: creature_loot(c.x, c.y, ring, 2, 5, 4.0f); break;
		default:
			creature_loot(c.x, c.y, ring * 1.6f, 25, 47, 7.0f);
			place_flask(random_perk(rng), 30.0f, c.x, c.y);
			break;
	}
	// c may now hold a slime bit (the slot was free again), so report what was caught from the copies.
	Happening &h = feed.post(CREATURE_CAUGHT, by->id);
	h.art = kind;
	h.label = by->name;
	h.x = cx0;
	h.y = cy0;
}

void Arena::run_creatures(float dt) {
	if (player->alive) {
		creature_clock -= dt;
		if (creature_clock <= 0) {
			creature_clock = CREATURE_EVERY + rng.next_float() * CREATURE_SPREAD;
			int roaming = 0;
			for (const Creature &c : creatures) if (c.alive && (c.kind == PIGGY || c.kind == SLIME)) roaming++;
			if (roaming < CREATURES_AT_ONCE) {
				int kind = rng.next_bool() ? PIGGY : SLIME;
				for (int attempt = 0; attempt < 12; attempt++) {
					float a = rng.next_float() * TAU_F;
					float d = SPAWN_OUT_OF_SIGHT * 0.8f + rng.next_float() * 600.0f;
					float x = player->hx + std::cos(a) * d, y = player->hy + std::sin(a) * d;
					if (dist(x, y, safe_x(), safe_y()) > safe_r() * 0.88f) continue;
					int i = spawn_creature(kind, x, y);
					if (i >= 0) {
						Happening &h = feed.post(CREATURE_IN, player->id);
						h.art = kind;
						h.x = x;
						h.y = y;
					}
					break;
				}
			}
		}
		truck_clock -= dt;
		if (truck_clock <= 0) {
			truck_clock = TRUCK_EVERY + rng.next_float() * TRUCK_SPREAD;
			bool driving = false;
			for (const Creature &c : creatures) if (c.alive && c.kind == TRUCK) driving = true;
			for (int attempt = 0; !driving && attempt < 12; attempt++) {
				// Off screen to one side, heading across the player's area so they see it pass and can follow.
				float a = rng.next_float() * TAU_F;
				float x = player->hx + std::cos(a) * TRUCK_SPAWN, y = player->hy + std::sin(a) * TRUCK_SPAWN;
				if (dist(x, y, safe_x(), safe_y()) > safe_r() * 0.85f) continue;
				int i = spawn_creature(TRUCK, x, y);
				if (i < 0) break;
				Creature &t = creatures[i];
				t.heading = mathx::heading(x, y, player->hx, player->hy) + (rng.next_float() - 0.5f) * 0.6f;
				t.speed = CRUISE_SPEED * TRUCK_SPEED;
				Happening &h = feed.post(CREATURE_IN, player->id);
				h.art = TRUCK;
				h.x = x;
				h.y = y;
				break;
			}
		}
		if (!crab_seen && play_time >= crab_at) {
			crab_seen = true;
			float a = rng.next_float() * TAU_F;
			float x = player->hx + std::cos(a) * SPAWN_OUT_OF_SIGHT, y = player->hy + std::sin(a) * SPAWN_OUT_OF_SIGHT;
			float dd = dist(x, y, safe_x(), safe_y()), lim = safe_r() * 0.85f;
			if (dd > lim) {
				x = safe_x() + (x - safe_x()) / dd * lim;
				y = safe_y() + (y - safe_y()) / dd * lim;
			}
			int i = spawn_creature(CRAB, x, y);
			if (i >= 0) {
				Happening &h = feed.post(CREATURE_IN, player->id);
				h.art = CRAB;
				h.x = x;
				h.y = y;
			}
		}
	}
	for (int i = 0; i < CREATURE_SLOTS; i++) {
		Creature &c = creatures[i];
		if (!c.alive) continue;
		c.px = c.x;
		c.py = c.y;
		c.life -= dt;
		c.phase += dt;
		c.hit_cool = std::max(0.0f, c.hit_cool - dt);
		c.hurt = std::max(0.0f, c.hurt - dt);
		if (c.life <= 0) {
			c.alive = false; // got away
			continue;
		}
		if (c.kind == TRUCK) {
			run_truck(c, dt);
			continue;
		}
		float cr = c.radius();
		float flee = CREATURE_FLEE + cr;
		float best = flee * flee;
		Snake *threat = nullptr, *hitter = nullptr;
		for (Snake *s : snakes) {
			if (!s->alive) continue;
			float d = d2(s->hx, s->hy, c.x, c.y);
			float touch = s->radius() + cr * 0.8f;
			if (c.hit_cool <= 0 && d < touch * touch && (!hitter || s->is_player)) hitter = s;
			if (d < best) {
				best = d;
				threat = s;
			}
		}
		if (hitter) {
			creature_bumped(c, hitter);
			if (!c.alive) continue;
		}
		float want_dir = c.heading, want_speed;
		if (threat) {
			c.scared = std::min(1.0f, c.scared + dt * 4.0f);
			float d = std::sqrt(best);
			want_dir = mathx::heading(threat->hx, threat->hy, c.x, c.y) + std::sin(c.phase * 2.3f) * 0.45f;
			c.stamina = std::max(0.0f, c.stamina - dt * CREATURE_DRAIN);
			if (c.kind == CRAB && c.hide <= 0 && c.stamina < 0.4f && d < 380.0f) c.hide = 2.2f;
			// Fresh it outruns a cruising worm (1.25x); worn out a cruising worm catches it, a sprint always does.
			want_speed = CRUISE_SPEED * (0.75f + 0.5f * c.stamina) * CREATURE_PACE[c.kind];
		} else {
			c.scared = std::max(0.0f, c.scared - dt * 1.5f);
			c.stamina = std::min(1.0f, c.stamina + dt * CREATURE_REST);
			if (d2(c.x, c.y, c.wander_x, c.wander_y) < 60.0f * 60.0f || rng.next_float() < dt * 0.15f) {
				float a = rng.next_float() * TAU_F, r = 200.0f + rng.next_float() * 400.0f;
				c.wander_x = c.x + std::cos(a) * r;
				c.wander_y = c.y + std::sin(a) * r;
			}
			want_dir = mathx::heading(c.x, c.y, c.wander_x, c.wander_y);
			want_speed = CRUISE_SPEED * 0.35f * CREATURE_PACE[c.kind];
		}
		if (c.dash > 0) {
			// Panic dash straight away from whoever bumped it: a moment faster than a sprint, so each bump is a chase.
			c.dash -= dt;
			want_dir = c.heading;
			want_speed = SPRINT_SPEED * 1.15f * CREATURE_PACE[c.kind];
			c.speed = want_speed;
		}
		if (c.hide > 0) {
			c.hide -= dt;
			want_speed = 0;
			if (c.hide <= 0) c.stamina = std::max(c.stamina, 0.6f);
		}
		// Stay inside the play area: steer back to the middle near the rim (or the zone's edge).
		float sx = safe_x(), sy = safe_y(), sr = safe_r() - cr - 150.0f;
		float dc = dist(c.x, c.y, sx, sy);
		if (dc > sr * 0.92f) want_dir = mathx::heading(c.x, c.y, sx, sy) + std::sin(c.phase) * 0.5f;
		c.heading = mathx::turn_toward(c.heading, want_dir, 5.0f * dt);
		wall_steer(c.x, c.y, c.heading, cr + 260.0f, 9.0f, dt);
		c.speed = mathx::approach(c.speed, want_speed, 900.0f * dt);
		float hop = c.kind == SLIME || c.kind == SLIME_BIT ? 0.3f + 1.4f * std::max(0.0f, std::sin(c.phase * 7.0f)) : 1.0f;
		c.x += std::cos(c.heading) * c.speed * hop * dt;
		c.y += std::sin(c.heading) * c.speed * hop * dt;
		wall_push(c.x, c.y, cr);
		float moved = dist(c.x, c.y, sx, sy);
		if (moved > sr && moved > 1.0f) {
			c.x = sx + (c.x - sx) / moved * sr;
			c.y = sy + (c.y - sy) / moved * sr;
		}
	}
}

void Arena::run_truck(Creature &c, float dt) {
	// A lazy S-shaped drive: the heading swings slowly from side to side; it turns back in near the edge.
	float want = c.heading + std::sin(c.phase * 0.55f) * 0.35f * dt;
	float sx = safe_x(), sy = safe_y(), sr = safe_r() - c.radius() - 300.0f;
	if (dist(c.x, c.y, sx, sy) > sr * 0.9f) want = mathx::turn_toward(c.heading, mathx::heading(c.x, c.y, sx, sy), 0.9f * dt);
	wall_steer(c.x, c.y, want, c.radius() + 450.0f, 1.6f, dt);
	c.heading = mathx::wrap(want);
	c.speed = CRUISE_SPEED * TRUCK_SPEED;
	c.x += std::cos(c.heading) * c.speed * dt;
	c.y += std::sin(c.heading) * c.speed * dt;
	wall_push(c.x, c.y, c.radius());
	float moved = dist(c.x, c.y, sx, sy);
	if (moved > sr && moved > 1.0f) {
		c.x = sx + (c.x - sx) / moved * sr;
		c.y = sy + (c.y - sy) / moved * sr;
	}
	// Food tumbles out of the back, spread a little to both sides.
	float back = c.radius() * 0.75f;
	float bx = c.x - std::cos(c.heading) * back, by = c.y - std::sin(c.heading) * back;
	float nx = -std::sin(c.heading), ny = std::cos(c.heading);
	c.drop_clock -= dt;
	while (c.drop_clock <= 0) {
		c.drop_clock += TRUCK_DROP_GAP;
		float side = (rng.next_float() - 0.5f) * c.radius() * 1.4f;
		pantry.add(bx + nx * side, by + ny * side, DROP, rng.next_int(FOOD_ART), TRUCK_DROP_WORTH, clock,
			DROP_LIFE_MIN + rng.next_float() * DROP_LIFE_SPREAD, rng.next_float() * TAU_F);
	}
	c.coin_clock -= dt;
	if (c.coin_clock <= 0) {
		c.coin_clock = TRUCK_COIN_GAP;
		pantry.add(bx, by, COIN, 0, 0, clock, 30.0f, rng.next_float() * TAU_F);
	}
}

int Arena::food_art() {
	int art = rng.next_int(FOOD_ART);
	if (critters_on && rng.next_float() > critter_keep[art]) art = rng.next_int(FOOD_ART);
	return art;
}

// Walking food near the player (only there: nobody sees the rest, and it keeps the cost to a few hundred pellets).
// Stateless: each critter's wandering comes from the clock and its own wobble phase.
void Arena::run_critters(float dt) {
	if (!critters_on || !player->alive) return;
	constexpr float RANGE = 1500.0f, EDGE = 250.0f;
	float px = player->hx, py = player->hy;
	critter_near.clear();
	pantry.for_each_near(px, py, RANGE, [&](int i) {
		if (pantry.live[i] && pantry.kind[i] == FOOD && critter_move[pantry.art[i]] != STILL) critter_near.push_back(i);
	});
	float near_r = player->radius() * 1.5f;
	for (int i : critter_near) {
		float x = pantry.x[i], y = pantry.y[i], w = pantry.wobble[i];
		float &d = pantry.dir[i];
		float dh = dist(x, y, px, py) - near_r; // gap to the player's head
		float away = mathx::heading(px, py, x, y);
		float speed = 0;
		switch (critter_move[pantry.art[i]]) {
			case CRAWL:
				d += std::sin(clock * 0.7f + w * 3.0f) * 0.9f * dt;
				speed = 20.0f;
				break;
			case HOP:
				// Sits still; with a head close it hops away in short bursts.
				if (dh < 230.0f && std::fmod(clock * 1.6f + w, 1.0f) < 0.3f) {
					d = mathx::turn_toward(d, away + std::sin(w * 7.0f) * 0.5f, 12.0f * dt);
					speed = 380.0f;
				}
				break;
			case FLUTTER:
				d += std::sin(clock * 1.3f + w * 5.0f) * 1.8f * dt;
				speed = 34.0f;
				break;
			case RUN:
				// Runs from the player a little slower than a cruising worm: a short chase, or a sprint, catches it.
				if (dh < 420.0f) {
					d = mathx::turn_toward(d, away + std::sin(clock * 2.0f + w) * 0.4f, 6.0f * dt);
					speed = CRUISE_SPEED * 0.88f;
				} else {
					d += std::sin(clock * 0.9f + w * 3.0f) * 0.8f * dt;
					speed = 26.0f;
				}
				break;
			default:
				break;
		}
		if (speed <= 0) continue;
		// Turn back in before the arena edge.
		if (dist(x, y, CENTER, CENTER) > ARENA_RADIUS - EDGE) d = mathx::turn_toward(d, mathx::heading(x, y, CENTER, CENTER), 4.0f * dt);
		wall_steer(x, y, d, 70.0f, 8.0f, dt);
		d = mathx::wrap(d);
		float to_x = x + std::cos(d) * speed * dt, to_y = y + std::sin(d) * speed * dt;
		if (in_wall(to_x, to_y, 15.0f)) continue;
		pantry.relocate(i, to_x, to_y);
	}
}

} // namespace worm
