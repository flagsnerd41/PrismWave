import os, sys
p = os.path.expanduser("~/PrismWave/app/src/main/java/com/prismwave/app/Moods.kt")
s = open(p, encoding="utf-8").read()
def rep(old, new):
    global s
    if s.count(old) != 1:
        print("anchor not found exactly once:", old[:50]); sys.exit(1)
    s = s.replace(old, new)
rep(".height(112.dp)", ".height(120.dp)")
rep("fontSize = 21.sp,", "fontSize = 20.sp,")
rep("modifier = Modifier.align(Alignment.BottomStart).padding(start = 22.dp, bottom = 18.dp).fillMaxWidth(0.5f)",
    "modifier = Modifier.align(Alignment.TopStart).padding(start = 18.dp, top = 14.dp, end = 10.dp).fillMaxWidth()")
rep(".align(Alignment.CenterEnd)\n                .padding(end = 14.dp)\n                .size(86.dp)\n                .clip(RoundedCornerShape(22.dp))",
    ".align(Alignment.BottomEnd)\n                .padding(end = 12.dp, bottom = 10.dp)\n                .size(62.dp)\n                .graphicsLayer { rotationZ = 8f }\n                .clip(RoundedCornerShape(18.dp))")
if "import androidx.compose.ui.graphics.graphicsLayer" not in s:
    rep("import androidx.compose.ui.graphics.lerp", "import androidx.compose.ui.graphics.graphicsLayer\nimport androidx.compose.ui.graphics.lerp")
open(p, "w", encoding="utf-8").write(s)
print("patched Moods.kt")
