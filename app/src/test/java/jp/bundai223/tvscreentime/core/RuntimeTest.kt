package jp.bundai223.tvscreentime.core

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class RuntimeTest {
    @Test fun clockCanBeControlled() {
        var instant = Instant.parse("2026-12-19T00:00:00Z")
        val clock = Clock { instant }
        assertEquals(instant, clock.now())
        instant = instant.plusSeconds(60)
        assertEquals(Instant.parse("2026-12-19T00:01:00Z"), clock.now())
    }

    @Test fun storageCanBeReplacedByAnInMemoryFake() {
        val values = mutableMapOf<String, String>()
        val store = object : KeyValueStore {
            override fun get(key: String) = values[key]
            override fun put(key: String, value: String) { values[key] = value }
        }
        store.put("minutes", "20")
        assertEquals("20", store.get("minutes"))
    }
}
