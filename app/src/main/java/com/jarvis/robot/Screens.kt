package com.jarvis.robot

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/** Everything the main screen shows, as plain data (so it can be drawn without a ViewModel). */
data class MainUiState(
    val host: String = "",
    val online: Boolean = false,
    val everConnected: Boolean = false,
    val status: Status? = null,
    val pingText: String = "-- ms",
    val settings: List<SettingDef> = emptyList(),
    val settingsError: String? = null,
    val feedback: Map<String, Feedback> = emptyMap(),
    val stick: Stick = Stick(),
    val drivePower: Int = 100,
    val powerFeedback: Feedback? = null,
    val sleepingNow: Boolean = false,
    val serverFeedback: Feedback? = null,
    val backendPin: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val photo: ImageBitmap? = null,
    val photoTime: String? = null,
    val photoBytes: ByteArray? = null,   // the picture as the robot sent it (JPEG), for Share and Download
    val photoBusy: Boolean = false,
    val photoError: String? = null,
    val netRate: NetRate? = null,
    val refreshing: Boolean = false,
    val liveOn: Boolean = false,
    val liveImage: ImageBitmap? = null,
    val liveNote: String? = null,
    val palette: AppPalette = AppPalette.CLASSIC,
    val haOk: Boolean = false,
    val music: MusicStatus? = null,
    val brain: BrainSwitches? = null,      // Jarvis v2's Brain tab: the backend's switches
    val brainFeedback: Feedback? = null,
    val chatMode: Boolean? = null,         // the backend's chat mode (no tools for the brain); null = no card
    val chatFeedback: Feedback? = null,
    val devBattery: DevBattery? = null,    // the backend's phone and watch battery tracking; null = no card
    val devBatteryFeedback: Feedback? = null,
)

/** What the main screen can ask for; the ViewModel implements these, tests and previews pass no-ops. */
class MainActions(
    val onChangeAddress: () -> Unit = {},
    val onNap: (currentlyNapping: Boolean) -> Unit = {},
    val onMute: (on: Boolean) -> Unit = {},
    val onFollow: (on: Boolean) -> Unit = {},
    val onEyes: (on: Boolean) -> Unit = {},
    val onFaceMe: () -> Unit = {},
    val onDeepSleep: (minutes: Int) -> Unit = {},
    val onStick: (Stick) -> Unit = {},
    val onDrivePower: (Int) -> Unit = {},
    val onReleaseAll: () -> Unit = {},
    val onSave: (key: String, value: String) -> Unit = { _, _ -> },
    val onReset: ((Boolean) -> Unit) -> Unit = {},
    val onTheme: (ThemeMode) -> Unit = {},
    val onPalette: (AppPalette) -> Unit = {},
    val onPhoto: () -> Unit = {},
    val onToggleLive: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onStopLive: () -> Unit = {},
    val onMusicStop: () -> Unit = {},
    val onMusicNext: () -> Unit = {},
    val onSetVolume: (Int) -> Unit = {},
    val onSetServer: (String) -> Unit = {},
    val onBrainLoad: () -> Unit = {},                              // Jarvis v2: ask the backend for its switches
    val onBrainSet: (which: String, on: Boolean) -> Unit = { _, _ -> },   // Jarvis v2: greeter | voiceprint | smartturn on or off
    val onPanel: (path: String, body: org.json.JSONObject?, done: (org.json.JSONObject?) -> Unit) -> Unit = { _, _, done -> done(null) },   // Jarvis v2's backend pages
    val onChatMode: (on: Boolean) -> Unit = {},                    // the backend's chat mode on or off
    val onDevBattery: (on: Boolean) -> Unit = {},                  // phone and watch battery alerts on or off
)

@Composable
fun MainScreen(vm: RobotViewModel, onChangeAddress: () -> Unit) {
    val state = MainUiState(
        host = vm.host,
        online = vm.online,
        everConnected = vm.everConnected,
        status = vm.status,
        pingText = vm.pingText,
        settings = vm.settings,
        settingsError = vm.settingsError,
        feedback = vm.feedback,
        stick = vm.stick,
        drivePower = vm.drivePower,
        powerFeedback = vm.powerFeedback,
        sleepingNow = vm.sleepingNow,
        serverFeedback = vm.serverFeedback,
        backendPin = vm.backendPin,
        themeMode = vm.themeMode,
        photo = vm.photo,
        photoTime = vm.photoTime,
        photoBytes = vm.photoBytes,
        photoBusy = vm.photoBusy,
        photoError = vm.photoError,
        netRate = vm.netRate,
        refreshing = vm.refreshing,
        liveOn = vm.liveOn,
        liveImage = vm.liveImage,
        liveNote = vm.liveNote,
        haOk = vm.haOk,
        music = vm.music,
        palette = vm.palette,
        brain = vm.brain,
        brainFeedback = vm.brainFeedback,
        chatMode = vm.chatMode,
        chatFeedback = vm.chatFeedback,
        devBattery = vm.devBattery,
        devBatteryFeedback = vm.devBatteryFeedback,
    )
    val actions = remember(vm) {
        MainActions(
            onChangeAddress = onChangeAddress,
            onNap = vm::nap,
            onMute = vm::setMuted,
            onFollow = vm::setFollow,
            onEyes = vm::setEyes,
            onFaceMe = vm::faceMe,
            onDeepSleep = vm::deepSleep,
            onStick = vm::steer,
            onDrivePower = vm::chooseDrivePower,
            onReleaseAll = vm::releaseAll,
            onSave = vm::save,
            onReset = vm::resetAll,
            onTheme = vm::setTheme,
            onPalette = vm::choosePalette,
            onPhoto = vm::takePhoto,
            onToggleLive = vm::toggleLive,
            onRefresh = vm::refresh,
            onStopLive = vm::stopLive,
            onMusicStop = vm::musicStop,
            onMusicNext = vm::musicNext,
            onSetVolume = vm::setVolume,
            onSetServer = vm::setServer,
            onBrainLoad = vm::loadBrain,
            onBrainSet = vm::setBrain,
            onPanel = vm::panel,
            onChatMode = vm::setChatMode,
            onDevBattery = vm::setDevBattery,
        )
    }
    // Jarvis v2 (build type "v2"): the same state and actions, the new layout (V2App.kt); the other builds keep the classic screen.
    if (BuildConfig.UI_V2) V2App(state, actions) else MainContent(state, actions)
}

/** Width from which the screen is laid out as a tablet (the Fold's inner screen); below it the single column of the phone. */
const val TABLET_MIN_DP = 600

/** Picks the layout from the window's width, so folding or unfolding the phone switches it live. */
@Composable
fun MainContent(
    state: MainUiState,
    actions: MainActions,
    initialShowVoice: Boolean = false,
    initialShowRemote: Boolean = false,
    initialOpenGroups: Set<String> = emptySet(),
    initialScrollPx: Int = 0,
    initialSection: String = SECTION_OVERVIEW,
    initialShowCamera: Boolean = false,
) {
    RefreshBox(state.refreshing, actions.onRefresh) {
        if (LocalConfiguration.current.screenWidthDp >= TABLET_MIN_DP) {
            TabletContent(state, actions, initialSection)
        } else {
            PhoneContent(state, actions, initialShowVoice, initialShowRemote, initialOpenGroups, initialScrollPx, initialShowCamera)
        }
    }
}

/** Android's pull down to refresh: pulling down at the top of a page asks the robot again at once (the spinner shows below the status bar, in the app's colours). */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun RefreshBox(refreshing: Boolean, onRefresh: () -> Unit, content: @Composable () -> Unit) {
    val p = LocalPalette.current
    val pull = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
        state = pull,
        indicator = {
            androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator(
                state = pull,
                isRefreshing = refreshing,
                containerColor = p.card,
                color = p.accent,
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding(),
            )
        },
    ) { content() }
}

@Composable
fun PhoneContent(
    state: MainUiState,
    actions: MainActions,
    initialShowVoice: Boolean = false,
    initialShowRemote: Boolean = false,
    initialOpenGroups: Set<String> = emptySet(),
    initialScrollPx: Int = 0,
    initialShowCamera: Boolean = false,
) {
    val p = LocalPalette.current
    var showVoice by rememberSaveable { mutableStateOf(initialShowVoice) }
    var showRemote by rememberSaveable { mutableStateOf(initialShowRemote) }
    val openGroups = remember { mutableStateMapOf<String, Boolean>().apply { initialOpenGroups.forEach { put(it, true) } } }
    var confirmReset by remember { mutableStateOf(false) }
    var resetNote by remember { mutableStateOf<Feedback?>(null) }
    var showBackend by rememberSaveable { mutableStateOf(false) }
    var showCamera by rememberSaveable { mutableStateOf(initialShowCamera) }
    val status = state.status

    Box(Modifier.fillMaxSize()) {
        ThemeBackdrop()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState(initialScrollPx))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // ---- header
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(if (state.online) p.success else p.danger))
                Column(Modifier.weight(1f)) {
                    PageTabs(advancedSelected = false, advancedVisible = hasPanel(status), onSettings = {}, onAdvanced = { showBackend = true })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val ssid = status?.ssid.orEmpty()
                        val ip = status?.ip.orEmpty().ifEmpty { state.host }
                        Text(
                            if (state.online) (if (ssid.isNotEmpty()) "$ssid · $ip" else ip) else "Could not reach Jarvis",
                            color = p.muted,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = actions.onChangeAddress) { Text("Address", color = p.accent) }
                    }
                }
            }

            // On a theme with a photo the table sits on a card, so the small text stays readable.
            val musicPlaying = !state.music?.title.isNullOrEmpty()
            if (p.photo != null) JCard { InfoTable(status, state.pingText, musicPlaying, state.netRate) } else InfoTable(status, state.pingText, musicPlaying, state.netRate)

            if (!state.online) {
                JCard {
                    Text(
                        if (state.everConnected) "Lost the connection to Jarvis. It may be napping off WiFi, asleep, or out of range."
                        else "No answer from ${state.host}. Check the address and that this phone is on the robot's WiFi.",
                        color = p.muted,
                        fontSize = 13.sp,
                    )
                    JButton("Change address", Modifier.fillMaxWidth(), hint = "Connect to another robot", onClick = actions.onChangeAddress)
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                JButton(if (showVoice) "Hide commands" else "Voice commands", Modifier.weight(1f)) {
                    showVoice = !showVoice
                }
                JButton(if (showRemote) "Hide remote" else "Remote control", Modifier.weight(1f)) {
                    showRemote = !showRemote
                    if (!showRemote) actions.onReleaseAll()
                }
            }
            JButton(if (state.photoBusy) "Taking photo..." else "Camera", Modifier.fillMaxWidth()) {
                showCamera = true
                actions.onPhoto()
            }
            if (showCamera) CameraPanel(state, onHide = { showCamera = false })
            if (state.music?.enabled == true) MusicCard(state.music, actions.onMusicStop, actions.onMusicNext)
            VolumeCard(status, actions.onSetVolume)
            if (showVoice) VoiceCommandsPanel(haOk = state.haOk, musicOn = state.music?.enabled == true)

            FollowCard(status, actions.onFollow, actions.onFaceMe, actions.onEyes)
            ChatModeCard(state.chatMode, state.chatFeedback, actions.onChatMode)
            DevBatteryCard(state.devBattery, state.devBatteryFeedback, actions.onDevBattery)

            PowerCard(
                status = status,
                feedback = state.powerFeedback,
                sleepingNow = state.sleepingNow,
                onNap = actions.onNap,
                onMute = actions.onMute,
                onDeepSleep = actions.onDeepSleep,
                musicPlaying = musicPlaying,
            )

            if (showRemote) RemotePanel(state.stick, state.drivePower, actions.onStick, actions.onReleaseAll, actions.onDrivePower, state.liveOn, state.liveImage, state.liveNote, actions.onToggleLive, actions.onStopLive)

            // ---- settings
            if (state.settings.isEmpty()) {
                Text(
                    state.settingsError ?: if (state.online) "Loading settings..." else "",
                    color = p.muted,
                )
            }
            for ((group, defs) in groupSettings(state.settings)) {
                if (group.collapsible) {
                    val open = openGroups[group.title] == true
                    GroupToggle(group.title, open) { openGroups[group.title] = !open }
                    if (open) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (def in defs) SettingCard(def, state.feedback[def.key]) { v -> actions.onSave(def.key, v) }
                        }
                    }
                } else {
                    SectionTitle(group.title)
                    for (def in defs) SettingCard(def, state.feedback[def.key]) { v -> actions.onSave(def.key, v) }
                }
            }

            Spacer(Modifier.height(8.dp))
            JButton("Reset all to defaults", Modifier.fillMaxWidth(), danger = true, hint = "Sets every robot setting back to its default") { confirmReset = true }
            resetNote?.let { Text(it.text, color = if (it.ok) p.success else p.danger, fontSize = 13.sp) }
            Text(
                "Changes apply and save right away. On your home network only.",
                color = p.muted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            Spacer(Modifier.height(104.dp))
        }

        LangSwitch(modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 14.dp, bottom = 62.dp))
        ThemeSwitch(
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(14.dp),
            palette = state.palette,
            onPalette = actions.onPalette,
            onChange = actions.onTheme,
        )
        AppVersionLabel(Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(start = 16.dp, bottom = 26.dp), state.status?.revision ?: 0)

        // The backend page opens over this screen (back returns here, the scroll position is kept).
        if (showBackend) BackendScreen(state) { showBackend = false }
    }

    if (confirmReset) {
        ConfirmDialog(
            title = "Reset all settings?",
            text = "Every setting goes back to its default. This cannot be undone.",
            confirmLabel = "Reset",
            danger = true,
            onConfirm = {
                confirmReset = false
                actions.onReset { ok ->
                    resetNote = Feedback(ok, if (ok) "All settings reset to defaults." else "Could not reset the settings.")
                }
            },
            onDismiss = { confirmReset = false },
        )
    }
}

@Composable
fun ConnectScreen(vm: RobotViewModel, canCancel: Boolean, onDone: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf(vm.host) }
    var checking by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var scanNote by remember { mutableStateOf<String?>(null) }
    val found = remember { mutableStateListOf<String>() }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        ThemeBackdrop()
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp) // on the unfolded screen the form stays a readable width in the middle
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(24.dp))
            Text("Connect to Jarvis", color = p.text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "Enter the robot's IP address (shown on its screen status and by !status over USB), " +
                    "or scan your WiFi network for it. This phone must be on the same WiFi as the robot.",
                color = p.muted,
                fontSize = 14.sp,
            )
            OutlinedTextField(
                value = text,
                onValueChange = { text = it; error = null },
                label = { Text("Robot address") },
                placeholder = { Text("192.168.1.50") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                JButton(if (checking) "Checking..." else "Connect", Modifier.weight(1f)) {
                    val clean = normalizeHost(text)
                    if (clean.isEmpty() || checking) return@JButton
                    if (!NetworkUtil.isHomeAddress(clean)) {
                        error = "Only addresses on your own network are accepted (192.168.x.x, 10.x.x.x, 172.16-31.x.x, a .local name, or Tailscale 100.x.x.x)."
                        return@JButton
                    }
                    checking = true
                    scope.launch {
                        val ok = vm.probe(clean)
                        checking = false
                        if (ok) {
                            vm.connectTo(clean)
                            onDone()
                        } else {
                            error = "No Jarvis answered at $clean. Check the address and the WiFi."
                        }
                    }
                }
                JButton(if (scanning) "Scanning..." else "Scan network", Modifier.weight(1f), hint = "Looks for the robot on your Wi-Fi") {
                    if (scanning) return@JButton
                    if (BuildConfig.DEMO) {   // the demo pretends to find its robot (no network is used)
                        scanning = true
                        scanNote = null
                        found.clear()
                        scope.launch { kotlinx.coroutines.delay(1400); found.add("192.168.1.50"); scanning = false }
                        return@JButton
                    }
                    val prefix = NetworkUtil.subnetPrefix(context)
                    if (prefix == null) {
                        scanNote = "This phone isn't on a WiFi network."
                        return@JButton
                    }
                    scanning = true
                    scanNote = null
                    found.clear()
                    scope.launch {
                        val hits = NetworkUtil.scanForRobots(prefix) { host -> found.add(host) }
                        scanning = false
                        scanNote = if (hits.isEmpty()) "No robot found on ${prefix}x." else null
                    }
                }
            }
            error?.let {
                Text(it, color = p.danger, fontSize = 13.sp)
                TextButton(onClick = {
                    val clean = normalizeHost(text)
                    if (clean.isNotEmpty()) {
                        vm.connectTo(clean)
                        onDone()
                    }
                }) { Text("Use this address anyway", color = p.accent) }
            }
            scanNote?.let { Text(it, color = p.muted, fontSize = 13.sp) }
            for (host in found) {
                JCard(Modifier.clickable { text = host; error = null }) {
                    Text(host, color = p.text, fontWeight = FontWeight.Medium)
                    Text("Found a Jarvis here — tap to use it", color = p.muted, fontSize = 13.sp)
                }
            }
            if (canCancel) {
                TextButton(onClick = onDone) { Text("Cancel", color = p.muted) }
            }
        }
    }
}
