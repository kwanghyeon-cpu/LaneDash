package com.khcompany.lanedash.ui.screens

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringResource
import com.khcompany.lanedash.R
import com.khcompany.lanedash.ui.components.FUEL_ITEM_COLOR
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.khcompany.lanedash.ads.AdManager
import com.khcompany.lanedash.audio.SoundManager
import com.khcompany.lanedash.game.CarOption
import com.khcompany.lanedash.game.CityTheme
import com.khcompany.lanedash.game.GameStatus
import kotlin.math.ceil
import com.khcompany.lanedash.ui.components.drawShieldItem
import com.khcompany.lanedash.ui.components.drawShieldBubble
import com.khcompany.lanedash.ui.components.drawMagnetItem
import com.khcompany.lanedash.ui.components.drawMagnetAura
import com.khcompany.lanedash.ui.components.drawFuelCanItem
import com.khcompany.lanedash.ui.components.SHIELD_ITEM_COLOR
import com.khcompany.lanedash.ui.components.MAGNET_ITEM_COLOR
import com.khcompany.lanedash.game.ItemType
import com.khcompany.lanedash.game.DailyView
import com.khcompany.lanedash.game.GameOverReason
import com.khcompany.lanedash.ui.components.RelatedAppLine
import com.khcompany.lanedash.ui.components.rememberRelatedApps
import com.khcompany.lanedash.game.LeaderboardRepository
import com.khcompany.lanedash.game.Board
import com.khcompany.lanedash.game.DailyChallenge
import com.khcompany.lanedash.game.CarPaint
import com.khcompany.lanedash.game.LeaderboardRules
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import com.khcompany.lanedash.game.classifyNetworkError
import com.khcompany.lanedash.game.messageRes
import kotlinx.coroutines.launch
import com.khcompany.lanedash.game.highway.HW_DRAW_DISTANCE
import com.khcompany.lanedash.game.highway.HW_HORIZON_FRACTION
import com.khcompany.lanedash.game.highway.HW_LANE_COUNT
import com.khcompany.lanedash.game.highway.HW_LANE_SPACING
import com.khcompany.lanedash.game.highway.HW_PLAYER_T
import com.khcompany.lanedash.game.highway.fadeForDz
import com.khcompany.lanedash.game.highway.patternBlur
import com.khcompany.lanedash.game.highway.roadHalfWidth
import com.khcompany.lanedash.game.highway.tForDz
import com.khcompany.lanedash.game.highway.HighwayEngine
import com.khcompany.lanedash.game.highway.RoadStrips
import com.khcompany.lanedash.game.highway.TrafficKind
import com.khcompany.lanedash.game.highway.skylineScroll
import com.khcompany.lanedash.haptics.HapticsManager
import com.khcompany.lanedash.ui.components.GameIcon
import com.khcompany.lanedash.ui.components.SpriteCache
import com.khcompany.lanedash.ui.components.drawCitySkylineSprite
import com.khcompany.lanedash.ui.components.drawGroundShadow
import com.khcompany.lanedash.ui.components.drawRoadHaze
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

// Long enough that the light/dark bands pass slowly (a full light+dark cycle is twice this).
private const val STRIPE_LENGTH = 3f

/** Speedometer scale: world units per second to the KM/H shown in the HUD. */
private const val KMH_PER_UNIT = 7f

// Lane dividers are short dashes, like a real highway: one dash per DASH_PERIOD world units. Far
// away a dash is thinner than a screen row and would shimmer, so past DASH_FADE_DISTANCE the
// divider is drawn as a faint continuous line instead.
private const val DASH_PERIOD = 4f
private const val DASH_FRACTION = 0.33f
private const val DASH_FADE_DISTANCE = 20f

/** Scale applied to the road layer so its vibration never exposes an empty edge. */
private const val SHAKE_ZOOM = 1.02f
private const val MAX_LEAN_DEGREES = 4f
private const val VIGNETTE_MAX_ALPHA = 0.5f

/** The left/right lane buttons are big: they are the main controls, tapped constantly. */
private val LANE_BUTTON_SIZE = 84.dp

/** How long the "LEVEL UP" notice stays up when the late game begins. */
private const val LEVEL_UP_SECONDS = 3f

/** Pickup badge radius, in road half-widths at the same depth. */
private const val ITEM_RADIUS = 0.17f
// Clean casual look: soft grass, coral/cream curbs, solid white edge lines. Mirrors web/js/highway-render.js.
private val ROAD_GRASS = Color(0xFF5DB86A)
private val ROAD_GRASS_DEEP = Color(0xFF1E5C2A)
private val ASPHALT = Color(0xFF4A505D)
private val ASPHALT_DEEP = Color(0xFF22252D)
private val CURB_COLOR = Color(0xFFCFCBC3)
private val SIDEWALK_COLOR = Color(0xFFE4DFD5)
private val SIDEWALK_EDGE = Color(0xFFB3AB9C)

/** Outer edges, in road half-widths, of the curb and of the sidewalk beyond it. */
private const val CURB_OUTER = 1.06f
private const val SIDEWALK_OUTER = 1.25f

/**
 * The game: a behind-the-car "OutRun" road. Lane buttons (or a sideways swipe) move one lane per
 * press. Portrait only (the manifest locks the activity to portrait).
 */
@Composable
fun HighwayScreen(
    city: CityTheme,
    car: CarOption,
    /** The daily challenge being played (seeded road, one life), or null for a normal run. */
    challenge: DailyChallenge?,
    /** Streak paint on the player's car (cosmetic). */
    paint: CarPaint,
    /** The paint this run's streak day just unlocked, for a game-over line. */
    paintJustUnlocked: CarPaint?,
    highScore: Int,
    playsToday: Int,
    adManager: AdManager,
    onScoreFinal: (Int) -> Unit,
    onGameOverAndShouldShowInterstitial: () -> Boolean,
    onMaybeAskReview: (activity: android.app.Activity, newBest: Boolean) -> Unit,
    onRecordRun: (score: Int, seconds: Int, nearMisses: Int, fuel: Int) -> Unit,
    daily: DailyView,
    goalJustDone: Boolean,
    leaderboardRepository: LeaderboardRepository,
    onSubmitScore: (name: String, boards: List<Board>, onFailed: (Throwable) -> Unit) -> Unit,
    onViewLeaderboard: () -> Unit,
    onExit: () -> Unit,
) {
    val seed = challenge?.seed
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    // Loaded once while driving so the game-over line is ready without a pop-in.
    val relatedApps = rememberRelatedApps()
    val soundManager = remember { SoundManager(context) }
    val haptics = remember { HapticsManager(context) }
    val engine = remember {
        HighwayEngine(onSfx = {
            soundManager.play(it)
            haptics.onEvent(it)
        })
    }
    val strips = remember { RoadStrips() }
    var skyline by remember { mutableStateOf<ImageBitmap?>(null) }
    var playerSprite by remember { mutableStateOf<ImageBitmap?>(null) }
    var trafficSprites by remember { mutableStateOf<Map<TrafficKind, ImageBitmap?>>(emptyMap()) }
    var ready by remember { mutableStateOf(false) }

    // Reused every frame: one batched path per color instead of hundreds of separate shapes.
    val road = remember { SmoothRoadPaths() }
    val roadside = remember { RoadsideBatch() }

    DisposableEffect(Unit) {
        onDispose { soundManager.release() }
    }

    DisposableEffect(activity) {
        val lifecycle = (activity as? ComponentActivity)?.lifecycle
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) engine.pause()
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }

    // System back during a run pauses it; back again on the pause screen leaves the run.
    BackHandler(enabled = engine.status == GameStatus.RUNNING) {
        if (engine.paused) onExit() else engine.pause()
    }
    val snackbarHostState = remember { SnackbarHostState() }
    var showSoundSettings by remember { mutableStateOf(false) }
    val shareScope = rememberCoroutineScope()

    LaunchedEffect(engine.paused) {
        if (engine.paused) soundManager.pauseBgm() else soundManager.resumeBgm()
    }

    LaunchedEffect(Unit) {
        skyline = SpriteCache.load(context, city.spriteName)
        playerSprite = SpriteCache.loadPainted(context, car.rearSpriteName, paint)
        trafficSprites = TrafficKind.entries.associateWith { SpriteCache.load(context, it.spriteName) }
        ready = true
        engine.start(seed)
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            soundManager.startBgm()
        }
    }

    LaunchedEffect(engine.status) {
        if (engine.status == GameStatus.RUNNING) {
            var lastFrameNanos = -1L
            while (engine.status == GameStatus.RUNNING) {
                androidx.compose.runtime.withFrameNanos { frameNanos ->
                    if (lastFrameNanos >= 0L) engine.tick((frameNanos - lastFrameNanos) / 1_000_000_000f)
                    lastFrameNanos = frameNanos
                }
            }
        } else if (engine.status == GameStatus.GAME_OVER) {
            val newBest = engine.score > highScore
            onScoreFinal(engine.score)
            // Interstitials are gated to roughly every Nth game (see
            // GameSessionViewModel.onGameOverAndShouldShowInterstitial), not shown after every
            // short run. A rewarded continue resumes the same run, so it counts once, when the
            // run finally ends.
            if (!engine.usedContinue && onGameOverAndShouldShowInterstitial() && activity != null) {
                adManager.showInterstitial(activity) {}
            } else if (activity != null) {
                // Never on top of an ad: the Play review card only ever follows a new best (see ReviewPolicy).
                onMaybeAskReview(activity, newBest)
            }
            // After the run is counted for today, so a "play 3 runs" goal sees this one.
            onRecordRun(engine.score, engine.elapsedSeconds.toInt(), engine.nearMissCount, engine.fuelCollected)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                // Road vibration: a slow, small sway that grows with speed (a fast jitter of the whole
                // picture tires the eyes). The slight zoom keeps the shifted frame from showing an empty edge.
                .graphicsLayer {
                    val speedRatio = (engine.speed / HighwayEngine.MAX_SPEED).coerceIn(0f, 1f)
                    val amplitude = size.height * 0.0004f * speedRatio * speedRatio
                    scaleX = SHAKE_ZOOM
                    scaleY = SHAKE_ZOOM
                    translationY = sin(engine.z * 0.45f) * amplitude
                },
        ) {
            if (!ready) {
                drawRect(Color.Black)
                return@Canvas
            }
            val w = size.width
            val h = size.height
            val horizonY = h * HW_HORIZON_FRACTION
            val roadH = h - horizonY
            val rowH = max(3f, roadH / 110f)

            // The road first: the skyline reads its bend (see skylineScroll).
            strips.compute(engine.z, w, horizonY, h, rowH, STRIPE_LENGTH)

            val sky = skyline
            if (sky != null) {
                drawCitySkylineSprite(sky, horizonY, skylineScroll(strips, w), 1f)
            } else {
                drawRect(
                    brush = Brush.verticalGradient(listOf(city.skyTop, city.skyBottom), endY = horizonY),
                    size = Size(w, horizonY),
                )
            }

            // Stripes, curbs and dashes blend toward their average color when they would flicker.
            val bandBlur = patternBlur(engine.speed, STRIPE_LENGTH * 2f) * 0.5f
            val dashBlur = patternBlur(engine.speed, DASH_PERIOD)
            drawSmoothRoad(road, strips, horizonY, engine.z, city, bandBlur, dashBlur)
            drawRoadside(
                batch = roadside,
                strips = strips,
                cameraZ = engine.z,
                horizonY = horizonY,
                rowHeight = rowH,
                haze = city.haze,
            )
            drawRoadHaze(city, horizonY)
            drawSpeedLines(
                speedRatio = engine.speed / HighwayEngine.MAX_SPEED,
                elapsedSeconds = engine.elapsedSeconds,
                focalY = horizonY + roadH * 0.2f,
            )

            // Pickups, far to near; they hover just above the road with a small shadow.
            for (item in engine.items.sortedByDescending { it.z }) {
                val dz = item.z - engine.z
                if (dz < 1f || dz > HW_DRAW_DISTANCE) continue
                val t = tForDz(dz)
                val y = horizonY + roadH * t
                val half = roadHalfWidth(t, w)
                val pulse = 1f + 0.08f * sin(engine.elapsedSeconds * 6f + item.id)
                val radius = ITEM_RADIUS * half * pulse
                val cx = strips.centerXAt(y, h, rowH) + item.lx * half
                val color = when (item.type) {
                    ItemType.FUEL -> FUEL_ITEM_COLOR
                    ItemType.SHIELD -> SHIELD_ITEM_COLOR
                    ItemType.MAGNET -> MAGNET_ITEM_COLOR
                }
                // A pickup must never be mistaken for a car: a pad ringed on the road, a halo, a
                // white rim and a gentle bob — none of which a vehicle or an obstacle has.
                withFade(fadeForDz(dz), Rect(cx - radius * 3.5f, y - radius * 5.5f, cx + radius * 3.5f, y + radius)) {
                drawOval(
                    color = color.copy(alpha = 0.85f),
                    topLeft = Offset(cx - radius * 1.5f, y - radius * 0.38f),
                    size = Size(radius * 3f, radius * 0.76f),
                    style = Stroke(width = max(2f, radius * 0.14f)),
                )
                val center = Offset(cx, y - radius * 1.35f + sin(engine.elapsedSeconds * 4f + item.id) * radius * 0.12f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(color.copy(alpha = 0.6f), Color.Transparent), center = center, radius = radius * 2.3f),
                    radius = radius * 2.3f,
                    center = center,
                )
                when (item.type) {
                    ItemType.FUEL -> drawFuelCanItem(center, radius)
                    ItemType.SHIELD -> drawShieldItem(center, radius)
                    ItemType.MAGNET -> drawMagnetItem(center, radius)
                }
                drawCircle(Color.White.copy(alpha = 0.9f), radius = radius * 1.1f, center = center, style = Stroke(width = max(1.5f, radius * 0.1f)))
                }
            }

            // Traffic, far to near so closer cars paint over farther ones.
            for (traffic in engine.traffic.sortedByDescending { it.z }) {
                val dz = traffic.z - engine.z
                if (dz < 1f || dz > HW_DRAW_DISTANCE) continue
                val t = tForDz(dz)
                val y = horizonY + roadH * t
                val half = roadHalfWidth(t, w)
                val width = traffic.kind.halfWidth * 2f * half
                val cx = strips.centerXAt(y, h, rowH) + traffic.lx * half
                val trafficSprite = trafficSprites[traffic.kind]
                withFade(fadeForDz(dz), Rect(cx - width, y - width * 1.8f, cx + width, y + width * 0.2f)) {
                    if (trafficSprite != null) {
                        drawRearSprite(trafficSprite, cx = cx, bottomY = y, width = width)
                    } else {
                        val (body, roof) = trafficColors(traffic.kind)
                        drawRearCar(cx, y, width, traffic.kind.heightFactor, body, roof)
                    }
                }
            }

            val playerY = horizonY + roadH * HW_PLAYER_T
            // The road is fixed at the bottom of the screen: the car moves across it.
            val playerHalf = roadHalfWidth(HW_PLAYER_T, w)
            val playerCx = strips.centerXAt(playerY, h, rowH) + engine.playerX * playerHalf
            val playerWidth = HighwayEngine.PLAYER_DRAW_WIDTH * playerHalf
            val sprite = playerSprite
            val playerHeight = if (sprite != null) playerWidth * sprite.height / sprite.width else playerWidth * 0.8f
            if (sprite != null) {
                drawRearSprite(
                    sprite,
                    cx = playerCx,
                    bottomY = playerY,
                    width = playerWidth,
                    leanDegrees = engine.steerLean * MAX_LEAN_DEGREES,
                )
            } else {
                drawRearCar(
                    cx = playerCx,
                    bottomY = playerY,
                    width = playerWidth,
                    heightFactor = 0.8f,
                    body = car.bodyColor,
                    roof = car.roofColor,
                )
            }
            // Power-up effects around the car.
            val bodyCenter = Offset(playerCx, playerY - playerHeight / 2f)
            if (engine.magnetTimeLeft > 0f) {
                drawMagnetAura(bodyCenter, playerWidth * 0.62f, playerHeight * 0.95f, engine.elapsedSeconds * 60f)
            }
            if (engine.shieldTimeLeft > 0f) {
                // Blinks during the last 1.5 s so you see it about to run out.
                val ending = engine.shieldTimeLeft < 1.5f
                val alpha = if (ending && (engine.shieldTimeLeft * 8f).toInt() % 2 == 0) 0.3f else 1f
                drawShieldBubble(bodyCenter, playerWidth * 0.58f, playerHeight * 0.85f, alpha)
            }
        }

        // Tunnel vision: the screen edges darken as the speed climbs.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val brush = Brush.radialGradient(
                        0.5f to Color.Transparent,
                        1f to Color.Black,
                        center = Offset(size.width / 2f, size.height * 0.55f),
                        radius = hypot(size.width, size.height) * 0.55f,
                    )
                    onDrawBehind {
                        val speedRatio = (engine.speed / HighwayEngine.MAX_SPEED).coerceIn(0f, 1f)
                        val alpha = ((speedRatio - 0.5f) / 0.5f).coerceIn(0f, 1f) * VIGNETTE_MAX_ALPHA
                        if (alpha > 0.01f) drawRect(brush, alpha = alpha)
                    }
                },
        )

        // A sideways swipe moves one lane that way, the
        // buttons below do the same with a tap.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    var dragAccum = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            dragAccum += dragAmount
                            when {
                                dragAccum > 50f -> {
                                    engine.moveLane(1)
                                    dragAccum = 0f
                                }
                                dragAccum < -50f -> {
                                    engine.moveLane(-1)
                                    dragAccum = 0f
                                }
                            }
                        },
                    )
                },
        )

        HighwayHud(engine, highScore, modifier = Modifier.fillMaxSize())

        if (engine.status == GameStatus.RUNNING && !engine.paused) {
            HighwayControls(
                onLeft = { engine.moveLane(-1) },
                onRight = { engine.moveLane(1) },
                onPause = { engine.pause() },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        if (engine.status == GameStatus.RUNNING && engine.paused) {
            HighwayDialog(title = stringResource(R.string.pause_title)) {
                Button(onClick = { engine.resume() }, modifier = Modifier.fillMaxWidth()) {
                    ButtonLabel(GameIcon.PLAY, stringResource(R.string.pause_resume))
                }
                Button(
                    onClick = { engine.start(seed) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.background),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) {
                    ButtonLabel(GameIcon.RETRY, stringResource(R.string.pause_restart), MaterialTheme.colorScheme.onBackground)
                }
                Button(
                    onClick = { haptics.toggle(!haptics.enabled) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.background),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) {
                    ButtonLabel(
                        GameIcon.VIBRATE,
                        stringResource(if (haptics.enabled) R.string.vibration_on else R.string.vibration_off),
                        MaterialTheme.colorScheme.onBackground,
                    )
                }
                Button(
                    onClick = { showSoundSettings = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.background),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) {
                    ButtonLabel(GameIcon.SPEAKER, stringResource(R.string.sound_settings), MaterialTheme.colorScheme.onBackground)
                }
                // Only where the consent rules apply (EEA, UK…): a way back into the ad consent choices.
                if (adManager.privacyOptionsRequired && activity != null) {
                    Button(
                        onClick = { adManager.showPrivacyOptions(activity) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.background),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    ) {
                        ButtonLabel(GameIcon.GEAR, stringResource(R.string.privacy_options), MaterialTheme.colorScheme.onBackground)
                    }
                }
                Button(
                    onClick = onExit,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.background),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) {
                    ButtonLabel(GameIcon.HOME, "HOME", MaterialTheme.colorScheme.onBackground)
                }
            }
        }

        if (engine.status == GameStatus.GAME_OVER) {
            HighwayDialog(title = "GAME OVER") {
                if (challenge != null) {
                    HudIconText(
                        icon = GameIcon.CALENDAR,
                        text = stringResource(R.string.daily_challenge),
                        color = MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.bodyLarge,
                        iconSize = 18,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                Text(
                    text = stringResource(if (engine.gameOverReason == GameOverReason.FUEL_EMPTY) R.string.gameover_fuel_empty else R.string.gameover_crash),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 6.dp),
                )
                Text(
                    text = "SCORE ${engine.score}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (engine.score >= highScore) "NEW BEST!" else "BEST $highScore",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                )
                val statColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                Text(
                    text = stringResource(R.string.gameover_stats, engine.elapsedSeconds.toInt(), engine.nearMissCount, engine.fuelCollected),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.sp),
                    color = statColor,
                )
                Text(
                    text = stringResource(R.string.gameover_plays_today, playsToday),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.sp),
                    color = statColor,
                )
                // Today's goal: highlighted on the run that just met it.
                DailyGoalLine(
                    view = daily,
                    color = statColor,
                    doneColor = if (goalJustDone) MaterialTheme.colorScheme.primary else statColor,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = if (goalJustDone) FontWeight.Bold else FontWeight.Normal,
                    ),
                    modifier = Modifier.padding(top = 2.dp, bottom = 14.dp),
                )
                paintJustUnlocked?.let { unlocked ->
                    HudIconText(
                        icon = GameIcon.PALETTE,
                        text = stringResource(R.string.paint_unlocked, stringResource(unlocked.labelRes())),
                        color = MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        iconSize = 16,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
                var continueRequested by remember { mutableStateOf(false) }
                // The daily challenge is one life for everyone: no continue there.
                if (challenge == null && !engine.usedContinue && adManager.isRewardedReady && !continueRequested) {
                    Button(
                        onClick = {
                            continueRequested = true
                            activity?.let { a ->
                                adManager.showRewarded(a, onReward = { engine.continueAfterAd() }, onUnavailable = { continueRequested = false })
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                    ) {
                        ButtonLabel(GameIcon.PLAY_CIRCLE, stringResource(R.string.gameover_continue_ad))
                    }
                }
                // One tap back onto the road, same city and car: the first button under the score.
                Button(
                    onClick = { engine.start(seed) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                ) {
                    ButtonLabel(GameIcon.RETRY, stringResource(R.string.gameover_run_again))
                }
                HighwayRankSection(
                    score = engine.score,
                    boards = remember(engine.score, challenge) { Board.forRun(challenge) },
                    leaderboardRepository = leaderboardRepository,
                    soundManager = soundManager,
                    snackbarHostState = snackbarHostState,
                    onSubmitScore = onSubmitScore,
                )
                Button(
                    onClick = onViewLeaderboard,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.background),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                ) {
                    ButtonLabel(GameIcon.RANKING, stringResource(R.string.leaderboard), MaterialTheme.colorScheme.onBackground)
                }
                Button(
                    onClick = {
                        val info = ShareCardInfo(engine.score, maxOf(highScore, engine.score), city, car, challenge, paint)
                        shareScope.launch { shareScoreCard(context, info) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.background),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                ) {
                    ButtonLabel(GameIcon.SHARE, stringResource(R.string.share), MaterialTheme.colorScheme.onBackground)
                }
                Button(
                    onClick = onExit,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.background),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ButtonLabel(GameIcon.HOME, "HOME", MaterialTheme.colorScheme.onBackground)
                }
                relatedApps.firstOrNull()?.let { RelatedAppLine(it, modifier = Modifier.padding(top = 10.dp)) }
            }
        }

        if (showSoundSettings) {
            SoundSettingsDialog(
                onDismiss = { showSoundSettings = false },
                onBgmChange = { soundManager.bgmVolume = it },
                onSfxChange = { soundManager.sfxVolume = it },
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars),
        )
    }
}

/** Left / right lane buttons (one lane per tap) with a small pause button between them. */
@Composable
private fun HighwayControls(onLeft: () -> Unit, onRight: () -> Unit, onPause: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.displayCutout)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        LaneButton(icon = GameIcon.CARET_LEFT, description = stringResource(R.string.lane_left), onClick = onLeft, size = LANE_BUTTON_SIZE)
        LaneButton(icon = GameIcon.PAUSE, description = stringResource(R.string.pause), onClick = onPause)
        LaneButton(icon = GameIcon.CARET_RIGHT, description = stringResource(R.string.lane_right), onClick = onRight, size = LANE_BUTTON_SIZE)
    }
}

@Composable
private fun HighwayHud(engine: HighwayEngine, highScore: Int, modifier: Modifier = Modifier) {
    Box(modifier = modifier.windowInsetsPadding(WindowInsets.displayCutout)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                HudIconText(
                    icon = GameIcon.GAUGE,
                    text = "${(engine.speed * KMH_PER_UNIT).roundToInt()} KM/H",
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.titleLarge,
                    iconSize = 24,
                )
                if (engine.shieldTimeLeft > 0f) {
                    HudIconText(
                        icon = GameIcon.SHIELD,
                        text = stringResource(R.string.hud_shield, ceil(engine.shieldTimeLeft).toInt()),
                        color = SHIELD_ITEM_COLOR,
                        style = MaterialTheme.typography.bodyLarge,
                        iconSize = 18,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                if (engine.magnetTimeLeft > 0f) {
                    HudIconText(
                        icon = GameIcon.MAGNET,
                        text = stringResource(R.string.hud_magnet, ceil(engine.magnetTimeLeft).toInt()),
                        color = MAGNET_ITEM_COLOR,
                        style = MaterialTheme.typography.bodyLarge,
                        iconSize = 18,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "SCORE ${engine.score}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "BEST $highScore",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
        FuelGauge(
            fuelFraction = { engine.fuel / HighwayEngine.MAX_FUEL },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 76.dp),
        )
        if (engine.nearMissFlash > 0f) {
            Text(
                text = "NEAR MISS +${HighwayEngine.NEAR_MISS_SCORE}",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 150.dp)
                    .alpha((engine.nearMissFlash / HighwayEngine.NEAR_MISS_FLASH_SECONDS * 1.6f).coerceIn(0f, 1f)),
            )
        }
        // Each new level: a short notice that the top speed just went up.
        val sinceLate = engine.elapsedSeconds - (engine.level - 1) * HighwayEngine.LEVEL_SECONDS
        if (engine.status == GameStatus.RUNNING && engine.level > 1 && sinceLate in 0f..LEVEL_UP_SECONDS) {
            Text(
                text = stringResource(R.string.hud_level_up, engine.level),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 150.dp)
                    .alpha((1f - sinceLate / LEVEL_UP_SECONDS).coerceIn(0f, 1f)),
            )
        }
        if (engine.status == GameStatus.RUNNING && engine.elapsedSeconds < 4f) {
            Text(
                text = stringResource(R.string.hud_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 140.dp),
            )
        }
    }
}

/** Checks the run against the highway TOP 10 and, if it makes it, asks for a name to submit. */
@Composable
private fun HighwayRankSection(
    score: Int,
    boards: List<Board>,
    leaderboardRepository: LeaderboardRepository,
    soundManager: SoundManager,
    snackbarHostState: SnackbarHostState,
    onSubmitScore: (name: String, boards: List<Board>, onFailed: (Throwable) -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var qualifies by remember(score) { mutableStateOf<Boolean?>(null) }
    var qualifyingBoards by remember(score) { mutableStateOf<List<Board>>(emptyList()) }
    var pointsToTop by remember(score) { mutableStateOf<Int?>(null) }
    var fetchFailed by remember(score) { mutableStateOf(false) }
    var fetchAttempt by remember(score) { mutableIntStateOf(0) }
    var submitting by remember(score) { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    LaunchedEffect(score, fetchAttempt) {
        // Every board the run counts on (all time, this week, today — or the challenge): the name field
        // shows when it makes the TOP 10 of any of them, and the score goes to those.
        // A board that can't be read is left out; only when none can be read does it say "not connected".
        val tops = coroutineScope {
            boards.map { board ->
                async {
                    try {
                        board to leaderboardRepository.fetchTopScores(board)
                    } catch (e: Exception) {
                        android.util.Log.e("Leaderboard", "fetchTopScores ${board.kind} failed", e)
                        null
                    }
                }
            }.awaitAll().filterNotNull()
        }.takeIf { it.isNotEmpty() }
        fetchFailed = tops == null
        qualifyingBoards = tops.orEmpty().filter { (_, top) -> LeaderboardRules.qualifies(top, score) }.map { it.first }
        qualifies = tops != null && qualifyingBoards.isNotEmpty()
        pointsToTop = if (tops != null && qualifies != true) {
            tops.mapNotNull { (_, top) -> LeaderboardRules.pointsToTop(top, score) }.minOrNull()
        } else {
            null
        }
        if (qualifies == true) soundManager.playNewBest()
    }

    // On failure the name stays in the field; the snackbar says why and can send it again.
    fun submit() {
        submitting = true
        onSubmitScore(name, qualifyingBoards) { e ->
            submitting = false
            val reason = context.getString(classifyNetworkError(e).messageRes())
            scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = context.getString(R.string.rank_submit_failed, reason),
                    actionLabel = context.getString(R.string.retry),
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed && !submitting) submit()
            }
        }
    }

    // Without the TOP 10 list we can't tell if the run made it: say so instead of hiding the name field.
    if (fetchFailed && score > 0) {
        TextButton(
            onClick = {
                fetchFailed = false
                fetchAttempt += 1
            },
            modifier = Modifier.padding(bottom = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.rank_offline_retry),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
    pointsToTop?.let {
        Text(
            text = stringResource(R.string.rank_points_to_top10, it),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(bottom = 10.dp),
        )
    }
    if (qualifies == true) {
        HudIconText(
            icon = GameIcon.TROPHY,
            text = stringResource(R.string.rank_qualified) + "  " +
                qualifyingBoards.joinToString(" · ") { context.getString(it.kind.labelRes()) },
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.bodyLarge,
            iconSize = 20,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= 12) name = it },
            singleLine = true,
            enabled = !submitting,
            placeholder = { Text(stringResource(R.string.rank_name_hint)) },
            colors = TextFieldDefaults.colors(
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { submit() },
            enabled = !submitting,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 8.dp),
        ) {
            Text(
                text = stringResource(if (submitting) R.string.rank_submitting else R.string.rank_submit),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun HighwayDialog(title: String, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .semantics { heading() }
                    .padding(bottom = 12.dp),
            )
            content()
        }
    }
}

private fun trafficColors(kind: TrafficKind): Pair<Color, Color> = when (kind) {
    TrafficKind.SEDAN -> Color(0xFF8D99AE) to Color(0xFF2B2D3A)
    TrafficKind.SUV -> Color(0xFF5C6478) to Color(0xFF2B2D3A)
    TrafficKind.BUS -> Color(0xFFA7AFBF) to Color(0xFF2B2D3A)
    TrafficKind.TRUCK -> Color(0xFF7F8CA8) to Color(0xFF3B4256)
    TrafficKind.CONE -> Color(0xFFFF7A1A) to Color(0xFFFFFFFF)
    TrafficKind.BARRIER -> Color(0xFFE8E8E8) to Color(0xFFE63946)
}

/**
 * Runs [block] at [fade] opacity (things entering at the far end fade in instead of popping up). Only
 * the small [bounds] are put on a separate layer, and only while the thing is actually fading.
 */
private inline fun DrawScope.withFade(fade: Float, bounds: Rect, block: DrawScope.() -> Unit) {
    if (fade >= 0.99f) {
        block()
        return
    }
    val paint = Paint().apply { alpha = fade }
    drawIntoCanvas { it.saveLayer(bounds, paint) }
    block()
    drawIntoCanvas { it.restore() }
}

/** The reusable paths of the smooth road, filled once per color per frame. */
private class SmoothRoadPaths {
    val mow = Path()
    val walk = Path()
    val walkEdge = Path()
    val joints = Path()
    val curb = Path()
    val curbTop = Path()
    val gutter = Path()
    val road = Path()
    val shoulders = Path()
    val sheen = Path()
    val edges = Path()
    val dashes = Path()
    val farLines = Path()
    val blurred = Path()
    fun reset() = listOf(mow, walk, walkEdge, joints, curb, curbTop, gutter, road, shoulders, sheen, edges, dashes, farLines, blurred).forEach { it.reset() }
}

/**
 * The road as continuous shapes through the strip centers (no stair-stepped edges), soft grass with faint
 * mowing bands, a pale sidewalk, concrete curbs, slate asphalt, white edge lines and lane dashes. Mirrors drawSmoothRoad in
 * web/js/highway-render.js.
 */
private fun DrawScope.drawSmoothRoad(
    p: SmoothRoadPaths,
    strips: RoadStrips,
    horizonY: Float,
    cameraZ: Float,
    city: CityTheme,
    bandBlur: Float,
    dashBlur: Float,
) {
    val n = strips.count
    if (n < 2) return
    val w = size.width
    val h = size.height
    // Edge points: the screen bottom, each strip's middle row, then the horizon.
    val m = n + 2
    val ys = FloatArray(m)
    val cx = FloatArray(m)
    val hw = FloatArray(m)
    ys[0] = h + 2f; cx[0] = strips.centerX[0]; hw[0] = strips.halfWidth[0]
    for (i in 0 until n) {
        ys[i + 1] = (strips.yTop[i] + strips.yBottom[i]) / 2f
        cx[i + 1] = strips.centerX[i]
        hw[i + 1] = strips.halfWidth[i]
    }
    ys[m - 1] = horizonY; cx[m - 1] = strips.centerX[n - 1]; hw[m - 1] = roadHalfWidth(0f, w)
    fun quad(path: Path, k: Int, a0: Float, a1: Float) {
        path.moveTo(cx[k] + a0 * hw[k], ys[k])
        path.lineTo(cx[k] + a1 * hw[k], ys[k])
        path.lineTo(cx[k + 1] + a1 * hw[k + 1], ys[k + 1])
        path.lineTo(cx[k + 1] + a0 * hw[k + 1], ys[k + 1])
        path.close()
    }
    fun bandOf(k: Int) = strips.band[(k - 1).coerceIn(0, n - 1)].toInt() == 1
    val faint = 1f - bandBlur * 2f
    p.reset()

    // Grass: a soft gradient that lightens into the haze, with barely-there mowing bands.
    val grass = lerp(ROAD_GRASS, city.haze, 0.08f)
    drawRect(
        brush = Brush.verticalGradient(
            listOf(lerp(grass, city.haze, 0.25f), lerp(grass, ROAD_GRASS_DEEP, 0.25f)),
            startY = horizonY,
            endY = h,
        ),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY),
    )
    for (k in 0 until m - 1) if (bandOf(k)) p.mow.addRect(Rect(0f, ys[k + 1], w, ys[k] + 0.5f))
    drawPath(p.mow, Color.White.copy(alpha = 0.05f * faint))

    // Sidewalk: pale pavers between the curb and the grass. The joints pass by with the road, which
    // keeps the sense of speed now that the curb is plain concrete.
    for (k in 0 until m - 1) {
        quad(p.walk, k, -SIDEWALK_OUTER, -CURB_OUTER); quad(p.walk, k, CURB_OUTER, SIDEWALK_OUTER)
        quad(p.walkEdge, k, -SIDEWALK_OUTER - 0.02f, -SIDEWALK_OUTER); quad(p.walkEdge, k, SIDEWALK_OUTER, SIDEWALK_OUTER + 0.02f)
        if (bandOf(k) != bandOf(k + 1)) {
            val y = ys[k + 1]
            val jh = maxOf(0.7f, (ys[k] - ys[k + 1]) * 0.18f)
            for (side in intArrayOf(-1, 1)) {
                val x0 = cx[k + 1] + side * CURB_OUTER * hw[k + 1]
                val x1 = cx[k + 1] + side * SIDEWALK_OUTER * hw[k + 1]
                p.joints.addRect(Rect(minOf(x0, x1), y - jh / 2f, maxOf(x0, x1), y + jh / 2f))
            }
        }
    }
    drawPath(p.walk, Brush.verticalGradient(listOf(lerp(SIDEWALK_COLOR, city.haze, 0.35f), SIDEWALK_COLOR), startY = horizonY, endY = h))
    drawPath(p.joints, Color(0xFF786E5F).copy(alpha = 0.22f * faint))
    drawPath(p.walkEdge, lerp(SIDEWALK_EDGE, city.haze, 0.2f))

    // Curb: plain concrete with a lit top edge and a thin shadow where it meets the road.
    for (k in 0 until m - 1) {
        quad(p.curb, k, -CURB_OUTER, -1f); quad(p.curb, k, 1f, CURB_OUTER)
        quad(p.curbTop, k, -CURB_OUTER, -CURB_OUTER + 0.02f); quad(p.curbTop, k, CURB_OUTER - 0.02f, CURB_OUTER)
        quad(p.gutter, k, -1.012f, -1f); quad(p.gutter, k, 1f, 1.012f)
    }
    drawPath(p.curb, lerp(CURB_COLOR, city.haze, 0.15f))
    drawPath(p.curbTop, Color.White.copy(alpha = 0.55f))
    drawPath(p.gutter, Color(0xFF14161E).copy(alpha = 0.35f))

    // Asphalt: one cool slate shape for every city, lighter into the haze, darker toward its edges.
    p.road.moveTo(cx[0] - hw[0], ys[0])
    for (k in 1 until m) p.road.lineTo(cx[k] - hw[k], ys[k])
    for (k in m - 1 downTo 0) p.road.lineTo(cx[k] + hw[k], ys[k])
    p.road.close()
    val asphalt = lerp(ASPHALT, city.haze, 0.08f)
    drawPath(
        p.road,
        Brush.verticalGradient(
            0f to lerp(asphalt, city.haze, 0.4f),
            0.5f to lerp(asphalt, Color.White, 0.02f),
            1f to lerp(asphalt, ASPHALT_DEEP, 0.3f),
            startY = horizonY,
            endY = h,
        ),
    )
    for (k in 0 until m - 1) {
        quad(p.shoulders, k, -1f, -0.8f); quad(p.shoulders, k, 0.8f, 1f)
        if (bandOf(k)) quad(p.sheen, k, -1f, 1f)
    }
    drawPath(p.shoulders, Color(0xFF0F121A).copy(alpha = 0.12f))
    drawPath(p.sheen, Color.White.copy(alpha = 0.02f * faint))

    // Solid white edge lines and white lane dashes, all as continuous quads.
    for (k in 0 until m - 1) {
        quad(p.edges, k, -0.965f, -0.935f); quad(p.edges, k, 0.935f, 0.965f)
        val depth = strips.dz[(k - 1).coerceIn(0, n - 1)]
        val phase = (cameraZ + depth) / DASH_PERIOD
        val on = phase - floor(phase) < DASH_FRACTION
        for (d in 1 until HW_LANE_COUNT) {
            val a = -1f + HW_LANE_SPACING * d
            if (depth > DASH_FADE_DISTANCE) quad(p.farLines, k, a - 0.012f, a + 0.012f)
            else {
                if (on) quad(p.dashes, k, a - 0.017f, a + 0.017f)
                if (dashBlur > 0f) quad(p.blurred, k, a - 0.017f, a + 0.017f)
            }
        }
    }
    drawPath(p.edges, Color.White.copy(alpha = 0.9f))
    drawPath(p.farLines, Color.White.copy(alpha = 0.28f))
    if (dashBlur > 0f) drawPath(p.blurred, Color.White.copy(alpha = 0.85f * DASH_FRACTION * dashBlur))
    drawPath(p.dashes, Color.White.copy(alpha = 0.85f * (1f - dashBlur)))
}

/** Draws a rear-view sprite bottom-anchored at [bottomY]; the height follows the image's own aspect. */
private fun DrawScope.drawRearSprite(
    sprite: ImageBitmap,
    cx: Float,
    bottomY: Float,
    width: Float,
    leanDegrees: Float = 0f,
) {
    val height = width * sprite.height / sprite.width
    drawGroundShadow(cx, bottomY, width, height)
    // Leaning pivots on the tires' contact line so the car rolls into the turn, not off its shadow.
    // Whole-pixel destination plus a sub-pixel translate, so a slowly approaching car glides instead of
    // stepping one pixel at a time.
    val left = cx - width / 2f
    val top = bottomY - height
    val ix = floor(left)
    val iy = floor(top)
    rotate(leanDegrees, pivot = Offset(cx, bottomY)) {
        translate(left - ix, top - iy) {
            drawImage(
                image = sprite,
                srcSize = IntSize(sprite.width, sprite.height),
                dstOffset = IntOffset(ix.toInt(), iy.toInt()),
                dstSize = IntSize(width.roundToInt(), height.roundToInt()),
                filterQuality = FilterQuality.Medium,
            )
        }
    }
}

/** Placeholder rear view: wheels, body, cabin and two tail lights — replaced by sprites later. */
private fun DrawScope.drawRearCar(cx: Float, bottomY: Float, width: Float, heightFactor: Float, body: Color, roof: Color) {
    val h = width * heightFactor
    drawGroundShadow(cx, bottomY, width, h)
    val wheel = Color(0xFF15121C)
    drawRect(wheel, Offset(cx - width * 0.54f, bottomY - h * 0.22f), Size(width * 0.16f, h * 0.22f))
    drawRect(wheel, Offset(cx + width * 0.38f, bottomY - h * 0.22f), Size(width * 0.16f, h * 0.22f))
    drawRoundRect(body, Offset(cx - width / 2f, bottomY - h * 0.66f), Size(width, h * 0.6f), CornerRadius(width * 0.1f))
    drawRoundRect(roof, Offset(cx - width * 0.37f, bottomY - h), Size(width * 0.74f, h * 0.42f), CornerRadius(width * 0.1f))
    val tail = Color(0xFFFF3B3B)
    drawRect(tail, Offset(cx - width * 0.44f, bottomY - h * 0.5f), Size(width * 0.2f, h * 0.1f))
    drawRect(tail, Offset(cx + width * 0.24f, bottomY - h * 0.5f), Size(width * 0.2f, h * 0.1f))
}
