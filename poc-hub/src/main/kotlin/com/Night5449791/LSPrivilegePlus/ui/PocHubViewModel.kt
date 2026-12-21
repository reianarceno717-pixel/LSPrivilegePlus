package com.Night5449791.LSPrivilegePlus.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.Night5449791.LSPrivilegePlus.BuildConfig
import com.Night5449791.LSPrivilegePlus.autojail.AutoJailbreak
import com.Night5449791.LSPrivilegePlus.data.PoC
import com.Night5449791.LSPrivilegePlus.data.ShellPaths
import com.Night5449791.LSPrivilegePlus.shell.RootProbe
import com.Night5449791.LSPrivilegePlus.shell.ShellRunner
import com.Night5449791.LSPrivilegePlus.shell.ShizukuState
import com.Night5449791.LSPrivilegePlus.update.UpdateChecker
import rikka.shizuku.Shizuku

data class UiState(
    val shizuku: ShizukuState = ShizukuState.NOT_RUNNING,
    val root: RootProbe? = null,
    val runningId: String? = null,
    val runningPreset: String? = null,
    val logs: List<String> = emptyList(),
    val results: Map<String, String> = emptyMap(),
    val update: UpdateChecker.Release? = null,
    val autoJailEnabled: Boolean = false,
    val autoJailStatus: String = "",
)

class PocHubViewModel(app: Application) : AndroidViewModel(app) {
    private val runner = ShellRunner(app)
    private val prefs = app.getSharedPreferences("lspplus_prefs", Application.MODE_PRIVATE)
    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()

    private val binderListener = Shizuku.OnBinderReceivedListener { refresh() }
    private val deadListener = Shizuku.OnBinderDeadListener { refresh() }
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, _ -> refresh() }

    private var autoJailRunning = false

    init {
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderListener)
            Shizuku.addBinderDeadListener(deadListener)
            Shizuku.addRequestPermissionResultListener(permissionListener)
        }
        refresh()
        checkForUpdate()
        maybeAutoJailbreak()
    }

    fun setAutoJailEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(AutoJailbreak.KEY_ENABLED, enabled).apply()
        _state.update { it.copy(autoJailEnabled = enabled) }
        if (enabled) maybeAutoJailbreak(force = true)
    }

    /**
     * Runs the exploit automatically once Shizuku is ready. Guarded by a
     * once-per-boot marker so re-opening the app does not re-run it.
     */
    fun maybeAutoJailbreak(force: Boolean = false): Job = viewModelScope.launch {
        val enabled = prefs.getBoolean(AutoJailbreak.KEY_ENABLED, false)
        _state.update {
            it.copy(
                autoJailEnabled = enabled,
                autoJailStatus = AutoJailbreak.status(getApplication()),
            )
        }
        if (!enabled || autoJailRunning) return@launch
        if (state.value.shizuku != ShizukuState.READY) return@launch
        if (!force && AutoJailbreak.alreadyRanThisBoot(getApplication())) return@launch
        val probe = state.value.root
        if (!AutoJailbreak.isUsable(probe)) {
            _state.update { it.copy(autoJailStatus = "failed: no usable root manager") }
            return@launch
        }
        autoJailRunning = true
        _state.update { it.copy(runningId = "auto", runningPreset = "exploit_root") }
        val outcome = runCatching {
            AutoJailbreak.run(
                getApplication(),
                runner,
                onLog = ::append,
                force = force,
            )
        }.getOrElse { AutoJailbreak.Outcome(false, "failed: ${it.message}") }
        append("[hub] auto jailbreak: ${outcome.message}")
        _state.update {
            it.copy(
                autoJailStatus = outcome.message,
                runningId = null,
                runningPreset = null,
            )
        }
        autoJailRunning = false
        refresh()
    }

    fun refresh(): Job = viewModelScope.launch {
        val shizuku = runner.state()
        val selected = prefs.getString(KEY_MANAGER, "").orEmpty().ifBlank { null }
        val probe = if (shizuku == ShizukuState.READY) runner.probe(selected) else null
        // Startup handoff: stage files for the chosen manager so every PoC can
        // launch root through it without extra user interaction.
        probe?.selected?.let { runner.stageManager(it) }
        _state.update { it.copy(shizuku = shizuku, root = probe) }
        if (shizuku == ShizukuState.READY) maybeAutoJailbreak()
    }

    fun selectManager(packageName: String?) {
        prefs.edit().putString(KEY_MANAGER, packageName.orEmpty()).apply()
        refresh()
    }

    /** Check GitHub releases; `manual` logs the outcome for a user-triggered check. */
    fun checkForUpdate(manual: Boolean = false) = viewModelScope.launch {
        val release = UpdateChecker.latest()
        if (release == null) {
            if (manual) append("[hub] update check failed")
            return@launch
        }
        val newer = UpdateChecker.isNewer(
            release.version,
            UpdateChecker.parseVersion(BuildConfig.VERSION_NAME),
        )
        if (manual) {
            append(
                if (newer) {
                    "[hub] update available: ${release.tag}"
                } else {
                    "[hub] up to date (${BuildConfig.VERSION_NAME})"
                },
            )
        }
        _state.update { it.copy(update = if (newer) release else null) }
    }

    fun openUpdate() {
        val release = state.value.update ?: return
        UpdateChecker.openRelease(getApplication(), release)
    }

    fun requestPermission() = runner.requestPermission()

    fun clearLogs() = _state.update { it.copy(logs = emptyList()) }

    fun run(poc: PoC, preset: PoC.Preset) = viewModelScope.launch {
        if (state.value.shizuku != ShizukuState.READY) {
            append("[hub] Shizuku is not ready")
            return@launch
        }
        _state.update {
            it.copy(runningId = poc.id, runningPreset = preset.key, logs = emptyList())
        }
        runCatching {
            val binaryName = poc.binaryAsset.substringAfterLast('/')
            runner.installAsset(poc.binaryAsset, "${ShellPaths.BIN_DIR}/$binaryName")
            if (preset.writesManagerFiles) {
                val manager = state.value.root?.selected
                    ?: error("No supported root manager detected")
                if (manager.daemonPath == null) {
                    if (manager.debugInfo.isNotBlank()) {
                        manager.debugInfo.lineSequence().forEach { append("[diag] $it") }
                    }
                    error("No daemon binary found for ${manager.packageName}")
                }
                runner.stageManager(manager)
                if (!manager.provider.supportsKsudLateLoad) {
                    append("[hub] ${manager.provider.id} cannot complete ksud late-load with this binary")
                }
            }
            val argv = mutableListOf("${ShellPaths.BIN_DIR}/$binaryName")
            argv += preset.args
            val env = preset.env + mapOf("TMPDIR" to ShellPaths.WORK_DIR)
            val code = runner.run(argv, env, timeoutMs = preset.timeoutMs, onLog = ::append)
            val ok = poc.finishMarker?.let { marker ->
                state.value.logs.any { it.contains(marker) }
            } ?: (code == 0)
            val result = when {
                ok -> "OK"
                code == -99 -> "TIMEOUT"
                else -> "exit=$code"
            }
            _state.update { s ->
                s.copy(results = s.results + ("${poc.cve}/${preset.key}" to result))
            }
        }.onFailure { append("[hub] ${it.message}") }
        _state.update { it.copy(runningId = null, runningPreset = null) }
    }

    private fun append(line: String) = _state.update { s ->
        s.copy(logs = (s.logs + line).takeLast(2000))
    }

    override fun onCleared() {
        runCatching {
            Shizuku.removeBinderReceivedListener(binderListener)
            Shizuku.removeBinderDeadListener(deadListener)
            Shizuku.removeRequestPermissionResultListener(permissionListener)
        }
        super.onCleared()
    }

    companion object {
        private const val KEY_MANAGER = "root_manager_package"
    }
}
