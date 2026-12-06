package com.hualo.contracts

import com.hualo.contracts.diagnostics.JsonValue
import com.hualo.contracts.diagnostics.MiniJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class MiniJsonTest {

    @Test
    fun `writes and parses nested values with escapes`() {
        val encoded = MiniJson.write(
            MiniJson.obj(
                "name" to "H\"u\\alo\n",
                "count" to 3,
                "ratio" to 1.5,
                "enabled" to true,
                "missing" to null,
                "list" to listOf("a", "b"),
                "nested" to mapOf("x" to 9)
            )
        )

        val parsed = MiniJson.parse(encoded) as JsonValue.Obj
        assertEquals("H\"u\\alo\n", (parsed.fields["name"] as JsonValue.Str).value)
        assertEquals(3.0, (parsed.fields["count"] as JsonValue.Num).value, 0.0)
        assertEquals(1.5, (parsed.fields["ratio"] as JsonValue.Num).value, 0.0)
        assertTrue((parsed.fields["enabled"] as JsonValue.Bool).value)
        assertEquals(JsonValue.Null, parsed.fields["missing"])
        assertEquals(2, (parsed.fields["list"] as JsonValue.Arr).items.size)
        assertEquals(9.0, (((parsed.fields["nested"] as JsonValue.Obj).fields["x"] as JsonValue.Num).value), 0.0)
    }

    @Test
    fun `parses unicode escapes`() {
        val parsed = MiniJson.parse("\"\\u0048\\u0075\\u0061\\u006c\\u006f\"") as JsonValue.Str
        assertEquals("Hualo", parsed.value)
    }

    @Test
    fun `rejects trailing content`() {
        assertThrows(IllegalArgumentException::class.java) {
            MiniJson.parse("{} trailing")
        }
    }

    @Test
    fun `rejects malformed input`() {
        assertThrows(IllegalArgumentException::class.java) {
            MiniJson.parse("{\"a\": }")
        }
    }
}
