# Tide Emperor asset checks

The 13 requested assets and both concept alternates are 1024×1024 RGBA PNGs. They were made with the built-in image generator using the verbatim prompt blocks in `../PROMPTS.md`. Each head edit used the saved `head_master.png` as its source.

- `concept.png`, `concept_alt1.png`, and `concept_alt2.png` retain the tiled ground, exterior lightning, and trail specified in the concept prompt. These details fail the transparent-background and no-exterior-glow checks. The alternate images have transparent side padding. Crest spacing varies along the serpent.
- `segment.png` has an extra curved rim and an aquamarine gem in all three attempts. The selected plate’s gold ornament extends into the area intended to stay plain.
- `segment_b.png` adds a three-tip wave crest above the existing gem, so the accent has two gems. Its outline and surface details differ slightly from the base plate.
- `head_master.png` fills about 77% of the canvas width. Its 788×820 visible bounds are slightly taller than wide. Its pupils taper downward and sit near the middle of the visible irises.
- The nine `v_*.png` edits have differences outside the requested edit areas, including in shading, texture, and edge alpha. The visible bounds stay within four pixels of the master per edge. The wide-eye edit also raises the brows, the faceless edit changes adjacent beard curls, and the open-mouth edit reshapes the surrounding moustache and beard.
- The plates and head sprites have transparent backgrounds. Some edges retain a thin colored fringe from the generated cutouts.
