package com.vanillanahida.hoyogetnext

import com.vanillanahida.hoyogetnext.net.BackendApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionTest {
    @Test
    fun sameVersionIsNotNewer() = assertEquals(0, BackendApi.compareVersions("1.0.0", "1.0.0"))

    @Test
    fun patchIsNewer() = assertTrue(BackendApi.compareVersions("1.0.1", "1.0.0") > 0)

    @Test
    fun zeroLocalSeesNewerCloud() = assertTrue(BackendApi.compareVersions("1.0.0", "0.0.0") > 0)

    @Test
    fun stableIsNewerThanSameBeta() = assertTrue(BackendApi.compareVersions("1.0.0", "1.0.0-BETA") > 0)

    @Test
    fun newerBetaCoreIsNewer() = assertTrue(BackendApi.compareVersions("1.0.1-BETA", "1.0.0") > 0)

    @Test
    fun missingSegmentCountsAsZero() = assertTrue(BackendApi.compareVersions("1.1", "1.0.9") > 0)
}
