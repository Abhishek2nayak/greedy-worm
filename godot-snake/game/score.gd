class_name Score
extends RefCounted
## Length shown as points, in the global format: 1,234,567 with thousands grouping, short forms 320K / 1.5M / 2.1B.
## (Was Indian grouping with lakh/crore short forms until 2026-12-08.) Port of Score.kt.

const SCALE := 10
const THOUSAND := 1000
const MILLION := 1000000
const BILLION := 1000000000


static func of(mass: float) -> int:
	return int(maxf(mass, 0.0) * SCALE)


static func full(mass: float) -> String:
	return indian(of(mass))


## Short form for tight places (leaderboard): numbers below 100,000 in full, then 320K, 1.5M, 15M, 2.1B.
static func short(mass: float) -> String:
	var n := of(mass)
	if n >= BILLION:
		return _tenths(n, BILLION) + "B"
	if n >= 10 * MILLION:
		return "%dM" % (n / MILLION)
	if n >= MILLION:
		return _tenths(n, MILLION) + "M"
	if n >= 100 * THOUSAND:
		return "%dK" % (n / THOUSAND)
	return indian(n)


static func _tenths(n: int, unit: int) -> String:
	var t := n * 10 / unit
	return str(t / 10) if t % 10 == 0 else "%d.%d" % [t / 10, t % 10]


## A whole number with thousands grouping: 1234567 -> "1,234,567". (The name is kept from the old Indian grouping so
## no caller had to change.)
static func indian(n: int) -> String:
	var s := str(absi(n))
	var out := ""
	for i in s.length():
		if i > 0 and (s.length() - i) % 3 == 0:
			out += ","
		out += s[i]
	return ("-" if n < 0 else "") + out
