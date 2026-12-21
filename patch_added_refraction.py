#!/usr/bin/env python3
# PrismWave: added refraction foundation. Run from ~/PrismWave. Safe: stops if any piece is not found.
import os, sys
B = os.path.join("app", "src", "main", "java", "com", "prismwave", "app")

def edit(name, pairs):
    p = os.path.join(B, name)
    t = open(p, encoding="utf-8").read()
    for old, new, many in pairs:
        n = t.count(old)
        if n == 0:
            if new in t:
                print("  already applied in", name); continue
            sys.exit("NOT FOUND in %s:\n%s" % (name, old))
        if n > 1 and not many:
            sys.exit("FOUND %d TIMES in %s:\n%s" % (n, name, old))
        t = t.replace(old, new)
    open(p, "w", encoding="utf-8").write(t)
    print("patched", name)

edit("Theme.kt", [(
"    ,Palette(Color(0xFF0F0720), Color(0xFF1B1038), Color(0xFF2A1A52), Color(0xFFCDBBF5))  // Vibrant: deep violet, strong cover colors\n)",
"    ,Palette(Color(0xFF0F0720), Color(0xFF1B1038), Color(0xFF2A1A52), Color(0xFFCDBBF5))  // Vibrant: deep violet, strong cover colors\n    ,Palette(Rf.Charcoal, Rf.S1, Rf.S2, Rf.Dim)  // Refraction: charcoal, spectral violet, electric cyan\n)", False)])

edit("MainActivity.kt", [
("StudioPrefs.init(appCtx); AppColors.init(appCtx) }",
 "StudioPrefs.init(appCtx); AppColors.init(appCtx); Refraction.migrate(appCtx) }", False),
("else if (Opts.theme == 5) 1.5f else 1f)",
 "else if (Opts.theme == 5) 1.5f else if (Opts.theme == 6) 0.7f else 1f)", False),
(".drawBehind { drawRect(Brush.verticalGradient(listOf(tintTop, tintBot))) }",
 ".drawBehind { drawRect(Brush.verticalGradient(listOf(tintTop, tintBot))); if (Opts.theme == 6 && !Opts.lite) refractionAtmosphere() }", False)])

edit("Components.kt", [
("Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.04f))),",
 "if (Rf.on) Rf.edge() else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.04f))),", False),
(".background(if (selected) accent else Color.White.copy(alpha = 0.10f))",
 ".rfChipBg(selected, accent)", False),
("modifier.size(34.dp).clip(CircleShape).background(accent),",
 "modifier.size(34.dp).clip(CircleShape).rfFill(accent),", False)])

edit("Screens.kt", [
("Text(title, color = Color.White, fontFamily = PrismFont, fontSize = 31.sp, fontWeight = FontWeight.Bold)",
 "Text(title, color = Color.White, fontFamily = PrismFont, fontSize = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp)", False),
(".background(if (cur) s.accent.copy(alpha = 0.18f) else Color.Transparent)",
 ".rfTile(cur, s.accent)", False),
("Cover(song, Modifier.size(150.dp).trackCover(cref), 20.dp, 44.sp)",
 "Cover(song, Modifier.size(150.dp).trackCover(cref).rfHair(20.dp, cur), 20.dp, 44.sp)", False),
("item { HomeShelf(history, s) }",
 "item { if (Rf.on) RfRecentShelf(history, s) else HomeShelf(history, s) }", True),
("""            val pink = Color(0xFFFF6B8A)
            val gold = s.accent
            val teal = Color(0xFF4DB6AC)
            val blue = Color(0xFF7C9CFF)
            val violet = Color(0xFFB07CFF)""",
"""            val pink = if (Rf.on) Rf.Magenta else Color(0xFFFF6B8A)
            val gold = s.accent
            val teal = if (Rf.on) Rf.Cyan else Color(0xFF4DB6AC)
            val blue = if (Rf.on) Rf.Indigo else Color(0xFF7C9CFF)
            val violet = if (Rf.on) Rf.Orchid else Color(0xFFB07CFF)""", False)])
print("done: now git add -A, commit, push")
