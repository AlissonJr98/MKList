package io.github.alissonjr98.mklist

import io.github.alissonjr98.mklist.domain.updater.UpdateChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlavorSetupUnitTest {

    @Test
    fun buildConfig_hasExpectedPackageAndValidVersionCode() {
        assertTrue(BuildConfig.APPLICATION_ID.startsWith("io.github.alissonjr98.mklist"))
        assertTrue(BuildConfig.VERSION_CODE >= 1)
    }

    @Test
    fun updateChannel_matchesActiveFlavorFlag() {
        val expected = if (BuildConfig.IS_GITHUB_FLAVOR) {
            UpdateChannel.GITHUB_RELEASES
        } else {
            UpdateChannel.GOOGLE_PLAY
        }
        assertEquals(
            if (BuildConfig.FLAVOR == "github") UpdateChannel.GITHUB_RELEASES else UpdateChannel.GOOGLE_PLAY,
            expected
        )
    }
}
