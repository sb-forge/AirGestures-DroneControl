package dev.kb896.airgestures

import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test

class ProfileAvailabilityTest {
    private val app = "com.hand.bridge"
    private fun profiles() = ProfileList.fresh(emptyMap(), DialChoice.NONE.key)
        .added(mapOf("swipe_left" to Mappings.AUTOMATION), DialChoice.NONE.key).first
        .renamed("p2", "HandBridge").pickedForTest()

    private fun ProfileList.pickedForTest() = assigned(app, "p2").picking("p2")

    @Test fun disableSkipsManualCycleAndAutomaticRouting() {
        val active = profiles()
        val off = active.withEnabled("p2", false)
        assertEquals("p1", off.picked)
        assertEquals("p1", off.active(app).id)
        assertFalse(off.locked(app))
        assertEquals(off, off.picking("p2"))
        assertEquals("p1", off.step(1).picked)
        assertEquals("p1", off.step(-1).picked)
        assertEquals(active.profile("p2")?.map, off.profile("p2")?.map)
        assertEquals(active.apps, off.apps)
        val enabled = off.withEnabled("p2", true)
        assertEquals("p1", enabled.active(null).id)
        assertEquals("p2", enabled.active(app).id)
        assertTrue(enabled.locked(app))
        assertEquals("p2", enabled.picking("p2").picked)
    }

    @Test fun orderedCycleSkipsDisabledMiddleProfile() {
        val list = profiles().added(emptyMap(), DialChoice.NONE.key).first.withEnabled("p2", false)
        assertEquals("p3", list.step(1).picked)
        assertEquals("p3", list.step(-1).picked)
        assertEquals("p1", list.step(1).step(1).picked)
    }

    @Test fun bandFilterNeverPublishesDisabledProfilesAndKeepsAssignmentsInEditor() {
        val list = profiles().withEnabled("p2", false)
        val membership = listOf("p2")
        assertEquals(listOf("p2"), list.configuredForBand(membership).map { it.id })
        val runtime = list.forBand(membership, "p2")
        assertEquals(listOf("p1"), runtime.profiles.map { it.id })
        assertEquals("p1", runtime.picked)
        assertFalse(runtime.apps.containsKey(app))
        val restored = list.withEnabled("p2", true).forBand(membership, "p1")
        assertEquals(listOf("p2"), restored.profiles.map { it.id })
        assertEquals("p2", restored.active(app).id)
    }

    @Test fun disabledStateSurvivesJsonAndOldProfilesDefaultEnabled() {
        val off = profiles().withEnabled("p2", false)
        val (p, apps) = off.toJson()
        assertEquals(off, ProfileList.fromJson(p, apps, off.picked))
        assertEquals(off, ProfileList.fromJson(p, apps, "p2"))
        val legacy = JSONArray(p).apply { for (i in 0 until length()) getJSONObject(i).remove("enabled") }
        val read = ProfileList.fromJson(legacy.toString(), apps, "p2")
        assertTrue(read.profiles.all { it.enabled })
        assertEquals("p2", read.active(null).id)
    }

    @Test fun lastEnabledProfileCannotBeDisabledOrDeleted() {
        val off = profiles().withEnabled("p2", false)
        assertEquals(off, off.withEnabled("p1", false))
        assertEquals(off, off.deleted("p1"))
        assertEquals(listOf("p1"), off.deleted("p2").profiles.map { it.id })
        val (p, apps) = off.toJson()
        val bad = JSONArray(p).apply { getJSONObject(0).put("enabled", false) }
        assertEquals(off, ProfileList.fromJson(bad.toString(), apps, "p2"))
    }
}
