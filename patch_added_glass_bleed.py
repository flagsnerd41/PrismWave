import os, sys
p = os.path.expanduser("~/PrismWave/app/src/main/java/com/prismwave/app/NavStyles.kt")
t = open(p, encoding="utf-8").read()
if "glassBleed" in t:
    print("already patched"); sys.exit(0)
a = ".softClick { goTo(s, t.screen) },"
b = "Modifier.fillMaxSize().background(sbg).softClick { goTo(s, Screen.Search) },"
if t.count(a) != 1 or t.count(b) != 1:
    print("NavStyles.kt did not match, nothing changed"); sys.exit(1)
t = t.replace(a, ".softClick { goTo(s, t.screen) }\n                                .glassBleed(if (sel) 0f else 0.9f, 0.55f),")
t = t.replace(b, "Modifier.fillMaxSize().background(sbg).softClick { goTo(s, Screen.Search) }.glassBleed(if (searchSel) 0f else 0.9f, 0.55f),")
open(p, "w", encoding="utf-8").write(t)
print("patched NavStyles.kt")
