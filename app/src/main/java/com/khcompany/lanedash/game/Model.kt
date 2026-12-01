package com.khcompany.lanedash.game

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.khcompany.lanedash.R

enum class GameStatus { READY, RUNNING, GAME_OVER }

enum class GameOverReason { COLLISION, FUEL_EMPTY }

/** Gameplay sound cues the engine fires; the UI layer maps these to actual audio playback. */
enum class SfxEvent { COIN, CRASH, FUEL_EMPTY, LANE_CHANGE, FUEL_LOW_WARNING, NEAR_MISS, POWERUP, SHIELD_HIT }

/** What a pickup does: refuel, a timed invincibility shield, or a timed fuel magnet. */
enum class ItemType { FUEL, SHIELD, MAGNET }

data class CityTheme(
    val id: String,
    /** Localized name (values/strings.xml, values-ko). */
    @StringRes val nameRes: Int,
    val englishName: String,
    val skyTop: Color,
    val skyBottom: Color,
    val roadColor: Color,
    val roadLineColor: Color,
    /** Drawable name (no extension) of the tileable skyline backdrop, e.g. "city_seoul". */
    val spriteName: String = "",
    /**
     * Horizon color of the skyline sprite (the sky gradient colors above are only a fallback and
     * do not match the sprites) — tints the road haze. Mirrors `haze` in the web catalog.js.
     */
    val haze: Color = Color(0xFF8E83B5),
)

data class CarOption(
    val id: String,
    @StringRes val nameRes: Int,
    val englishName: String,
    val bodyColor: Color,
    val roofColor: Color,
    /** Behind-the-car sprite (drawable name, no extension); empty falls back to a placeholder drawing. */
    val rearSpriteName: String = "",
)

object GameCatalog {

    val cities = listOf(
        CityTheme(
            id = "seoul",
            nameRes = R.string.city_seoul,
            englishName = "SEOUL",
            skyTop = Color(0xFF2E1A47),
            skyBottom = Color(0xFFFF8C69),
            roadColor = Color(0xFF241830),
            roadLineColor = Color(0xFFFFD166),
            spriteName = "city_seoul",
            haze = Color(0xFFD39A8E),
        ),
        CityTheme(
            id = "tokyo",
            nameRes = R.string.city_tokyo,
            englishName = "TOKYO",
            skyTop = Color(0xFF05021A),
            skyBottom = Color(0xFF1B0F3D),
            roadColor = Color(0xFF0D0620),
            roadLineColor = Color(0xFFFF2E92),
            spriteName = "city_tokyo",
            haze = Color(0xFFA3B8DA),
        ),
        CityTheme(
            id = "newyork",
            nameRes = R.string.city_newyork,
            englishName = "NEW YORK",
            skyTop = Color(0xFFFF9A56),
            skyBottom = Color(0xFFFFD56B),
            roadColor = Color(0xFF3A2E28),
            roadLineColor = Color(0xFFFFF3B0),
            spriteName = "city_newyork",
            haze = Color(0xFF9DCBE6),
        ),
        CityTheme(
            id = "paris",
            nameRes = R.string.city_paris,
            englishName = "PARIS",
            skyTop = Color(0xFFBFE3FF),
            skyBottom = Color(0xFFF6E7D8),
            roadColor = Color(0xFF4A4038),
            roadLineColor = Color(0xFFFFFFFF),
            spriteName = "city_paris",
            haze = Color(0xFF2B556B),
        ),
    )

    val cars = listOf(
        CarOption(
            id = "suv",
            nameRes = R.string.car_suv,
            englishName = "SUV",
            bodyColor = Color(0xFFE63946),
            roofColor = Color(0xFF1D1D2C),
            rearSpriteName = "car_rear_1",
        ),
        CarOption(
            id = "sports_car",
            nameRes = R.string.car_sports,
            englishName = "SPORTS CAR",
            bodyColor = Color(0xFFFFA23C),
            roofColor = Color(0xFF2B2B2B),
            rearSpriteName = "car_rear_2",
        ),
        CarOption(
            id = "sedan",
            nameRes = R.string.car_sedan,
            englishName = "SEDAN",
            bodyColor = Color(0xFF3D8BFF),
            roofColor = Color(0xFF1A2340),
            rearSpriteName = "car_rear_3",
        ),
        CarOption(
            id = "van",
            nameRes = R.string.car_van,
            englishName = "VAN",
            bodyColor = Color(0xFF4CAF50),
            roofColor = Color(0xFF22331F),
            rearSpriteName = "car_rear_4",
        ),
    )

    fun cityById(id: String?): CityTheme = cities.firstOrNull { it.id == id } ?: cities.first()
    fun carById(id: String?): CarOption = cars.firstOrNull { it.id == id } ?: cars.first()
}
