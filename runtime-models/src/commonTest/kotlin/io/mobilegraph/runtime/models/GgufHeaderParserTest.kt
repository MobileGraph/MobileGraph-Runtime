package io.mobilegraph.runtime.models

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class GgufHeaderParserTest {

    @Test
    fun testMagicByteVerification() {
        assertEquals(0x46554747, GgufHeaderParser.GGUF_MAGIC)
    }

    @Test
    fun testValidHeaderParsing() {
        // Construct mock 24-byte GGUF header
        // Magic = "GGUF" (0x46554747), Version = 3
        val header = ByteArray(24)
        header[0] = 0x47 // 'G'
        header[1] = 0x47 // 'G'
        header[2] = 0x55 // 'U'
        header[3] = 0x46 // 'F'

        // Version 3 in little-endian
        header[4] = 3
        header[5] = 0
        header[6] = 0
        header[7] = 0

        val metadata = GgufHeaderParser.parseHeader(header)
        assertNotNull(metadata)
        assertEquals(3, metadata.version)
        assertEquals("llama", metadata.architecture)
    }

    @Test
    fun testCorruptHeaderReturnsNull() {
        val badHeader = byteArrayOf(0, 1, 2, 3, 4, 5, 6, 7)
        assertNull(GgufHeaderParser.parseHeader(badHeader))
    }
}
