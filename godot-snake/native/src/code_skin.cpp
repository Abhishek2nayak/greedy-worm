// Code skins: plain-colour worms drawn entirely in code, in any colour (docs/ARCHITECTURE.md §8, "code skins").
// Classic look: a soft, smooth tube with no outline, big googly eyes side by side near the front, and (v16) a huge
// goofy grin across the tip: a cheesy row of teeth when closed, a wide-open D with buck teeth and a tongue when eating. They go through the normal skin path (strip mesh + face layers + moods); only the pictures come from here:
//   make_code_strip(colours)  body strip, 512x128 with segments and shading (more colours = a seamless gradient)
//   make_code_head(colour)    the head disc for the face's base layer, half resolution (204x204)
//   make_code_face()          one face atlas shared by every code worm (eyes, mouths, moods) + its slot rects
// Per colour that is ~0.2 MB, against ~4-6 MB of textures per PNG skin. Canvas conventions as SKIN_STANDARD: 512 head
// canvas, disc radius 200 at the centre, head facing +X (the face's forehead points -X, the mouth sits at +X).

#include "worm_sim.h"

#include <algorithm>
#include <cmath>

using namespace godot;

namespace {

constexpr float ATLAS_SCALE = 0.5f;
constexpr int ATLAS_W = 256, ATLAS_H = 512;
constexpr float C = 256.0f, R = 200.0f;
constexpr float AA = 2.0f; // edge softness in canvas px (one atlas px)
constexpr float PI = 3.14159265f;

const Color INK(0.07f, 0.05f, 0.09f);
const Color WHITE(1, 1, 1);
const Color RIM(0.93f, 0.33f, 0.50f);       // pink ring round the eyes
const Color MOUTH(0.90f, 0.08f, 0.12f);     // red oval mouth
const Color MOUTH_IN(0.45f, 0.03f, 0.08f);  // inside of the open mouth

// Face layout on the 512 canvas.
constexpr float EX = C + 20.0f, EY = 60.0f, ER = 62.0f; // big googly eyes, side by side, almost touching
// The grin: the part of a circle round (GX, C) of radius GR in front of the line x = GL, so it is a "D" lying across
// the tip, almost as wide as the head (its corners stay clear of the eyes).
constexpr float GX = C + 20.0f, GR = 172.0f, GL = C + 100.0f;

float cov(float d) { return std::clamp(0.5f - d / AA, 0.0f, 1.0f); }
float sd_box(float x, float y, float cx, float cy, float hx, float hy, float r) {
	float qx = std::fabs(x - cx) - hx + r, qy = std::fabs(y - cy) - hy + r;
	return std::sqrt(std::max(qx, 0.0f) * std::max(qx, 0.0f) + std::max(qy, 0.0f) * std::max(qy, 0.0f)) +
			std::min(std::max(qx, qy), 0.0f) - r;
}
float len(float x, float y) { return std::sqrt(x * x + y * y); }
float sd_circle(float x, float y, float cx, float cy, float r) { return len(x - cx, y - cy) - r; }
float sd_ellipse(float x, float y, float cx, float cy, float rx, float ry) {
	return (len((x - cx) / rx, (y - cy) / ry) - 1.0f) * std::min(rx, ry);
}
float sd_segment(float x, float y, float ax, float ay, float bx, float by, float w) {
	float px = x - ax, py = y - ay, dx = bx - ax, dy = by - ay;
	float h = std::clamp((px * dx + py * dy) / (dx * dx + dy * dy), 0.0f, 1.0f);
	return len(px - dx * h, py - dy * h) - w * 0.5f;
}
// Round-capped arc of radius r round (cx, cy) from angle a0 to a1 (a0 < a1), stroke width w.
float sd_arc(float x, float y, float cx, float cy, float r, float a0, float a1, float w) {
	float a = std::atan2(y - cy, x - cx);
	float mid = (a0 + a1) * 0.5f, half = (a1 - a0) * 0.5f;
	if (std::fabs(std::remainder(a - mid, 2.0f * PI)) <= half) return std::fabs(len(x - cx, y - cy) - r) - w * 0.5f;
	float e0 = len(x - (cx + std::cos(a0) * r), y - (cy + std::sin(a0) * r));
	float e1 = len(x - (cx + std::cos(a1) * r), y - (cy + std::sin(a1) * r));
	return std::min(e0, e1) - w * 0.5f;
}

// Signed distance to the grin "D" (scaled by k round its flat edge, for the open mouth).
float sd_grin(float x, float y, float back) {
	float circle = len(x - GX, y - C) - GR;
	float flat = GL - back - x;
	return std::max(circle, flat);
}

// One premultiplied pixel, painted back to front.
struct Px {
	float r = 0, g = 0, b = 0, a = 0;
	void over(const Color &c, float k) {
		k = std::clamp(k * c.a, 0.0f, 1.0f);
		if (k <= 0.0f) return;
		r = c.r * k + r * (1 - k);
		g = c.g * k + g * (1 - k);
		b = c.b * k + b * (1 - k);
		a = k + a * (1 - k);
	}
	void add(const Px &o, float w) {
		r += o.r * w;
		g += o.g * w;
		b += o.b * w;
		a += o.a * w;
	}
	Color color() const { return a > 0.0001f ? Color(r / a, g / a, b / a, a) : Color(0, 0, 0, 0); }
};

// The soft tube shading shared by the strip and the head: brighter middle, gently darker toward the edge, a broad
// soft sheen. No outline: the classic smooth look.
Color tube(const Color &base, float e, float sheen) {
	float shade = 1.08f - 0.30f * e * e;
	Color c(base.r * shade, base.g * shade, base.b * shade, 1.0f);
	return c.lerp(WHITE, 0.12f * sheen);
}

void sclera(Px &p, float x, float y, float cy, float grow) {
	float d = sd_circle(x, y, EX, cy, ER * grow);
	p.over(RIM, cov(d - 9.0f));
	p.over(WHITE, cov(d));
}

void pupil(Px &p, float x, float y, float cy, float scale, float dx) {
	float r = 33.0f * scale;
	p.over(INK, cov(sd_circle(x, y, EX + dx, cy, r)));
	p.over(Color(1, 1, 1, 0.9f), cov(sd_circle(x, y, EX + dx - r * 0.35f, cy - r * 0.35f, std::max(3.0f, 7.0f * scale))));
}

Px layer(int slot, float x, float y) {
	Px p;
	float side = y < C ? -1.0f : 1.0f;
	float cy = C + side * EY;
	switch (slot) {
		case WormSim::F_MOUTH_CLOSED: {
			// Cheesy grin: dark-red lips round a full row of white teeth, a gap line between top and bottom teeth,
			// and little tooth lines across.
			float d = sd_grin(x, y, 0.0f);
			p.over(Color(0.45f, 0.02f, 0.06f), cov(d - 7.0f));
			p.over(MOUTH, cov(d - 2.0f));
			float teeth = d + 9.0f;
			if (teeth < AA) {
				Color tooth(1.0f, 0.98f, 0.92f);
				p.over(tooth, cov(teeth));
				float gap = std::fabs(x - (GL + 38.0f)) - 3.0f;
				p.over(Color(0.55f, 0.35f, 0.35f), cov(std::max(gap, teeth)));
				for (int k = -6; k <= 6; k++) {
					float line = std::fabs(y - (C + k * 26.0f)) - 2.0f;
					p.over(Color(0.75f, 0.68f, 0.66f), cov(std::max(line, teeth)) * 0.8f);
				}
				// Soft shading toward the corners so the teeth look round.
				float edge = std::clamp((std::fabs(y - C) - 80.0f) / 70.0f, 0.0f, 1.0f);
				p.over(Color(0.6f, 0.35f, 0.4f, 0.35f * edge), cov(teeth));
			}
			break;
		}
		case WormSim::F_MOUTH_OPEN: {
			// Wide open: dark inside, pink tongue at the front, two big buck teeth hanging from the top lip.
			float d = sd_grin(x, y, 12.0f);
			p.over(Color(0.45f, 0.02f, 0.06f), cov(d - 7.0f));
			p.over(MOUTH, cov(d - 2.0f));
			float in = d + 9.0f;
			p.over(MOUTH_IN, cov(in));
			p.over(Color(1.0f, 0.45f, 0.55f), cov(std::max(sd_ellipse(x, y, GX + GR - 34.0f, C, 44.0f, 82.0f), in)));
			p.over(Color(0.85f, 0.25f, 0.38f), cov(std::max(sd_segment(x, y, GX + GR - 70.0f, C, GX + GR + 4.0f, C, 5.0f), in)));
			for (float sd : {-1.0f, 1.0f}) {
				float t = sd_box(x, y, GL + 14.0f, C + sd * 20.0f, 26.0f, 18.0f, 6.0f);
				p.over(Color(0.6f, 0.5f, 0.5f), cov(t - 2.0f));
				p.over(Color(1.0f, 0.98f, 0.92f), cov(t));
			}
			break;
		}
		case WormSim::F_EYES_OPEN:
			sclera(p, x, y, cy, 1.0f);
			break;
		case WormSim::F_PUPILS:
			pupil(p, x, y, cy, 1.0f, 14.0f);
			break;
		case WormSim::F_EYES_CLOSED:
			// Shut: a lid line bulging toward the front.
			p.over(INK, cov(sd_arc(x, y, EX - 32.0f, cy, 52.0f, -0.9f, 0.9f, 12.0f)));
			break;
		case WormSim::F_EYES_HAPPY:
			// ^ ^ : arcs bulging toward the forehead.
			p.over(INK, cov(sd_arc(x, y, EX + 32.0f, cy, 52.0f, PI - 0.9f, PI + 0.9f, 13.0f)));
			break;
		case WormSim::F_EYES_ANGRY: {
			// Open eyes under a frowning lid: low at the inner side, high at the outer side.
			float ix = EX + 8.0f, iy = C + side * (EY - 50.0f);
			float ox = EX - 56.0f, oy = C + side * (EY + 56.0f);
			float nx = iy - oy, ny = ox - ix;
			float nl = len(nx, ny);
			nx /= nl;
			ny /= nl;
			if (nx < 0) { nx = -nx; ny = -ny; }
			float below = (x - ix) * nx + (y - iy) * ny;
			Px eye;
			sclera(eye, x, y, cy, 1.0f);
			pupil(eye, x, y, cy, 0.9f, 16.0f);
			p.over(eye.color(), std::clamp(0.5f + below / AA, 0.0f, 1.0f));
			p.over(INK, cov(sd_segment(x, y, ix, iy, ox, oy, 14.0f)));
			break;
		}
		case WormSim::F_EYES_WIDE:
			sclera(p, x, y, cy, 1.12f);
			pupil(p, x, y, cy, 0.55f, 0.0f);
			break;
		case WormSim::F_EYES_X: {
			float s = 32.0f;
			float d = std::min(sd_segment(x, y, EX - s, cy - s, EX + s, cy + s, 12.0f),
					sd_segment(x, y, EX - s, cy + s, EX + s, cy - s, 12.0f));
			p.over(INK, cov(d));
			break;
		}
		default:
			break;
	}
	return p;
}

// Slot -> atlas x, y and canvas x, y, w, h. The atlas holds each at half size. The base slot only records where the
// head disc goes; its picture is the per-colour head texture.
struct Place {
	int slot, ax, ay;
	float cx, cy, cw, ch;
};
const Place PLACES[] = {
	{WormSim::F_EYES_OPEN, 0, 0, 198, 118, 156, 276},
	{WormSim::F_PUPILS, 80, 0, 198, 118, 156, 276},
	{WormSim::F_EYES_CLOSED, 160, 0, 198, 118, 156, 276},
	{WormSim::F_EYES_HAPPY, 0, 140, 198, 118, 156, 276},
	{WormSim::F_EYES_ANGRY, 80, 140, 198, 118, 156, 276},
	{WormSim::F_EYES_WIDE, 160, 140, 198, 118, 156, 276},
	{WormSim::F_EYES_X, 0, 280, 198, 118, 156, 276},
	{WormSim::F_MOUTH_CLOSED, 80, 280, 328, 92, 132, 328},
	{WormSim::F_MOUTH_OPEN, 148, 280, 324, 88, 136, 336},
};

} // namespace

Ref<Image> WormSim::make_code_strip(const PackedColorArray &colors) {
	// v18: no longer a flat pipe. The strip spans 4 body widths (strip_widths 4.0) at 128 px per width, so a big worm
	// stays sharp. Across the length: soft segment grooves (RINGS per strip) with a rounded bulge behind each, like an
	// earthworm; across the width: deeper tube shading, a soft back highlight and a darker rim.
	const int W = 512, H = 128;
	const int RINGS = 6;
	Ref<Image> img = Image::create_empty(W, H, false, Image::FORMAT_RGBA8);
	int nc = std::max(1, (int)colors.size());
	for (int x = 0; x < W; x++) {
		Color base = colors.size() ? colors[0] : Color(1, 1, 1);
		if (nc > 1) {
			// Smooth there-and-back through the colours, seamless at the strip's ends.
			float t = 0.5f - 0.5f * std::cos((float)x / W * 2.0f * PI);
			float f = t * (nc - 1);
			int a = std::min((int)f, nc - 1), b = std::min(a + 1, nc - 1);
			base = colors[a].lerp(colors[b], f - a);
		}
		for (int y = 0; y < H; y++) {
			float v = ((y + 0.5f) / H) * 2.0f - 1.0f;
			float e = std::fabs(v);
			// Rings wrap round the tube: toward the sides they bow back, so the body reads as round, not a flat hose.
			float bow = 0.10f * (1.0f - std::sqrt(std::max(0.0f, 1.0f - v * v)));
			float ph = std::fmod((x + 0.5f) * RINGS / (float)W + bow + 1.0f, 1.0f);
			float gd = std::min(ph, 1.0f - ph);
			float groove = std::exp(-(gd / 0.05f) * (gd / 0.05f));
			float bulge = std::exp(-((ph - 0.5f) / 0.28f) * ((ph - 0.5f) / 0.28f));
			float sheen = std::max(0.0f, 1.0f - std::fabs(v + 0.3f) / 0.45f);
			Color c = tube(base, e, sheen * sheen);
			float k = 1.0f - 0.16f * e * e * e * e;                        // deeper round falloff to the sides
			k *= 1.0f - 0.20f * std::clamp((e - 0.86f) / 0.14f, 0.0f, 1.0f); // darker rim reads as an outline
			k *= 1.0f - 0.17f * groove * (1.0f - 0.5f * e);                 // segment groove
			k *= 0.95f + 0.05f * bulge;                                     // each segment swells a little
			c = Color(c.r * k, c.g * k, c.b * k, 1.0f);
			c = c.lerp(WHITE, (0.06f * bulge + 0.10f * sheen) * sheen);
			c.a = std::clamp((1.0f - e) * H * 0.5f, 0.0f, 1.0f);
			img->set_pixel(x, y, c);
		}
	}
	img->generate_mipmaps();
	return img;
}

Ref<Image> WormSim::make_code_ball(const Color &color) {
	// One body ball, +X toward the head. Shaded like the head disc (across the heading, the same tube and sheen) so the
	// chain and the head read as one worm, plus a darker rim so every ball shows as a crescent over the one behind it.
	const int S = 128;
	const float c = S * 0.5f, rad = S * 0.5f - 2.0f;
	Ref<Image> img = Image::create_empty(S, S, false, Image::FORMAT_RGBA8);
	for (int j = 0; j < S; j++) {
		for (int i = 0; i < S; i++) {
			Px acc;
			for (int sy = 0; sy < 2; sy++) {
				for (int sx = 0; sx < 2; sx++) {
					float x = i + 0.25f + 0.5f * sx, y = j + 0.25f + 0.5f * sy;
					float rr = len(x - c, y - c) / rad;
					float v = (y - c) / rad;
					float e = std::min(1.0f, std::max(std::fabs(v), rr * 0.8f));
					float sv = std::max(0.0f, 1.0f - std::fabs(v + 0.25f) / 0.5f);
					Color col = tube(color, e, sv * sv);
					float k = 1.0f - 0.24f * std::clamp((rr - 0.80f) / 0.20f, 0.0f, 1.0f);
					col = Color(col.r * k, col.g * k, col.b * k, 1.0f);
					Px p;
					p.over(col, std::clamp((rad - len(x - c, y - c)) / AA * 2.0f + 0.5f, 0.0f, 1.0f));
					acc.add(p, 0.25f);
				}
			}
			img->set_pixel(i, j, acc.color());
		}
	}
	img->generate_mipmaps();
	return img;
}

Ref<Image> WormSim::make_code_head(const Color &color) {
	// The disc spans canvas 52..460 (radius 200 plus a little room for the soft edge), drawn at half size.
	const int S = 204;
	Ref<Image> img = Image::create_empty(S, S, false, Image::FORMAT_RGBA8);
	for (int j = 0; j < S; j++) {
		for (int i = 0; i < S; i++) {
			Px acc;
			for (int sy = 0; sy < 2; sy++) {
				for (int sx = 0; sx < 2; sx++) {
					float x = 52.0f + (i + 0.25f + 0.5f * sx) / ATLAS_SCALE;
					float y = 52.0f + (j + 0.25f + 0.5f * sy) / ATLAS_SCALE;
					float d = sd_circle(x, y, C, C, R);
					// Shaded across the heading exactly like the body strip (same tube and sheen), so head and body
					// read as one smooth worm instead of a ball stuck on a tube; only the rounded front edge darkens.
					float v = (y - C) / R;
					float e = x <= C ? std::fabs(v) : std::min(1.0f, std::max(std::fabs(v), len(x - C, y - C) / R * 0.9f));
					float sv = std::max(0.0f, 1.0f - std::fabs(v + 0.25f) / 0.5f);
					float sheen = sv;
					Px p;
					p.over(tube(color, e, sheen * sheen), cov(d));
					acc.add(p, 0.25f);
				}
			}
			img->set_pixel(i, j, acc.color());
		}
	}
	img->generate_mipmaps();
	return img;
}

Array WormSim::make_code_face() {
	Ref<Image> atlas = Image::create_empty(ATLAS_W, ATLAS_H, false, Image::FORMAT_RGBA8);
	PackedFloat32Array rects;
	rects.resize(FACE_SLOTS * 6 + 1);
	for (int k = 0; k < rects.size(); k++) rects.set(k, 0.0f);
	for (const Place &pl : PLACES) {
		int w = (int)std::lround(pl.cw * ATLAS_SCALE), h = (int)std::lround(pl.ch * ATLAS_SCALE);
		for (int j = 0; j < h; j++) {
			for (int i = 0; i < w; i++) {
				Px acc;
				for (int sy = 0; sy < 2; sy++) {
					for (int sx = 0; sx < 2; sx++) {
						float x = pl.cx + (i + 0.25f + 0.5f * sx) / ATLAS_SCALE;
						float y = pl.cy + (j + 0.25f + 0.5f * sy) / ATLAS_SCALE;
						acc.add(layer(pl.slot, x, y), 0.25f);
					}
				}
				atlas->set_pixel(pl.ax + i, pl.ay + j, acc.color());
			}
		}
		float *f = rects.ptrw() + pl.slot * 6;
		f[0] = (float)pl.ax;
		f[1] = (float)pl.ay;
		f[2] = pl.cw;
		f[3] = pl.ch;
		f[4] = pl.cx;
		f[5] = pl.cy;
	}
	// Base: where the per-colour head texture is drawn (it has no place in this atlas).
	float *b = rects.ptrw() + F_BASE * 6;
	b[2] = b[3] = 408.0f;
	b[4] = b[5] = 52.0f;
	rects.set(FACE_SLOTS * 6, ATLAS_SCALE);
	atlas->generate_mipmaps();
	Array out;
	out.push_back(atlas);
	out.push_back(rects);
	return out;
}
