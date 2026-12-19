package com.yungsamd17.singlenote.util

import android.os.StrictMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The harness must never touch a release process, and a debug process must get
 * both policies. The policies have no public getters, so the tests compare
 * their string form and the installed instances with StrictMode's defaults.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StrictModeHarnessTest {

    @After
    fun resetPolicies() {
        StrictMode.setThreadPolicy(StrictMode.ThreadPolicy.LAX)
        StrictMode.setVmPolicy(StrictMode.VmPolicy.LAX)
    }

    @Test
    fun releaseBuildsKeepTheCurrentPolicy() {
        val threadPolicy = StrictMode.getThreadPolicy().toString()
        val vmPolicy = StrictMode.getVmPolicy().toString()

        StrictModeHarness.install(debug = false)

        assertEquals(threadPolicy, StrictMode.getThreadPolicy().toString())
        assertEquals(vmPolicy, StrictMode.getVmPolicy().toString())
    }

    @Test
    fun debugBuildsInstallBothPolicies() {
        StrictMode.setThreadPolicy(StrictMode.ThreadPolicy.LAX)
        StrictMode.setVmPolicy(StrictMode.VmPolicy.LAX)

        StrictModeHarness.install(debug = true)

        assertNotSame(StrictMode.ThreadPolicy.LAX, StrictMode.getThreadPolicy())
        assertNotSame(StrictMode.VmPolicy.LAX, StrictMode.getVmPolicy())
    }
}
