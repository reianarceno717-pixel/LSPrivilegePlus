package com.Night5449791.LSPrivilegePlus.shell

import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.Night5449791.LSPrivilegePlus.data.ShellPaths
import rikka.shizuku.Shizuku
import java.util.concurrent.TimeUnit

class ShellRunner(private val context: Context) {

    private val requestCode = 4901

    fun state(): ShizukuState = runCatching {
        if (!Shizuku.pingBinder() || Shizuku.getUid() != Process.SHELL_UID) {
            ShizukuState.NOT_RUNNING
        } else if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            ShizukuState.PERMISSION_REQUIRED
        } else {
            ShizukuState.READY
        }
    }.getOrDefault(ShizukuState.NOT_RUNNING)

    fun requestPermission() {
        if (Shizuku.pingBinder() &&
            Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED
        ) {
            Shizuku.requestPermission(requestCode)
        }
    }

    suspend fun installAsset(assetPath: String, destAbs: String, mode: String = "0755") =
        withContext(Dispatchers.IO) {
            val dir = destAbs.substringBeforeLast('/')
            val script = "mkdir -p '$dir' && cat > '$destAbs' && chmod $mode '$destAbs'"
            val process = ShizukuProcess.newProcess(arrayOf("sh", "-c", script), null, null)
            context.assets.open(assetPath).use { input ->
                process.outputStream.use { output -> input.copyTo(output, 64 * 1024) }
            }
            val code = process.waitFor()
            require(code == 0) { "installAsset($assetPath) exit=$code" }
        }

    suspend fun installText(text: String, destAbs: String) = withContext(Dispatchers.IO) {
        val dir = destAbs.substringBeforeLast('/')
        val script = "mkdir -p '$dir' && cat > '$destAbs'"
        val process = ShizukuProcess.newProcess(arrayOf("sh", "-c", script), null, null)
        process.outputStream.use { output ->
            output.write(text.trim().toByteArray())
            output.flush()
        }
        require(process.waitFor() == 0) { "installText($destAbs) failed" }
    }

    /** Prepare handoff files for any selected root manager before an exploit runs. */
    suspend fun stageManager(candidate: RootManagerCandidate) = withContext(Dispatchers.IO) {
        val daemon = candidate.daemonPath ?: return@withContext
        installText(candidate.packageName, "/data/local/tmp/su_manager_pkg")
        installText(daemon, "/data/local/tmp/ksud_path")
        installText(candidate.provider.id, "/data/local/tmp/root_provider")
        installText(daemon, "/data/local/tmp/root_daemon")
    }

    suspend fun run(
        argv: List<String>,
        env: Map<String, String> = emptyMap(),
        workDir: String = ShellPaths.WORK_DIR,
        timeoutMs: Long? = null,
        onLog: (String) -> Unit,
    ): Int = withContext(Dispatchers.IO) {
        val envp = env.map { (k, v) -> "$k=$v" }.toTypedArray().ifEmpty { null }
        val process = ShizukuProcess.newProcess(argv.toTypedArray(), envp, workDir)
        val readers = listOf(process.inputStream, process.errorStream).map { stream ->
            Thread({
                stream.bufferedReader(Charsets.UTF_8).useLines { lines ->
                    lines.forEach { line -> onLog(line) }
                }
            }, "poc-hub-log-reader").apply { isDaemon = true; start() }
        }
        val finished = if (timeoutMs != null) {
            process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
        } else {
            process.waitFor()
            true
        }
        if (!finished) {
            process.destroy()
            onLog("[hub] timeout after ${timeoutMs}ms; process destroyed")
        }
        readers.forEach { it.join(500) }
        if (!finished) -99 else process.exitValue()
    }

    suspend fun probe(selectedPackage: String? = null): RootProbe = withContext(Dispatchers.IO) {
        val installed = sh("pm list packages -3 | sed 's/^package://'")
            .lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toSet()

        val candidates = mutableListOf<RootManagerCandidate>()
        for (provider in RootProvider.entries) {
            for (packageName in provider.packages) {
                if (packageName !in installed) continue
                val resolved = resolveDaemon(provider, packageName)
                candidates += RootManagerCandidate(provider, packageName, resolved.first, resolved.second)
            }
            // A hidden manager can still expose its daemon at a well-known path.
            if (candidates.none { it.provider == provider }) {
                val fallback = provider.daemonFallbacks.firstOrNull { executable(it) }
                if (fallback != null && provider.packages.isNotEmpty()) {
                    candidates += RootManagerCandidate(provider, provider.packages.first(), fallback)
                }
            }
        }

        val ksuDir = sh("test -e /data/adb/ksu && echo yes || echo no").trim() == "yes"
        val staged = sh("ls /data/local/tmp/su_manager_pkg /data/local/tmp/ksud_path 2>/dev/null").trim()
        val selected = selectedPackage?.takeIf { tag -> candidates.any { it.packageName == tag } }
            ?: candidates.firstOrNull()?.packageName
        RootProbe(candidates, selected, ksuDir, staged)
    }

    private suspend fun resolveDaemon(provider: RootProvider, packageName: String): Pair<String?, String> {
        val candidates = linkedSetOf<String>()
        val nativeDir = runCatching {
            context.packageManager.getApplicationInfo(packageName, 0).nativeLibraryDir
        }.getOrNull()
        if (!nativeDir.isNullOrBlank()) {
            for (lib in provider.daemonLibs) {
                candidates += "$nativeDir/$lib"
            }
        }
        val apks = sh("pm path '$packageName' | sed 's/^package://'")
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toList()
        for (apk in apks) {
            val base = apk.substringBeforeLast('/')
            for (lib in provider.daemonLibs) {
                candidates += "$base/lib/arm64/$lib"
                candidates += "$base/lib/arm64-v8a/$lib"
                candidates += "$base/lib/$lib"
            }
        }
        candidates += provider.daemonFallbacks
        val found = candidates.firstOrNull { executable(it) }
        if (found != null) return found to ""
        if (provider.supportsKsudLateLoad) {
            val scanDirs = linkedSetOf<String>()
            if (!nativeDir.isNullOrBlank()) scanDirs += nativeDir
            for (apk in apks) {
                val base = apk.substringBeforeLast('/')
                scanDirs += "$base/lib/arm64"
                scanDirs += "$base/lib/arm64-v8a"
            }
            for (dir in scanDirs) {
                val obfuscated = sh(
                    "for f in \$(ls -S '$dir'/*.so 2>/dev/null); do " +
                        "case \"\${f##*/}\" in libadbroot.so|libkptools.so) continue;; esac; " +
                        "test -x \"\$f\" || continue; " +
                        "if \"\$f\" --help 2>&1 | grep -qiE 'late-load|ksud|sukisu|kernelsu'; then " +
                        "echo \"\$f\"; break; fi; done"
                ).lineSequence().firstOrNull()?.trim().orEmpty()
                if (obfuscated.isNotBlank()) return obfuscated to ""
            }
        }
        val base = apks.firstOrNull()?.substringBeforeLast('/').orEmpty()
        val lsLib = if (base.isNotBlank()) sh("ls -la '$base/lib/'* 2>&1").trim() else "(no pm path)"
        val diag = buildString {
            appendLine("nativeLibraryDir=${nativeDir ?: "(null)"}")
            appendLine("pm_path=${if (apks.isEmpty()) "(empty)" else apks.joinToString(",")}")
            appendLine("tried=${candidates.joinToString(",")}")
            appendLine("ls_lib=$lsLib")
        }.trim()
        return null to diag
    }

    private suspend fun executable(path: String): Boolean =
        sh("test -x '$path' && echo yes || echo no").trim() == "yes"

    private suspend fun sh(command: String): String = withContext(Dispatchers.IO) {
        runCatching {
            val process = ShizukuProcess.newProcess(arrayOf("sh", "-c", command), null, null)
            val output = process.inputStream.bufferedReader().use { it.readText() }
            process.waitFor()
            output
        }.getOrDefault("")
    }
}
