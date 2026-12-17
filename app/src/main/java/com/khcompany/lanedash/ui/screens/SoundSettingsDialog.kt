package com.khcompany.lanedash.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.khcompany.lanedash.R
import com.khcompany.lanedash.audio.SoundSettings
import com.khcompany.lanedash.ui.components.GameIcon
import kotlin.math.roundToInt

/**
 * Music and effect volume sliders, like the web build's settings panel (0 turns that sound off).
 * Values are saved as they change; [onBgmChange] / [onSfxChange] let a playing game apply them at once.
 */
@Composable
fun SoundSettingsDialog(
    onDismiss: () -> Unit,
    onBgmChange: (Float) -> Unit = {},
    onSfxChange: (Float) -> Unit = {},
) {
    val context = LocalContext.current
    var bgm by remember { mutableFloatStateOf(SoundSettings.bgmVolume(context)) }
    var sfx by remember { mutableFloatStateOf(SoundSettings.sfxVolume(context)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            ButtonLabel(GameIcon.SPEAKER, stringResource(R.string.sound_settings), MaterialTheme.colorScheme.secondary)
        },
        text = {
            Column {
                VolumeRow(stringResource(R.string.sound_music), bgm) {
                    bgm = it
                    SoundSettings.setBgmVolume(context, it)
                    onBgmChange(it)
                }
                VolumeRow(stringResource(R.string.sound_effects), sfx) {
                    sfx = it
                    SoundSettings.setSfxVolume(context, it)
                    onSfxChange(it)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close), fontWeight = FontWeight.Bold)
            }
        },
    )
}

@Composable
private fun VolumeRow(label: String, value: Float, onChange: (Float) -> Unit) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            val percent = (value * 100).roundToInt()
            Text(
                if (percent == 0) stringResource(R.string.sound_off) else "$percent",
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.width(48.dp),
            )
        }
        Slider(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.semantics { contentDescription = label },
        )
    }
}
