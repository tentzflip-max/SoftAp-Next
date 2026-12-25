package dev.softaphelper.next

import android.content.SharedPreferences
import androidx.compose.runtime.*
import io.github.libxposed.service.*
import kotlinx.coroutines.*

object ConfigRepository : XposedServiceHelper.OnServiceListener {
    private val main = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var service: XposedService? = null
    private var prefs: SharedPreferences? = null
    var values by mutableStateOf(emptyMap<String, String>())
        private set

    var connected by mutableStateOf(false)
    var busy by mutableStateOf(false)
    var framework by mutableStateOf("")
    var scope by mutableStateOf(listOf<String>())
    var targets by mutableStateOf(listOf<String>())
    var activation by mutableIntStateOf(R.string.connected)

    init {
        XposedServiceHelper.registerListener(this)
    }

    override fun onServiceBind(s: XposedService) {
        main.launch {
            service = s
            refresh()
        }
    }

    override fun onServiceDied(s: XposedService) {
        main.launch { if (service === s) disconnect() }
    }

    private fun disconnect() {
        connected = false
        activation = R.string.connected
        values = emptyMap()
        service = null
        prefs = null
        framework = ""
        targets = emptyList()
        scope = emptyList()
    }

    fun refresh() {
        val s = service ?: return
        if (busy) return
        main.launch {
            try {
                val remote = withContext(Dispatchers.IO) { s.getRemotePreferences("settings") }
                if (service !== s || busy) return@launch
                framework = "${s.frameworkName} ${s.frameworkVersion} · API ${s.apiVersion}"
                scope = s.scope
                val loaded = runCatching { s.runningTargets }.getOrDefault(emptyList())
                targets = loaded.map { it.processName + " · " + it.state.name }
                val ready =
                    loaded
                        .filter { it.state == HookedTarget.State.UP_TO_DATE }
                        .map { it.processName }
                activation =
                    when {
                        ready.isEmpty() -> R.string.connected
                        ready.any { Rules.systemProcess(it) } &&
                            (android.os.Build.VERSION.SDK_INT == 30 &&
                                scope.none { it in Rules.PACKAGES } ||
                                ready.any {
                                    it.contains("networkstack") || it in Rules.PACKAGES
                                }) -> R.string.active
                        else -> R.string.partial
                    }
                prefs = remote
                values = remote.all.mapValues { it.value.toString() }
                connected = true
            } catch (_: Exception) {
                if (service === s) disconnect()
            }
        }
    }

    fun save(changes: Map<String, String>, reset: Boolean, done: (Boolean) -> Unit) {
        val remote = prefs ?: return done(false)
        if (busy) return
        busy = true
        main.launch {
            val success =
                withContext(Dispatchers.IO) {
                    runCatching {
                            val editor = remote.edit()
                            if (reset) editor.clear()
                            changes.forEach { (k, v) -> editor.putString(k, v) }
                            editor.commit()
                        }
                        .getOrDefault(false)
                } && prefs === remote
            // A failed commit may already have updated libxposed's in-memory copy.
            if (success) values = if (reset) emptyMap() else values + changes
            else if (prefs === remote) disconnect()
            busy = false
            done(success)
        }
    }
}
