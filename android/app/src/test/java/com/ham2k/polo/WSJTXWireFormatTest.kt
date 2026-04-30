package com.ham2k.polo

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.Instant
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class WSJTXWireFormatTest {
  @Test
  fun `qDateTimeParts encodes unix epoch as the expected julian day and midnight`() {
    val parts = WSJTXWireFormat.qDateTimeParts(0L)

    assertEquals(2_440_588L, parts.julianDay)
    assertEquals(0, parts.millisSinceUtcMidnight)
    assertEquals(1, parts.timeSpec)
  }

  @Test
  fun `qDateTimeParts preserves milliseconds within the UTC day`() {
    val parts = WSJTXWireFormat.qDateTimeParts(Instant.parse("2024-04-29T09:59:59.123Z").toEpochMilli())

    assertEquals(2_460_430L, parts.julianDay)
    assertEquals(35_999_123, parts.millisSinceUtcMidnight)
    assertEquals(1, parts.timeSpec)
  }

  @Test
  fun `qDateTimeParts handles leap day timestamps in UTC`() {
    val parts = WSJTXWireFormat.qDateTimeParts(Instant.parse("2024-02-29T01:02:03.004Z").toEpochMilli())

    assertEquals(2_460_370L, parts.julianDay)
    assertEquals(3_723_004, parts.millisSinceUtcMidnight)
    assertEquals(1, parts.timeSpec)
  }

  @Test
  fun `writeQDateTime emits the expected 13 byte qdatastream payload`() {
    val output = ByteArrayOutputStream()
    val writer = DataOutputStream(output)

    WSJTXWireFormat.writeQDateTime(writer, Instant.parse("2024-04-29T09:59:59.123Z").toEpochMilli())

    val expected = ByteBuffer.allocate(13).order(ByteOrder.BIG_ENDIAN).apply {
      putLong(2_460_430L)
      putInt(35_999_123)
      put(1)
    }.array()

    assertArrayEquals(expected, output.toByteArray())
  }

  @Test
  fun `writeQDateTime uses UTC for timestamps near the end of the day`() {
    val output = ByteArrayOutputStream()
    val writer = DataOutputStream(output)

    WSJTXWireFormat.writeQDateTime(writer, Instant.parse("2024-04-29T23:59:59.999Z").toEpochMilli())

    val expected = ByteBuffer.allocate(13).order(ByteOrder.BIG_ENDIAN).apply {
      putLong(2_460_430L)
      putInt(86_399_999)
      put(1)
    }.array()

    assertArrayEquals(expected, output.toByteArray())
  }
}
