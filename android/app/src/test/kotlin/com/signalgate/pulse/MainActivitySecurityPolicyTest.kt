package com.signalgate.pulse

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MainActivitySecurityPolicyTest {

    @Test
    fun debugBuild_allowsSyntheticDesignCapture() {
        assertFalse(shouldApplySecureWindow(isDebugBuild = true))
    }

    @Test
    fun releaseLikeBuild_keepsSensitiveWindowSecure() {
        assertTrue(shouldApplySecureWindow(isDebugBuild = false))
    }
}
