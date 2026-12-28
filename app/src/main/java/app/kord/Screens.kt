package app.kord

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private enum class Page { WELCOME, PLAYER, PAIR, GROUP, SOURCE, SETTINGS, HELP }

@Composable fun KordApp(state: PlayerState, bt: BluetoothState, service: PlaybackService?,
                        onboarded: Boolean, theme: String, onWelcome: () -> Unit, onTheme: (String) -> Unit,
                        onPick: () -> Unit, onScan: () -> Unit, onPair: (AudioDevice) -> Unit,
                        onBluetoothSettings: () -> Unit, onAppSettings: () -> Unit, capabilities: RoutingCapabilities? = null,
                        onOutput: () -> Unit = {}, onTone: () -> Unit = {}, onDiagnostics: () -> Unit = {}) {
    var page by rememberSaveable { mutableStateOf(if (onboarded) Page.PLAYER else Page.WELCOME) }
    var history by rememberSaveable { mutableStateOf("") }
    fun go(p: Page) { history = (history + "," + page.name).trimStart(','); page = p }
    fun back() {
        val last = history.substringAfterLast(',', "")
        page = if (last.isEmpty()) Page.PLAYER else Page.valueOf(last)
        history = history.substringBeforeLast(',', "")
    }
    BackHandler(page != Page.PLAYER && page != Page.WELCOME) { back() }
    val scroll = rememberScrollState()
    LaunchedEffect(page) { scroll.scrollTo(0) }
    Surface(Modifier.fillMaxSize(), color=MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(scroll)
            .padding(horizontal=16.dp, vertical=16.dp), verticalArrangement=Arrangement.spacedBy(16.dp)) {
            when (page) {
                Page.WELCOME -> {
                    Tile("wave", true)
                    Text("Welcome to Kord", style=MaterialTheme.typography.headlineMedium)
                    Text("Listen together on your own headphones. Share a local audio file with up to three other phones on the same Wi-Fi network.")
                    KCard {
                        Text("Before you start", style=MaterialTheme.typography.titleMedium)
                        Text("Pair headphones in Android settings. Each listener needs Kord and a connection to the same network.")
                    }
                    Button(onClick={ onWelcome(); page=Page.PLAYER }, modifier=Modifier.fillMaxWidth()) { Text("Get started") }
                }
                Page.PLAYER -> {
                    Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                        Spacer(Modifier.width(8.dp))
                        Text("Kord", Modifier.weight(1f), style=MaterialTheme.typography.titleLarge)
                        StatusChip("${state.peers.size}/4 Peers", "bluetooth") { go(Page.PAIR) }
                    }
                    PlayerCard(state, onPlay={
                        if (!state.hasTrack) go(Page.SOURCE) else service?.toggle()
                    }, onMute={ service?.muteAll() }, onSource={ go(Page.SOURCE) },
                        onSeek={ service?.seek(it) }, onStop={ service?.stopPlayback() })
                    SectionTitle("Connected peers", "${state.peers.size} of 4 slots")
                    state.peers.forEach { peer ->
                        key(peer.id) { PeerCard(peer, state.mode, service, capabilities) }
                    }
                    if (state.peers.size < 4 && state.mode != GroupMode.RECEIVER && state.mode != GroupMode.JOINING) {
                        Surface(onClick={ go(Page.GROUP) }, shape=RoundedCornerShape(12.dp),
                            color=MaterialTheme.colorScheme.surfaceContainerLow,
                            border=androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment=Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Add ${ordinal(state.peers.size + 1)} peer", style=MaterialTheme.typography.titleMedium)
                                    Text("${4 - state.peers.size} of 4 group slots open", style=MaterialTheme.typography.bodySmall,
                                        color=MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Glyph("plus", MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick={ go(Page.GROUP) }) { Text("Group") }
                        OutlinedButton(onClick={ go(Page.PAIR) }) { Text("Pair devices") }
                        OutlinedButton(onClick={ go(Page.SETTINGS) }) { Text("Settings") }
                    }
                }
                Page.PAIR -> {
                    PageHeader("Pair devices", { back() }, "${state.peers.size}/4 Active")
                    KCard {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Shared audio group", style=MaterialTheme.typography.titleMedium)
                                Text("Up to 4 peers can listen together.", style=MaterialTheme.typography.bodySmall)
                            }
                            Button(onClick=onScan) { Glyph("bluetooth", MaterialTheme.colorScheme.onPrimary, Modifier.size(18.dp)); Text(" Scan") }
                        }
                    }
                    KCard {
                        Text("Audio output", style=MaterialTheme.typography.titleMedium)
                        Text("Use the system output selector to choose routes supported by your phone.",
                            style=MaterialTheme.typography.bodySmall)
                        Text("System selector: " + if (android.os.Build.VERSION.SDK_INT >= 34)
                            "Android 14 API" else "Bluetooth settings fallback", style=monoStyle)
                        if (capabilities != null) {
                            Text("Bluetooth outputs reported: " + capabilities.connectedOutputs.size, style=monoStyle)
                            Text("LE broadcast: " + capabilities.leBroadcast, style=MaterialTheme.typography.bodySmall)
                        }
                        Button(onClick=onOutput) { Text("Open output selector") }
                        OutlinedButton(onClick=onTone, enabled=!state.playing) { Text("Play test tone") }
                        Text("Pause playback first, then listen for the tone on the selected output.",
                            style=MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick={ go(Page.GROUP) }) { Text("Manage listening group") }
                    SectionTitle("Connected", "${bt.connected.size} Bluetooth")
                    if (!bt.permitted) {
                        KCard(low=true) {
                            Text("Allow Bluetooth access to see devices.")
                            Button(onClick=onScan) { Text("Allow and scan") }
                            TextButton(onClick=onAppSettings) { Text("App settings") }
                        }
                    } else if (!bt.enabled) {
                        KCard(low=true) { Text("Bluetooth is off."); Button(onClick=onScan) { Text("Turn on Bluetooth") } }
                    } else if (bt.connected.isEmpty()) {
                        KCard(low=true) { Text("No Bluetooth audio devices connected.") }
                    }
                    bt.connected.forEach { device ->
                        DeviceRow(device, "Manage", onBluetoothSettings)
                    }
                    SectionTitle("Available nearby", if (bt.scanning) "Scanning" else "")
                    if (bt.devices.isEmpty()) KCard(low=true) {
                        Text(if (bt.scanning) "Looking for discoverable devices…" else "Scan to find nearby devices.")
                    }
                    bt.devices.forEach { device ->
                        DeviceRow(device, if (device.bonded) "Manage" else "Pair",
                            if (device.bonded) onBluetoothSettings else { { onPair(device) } })
                    }
                    if (capabilities != null) Text("LE broadcast capability: " + capabilities.leBroadcast, style=MaterialTheme.typography.bodySmall)
                    Text("Android controls audio routing. Use Bluetooth settings to connect or disconnect an audio device.",
                        style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick=onBluetoothSettings) { Text("Open Bluetooth settings") }
                    TextButton(onClick=onDiagnostics) { Text("Copy diagnostics") }
                }
                Page.GROUP -> {
                    PageHeader("Listening group", { back() })
                    KCard {
                        Text("Shared audio group", style=MaterialTheme.typography.titleMedium)
                        Text("One host and up to three receiver phones on the same local network.")
                        when (state.mode) {
                            GroupMode.HOST -> {
                                Text("Hosting at", style=MaterialTheme.typography.labelLarge)
                                Text(state.address.ifEmpty { "Starting…" }, style=monoStyle)
                                Text("Share this address with the other phones.")
                                Button(onClick={ service?.endGroup() }) { Text("End group") }
                            }
                            GroupMode.RECEIVER, GroupMode.JOINING -> {
                                Text(if (state.mode == GroupMode.JOINING) "Joining and copying audio…" else "Connected to host")
                                Button(onClick={ service?.endGroup() }) { Text("Leave group") }
                            }
                            GroupMode.SOLO -> {
                                Text(if (state.hasTrack) "Ready to share: " + state.title else "Choose a local audio file first.")
                                if (!state.hasTrack) Button(onClick={ go(Page.SOURCE) }) { Text("Choose audio") }
                                Button(onClick={ service?.startHost() }, enabled=state.hasTrack && !state.loading) { Text("Create group") }
                            }
                        }
                    }
                    if (state.mode == GroupMode.SOLO) {
                        var address by rememberSaveable { mutableStateOf("") }
                        KCard {
                            Text("Join a group", style=MaterialTheme.typography.titleMedium)
                            OutlinedTextField(value=address, onValueChange={ address=it }, singleLine=true,
                                label={ Text("Host address") }, placeholder={ Text("192.168.1.10:45831") }, modifier=Modifier.fillMaxWidth())
                            Button(onClick={ service?.join(address) }, enabled=address.isNotBlank()) { Text("Join group") }
                        }
                    }
                    if (state.mode == GroupMode.HOST) {
                        SectionTitle("Group members", "${state.peers.size}/4")
                        state.peers.forEach { peer ->
                            KCard {
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Text(peer.name, Modifier.weight(1f), style=MaterialTheme.typography.titleMedium)
                                    if (peer.id != 0) OutlinedButton(onClick={ service?.disconnect(peer.id) }) { Text("Disconnect") }
                                    else Text("Host", style=MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    Text("Files are copied to each receiver before playback. Keep Kord open during joining.",
                        style=MaterialTheme.typography.bodySmall)
                    TextButton(onClick={ go(Page.HELP) }) { Text("Connection help") }
                }
                Page.SOURCE -> {
                    PageHeader("Audio source", { back() })
                    KCard {
                        Row(horizontalArrangement=Arrangement.spacedBy(12.dp), verticalAlignment=Alignment.CenterVertically) {
                            Tile("wave", true)
                            Column(Modifier.weight(1f)) {
                                Text("Local audio", style=MaterialTheme.typography.titleMedium)
                                Text("Choose an audio file from your device.", style=MaterialTheme.typography.bodySmall)
                            }
                        }
                        Button(onClick={ onPick(); back() }, enabled=state.mode != GroupMode.RECEIVER && state.mode != GroupMode.JOINING) { Text("Choose file") }
                        if (state.mode == GroupMode.HOST) Text("Choosing a new file ends the current group.")
                    }
                    Text("System audio and streaming apps are not available as sources in this version.",
                        style=MaterialTheme.typography.bodySmall)
                }
                Page.SETTINGS -> {
                    PageHeader("Settings", { back() })
                    SectionTitle("Appearance")
                    KCard {
                        listOf("System", "Light", "Dark").forEach { option ->
                            Row(Modifier.fillMaxWidth().clickable { onTheme(option) }, verticalAlignment=Alignment.CenterVertically) {
                                RadioButton(selected=theme == option, onClick={ onTheme(option) })
                                Text(option, Modifier.padding(start=8.dp))
                            }
                        }
                    }
                    SectionTitle("Support")
                    OutlinedButton(onClick={ go(Page.HELP) }) { Text("Connection help") }
                    OutlinedButton(onClick=onBluetoothSettings) { Text("Bluetooth settings") }
                    OutlinedButton(onClick=onAppSettings) { Text("App permissions") }
                }
                Page.HELP -> {
                    PageHeader("Connection help", { back() })
                    KCard {
                        Text("Bluetooth", style=MaterialTheme.typography.titleMedium)
                        Text("Pair each headset in Android settings. Android chooses the active output for each phone.")
                        Text("Group listening", style=MaterialTheme.typography.titleMedium)
                        Text("Connect phones to the same Wi-Fi. Some networks isolate devices; use a network that allows local connections.")
                        Text("Sync offset", style=MaterialTheme.typography.titleMedium)
                        Text("Adjust each receiver by 5 ms steps. Positive values delay that receiver. Bluetooth output latency can vary and is not measured by Kord.")
                    }
                }
            }
            if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
    state.message?.let { message ->
        AlertDialog(onDismissRequest={ service?.clearMessage() }, title={ Text("Kord") }, text={ Text(message) },
            confirmButton={ TextButton(onClick={ service?.clearMessage() }) { Text("OK") } })
    }
}

private fun ordinal(n: Int) = when(n) { 2 -> "2nd"; 3 -> "3rd"; else -> "4th" }
private fun offsetText(n: Int) = (if (n >= 0) "+" else "") + n + " ms"
private fun timestamp(ms: Long) = "%02d:%02d".format(ms / 60000, ms / 1000 % 60)

@Composable private fun PageHeader(title: String, back: () -> Unit, badge: String = "") {
    Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
        GlyphButton("back", "Back", back)
        Text(title, Modifier.weight(1f).padding(start=8.dp), style=MaterialTheme.typography.titleLarge)
        if (badge.isNotEmpty()) StatusChip(badge, "bluetooth")
    }
}
@Composable private fun PlayerCard(s: PlayerState, onPlay: () -> Unit, onMute: () -> Unit,
                                    onSource: () -> Unit, onSeek: (Long) -> Unit, onStop: () -> Unit) {
    KCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Tile("wave", true)
            Column(Modifier.weight(1f).clickable(onClick=onSource)) {
                Text("Local audio", style=MaterialTheme.typography.titleLarge)
                Text(s.title + (if (s.artist.isBlank()) "" else " · " + s.artist), style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (s.mode == GroupMode.RECEIVER) "Receiving from host" else
                    if (s.playing) "Playing to ${s.peers.size} peers" else "Ready to listen",
                    style=monoStyle, color=MaterialTheme.colorScheme.primary)
            }
            GlyphButton(if (s.playing) "pause" else "play", if (s.playing) "Pause" else "Play",
                onPlay, primary=true, enabled=s.mode != GroupMode.RECEIVER && s.mode != GroupMode.JOINING)
        }
        if (s.hasTrack) {
            KordSlider(value=s.position.toFloat().coerceIn(0f, s.duration.coerceAtLeast(1).toFloat()),
                onValueChange={ onSeek(it.toLong()) }, valueRange=0f..s.duration.coerceAtLeast(1).toFloat(),
                enabled=s.duration > 0 && s.mode != GroupMode.RECEIVER)
            Text(timestamp(s.position) + " / " + timestamp(s.duration), style=monoStyle)
        }
        HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
            Glyph("layers", MaterialTheme.colorScheme.onSurfaceVariant, Modifier.size(16.dp))
            Text(" Background playback", Modifier.weight(1f), style=MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick=onMute, enabled=s.mode != GroupMode.RECEIVER,
                contentPadding=PaddingValues(horizontal=10.dp)) {
                Text(if (s.peers.all { it.muted }) "Unmute all" else "Mute all", style=MaterialTheme.typography.labelSmall)
            }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            TextButton(onClick=onSource) { Text(if (s.hasTrack) "Change source" else "Choose audio") }
            if (s.hasTrack && s.mode != GroupMode.RECEIVER) TextButton(onClick=onStop) { Text("Stop") }
        }
    }
}
@Composable private fun PeerCard(p: ListenerPeer, mode: GroupMode, service: PlaybackService?, capabilities: RoutingCapabilities?) {
    var expanded by rememberSaveable(p.id) { mutableStateOf(false) }
    val controls = mode != GroupMode.RECEIVER && mode != GroupMode.JOINING
    KCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Tile("phone")
            Column(Modifier.weight(1f)) {
                Text(p.name, style=MaterialTheme.typography.titleMedium)
                Text(if (p.id == 0) (capabilities?.connectedOutputs?.firstOrNull()?.let { "Bluetooth connected · " + it } ?: "This phone · Local output") else "Receiver phone · Connected",
                    style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(onClick={ expanded = !expanded }, shape=CircleShape,
                color=if (expanded) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceContainer,
                border=androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Text(offsetText(p.offset), Modifier.padding(horizontal=10.dp, vertical=8.dp), style=monoStyle)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
            GlyphButton(if (p.muted) "mute" else "volume", if (p.muted) "Unmute" else "Mute",
                { service?.mute(p.id) }, enabled=controls)
            KordSlider(value=p.volume, onValueChange={ service?.volume(p.id, it) }, modifier=Modifier.weight(1f),
                enabled=controls && !p.muted)
            Text("${(p.volume * 100).roundToInt()}%", style=monoStyle)
        }
        AnimatedVisibility(expanded, enter=expandVertically(), exit=shrinkVertically()) {
            Column {
                HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text("Audio sync offset", Modifier.weight(1f), style=MaterialTheme.typography.labelSmall)
                    if (p.id != 0 && controls) TextButton(onClick={ service?.offset(p.id, 0) }) { Text("Reset 0 ms") }
                }
                if (p.id == 0 && mode != GroupMode.RECEIVER) Text("Host timeline is the reference.",
                    style=MaterialTheme.typography.bodySmall)
                else Row(verticalAlignment=Alignment.CenterVertically) {
                    KordSlider(value=p.offset.toFloat(), onValueChange={ service?.offset(p.id, (it / 5).roundToInt() * 5) },
                        valueRange=-100f..100f, steps=39, accent=true, enabled=controls, modifier=Modifier.weight(1f))
                    Text(offsetText(p.offset), style=monoStyle)
                }
            }
        }
    }
}
@Composable private fun DeviceRow(d: AudioDevice, action: String, onClick: () -> Unit) {
    KCard(low=d.status != "Connected in Android") {
        Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Tile("headphones")
            Column(Modifier.weight(1f)) {
                Text(d.name, style=MaterialTheme.typography.titleMedium)
                Text(d.status, style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (action == "Pair") Button(onClick=onClick, contentPadding=PaddingValues(horizontal=10.dp)) { Text(action) }
            else OutlinedButton(onClick=onClick, contentPadding=PaddingValues(horizontal=10.dp)) { Text(action) }
        }
    }
}
