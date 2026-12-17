package com.khcompany.lanedash.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.size
import com.khcompany.lanedash.ui.components.GameIcon
import com.khcompany.lanedash.ui.components.vector
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.khcompany.lanedash.R
import com.khcompany.lanedash.game.DailyChallenge
import com.khcompany.lanedash.game.DailyView
import com.khcompany.lanedash.game.GameCatalog
import com.khcompany.lanedash.game.StreakRewards
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.draw.clip

/** Dark translucent plate behind small text so it stays legible over the busy scene. */
private val PillBackground = Color(0xFF120B22).copy(alpha = 0.62f)

/**
 * Portrait title screen: the logo sits in the sky of the road scene, the PLAY button on the
 * road, and the player's car stays visible at the bottom.
 */
@Composable
fun HomeScreen(
    highScore: Int,
    onPlay: () -> Unit,
    onChangeRide: (() -> Unit)? = null,
    daily: DailyView? = null,
    challenge: DailyChallenge? = null,
    challengeBest: Int = 0,
    onChallenge: (() -> Unit)? = null,
    bestStreak: Int = 0,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Anchored to the bottom so the car (about 90% down) is never cropped; the picture keeps spare sky on top for the logo.
        Image(
            painter = painterResource(R.drawable.home_portrait),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alignment = BiasAlignment(horizontalBias = 0f, verticalBias = 1f),
        )
        // Darkens the sky behind the logo and the road behind the button; the middle of the
        // scene stays bright.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.55f),
                        0.32f to Color.Black.copy(alpha = 0.10f),
                        0.55f to Color.Black.copy(alpha = 0.15f),
                        0.78f to Color.Black.copy(alpha = 0.10f),
                        1f to Color.Black.copy(alpha = 0.25f),
                    ),
                ),
        )
        val textShadow = Shadow(color = Color.Black.copy(alpha = 0.7f), offset = Offset(0f, 4f), blurRadius = 12f)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.weight(0.10f))
            Text(
                text = "LANE\nDASH",
                style = MaterialTheme.typography.headlineLarge.copy(shadow = textShadow),
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                fontSize = 72.sp,
                lineHeight = 74.sp,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = stringResource(R.string.home_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .padding(top = 14.dp)
                    .background(PillBackground, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )
            // Today's goal and the play streak.
            if (daily != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .background(PillBackground, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    val lineStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp)
                    DailyGoalLine(daily, MaterialTheme.colorScheme.onBackground, MaterialTheme.colorScheme.primary, lineStyle)
                    StreakLine(daily.streak, MaterialTheme.colorScheme.secondary, lineStyle, Modifier.padding(top = 4.dp))
                    // The next streak reward (a car paint), counted on today's streak.
                    StreakRewards.nextReward(bestStreak)?.let { next ->
                        val left = next.days - daily.streak
                        if (left > 0) {
                            HudIconText(
                                GameIcon.PALETTE,
                                stringResource(R.string.streak_next_paint, left),
                                MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                                lineStyle.copy(fontSize = 12.sp),
                                iconSize = 14,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
            // The daily challenge: today's city and car on a road that is the same for everyone.
            if (challenge != null && onChallenge != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(PillBackground)
                        .clickable(onClick = onChallenge)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = GameIcon.CALENDAR.vector,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(18.dp),
                        )
                        Text(
                            text = stringResource(
                                R.string.challenge_button,
                                stringResource(GameCatalog.cityById(challenge.cityId).nameRes),
                                stringResource(GameCatalog.carById(challenge.carId).nameRes),
                            ),
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = if (challengeBest > 0) {
                            stringResource(R.string.challenge_best, challengeBest)
                        } else {
                            stringResource(R.string.challenge_hint)
                        },
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                    )
                }
            }
            Spacer(modifier = Modifier.weight(0.40f))
            if (highScore > 0) {
                Text(
                    text = "BEST  $highScore",
                    style = MaterialTheme.typography.titleLarge.copy(shadow = textShadow),
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .padding(bottom = 20.dp)
                        .background(PillBackground, RoundedCornerShape(16.dp))
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
            Button(
                onClick = onPlay,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(32.dp),
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(64.dp),
            ) {
                Text(
                    text = "PLAY",
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            // Shown once a city and car are saved: PLAY skips the pickers, this goes back to them.
            if (onChangeRide != null) {
                TextButton(
                    onClick = onChangeRide,
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .background(PillBackground, RoundedCornerShape(50)),
                ) {
                    Text(
                        text = stringResource(R.string.home_change_ride),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
            // The picture keeps the road above the car clear for the button; the car itself sits below it.
            Spacer(modifier = Modifier.weight(0.42f))
        }
        // Sound settings (music / effects volume), top right like the web build's gear button.
        var showSound by remember { mutableStateOf(false) }
        IconButton(
            onClick = { showSound = true },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(8.dp)
                .background(PillBackground, RoundedCornerShape(50)),
        ) {
            Icon(
                imageVector = GameIcon.SPEAKER.vector,
                contentDescription = stringResource(R.string.sound_settings),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(22.dp),
            )
        }
        if (showSound) SoundSettingsDialog(onDismiss = { showSound = false })
    }
}
