package com.yungsamd17.singlenote.util

import android.os.StrictMode
import com.yungsamd17.singlenote.BuildConfig

/**
 * Debug-only StrictMode harness: logs main-thread disk/network work and
 * leaked resources so jank and leaks show up in logcat while developing.
 *
 * Release builds return before touching the policy (R8 strips the rest), so
 * shipping behavior never changes. Violations are logged, never fatal: this
 * is a harness for finding jank, not a new crash source.
 *
 * The policy is explicit instead of `detectAll()`: the VM "all" set also
 * flags untagged sockets and unsafe intent launches, which the app's normal
 * update check and share-sheet handling trigger, drowning the real findings.
 */
object StrictModeHarness {

    /** Installs the policy. [debug] is a parameter so tests cover both paths. */
    fun install(debug: Boolean = BuildConfig.DEBUG) {
        if (!debug) return
        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder()
                .detectDiskReads()
                .detectDiskWrites()
                .detectNetwork()
                .detectCustomSlowCalls()
                .detectUnbufferedIo()
                .penaltyLog()
                .build(),
        )
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder()
                .detectActivityLeaks()
                .detectLeakedClosableObjects()
                .detectLeakedRegistrationObjects()
                .detectFileUriExposure()
                .penaltyLog()
                .build(),
        )
    }
}
