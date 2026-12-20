package com.jarvis.robot

import org.json.JSONArray
import org.json.JSONObject

/** One poll of GET /api/status. Optional fields are null when an older firmware doesn't send them. */
data class Status(
    val boardName: String = "",
    val revision: Int = 0,
    val cameraDetected: Boolean = false,
    val cameraSensor: String = "",
    val mac: String = "",
    val ssid: String = "",
    val ip: String = "",
    val power: String = "",
    val state: Int = 0,
    val napping: Boolean = false,
    val music: Boolean? = null,   // /api/status "music" (firmware 109+): true only while the audio is music, a station or a podcast
    val uptimeS: Long = 0,
    val cpuLoad: Int? = null,
    val cpuMhz: Int? = null,
    val fps: Int? = null,
    val ramFreeKb: Int = 0,
    val ramTotalKb: Int = 0,
    val psramFreeKb: Int = 0,
    val heapLargestKb: Int? = null,
    val rssi: Int? = null,
    val audioInHz: Int = 0,
    val audioOutHz: Int = 0,
    // volume card (null on firmware without /api/volume)
    val volume: Int? = null,
    val volumeRequested: Int? = null,
    val volumeCap: Int? = null,
    // voice server card (null on firmware without /api/server)
    val server: String? = null,
    val serverCustom: Boolean = false,
    val panelUrl: String = "",
    // the chip's own temperature sensor (firmware build 55 and newer; null before)
    val chipTempC: Double? = null,
    // microphone muted (firmware build 61 and newer; null before: no Mute button)
    val muted: Boolean? = null,
    // follow mode on (firmware build 81 and newer; null before: no Follow me card)
    val follow: Boolean? = null,
    // the eyes follow your face, Jarvis stays where it is (firmware build 94 and newer; null before: no Eyes switch)
    val eyes: Boolean? = null,
)

/** The robot's Wi-Fi traffic in kilobytes (1000 bytes) per second (Tx = sent, Rx = received), worked out from two readings of its counters (/api/net). */
data class NetRate(val txKbs: Double, val rxKbs: Double)

/** One reading of the robot's traffic counters (GET /api/net). */
data class NetCounters(val txBytes: Long, val rxBytes: Long, val tMs: Long)

/** The rate between two readings; null when there is no earlier one, the robot restarted in between (counters went back) or no time passed. */
fun netRate(prev: NetCounters?, now: NetCounters): NetRate? {
    if (prev == null || now.tMs <= prev.tMs || now.txBytes < prev.txBytes || now.rxBytes < prev.rxBytes) return null
    val s = (now.tMs - prev.tMs) / 1000.0
    return NetRate((now.txBytes - prev.txBytes) / s / 1000.0, (now.rxBytes - prev.rxBytes) / s / 1000.0)
}

enum class Kind { INT, BOOL, HUNDREDTHS, TIME, ENUM, TEXT }

/**
 * One entry of GET /api/settings. [value] is always a string so the UI has one representation:
 * numbers as text, bool as "1"/"0", time as "HH:MM" or "" (= off), enum/text as is.
 */
data class SettingDef(
    val key: String,
    val kind: Kind,
    val help: String,
    val min: Double,
    val max: Double,
    val step: Double,
    val value: String,
    val options: List<String>,
    val maxLength: Int,
)

data class SaveResult(val ok: Boolean, val message: String, val updated: SettingDef?)

data class PowerResult(val ok: Boolean, val message: String)

data class VolumeResult(val ok: Boolean, val volume: Int, val requested: Int, val cap: Int)

fun parseStatus(o: JSONObject): Status {
    fun intOrNull(k: String): Int? = if (o.has(k) && !o.isNull(k)) o.optInt(k) else null
    return Status(
        boardName = o.optString("board_name", o.optString("board", "").substringBefore('/')),
        revision = o.optInt("revision", 0),
        cameraDetected = o.optBoolean("camera_detected", false),
        cameraSensor = o.optString("camera_sensor", ""),
        mac = o.optString("mac", ""),
        ssid = o.optString("ssid", ""),
        ip = o.optString("ip", ""),
        power = o.optString("power", ""),
        state = o.optInt("state", 0),
        napping = o.optBoolean("napping", false),
        music = if (o.has("music")) o.optBoolean("music") else null,
        uptimeS = o.optLong("uptime_s", 0),
        cpuLoad = intOrNull("cpu_load"),
        cpuMhz = intOrNull("cpu_mhz"),
        fps = intOrNull("fps"),
        ramFreeKb = o.optInt("ram_free_kb", 0),
        ramTotalKb = o.optInt("ram_total_kb", 0),
        psramFreeKb = o.optInt("psram_free_kb", 0),
        heapLargestKb = intOrNull("heap_largest_kb"),
        rssi = intOrNull("rssi"),
        audioInHz = o.optInt("audio_in_hz", 0),
        audioOutHz = o.optInt("audio_out_hz", 0),
        chipTempC = if (o.has("chip_temp_c") && !o.isNull("chip_temp_c")) o.optDouble("chip_temp_c") else null,
        muted = if (o.has("muted") && !o.isNull("muted")) o.optBoolean("muted") else null,
        follow = if (o.has("follow") && !o.isNull("follow")) o.optBoolean("follow") else null,
        eyes = if (o.has("eyes") && !o.isNull("eyes")) o.optBoolean("eyes") else null,
        volume = intOrNull("volume"),
        volumeRequested = intOrNull("volume_requested"),
        volumeCap = intOrNull("volume_cap"),
        server = if (o.has("server")) o.optString("server") else null,
        serverCustom = o.optBoolean("server_custom", false),
        panelUrl = o.optString("panel_url", ""),
    )
}

fun parseSetting(o: JSONObject): SettingDef? {
    val kind = when (o.optString("kind")) {
        "int" -> Kind.INT
        "bool" -> Kind.BOOL
        "hundredths" -> Kind.HUNDREDTHS
        "time" -> Kind.TIME
        "enum" -> Kind.ENUM
        "text" -> Kind.TEXT
        else -> return null
    }
    val value = when (kind) {
        Kind.BOOL -> if (o.optBoolean("value", false)) "1" else "0"
        Kind.TIME -> if (o.isNull("value")) "" else o.optString("value", "")
        else -> o.optString("value", "")
    }
    val options = mutableListOf<String>()
    o.optJSONArray("options")?.let { arr ->
        for (i in 0 until arr.length()) options.add(arr.optString(i))
    }
    return SettingDef(
        key = o.optString("key"),
        kind = kind,
        help = o.optString("help", ""),
        min = o.optDouble("min", 0.0),
        max = o.optDouble("max", 0.0),
        step = o.optDouble("step", 1.0),
        value = value,
        options = options,
        maxLength = o.optInt("max_length", 40),
    )
}

fun parseSettings(arr: JSONArray): List<SettingDef> {
    val out = mutableListOf<SettingDef>()
    for (i in 0 until arr.length()) parseSetting(arr.getJSONObject(i))?.let { out.add(it) }
    return out
}

// ---------------------------------------------------------------- formatting (mirrors the page)

private val LABELS = mapOf(
    "motor_max_speed" to "Top speed",
    "motor_trim" to "Steering trim",
    "turn_ms_per_90" to "Turn duration (90°)",
    "motor_a_invert" to "Right motor direction",
    "motor_b_invert" to "Left motor direction",
    "motor_swap" to "Swap left/right",
    "soft_start_ms" to "Soft start ramp",
    "mic_gain_db" to "Microphone gain",
    "wake_threshold" to "Wake sensitivity",
    "shutter_sound" to "Camera shutter sound",
    "camera_af" to "Camera autofocus",
    "camera_idle_off" to "Camera off between pictures",
    "camera_brightness" to "Camera brightness",
    "camera_saturation" to "Camera colour",
    "wake_chirp" to "Wake chirp",
    "subtitle_style" to "Spoken text style",
    "idle_clock_min" to "Idle clock after",
    "clock_face" to "Idle clock face",
    "claude_layout" to "Claude usage screen",
    "quiet_start" to "Quiet hours start",
    "quiet_end" to "Quiet hours end",
    "talk_motion" to "Move while talking",
    "talk_power" to "Talking movement power",
    "talk_alternate" to "Talking: one wheel at a time",
    "face_power" to "Face turn: maximum power",
    "face_deadzone" to "Face turn: centre margin",
    "follow_mode" to "Follow me",
    "follow_ms" to "Follow: time between looks",
    "face_invert" to "Wheels: swap left/right (Face me, Follow me)",
    "eyes_follow" to "Eyes follow me",
    "eyes_range" to "Eyes: sideways travel",
    "eyes_range_y" to "Eyes: up and down travel",
    "eyes_invert" to "Eyes: swap left/right",
    "weather_city" to "Weather city",
    "visualizer_mode" to "Speaking screen effect",
    "music_visualizer" to "Moving bars during music",
    "music_icon" to "Music screen picture",
    "log_level" to "Log detail",
)

fun labelFor(key: String): String = LABELS[key]
    ?: key.replace('_', ' ').split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }

fun fmtValue(def: SettingDef): String = when (def.kind) {
    Kind.BOOL -> if (def.value == "1") "On" else "Off"
    Kind.TIME -> def.value.ifEmpty { "Off" }
    Kind.HUNDREDTHS -> "%.2f".format(java.util.Locale.US, def.value.toDoubleOrNull() ?: 0.0)
    Kind.TEXT -> def.value.ifEmpty { "(not set)" }
    Kind.ENUM -> def.value
    Kind.INT -> def.value + when {
        def.key.contains("_ms") || def.key == "turn_ms_per_90" -> " ms"
        def.key == "mic_gain_db" -> " dB"
        def.key.contains("speed") || def.key == "talk_power" || def.key == "face_power" || def.key == "face_deadzone" -> "%"
        def.key == "idle_clock_min" -> " min"
        def.key.startsWith("eyes_range") -> " px"
        else -> ""
    }
}

fun fmtUptime(totalSeconds: Long): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m ${s}s"
}

fun fmtUsage(usedKb: Int, totalKb: Int, mb: Boolean = false): String {
    val div = if (mb) 1024.0 else 1.0
    val unit = if (mb) " MB" else " KB"
    return "${Math.round(usedKb / div)}/${Math.round(totalKb / div)}$unit"
}

private val STATE_NAMES = listOf(
    "unknown", "starting", "wifi setup", "idle", "connecting", "listening",
    "speaking", "notifying", "upgrading", "activating", "testing audio", "fatal error",
)

/** The robot's state as text. While it speaks and a song, a radio station or a podcast is what it plays, that reads "Music mode". The robot itself says whether the audio is music (s.music, firmware 109+);
 * an older robot falls back to the backend's player state (musicPlaying), which can still say "playing" while Jarvis talks. */
fun statusName(s: Status, musicPlaying: Boolean = false): String {
    val state = STATE_NAMES.getOrElse(s.state) { "state ${s.state}" }
    val name = if (s.napping) "napping" else if ((s.music ?: musicPlaying) && state == "speaking") "music mode" else state
    return name.replaceFirstChar { it.uppercase() }
}

/**
 * The address of the own server's control panel (the Advanced page), or "" when Jarvis uses the cloud. It comes with the robot's status; if the robot
 * does not say, it is the server's host on port 8090.
 */
fun panelUrlOf(s: Status?): String {
    if (s == null || !s.serverCustom) return ""
    if (s.panelUrl.isNotEmpty()) return s.panelUrl
    val host = Regex("^[a-zA-Z]+://([^/:]+)").find(s.server.orEmpty())?.groupValues?.get(1).orEmpty()
    return if (host.isNotEmpty()) "http://$host:8090/" else ""
}

/** Does Jarvis talk to an own server that has a control panel (the Advanced page)? */
fun hasPanel(s: Status?): Boolean = panelUrlOf(s).isNotEmpty()

/** One phone or watch battery as the backend reads it from Home Assistant. */
data class DeviceBattery(val name: String, val kind: String, val level: Int?, val charging: Boolean)

/** The backend's phone and watch battery tracking (GET /api/devbattery): the switch, the threshold and the devices it sees. */
data class DevBattery(val enabled: Boolean, val low: Int, val haOk: Boolean, val devices: List<DeviceBattery>) {
    companion object {
        /** null for an answer without "enabled" (an older backend says {"available": false}). */
        fun of(o: org.json.JSONObject): DevBattery? {
            if (!o.has("enabled")) return null
            val list = mutableListOf<DeviceBattery>()
            o.optJSONArray("devices")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val d = arr.optJSONObject(i) ?: continue
                    list.add(DeviceBattery(d.optString("name"), d.optString("kind"), if (d.isNull("level")) null else d.optInt("level"), d.optBoolean("charging")))
                }
            }
            return DevBattery(o.optBoolean("enabled"), o.optInt("low", 15), o.optBoolean("ha", true), list)
        }
    }
}

fun fmtAudio(s: Status): String {
    if (s.audioInHz <= 0) return "--"
    val inK = trimKhz(s.audioInHz)
    val outK = trimKhz(s.audioOutHz)
    return if (s.audioOutHz <= 0 || s.audioOutHz == s.audioInHz) "$inK kHz" else "$inK / $outK kHz"
}

private fun trimKhz(hz: Int): String {
    val k = hz / 1000.0
    return if (k == Math.floor(k)) k.toInt().toString() else k.toString()
}

// ---------------------------------------------------------------- section layout (mirrors the page)

/** Settings that exist on the robot but are fixed at their defaults and not offered on the page. */
val HIDDEN_KEYS = setOf("motor_max_speed", "shutter_sound", "follow_mode", "eyes_follow", "eye_color", "camera_drive", "camera_idle_off")   // follow_mode and eyes_follow have their own switches in the Follow me card

data class SettingsGroup(val title: String, val keys: List<String>, val collapsible: Boolean)

val SETTINGS_GROUPS = listOf(
    SettingsGroup(
        "Motors",
        listOf("motor_trim", "turn_ms_per_90", "motor_a_invert", "motor_b_invert", "motor_swap", "soft_start_ms"),
        true,
    ),
    SettingsGroup("Face and movement", listOf("talk_motion", "talk_power", "talk_alternate", "face_power", "face_deadzone", "follow_ms", "face_invert", "eyes_range", "eyes_range_y", "eyes_invert"), true),
    SettingsGroup("Audio and wake word", listOf("mic_gain_db", "wake_threshold", "wake_chirp"), true),
    SettingsGroup("Screen and quiet hours", listOf("subtitle_style", "idle_clock_min", "clock_face", "claude_layout", "quiet_start", "quiet_end"), true),
    SettingsGroup("Weather", listOf("weather_city"), false),
    SettingsGroup("Camera", listOf("camera_af", "camera_brightness", "camera_saturation"), false),
    SettingsGroup("Visualizer", listOf("visualizer_mode", "music_visualizer", "music_icon"), false),
    SettingsGroup("System", listOf("log_level"), false),
)

/** Groups with the settings the robot actually reported; unlisted keys land in "Other". */
fun groupSettings(defs: List<SettingDef>): List<Pair<SettingsGroup, List<SettingDef>>> {
    val visible = defs.filter { it.key !in HIDDEN_KEYS }
    val byKey = visible.associateBy { it.key }
    val used = mutableSetOf<String>()
    val result = mutableListOf<Pair<SettingsGroup, List<SettingDef>>>()
    for (g in SETTINGS_GROUPS) {
        val present = g.keys.mapNotNull { byKey[it] }
        if (present.isNotEmpty()) {
            used += present.map { it.key }
            result += g to present
        }
    }
    val rest = visible.filter { it.key !in used }
    if (rest.isNotEmpty()) result += SettingsGroup("Other", emptyList(), false) to rest
    return result
}

// ---------------------------------------------------------------- voice commands (same list as the page)

/** [instant] = done by the own backend before the brain (shown in its own colour); the others work with any server. */
data class VoiceCommand(val title: String, val example: String, val instant: Boolean = false, val ha: Boolean = false, val music: Boolean = false)

val VOICE_COMMANDS: List<Pair<String, List<VoiceCommand>>> = listOf(
    "Movement" to listOf(
        VoiceCommand("Drive, turn, stop", "“drive forward for two seconds”, “turn around”, “stop”"),
        VoiceCommand("Dance", "“do a little dance” (random, wiggle, spin, or happy)"),
        VoiceCommand("Look around", "“look around the room” (4 photos, one combined answer)"),
        VoiceCommand("Face me, follow me", "“look at me” (turns towards your face), “follow me” / “stop following me” (keeps turning towards it)"),
    ),
    "Screen" to listOf(
        VoiceCommand(
            "Speaking effect",
            "“switch the screen effect to radial” (off, winamp, rainbow, scope, radial, vu, mouth, orb)",
        ),
        VoiceCommand("Clock / screensaver", "“show the clock”"),
        VoiceCommand("QR: settings page", "“show me a QR code for your settings page” (Jarvis shows a code that opens the settings page)"),
        VoiceCommand("QR: backend", "“show me a QR code for your backend” / “…for your server” (needs your own server)"),
        VoiceCommand("Both QR codes", "“show me your QR codes” / “how do I open your pages?” (one after the other, about a minute)"),
    ),
    "Volume" to listOf(
        VoiceCommand("Read it", "“what is your volume?”, “what is your max volume?”"),
        VoiceCommand("Change it", "“set the volume to 80”, “turn the volume up” (100 is full volume)"),
    ),
    "Faces" to listOf(
        VoiceCommand("Show an expression", "“look sad”, “show a happy face”"),
        VoiceCommand("List expressions", "“what faces can you make?”"),
    ),
    "Audio tuning" to listOf(
        VoiceCommand("Mic gain", "“make the microphone more sensitive”"),
        VoiceCommand("Wake sensitivity", "“wake up more easily”"),
        VoiceCommand("Read current tuning", "“what are your audio settings?”"),
    ),
    "Settings" to listOf(
        VoiceCommand("List / read / change / reset", "“you drift to the left”, “what are your current settings?”"),
    ),
    "Power" to listOf(
        VoiceCommand("Nap", "“take a nap” / “are you napping?”"),
        VoiceCommand("Deep sleep", "“sleep for two hours”, “sleep until 7 o’clock”"),
    ),
    "WiFi" to listOf(
        VoiceCommand("Change network", "“reconfigure your WiFi” (confirm when asked; Jarvis opens its setup hotspot)"),
    ),
    "Timers" to listOf(
        VoiceCommand("Set / list / cancel", "“set a timer for 5 minutes”, “alarm at 7:30”, “what timers are running?”"),
    ),
    "Weather" to listOf(
        VoiceCommand("Check it", "“what’s the weather?” (set the city in Settings first)"),
    ),
    "Diagnostics" to listOf(
        VoiceCommand("List / run a check", "“what can you check?”, “run a diagnostic on the camera”, “check everything”"),
    ),
    "Built into upstream" to listOf(
        VoiceCommand("Volume, photo, status, theme", "“turn the volume up”, “take a photo”, “switch to dark theme”"),
    ),
    "Instant: stop and drive" to listOf(
        VoiceCommand("Stop", "“stop”, “halt”, “freeze”", instant = true),
        VoiceCommand("Drive", "“go forward”, “go back”, “go forward for 3 seconds”", instant = true),
        VoiceCommand("Come here", "“come here” / “kom hier”: one second straight ahead at full power", instant = true),
        VoiceCommand("Turn", "“turn left”, “turn right”, “turn around”", instant = true),
        VoiceCommand("Look at me", "“look at me”, “face me”, “turn to me”: a picture, then a few short turns until Jarvis faces your face", instant = true),
        VoiceCommand("Follow me", "“follow me” / “stop following me”: keeps turning towards your face while idle (off again after a restart)", instant = true),
        VoiceCommand("Eyes follow me", "“follow me with your eyes” / “stop following me with your eyes”: only the eyes look at you, Jarvis stays where it is", instant = true),
        VoiceCommand("Eye colour", "“make your eyes blue” (red, orange, yellow, green, teal, blue, purple, pink or white), “normal eyes” gives them their own colours back", instant = true),
        VoiceCommand("Mute the microphone", "“mute” / “mute yourself”, “turn off the microphone”, “stop listening”: Jarvis hears nothing until you press Unmute in the app or on this page (no voice command can unmute it)", instant = true),
        VoiceCommand("Talking movements", "“don't move while you talk” / “move when you talk”: the small shakes while Jarvis speaks", instant = true),
        VoiceCommand("Dance", "“dance”", instant = true),
    ),
    "Instant: sound and screen" to listOf(
        VoiceCommand("Volume", "“volume 50”, “volume up”, “volume down”, “louder”, “full volume”", instant = true),
        VoiceCommand("Theme", "“dark mode”, “light mode”", instant = true),
        VoiceCommand("Brightness", "“brightness 30”", instant = true),
    ),
    "Instant: time and timers" to listOf(
        VoiceCommand("Time and date", "“what time is it?”, “what day is it?”", instant = true),
        VoiceCommand("Timer", "“set a timer for 5 minutes”, “cancel all timers”", instant = true),
    ),
    "Instant: notes and macros" to listOf(
        VoiceCommand("Notes", "“make a note: buy filament”, “read my notes”, “what do my notes say about the dishwasher?” (the folder notes/ on the backend)", instant = true),
        VoiceCommand("Macros", "“party time”, “greet the room”, “good night mode”: one phrase runs a list of steps you write in profiles/macros.yaml (say stop to end it)", instant = true),
    ),
    "Instant: moods" to listOf(
        VoiceCommand("Mood", "“be cheerful”, “be calm”, “be serious”, “be dry”, “back to normal”", instant = true),
    ),
    "Instant: explore and briefing" to listOf(
        VoiceCommand("Explore", "“explore the room” (looks around, steps forward, looks again, then tells you what it found)", instant = true),
        VoiceCommand("Briefing", "“good morning” (weather, timers, notes and news on the topics set in the backend)", instant = true),
        VoiceCommand("In Dutch too", "“vooruit”, “hoe laat is het?”, “zet een timer op 10 minuten”, “wees kalm”, “goedemorgen”", instant = true),
    ),
    "Home: lights and switches" to listOf(
        VoiceCommand("On and off", "“turn off the living room light”, “turn on the tv”, “switch off the fan”, “woonkamer lamp aan”, “doe de schuur uit”", ha = true),
        VoiceCommand("Brightness", "“dim the game room to 40”, “zet de lamp op 30 procent”", ha = true),
        VoiceCommand("Whole rooms", "“turn off all lights in the living room”, “lights off” (asks first when it is more than five)", ha = true),
    ),
    "Home: scenes, scripts and heating" to listOf(
        VoiceCommand("Scenes and scripts", "“start the netflix scene”, “run the goodnight script”, “zet de disco scene aan”", ha = true),
        VoiceCommand("Heating", "“set the AC livingroom to 21”, “zet de airco kantoor op 20”, “make it warmer” (with two thermostats it asks which one)", ha = true),
        VoiceCommand("Blinds", "“close the blinds” (asks for a yes first)", ha = true),
    ),
    "Home: shopping list" to listOf(
        VoiceCommand("Add", "“add milk and eggs to the shopping list”, “zet melk op de boodschappenlijst”", ha = true),
        VoiceCommand("Read", "“what is on the shopping list?”, “wat staat er op de boodschappenlijst?”", ha = true),
        VoiceCommand("Remove", "“remove milk from the shopping list”, “haal melk van de boodschappenlijst”", ha = true),
    ),
    "Home: questions" to listOf(
        VoiceCommand("State", "“is the living room light on?”, “which lights are on?”, “what is the temperature in the living room?”", ha = true),
        VoiceCommand("Anything else", "“make the lights cosy”: the brain picks the Home Assistant action itself", ha = true),
        VoiceCommand("Never", "locks, alarms and garage doors: Jarvis refuses", ha = true),
    ),
    "Music: songs from your music folder" to listOf(
        VoiceCommand("Play", "“play something random”, “play a song by Queen”, “play Bohemian Rhapsody”, “speel een nummer van Abba” (30 seconds of the song)", music = true),
        VoiceCommand("Control", "“next song”, “stop the music”, “what is this song?”, or the Stop and Next buttons in this app", music = true),
    ),
    "Music: radio and podcasts" to listOf(
        VoiceCommand("Radio", "“play Radio 538”, “play jazz radio”, “put on NPO Radio 2”, “speel Q-music” (plays until you stop it)", music = true),
        VoiceCommand("Podcasts", "“play the latest episode of <a podcast from your list>”, “play podcast <name>” (the shows you list in music/radio.yaml on the backend)", music = true),
        VoiceCommand("Stop", "“stop the radio”, “stop”, or the Stop button in this app", music = true),
    ),
    "Spotify: remote control" to listOf(
        VoiceCommand("Play", "“play Bohemian Rhapsody on Spotify”, “play Queen on Spotify” (a song or an artist), “play the album A Night at the Opera on Spotify”, “play my Chill Vibes playlist on Spotify”", music = true),
        VoiceCommand("Pause and resume", "“pause Spotify”, “resume Spotify”, “play Spotify”", music = true),
        VoiceCommand("Next and previous", "“next song on Spotify”, “previous song on Spotify” (Jarvis says the new title)", music = true),
        VoiceCommand("Volume", "“Spotify volume 40”, “turn Spotify up” / “turn Spotify down” (Spotify's own volume, not Jarvis's)", music = true),
        VoiceCommand("What is playing", "“what is playing on Spotify”", music = true),
        VoiceCommand("Shuffle", "“shuffle Spotify on” / “shuffle Spotify off”", music = true),
        VoiceCommand("Cover on the screen", "“spot track” shows the song's cover as the wallpaper of Jarvis's screen, “stop Spot” turns it off (off until you ask)", music = true),
        VoiceCommand("Short form", "While Spotify plays and Jarvis plays nothing itself, “pause”, “next song”, “previous song” and “what is this song” work without saying “Spotify”", music = true),
    ),
    "Instant: stocks, space and pictures" to listOf(
        VoiceCommand("Stocks", "“show stocks”, “stock overview”, “how are the markets”: your watchlist with a 5-day line, prices in euro and today's change, on the screen for 20 seconds", instant = true),
        VoiceCommand("One stock", "“show ASML”, “how is Nvidia doing”, “AMD stock”, “show Brent oil”: the price, today's change and a 5-day chart (any name Yahoo Finance knows, for example “show Adyen”)", instant = true),
        VoiceCommand("Space station", "“where is the ISS”, “show the space station”: a world map with a dot where the station is, and what it flies over", instant = true),
        VoiceCommand("Picture of the day", "“show the astronomy picture of the day”, “NASA picture of the day”: today's NASA photo with its title", instant = true),
        VoiceCommand("Ticker and list", "The prices also scroll along the bottom of the idle screen. Switch that off and edit the watchlist in the Screens card of the backend page", instant = true),
    ),
    "Instant: plane radar" to listOf(
        VoiceCommand("Planes overhead", "“what planes are overhead?”, “which planes are flying nearby?”, “show me the radar”, “plane radar”: Jarvis says how many planes are around and which one is nearest (airline, type, where from and where to), shows a radar of them for 20 seconds, then a live map with a turning green sweep for 15 seconds", instant = true),
        VoiceCommand("Ask about it", "Within 3 minutes, about the nearest plane: “how fast is it flying?”, “how high is it?”, “where is it going?”, “which way is it flying?”", instant = true),
        VoiceCommand("Plane alert", "“plane alerts on” / “plane alerts off”: Jarvis says “Look up: a KLM Boeing 737 is flying past…” when a plane flies over close and low (not at night and not too often: the distance, the height and the pause between alerts are set in data/.planes.json on the backend)", instant = true),
    ),
    "Instant: rain radar and weather" to listOf(
        VoiceCommand("Rain radar", "“show rain radar”, “rain radar”, “show the weather”: the rain radar over a map of your area, full screen for 23 seconds, with the weather in small windows: now (temperature, feels like, rain), humidity, clouds, wind, gusts, pressure, visibility and the next three days", instant = true),
        VoiceCommand("Weather questions", "“what’s the weather like?”, “will it rain today?”, “do I need an umbrella?”: Jarvis says the temperature, whether rain is coming and tomorrow’s forecast, and shows the same screen", instant = true),
    ),
    "Instant: chat mode" to listOf(
        VoiceCommand("On and off", "“chat mode on” / “chat mode off”, “tools off” / “tools on”: with chat mode on the brain gets no tools, so a normal conversation is answered faster (also the Chat mode card on the backend page)", instant = true),
        VoiceCommand("What still works", "The time, timers, lights, music, radio, the radar screens and the other instant commands (they never go through the brain). Web search, the camera and Home Assistant questions for the brain wait until “chat mode off”", instant = true),
    ),
)

// ---------------------------------------------------------------- remote control

/** A knob this close to the centre (fraction of its travel) means stop. */
const val STICK_DEADZONE = 0.08f

/** How far the joystick knob's centre can go, as a fraction of the joystick's width (the ring's radius minus the knob's). */
const val STICK_REACH = 0.29f

/** Where the joystick knob is, as the page has it: x to the right and y down (as on the screen), each -1..1, inside the unit circle. */
data class Stick(val x: Float = 0f, val y: Float = 0f) {
    /** The same position, pulled back onto the edge of the circle if it is outside. */
    fun limited(): Stick {
        val m = Math.sqrt((x * x + y * y).toDouble()).toFloat()
        return if (m > 1f) Stick(x / m, y / m) else this
    }

    /** Inside the dead zone: the wheels stand still. */
    val idle: Boolean get() = Math.sqrt((x * x + y * y).toDouble()) < STICK_DEADZONE

    /** The opposite position: right becomes left and up becomes down. Used while the live view is on, so the robot is steered as seen through its camera. */
    fun flipped(): Stick = Stick(-x, -y)
}

/**
 * Wheel command (left, right), each -100..100, as the page computes it: up is forward, right turns right (left wheel forward, right wheel back). The faster
 * wheel always runs at the knob's distance from the centre, the other one slower the more the knob leans sideways (a sideways-only knob spins on the spot).
 * The dead zone around the centre means stop, outside it the speed grows from zero. [power] (0..100, the Speed slider) scales both; 100 is full power.
 */
fun wheelCommand(stick: Stick, power: Int = 100): Pair<Int, Int> {
    val s = stick.limited()
    val m = Math.sqrt((s.x * s.x + s.y * s.y).toDouble()).toFloat()
    if (m < STICK_DEADZONE) return Pair(0, 0)
    val f = -s.y
    val t = s.x
    val k = (m - STICK_DEADZONE) / (1f - STICK_DEADZONE) / (Math.abs(f) + Math.abs(t)) * power.coerceIn(0, 100)
    return Pair(Math.round((f + t) * k), Math.round((f - t) * k))
}

// ---------------------------------------------------------------- deep sleep helpers

fun sleepMinutes(hours: Int, minutes: Int): Int =
    (hours.coerceIn(0, 24) * 60 + minutes.coerceIn(0, 59)).coerceAtMost(1440)

fun sleepText(total: Int): String {
    if (total == 0) return "until you press the BOOT button"
    val h = total / 60
    val m = total % 60
    val hp = if (h > 0) "$h hr${if (h > 1) "s" else ""}" else ""
    val mp = if (m > 0) "$m min" else ""
    return "for " + listOf(hp, mp).filter { it.isNotEmpty() }.joinToString(" ")
}


/** The backend's music module: is it on (a folder is set), how many songs, and what is playing right now. */
data class MusicStatus(val enabled: Boolean, val tracks: Int, val title: String?, val artist: String?)

/** Jarvis v2's Brain switches, read from the backend panel (null = that part could not be asked, e.g. an older backend). */
data class BrainSwitches(
    val greeter: Boolean? = null,
    val voices: Boolean? = null,
    val voicesPeople: Int = 0,
    val voicesModel: Boolean = false,
    val smartTurn: Boolean? = null,
    val smartModel: Boolean = false,
    val memoryOn: Boolean? = null,
)

/** The switches the app may flip on the panel, and their names for the snackbar. */
val BRAIN_SWITCHES = setOf("greeter", "voiceprint", "smartturn")
val BRAIN_NAMES = mapOf("greeter" to "Greeter", "voiceprint" to "Voice recognition", "smartturn" to "Smart turn")
