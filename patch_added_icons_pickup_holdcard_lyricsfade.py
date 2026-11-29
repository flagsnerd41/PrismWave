import os, sys
base = os.path.expanduser("~/PrismWave/app/src/main/java/com/prismwave/app/")

def patch(name, pairs):
    p = base + name
    raw = open(p, encoding="utf-8", newline="").read()
    nl = "\r\n" if "\r\n" in raw else "\n"
    s = raw.replace("\r\n", "\n")
    for old, new in pairs:
        if s.count(old) != 1:
            print("anchor problem in", name, "->", old[:60].replace("\n", "|"), "count", s.count(old))
            sys.exit(1)
        s = s.replace(old, new)
    open(p, "w", encoding="utf-8", newline="").write(s.replace("\n", nl))
    print("patched", name)

patch("NavStyles.kt", [
    ("LiveNavIcon(tabs.indexOf(t), sel, fg)", "AppleIcon(tabs.indexOf(t), sel, fg)"),
    ("Icon(Icons.Rounded.Search, contentDescription = null, tint = if (searchSel) s.accent else Color.White, modifier = Modifier.size(28.dp).liquidGlyph())",
     "AppleIcon(3, searchSel, if (searchSel) s.accent else Color.White, 28.dp)"),
])

patch("Screens.kt", [
    ("            if (heroList != null || ytList == null) {\n",
     "            if (history.isNotEmpty()) item { PickUpSection(s, history) }\n            if (heroList != null || ytList == null) {\n"),
])

patch("MainActivity.kt", [
    ("                MiniPlayer(s)\n                DockNav(s)", "                MiniPlayerHold(s)\n                DockNav(s)"),
    ("            CoverFlight(s)\n            PagesHost(s)", "            CoverFlight(s)\n            HoldCardHost(s)\n            PagesHost(s)"),
])

patch("LyricsStage.kt", [
    ("        // 5. the full lyrics\n        if (fullVisible) {",
     "        // 5. the full lyrics\n        val ctl = rememberLyricsControlFade(fullVisible)\n        if (fullVisible) {"),
    ("                    .navigationBarsPadding()\n            ) {\n                Spacer(Modifier.height(with(density) { (smallTop + smallSize + 8f * dp).toDp() }))",
     "                    .navigationBarsPadding()\n                    .lyricsIdleWatch(ctl)\n            ) {\n                Spacer(Modifier.height(with(density) { (smallTop + smallSize + 8f * dp).toDp() }))"),
    ("                Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {\n                    SeekBar({ s.position }, total, { s.seekTo(it) }, Modifier.fillMaxWidth())",
     "                Column(Modifier.fillMaxWidth().lyricsControlsFade(ctl).padding(horizontal = 24.dp, vertical = 8.dp)) {\n                    SeekBar({ s.position }, total, { s.seekTo(it) }, Modifier.fillMaxWidth())"),
])
print("all good")
