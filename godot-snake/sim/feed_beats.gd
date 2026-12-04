class_name Feed
extends RefCounted
## Happenings the native sim reports each step (sim/Feed.kt's Beat).

enum Beat { ATE, COIN, PERK, TREAT, PLAYER_KILL, PLAYER_FELL, FELL, MEGA_FLASK, ZONE_SHRINK, RED_WARN, RED_ARMED, RED_BLAST, BOSS_IN, BOSS_DOWN, RED_CUT, CREATURE_IN, CREATURE_HIT, CREATURE_CAUGHT }
