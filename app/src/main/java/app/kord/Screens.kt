package app.kord

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private enum class Page { HOME, DEVICES, QUICK, GUIDE, SETTINGS }

@Composable fun KordApp(bt: BluetoothState, capabilities: RoutingCapabilities, track: ExternalTrack? = null,
    volume: PhoneVolume = PhoneVolume(), selection: Set<String> = emptySet(), mediaAccess: Boolean = false,
    notifications: Boolean = false, theme: String = "System", quickRequest: Int = 0,
    onTheme: (String) -> Unit = {}, onScan: () -> Unit = {}, onPair: (AudioDevice) -> Unit = {},
    onBluetooth: () -> Unit = {}, onOutput: () -> Unit = {}, onAppSettings: () -> Unit = {},
    onDeveloperSettings: () -> Unit = {},
    onMediaAccess: () -> Unit = {}, onNotification: () -> Unit = {}, onSelect: (String) -> Unit = {},
    onVolume: (Int) -> Unit = {}, onQuiet: () -> Unit = {}, onOpenMusic: (String) -> Unit = {},
    onToggle: () -> Unit = {}, onNext: () -> Unit = {}, onPrevious: () -> Unit = {}, onSeek: (Long) -> Unit = {},
    onAddTile: () -> Unit = {}, onDiagnostics: () -> Unit = {}) {
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    var history by rememberSaveable { mutableStateOf("") }
    fun go(p: Page) {
        if (p != page) { history = (history + "," + page.name).trimStart(','); page = p }
    }
    fun back() {
        val last = history.substringAfterLast(',', "")
        page = if (last.isEmpty()) Page.HOME else Page.valueOf(last)
        history = history.substringBeforeLast(',', "")
    }
    LaunchedEffect(quickRequest) { if (quickRequest > 0) { page = Page.QUICK; history = Page.HOME.name } }
    val scroll = androidx.compose.foundation.rememberScrollState()
    LaunchedEffect(page) { scroll.scrollTo(0) }
    BackHandler(page != Page.HOME) { back() }
    Surface(Modifier.fillMaxSize(), color=MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()
            .verticalScroll(scroll).padding(16.dp),
            verticalArrangement=Arrangement.spacedBy(16.dp)) {
            when (page) {
                Page.HOME -> {
                    Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).background(MaterialTheme.colorScheme.primary, androidx.compose.foundation.shape.CircleShape))
                        Text("Kord", Modifier.weight(1f).padding(start=8.dp), style=MaterialTheme.typography.titleLarge)
                        StatusChip("${bt.connected.size} connected", "bluetooth") { go(Page.DEVICES) }
                    }
                    KCard {
                        Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                            Tile("wave", true)
                            Column(Modifier.weight(1f)) {
                                Text("System audio", style=MaterialTheme.typography.titleLarge)
                                Text(track?.let { it.appName + " · " + it.title.ifBlank { "Media" } }
                                    ?: "Play in Spotify, YouTube Music, or another app.",
                                    style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (track != null) GlyphButton(if (track.playing) "pause" else "play",
                                if (track.playing) "Pause" else "Play", onToggle, primary=true, enabled=track.canToggle)
                        }
                        HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
                        Button(onClick=onOutput, modifier=Modifier.fillMaxWidth()) { Text("Open system output selector") }
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick={ onOpenMusic("com.spotify.music") }) { Text("Spotify") }
                            TextButton(onClick={ onOpenMusic("com.google.android.apps.youtube.music") }) { Text("YouTube Music") }
                        }
                    }
                    SectionTitle("Connected devices", "${bt.connected.size} connected")
                    if (bt.connected.isEmpty()) KCard(low=true) {
                        Text(if (!bt.permitted) "Allow Nearby devices to see Bluetooth connections."
                            else if (!bt.enabled) "Bluetooth is off." else "No Bluetooth audio devices connected.")
                        TextButton(onClick={ go(if (!bt.permitted || !bt.enabled) Page.GUIDE else Page.DEVICES) }) {
                            Text(if (!bt.permitted || !bt.enabled) "Set up Bluetooth" else "Find devices")
                        }
                    }
                    bt.connected.forEach { device ->
                        KCard {
                            Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                Tile("headphones")
                                Column(Modifier.weight(1f)) {
                                    Text(device.name, style=MaterialTheme.typography.titleMedium)
                                    Text("Connected in Android · route set by system", style=MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    KCard(low=true) {
                        Text("Phone media volume", style=MaterialTheme.typography.titleMedium)
                        PhoneVolumeControl(volume, onVolume)
                        Text("Volume applies to the phone's media stream.", style=MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick={ go(Page.DEVICES) }) { Text("Pair devices") }
                        OutlinedButton(onClick={ go(Page.QUICK) }) { Text("Quick controls") }
                    }
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick={ go(Page.GUIDE) }) { Text("Setup guide") }
                        TextButton(onClick={ go(Page.SETTINGS) }) { Text("Settings") }
                    }
                }
                Page.DEVICES -> {
                    Header("Pair devices", ::back, "${bt.connected.size} connected")
                    KCard {
                        Text("Shared audio output", style=MaterialTheme.typography.titleMedium)
                        Text("Choose devices to prepare, then select supported outputs in Android. Your phone decides which can play together.",
                            style=MaterialTheme.typography.bodySmall)
                        Button(onClick=onOutput) { Text("Open output selector") }
                        TextButton(onClick=onBluetooth) { Text("Bluetooth settings") }
                    }
                    SectionTitle("Connected", "${bt.connected.size} connected")
                    if (bt.connected.isEmpty()) Text("No connected audio devices.")
                    bt.connected.forEach { d -> DeviceChoice(d, d.address in selection, true, { onSelect(d.address) }, onBluetooth, "Manage") }
                    SectionTitle("Available nearby", if (bt.scanning) "Scanning" else "")
                    if (!bt.permitted) KCard(low=true) {
                        Text("Nearby device permission is needed for discovery.")
                        Button(onClick=onScan) { Text("Allow and scan") }
                        TextButton(onClick={ go(Page.GUIDE) }) { Text("Permission guide") }
                    } else {
                        Button(onClick=onScan) { Text(if (bt.enabled) "Scan" else "Turn on Bluetooth") }
                        if (bt.devices.isEmpty()) Text("Put headphones in pairing mode, then scan.")
                        bt.devices.forEach { d ->
                            DeviceChoice(d, d.address in selection, d.bonded, { onSelect(d.address) },
                                { if (d.bonded) onBluetooth() else onPair(d) }, if (d.bonded) "Manage" else "Pair")
                        }
                    }
                    Text("${selection.size}/4 on your setup checklist. The checklist does not change Android's active routes.",
                        style=MaterialTheme.typography.bodySmall)
                    TextButton(onClick={ go(Page.GUIDE) }) { Text("Connection help") }
                }
                Page.QUICK -> {
                    Header("Quick controls", ::back)
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        QuickTile("Kord Audio", "System audio", "wave", true, Modifier.weight(1f)) { page = Page.HOME; history = "" }
                        QuickTile("Bluetooth", "${bt.connected.size} connected", "bluetooth", false, Modifier.weight(1f)) { go(Page.DEVICES) }
                    }
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        QuickTile("Media output", "Choose in Android", "layers", false, Modifier.weight(1f), onOutput)
                        QuickTile("Quiet mode", if (volume.quiet) "On" else "Off", "mute", volume.quiet, Modifier.weight(1f), onQuiet)
                    }
                    Text("Quiet mode mutes the phone's media volume for all apps.", style=MaterialTheme.typography.bodySmall)
                    KCard {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Text("Kord · Media controls", Modifier.weight(1f), style=MaterialTheme.typography.titleMedium)
                            StatusChip("${bt.connected.size} connected", "bluetooth")
                        }
                        Text(track?.let { "Playing from " + it.appName } ?: "No media session available",
                            style=MaterialTheme.typography.titleMedium)
                        Text(track?.title?.ifBlank { "Media session" } ?: "Enable media access to show playback controls.",
                            style=MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick=onToggle, enabled=track?.canToggle == true) { Text(if (track?.playing == true) "Pause" else "Play") }
                            TextButton(onClick=onQuiet) { Text(if (volume.quiet) "Unmute phone" else "Mute phone") }
                        }
                        PhoneVolumeControl(volume, onVolume)
                        TextButton(onClick={ go(Page.DEVICES) }) { Text("Manage devices") }
                        TextButton(onClick=onOutput) { Text("Output settings") }
                    }
                    NowPlaying(track, onToggle, onPrevious, onNext, onSeek)
                    OutlinedButton(onClick=onAddTile) { Text("Add Kord to Quick Settings") }
                    TextButton(onClick={ go(Page.GUIDE) }) { Text("Setup guide") }
                }
                Page.GUIDE -> {
                    Header("Setup guide", ::back)
                    KCard {
                        Text("1 · Bluetooth", style=MaterialTheme.typography.titleMedium)
                        Text(if (!bt.permitted) "Allow Nearby devices so Kord can list and scan for headphones."
                            else if (!bt.enabled) "Turn on Bluetooth and put your headphones in pairing mode."
                            else "Bluetooth is on. Pair each headset in Android settings.")
                        Button(onClick=onScan) { Text(if (!bt.permitted) "Request permission" else if (!bt.enabled) "Turn on Bluetooth" else "Scan") }
                        TextButton(onClick=onBluetooth) { Text("Open Bluetooth settings") }
                        TextButton(onClick=onAppSettings) { Text("Open Kord app permissions") }
                    }
                    KCard {
                        Text("2 · Media access (optional)", style=MaterialTheme.typography.titleMedium)
                        Text(if (mediaAccess) "Media session access is enabled." else
                            "Enable notification access for Kord to read media session titles and send play or pause commands. Android grants access to notifications; Kord does not read notification contents.")
                        Button(onClick=onMediaAccess) { Text("Open notification access") }
                        Text("This is not needed for system Bluetooth routing.", style=MaterialTheme.typography.bodySmall)
                    }
                    KCard {
                        Text("3 · Select output", style=MaterialTheme.typography.titleMedium)
                        Text("Open your music app and start playback. Use its Android media output selector to choose an available route. Multiple outputs require support from your phone and headphones.")
                        Text("LE Audio broadcast: " + capabilities.leBroadcast, style=MaterialTheme.typography.bodySmall)
                        Text("This capability alone does not guarantee sharing with your headsets.", style=MaterialTheme.typography.bodySmall)
                        Button(onClick=onOutput) { Text("Open output selector") }
                    }
                    KCard(low=true) {
                        Text("Redmi / Xiaomi", style=MaterialTheme.typography.titleMedium)
                        Text("Open Settings → Bluetooth, or swipe down to Control center and hold Bluetooth. Pair each headset there. For Kord permissions, open Settings → Apps → Manage apps → Kord → App permissions. Menu names vary by MIUI and HyperOS version.")
                        Text("For optional media controls, search Settings for Notification access and enable Kord. No developer option is required for Bluetooth pairing or supported output selection.")
                        if (android.os.Build.VERSION.SDK_INT <= 30)
                            Text("On older Android versions, enable Location in Settings → Location for Bluetooth discovery.")
                    }
                    KCard {
                        Text("Optional notifications", style=MaterialTheme.typography.titleMedium)
                        Text("To show Kord's controls in the notification shade, enable its media controls notification and allow notifications when prompted.")
                        Button(onClick=onNotification) { Text(if (notifications) "Turn off Kord notification" else "Enable Kord notification") }
                    }
                    KCard(low=true) {
                        var expanded by rememberSaveable { mutableStateOf(false) }
                        TextButton(onClick={ expanded = !expanded }) {
                            Text(if (expanded) "Hide developer options help" else "Developer options help")
                        }
                        if (expanded) {
                            Text("Only open these settings if you need them for troubleshooting. They do not enable Bluetooth audio sharing.")
                            Text("Redmi: Settings → About phone → tap OS version or MIUI version seven times. Then open Settings → Additional settings → Developer options. Some versions put the version under Detailed info and specs.")
                            Text("Other Android phones: Settings → About phone → tap Build number seven times, then look in System → Developer options.")
                            TextButton(onClick=onDeveloperSettings) { Text("Open developer settings") }
                        }
                    }
                    KCard {
                        Text("If only one output works", style=MaterialTheme.typography.titleMedium)
                        Text("Some phones can route media to only one Bluetooth headset. Check the system output panel for audio sharing. Kord cannot add multi-output support to the phone or override the music app.")
                        TextButton(onClick=onDiagnostics) { Text("Copy diagnostics") }
                    }
                }
                Page.SETTINGS -> {
                    Header("Settings", ::back)
                    SectionTitle("Appearance")
                    KCard {
                        listOf("System", "Light", "Dark").forEach { option ->
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                RadioButton(selected=theme == option, onClick={ onTheme(option) })
                                Text(option)
                            }
                        }
                    }
                    KCard {
                        Text("Media controls notification", style=MaterialTheme.typography.titleMedium)
                        Text("Show Kord controls for an active media session. Notification access is also required.",
                            style=MaterialTheme.typography.bodySmall)
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Text(if (notifications) "Enabled" else "Disabled", Modifier.weight(1f))
                            Switch(checked=notifications, onCheckedChange={ onNotification() })
                        }
                        TextButton(onClick=onMediaAccess) { Text("Notification access") }
                    }
                    OutlinedButton(onClick=onAddTile) { Text("Add Quick Settings tile") }
                    OutlinedButton(onClick={ go(Page.GUIDE) }) { Text("Setup guide") }
                    TextButton(onClick=onDiagnostics) { Text("Copy diagnostics") }
                }
            }
        }
    }
}

@Composable private fun Header(title: String, back: () -> Unit, badge: String = "") {
    Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
        GlyphButton("back", "Back", back)
        Text(title, Modifier.weight(1f).padding(start=8.dp), style=MaterialTheme.typography.titleLarge)
        if (badge.isNotBlank()) StatusChip(badge, "bluetooth")
    }
}
@Composable private fun DeviceChoice(d: AudioDevice, checked: Boolean, selectable: Boolean,
    onSelect: () -> Unit, onAction: () -> Unit, action: String) {
    KCard(low=d.status != "Connected in Android") {
        Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Tile("headphones")
            Column(Modifier.weight(1f)) {
                Text(d.name, style=MaterialTheme.typography.titleMedium)
                Text(d.status, style=MaterialTheme.typography.bodySmall)
            }
            if (selectable) Checkbox(checked=checked, onCheckedChange={ onSelect() })
        }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            TextButton(onClick=onAction) { Text(action) }
            if (selectable) Text(if (checked) "On checklist" else "Add to checklist",
                style=MaterialTheme.typography.labelSmall, modifier=Modifier.align(Alignment.CenterVertically))
        }
    }
}
@Composable private fun PhoneVolumeControl(volume: PhoneVolume, onVolume: (Int) -> Unit) {
    Row(verticalAlignment=Alignment.CenterVertically) {
        Glyph("volume", MaterialTheme.colorScheme.primary, Modifier.size(20.dp))
        KordSlider(value=volume.value.toFloat().coerceIn(0f, volume.max.coerceAtLeast(1).toFloat()),
            onValueChange={ onVolume(it.roundToInt()) }, modifier=Modifier.weight(1f),
            valueRange=0f..volume.max.coerceAtLeast(1).toFloat(), enabled=!volume.fixed && volume.max > 0)
        Text("${volume.value}/${volume.max}", style=monoStyle)
    }
}
@Composable private fun QuickTile(title: String, detail: String, icon: String, active: Boolean,
    modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick=onClick, modifier=modifier.heightIn(min=64.dp), shape=RoundedCornerShape(12.dp),
        color=if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
        border=androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.padding(12.dp), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Glyph(icon, if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary, Modifier.size(20.dp))
            Column {
                Text(title, style=MaterialTheme.typography.labelLarge,
                    color=if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                Text(detail, style=MaterialTheme.typography.bodySmall,
                    color=if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
@Composable private fun NowPlaying(track: ExternalTrack?, onToggle: () -> Unit, onPrevious: () -> Unit, onNext: () -> Unit, onSeek: (Long) -> Unit) {
    if (track == null) return
    var now by remember(track) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var dragging by remember(track) { mutableStateOf<Float?>(null) }
    LaunchedEffect(track) { while (true) { now = SystemClock.elapsedRealtime(); delay(1000) } }
    KCard(low=true) {
        Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            val artwork = track.artwork
            if (artwork != null) Image(artwork.asImageBitmap(), "Album art", Modifier.size(48.dp), contentScale=ContentScale.Crop)
            else Tile("wave", true)
            Column(Modifier.weight(1f)) {
                Text(track.appName, style=MaterialTheme.typography.labelSmall)
                Text(track.title.ifBlank { "Media session" }, style=MaterialTheme.typography.titleMedium)
                if (track.artist.isNotBlank()) Text(track.artist, style=MaterialTheme.typography.bodySmall)
            }
            val seconds = track.positionAt(now) / 1000
            Text("%02d:%02d".format(seconds / 60, seconds % 60), style=monoStyle)
        }
        if (track.duration > 0) {
            val progress = dragging ?: (track.positionAt(now).toFloat() / track.duration).coerceIn(0f, 1f)
            KordSlider(value=progress, onValueChange={ dragging = it }, enabled=track.canSeek,
                onValueChangeFinished={ dragging?.let { onSeek((it * track.duration).toLong()) }; dragging = null })
        }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            TextButton(onClick=onPrevious, enabled=track.canPrevious) { Text("Previous") }
            TextButton(onClick=onToggle, enabled=track.canToggle) { Text(if (track.playing) "Pause" else "Play") }
            TextButton(onClick=onNext, enabled=track.canNext) { Text("Next") }
        }
    }
}
