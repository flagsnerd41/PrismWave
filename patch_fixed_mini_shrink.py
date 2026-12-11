import os
p = os.path.expanduser("~/PrismWave/app/src/main/java/com/prismwave/app/Dock2.kt")
s = open(p).read()
a = "                            .onSizeChanged { if (cc < 0.02f && mv > 0.99f) hMini = it.height }"
b = "                            .wrapContentHeight(Alignment.CenterVertically, unbounded = true)\n                            .onSizeChanged { if (cc < 0.02f && mv > 0.99f && it.height > hMini) hMini = it.height else if (hMini == 0) hMini = it.height }"
assert a in s, "anchor not found"
s = s.replace(a, b)
imp = "import androidx.compose.foundation.layout.width\n"
if "layout.wrapContentHeight" not in s:
    s = s.replace(imp, imp + "import androidx.compose.foundation.layout.wrapContentHeight\n", 1)
open(p, "w").write(s)
print("fixed mini shrink")
