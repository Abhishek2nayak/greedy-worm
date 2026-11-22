class_name Score
extends RefCounted
## Length shown as points, with Indian digit grouping and lakh/crore short forms. Port of Score.kt.

const SCALE := 10
const LAKH := 100000
const CRORE := 10000000


static func of(mass: float) -> int:
	return int(maxf(mass, 0.0) * SCALE)


static func full(mass: float) -> String:
	return indian(of(mass))


static func short(mass: float) -> String:
	var n := of(mass)
	if n >= CRORE:
		return _tenths(n, CRORE) + "Cr"
	if n >= 10 * LAKH:
		return "%dL" % (n / LAKH)
	if n >= LAKH:
		return _tenths(n, LAKH) + "L"
	return indian(n)


static func _tenths(n: int, unit: int) -> String:
	var t := n * 10 / unit
	return str(t / 10) if t % 10 == 0 else "%d.%d" % [t / 10, t % 10]


static func indian(n: int) -> String:
	var s := str(n)
	if s.length() <= 3:
		return s
	var head := s.substr(0, s.length() - 3)
	var out := ""
	for i in head.length():
		if i > 0 and (head.length() - i) % 2 == 0:
			out += ","
		out += head[i]
	return out + "," + s.substr(s.length() - 3)
