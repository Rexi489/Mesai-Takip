package com.mesaihesap.app.presentation.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mesaihesap.app.domain.usecase.TimeFormatUseCase

private val OPTION_HEIGHT = 36.dp
private val OPTION_SPACING = 2.dp

/**
 * Yan yana Saat ve Dakika sütunlarından seçim yaptıran temaya uyumlu açılır kutu.
 * Dakika sütununda `:` gösterilmez; saat ve dakika arka planda `:` ile birleştirilir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DualColumnTimeDropdown(
    label: String,
    value: String,
    onTimeSelected: (hour: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "00:00",
    defaultFocusHour: Int = 8,
    defaultFocusMinute: Int = 0,
    hourRange: IntRange = 0..23,
    minuteStep: Int = 5,
    clearButtonLabel: String = "Temizle",
    onClear: (() -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    var anchorWidthPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current

    val parsed = remember(value) { TimeFormatUseCase.parseTime(value) }
    val hours = remember(hourRange) { hourRange.toList() }
    val minutes = remember(minuteStep) { (0..59 step minuteStep.coerceAtLeast(1)).toList() }

    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "dropdown_chevron"
    )

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            label = { Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = { Text(placeholder) },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.rotate(chevronRotation),
                    tint = if (expanded) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .onGloballyPositioned { anchorWidthPx = it.size.width }
        )

        val menuWidth = with(density) { anchorWidthPx.toDp() }.coerceAtLeast(204.dp)

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            matchTextFieldWidth = false,
            modifier = Modifier.width(menuWidth),
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            DualColumnTimeMenuContent(
                hours = hours,
                minutes = minutes,
                selectedHour = parsed?.hour,
                selectedMinute = parsed?.minute,
                defaultFocusHour = defaultFocusHour,
                defaultFocusMinute = defaultFocusMinute,
                onSelectHour = { h -> onTimeSelected(h, parsed?.minute ?: defaultFocusMinute) },
                onSelectMinute = { m ->
                    onTimeSelected(parsed?.hour ?: defaultFocusHour, m)
                    expanded = false
                },
                clearButtonLabel = clearButtonLabel,
                showClear = onClear != null && value.isNotBlank(),
                onClear = {
                    onClear?.invoke()
                    expanded = false
                }
            )
        }
    }
}

@Composable
private fun DualColumnTimeMenuContent(
    hours: List<Int>,
    minutes: List<Int>,
    selectedHour: Int?,
    selectedMinute: Int?,
    defaultFocusHour: Int,
    defaultFocusMinute: Int,
    onSelectHour: (Int) -> Unit,
    onSelectMinute: (Int) -> Unit,
    clearButtonLabel: String,
    showClear: Boolean,
    onClear: () -> Unit
) {
    val hourScrollState = rememberScrollState()
    val minuteScrollState = rememberScrollState()
    val density = LocalDensity.current
    val itemStepPx = remember(density) { with(density) { (OPTION_HEIGHT + OPTION_SPACING).roundToPx() } }

    LaunchedEffect(Unit) {
        val targetHour = selectedHour ?: defaultFocusHour
        val hourIdx = hours.indexOf(targetHour).coerceAtLeast(0)
        hourScrollState.scrollTo(((hourIdx - 1).coerceAtLeast(0)) * itemStepPx)

        val targetMinute = selectedMinute ?: defaultFocusMinute
        val minIdx = minutes.indexOfFirst { it >= targetMinute }
            .let { if (it == -1) minutes.lastIndex else it }
            .coerceAtLeast(0)
        minuteScrollState.scrollTo(((minIdx - 1).coerceAtLeast(0)) * itemStepPx)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ColumnHeader("Saat", Modifier.weight(1f))
            ColumnHeader("Dakika", Modifier.weight(1f))
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(188.dp)
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TimeUnitColumn(
                items = hours,
                selectedValue = selectedHour,
                scrollState = hourScrollState,
                onSelect = onSelectHour,
                modifier = Modifier.weight(1f).fillMaxHeight().padding(end = 4.dp)
            )

            VerticalDivider(
                modifier = Modifier.fillMaxHeight().padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            TimeUnitColumn(
                items = minutes,
                selectedValue = selectedMinute,
                scrollState = minuteScrollState,
                onSelect = onSelectMinute,
                modifier = Modifier.weight(1f).fillMaxHeight().padding(start = 4.dp)
            )
        }

        if (showClear) {
            HorizontalDivider(
                modifier = Modifier.padding(top = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            TextButton(
                onClick = onClear,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                Text(
                    text = clearButtonLabel,
                    maxLines = 1,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun ColumnHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        modifier = modifier,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun TimeUnitColumn(
    items: List<Int>,
    selectedValue: Int?,
    scrollState: ScrollState,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // ExposedDropdownMenu içsel olarak IntrinsicSize.Max kullandığı için
    // SubcomposeLayout (LazyColumn) yerine düzenli Column + verticalScroll kullanılır.
    Column(
        modifier = modifier.verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(OPTION_SPACING)
    ) {
        items.forEach { unit ->
            val selected = unit == selectedValue
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(OPTION_HEIGHT)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                    )
                    .clickable { onSelect(unit) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = unit.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
