package com.prismwave.app
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.geometry.Rect

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle

import androidx.compose.foundation.layout.fillMaxWidth

import androidx.compose.foundation.border
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.input.nestedscroll.nestedScroll

import android.os.Build
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private var appState: AppState? = null

    override fun onResume() {
        super.onResume()
        appState?.syncFromPlayer()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        CustomFont.load(applicationContext)
        if (CustomFont.restoredNote) {
            CustomFont.restoredNote = false
            android.widget.Toast.makeText(applicationContext, "Safe mode: the custom font was broken, back to the original font", android.widget.Toast.LENGTH_LONG).show()
        }
        setContent {
            val appCtx = LocalContext.current.applicationContext
            remember { Dec9Prefs.init(appCtx); NavPrefs.init(appCtx); SeekPrefs.init(appCtx); IconStyle.init(appCtx); ControlGlow.init(appCtx); GlowPrefs.init(appCtx); AccountPrefs.init(appCtx); Opts.init(appCtx); HeaderPrefs.init(appCtx); Perf.init(appCtx); LiquidGlassOpt.init(appCtx); MiniStyle.init(appCtx); OpenAnim.init(appCtx); GlassIcons.init(appCtx); VideoSync.init(appCtx); StudioPrefs.init(appCtx); AppColors.init(appCtx); Refraction.migrate(appCtx) }
            val s = remember { AppState(appCtx) }
            appState = s
            PrismTheme(s.accent) {
                var splashDone by remember { mutableStateOf(true) }
                val blur = remember { Animatable(0f) }
                val shown = remember { Animatable(0f) }
                val logoIn = remember { Animatable(0f) }
                val titleIn = remember { Animatable(0f) }
                val byOut = remember { Animatable(1f) }
                val fly = remember { Animatable(0f) }
                var logoC by remember { mutableStateOf<LayoutCoordinates?>(null) }
                var titleC by remember { mutableStateOf<LayoutCoordinates?>(null) }
                var logoS by remember { mutableStateOf<Rect?>(null) }
                var titleS by remember { mutableStateOf<Rect?>(null) }
                remember { HeaderPos.hide = false }
                LaunchedEffect(Unit) {
                    while (true) {
                        delay(1000)
                        s.tick()
                    }
                }
                LaunchedEffect(Unit) { HeaderPos.hide = false }
                Box(Modifier.fillMaxSize().background(Night)) {
                    Box(
                        Modifier.fillMaxSize().graphicsLayer {
                            renderEffect = if (Build.VERSION.SDK_INT >= 31 && blur.value > 0.5f) {
                                BlurEffect(blur.value, blur.value, TileMode.Clamp)
                            } else {
                                null
                            }
                        }
                    ) { Main(s) }
                    if (!splashDone) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) { detectTapGestures { } }
                                .background(Color.Black.copy(alpha = 0.45f * (blur.value / BLUR0).coerceIn(0f, 1f))),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                Modifier.graphicsLayer { alpha = shown.value },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    Modifier.graphicsLayer {
                                        val f = fly.value
                                        var dx = 0f
                                        var dy = 0f
                                        var sc = 1f
                                        val st = logoS
                                        val tg = HeaderPos.logo
                                        if (f > 0f && st != null && tg != null) {
                                            dx = (tg.center.x - st.center.x) * f
                                            dy = (tg.center.y - st.center.y) * f
                                            sc = 1f + (tg.width / st.width - 1f) * f
                                        }
                                        translationX = dx
                                        translationY = (1f - logoIn.value) * 260f + dy
                                        scaleX = sc
                                        scaleY = sc
                                        alpha = 1f - ((f - 0.72f) / 0.28f).coerceIn(0f, 1f)
                                    }
                                ) { StringLightsFrame(112.dp) { Box(Modifier.onGloballyPositioned { logoC = it }) { AppLogo(112.dp) } } }
                                Spacer(Modifier.height(18.dp))
                                Text(
                                    "PrismWave",
                                    color = Color.White,
                                    fontFamily = PrismFont,
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    modifier = Modifier.onGloballyPositioned { titleC = it }.graphicsLayer {
                                        val f = fly.value
                                        var dx = 0f
                                        var dy = 0f
                                        var sc = 1f
                                        val st = titleS
                                        val tg = HeaderPos.title
                                        if (f > 0f && st != null && tg != null) {
                                            sc = 1f + (0.75f - 1f) * f
                                            dx = (tg.left + st.width * 0.75f / 2f - st.center.x) * f
                                            dy = (tg.center.y - st.center.y) * f
                                        }
                                        translationX = dx
                                        translationY = (1f - titleIn.value) * 140f + dy
                                        scaleX = sc
                                        scaleY = sc
                                        alpha = titleIn.value * (1f - ((f - 0.6f) / 0.3f).coerceIn(0f, 1f))
                                    }
                                )
                                Spacer(Modifier.height(10.dp))
                                Box(Modifier.graphicsLayer { alpha = byOut.value }) { GlowLetters(s.accent) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val BLUR0 = 70f

@Composable
fun Main(s: AppState) {
    val layer = rememberGraphicsLayer()
    val backdrop = remember { Backdrop(layer) }
    val blurR = s.blurRadius
    val blurActive = s.blurOn && !s.batterySaver && !Opts.lite && Build.VERSION.SDK_INT >= 31
    SideEffect {
        backdrop.radius = blurR
        backdrop.enabled = blurActive
    }
    val cur = s.current
    val artC = if (cur != null && Opts.livingBg) rememberArtColor(cur) else s.accent
    val seed = if (cur != null && Opts.livingBg) artC else AppColors.palette
    val generated = if (Opts.materialYou) remember(seed, Opts.paletteStyle) { ThemeState.make(seed, Opts.paletteStyle) } else null
    SideEffect { ThemeState.scheme = generated }
    val strength = if (generated != null) 0f else (if (cur != null && Opts.livingBg) 1f else 0.5f) * (if (Opts.theme == 2) 0.35f else if (Opts.theme == 4) 0.22f else if (Opts.theme == 5) 1.5f else if (Opts.theme == 6) 0.7f else 1f)
    val tintTop by animateColorAsState(lerp(Night, artC, 0.42f * strength), tween(900), label = "tintTop")
    val tintBot by animateColorAsState(lerp(Night, artC, 0.16f * strength), tween(900), label = "tintBot")
    LaunchedEffect(artC, AppColors.ver, AppColors.palette, generated) {
        if (generated != null) {
            s.accent = generated.primary
        } else if (Opts.livingBg) {
            if (cur != null) s.accent = lerp(artC, Color.White, 0.35f)
        } else {
            s.accent = AppColors.palette
        }
    }
    LaunchedEffect(s.cookie) { YtRadio.cookie = s.cookie }
    var scrolled by remember { mutableStateOf(0f) }
    LaunchedEffect(s.screen, s.openPlaylist, s.libraryOpen) { scrolled = 0f }
    val showBar by remember { derivedStateOf { scrolled > 6f } }
    val scrollConn = remember {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
            ): androidx.compose.ui.geometry.Offset {
                scrolled = (scrolled - consumed.y).coerceAtLeast(0f)
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }
    CompositionLocalProvider(LocalBackdrop provides backdrop, LocalReduceMotion provides s.reduceMotion) {
        val rootLayer = rememberGraphicsLayer()
        Box(Modifier.fillMaxSize().drawWithContent {
            if (MenuHost.content != null) {
                rootLayer.record { this@drawWithContent.drawContent() }
                drawLayer(rootLayer)
            } else drawContent()
        }.background(Night)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .onSizeChanged { backdrop.size = it }
                    .drawWithContent {
                        if (blurActive) {
                            layer.record { this@drawWithContent.drawContent() }
                            drawLayer(layer)
                        } else {
                            drawContent()
                        }
                    }
                    .drawBehind { drawRect(Brush.verticalGradient(listOf(tintTop, tintBot))); }
            ) {
                Box(Modifier.fillMaxSize().nestedScroll(HeaderScroll.connection)) {
                    AnimatedContent(
                        targetState = s.screen,
                        transitionSpec = {
                            if (s.reduceMotion) {
                                fadeIn(tween(120)) togetherWith fadeOut(tween(80))
                            } else {
                                (fadeIn(tween(260, delayMillis = 60)) +
                                    scaleIn(spring(dampingRatio = 0.85f, stiffness = 380f), initialScale = 0.94f) +
                                    slideInVertically(spring(dampingRatio = 0.85f, stiffness = 380f)) { h -> h / 24 }) togetherWith
                                    (fadeOut(tween(90)) + scaleOut(tween(200), targetScale = 1.03f))
                            }
                        },
                        label = "screens"
                    ) { scr ->
                        if (scr == Screen.Home) {
                            HomeScreen(s)
                        } else {
                            Box(
                                Modifier.fillMaxSize()
                            ) {
                                when (scr) {
                                    Screen.Search -> SearchScreen(s)
                                    Screen.Library -> LibraryScreen(s)
                                    else -> SettingsScreen(s)
                                }
                            }
                        }
                    }
                }
            }
            AnimatedVisibility(
                visible = true,
                modifier = Modifier.align(Alignment.TopCenter),
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(200))
            ) { TopBlur(WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 18.dp) }
            
            if (headerShown(s)) {
                Box(Modifier.align(Alignment.TopCenter)) { PinnedHeader(s) }
            }
            MoodsHost(s)
            WrappedPopup(s)
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .onGloballyPositioned {
                        val pos = it.positionInRoot()
                        XmasWorld.colTop = pos.y
                        XmasWorld.left = pos.x
                        XmasWorld.width = it.size.width.toFloat()
                    },
                verticalArrangement = Arrangement.spacedBy(NavPrefs.gap())
            ) {
                NavCatScene(s)
                DockSwitcher(s)
            }
            XmasOverlay(s)
            CatShakeOverlay(s)
            WrappedHost(s)
            BackHandler(enabled = s.screen != Screen.Home || s.libraryOpen != null || s.openPlaylist != null) {
                when {
                    MoodNav.playlist != null -> MoodNav.playlist = null
                    MoodNav.cat != null -> MoodNav.cat = null
                    s.openPlaylist != null -> s.openPlaylist = null
                    s.libraryOpen != null -> s.libraryOpen = null
                    else -> s.screen = Screen.Home
                }
            }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            // the full player grows out of the mini player (same width, same rounded shape) and shrinks back into it
            LaunchedEffect(s.showPlayer) {
                PlayerMorph.p.animateTo(
                    if (s.showPlayer) 1f else 0f,
                    if (s.reduceMotion) tween(150) else androidx.compose.animation.core.spring(dampingRatio = 1f, stiffness = if (s.showPlayer) 170f else 230f)
                )
            }
            val morphOpen by remember { androidx.compose.runtime.derivedStateOf { PlayerMorph.p.value > 0.001f } }
            val flight = false
            if (s.showPlayer || morphOpen) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val p = PlayerMorph.p.value
                            if (flight && s.showPlayer) {
                                alpha = ((p - 0.25f) / 0.5f).coerceIn(0f, 1f)
                            } else {
                                // grows out of the real mini player (its true place and pill shape) and shrinks back into it
                                val mr = MiniBounds.rect
                                val l0 = mr?.left ?: 14.dp.toPx()
                                val t0 = mr?.top ?: (size.height - 112.dp.toPx() - 72.dp.toPx())
                                val r0 = mr?.right ?: (size.width - 14.dp.toPx())
                                val b0 = mr?.bottom ?: (size.height - 112.dp.toPx())
                                val left = l0 * (1f - p)
                                val top = t0 * (1f - p)
                                val right = r0 + (size.width - r0) * p
                                val bottom = b0 + (size.height - b0) * p
                                val r = minOf((b0 - t0) / 2f, 34.dp.toPx()) * (1f - p) + 34.dp.toPx() * p
                                val rect = androidx.compose.ui.geometry.RoundRect(
                                    left, top, right, bottom,
                                    androidx.compose.ui.geometry.CornerRadius(r, r)
                                )
                                clip = true
                                shape = object : androidx.compose.ui.graphics.Shape {
                                    override fun createOutline(
                                        size: androidx.compose.ui.geometry.Size,
                                        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                                        density: androidx.compose.ui.unit.Density
                                    ) = androidx.compose.ui.graphics.Outline.Rounded(rect)
                                }
                                alpha = (p * 4f).coerceIn(0f, 1f)
                            }
                        }
                ) {
                    // inside the reveal the whole player really shrinks toward the mini player, then fades into it
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = PlayerMorph.p.value
                                if (!(flight && s.showPlayer)) {
                                    // the player keeps its real layout the whole time (no shrinking), the growing
                                    // rounded shape only reveals it, so nothing jumps when the animation ends
                                    alpha = (p * 2.2f).coerceIn(0f, 1f)
                                }
                            }
                    ) { FullPlayer(s) }
                }
            }
            }
            CoverFlight(s)
            HoldCardHost(s)
            PagesHost(s)
            VideoWarmup(s)
            ScrobbleWatcher(s)
            BehaviorEffects(s)
            if (s.showLogin) LoginScreen(s)
        }
        MenuOverlay(rootLayer)
    }
}


@Composable
fun GlowLetters(accent: Color) {
    val text = "made by flagsnerd"
    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        text.forEachIndexed { i, ch ->
            if (ch == ' ') {
                Spacer(Modifier.width(9.dp))
            } else {
                val p = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    delay(600L + i * 70L)
                    p.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
                }
                val glow = kotlin.math.sin(p.value * Math.PI.toFloat())
                Text(
                    ch.toString(),
                    color = lerp(accent, Color.White, p.value),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp,
                    style = TextStyle(shadow = Shadow(accent.copy(alpha = 0.9f * glow), Offset.Zero, 18f * glow + 0.1f)),
                    modifier = Modifier.graphicsLayer {
                        alpha = p.value
                        val r = (1f - p.value) * 16f
                        renderEffect = if (Build.VERSION.SDK_INT >= 31 && r > 0.5f) BlurEffect(r, r, TileMode.Decal) else null
                    }
                )
            }
        }
    }
}
