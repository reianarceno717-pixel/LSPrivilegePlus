package com.Night5449791.LSPrivilegePlus.shell

/**
 * Single authority for root manager families supported by the app's probe.
 *
 * `supportsKsudLateLoad` describes the prebuilt native handoff, not the manager
 * itself: only binaries exposing the ksud `late-load` CLI can complete fake mode.
 */
enum class RootProvider(
    val id: String,
    val packages: List<String>,
    val daemonLibs: List<String>,
    val daemonFallbacks: List<String>,
    val supportsKsudLateLoad: Boolean,
) {
    KERNELSU(
        "kernelsu",
        listOf(
            "me.weishu.kernelsu.pr",
            "me.weishu.kernelsu",
            "com.sukisu.ultra.pr",
            "com.sukisu.ultra",
            "com.sukisu.nova.pr",
            "com.sukisu.nova",
            "com.resukisu.resukisu",
            "org.bakasu.bakasu",
            "com.kowx712.supermanager",
        ),
        listOf("libksud.so"),
        listOf("/data/adb/ksu/bin/ksud", "/data/local/tmp/ksud"),
        true,
    ),
    KERNELSU_NEXT(
        "kernelsu_next",
        listOf("com.rifsxd.ksunext"),
        listOf("libksud.so"),
        listOf("/data/adb/ksu/bin/ksud", "/data/local/tmp/ksud"),
        true,
    ),
    APATCH(
        "apatch",
        listOf("me.bmax.apatch"),
        listOf("libapd.so"),
        listOf("/data/adb/apd", "/data/local/tmp/apd"),
        false,
    ),
    MAGISK(
        "magisk",
        listOf("com.topjohnwu.magisk"),
        emptyList(),
        listOf("/data/adb/magisk/magisk", "/sbin/magisk"),
        false,
    ),
    ;

    companion object {
        fun fromId(id: String?): RootProvider? = entries.firstOrNull { it.id == id }

        val ALL_PACKAGES: List<String> = entries.flatMap { it.packages }.distinct()
    }
}

data class RootManagerCandidate(
    val provider: RootProvider,
    val packageName: String,
    val daemonPath: String?,
    val debugInfo: String = "",
)

data class RootProbe(
    val candidates: List<RootManagerCandidate>,
    val selectedPackage: String?,
    val ksuDir: Boolean,
    val staged: String,
) {
    val selected: RootManagerCandidate? =
        candidates.firstOrNull { it.packageName == selectedPackage }
}
