package com.jarvis.robot

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.roundToInt

// ------------------------------------------------------------------ basics

@Composable
fun jSwitchColors(): SwitchColors {
    val p = LocalPalette.current
    return SwitchDefaults.colors(
        checkedThumbColor = if (p.isDark) p.bg else Color.White,
        checkedTrackColor = p.accent,
        checkedBorderColor = p.accent,
        uncheckedThumbColor = p.muted,
        uncheckedTrackColor = p.field,
        uncheckedBorderColor = p.border,
    )
}

@Composable
fun JCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (p.photo != null) p.card.copy(alpha = 0.9f) else p.card)
            .border(1.dp, p.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
fun JButton(text: String, modifier: Modifier = Modifier, danger: Boolean = false, hint: String? = null, icon: (@Composable (Color) -> Unit)? = null, onClick: () -> Unit) {
    val p = LocalPalette.current
    val tint = if (danger) p.danger else p.accent
    val tick = rememberTick(strong = danger)
    val button = @Composable { m: Modifier ->
        OutlinedButton(
            onClick = { tick(); onClick() },
            modifier = m.height(48.dp),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, tint),
        ) {
            if (icon != null) {
                icon(tint)
                Spacer(Modifier.width(6.dp))
            }
            Text(text, color = tint, fontSize = 15.sp)
        }
    }
    if (hint == null) button(modifier) else Hinted(hint, modifier) { button(Modifier.fillMaxWidth()) }   // a long press explains the button
}

/**
 * The one button at the top that switches between the two pages, in the same place on both: on the robot's page it says "Advanced" (the backend
 * control panel), on the Advanced page it says "Jarvis settings" (back to the robot).
 */
@Composable
fun PageTabs(advancedSelected: Boolean, advancedVisible: Boolean, onSettings: () -> Unit, onAdvanced: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth()) {
        if (advancedSelected) PageTab("Jarvis settings", Modifier.weight(1f), "Back to the robot: status, power, volume and its settings", onSettings)
        else if (advancedVisible) PageTab("Advanced", Modifier.weight(1f), "The backend control panel: servers, brains, voices and keys", onAdvanced)
    }
}

@Composable
private fun PageTab(text: String, modifier: Modifier, hint: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    val tick = rememberTick()
    Hinted(hint, modifier) {
        OutlinedButton(
            onClick = { tick(); onClick() },
            modifier = Modifier.fillMaxWidth().height(44.dp),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, p.accent),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.Transparent),
        ) {
            Text(text, color = p.accent, fontSize = 15.sp, maxLines = 1)
        }
    }
}

/** The Motors / Audio / Screen section buttons: tap to expand the settings below. */
@Composable
fun GroupToggle(title: String, open: Boolean, onToggle: () -> Unit) {
    val p = LocalPalette.current
    OutlinedButton(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, p.accent),
    ) {
        Text(title, color = p.accent, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(if (open) "▼" else "▶", color = p.accent, fontSize = 14.sp)
    }
}

@Composable
fun SectionTitle(text: String) {
    val p = LocalPalette.current
    Text(
        text.uppercase(Locale.getDefault()),
        color = p.muted,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(top = 18.dp, bottom = 2.dp),
    )
}

// ------------------------------------------------------------------ device info table

@Composable
fun InfoTable(status: Status?, pingText: String, musicPlaying: Boolean = false, net: NetRate? = null) {
    val s = status
    val left = listOf(
        "Board" to (s?.boardName.orEmpty().ifEmpty { "--" }),
    ) + listOfNotNull(s?.chipTempC?.let { "Chip temperature" to "%.1f °C".format(Locale.US, it) }) + listOf(   // the chip, not the room: about 35-65 °C is normal
        "Camera detected" to when {
            s == null -> "--"
            s.cameraDetected -> "YES" + if (s.cameraSensor.isNotEmpty()) " (${s.cameraSensor})" else ""
            else -> "NO"
        },
        "MAC address" to (s?.mac.orEmpty().ifEmpty { "--" }),
        "Ping" to pingText,
        "Mode" to when (s?.power) {
            "console" -> "Console"
            null, "" -> "--"
            else -> "Battery"
        },
        "Status" to (s?.let { statusName(it, musicPlaying) } ?: "--"),
        "Uptime" to (s?.let { fmtUptime(it.uptimeS) } ?: "--"),
    )
    val right = listOf(
        "FPS" to (s?.fps?.toString() ?: "--"),
        "CPU" to ((s?.cpuLoad?.let { "$it%" } ?: "--") + (s?.cpuMhz?.let { " · $it MHz" } ?: "")),
        "PSRAM" to (s?.let { "%.1f MB free".format(Locale.US, it.psramFreeKb / 1024.0) } ?: "--"),
        "RAM" to (s?.let { fmtUsage(it.ramTotalKb - it.ramFreeKb, it.ramTotalKb) } ?: "--"),
        "HEAP" to (s?.heapLargestKb?.let { "$it KB" } ?: "--"),
        "WIFI" to (s?.rssi?.let { "$it dBm" } ?: "--"),
        "AUDIO" to (s?.let { fmtAudio(it) } ?: "--"),
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        InfoColumn(left, labelWidth = 104, highlight = "Status", modifier = Modifier.weight(1.6f))
        InfoColumn(right, labelWidth = 46, highlight = null, modifier = Modifier.weight(1f), net = net)   // TX / RX is the last row of the right column, under AUDIO
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun InfoColumn(rows: List<Pair<String, String>>, labelWidth: Int, highlight: String?, modifier: Modifier, net: NetRate? = null) {
    val p = LocalPalette.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        for ((k, v) in rows) {
            Row {
                Text(k, color = p.muted, fontSize = 11.5.sp, maxLines = 1, modifier = Modifier.width(labelWidth.dp))
                Text(
                    v,
                    color = if (k == highlight) p.accent else p.text,
                    fontWeight = if (k == highlight) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 11.5.sp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (highlight == null) {   // the right column: live Wi-Fi traffic of the robot, in the colours of the backend panel: sent (Tx) amber, received (Rx) blue
            val tx = if (p.isDark) Color(0xFFFFB86B) else Color(0xFFB3560A)
            val rx = if (p.isDark) Color(0xFF5EC8FF) else Color(0xFF0F6FA8)
            Row {
                Text("TX / RX", color = p.muted, fontSize = 11.5.sp, maxLines = 1, softWrap = false, modifier = Modifier.width(labelWidth.dp))
                FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(net?.let { "%.1f KB/s".format(Locale.US, it.txKbs) } ?: "--", color = tx, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    Text(net?.let { "%.1f KB/s".format(Locale.US, it.rxKbs) } ?: "--", color = rx, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ voice commands

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceCommandsPanel(columns: Int = 1, haOk: Boolean = false, musicOn: Boolean = false, initialGroup: String? = null) {
    val p = LocalPalette.current
    val tick = rememberTick()
    val groups = VOICE_COMMANDS.filter { (haOk || it.second.none { c -> c.ha }) && (musicOn || it.second.none { c -> c.music }) }
    var selected by rememberSaveable { mutableStateOf<String?>(initialGroup) }   // the open group: it starts as a row of coloured tiles, a tap opens one group
    if (selected != null && groups.none { it.first == selected }) selected = null
    fun colorOf(items: List<VoiceCommand>): Color = when {
        items.any { it.music } -> p.music
        items.any { it.ha } -> p.ha
        items.any { it.instant } -> p.instant
        else -> p.accent
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LegendDot("Original: any server", p.accent)
            LegendDot("Instant: own server, done at once", p.instant)
            if (musicOn) LegendDot("Music: while the music player is on", p.music)
            if (haOk) LegendDot("Home: while Home Assistant answers", p.ha)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((group, items) in groups) {
                val color = colorOf(items)
                val on = group == selected
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (on) color.copy(alpha = 0.2f) else Color.Transparent)
                        .border(1.dp, color, RoundedCornerShape(10.dp))
                        .semantics { this.selected = on; role = Role.Tab }
                        .clickable { tick(); selected = if (on) null else group }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(group.removePrefix("Instant: "), color = color, fontSize = 14.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
                    Text("${items.size}", color = color.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
        val open = groups.firstOrNull { it.first == selected }
        if (open == null) {
            Text("Tap a group to see what you can say.", color = p.muted, fontSize = 13.sp)
        } else {
            JCard {
                Text(open.first, color = colorOf(open.second), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                for (item in open.second) {
                    Column {
                        Text(item.title, color = p.text, fontSize = 14.sp)
                        Text(item.example, color = p.muted, fontSize = 13.sp, fontStyle = FontStyle.Italic)
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(text, color = LocalPalette.current.muted, fontSize = 12.sp)
    }
}

// ------------------------------------------------------------------ power card

/** A small speaker icon, with a slash across it while the microphone is muted. */
@Composable
private fun MuteIcon(muted: Boolean, tint: Color) {
    androidx.compose.foundation.Canvas(Modifier.size(16.dp)) {
        val w = size.width
        val body = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.12f, w * 0.38f); lineTo(w * 0.30f, w * 0.38f); lineTo(w * 0.50f, w * 0.20f)
            lineTo(w * 0.50f, w * 0.80f); lineTo(w * 0.30f, w * 0.62f); lineTo(w * 0.12f, w * 0.62f); close()
        }
        drawPath(body, tint)
        if (muted) {
            val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.09f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(tint, androidx.compose.ui.geometry.Offset(w * 0.64f, w * 0.38f), androidx.compose.ui.geometry.Offset(w * 0.92f, w * 0.62f), stroke.width, stroke.cap)
            drawLine(tint, androidx.compose.ui.geometry.Offset(w * 0.92f, w * 0.38f), androidx.compose.ui.geometry.Offset(w * 0.64f, w * 0.62f), stroke.width, stroke.cap)
        }
    }
}

/** Follow mode: while idle Jarvis keeps turning on the spot towards your face. Shown when the robot reports it (firmware build 81 and newer). */
@Composable
fun FollowCard(status: Status?, onFollow: (on: Boolean) -> Unit, onFace: () -> Unit, onEyes: (on: Boolean) -> Unit = {}) {
    val follow = status?.follow ?: return
    val eyes = status.eyes
    val p = LocalPalette.current
    JCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Follow me", fontWeight = FontWeight.SemiBold, color = p.text)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (follow) "On" else "Off", color = if (follow) p.accent else p.muted, fontSize = 13.sp)
                Switch(checked = follow, onCheckedChange = onFollow, colors = jSwitchColors())
            }
        }
        Text("Jarvis turns on the spot towards your face. Keep it on a flat table with room to turn.", color = p.muted, fontSize = 13.sp)
        if (eyes != null) {   // firmware build 94 and newer
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Eyes follow me", fontWeight = FontWeight.SemiBold, color = p.text)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (eyes) "On" else "Off", color = if (eyes) p.accent else p.muted, fontSize = 13.sp)
                    Switch(checked = eyes, onCheckedChange = onEyes, colors = jSwitchColors())
                }
            }
            Text("Only the eyes move; Jarvis stays where it is, unless Follow me is on. It takes a picture every second or so while idle.", color = p.muted, fontSize = 13.sp)
        }
        JButton(
            "Face me", Modifier.fillMaxWidth(),
            hint = "Look at you once: takes a picture, finds your face and turns in up to three short steps",
        ) { onFace() }
    }
}

/** Chat mode on the backend: on = the brain gets no tools, so it only talks (faster, about half the tokens). Shown only when the backend reports it. */
@Composable
fun ChatModeCard(on: Boolean?, feedback: Feedback?, onChange: (Boolean) -> Unit) {
    if (on == null) return
    val p = LocalPalette.current
    JCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Chat mode", fontWeight = FontWeight.SemiBold, color = p.text)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (on) "On" else "Off", color = if (on) p.accent else p.muted, fontSize = 13.sp)
                Switch(checked = on, onCheckedChange = onChange, colors = jSwitchColors())
            }
        }
        Text(
            "On: Jarvis only talks, without tools (no web search, camera, Home Assistant or robot settings through the brain), so answers come faster and use about half the tokens. " +
                "The time, lights, music, radio, the plane radar and the weather screen by voice still work. Off: normal, with all tools.",
            color = p.muted,
            fontSize = 13.sp,
        )
        feedback?.let { Text(it.text, color = if (it.ok) p.success else p.danger, fontSize = 13.sp) }
    }
}

/** Phone and watch battery: Jarvis says when the Galaxy Watch or Fold is almost empty (the backend reads them from Home Assistant). Shown only when the backend has it. */
@Composable
fun DevBatteryCard(s: DevBattery?, feedback: Feedback?, onChange: (Boolean) -> Unit) {
    if (s == null) return
    val p = LocalPalette.current
    JCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Phone and watch battery", fontWeight = FontWeight.SemiBold, color = p.text)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (s.enabled) "On" else "Off", color = if (s.enabled) p.accent else p.muted, fontSize = 13.sp)
                Switch(checked = s.enabled, onCheckedChange = onChange, colors = jSwitchColors())
            }
        }
        Text("On: when your Galaxy Watch or Fold is almost empty and not charging, Jarvis says so once (not at night). Off: no tracking, no alerts.", color = p.muted, fontSize = 13.sp)
        when {
            !s.haOk -> Text("Home Assistant does not answer.", color = p.muted, fontSize = 13.sp)
            s.devices.isEmpty() -> Text("No watch or Fold in Home Assistant yet: install the Home Assistant app on the phone and its Wear OS app on the watch.", color = p.muted, fontSize = 13.sp)
            else -> for (d in s.devices) {
                Text(
                    "${d.name}: ${d.level?.let { "$it%" } ?: "?"}${if (d.charging) " (charging)" else ""}",
                    color = if (d.level != null && d.level < s.low && !d.charging) p.danger else p.text,
                    fontSize = 13.sp,
                )
            }
        }
        feedback?.let { Text(it.text, color = if (it.ok) p.success else p.danger, fontSize = 13.sp) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PowerCard(
    status: Status?,
    feedback: Feedback?,
    sleepingNow: Boolean,
    onNap: (currentlyNapping: Boolean) -> Unit,
    onDeepSleep: (minutes: Int) -> Unit,
    musicPlaying: Boolean = false,
    onMute: (on: Boolean) -> Unit = {},
) {
    val p = LocalPalette.current
    var panelOpen by remember { mutableStateOf(false) }
    var hours by remember { mutableStateOf("1") }
    var minutes by remember { mutableStateOf("0") }
    var confirm by remember { mutableStateOf(false) }
    val total = sleepMinutes(hours.toIntOrNull() ?: 0, minutes.toIntOrNull() ?: 0)
    val napping = status?.napping == true

    JCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Power", fontWeight = FontWeight.SemiBold, color = p.text)
            Text(
                if (sleepingNow) "Going to sleep..." else "Status: " + (status?.let { statusName(it, musicPlaying) } ?: "--"),
                color = p.accent,
                fontSize = 13.sp,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            JButton(if (napping) "Wake up" else "Nap", Modifier.weight(1f), hint = "Nap = light standby: the screen goes off, Wi-Fi and the wake word stay on") { onNap(napping) }
            status?.muted?.let { muted ->   // firmware before build 61 reports nothing: no button
                JButton(
                    if (muted) "Unmute" else "Mute", Modifier.weight(1f), danger = muted,
                    hint = "Mute turns the microphone off until you unmute (or the robot restarts): Jarvis hears nothing. The speaker stays on, so timers and music still sound",
                    icon = { tint -> MuteIcon(muted, tint) },
                ) { onMute(!muted) }
            }
            JButton("Deep sleep…", Modifier.weight(1f), hint = "Wi-Fi and the wake word go off for the time you choose, or until the BOOT button") { panelOpen = !panelOpen }
        }
        if (panelOpen) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sleep for", color = p.muted, fontSize = 14.sp)
                NumberField(hours, { hours = it.take(2) }, "Hours")
                Text("hrs", color = p.muted, fontSize = 14.sp)
                NumberField(minutes, { minutes = it.take(2) }, "Minutes")
                Text("min", color = p.muted, fontSize = 14.sp)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for ((label, mins) in listOf("30 min" to 30, "1 hr" to 60, "2 hrs" to 120, "8 hrs" to 480, "Until BOOT button" to 0)) {
                    ChipButton(label) {
                        hours = (mins / 60).toString()
                        minutes = (mins % 60).toString()
                    }
                }
            }
            Text(
                "Wi-Fi and the wake word switch off, so the robot stops responding. Jarvis wakes " +
                    sleepText(total) + (if (total > 0) " or when you press the BOOT button" else "") +
                    ". 0 hrs 0 min = until the BOOT button.",
                color = p.muted,
                fontSize = 13.sp,
            )
            JButton("Go to deep sleep", Modifier.fillMaxWidth(), danger = true) { confirm = true }
        }
        feedback?.let { Text(it.text, color = if (it.ok) p.success else p.danger, fontSize = 13.sp) }
    }
    if (confirm) {
        ConfirmDialog(
            title = "Deep sleep",
            text = "Deep sleep ${sleepText(total)}? Wi-Fi turns off and the robot stops responding.",
            confirmLabel = "Sleep",
            danger = true,
            onConfirm = { confirm = false; panelOpen = false; onDeepSleep(total) },
            onDismiss = { confirm = false },
        )
    }
}

@Composable
private fun NumberField(value: String, onChange: (String) -> Unit, description: String) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter { it.isDigit() }) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.width(76.dp),
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 16.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
        placeholder = { Text(description, fontSize = 12.sp) },
    )
}

@Composable
private fun ChipButton(text: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, p.accent),
        modifier = Modifier.height(36.dp),
    ) { Text(text, color = p.accent, fontSize = 13.sp) }
}

// ------------------------------------------------------------------ volume card

/** The slider sends the value when the finger lifts; the speaker plays the lower of this and the night-mode limit. */
@Composable
fun VolumeCard(status: Status?, onSet: (Int) -> Unit) {
    val p = LocalPalette.current
    val requested = status?.volumeRequested ?: return
    val played = status.volume ?: requested
    val cap = status.volumeCap ?: 100
    var live by remember { mutableFloatStateOf(requested.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    if (!dragging && live.roundToInt() != requested) live = requested.toFloat()
    JCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Volume", fontWeight = FontWeight.SemiBold, color = p.text)
            Text("${if (dragging) live.roundToInt() else played}%", color = p.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = live,
            onValueChange = { dragging = true; live = it },
            onValueChangeFinished = { onSet(live.roundToInt()); dragging = false },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = p.accent,
                activeTrackColor = p.accent,
                inactiveTrackColor = p.border,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
        )
        Text(
            if (requested > cap) "Asked for $requested%, but night mode (quiet hours) limits it to $cap%." else "100% is full volume.",
            color = p.muted,
            fontSize = 13.sp,
        )
    }
}

// ------------------------------------------------------------------ voice server card

@Composable
fun ServerCard(
    status: Status?,
    feedback: Feedback?,
    backendPin: String,
    onSetServer: (String) -> Unit,
    onOpenBackend: (() -> Unit)? = null, // null: open the page in the browser; the tablet shows it right below instead (showOpen = false)
    showOpen: Boolean = true,
) {
    val p = LocalPalette.current
    val server = status?.server ?: return
    val own = status.serverCustom
    val hostPart = Regex("^[a-z]+://([^/]+)", RegexOption.IGNORE_CASE).find(server)?.groupValues?.get(1) ?: server
    var editing by remember { mutableStateOf(false) }
    var address by remember(hostPart, own) { mutableStateOf(if (own) hostPart.removeSuffix(":8003") else "") }
    var confirm by remember { mutableStateOf<String?>(null) }   // the value waiting for a yes
    val uri = LocalUriHandler.current

    JCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Voice server", fontWeight = FontWeight.SemiBold, color = p.text)
            Text(if (own) "Own server" else "Cloud (xiaozhi.me)", color = p.accent, fontSize = 13.sp)
        }
        Text(if (own) "Talking to $hostPart" else "Using the built-in default server.", color = p.muted, fontSize = 13.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            JButton("Own server…", Modifier.weight(1f), hint = "Use a voice server on your own network instead of the cloud") { editing = !editing }
            JButton("Use cloud", Modifier.weight(1f), hint = "Go back to the xiaozhi.me cloud server") { if (own) confirm = "default" }
        }
        if (own && status.panelUrl.isNotEmpty()) {
            if (showOpen) {
                JButton(if (onOpenBackend != null) "Open Jarvis backend" else "Open Jarvis backend ↗", Modifier.fillMaxWidth()) {
                    if (onOpenBackend != null) onOpenBackend() else uri.openUri(status.panelUrl)
                }
            }
            if (backendPin.isNotEmpty()) {
                Text("Backend PIN for other devices: $backendPin", color = p.muted, fontSize = 13.sp)
            }
        }
        if (editing) {
            OutlinedTextField(
                value = address,
                onValueChange = { address = it.trim() },
                singleLine = true,
                label = { Text("192.168.x.y or name.local") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Port 8003 is assumed; add :port to change it. Only addresses on your own network are accepted.", color = p.muted, fontSize = 13.sp)
            JButton("Save and restart Jarvis", Modifier.fillMaxWidth()) { if (address.isNotEmpty()) confirm = address }
        }
        feedback?.let { Text(it.text, color = if (it.ok) p.success else p.danger, fontSize = 13.sp) }
    }
    confirm?.let { value ->
        ConfirmDialog(
            title = "Change the voice server",
            text = if (value == "default") "Go back to the xiaozhi.me cloud? Jarvis restarts."
            else "Use your own server at $value? Jarvis restarts and talks to it.",
            confirmLabel = "Save",
            danger = false,
            onConfirm = { confirm = null; editing = false; onSetServer(value) },
            onDismiss = { confirm = null },
        )
    }
}

// ------------------------------------------------------------------ camera

/** The camera window: the last picture the robot took (it stays until the next one), when it was taken, or why there is none. */
@Composable
fun CameraPanel(
    state: MainUiState,
    onHide: (() -> Unit)? = null,
    onTake: (() -> Unit)? = null,
) {
    val p = LocalPalette.current
    JCard {
        if (onTake != null) {
            JButton(if (state.photoBusy) "Taking photo..." else if (state.photo == null) "Take a picture" else "Take another", Modifier.fillMaxWidth(), onClick = onTake)
        }
        val photo = state.photo
        var fullScreen by rememberSaveable { mutableStateOf(false) }
        if (photo != null) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Image(
                    bitmap = photo,
                    contentDescription = tr("Photo from Jarvis's camera"),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).border(1.dp, p.border, RoundedCornerShape(10.dp))
                        .clickable(onClickLabel = tr("Show full screen"), role = Role.Image) { fullScreen = true },
                )
            }
            state.photoTime?.let { Text("Taken at $it. Tap the picture for full screen, Camera for a new one.", color = p.muted, fontSize = 13.sp) }
            if (fullScreen) PhotoFullScreen(photo, state.photoBytes) { fullScreen = false }
        } else if (state.photoBusy) {
            Text("Taking a picture...", color = p.muted, fontSize = 13.sp)
        }
        state.photoError?.let { Text("No picture: $it", color = p.danger, fontSize = 13.sp) }
        if (onHide != null) TextButton(onClick = onHide) { Text("Hide picture", color = p.muted) }
    }
}

/** The picture on its own, filling the screen on black: pinch to zoom (up to 5x), drag to move around, double-tap to zoom in or back out.
 *  The ✕ at the top right (or the phone's Back) returns to the app. With the picture's bytes, Share (Android's share sheet: mail, WhatsApp, ...) and
 *  Download (into the phone's Pictures/Jarvis folder) are at the bottom. */
@Composable
fun PhotoFullScreen(photo: ImageBitmap, bytes: ByteArray? = null, onClose: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        PhotoFullScreenContent(
            photo, onClose,
            onShare = bytes?.let { b -> { PhotoShare.share(context, b) } },
            onDownload = bytes?.let { b -> { PhotoShare.download(context, b) } },
        )
    }
}

/** What the full-screen window shows (separate from the Dialog so a screenshot test can draw it). */
@Composable
fun PhotoFullScreenContent(photo: ImageBitmap, onClose: () -> Unit, onShare: (() -> Unit)? = null, onDownload: (() -> Unit)? = null) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var area by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    // keep the zoomed picture over the screen: it may move at most half of the extra size each way
    fun bounded(o: androidx.compose.ui.geometry.Offset, s: Float): androidx.compose.ui.geometry.Offset {
        val maxX = area.width * (s - 1f) / 2f
        val maxY = area.height * (s - 1f) / 2f
        return androidx.compose.ui.geometry.Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { area = it }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { tap ->
                    if (scale > 1.05f) {
                        scale = 1f
                        offset = androidx.compose.ui.geometry.Offset.Zero
                    } else {   // zoom 2.5x on the spot that was tapped
                        val s = 2.5f
                        val centre = androidx.compose.ui.geometry.Offset(area.width / 2f, area.height / 2f)
                        offset = bounded((centre - tap) * (s - 1f), s)
                        scale = s
                    }
                })
            }
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val s = (scale * zoom).coerceIn(1f, 5f)
                    val centre = androidx.compose.ui.geometry.Offset(area.width / 2f, area.height / 2f)
                    // zoom around the fingers: the point under them stays put
                    val o = (offset + centre - centroid) * (s / scale) - centre + centroid + pan
                    scale = s
                    offset = if (s == 1f) androidx.compose.ui.geometry.Offset.Zero else bounded(o, s)
                }
            },
    ) {
        androidx.compose.foundation.Image(
            bitmap = photo,
            contentDescription = tr("Photo from Jarvis's camera, full screen"),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            },
        )
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp)
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                .clickable(onClickLabel = tr("Close"), role = Role.Button, onClick = onClose)
                .semantics { contentDescription = tr("Close full screen") },
            contentAlignment = Alignment.Center,
        ) {
            Text("✕", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        }
        if (onShare != null || onDownload != null) {
            Row(
                Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                for ((label, hint, action) in listOf(Triple("Share", "Share this picture", onShare), Triple("Download", "Save this picture on the phone", onDownload))) {
                    if (action == null) continue
                    Box(
                        Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                            .clickable(onClickLabel = tr(hint), role = Role.Button, onClick = action)
                            .semantics { contentDescription = tr(hint) }
                            .padding(horizontal = 26.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(tr(label), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ music

/** The backend's music player: what is playing (a short clip of a song, chosen by voice) and Stop / Next. Shown while the module is on. */
@Composable
fun MusicCard(music: MusicStatus, onStop: () -> Unit, onNext: () -> Unit) {
    val p = LocalPalette.current
    JCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Music", fontWeight = FontWeight.SemiBold, color = p.text)
            Text("${music.tracks} songs", color = p.muted, fontSize = 13.sp)
        }
        val playing = !music.title.isNullOrEmpty()
        Text(
            if (playing) "Playing: ${music.title}" + (music.artist?.takeIf { it.isNotEmpty() }?.let { " - $it" } ?: "")
            else "Nothing playing. Say: Jarvis, play something random.",
            color = if (playing) p.accent else p.muted,
            fontSize = 14.sp,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            JButton("Stop", Modifier.weight(1f), danger = true, hint = "Stops the song, radio station or podcast now", onClick = onStop)
            JButton("Next song", Modifier.weight(1f), hint = "Plays another song from the music folder", onClick = onNext)
        }
    }
}

// ------------------------------------------------------------------ remote control

@Composable
fun RemotePanel(
    stick: Stick,
    power: Int,
    onStick: (Stick) -> Unit,
    onRelease: () -> Unit,
    onPower: (Int) -> Unit,
    liveOn: Boolean = false,
    liveImage: ImageBitmap? = null,
    liveNote: String? = null,
    onToggleLive: () -> Unit = {},
    onStopLive: () -> Unit = {},
) {
    val p = LocalPalette.current
    // Keep the screen awake while the pad is open, so the phone doesn't lock mid-drive; closing the pad also ends the live view.
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false; onStopLive() }
    }
    JCard {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (liveImage != null) {
                androidx.compose.foundation.Image(
                    bitmap = liveImage,
                    contentDescription = tr("Live view from Jarvis's camera"),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp)).border(1.dp, p.border, RoundedCornerShape(10.dp)),
                )
            }
            Text(
                "Drag the knob to steer 360° (forward/back/spin on the spot), let go to stop.",
                color = p.muted,
                fontSize = 13.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Joystick(stick, onStick, onRelease, accent = p.accent, ink = p.text, modifier = Modifier.widthIn(max = 300.dp).fillMaxWidth())
            WheelReadout(stick, power, p.muted)
            val tickSpeed = rememberTick()
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).border(1.dp, p.border, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("${tr("Speed:")} $power%", color = p.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.widthIn(min = 96.dp))
                Slider(
                    value = power.toFloat(),
                    onValueChange = { v -> val next = drivePowerOf(v); if (next != power) { tickSpeed(); onPower(next) } },
                    valueRange = 10f..100f,
                    modifier = Modifier.weight(1f).semantics { contentDescription = tr("Speed") },
                    colors = SliderDefaults.colors(
                        thumbColor = p.accent,
                        activeTrackColor = p.accent,
                        inactiveTrackColor = p.border,
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent,
                    ),
                )
            }
            JButton(
                if (liveOn) "Stop live view" else "Live view", Modifier.fillMaxWidth(), onClick = onToggleLive,
                hint = "Shows what the robot sees while you drive: a new picture about once a second, only while this screen is open (stops after 3 minutes)",
            )
            liveNote?.let { Text(it, color = p.danger, fontSize = 13.sp) }
        }
    }
}

// ------------------------------------------------------------------ one setting

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingCard(def: SettingDef, feedback: Feedback?, onSave: (String) -> Unit) {
    val p = LocalPalette.current
    var live by remember(def.value) { mutableFloatStateOf(def.value.toFloatOrNull() ?: def.min.toFloat()) }
    val shown = when (def.kind) {
        Kind.INT, Kind.HUNDREDTHS -> def.copy(value = sliderValueText(def, live))
        else -> def
    }
    val tick = rememberTick()
    JCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(labelFor(def.key), color = p.text, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text(fmtValue(shown), color = p.accent, fontWeight = FontWeight.SemiBold)
        }
        when (def.kind) {
            Kind.INT, Kind.HUNDREDTHS -> {
                val span = (def.max - def.min).coerceAtLeast(def.step)
                val steps = ((span / def.step).roundToInt() - 1).coerceAtLeast(0)
                Slider(
                    value = live.coerceIn(def.min.toFloat(), def.max.toFloat()),
                    onValueChange = { v ->
                        val before = sliderValueText(def, live)
                        live = v
                        if (sliderValueText(def, v) != before) tick()   // a small tick at every step, like a detent
                    },
                    onValueChangeFinished = { onSave(sliderValueText(def, live)) },
                    valueRange = def.min.toFloat()..def.max.toFloat(),
                    steps = steps,
                    modifier = Modifier.semantics { contentDescription = tr(labelFor(def.key)) },
                    colors = SliderDefaults.colors(
                        thumbColor = p.accent,
                        activeTrackColor = p.accent,
                        inactiveTrackColor = p.border,
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent,
                    ),
                )
            }
            Kind.BOOL -> Switch(
                checked = def.value == "1",
                onCheckedChange = { tick(); onSave(if (it) "1" else "0") },
                modifier = Modifier.semantics { contentDescription = tr(labelFor(def.key)) },
                colors = jSwitchColors(),
            )
            Kind.ENUM -> EnumPicker(def.value, def.options, onSave)
            Kind.TIME -> TimeRow(def.value, onSave)
            Kind.TEXT -> TextRow(def, onSave)
        }
        Text(def.help, color = p.muted, fontSize = 13.sp)
        feedback?.let { Text(it.text, color = if (it.ok) p.success else p.danger, fontSize = 13.sp) }
    }
}

private fun sliderValueText(def: SettingDef, v: Float): String =
    if (def.kind == Kind.HUNDREDTHS) "%.2f".format(Locale.US, v) else v.roundToInt().toString()

@Composable
private fun EnumPicker(current: String, options: List<String>, onSave: (String) -> Unit) {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { open = true },
            modifier = Modifier.fillMaxWidth().height(46.dp),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, p.border),
        ) {
            Text(current, color = p.text, modifier = Modifier.weight(1f))
            Text("▼", color = p.muted, fontSize = 12.sp)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (option in options) {
                DropdownMenuItem(text = { Text(option) }, onClick = {
                    open = false
                    if (option != current) onSave(option)
                })
            }
        }
    }
}

@Composable
private fun TimeRow(value: String, onSave: (String) -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val off = value.isEmpty()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = {
                val parts = value.split(':')
                val h = parts.getOrNull(0)?.toIntOrNull() ?: 22
                val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
                TimePickerDialog(context, { _, hh, mm -> onSave("%02d:%02d".format(Locale.US, hh, mm)) }, h, m, true).show()
            },
            enabled = !off,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, p.border),
            modifier = Modifier.weight(1f).height(46.dp),
        ) { Text(if (off) "--:--" else value, color = if (off) p.muted else p.text) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = off, onCheckedChange = { checked -> onSave(if (checked) "off" else "22:00") })
            Text("Off", color = p.muted)
        }
    }
}

@Composable
private fun TextRow(def: SettingDef, onSave: (String) -> Unit) {
    val focus = LocalFocusManager.current
    var text by remember(def.value) { mutableStateOf(def.value) }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it.take(def.maxLength) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().onFocusChanged { if (!it.isFocused && text.trim() != def.value) onSave(text.trim()) },
        placeholder = { Text(if (def.key == "weather_city") "e.g. Amsterdam (leave empty for off)" else "(leave empty for off)") },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
    )
}

// ------------------------------------------------------------------ theme switch

@Composable
fun ThemeSwitch(
    modifier: Modifier = Modifier,
    palette: AppPalette? = null,
    compact: Boolean = false, // narrower spacing, for the tablet menu
    onPalette: (AppPalette) -> Unit = {},
    onChange: (ThemeMode) -> Unit,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(if (compact) 22.dp else 50.dp)
    val tick = rememberTick()
    val dots: @Composable () -> Unit = {
        if (palette != null) for (option in AppPalette.entries) PaletteDot(option, selected = option == palette) { onPalette(option) }
    }
    val dayNight: @Composable () -> Unit = {
        Text("Dark", color = p.muted, fontSize = 12.sp, maxLines = 1, softWrap = false)
        Switch(
            checked = !p.isDark,
            onCheckedChange = { tick(); onChange(if (it) ThemeMode.LIGHT else ThemeMode.DARK) },
            modifier = Modifier.semantics { contentDescription = tr("Light mode") },
            colors = jSwitchColors(),
        )
        Text("Light", color = p.muted, fontSize = 12.sp, maxLines = 1, softWrap = false)
    }
    val frame = modifier.clip(shape).background(p.card).border(1.dp, p.border, shape).padding(horizontal = if (compact) 10.dp else 12.dp, vertical = 4.dp)
    if (compact) {   // the menu is narrow: the colour dots on one row, dark / light under them
        Column(frame, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (palette != null) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { dots() }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { dayNight() }
        }
    } else {
        Row(frame, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            dots()
            if (palette != null) Spacer(Modifier.width(2.dp))
            dayNight()
        }
    }
}

/** A small English | Dutch switch. It only changes what the app shows: nothing the robot or the backend uses (settings, values, the spoken language) is touched. */
@Composable
fun LangSwitch(modifier: Modifier = Modifier, compact: Boolean = false) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(50)
    val tick = rememberTick()
    Row(
        modifier = modifier.clip(shape).background(p.card).border(1.dp, p.border, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (l in Lang.entries) {
            val on = I18n.lang == l
            val name = if (l == Lang.EN) "English" else "Nederlands"
            Box(
                modifier = Modifier
                    .background(if (on) p.accent.copy(alpha = 0.18f) else androidx.compose.ui.graphics.Color.Transparent)
                    .semantics { this.selected = on; role = Role.RadioButton; contentDescription = name }
                    .clickable { tick(); I18n.choose(l) }
                    .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) { Text(l.code.uppercase(), color = if (on) p.accent else p.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
        }
    }
}

/** A small round swatch of a colour theme (its dark accent, ringed when it is the chosen one). */
@Composable
fun PaletteDot(option: AppPalette, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val accent = paletteFor(option, true).accent
    val tick = rememberTick()
    val chosen = selected
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .border(if (selected) 2.dp else 1.dp, if (selected) p.text else p.border, CircleShape)
            .padding(4.dp)
            .clip(CircleShape)
            .background(accent)
            .semantics { contentDescription = tr("Colour theme ${option.label}"); this.selected = chosen }
            .clickable(role = Role.RadioButton, onClickLabel = tr("Use the ${option.label} colours")) { tick(); onClick() },
    )
}
