import os, re, sys
base = os.path.expanduser("~/PrismWave/app/src/main/java/com/prismwave/app/")
def edit(fn, pairs):
    p = base + fn
    s = open(p, encoding="utf-8").read()
    for a, b in pairs:
        if a not in s:
            print("MISSING in", fn, ":", a[:60]); sys.exit(1)
        s = s.replace(a, b, 1)
    open(p, "w", encoding="utf-8").write(s)

# 1) old snow overlay is replaced by Snow.kt (new XmasOverlay)
edit("Christmas.kt", [("fun XmasOverlay(s: AppState) {", "fun XmasOverlayOld(s: AppState) {")])

# 2) springs + liquid-glass polish in Components.kt
edit("Components.kt", [
    ("pressable(0.88f, onClick)", "pressable(0.9f, onClick)"),
    ("pressable(0.96f, onClick)", "pressable(0.975f, onClick)"),
    ("animationSpec = spring(dampingRatio = 0.4f, stiffness = 500f),",
     "animationSpec = if (pressed) spring(dampingRatio = 0.75f, stiffness = 900f) else spring(dampingRatio = 0.5f, stiffness = 420f),"),
    ("import androidx.compose.ui.graphics.Brush\n",
     "import androidx.compose.ui.graphics.Brush\nimport androidx.compose.ui.graphics.ColorFilter\nimport androidx.compose.ui.graphics.ColorMatrix\n"),
    ("blurLayer.clip = true\n",
     "blurLayer.clip = true\n                        // vibrancy: the blurred backdrop is slightly more saturated, like iOS glass\n                        blurLayer.colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.45f) })\n"),
    (".background(Surface2.copy(alpha = if (useBlur) alpha * 0.4f else alpha))\n",
     ".background(Surface2.copy(alpha = if (useBlur) alpha * 0.4f else alpha))\n            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.07f), Color.Transparent)))\n"),
    ("1.dp,\n                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.05f))),",
     "0.75.dp,\n                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.04f))),"),
])
print("ok")
