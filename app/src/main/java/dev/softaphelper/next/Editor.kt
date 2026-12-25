package dev.softaphelper.next

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import dev.softaphelper.next.ConfigRepository as repo
import dev.softaphelper.next.R.string as S
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun Editor(
    id: Int,
    p: SharingProfile?,
    close: () -> Unit,
    theme: (Int) -> Unit,
    save: (Map<String, String>, Boolean) -> Unit,
) {
    val context = LocalContext.current
    val initial = rememberSaveable {
        when (id) {
            S.gateway -> gateway(p!!)
            S.mode -> repo.values["mac"].orEmpty()
            S.width -> repo.values["width"] ?: "320"
            S.channels -> repo.values["channels"] ?: Rules.DEFAULT_CHANNELS
            else -> ""
        }
    }
    val original = rememberSaveable { repo.values["macMode"] ?: "system" }
    var mode by rememberSaveable { mutableStateOf(original) }
    var value by rememberSaveable { mutableStateOf(initial) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    fun exit() {
        if (repo.busy) return
        if (confirm) confirm = false
        else if (initial != value || original != mode) confirm = true else close()
    }
    val invalid =
        when {
            id == S.gateway && !SharingProfile.isValidAddress(value) -> S.invalid
            id == S.mode && mode == "fixed" && !Rules.validMac(value) -> S.invalid_mac
            id == S.channels && Rules.channels(value).isEmpty() -> S.invalid_channels
            else -> 0
        }
    Dialog(
        onDismissRequest = ::exit,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier.fillMaxSize()
                .imePadding()
                .clickable(interactionSource = null, indication = null) { exit() }
                .padding(12.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                Modifier.widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .background(colors.surface, RoundedCornerShape(28.dp))
                    .clickable(interactionSource = null, indication = null) {}
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(str(if (confirm) S.dirty else id), fontSize = 21.sp, color = colors.onSurface)
                @Composable
                fun choice(text: String, selected: Boolean = false, action: () -> Unit) {
                    Text(
                        text + (if (selected) "   ✓" else ""),
                        Modifier.clipShape()
                            .clickable(onClick = action)
                            .padding(horizontal = 15.dp, vertical = 13.dp),
                        color = if (selected) colors.primary else colors.onSurface,
                        fontSize = 16.sp,
                    )
                }
                if (!confirm) {
                    when (id) {
                        S.licenses ->
                            Text(
                                remember {
                                    listOf("LICENSE", "Apache-2.0.txt").joinToString("\n\n") { f ->
                                        context.assets.open(f).bufferedReader().use {
                                            it.readText()
                                        }
                                    }
                                },
                                color = colors.onSurface,
                            )
                        S.appearance ->
                            listOf(S.system, S.light, S.dark).forEachIndexed { i, res ->
                                choice(str(res)) { theme(i) }
                            }
                        S.reset -> Text(str(S.confirm), color = colors.onSurface)
                        S.restore -> Text(p!!.defaultIp, color = colors.primary)
                        S.mode ->
                            listOf("system" to S.system, "fixed" to S.fixed, "random" to S.random)
                                .forEach { (m, r) -> choice(str(r), m == mode) { mode = m } }
                        S.width ->
                            FlowRow {
                                listOf("20", "40", "80", "160", "320").forEach { w ->
                                    choice("$w MHz", value == w) { value = w }
                                }
                            }
                    }
                    if (id == S.gateway || id == S.channels || id == S.mode && mode == "fixed") {
                        BasicTextField(
                            value,
                            { value = it.trim().take(96) },
                            Modifier.fillMaxWidth().clipShape().padding(16.dp),
                            textStyle = TextStyle(color = colors.onSurface, fontSize = 19.sp),
                            cursorBrush = SolidColor(colors.primary),
                            singleLine = true,
                        )
                        if (invalid != 0) Text(str(invalid), color = colors.error)
                        if (id == S.gateway) {
                            Text(
                                str(S.subnet) + "  " + SharingProfile.subnetLabel(value),
                                color = colors.primary,
                            )
                            Text(str(S.presets), color = colors.onSurfaceVariantSummary)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                (profiles.map { it.defaultIp } +
                                        listOf("192.168.1.1", "172.20.10.1", "172.31.10.1"))
                                    .forEach { ip -> choice(ip, value == ip) { value = ip } }
                            }
                        } else if (id == S.mode)
                            choice(str(S.generate)) {
                                value =
                                    "02:" +
                                        List(5) { (0..255).random().toString(16).padStart(2, '0') }
                                            .joinToString(":")
                            }
                        else {
                            FlowRow {
                                ((36..64 step 4) + (100..144 step 4) + (149..177 step 4)).forEach {
                                    c ->
                                    val chosen = Rules.channels(value).toMutableSet()
                                    choice("$c", c in chosen) {
                                        if (!chosen.add(c)) chosen.remove(c)
                                        value = chosen.sorted().joinToString(",")
                                    }
                                }
                            }
                            choice(Rules.DEFAULT_CHANNELS) { value = Rules.DEFAULT_CHANNELS }
                            choice("36,40,44") { value = "36,40,44" }
                        }
                    }
                }
                val editable = id != S.appearance && id != S.licenses
                if (!repo.connected && editable)
                    Text(str(S.guide), color = colors.onSurfaceVariantSummary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    choice(str(S.cancel)) { exit() }
                    if (confirm) choice(str(S.discard)) { close() }
                    if (editable) {
                        val ready = repo.connected && !repo.busy && invalid == 0
                        Text(
                            str(S.save),
                            Modifier.background(
                                    if (ready) colors.primary else colors.disabledPrimary,
                                    RoundedCornerShape(24.dp),
                                )
                                .clickable(enabled = ready) {
                                    val change =
                                        when (id) {
                                            S.gateway -> mapOf(p!!.key to value)
                                            S.restore -> mapOf(p!!.key to p.defaultIp)
                                            S.mode ->
                                                mapOf(
                                                    "macMode" to mode,
                                                    "mac" to
                                                        if (mode == "fixed") value.lowercase()
                                                        else initial,
                                                )
                                            S.channels ->
                                                mapOf(
                                                    "channels" to
                                                        Rules.channels(value).joinToString(",")
                                                )
                                            S.width -> mapOf("width" to value)
                                            else -> emptyMap()
                                        }
                                    save(change, id == S.reset)
                                }
                                .padding(horizontal = 26.dp, vertical = 13.dp),
                            color = colors.onPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.clipShape() =
    background(colors.onSurface.copy(alpha = .06f), RoundedCornerShape(16.dp))
