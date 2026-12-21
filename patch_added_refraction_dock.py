#!/usr/bin/env python3
# PrismWave: added refraction dock + theme chip. Run from ~/PrismWave AFTER unzipping. Stops if a piece is not found.
import os, sys
B = os.path.join("app", "src", "main", "java", "com", "prismwave", "app")

def edit(name, pairs):
    p = os.path.join(B, name)
    t = open(p, encoding="utf-8").read()
    for old, new in pairs:
        n = t.count(old)
        if n == 0:
            if new in t:
                print("  already applied in", name); continue
            sys.exit("NOT FOUND in %s:\n%s" % (name, old))
        if n > 1:
            sys.exit("FOUND %d TIMES in %s:\n%s" % (n, name, old))
        t = t.replace(old, new)
    open(p, "w", encoding="utf-8").write(t)
    print("patched", name)

edit("NavStyles.kt", [
(".background(Color.White.copy(alpha = 0.20f))", ".rfCapsule()"),
("if (sel) s.accent else Color.White.copy(alpha = 0.96f)", "if (sel) (if (Rf.on) Rf.Cyan else s.accent) else Color.White.copy(alpha = 0.96f)")])

edit("DockUi.kt", [
("val light = lerp(color, Color.White, 0.55f)", "val light = if (Rf.on) Rf.Cyan else lerp(color, Color.White, 0.55f)"),
("0.80f to color,", "0.80f to (if (Rf.on) Rf.Magenta else color),")])

edit("Settings2.kt", [
('listOf("Warm", "Dark", "AMOLED", "Midnight", "ArchiveTune", "Vibrant"), Opts.theme, a',
 'listOf("Warm", "Dark", "AMOLED", "Midnight", "ArchiveTune", "Vibrant", "Refraction"), Opts.theme, a'),
("            Opts.theme = it\n            Opts.save()\n        }\n        PfAccent(s)",
 "            Opts.theme = it\n            Opts.save()\n            if (it == 6 && !Opts.livingBg) {\n                AppColors.pick(Rf.Violet)\n                s.accent = Rf.Violet\n                s.saveSettings()\n            }\n        }\n        PfAccent(s)"),
('    PfChange("Added local files, immersive blur setting and soft song switch", a, listOf(',
 '    PfChange("Added Refraction design", a, listOf(\n        "New Refraction theme: charcoal with violet, cyan and magenta light. Settings, Appearance, Theme",\n        "Menu bar: the chosen tab sits in a violet to cyan glass capsule with a cyan icon",\n        "Mini player: the ring of light runs in cyan and magenta",\n        "Home: Recently played has a wide hero tile, Quick picks are tonal tiles, Library tiles use the new colors"\n    ))\n    PfChange("Added local files, immersive blur setting and soft song switch", a, listOf(')])
print("done: now git add -A, commit, push")
