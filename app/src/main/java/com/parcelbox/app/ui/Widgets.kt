package com.parcelbox.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parcelbox.app.core.Carrier
import com.parcelbox.app.data.ParcelStatus
import com.parcelbox.app.ui.theme.ParcelColors
import kotlinx.coroutines.delay

/** 택배함 공용 위젯 — 보더리스 카드 · 필드 · 버튼 · 배지. */

@Composable
internal fun SectionCard(
    title: String? = null,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ParcelColors.Card)
            .padding(16.dp),
    ) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                color = ParcelColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        if (!subtitle.isNullOrBlank()) {
            if (!title.isNullOrBlank()) Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = ParcelColors.TextSecondary,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
            )
        }
        if (!title.isNullOrBlank() || !subtitle.isNullOrBlank()) Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
internal fun ParcelField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minHeight: Dp = 0.dp,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(14.dp)
    val focusManager = LocalFocusManager.current
    val submit: () -> Unit = {
        focusManager.clearFocus()
        onImeAction?.invoke()
    }
    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .clip(shape)
            .background(ParcelColors.CardRaised)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.TopStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else 6,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(
                onDone = { submit() },
                onGo = { submit() },
                onSearch = { submit() },
                onSend = { submit() },
            ),
            visualTransformation = visualTransformation,
            textStyle = TextStyle(
                color = if (enabled) ParcelColors.TextPrimary else ParcelColors.TextTertiary,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
            ),
            cursorBrush = SolidColor(ParcelColors.Accent),
            decorationBox = { innerTextField ->
                Box {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            text = placeholder,
                            color = ParcelColors.TextTertiary,
                            fontSize = 13.sp,
                            maxLines = if (singleLine) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}

@Composable
internal fun Pill(
    text: String,
    color: Color,
    fontSizeSp: TextUnit = 10.5.sp,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            color = color,
            fontSize = fontSizeSp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
internal fun ActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color = ParcelColors.Accent,
    filled: Boolean = false,
    icon: ImageVector? = null,
    iconAtEnd: Boolean = false,
    fontSizeSp: TextUnit = 12.5.sp,
) {
    val shape = RoundedCornerShape(14.dp)
    val background = when {
        !enabled -> ParcelColors.CardRaised
        filled -> accent
        else -> ParcelColors.CardRaised
    }
    val foreground = when {
        !enabled -> ParcelColors.TextTertiary
        filled -> ParcelColors.OnAccent
        else -> accent
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(background)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null && !iconAtEnd) {
                Icon(imageVector = icon, contentDescription = null, tint = foreground, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = text,
                color = foreground,
                fontSize = fontSizeSp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (icon != null && iconAtEnd) {
                Spacer(Modifier.width(3.dp))
                Icon(imageVector = icon, contentDescription = null, tint = foreground, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
internal fun ParcelSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = ParcelColors.OnAccent,
            checkedTrackColor = ParcelColors.Accent,
            checkedBorderColor = ParcelColors.Accent,
            uncheckedThumbColor = ParcelColors.TextSecondary,
            uncheckedTrackColor = ParcelColors.CardRaised,
            uncheckedBorderColor = ParcelColors.TextTertiary,
        ),
    )
}

@Composable
internal fun ToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = ParcelColors.TextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                color = ParcelColors.TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
        }
        Spacer(Modifier.width(10.dp))
        ParcelSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** 두 번 눌러야 실행되는 확인 버튼 (4초 안에 두 번째 탭). */
@Composable
internal fun ConfirmActionButton(
    text: String,
    confirmText: String,
    accent: Color,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
) {
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(armed) {
        if (armed) {
            delay(4000L)
            armed = false
        }
    }
    ActionButton(
        text = if (armed) confirmText else text,
        onClick = {
            if (armed) {
                armed = false
                onConfirm()
            } else {
                armed = true
            }
        },
        modifier = modifier,
        enabled = enabled,
        accent = if (armed) ParcelColors.Danger else accent,
        filled = filled || armed,
    )
}

@Composable
internal fun EmptyStateCard(
    title: String,
    description: String,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ParcelColors.Card)
            .padding(horizontal = 18.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(ParcelColors.AccentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = ParcelIcons.Box,
                contentDescription = null,
                tint = ParcelColors.Accent,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            color = ParcelColors.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = description,
            color = ParcelColors.TextSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        content()
    }
}

@Composable
internal fun Hairline(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(ParcelColors.Hairline),
    )
}

@Composable
internal fun CarrierBadge(carrier: Carrier) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(ParcelColors.AccentSoft)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = carrier.shortName,
            color = ParcelColors.Accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
internal fun StatusBadge(status: ParcelStatus) {
    Pill(text = status.label, color = statusColor(status))
}

internal fun statusColor(status: ParcelStatus): Color = when (status) {
    ParcelStatus.REGISTERED -> ParcelColors.TextSecondary
    ParcelStatus.PICKED_UP, ParcelStatus.IN_TRANSIT, ParcelStatus.CUSTOMS -> ParcelColors.Accent
    ParcelStatus.OUT_FOR_DELIVERY -> ParcelColors.Warning
    ParcelStatus.DELIVERED -> ParcelColors.Success
}

/** 30초마다 갱신되는 현재 시각 — "오늘/어제" 표시와 삭제 배지 계산에 쓴다. */
@Composable
internal fun rememberNowTicker(intervalMillis: Long = 30_000L): Long {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(intervalMillis)
            now = System.currentTimeMillis()
        }
    }
    return now
}
