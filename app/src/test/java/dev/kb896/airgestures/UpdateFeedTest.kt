package dev.kb896.airgestures

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateFeedTest {
    @Test fun onlyTheOfficialPackageUsesTheOfficialUpdateFeed() {
        assertTrue(UpdateCheck.usesOfficialFeed("dev.kb896.airgestures"))
        assertFalse(UpdateCheck.usesOfficialFeed("dev.kb896.airgestures.android11"))
        assertFalse(UpdateCheck.usesOfficialFeed("dev.kb896.airgestures.debug"))
    }
}
