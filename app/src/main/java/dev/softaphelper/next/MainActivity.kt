package dev.softaphelper.next

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.core.view.WindowCompat
import dev.softaphelper.next.ConfigRepository as repo
import dev.softaphelper.next.R.string as S
import java.text.DateFormat
import java.util.Date
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val local = getSharedPreferences("display", MODE_PRIVATE)
        setContent {
            var style by remember { mutableIntStateOf(local.getInt("style", 0)) }
            val dark = if (style == 0) isSystemInDarkTheme() else style == 2
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            MiuixTheme(
                colors =
                    if (dark)
                        darkColorScheme(
                            background = Color(0xff101113),
                            surfaceContainer = Color(0xff202124),
                        )
                    else lightColorScheme(background = Color(0xfff4f5f8))
            ) {
                Screen {
                    style = it
                    local.edit().putInt("style", it).apply()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        repo.refresh()
    }
}

val profiles = SharingProfile.values()
private val appearance =
    mapOf(
        SharingProfile.WIFI to (S.wifi to Color(0xff387dff)),
        SharingProfile.USB to (S.usb to Color(0xff18ac96)),
        SharingProfile.BLUETOOTH to (S.bt to Color(0xff8264ef)),
        SharingProfile.ETHERNET to (S.eth to Color(0xfff29b36)),
        SharingProfile.P2P to (S.direct to Color(0xff07a9d6)),
    )
val colors
    @Composable get() = MiuixTheme.colorScheme

fun gateway(p: SharingProfile) = repo.values[p.key] ?: p.defaultIp

@Composable
private fun Symbol(i: Int) {
    val tint = appearance.getValue(profiles[i]).second
    Canvas(
        Modifier.size(42.dp)
            .background(tint.copy(alpha = .13f), RoundedCornerShape(14.dp))
            .padding(9.dp)
    ) {
        val u = size.width / 24
        fun point(x: Int, y: Int) = Offset(x * u, y * u)
        fun line(x: Int, y: Int, a: Int, b: Int) =
            drawLine(tint, point(x, y), point(a, b), 2 * u, StrokeCap.Round)
        fun dot(x: Int, y: Int) = drawCircle(tint, 2 * u, point(x, y))
        when (profiles[i]) {
            SharingProfile.WIFI -> {
                for (r in listOf(8, 14)) drawArc(
                    tint,
                    225f,
                    90f,
                    false,
                    point(12 - r, 19 - r),
                    Size(2 * r * u, 2 * r * u),
                    style = Stroke(2 * u, cap = StrokeCap.Round),
                )
                dot(12, 19)
            }
            SharingProfile.USB -> {
                line(12, 3, 12, 19)
                line(9, 6, 12, 3)
                line(15, 6, 12, 3)
                dot(12, 20)
                line(5, 9, 5, 13)
                line(5, 13, 12, 16)
                line(12, 13, 19, 10)
                line(19, 10, 19, 7)
                dot(5, 9)
            }
            SharingProfile.BLUETOOTH -> {
                line(6, 7, 17, 17)
                line(17, 17, 11, 22)
                line(11, 22, 11, 2)
                line(11, 2, 17, 7)
                line(17, 7, 6, 17)
            }
            SharingProfile.ETHERNET -> {
                dot(12, 4)
                line(12, 4, 12, 11)
                line(4, 11, 20, 11)
                for (x in listOf(4, 12, 20)) {
                    line(x, 11, x, 18)
                    dot(x, 19)
                }
            }
            SharingProfile.P2P -> {
                line(3, 8, 20, 8)
                line(20, 8, 16, 4)
                line(21, 16, 4, 16)
                line(4, 16, 8, 20)
            }
        }
    }
}

@Composable
fun Item(
    title: String,
    summary: String = "",
    icon: Int? = null,
    checked: Boolean? = null,
    tone: Color = Color.Unspecified,
    click: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth()
            .then(if (click != null) Modifier.clickable(onClick = click) else Modifier)
            .heightIn(min = 60.dp)
            .padding(horizontal = 19.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (icon != null) Symbol(icon)
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
            if (summary.isNotBlank())
                Text(
                    summary,
                    Modifier.padding(top = 4.dp),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = if (tone == Color.Unspecified) colors.onSurfaceVariantSummary else tone,
                )
        }
        if (checked != null) Switch(checked, null, enabled = repo.connected && !repo.busy)
        else if (click != null) Text("›", fontSize = 25.sp, color = colors.onSurfaceVariantSummary)
    }
}

@Composable
fun Group(label: String, content: @Composable ColumnScope.() -> Unit) {
    if (label.isNotEmpty())
        Text(
            label,
            Modifier.padding(start = 16.dp, top = 22.dp, bottom = 8.dp),
            fontSize = 14.sp,
            color = colors.onBackgroundVariant,
        )
    Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, content = content)
}

@Composable
fun Screen(theme: (Int) -> Unit) {
    val ctx = LocalContext.current
    val records = remember { StatusProvider.records(ctx) }
    var data by remember { mutableStateOf(records.all.toMap()) }
    DisposableEffect(records) {
        val listener =
            SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
                data = records.all.toMap()
            }
        records.registerOnSharedPreferenceChangeListener(listener)
        onDispose { records.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    var page by rememberSaveable { mutableIntStateOf(-1) }
    var sheet by rememberSaveable { mutableIntStateOf(0) }
    val current = profiles.getOrNull(page)
    fun toast(id: Int) = Toast.makeText(ctx, id, Toast.LENGTH_SHORT).show()
    fun save(change: Map<String, String>, reset: Boolean = false) {
        repo.save(change, reset) { ok ->
            if (ok) {
                if (reset) theme(0)
                val pending = records.edit()
                profiles
                    .filter { reset || it.key in change }
                    .forEach { pending.putBoolean(it.statusKey("pending"), true) }
                pending.apply()
                sheet = 0
            }
            toast(if (ok) S.saved else S.failed)
        }
    }
    @Composable
    fun toggle(title: Int, key: String, info: String = "") {
        val on = repo.values[key] == "1"
        Item(
            str(title),
            info,
            checked = on,
            click =
                if (repo.connected && !repo.busy) ({ save(mapOf(key to if (on) "0" else "1")) })
                else null,
        )
    }
    BackHandler(page != -1 && sheet == 0) { page = -1 }
    Column(
        Modifier.fillMaxSize().background(colors.background).safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(page, Modifier.widthIn(max = 680.dp).fillMaxSize(), label = "navigation") {
            index ->
            val scroll = rememberScrollState()
            val compact by remember { derivedStateOf { scroll.value > 80 } }
            val p = profiles.getOrNull(index)
            val title = str(if (index == -1) S.app_name else appearance[p]?.first ?: S.settings)
            Column {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val backLabel = str(S.back)
                    if (index != -1)
                        Text(
                            "‹",
                            Modifier.semantics { contentDescription = backLabel }
                                .clickable { page = -1 }
                                .padding(horizontal = 16.dp),
                            fontSize = 38.sp,
                            color = colors.onBackground,
                        )
                    Text(
                        title,
                        Modifier.weight(1f).padding(start = 10.dp, top = 16.dp, bottom = 12.dp),
                        fontSize = (if (compact) 21 else 28).sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onBackground,
                    )
                    val settingsLabel = str(S.settings)

                    if (index == -1)
                        Text(
                            "⚙",
                            Modifier.semantics { contentDescription = settingsLabel }
                                .clickable { page = profiles.size }
                                .padding(10.dp),
                            fontSize = 26.sp,
                            color = colors.onBackground,
                        )
                }
                Column(
                    Modifier.verticalScroll(scroll)
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 36.dp)
                ) {
                    if (index == -1) {
                        Group("") {
                            Item(
                                str(if (repo.connected) repo.activation else S.offline),
                                repo.framework.ifEmpty { str(S.guide) },
                                tone =
                                    if (repo.activation == S.active) Color(0xff16aa75)
                                    else Color(0xffe18b26),
                            ) {
                                page = profiles.size
                            }
                        }
                        Group(str(S.networks)) {
                            profiles.forEachIndexed { i, profile ->
                                val actual = data[profile.statusKey("ip")] as? String ?: ""
                                val error = data[profile.statusKey("error")] as? String ?: ""
                                val note =
                                    when {
                                        !repo.connected -> ""
                                        data[profile.statusKey("pending")] == true ->
                                            " · " + str(S.pending)
                                        error == "missing" -> " · " + str(S.missing)
                                        error.isNotBlank() -> "  ·  " + str(S.fallback)
                                        actual.isEmpty() -> ""
                                        actual != gateway(profile) ->
                                            "  ·  " + str(S.last) + " " + actual
                                        else -> "  ·  " + str(S.last) + " ✓"
                                    }
                                Item(
                                    str(appearance.getValue(profile).first),
                                    if (repo.connected) gateway(profile) + note else "—",
                                    i,
                                    tone =
                                        if (
                                            error.isEmpty() ||
                                                !repo.connected ||
                                                data[profile.statusKey("pending")] == true
                                        )
                                            Color.Unspecified
                                        else Color(0xffe18b26),
                                ) {
                                    page = i
                                }
                                if (i < profiles.lastIndex)
                                    Box(
                                        Modifier.padding(start = 74.dp, end = 16.dp)
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(colors.onSurface.copy(alpha = .06f))
                                    )
                            }
                        }
                        Group(str(S.general)) {
                            toggle(S.metered, "metered", str(S.metered_hint))
                            Item(str(S.open)) {
                                if (
                                    listOf(
                                            "com.android.settings.WIFI_TETHER_SETTINGS",
                                            "android.settings.TETHER_SETTINGS",
                                            "android.settings.WIRELESS_SETTINGS",
                                        )
                                        .none {
                                            runCatching { ctx.startActivity(Intent(it)) }.isSuccess
                                        }
                                )
                                    toast(S.unsupported)
                            }
                        }
                    } else if (p != null && !repo.connected) {
                        Group("") { Item(str(S.offline), str(S.reconnect)) }
                    } else if (p != null) {
                        Group(str(S.network)) {
                            Item(str(S.gateway), gateway(p)) { sheet = S.gateway }
                            Item(str(S.subnet), SharingProfile.subnetLabel(gateway(p)))
                            Item(str(S.restore)) { sheet = S.restore }
                        }
                        Text(
                            str(
                                when (p) {
                                    SharingProfile.USB -> S.usb_hint
                                    SharingProfile.P2P -> S.p2p_hint
                                    else -> S.tip
                                }
                            ),
                            Modifier.padding(14.dp),
                            fontSize = 14.sp,
                            color = colors.onBackgroundVariant,
                        )
                        if (p == SharingProfile.WIFI) {
                            Group(str(S.mac)) {
                                val mode = repo.values["macMode"]
                                Item(
                                    str(S.mode),
                                    when (mode) {
                                        "fixed" -> repo.values["mac"].orEmpty()
                                        "random" -> str(S.random)
                                        else -> str(S.system)
                                    },
                                ) {
                                    sheet = S.mode
                                }
                            }
                            Group("5 GHz") {
                                toggle(S.lock, "lock")
                                AnimatedVisibility(repo.values["lock"] == "1") {
                                    Column {
                                        Item(
                                            str(S.channels),
                                            repo.values["channels"] ?: Rules.DEFAULT_CHANNELS,
                                        ) {
                                            sheet = S.channels
                                        }
                                        Item(
                                            str(S.width),
                                            (repo.values["width"] ?: "320") + " MHz",
                                        ) {
                                            sheet = S.width
                                        }
                                    }
                                }
                            }
                            Group("IPv6") { toggle(S.block, "ipv6", str(S.experimental)) }
                        }
                        Group(str(S.recent)) {
                            val stamp = data[p.statusKey("time")] as? Long
                            if (stamp == null) Item(str(S.empty))
                            else {
                                val error = data[p.statusKey("error")].toString()
                                Item(
                                    str(S.observed),
                                    data[p.statusKey("ip")].toString().ifEmpty { "—" },
                                )
                                Item(str(S.iface), data[p.statusKey("iface")].toString())
                                Item(
                                    str(S.time),
                                    DateFormat.getDateTimeInstance().format(Date(stamp)),
                                )
                                if (error.isNotEmpty())
                                    Item(
                                        str(if (error == "missing") S.missing else S.fallback),
                                        if (error.startsWith("conflict "))
                                            str(S.conflict) + " " + error.substringAfter(" ")
                                        else error,
                                        tone = colors.error,
                                    )
                            }
                        }
                    } else {
                        Group(str(S.general)) {
                            Item(str(S.appearance)) { sheet = S.appearance }
                            Item(str(S.reset)) { sheet = S.reset }
                        }
                        Group(str(S.framework)) {
                            Item(
                                repo.framework.ifBlank { str(S.offline) },
                                if (repo.connected) "" else str(S.guide),
                            )
                            Item(
                                str(S.scope),
                                repo.scope.joinToString("\n").ifEmpty { str(S.none) },
                            )
                            Item(
                                str(S.targets),
                                repo.targets.joinToString("\n").ifEmpty { str(S.none) },
                            )
                        }
                        Group(str(S.about)) {
                            Item(str(S.app_name) + " " + BuildConfig.VERSION_NAME, str(S.source))
                            Item(str(S.licenses), "MIT · Apache 2.0") { sheet = S.licenses }
                        }
                    }
                }
            }
        }
    }
    if (sheet != 0 && (repo.connected || current == null))
        Editor(
            sheet,
            current,
            { sheet = 0 },
            {
                theme(it)
                sheet = 0
            },
            ::save,
        )
}
