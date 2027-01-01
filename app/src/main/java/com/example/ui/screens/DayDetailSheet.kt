package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.CalendarDayItem
import com.example.domain.DayStatus
import com.example.domain.formatPeso

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDetailSheet(
    item: CalendarDayItem,
    totalDaysInYear: Int,
    availableFreezes: Int,
    onDismiss: () -> Unit,
    onSave: (Double, String) -> Unit,
    onRemove: () -> Unit,
    onApplyFreeze: () -> Unit,
    onRemoveFreeze: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialAmount = item.savedAmount ?: item.targetAmount
    var amountText by remember(item) {
        mutableStateOf(
            if (initialAmount % 1.0 == 0.0) initialAmount.toLong().toString()
            else initialAmount.toString()
        )
    }
    var noteText by remember(item) { mutableStateOf(item.note) }
    var showError by remember { mutableStateOf(false) }

    val parsedAmount = amountText.toDoubleOrNull()
    val isValid = parsedAmount != null && parsedAmount > 0.0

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = item.date.fullLabel,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Day ${item.dayOfYear} of $totalDaysInYear  •  Target ${formatPeso(item.targetAmount)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                when (item.status) {
                    DayStatus.SAVED -> Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Saved",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    DayStatus.FROZEN -> Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFE0F2FE)
                    ) {
                        Text(
                            text = "Frozen",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF0369A1),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    else -> Unit
                }
            }

            if (item.status == DayStatus.FROZEN) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFE0F2FE),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AcUnit,
                            contentDescription = null,
                            tint = Color(0xFF0369A1)
                        )
                        Text(
                            text = "A Streak Freeze protects this day so your streak stays unbroken. Save the deposit below anytime to reclaim your token!",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF0C4A6E)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val quickOptions = listOf(
                    "Target" to item.targetAmount,
                    "2× Boost" to item.targetAmount * 2.0,
                    "Half" to (item.targetAmount / 2.0).coerceAtLeast(1.0)
                )
                quickOptions.forEach { (label, value) ->
                    val formatted = if (value % 1.0 == 0.0) value.toLong().toString() else String.format("%.2f", value)
                    FilterChip(
                        selected = parsedAmount == value,
                        onClick = {
                            amountText = formatted
                            showError = false
                        },
                        label = {
                            Text(
                                text = "$label (${formatPeso(value)})",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    val cleaned = input.filter { it.isDigit() || it == '.' }
                    if (cleaned.count { it == '.' } <= 1) {
                        amountText = cleaned
                        showError = false
                    }
                },
                label = { Text("Amount deposited (₱)") },
                prefix = { Text("₱", fontWeight = FontWeight.Bold) },
                isError = showError,
                supportingText = if (showError) {
                    { Text("Enter an amount greater than 0") }
                } else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("day_amount_input")
            )

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it.take(120) },
                label = { Text("Optional note (e.g., payday, loose change)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("day_note_input")
            )

            Spacer(Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    item.status == DayStatus.SAVED -> {
                        OutlinedButton(
                            onClick = {
                                onRemove()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("remove_day_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Unmark", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    item.status == DayStatus.FROZEN -> {
                        OutlinedButton(
                            onClick = {
                                onRemoveFreeze()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Text("Unfreeze")
                        }
                    }
                    item.status == DayStatus.MISSED && availableFreezes > 0 -> {
                        OutlinedButton(
                            onClick = {
                                onApplyFreeze()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = null,
                                tint = Color(0xFF0369A1),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Freeze", color = Color(0xFF0369A1))
                        }
                    }
                }

                Button(
                    onClick = {
                        if (isValid && parsedAmount != null) {
                            onSave(parsedAmount, noteText)
                            onDismiss()
                        } else {
                            showError = true
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_day_detail_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (item.status == DayStatus.SAVED) "Update Deposit" else "Save Deposit")
                }
            }
        }
    }
}
