package com.khcompany.lanedash.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.khcompany.lanedash.R
import com.khcompany.lanedash.game.CarOption
import com.khcompany.lanedash.game.GameCatalog
import com.khcompany.lanedash.ui.components.rememberOptionalSprite
import com.khcompany.lanedash.game.CarPaint
import com.khcompany.lanedash.game.StreakRewards
import com.khcompany.lanedash.ui.components.GameIcon
import com.khcompany.lanedash.ui.components.vector
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment

@Composable
fun CarSelectScreen(
    selectedCarId: String,
    onSelect: (String) -> Unit,
    onStart: () -> Unit,
    paint: CarPaint = CarPaint.STOCK,
    bestStreak: Int = 0,
    onSelectPaint: (CarPaint) -> Unit = {},
) {
    // The pickers follow the chosen mode's orientation (see LaneDashApp): two columns when tall.
    val portrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
    ) {
        Text(
            text = stringResource(R.string.car_select_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .semantics { heading() }
                .padding(bottom = 10.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (portrait) 2 else 4),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .selectableGroup(),
        ) {
            items(GameCatalog.cars) { car ->
                CarCard(
                    car = car,
                    paint = paint,
                    selected = car.id == selectedCarId,
                    onClick = { onSelect(car.id) },
                )
            }
        }
        PaintPicker(paint = paint, bestStreak = bestStreak, onSelect = onSelectPaint)
        Button(
            onClick = onStart,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .height(52.dp),
        ) {
            Text(text = stringResource(R.string.car_select_start), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CarCard(car: CarOption, paint: CarPaint, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                shape = RoundedCornerShape(16.dp),
            )
            // A radio choice for TalkBack: reads the name and "selected" / "not selected".
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(8.dp),
    ) {
        val sprite = rememberOptionalSprite(car.rearSpriteName, paint)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.3f)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.background),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (sprite != null) {
                    // The rear view, bottom-anchored, scaled to fit the card.
                    val boxH = size.height * 0.8f
                    val aspect = sprite.width.toFloat() / sprite.height.toFloat()
                    val drawH = if (boxH * aspect > size.width * 0.8f) size.width * 0.8f / aspect else boxH
                    val drawW = drawH * aspect
                    drawImage(
                        image = sprite,
                        dstOffset = IntOffset(((size.width - drawW) / 2f).toInt(), (size.height * 0.92f - drawH).toInt()),
                        dstSize = IntSize(drawW.toInt().coerceAtLeast(1), drawH.toInt().coerceAtLeast(1)),
                    )
                } else {
                    drawRect(car.bodyColor, Offset(size.width * 0.3f, size.height * 0.4f), Size(size.width * 0.4f, size.height * 0.45f))
                }
            }
        }
        val name = stringResource(car.nameRes)
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 6.dp),
        )
        // Same as the city cards: the English caption only when the name above isn't already English.
        if (!name.equals(car.englishName, ignoreCase = true)) Text(
            text = car.englishName,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 12.sp),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
        )
    }
}

/** Paint name for the chips, the game-over line and the web build (paint_* in i18n.js). */
internal fun CarPaint.labelRes(): Int = when (this) {
    CarPaint.STOCK -> R.string.paint_stock
    CarPaint.SHIFT -> R.string.paint_shift
    CarPaint.FLIP -> R.string.paint_flip
    CarPaint.TWIST -> R.string.paint_twist
    CarPaint.CHROME -> R.string.paint_chrome
}

/**
 * Paint jobs earned with the play streak (StreakRewards): unlocked ones can be picked, locked ones show
 * how many days in a row they need. Cosmetic only.
 */
@Composable
private fun PaintPicker(paint: CarPaint, bestStreak: Int, onSelect: (CarPaint) -> Unit) {
    Column(modifier = Modifier.padding(top = 10.dp)) {
        Text(
            text = stringResource(R.string.paint_title),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.sp),
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
            modifier = Modifier.padding(bottom = 6.dp),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .selectableGroup(),
        ) {
            for (option in CarPaint.entries) {
                val unlocked = StreakRewards.isUnlocked(option, bestStreak)
                val selected = option == paint
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                        .selectable(selected = selected, enabled = unlocked, role = Role.RadioButton, onClick = { onSelect(option) })
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    val textColor = when {
                        selected -> MaterialTheme.colorScheme.onPrimary
                        unlocked -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!unlocked) {
                            Icon(
                                imageVector = GameIcon.LOCK.vector,
                                contentDescription = null,
                                tint = textColor,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(14.dp),
                            )
                        }
                        Text(
                            text = stringResource(option.labelRes()),
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.sp),
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                        )
                    }
                    if (!unlocked) {
                        Text(
                            text = stringResource(R.string.paint_locked, option.days),
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 11.sp),
                            color = textColor,
                        )
                    }
                }
            }
        }
    }
}
