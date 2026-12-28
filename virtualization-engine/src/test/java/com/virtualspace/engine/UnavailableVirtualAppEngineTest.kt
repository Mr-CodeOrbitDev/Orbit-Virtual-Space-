package com.virtualspace.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnavailableVirtualAppEngineTest {
    private val engine = UnavailableVirtualAppEngine()

    @Test
    fun runtimeReportsNotReadyUntilPorted() {
        val status = engine.status()

        assertEquals(EngineAvailability.NOT_PORTED, status.availability)
        assertFalse(status.canRunVirtualApps)
        assertTrue(status.detail.contains("Android 16"))
    }

    @Test
    fun virtualAppListIsEmptyWhenRuntimeIsUnavailable() {
        assertTrue(engine.installedApps().isEmpty())
    }

    @Test
    fun launchFailsClosedWithoutHostProfileFallback() {
        val result = engine.launch("com.example.sample")

        assertTrue(result is EngineOperationResult.Unsupported)
        assertTrue((result as EngineOperationResult.Unsupported).reason.contains("no host-profile fallback"))
    }

    @Test
    fun stopAndUninstallReportUnsupported() {
        assertTrue(engine.stop("com.example.sample") is EngineOperationResult.Unsupported)
        assertTrue(engine.uninstall("com.example.sample") is EngineOperationResult.Unsupported)
    }
}
