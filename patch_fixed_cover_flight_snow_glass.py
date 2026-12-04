import os, re, sys

ROOT = os.environ.get("PW_ROOT") or os.path.expanduser("~/PrismWave")
SRC = os.path.join(ROOT, "app/src/main/java/com/prismwave/app")


def edit(name, fn):
    path = os.path.join(SRC, name)
    with open(path, encoding="utf-8") as f:
        src = f.read()
    out = fn(src)
    if out != src:
        with open(path, "w", encoding="utf-8") as f:
            f.write(out)
        print("patched", name)
    else:
        print("already done", name)


TAPER = '''
// the pile fades to nothing near both ends, so no snow hangs over the rounded corners of the mini player
private fun pileTaper(i: Int): Float {
    val e = min(i, BINS - 1 - i)
    val t = ((e - 1) / 7f).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
'''


def xmas(src):
    if "pileTaper" in src:
        return src
    a = "private const val MAX_PILE = 7f\n"
    assert a in src, "MAX_PILE not found in Christmas.kt"
    src = src.replace(a, a + TAPER, 1)
    i = src.index("val path = Path()")
    j = src.index("path.close()", i)
    src = src[:i] + src[i:j].replace("pile[", "tp[") + src[j:]
    k = src.rfind("if (any) {", 0, i)
    assert k >= 0, "if (any) not found"
    ins = k + len("if (any) {")
    src = src[:ins] + "\n            val tp = FloatArray(BINS) { pile[it] * pileTaper(it) }" + src[ins:]
    return src


def player(src):
    old = ".brightGlass(RoundedCornerShape(16.dp), glassArt, always = true)"
    if old in src:
        src = src.replace(old, ".softPill(RoundedCornerShape(16.dp), glassArt)", 1)
    elif ".softPill(RoundedCornerShape(16.dp), glassArt)" not in src:
        sys.exit("TimeLabels brightGlass line not found in Player.kt")
    if "StageCover.rect" not in src:
        pat = re.compile(r"(\.height\(stageHeight\)\s*)(\.graphicsLayer \{ alpha = if \(FlightState\.busy\) 0f else 1f \})")
        assert pat.search(src), "Immersive stage box not found in Player.kt"
        src = pat.sub(lambda m: m.group(1) + ".onGloballyPositioned { StageCover.rect = it.boundsInRoot() }\n                " + m.group(2), src, count=1)
    return src


def lyrics(src):
    pat = re.compile(r"\n[ \t]*\.brightGlass\(RoundedCornerShape\(32\.dp\), art, always = true\)")
    if pat.search(src):
        return pat.sub("", src, count=1)
    assert "brightGlass(RoundedCornerShape(32.dp)" not in src
    return src


def main(src):
    old = "val flight = TapCover.rect != null && !s.reduceMotion && OpenAnim.style == 1"
    new = "val flight = remember(s.showPlayer) { TapCover.rect != null && !s.reduceMotion && OpenAnim.style == 1 }"
    if old in src:
        return src.replace(old, new, 1)
    assert new in src, "flight line not found in MainActivity.kt"
    return src


edit("Christmas.kt", xmas)
edit("Player.kt", player)
edit("LyricsStage.kt", lyrics)
edit("MainActivity.kt", main)
print("done")
