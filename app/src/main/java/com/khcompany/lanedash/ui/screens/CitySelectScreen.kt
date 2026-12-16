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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.khcompany.lanedash.R
import com.khcompany.lanedash.game.CityTheme
import com.khcompany.lanedash.game.GameCatalog
import com.khcompany.lanedash.ui.components.drawCitySkylineSprite
import com.khcompany.lanedash.ui.components.rememberOptionalSprite

@Composable
fun CitySelectScreen(
    selectedCityId: String,
    onSelect: (String) -> Unit,
    onNext: () -> Unit,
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
            text = stringResource(R.string.city_select_title),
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
            items(GameCatalog.cities) { city ->
                CityCard(
                    city = city,
                    selected = city.id == selectedCityId,
                    onClick = { onSelect(city.id) },
                )
            }
        }
        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .height(52.dp),
        ) {
            Text(text = stringResource(R.string.city_select_next), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CityCard(city: CityTheme, selected: Boolean, onClick: () -> Unit) {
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
        val sprite = rememberOptionalSprite(city.spriteName)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.3f)
                .clip(RoundedCornerShape(10.dp)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val horizonY = size.height * 0.82f
                if (sprite != null) {
                    drawCitySkylineSprite(
                        sprite = sprite,
                        horizonY = horizonY,
                        parallaxUnits = 0f,
                        pxPerUnit = size.width / 10f,
                    )
                } else {
                    drawRect(brush = Brush.verticalGradient(listOf(city.skyTop, city.skyBottom)))
                }
                drawRect(color = city.roadColor, topLeft = Offset(0f, horizonY), size = androidx.compose.ui.geometry.Size(size.width, size.height * 0.18f))
            }
        }
        val name = stringResource(city.nameRes)
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 6.dp),
        )
        // The small English caption only adds something when the name above isn't already English.
        if (!name.equals(city.englishName, ignoreCase = true)) Text(
            text = city.englishName,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 12.sp),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
        )
    }
}
