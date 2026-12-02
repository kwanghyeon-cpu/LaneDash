package com.khcompany.lanedash.game.highway

import com.khcompany.lanedash.game.GameOverReason
import com.khcompany.lanedash.game.GameStatus
import com.khcompany.lanedash.game.ItemType
import com.khcompany.lanedash.game.SfxEvent
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HighwayRoadTest {
    private val w = 1080f
    private val h = 2220f
    private val horizon = h * HW_HORIZON_FRACTION

    private fun strips(cameraZ: Float = 100f): RoadStrips =
        RoadStrips().also { it.compute(cameraZ, w, horizon, h, 12f, 4f) }

    @Test
    fun strips_runFromBottomEdgeUpToHorizonAndShrinkWithDistance() {
        val s = strips()
        assertTrue(s.count > 50)
        assertEquals(h, s.yBottom[0], 0.001f)
        assertTrue(s.yTop[s.count - 1] > horizon)
        for (i in 1 until s.count) {
            assertTrue("rows go up the screen", s.yBottom[i] < s.yBottom[i - 1])
            assertTrue("road narrows with distance", s.halfWidth[i] < s.halfWidth[i - 1])
            assertTrue("depth grows", s.dz[i] > s.dz[i - 1])
        }
    }

    @Test
    fun roadPatternsBlurInsteadOfFlickeringAtSpeed() {
        // Slow patterns stay crisp; anything passing the eye in the 8-30 Hz flicker range is blended.
        assertEquals(0f, patternBlur(20f, 6f), 0f)
        assertEquals(1f, patternBlur(48f, 4f), 0f)
        for (speed in listOf(20f, 30f, 40f, 50f)) {
            for (wavelength in listOf(1f, 2f, 4f, 6f)) {
                val hz = speed / wavelength
                if (hz >= 11f) assertEquals("$speed/$wavelength", 1f, patternBlur(speed, wavelength), 0f)
                if (hz <= 6f) assertEquals("$speed/$wavelength", 0f, patternBlur(speed, wavelength), 0f)
            }
        }
        assertTrue("and in between it fades", patternBlur(30f, 4f) in 0.01f..0.99f)
    }

    @Test
    fun theBottomOfTheRoadStaysFixedWhateverTheBend() {
        // However the road bends at this point of the run, the bottom strip is centered at full width.
        var z = 0f
        var widest = 0f
        while (z < 3000f) {
            val s = strips(cameraZ = z)
            assertEquals("bottom strip centered at z=" + z, w / 2f, s.centerX[0], 0.001f)
            assertTrue("bottom strip is wider than half the screen", s.halfWidth[0] > w * 0.5f)
            widest = maxOf(widest, abs(s.centerX[s.count - 1] - w / 2f))
            z += 7f
        }
        assertTrue("the bend still shows at the far end (" + widest + " px)", widest > 40f)
    }

    @Test
    fun farEndOfACurve_neverLiesFlat() {
        var z = 0f
        while (z < 4000f) {
            val s = strips(cameraZ = z)
            for (i in 1 until s.count) {
                assertTrue("z=$z strip $i", abs(s.centerX[i] - s.centerX[i - 1]) <= HW_BEND_MAX_SLOPE * 12f + 1e-3f)
                if (i >= 2) {
                    val turn = (s.centerX[i] - s.centerX[i - 1]) - (s.centerX[i - 1] - s.centerX[i - 2])
                    assertTrue("no sharp fold at z=$z strip $i", abs(turn) <= HW_BEND_MAX_TURN * 12f + 1e-3f)
                }
            }
            z += 5f
        }
    }

    @Test
    fun projection_isItsOwnInverseAndPutsTheCarWhereItBelongs() {
        assertEquals(HW_PLAYER_T, tForDz(HW_PLAYER_DZ), 1e-4f)
        for (dz in listOf(1.3f, 3f, 9f, 30f, 60f)) assertEquals(dz, dzForT(tForDz(dz)), 1e-3f)
        val s = strips()
        for (i in 0 until s.count) assertEquals(s.dz[i], dzForT(tForDz(s.dz[i])), 1e-2f)
    }

    @Test
    fun theRoadNearlyFillsTheScreenAtTheCarAndKeepsAWidthAtTheHorizon() {
        val atCar = roadHalfWidth(HW_PLAYER_T, w) * 2f / w
        assertTrue("the road spans ${atCar} of the width at the car", atCar in 0.92f..1.02f)
        val atHorizon = roadHalfWidth(0f, w) * 2f / w
        assertTrue("the road is ${atHorizon} of the width at the horizon, not a point", atHorizon in 0.25f..0.5f)
    }

    @Test
    fun anApproachingCarMovesSmoothlyDownTheScreen() {
        // At 60 fps and a closing speed of 24 u/s, no frame may jump a car more than a few percent of the
        // road height (a plain 1/dz perspective jumps it by 20% in the last frames).
        var dz = HW_DRAW_DISTANCE
        var worst = 0f
        while (dz > HW_PLAYER_DZ) {
            val next = maxOf(HW_PLAYER_DZ, dz - 24f / 60f)
            worst = maxOf(worst, tForDz(next) - tForDz(dz))
            dz -= 24f / 60f
        }
        assertTrue("worst frame moves a car ${worst} of the road height", worst < 0.07f)
    }

    @Test
    fun thingsFadeInOverTheLastStretchBeforeTheDrawDistance() {
        assertEquals(0f, fadeForDz(HW_DRAW_DISTANCE), 1e-4f)
        assertEquals(1f, fadeForDz(HW_DRAW_DISTANCE - HW_FADE_DISTANCE), 1e-4f)
        assertEquals(1f, fadeForDz(5f), 1e-4f)
        assertTrue(fadeForDz(HW_DRAW_DISTANCE - HW_FADE_DISTANCE / 2f) in 0.4f..0.6f)
    }

    @Test
    fun centerXAt_interpolatesBetweenStrips() {
        val s = strips(cameraZ = 130f)
        val rowH = 12f
        // Exactly on a strip's middle it is that strip's center; halfway between two it is their average.
        val mid = s.yBottom[5] - rowH / 2f
        assertEquals(s.centerX[5], s.centerXAt(mid, h, rowH), 0.01f)
        assertEquals((s.centerX[5] + s.centerX[6]) / 2f, s.centerXAt(mid - rowH / 2f, h, rowH), 0.01f)
    }

    @Test
    fun indexForY_mapsRowsToStripsAndClamps() {
        val s = strips()
        assertEquals(0, s.indexForY(h, h, 12f))
        assertEquals(s.count - 1, s.indexForY(0f, h, 12f))
        assertEquals(2, s.indexForY(h - 30f, h, 12f))
    }

    @Test
    fun skyline_leansAgainstTheBendAndNeverDriftsFar() {
        var right = false
        var left = false
        var widest = 0f
        var z = 0f
        while (z < 4000f) {
            val s = strips(cameraZ = z)
            val scroll = skylineScroll(s, w)
            val farOffset = s.farCenterX - w / 2f
            if (abs(farOffset) > 40f) assertTrue("scrolls the way the road bends at z=" + z, (scroll > 0f) == (farOffset > 0f))
            if (scroll > 10f) right = true
            if (scroll < -10f) left = true
            widest = maxOf(widest, abs(scroll))
            z += 5f
        }
        assertTrue("road bending right pushes the skyline left, and the other way round", right && left)
        assertTrue("stays a slight shift (" + widest + " px of " + w + ")", widest < w * 0.08f)
    }

    @Test
    fun curvature_staysGentle() {
        var z = 0f
        while (z < 2000f) {
            assertTrue(abs(curveAt(z)) < 0.02f)
            z += 3f
        }
    }
}

class HighwayEngineTest {
    private lateinit var engine: HighwayEngine
    private var nextId = 500L

    @Before
    fun setUp() {
        engine = HighwayEngine(random = Random(7))
        engine.start()
    }

    private fun addTraffic(lx: Float, relativeZ: Float, speed: Float = 8f) {
        engine.traffic.add(TrafficCar(nextId++, lx, engine.z + HW_PLAYER_DZ + relativeZ, speed, TrafficKind.SEDAN))
    }

    private fun addItem(type: ItemType, lx: Float, relativeZ: Float, to: HighwayEngine = engine) {
        to.items.add(HighwayItem(nextId++, lx, to.z + HW_PLAYER_DZ + relativeZ, type))
    }

    /**
     * Hands the car a fuel can when it runs low, so long runs aren't cut short by an empty tank. The
     * can is placed one tick ahead of the car so it lands on it despite the step [dt].
     */
    private fun keepFueled(dt: Float) {
        if (engine.fuel < 50f) addItem(ItemType.FUEL, engine.playerX, engine.speed * dt)
    }

    /** Burns fuel for [seconds] on an empty road. */
    private fun burnFuel(seconds: Float) {
        repeat((seconds * 60f).toInt()) {
            engine.traffic.clear()
            engine.items.clear()
            engine.tick(1f / 60f)
        }
    }

    private fun tickUntilPassed(car: TrafficCar) {
        var guard = 0
        while (!car.passed && engine.status == GameStatus.RUNNING && guard++ < 400) engine.tick(0.016f)
    }

    @Test
    fun passingCloseToACarEarnsANearMissBonus() {
        addTraffic(lx = 0.3f, relativeZ = 1f) // not touching (0.265), but inside the near-miss margin
        val car = engine.traffic.last()
        tickUntilPassed(car)
        assertEquals(GameStatus.RUNNING, engine.status)
        assertEquals((engine.z * HighwayEngine.SCORE_PER_UNIT).toInt() + HighwayEngine.NEAR_MISS_SCORE, engine.score)
    }

    @Test
    fun aNearMissFlashesBrieflyThenFades() {
        addTraffic(lx = 0.3f, relativeZ = 1f)
        tickUntilPassed(engine.traffic.last())
        assertEquals(HighwayEngine.NEAR_MISS_FLASH_SECONDS, engine.nearMissFlash, 0.05f)
        repeat(70) { engine.traffic.clear(); engine.tick(0.016f) } // ~1.1 s
        assertEquals(0f, engine.nearMissFlash, 0f)
    }

    @Test
    fun startsInTheMiddleLaneOfFive() {
        assertEquals(5, HW_LANE_CENTERS.size)
        assertEquals(2, engine.laneIndex)
        assertEquals(0f, engine.playerX, 0.0001f)
    }

    @Test
    fun theCarLeansIntoAMoveThenSettles() {
        assertEquals(0f, engine.steerLean, 0f)
        engine.moveLane(1)
        engine.tick(0.016f)
        assertTrue(engine.steerLean > 0.3f)
        repeat(60) { engine.tick(0.016f) }
        assertEquals(0f, engine.steerLean, 0.05f)
        engine.moveLane(-1)
        engine.tick(0.016f)
        assertTrue(engine.steerLean < -0.3f)
    }

    @Test
    fun fuelDrainsAndAnEmptyTankEndsTheRun() {
        val sfx = mutableListOf<SfxEvent>()
        val e = HighwayEngine(onSfx = { sfx.add(it) }, random = Random(7))
        e.start()
        var guard = 0
        while (e.status == GameStatus.RUNNING && guard++ < 60 * 40) {
            e.traffic.clear()
            e.items.clear()
            e.tick(1f / 60f)
        }
        assertEquals(GameStatus.GAME_OVER, e.status)
        assertEquals(GameOverReason.FUEL_EMPTY, e.gameOverReason)
        assertTrue(SfxEvent.FUEL_EMPTY in sfx)
        assertTrue(SfxEvent.FUEL_LOW_WARNING in sfx)
    }

    @Test
    fun aFuelCanRefuelsYouAndScores() {
        burnFuel(10f) // the tank starts full (a can would just hit the cap), so burn some first
        engine.items.clear()
        val before = engine.fuel
        addItem(ItemType.FUEL, engine.playerX, 0f)
        engine.tick(0.016f)
        assertTrue(engine.fuel > before + HighwayEngine.FUEL_REFILL_AMOUNT - 1f)
        assertEquals(1, engine.fuelCollected)
        assertEquals("the can is gone", 0, engine.items.count { abs(it.z - (engine.z + HW_PLAYER_DZ)) < 3f })
        assertTrue(engine.score >= HighwayEngine.ITEM_SCORE_BONUS)
    }

    @Test
    fun aPickupInAnotherLaneIsLeftAlone() {
        addItem(ItemType.FUEL, HW_LANE_CENTERS[4], 0f)
        engine.tick(0.016f)
        assertEquals(0, engine.fuelCollected)
    }

    @Test
    fun theShieldLetsYouPlowThroughAnObstacleAndThenWearsOff() {
        val sfx = mutableListOf<SfxEvent>()
        val e = HighwayEngine(onSfx = { sfx.add(it) }, random = Random(7))
        e.start()
        addItem(ItemType.SHIELD, e.playerX, 0f, e)
        e.tick(0.016f)
        assertEquals(HighwayEngine.SHIELD_DURATION_SECONDS, e.shieldTimeLeft, 0.05f)
        e.traffic.add(TrafficCar(nextId++, e.playerX, e.z + HW_PLAYER_DZ, 8f, TrafficKind.SEDAN))
        e.tick(0.016f)
        assertEquals(GameStatus.RUNNING, e.status)
        assertEquals("the obstacle is smashed", 0, e.traffic.size)
        assertTrue(SfxEvent.SHIELD_HIT in sfx)
        repeat((6.2f * 60).toInt()) {
            e.traffic.clear()
            e.items.clear()
            if (e.fuel < 50f) addItem(ItemType.FUEL, e.playerX, 0f, e)
            e.tick(1f / 60f)
        }
        assertEquals(0f, e.shieldTimeLeft, 0f)
        e.traffic.add(TrafficCar(nextId++, e.playerX, e.z + HW_PLAYER_DZ, 8f, TrafficKind.SEDAN))
        e.tick(0.016f)
        assertEquals(GameStatus.GAME_OVER, e.status)
    }

    @Test
    fun theMagnetReelsFuelCansInFromOtherLanes() {
        addItem(ItemType.MAGNET, engine.playerX, 0f)
        engine.tick(0.016f)
        assertTrue(engine.magnetTimeLeft > HighwayEngine.MAGNET_DURATION_SECONDS - 0.1f)
        addItem(ItemType.FUEL, HW_LANE_CENTERS[4], 6f) // far lane, still ahead
        var guard = 0
        while (engine.fuelCollected == 0 && guard++ < 40) engine.tick(1f / 60f)
        assertEquals(1, engine.fuelCollected)
    }

    @Test
    fun withoutTheMagnetThatFarLaneStaysOutOfReach() {
        addItem(ItemType.FUEL, HW_LANE_CENTERS[4], 6f)
        repeat(60) { engine.tick(1f / 60f) }
        assertEquals(0, engine.fuelCollected)
    }

    @Test
    fun aNearMissTopsUpALittleFuel() {
        burnFuel(5f)
        val car = TrafficCar(nextId++, 0.3f, engine.z + HW_PLAYER_DZ + 1f, 8f, TrafficKind.SEDAN)
        engine.traffic.add(car)
        val before = engine.fuel
        val startedAt = engine.elapsedSeconds
        tickUntilPassed(car)
        val drained = HighwayEngine.FUEL_DRAIN_PER_SECOND * (engine.elapsedSeconds - startedAt)
        assertEquals(before - drained + HighwayEngine.NEAR_MISS_FUEL, engine.fuel, 0.05f)
    }

    @Test
    fun theRoadIsBusy_denseObstaclesWithPickupsMixedIn() {
        // A "ghost" player: shielded and fueled so the run never ends, to count what the road makes.
        val seen = HashSet<Long>()
        val seenItems = HashSet<Long>()
        val obstacles = IntArray(3)
        val pickups = IntArray(3)
        var cones = 0
        var staticOnes = 0
        for (seed in 1..20) {
            val e = HighwayEngine(random = Random(seed))
            e.start()
            for (tick in 0 until 60 * 60) {
                if (e.shieldTimeLeft < 1f) addItem(ItemType.SHIELD, e.playerX, e.speed / 60f, e)
                if (e.fuel < 50f) addItem(ItemType.FUEL, e.playerX, e.speed / 60f, e)
                e.tick(1f / 60f)
                val block = (tick / 60 / 20).coerceAtMost(2)
                for (car in e.traffic) if (seen.add(seed * 100000L + car.id)) {
                    obstacles[block]++
                    if (car.kind == TrafficKind.CONE) cones++
                    if (car.speed == 0f) staticOnes++
                }
                for (item in e.items) if (item.id >= 0 && seenItems.add(seed * 100000L + item.id)) pickups[block]++
            }
        }
        fun perSecond(count: Int) = count / 20f / 20f
        println("DENSITY obstacles/s by 20 s block: " + obstacles.joinToString { "%.2f".format(perSecond(it)) })
        assertTrue("first 20 s: " + perSecond(obstacles[0]), perSecond(obstacles[0]) >= 0.85f)
        assertTrue("second 20 s: " + perSecond(obstacles[1]), perSecond(obstacles[1]) >= 1.15f)
        assertTrue("third 20 s: " + perSecond(obstacles[2]), perSecond(obstacles[2]) >= 1.25f)
        assertTrue("cones appear", cones > 0)
        assertTrue("and stand still", staticOnes > 0)
    }

    @Test
    fun passingFarFromACarEarnsNothingExtra() {
        addTraffic(lx = 0.95f, relativeZ = 1f)
        val car = engine.traffic.last()
        tickUntilPassed(car)
        assertEquals((engine.z * HighwayEngine.SCORE_PER_UNIT).toInt(), engine.score)
    }

    @Test
    fun trafficIsSpawnedFairly_neverAWallNobodyCouldDodge() {
        val seen = HashSet<Long>()
        repeat(6000) { // 100 s at 60 fps, steering nothing: the player sits in the middle lane
            engine.traffic.removeAll { it.z < engine.z + HW_PLAYER_DZ - 1f } // keep it alive and the list small
            engine.tick(1f / 60f)
            if (engine.status != GameStatus.RUNNING) engine.start()
            val difficulty = engine.gapDifficulty
            fun passIn(car: TrafficCar) = (car.z - engine.z - HW_PLAYER_DZ) / (engine.speed - car.speed).coerceAtLeast(1f)
            fun laneOf(car: TrafficCar) = HW_LANE_CENTERS.indices.minBy { abs(HW_LANE_CENTERS[it] - car.lx) }
            for (fresh in engine.traffic.filter { seen.add(it.id) }) {
                for (other in engine.traffic) {
                    if (other === fresh || other.id > fresh.id || other.passed) continue
                    val needed = HighwayEngine.requiredGapSeconds(abs(laneOf(fresh) - laneOf(other)), difficulty)
                    assertTrue("cars ${other.id}/${fresh.id} pass too close together", abs(passIn(fresh) - passIn(other)) >= needed - 0.05f)
                }
            }
        }
        assertTrue(seen.size > 20)
    }

    @Test
    fun fiveLanesAndEveryCarFitsItsLane() {
        assertEquals(5, HW_LANE_CENTERS.size)
        val widest = TrafficKind.entries.maxOf { it.halfWidth }
        assertTrue("an adjacent-lane car never touches", HighwayEngine.PLAYER_HALF_WIDTH + widest < HW_LANE_SPACING)
        assertTrue("a drawn car fits inside a lane", HighwayEngine.PLAYER_DRAW_WIDTH < HW_LANE_SPACING)
    }

    @Test
    fun aTapGlidesToTheNextLaneFastEnoughToDodge() {
        engine.moveLane(1)
        assertEquals(3, engine.laneIndex)
        var seconds = 0f
        while (engine.playerX < HW_LANE_CENTERS[3] - 0.04f && seconds < 2f) {
            engine.tick(0.016f)
            seconds += 0.016f
        }
        assertTrue("a lane takes too long: " + seconds + " s", seconds < 0.3f)
        repeat(60) { engine.tick(0.016f) }
        assertEquals("settles on the lane center", HW_LANE_CENTERS[3], engine.playerX, 0.02f)
    }

    @Test
    fun tapsStackUpToCrossSeveralLanesAndStopAtTheRoadEdges() {
        engine.moveLane(1)
        engine.moveLane(1)
        assertEquals(4, engine.laneIndex)
        repeat(10) { engine.moveLane(1) }
        assertEquals(HW_LANE_CENTERS.size - 1, engine.laneIndex)
        repeat(10) { engine.moveLane(-1) }
        assertEquals(0, engine.laneIndex)
    }

    @Test
    fun movesAreIgnoredWhilePaused() {
        engine.pause()
        engine.moveLane(1)
        assertEquals(2, engine.laneIndex)
    }

    @Test
    fun roadBendsPushTheCarButItStaysInItsLane() {
        var widest = 0f
        repeat(20 * 60) { // 20 s of road, no traffic
            engine.traffic.clear()
            engine.items.clear()
            keepFueled(1f / 60f)
            engine.tick(1f / 60f)
            widest = maxOf(widest, abs(engine.playerX - HW_LANE_CENTERS[engine.laneIndex]))
        }
        assertTrue("pushed " + widest + " off the lane center", widest in 0.005f..HW_LANE_SPACING / 2f)
    }

    @Test
    fun theTopSpeedClimbsWithTheRun() {
        repeat(100 * 20) { // 100 s, no obstacles
            engine.traffic.clear()
            engine.items.clear()
            keepFueled(0.05f)
            engine.tick(0.05f)
        }
        assertTrue(engine.speed > HighwayEngine.EARLY_TOP_SPEED + 5f)
        assertTrue(engine.speed <= HighwayEngine.TOP_SPEED_CAP)
    }

    @Test
    fun levels_upEveryLevelSeconds_eachAClearTopSpeedStep_capped() {
        assertEquals(1, HighwayEngine.levelAt(0f))
        assertEquals(1, HighwayEngine.levelAt(HighwayEngine.LEVEL_SECONDS - 0.01f))
        assertEquals(2, HighwayEngine.levelAt(HighwayEngine.LEVEL_SECONDS))
        assertEquals(HighwayEngine.EARLY_TOP_SPEED, HighwayEngine.topSpeedForLevel(1), 1e-6f)
        assertTrue("a step you can feel", HighwayEngine.topSpeedForLevel(2) - HighwayEngine.topSpeedForLevel(1) >= 2.5f)
        assertEquals(HighwayEngine.TOP_SPEED_CAP, HighwayEngine.topSpeedForLevel(100), 1e-6f)
        assertEquals(1, engine.level)
        repeat(((HighwayEngine.LEVEL_SECONDS + 1f) * 20).toInt()) {
            engine.traffic.clear()
            keepFueled(0.05f)
            engine.tick(0.05f)
        }
        assertEquals(2, engine.level)
    }

    @Test
    fun theGameKeepsGettingHarder_speedStepsUpEveryLevel_theLateGameKicksIn() {
        // A ghost run (no obstacles in the way, kept fueled) to see what the clock alone does.
        var earlyTop = 0f
        var lateTop = 0f
        repeat(300 * 20) { tick -> // 300 s
            engine.traffic.clear()
            engine.items.clear()
            keepFueled(0.05f)
            engine.tick(0.05f)
            if (tick == 60 * 20) earlyTop = engine.speed
            lateTop = maxOf(lateTop, engine.speed)
        }
        assertEquals("late is full 300 s in", 1f, engine.late, 1e-4f)
        assertEquals("level 3 top speed at 60 s", HighwayEngine.topSpeedForLevel(3), earlyTop, 0.5f)
        assertTrue("much faster later on ($lateTop)", lateTop > earlyTop + 15f)
        assertTrue("never past the cap ($lateTop)", lateTop <= HighwayEngine.TOP_SPEED_CAP + 1e-4f)
        assertTrue("late is 0 before it starts", HighwayEngine().also { it.start(); repeat(100) { _ -> it.tick(0.05f) } }.late == 0f)
    }

    @Test
    fun lateInTheRun_moreStandingObstaclesAndGatesWithOneOpenLane() {
        var gates = 0
        var lateStatic = 0
        var lateTotal = 0
        var earlyStatic = 0
        var earlyTotal = 0
        for (seed in 1..8) {
            val e = HighwayEngine(random = Random(seed))
            e.start()
            val seen = HashSet<Long>()
            for (tick in 0 until 20 * 330) { // 330 s, ghost: shielded and fueled
                if (e.shieldTimeLeft < 1f) addItem(ItemType.SHIELD, e.playerX, e.speed * 0.05f, e)
                if (e.fuel < 50f) addItem(ItemType.FUEL, e.playerX, e.speed * 0.05f, e)
                e.tick(0.05f)
                val newCars = e.traffic.filter { it.id >= 0 && it.z - e.z > HW_DRAW_DISTANCE - 5f && seen.add(seed * 100000L + it.id) }
                val early = e.elapsedSeconds < 60f
                val late = e.elapsedSeconds > 280f
                for (c in newCars) {
                    if (early) { earlyTotal++; if (c.speed == 0f) earlyStatic++ }
                    if (late) { lateTotal++; if (c.speed == 0f) lateStatic++ }
                }
                // A gate: the newest standing obstacles side by side at the same depth, leaving a lane open.
                val row = newCars.filter { it.speed == 0f }.map { it.lx }.toSet()
                if (late && row.size >= 3) {
                    gates++
                    assertTrue("a gate always leaves a lane open (" + row.size + " blocked)", row.size < HW_LANE_COUNT)
                }
            }
        }
        val earlyShare = earlyStatic.toFloat() / earlyTotal
        val lateShare = lateStatic.toFloat() / lateTotal
        println("LATE static share early=" + earlyShare + " late=" + lateShare + ", gates=" + gates)
        assertTrue("standing obstacles are a bigger share late ($earlyShare -> $lateShare)", lateShare > earlyShare + 0.2f)
        assertTrue("gates show up late ($gates)", gates > 5)
    }

    @Test
    fun startsRunningAndAcceleratesForward() {
        assertEquals(GameStatus.RUNNING, engine.status)
        repeat(20) { engine.tick(0.05f) }
        assertTrue(engine.z > 0f)
        assertTrue(engine.speed > HighwayEngine.START_SPEED)
    }

    @Test
    fun collidingWithTrafficInYourLaneEndsTheRun() {
        addTraffic(lx = engine.playerX, relativeZ = 0f)
        engine.tick(0.016f)
        assertEquals(GameStatus.GAME_OVER, engine.status)
    }

    @Test
    fun aRewardedContinueRefuelsClearsTheRoadAheadAndWorksOnlyOncePerRun() {
        addTraffic(lx = engine.playerX, relativeZ = 0f)
        engine.tick(0.016f)
        assertEquals(GameStatus.GAME_OVER, engine.status)
        val scoreAtCrash = engine.score

        addTraffic(lx = engine.playerX, relativeZ = 5f)
        engine.continueAfterAd()
        assertEquals(GameStatus.RUNNING, engine.status)
        assertTrue(engine.usedContinue)
        assertEquals(HighwayEngine.MAX_FUEL, engine.fuel, 0.01f)
        assertTrue(engine.shieldTimeLeft > 0f)
        assertTrue("the car that ended the run and the one right ahead are gone", engine.traffic.isEmpty())
        assertEquals(scoreAtCrash, engine.score)

        engine.tick(0.016f)
        assertEquals(GameStatus.RUNNING, engine.status)

        // A second crash stays a crash: one continue per run.
        engine.start()
        engine.start()
        addTraffic(lx = engine.playerX, relativeZ = 0f)
        engine.tick(0.016f)
        engine.continueAfterAd()
        engine.traffic.clear()
        addTraffic(lx = engine.playerX, relativeZ = 0f)
        burnFuel(3f) // let the grace shield run out
        addTraffic(lx = engine.playerX, relativeZ = 0f)
        engine.tick(0.016f)
        assertEquals(GameStatus.GAME_OVER, engine.status)
        engine.continueAfterAd()
        assertEquals(GameStatus.GAME_OVER, engine.status)
    }

    @Test
    fun trafficInAnotherLaneIsHarmless() {
        addTraffic(lx = 0.8f, relativeZ = 0f)
        engine.tick(0.016f)
        assertEquals(GameStatus.RUNNING, engine.status)
    }

    @Test
    fun pauseFreezesTheSimulation() {
        engine.tick(0.05f)
        val z = engine.z
        engine.pause()
        engine.tick(0.05f)
        assertEquals(z, engine.z, 0f)
        engine.resume()
        engine.tick(0.05f)
        assertTrue(engine.z > z)
    }

    @Test
    fun trafficSpawnsAheadAndIsRemovedOnceBehind() {
        repeat(40) { engine.tick(0.05f) }
        assertTrue(engine.traffic.isNotEmpty())
        engine.traffic.clear()
        addTraffic(lx = 0.8f, relativeZ = -HighwayEngine.REMOVE_BEHIND - 1f)
        engine.tick(0.016f)
        assertTrue(engine.traffic.none { it.lx == 0.8f })
    }

    @Test
    fun restartResetsTheRun() {
        repeat(10) { engine.tick(0.05f) }
        engine.start()
        assertEquals(0f, engine.z, 0f)
        assertEquals(0, engine.traffic.size)
        assertEquals(0, engine.score)
    }
}
