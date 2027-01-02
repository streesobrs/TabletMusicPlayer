package com.streesobrs.tabletmusicplayer.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.streesobrs.tabletmusicplayer.playback.EqualizerState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EqualizerSheet(
    state: EqualizerState,
    onDismiss: () -> Unit,
    onPreset: (Int) -> Unit,
    onBand: (Int, Int) -> Unit,
    onEnabled: (Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Equalizer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
                Text("音效均衡器", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (state.supported) {
                    Switch(checked = state.enabled, onCheckedChange = onEnabled)
                }
            }
            Spacer(Modifier.height(12.dp))

            if (!state.supported) {
                Text(
                    text = "当前设备或音频输出不支持系统均衡器，播放不受影响。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                if (state.presetNames.isNotEmpty()) {
                    Text("预设", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.presetNames.forEachIndexed { index, name ->
                            FilterChip(
                                selected = state.preset == index,
                                onClick = { onPreset(index) },
                                label = { Text(name) },
                            )
                        }
                        if (state.preset == -1 || state.preset !in state.presetNames.indices) {
                            FilterChip(selected = true, onClick = {}, label = { Text("自定义") })
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                if (state.centerFreqs.isNotEmpty()) {
                    Text("频段调节", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .heightIn(max = 340.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        state.centerFreqs.forEachIndexed { index, freqHz ->
                            val level = state.bandLevels.getOrNull(index) ?: 0
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatFreq(freqHz),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 8.dp),
                                )
                                Slider(
                                    value = level.toFloat(),
                                    onValueChange = { raw ->
                                        val stepped = ((raw / 100f).toInt() * 100)
                                            .coerceIn(state.minLevel, state.maxLevel)
                                        onBand(index, stepped)
                                    },
                                    valueRange = state.minLevel.toFloat()..state.maxLevel.toFloat(),
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = String.format(Locale.US, "%+.1f dB", level / 100.0),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatFreq(hz: Int): String =
    if (hz >= 1000) String.format(Locale.US, "%.1f kHz", hz / 1000.0) else "$hz Hz"
