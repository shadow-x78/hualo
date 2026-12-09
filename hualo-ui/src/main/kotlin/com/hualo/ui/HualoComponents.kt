package com.hualo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider

@Composable
fun HualoPrimaryButton(
    text: String,
    enabled: Boolean = true,
    icon: Painter? = null,
    onClick: () -> Unit
) {
    val colors = LocalHualoColors.current
    HualoActionButton(
        text = text,
        background = colors.primary,
        contentColor = colors.onPrimary,
        enabled = enabled,
        icon = icon,
        onClick = onClick
    )
}

@Composable
fun HualoTonalButton(
    text: String,
    enabled: Boolean = true,
    icon: Painter? = null,
    onClick: () -> Unit
) {
    val colors = LocalHualoColors.current
    HualoActionButton(
        text = text,
        background = colors.tonal,
        contentColor = colors.onTonal,
        enabled = enabled,
        icon = icon,
        onClick = onClick
    )
}

@Composable
private fun HualoActionButton(
    text: String,
    background: Color,
    contentColor: Color,
    enabled: Boolean,
    icon: Painter?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(if (enabled) background else background.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = if (enabled) contentColor else contentColor.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            style = HualoText.button,
            color = if (enabled) contentColor else contentColor.copy(alpha = 0.6f)
        )
    }
}

@Composable
fun HualoField(
    value: String,
    label: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    secret: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    labelBackground: Color = LocalHualoColors.current.card,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    val colors = LocalHualoColors.current
    val focusRequester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    val floated = focused || value.isNotEmpty()
    val shape = RoundedCornerShape(12.dp)
    val height = if (singleLine) 48.dp else 64.dp
    val outerInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clickable(interactionSource = outerInteraction, indication = null) {
                focusRequester.requestFocus()
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, if (focused) colors.primary else colors.outline, shape)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp)
                    .padding(top = if (singleLine) 12.dp else 24.dp)
                    .focusRequester(focusRequester)
                    .onFocusChanged { focused = it.isFocused },
                textStyle = HualoText.body.copy(color = colors.onSurface),
                singleLine = singleLine,
                minLines = minLines,
                cursorBrush = SolidColor(colors.primary),
                visualTransformation = if (secret) {
                    PasswordVisualTransformation()
                } else {
                    VisualTransformation.None
                },
                keyboardOptions = keyboardOptions
            )
        }
        if (floated) {
            Box(
                modifier = Modifier
                    .offset(x = 6.dp, y = (-8).dp)
                    .height(16.dp)
                    .background(labelBackground, RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    style = HualoText.meta,
                    color = if (focused) colors.primary else colors.onSurfaceVariant,
                    maxLines = 1
                )
            }
        } else {
            Text(
                label,
                style = HualoText.body,
                color = colors.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = 12.dp)
                    .padding(top = 12.dp)
            )
        }
    }
}

@Composable
fun HualoSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalHualoColors.current
    val track by animateColorAsState(
        if (checked) colors.switchTrackOn else colors.switchTrackOff,
        label = "switchTrack"
    )
    val thumb by animateColorAsState(
        if (checked) colors.switchThumbOn else colors.switchThumbOff,
        label = "switchThumb"
    )
    val thumbX by animateDpAsState(if (checked) 21.dp else 3.dp, label = "switchThumbX")
    val shape = RoundedCornerShape(13.dp)
    Box(
        modifier = modifier
            .size(44.dp, 26.dp)
            .background(track, shape)
            .then(if (!checked) Modifier.border(1.dp, colors.switchBorder, shape) else Modifier)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
    ) {
        Box(
            Modifier
                .offset(x = thumbX, y = 3.dp)
                .size(20.dp)
                .background(thumb, CircleShape)
        )
    }
}

@Composable
fun HualoSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalHualoColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = HualoText.rowTitle, color = colors.onSurface)
            if (subtitle != null) {
                Text(subtitle, style = HualoText.meta, color = colors.onSurfaceVariant)
            }
        }
        HualoSwitch(checked, onCheckedChange)
    }
}

@Composable
fun HualoSegmentedChoice(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val colors = LocalHualoColors.current
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .border(1.dp, colors.outline, shape)
            .clip(shape)
    ) {
        options.forEachIndexed { index, label ->
            if (index > 0) {
                Box(Modifier.width(1.dp).fillMaxHeight().background(colors.outline))
            }
            val selected = index == selectedIndex
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (selected) colors.tonal else Color.Transparent)
                    .clickable { onSelect(index) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selected) {
                    Icon(
                        painter = painterResource(R.drawable.ic_hualo_check_small),
                        contentDescription = null,
                        tint = colors.onTonal,
                        modifier = Modifier.size(width = 12.dp, height = 8.428.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    label,
                    style = HualoText.rowTitle,
                    color = if (selected) colors.onTonal else colors.onSurface
                )
            }
        }
    }
}

@Composable
fun HualoDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String = "Cancel",
    body: String? = null,
    confirmEnabled: Boolean = true,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    val colors = LocalHualoColors.current
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        SideEffect {
            (dialogView.parent as? DialogWindowProvider)?.window?.setDimAmount(0f)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.dialogScrim)
                .clickable(onClick = onDismissRequest),
            contentAlignment = Alignment.TopCenter
        ) {
            val consume = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .padding(top = 300.dp)
                    .width(320.dp)
                    .background(colors.dialog, RoundedCornerShape(20.dp))
                    .padding(20.dp)
                    .clickable(interactionSource = consume, indication = null) {},
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(title, style = HualoText.dialogTitle, color = colors.onSurface)
                if (body != null) {
                    Text(body, style = HualoText.body, color = colors.onSurfaceVariant)
                }
                content?.invoke(this)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HualoDialogAction(dismissLabel, onDismissRequest)
                    Spacer(Modifier.width(8.dp))
                    HualoDialogAction(confirmLabel, onConfirm, enabled = confirmEnabled)
                }
            }
        }
    }
}

@Composable
private fun HualoDialogAction(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Box(
        modifier = Modifier
            .height(40.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = HualoText.button,
            color = if (enabled) LocalHualoColors.current.primary else LocalHualoColors.current.onSurfaceVariant
        )
    }
}
