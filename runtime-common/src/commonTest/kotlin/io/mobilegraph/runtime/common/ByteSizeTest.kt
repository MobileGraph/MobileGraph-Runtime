package io.mobilegraph.runtime.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ByteSizeTest {

    @Test
    fun testConversions() {
        val size = ByteSize.ofGigabytes(2)
        assertEquals(2L * 1024 * 1024 * 1024, size.bytes)
        assertEquals(2.0, size.gigabytes)
        assertEquals(2048.0, size.megabytes)
        assertEquals(2048.0 * 1024, size.kilobytes)
    }

    @Test
    fun testFormatting() {
        assertEquals("0 B", ByteSize.ZERO.toString())
        assertEquals("512 B", ByteSize(512).toString())
        assertEquals("1.00 KB", ByteSize.ofKilobytes(1).toString())
        assertEquals("1.50 MB", ByteSize.ofMegabytes(1).plus(ByteSize.ofKilobytes(512)).toString())
        assertEquals("4.00 GB", ByteSize.ofGigabytes(4).toString())
    }

    @Test
    fun testArithmeticAndComparison() {
        val a = ByteSize.ofGigabytes(2)
        val b = ByteSize.ofGigabytes(1)

        assertEquals(ByteSize.ofGigabytes(3), a + b)
        assertEquals(ByteSize.ofGigabytes(1), a - b)
        assertTrue(a > b)
        assertTrue(b < a)
    }
}
