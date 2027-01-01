package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.SavingsJarEntity
import com.example.domain.CalendarDate
import com.example.domain.ChallengeCalculator
import com.example.domain.ChallengeMode
import com.example.domain.JarColorKey
import com.example.domain.JarIconKey
import com.example.domain.JarSummary
import com.example.domain.formatPeso
import com.example.ui.PesoJarUiState
import com.example.ui.components.jarIconFor
import com.example.ui.components.jarSwatchFor
import com.example.ui.theme.PesoJarThemeTokens

@Composable
fun JarsScreen(
    state: PesoJarUiState.Ready,
    onSelectJar: (Long) -> Unit,
    onCreateJar: (
        name: String,
        year: Int,
        multiplier: Double,
        iconKey: String,
        colorKey: String,
        challengeMode: String,
        customTargetAmount: Double,
        customDurationDays: Int
    ) -> Unit,
    onUpdateJar: (SavingsJarEntity) -> Unit,
    onDeleteJar: (SavingsJarEntity) -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    var showEditor by remember { mutableStateOf(false) }
    var editingJar by remember { mutableStateOf<SavingsJarEntity?>(null) }
    var deletingJar by remember { mutableStateOf<SavingsJarEntity?>(null) }

    val totalAcrossJars = state.jarSummaries.sumOf { it.savedTotal }
    val targetAcrossJars = state.jarSummaries.sumOf { it.targetTotal }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 14.dp,
                bottom = contentPadding.calculateBottomPadding() + 92.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Savings Jars",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Standard, Reverse, Shuffle, or Custom Goal ramps",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "ALL JARS COMBINED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = formatPeso(totalAcrossJars),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "of ${formatPeso(targetAcrossJars)} across ${state.jarSummaries.size} jar${if (state.jarSummaries.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(state.jarSummaries, key = { it.jar.id }) { summary ->
                val isActive = summary.jar.id == state.activeJar.id
                JarCard(
                    summary = summary,
                    isActive = isActive,
                    canDelete = state.jarSummaries.size > 1,
                    onSelect = { onSelectJar(summary.jar.id) },
                    onEdit = {
                        editingJar = summary.jar
                        showEditor = true
                    },
                    onDelete = { deletingJar = summary.jar }
                )
            }
        }

        FloatingActionButton(
            onClick = {
                editingJar = null
                showEditor = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 20.dp,
                    bottom = contentPadding.calculateBottomPadding() + 20.dp
                )
                .testTag("add_jar_fab")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Create new savings jar"
            )
        }
    }

    if (showEditor) {
        JarEditorSheet(
            existing = editingJar,
            defaultYear = state.today.year,
            onDismiss = { showEditor = false },
            onSave = { name, year, multiplier, iconKey, colorKey, modeKey, customTarget, customDays ->
                val current = editingJar
                if (current == null) {
                    onCreateJar(name, year, multiplier, iconKey, colorKey, modeKey, customTarget, customDays)
                } else {
                    onUpdateJar(
                        current.copy(
                            name = name,
                            year = year,
                            multiplier = multiplier,
                            iconKey = iconKey,
                            colorKey = colorKey,
                            challengeMode = modeKey,
                            customTargetAmount = customTarget,
                            customDurationDays = customDays
                        )
                    )
                }
                showEditor = false
            }
        )
    }

    val pendingDelete = deletingJar
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { deletingJar = null },
            title = { Text("Delete \"${pendingDelete.name}\"?") },
            text = {
                Text("This permanently removes all daily check-ins recorded inside this jar from your device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteJar(pendingDelete)
                        deletingJar = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingJar = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun JarCard(
    summary: JarSummary,
    isActive: Boolean,
    canDelete: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val extended = PesoJarThemeTokens.extended
    val swatch = jarSwatchFor(summary.jar.colorKey)
    val mode = ChallengeMode.fromKey(summary.jar.challengeMode)

    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else extended.cardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("jar_card_${summary.jar.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(swatch.softBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = jarIconFor(summary.jar.iconKey),
                        contentDescription = null,
                        tint = swatch.accent,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = summary.jar.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isActive) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${summary.jar.year} · ${mode.label} · ${summary.rank.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit jar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete jar",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { summary.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = swatch.accent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${formatPeso(summary.savedTotal)} / ${formatPeso(summary.targetTotal)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${summary.savedDaysCount}/${summary.totalDaysInYear} days",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = extended.goldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${summary.currentStreak}d",
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.goldAccent
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JarEditorSheet(
    existing: SavingsJarEntity?,
    defaultYear: Int,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        year: Int,
        multiplier: Double,
        iconKey: String,
        colorKey: String,
        challengeMode: String,
        customTargetAmount: Double,
        customDurationDays: Int
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var year by remember { mutableIntStateOf(existing?.year ?: defaultYear) }
    var multiplier by remember { mutableDoubleStateOf(existing?.multiplier ?: 1.0) }
    var iconKey by remember { mutableStateOf(existing?.iconKey ?: JarIconKey.TRAVEL.name) }
    var colorKey by remember { mutableStateOf(existing?.colorKey ?: JarColorKey.TEAL.name) }
    var modeKey by remember { mutableStateOf(existing?.challengeMode ?: ChallengeMode.STANDARD.name) }
    var customTargetText by remember {
        mutableStateOf(
            if ((existing?.customTargetAmount ?: 0.0) > 0.0) existing!!.customTargetAmount.toLong().toString()
            else "30000"
        )
    }
    var customDays by remember {
        mutableIntStateOf(if ((existing?.customDurationDays ?: 0) > 0) existing!!.customDurationDays else 180)
    }
    var showError by remember { mutableStateOf(false) }

    val selectedMode = ChallengeMode.fromKey(modeKey)
    val parsedCustomTarget = customTargetText.toDoubleOrNull()?.coerceAtLeast(100.0) ?: 0.0
    val previewTarget = ChallengeCalculator.totalChallengeTarget(
        year = year,
        multiplier = multiplier,
        mode = selectedMode,
        customTargetAmount = parsedCustomTarget,
        customDurationDays = customDays
    )
    val dayOnePreview = ChallengeCalculator.customGoalDayAmount(1, customDays, parsedCustomTarget)
    val finalDayPreview = ChallengeCalculator.customGoalDayAmount(customDays, customDays, parsedCustomTarget)

    val multiplierOptions = listOf(0.5, 1.0, 2.0, 5.0)
    val yearOptions = listOf(CalendarDate.today().year, CalendarDate.today().year + 1)
    val durationOptions = listOf(30, 60, 90, 180, 365)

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) "New Savings Jar" else "Edit Jar",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it.take(40)
                    showError = false
                },
                label = { Text("Jar name (e.g., Japan Trip, Emergency)") },
                singleLine = true,
                isError = showError,
                supportingText = if (showError) {
                    { Text("Please give your jar a name") }
                } else null,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("jar_name_input")
            )

            // Challenge Mode picker (including Custom Goal Generator!)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Challenge Mode", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ChallengeMode.entries) { mode ->
                        FilterChip(
                            selected = modeKey == mode.name,
                            onClick = { modeKey = mode.name },
                            label = { Text(mode.shortLabel, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text(
                    text = selectedMode.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (selectedMode == ChallengeMode.CUSTOM_GOAL) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = customTargetText,
                            onValueChange = { input ->
                                customTargetText = input.filter { it.isDigit() }.take(8)
                            },
                            label = { Text("Dream goal amount (₱)") },
                            prefix = { Text("₱", fontWeight = FontWeight.Bold) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_goal_amount_input")
                        )

                        Text("Duration (Days)", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(durationOptions) { d ->
                                FilterChip(
                                    selected = customDays == d,
                                    onClick = { customDays = d },
                                    label = { Text("${d}d") }
                                )
                            }
                        }

                        if (parsedCustomTarget >= 100.0) {
                            Text(
                                text = "Auto-ramp preview: Day 1 = ${formatPeso(dayOnePreview)} → Day $customDays = ${formatPeso(finalDayPreview)} (exact total ${formatPeso(previewTarget)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            } else {
                // Standard / Reverse / Shuffle Multiplier presets
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Daily Ramp Multiplier", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        multiplierOptions.forEach { mult ->
                            val label = if (mult == 1.0) "1×" else "${mult}×"
                            FilterChip(
                                selected = multiplier == mult,
                                onClick = { multiplier = mult },
                                label = { Text(label) }
                            )
                        }
                    }
                    Text(
                        text = "Yearly goal: ${formatPeso(previewTarget)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Year picker
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Challenge Year", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    yearOptions.forEach { optYear ->
                        FilterChip(
                            selected = year == optYear,
                            onClick = { year = optYear },
                            label = { Text("$optYear") }
                        )
                    }
                }
            }

            // Icon picker
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Icon", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(JarIconKey.entries) { iconOpt ->
                        val selected = iconKey == iconOpt.name
                        Surface(
                            onClick = { iconKey = iconOpt.name },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = jarIconFor(iconOpt.name),
                                    contentDescription = iconOpt.label,
                                    tint = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Color swatch picker
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Accent Color", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    JarColorKey.entries.forEach { colorOpt ->
                        val swatch = jarSwatchFor(colorOpt.name)
                        val selected = colorKey == colorOpt.name
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { colorKey = colorOpt.name }
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(swatch.accent)
                                .border(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = colorOpt.label,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        showError = true
                    } else if (selectedMode == ChallengeMode.CUSTOM_GOAL) {
                        onSave(
                            name.trim(),
                            year,
                            1.0,
                            iconKey,
                            colorKey,
                            modeKey,
                            parsedCustomTarget.coerceAtLeast(100.0),
                            customDays
                        )
                    } else {
                        onSave(name.trim(), year, multiplier, iconKey, colorKey, modeKey, 0.0, 0)
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_jar_button")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (existing == null) "Create Jar" else "Save Changes")
            }
        }
    }
}
