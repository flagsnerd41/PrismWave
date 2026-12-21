import os,re,glob
os.chdir(os.path.dirname(os.path.abspath(__file__))+"/app/src/main/java/com/prismwave/app")
def sub(f,a,b,flags=0):
    t=open(f).read(); n,c=re.subn(a,lambda m:b,t,count=1,flags=flags)
    if c: open(f,"w").write(n)
    else: print("skipped",f,a[:30])
C={"0B0B10":"060608","14141B":"101013","1D1D27":"1A1A1F","A78BFA":"FF7A66","22D3EE":"FFC36B","E879F9":"FF5C8A","6D7CFF":"FF9A6B","D08BFF":"FF8FA3"}
for f in glob.glob("*.kt"):
    t=open(f).read(); n=t
    for a,b in C.items(): n=n.replace("0xFF"+a,"0xFF"+b)
    if n!=t: open(f,"w").write(n)
sub("Refraction.kt",r'"refraction1", false',  '"noir1", false')
sub("Refraction.kt",r'"refraction1", true','"noir1", true')
m="MainActivity.kt"
sub(m,r"val dir = if \(targetState.*?fadeOut\(tween\(180\)\)\)",
"""(fadeIn(tween(260, delayMillis = 60)) +
                                    scaleIn(spring(dampingRatio = 0.85f, stiffness = 380f), initialScale = 0.94f) +
                                    slideInVertically(spring(dampingRatio = 0.85f, stiffness = 380f)) { h -> h / 24 }) togetherWith
                                    (fadeOut(tween(90)) + scaleOut(tween(200), targetScale = 1.03f))""",re.S)
t=open(m).read()
add="".join(f"import androidx.compose.animation.{i}\n" for i in ("scaleIn","scaleOut","core.spring") if f"animation.{i}\n" not in t)
open(m,"w").write(t.replace("import ",add+"import ",1))
sub(m,r" if \(Opts.theme == 6 && !Opts.lite\) refractionAtmosphere\(\)","")
for n in ("HomeScreenOld","HomeScreenV22"):
    sub("Screens.kt",r"@Composable\nprivate fun "+n+r"\(.*?\n}\n","",re.S)
for f in glob.glob("*.kt"):
    sub(f,r'"Refraction"','"Noir"') if '"Refraction"' in open(f).read() else None
print("done")
