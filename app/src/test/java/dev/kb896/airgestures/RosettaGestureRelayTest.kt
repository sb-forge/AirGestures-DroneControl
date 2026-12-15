package dev.kb896.airgestures

import org.junit.Assert.*
import org.junit.Test

class RosettaGestureRelayTest {
    @Test fun preservesSwipeFieldAndRelaysAllBuiltInDiscreteEventsOnly() {
        assertEquals(24, Gesture.entries.size)
        for (g in Gesture.entries) {
            assertEquals(if (g.part == Part.THUMB) "swipe" else "discrete", rosettaGestureField(g.key))
        }
        for (id in listOf("middle_up_down", "dial", "drawing", "sequence", "index_hold_extra")) {
            assertNull(rosettaGestureField(id))
        }
    }
}
