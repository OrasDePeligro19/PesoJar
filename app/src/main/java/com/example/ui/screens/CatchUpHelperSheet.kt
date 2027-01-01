package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CatchUpPlan
import com.example.domain.StreakFreezeStatus
import com.example.domain.formatPeso
import com.example.ui.components.LocalArtImage
import com.example.ui.theme.PesoJarThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatchUpHelperSheet(
    plan: CatchUpPlan,
    freezeStatus: StreakFreezeStatus,
    onDismiss: () -> Unit,
    onCatchUpSelected: (List<Int>) -> Unit,
    onFreezeDay: (Int, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = PesoJarThemeTokens.extended
    val selectedDays = remember(plan.missedDays) {
        mutableStateListOf<Int>().apply {
            addAll(plan.missedDays.map { it.dayOfYear })
        }
    }

    val selectedTotal = plan.missedDays
        .filter { it.dayOfYear in selectedDays }
        .sumOf { it.targetAmount }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (plan.missedDays.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LocalArtImage(
                        resId = R.drawable.img_jar_milestone,
                        contentDescription = stringResource(R.string.cd_milestone_jar),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(160.dp)
                            .clip(RoundedCornerShape(24.dp))
                    )
                    Text(
                        text = "You're all caught up!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "No missed days left behind. Keep your steady daily rhythm going.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Back to Calendar")
                    }
                }
            } else {
                Text(
                    text = "Catch-Up Helper",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = extended.missedContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, extended.missedAccent.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = extended.missedAccent,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${plan.missedDays.size} missed days · ${formatPeso(plan.totalMissedAmount)} total",
                                style = MaterialTheme.typography.titleSmall,
                                color = extended.missedAccent
                            )
                            Text(
                                text = "Spread tip: +${formatPeso(plan.spreadSevenDayExtra)}/day over 7 days  •  ${freezeStatus.availableTokens} Freeze token${if (freezeStatus.availableTokens == 1) "" else "s"} ready",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = selectedDays.size == plan.missedDays.size,
                        onClick = {
                            selectedDays.clear()
                            selectedDays.addAll(plan.missedDays.map { it.dayOfYear })
                        },
                        label = { Text("All (${plan.missedDays.size})") }
                    )
                    if (plan.missedDays.size > 7) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                selectedDays.clear()
                                selectedDays.addAll(plan.missedDays.take(7).map { it.dayOfYear })
                            },
                            label = { Text("Oldest 7") }
                        )
                    }
                    FilterChip(
                        selected = selectedDays.isEmpty(),
                        onClick = { selectedDays.clear() },
                        label = { Text("Clear") }
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(plan.missedDays, key = { it.dayOfYear }) { missed ->
                        val checked = missed.dayOfYear in selectedDays
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (checked) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedDays.remove(missed.dayOfYear)
                                    else selectedDays.add(missed.dayOfYear)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        if (isChecked) {
                                            if (!selectedDays.contains(missed.dayOfYear)) {
                                                selectedDays.add(missed.dayOfYear)
                                            }
                                        } else {
                                            selectedDays.remove(missed.dayOfYear)
                                        }
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = missed.date.fullLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Day ${missed.dayOfYear} · ${formatPeso(missed.targetAmount)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (freezeStatus.availableTokens > 0) {
                                    TextButton(
                                        onClick = { onFreezeDay(missed.dayOfYear, missed.date.shortLabel) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AcUnit,
                                            contentDescription = "Freeze day",
                                            tint = Color(0xFF0369A1),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Freeze", color = Color(0xFF0369A1), fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        onCatchUpSelected(selectedDays.toList())
                        onDismiss()
                    },
                    enabled = selectedDays.isNotEmpty(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirm_catch_up_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (selectedDays.isEmpty()) {
                            "Select missed days"
                        } else {
                            "Save ${selectedDays.size} day${if (selectedDays.size == 1) "" else "s"} · ${formatPeso(selectedTotal)}"
                        }
                    )
                }
            }
        }
    }
}
