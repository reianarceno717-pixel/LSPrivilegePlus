package com.Night5449791.LSPrivilegePlus.data

object PocCatalog {
    val all = listOf(
        PoC(
            id = "98260",
            cve = "CVE-2026-98260",
            title = "POSIX CPU timer UAF",
            summary = "timer helper UAF → uid 0 shell; fake mode late-loads KernelSU.",
            risk = Risk.DANGEROUS,
            binaryAsset = "native/timer-z10x",
            presets = listOf(
                PoC.Preset(
                    key = "exploit_root",
                    label = "Exploit + Root",
                    args = listOf("fake"),
                    writesManagerFiles = true,
                    danger = true,
                    timeoutMs = 180_000,
                ),
            ),
            finishMarker = "[ksu] late-load rc=0",
            note = "Fake mode intentionally parks; a full reboot is the only clean cleanup. Run once per boot.",
        ),
    )
}

object ShellPaths {
    const val WORK_DIR = "/data/local/tmp/poc-hub"
    const val BIN_DIR = "$WORK_DIR/bin"
}
