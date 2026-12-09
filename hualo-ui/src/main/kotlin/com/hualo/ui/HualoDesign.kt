package com.hualo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class HualoRole {
    BRIDGE, CORE, STORE, RELAY, MANAGER
}

fun hualoRoleForPackage(packageName: String): HualoRole? = when (packageName) {
    "com.hualo.core" -> HualoRole.BRIDGE
    "com.google.android.gms" -> HualoRole.CORE
    "com.android.vending" -> HualoRole.STORE
    "com.hualo.relaysender" -> HualoRole.RELAY
    "com.hualo.manager" -> HualoRole.MANAGER
    else -> null
}

@Composable
fun HualoLogo(role: HualoRole, size: Dp = 28.dp) {
    val res = when (role) {
        HualoRole.BRIDGE -> R.drawable.hualo_bridge
        HualoRole.CORE -> R.drawable.hualo_core
        HualoRole.STORE -> R.drawable.hualo_store
        HualoRole.RELAY -> R.drawable.hualo_relay
        HualoRole.MANAGER -> R.drawable.hualo_manager
    }
    Image(
        painter = painterResource(res),
        contentDescription = null,
        modifier = Modifier.size(size),
        contentScale = ContentScale.Fit
    )
}

@Composable
fun HualoMark(size: Dp = 28.dp, color: Color = LocalHualoColors.current.primary) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val bar = w * 0.13f
        val left = w * 0.22f
        val right = w * 0.65f
        val top = h * 0.12f
        val bottom = h * 0.78f
        val radius = CornerRadius(bar / 2f)
        drawRoundRect(color, Offset(left, top), Size(bar, bottom - top), radius)
        drawRoundRect(color, Offset(right, top), Size(bar, bottom - top), radius)
        drawRoundRect(color, Offset(left, h * 0.38f), Size(right + bar - left, bar), radius)
        drawCircle(color, radius = w * 0.075f, center = Offset(w * 0.5f, h * 0.86f))
    }
}

enum class HualoChipKind { Success, Warning, Info, Neutral }

data class HualoChipState(val kind: HualoChipKind, val text: String)

@Composable
fun HualoChip(kind: HualoChipKind, text: String) {
    val colors = LocalHualoColors.current
    val (container, dot, label) = when (kind) {
        HualoChipKind.Success -> Triple(colors.successContainer, colors.successDot, colors.successLabel)
        HualoChipKind.Warning -> Triple(colors.warningContainer, colors.warningDot, colors.warningLabel)
        HualoChipKind.Info -> Triple(colors.infoContainer, colors.infoDot, colors.infoLabel)
        HualoChipKind.Neutral -> Triple(colors.neutralContainer, colors.neutralDot, colors.neutralLabel)
    }
    Row(
        modifier = Modifier
            .height(24.dp)
            .background(container, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(6.dp).background(dot, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(text, style = HualoText.label, color = label, maxLines = 1)
    }
}

@Composable
fun HualoSettingsIcon(onClick: (() -> Unit)? = null) {
    val colors = LocalHualoColors.current
    Box(
        modifier = Modifier
            .size(24.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(24.dp)) {
            val muted = colors.onSurfaceVariant
            val strong = colors.onSurface
            val stroke = 1.5.dp.toPx()
            val x0 = 3.dp.toPx()
            val x1 = 21.dp.toPx()
            fun slider(y: Float, knob: Float) {
                drawLine(muted, Offset(x0, y), Offset(x1, y), stroke)
                drawCircle(strong, radius = 2.dp.toPx(), center = Offset(knob, y))
            }
            slider(6.dp.toPx(), 10.dp.toPx())
            slider(12.dp.toPx(), 17.dp.toPx())
            slider(18.dp.toPx(), 12.dp.toPx())
        }
    }
}

@Composable
fun HualoTopBar(
    title: String,
    logoRole: HualoRole = HualoRole.BRIDGE,
    chip: HualoChipState? = null,
    onBack: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null
) {
    val colors = LocalHualoColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(colors.surface)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .size(width = 16.dp, height = 64.dp)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.CenterStart
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_hualo_back),
                    contentDescription = "Back",
                    tint = colors.onSurface,
                    modifier = Modifier.size(width = 10.414.dp, height = 18.dp)
                )
            }
        }
        HualoLogo(logoRole, 24.dp)
        Spacer(Modifier.width(if (onBack != null) 8.dp else 12.dp))
        Text(
            title,
            style = HualoText.appBar,
            color = colors.onSurface,
            modifier = Modifier.weight(1f).height(24.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (chip != null) {
            HualoChip(chip.kind, chip.text)
            if (onSettings != null || action != null) Spacer(Modifier.width(12.dp))
        }
        action?.invoke()
        if (onSettings != null) {
            HualoSettingsIcon(onSettings)
        }
    }
}

@Composable
fun HualoPage(
    title: String,
    logoRole: HualoRole = HualoRole.BRIDGE,
    chip: HualoChipState? = null,
    onBack: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    horizontalPadding: Dp = 20.dp,
    contentGap: Dp = 16.dp,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalHualoColors.current
    Column(Modifier.fillMaxSize().background(colors.background)) {
        HualoTopBar(
            title = title,
            logoRole = logoRole,
            chip = chip,
            onBack = onBack,
            onSettings = onSettings,
            action = action
        )
        val body = Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(horizontal = horizontalPadding)
            .padding(top = 16.dp, bottom = 16.dp)
        if (scrollable) {
            Column(
                modifier = body.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(contentGap),
                content = content
            )
        } else {
            Column(
                modifier = body,
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content
            )
        }
    }
}

@Composable
fun HualoSectionHeader(text: String) {
    Text(
        text,
        style = HualoText.section,
        color = LocalHualoColors.current.onSurface,
        modifier = Modifier.height(24.dp)
    )
}

@Composable
fun HualoSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HualoSectionHeader(title)
        content()
    }
}

@Composable
fun HualoCard(
    modifier: Modifier = Modifier,
    padding: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(LocalHualoColors.current.card, RoundedCornerShape(20.dp))
            .padding(padding),
        content = content
    )
}

@Composable
fun HualoDivider(modifier: Modifier = Modifier, color: Color = LocalHualoColors.current.divider) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

@Composable
fun HualoRow(
    title: String,
    subtitle: String? = null,
    icon: Painter? = null,
    iconSize: Dp = 20.dp,
    height: Dp = 52.dp,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val colors = LocalHualoColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(iconSize)
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                title,
                style = HualoText.rowTitle,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(20.dp)
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = HualoText.meta,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.height(16.dp)
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else if (onClick != null) {
            Icon(
                painter = painterResource(R.drawable.ic_hualo_chevron),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(width = 6.811.dp, height = 11.5.dp)
            )
        }
    }
}

@Composable
fun HualoInfoRow(title: String, value: String, onClick: (() -> Unit)? = null) {
    val colors = LocalHualoColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
    ) {
        Text(
            title,
            style = HualoText.rowTitle,
            color = colors.onSurface,
            maxLines = 1,
            modifier = Modifier.height(20.dp)
        )
        SelectionContainer {
            Text(
                value,
                style = HualoText.meta,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.height(16.dp)
            )
        }
    }
}

@Composable
fun HualoAppRow(
    role: HualoRole,
    name: String,
    packageName: String,
    version: String,
    onClick: (() -> Unit)? = null
) {
    val colors = LocalHualoColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HualoLogo(role, 32.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = HualoText.rowTitle,
                color = colors.onSurface,
                maxLines = 1,
                modifier = Modifier.height(20.dp)
            )
            Text(
                packageName,
                style = HualoText.meta,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(16.dp)
            )
        }
        Text(version, style = HualoText.mono, color = colors.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
fun HualoStepRow(number: Int, label: String, onClick: (() -> Unit)? = null) {
    val colors = LocalHualoColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(24.dp)
                .background(colors.successContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("$number", style = HualoText.label, color = colors.primary)
        }
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            style = HualoText.rowTitle,
            color = colors.onSurface,
            maxLines = 1,
            modifier = Modifier.height(20.dp)
        )
    }
}

@Composable
fun HualoQuickTile(
    icon: Painter,
    title: String,
    meta: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalHualoColors.current
    Row(
        modifier = modifier
            .height(88.dp)
            .background(colors.tile, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                title,
                style = HualoText.rowTitle,
                color = colors.onSurface,
                maxLines = 1,
                modifier = Modifier.height(20.dp)
            )
            Text(
                meta,
                style = HualoText.meta,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(16.dp)
            )
        }
    }
}

@Composable
fun HualoNotificationRow(
    appLabel: String,
    time: String,
    title: String,
    body: String,
    role: HualoRole? = null,
    icon: ImageBitmap? = null,
    onClick: (() -> Unit)? = null
) {
    val colors = LocalHualoColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (role != null) {
            HualoLogo(role, 40.dp)
        } else if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                contentScale = ContentScale.Crop
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    appLabel,
                    style = HualoText.label,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f).height(16.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    time,
                    style = HualoText.meta,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.height(16.dp)
                )
            }
            Text(
                title,
                style = HualoText.rowTitle,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(20.dp)
            )
            Text(
                body,
                style = HualoText.notificationBody,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(18.dp)
            )
        }
    }
}

@Composable
fun HualoEmptyState(title: String, body: String) {
    val colors = LocalHualoColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(colors.successContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_hualo_bell_large),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            title,
            style = HualoText.dialogTitle,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 300.dp).height(26.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            body,
            style = HualoText.body,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 300.dp).height(40.dp)
        )
    }
}

@Composable
fun HualoCaption(text: String, modifier: Modifier = Modifier) {
    Text(text, style = HualoText.body, color = LocalHualoColors.current.onSurfaceVariant, modifier = modifier)
}

@Composable
fun HualoFootnote(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = HualoText.meta,
        color = LocalHualoColors.current.onSurfaceVariant,
        modifier = modifier
    )
}

@Composable
fun HualoTextAction(text: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(text, style = HualoText.label, color = LocalHualoColors.current.primary)
    }
}
